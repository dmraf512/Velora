package com.example.domain

import com.example.data.model.AccountEntity
import com.example.data.model.BillEntity
import com.example.data.model.BillPaymentEntity
import com.example.data.model.BillStatus
import com.example.data.model.CashFlowHorizon
import com.example.data.model.ContributionCadence
import com.example.data.model.GoalStatus
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

data class CashFlowDayPoint(
    val dayOffset: Int,
    val dateMillis: Long,
    val label: String,
    val projectedBalance: Long,
    val scheduledBillsAmount: Long,
    val plannedGoalsAmount: Long,
    val baselineNetDelta: Long,
    val billNames: List<String> = emptyList()
)

data class ScheduledCashFlowEvent(
    val title: String,
    val dateMillis: Long,
    val amount: Long,
    val isOutflow: Boolean,
    val kind: String // "BILL", "GOAL"
)

data class CashFlowProjectionResult(
    val horizon: CashFlowHorizon,
    val startingLiquidBalance: Long,
    val safetyBufferAmount: Long,
    val projectedEndBalance: Long,
    val minimumProjectedBalance: Long,
    val minimumBalanceDateMillis: Long,
    val lowBalanceWarningDateMillis: Long?,
    val negativeBalanceWarningDateMillis: Long?,
    val dailyAverageIncomeBaseline: Long,
    val dailyAverageExpenseBaseline: Long,
    val trailingDaysAnalyzed: Int,
    val totalScheduledBillsOutflow: Long,
    val totalPlannedGoalsOutflow: Long,
    val totalBaselineNetFlow: Long,
    val points: List<CashFlowDayPoint>,
    val upcomingEvents: List<ScheduledCashFlowEvent>,
    val estimateDisclaimer: String
)

object CashFlowSimulatorEngine {

    private const val DAY_MS = 86_400_000L

    fun project(
        horizon: CashFlowHorizon,
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        bills: List<BillEntity>,
        billPayments: List<BillPaymentEntity>,
        goals: List<SavingsGoalEntity>,
        safetyBufferAmount: Long = 0L,
        referenceNowMillis: Long = System.currentTimeMillis(),
        isIndonesian: Boolean = true,
        extraDailyNetDelta: Long = 0L,
        immediateOneTimeDelta: Long = 0L
    ): CashFlowProjectionResult {
        val todayStart = startOfDay(referenceNowMillis)
        val startBalance = FinanceCalculator.calculateLiquidMoney(accounts) + immediateOneTimeDelta
        val horizonDays = horizon.days
        val endMillis = todayStart + horizonDays.toLong() * DAY_MS

        // Determine trailing history window (30..90 days) using actual INCOME / EXPENSE only.
        // Explicitly exclude TRANSFER, DEBT_PAYMENT, INVESTMENT_BUY, INVESTMENT_SELL, and bill-linked expenses
        // because active bills are modeled deterministically via their schedules.
        val billLinkedTxIds = billPayments.mapNotNull { it.linkedTransactionId }.toHashSet()
        val window90Start = todayStart - 90L * DAY_MS
        val recentOperatingTx = transactions.filter { tx ->
            tx.dateMillis in window90Start..referenceNowMillis &&
                (tx.type == TransactionType.INCOME || tx.type == TransactionType.EXPENSE) &&
                tx.id !in billLinkedTxIds
        }

        val spanDays = if (recentOperatingTx.isEmpty()) {
            0
        } else {
            val earliest = recentOperatingTx.minOf { startOfDay(it.dateMillis) }
            val rawDays = (((todayStart - earliest) / DAY_MS).toInt() + 1).coerceIn(30, 90)
            rawDays
        }

        val trailingIncome = recentOperatingTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val trailingExpense = recentOperatingTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }

        val dailyIncome = if (spanDays > 0) (trailingIncome.toDouble() / spanDays.toDouble()).roundToLong() else 0L
        val dailyExpense = if (spanDays > 0) (trailingExpense.toDouble() / spanDays.toDouble()).roundToLong() else 0L
        val dailyBaselineNet = dailyIncome - dailyExpense + extraDailyNetDelta

        // Build deterministic scheduled bill outflows by day offset [0..horizonDays]
        val paidCyclesByBill = billPayments.groupBy { it.billId }
            .mapValues { (_, list) -> list.map { startOfDay(it.cycleDueDateMillis) }.toHashSet() }

        val billEventsByDay = mutableMapOf<Int, MutableList<Pair<String, Long>>>()
        val scheduledEvents = mutableListOf<ScheduledCashFlowEvent>()

        for (bill in bills) {
            if (bill.status != BillStatus.ACTIVE || bill.amount <= 0L) continue
            val paidDays = paidCyclesByBill[bill.id].orEmpty()
            var cursorDue = bill.dueDateMillis
            var guard = 0
            while (cursorDue <= endMillis && guard < 120) {
                guard++
                val dueDay = startOfDay(cursorDue)
                if (dueDay >= todayStart && dueDay !in paidDays) {
                    val dayOffset = ((dueDay - todayStart) / DAY_MS).toInt()
                    if (dayOffset in 0..horizonDays) {
                        billEventsByDay.getOrPut(dayOffset) { mutableListOf() }.add(bill.name to bill.amount)
                        scheduledEvents.add(
                            ScheduledCashFlowEvent(
                                title = bill.name,
                                dateMillis = dueDay,
                                amount = bill.amount,
                                isOutflow = true,
                                kind = "BILL"
                            )
                        )
                    }
                }
                val next = BillTrackerEngine.calculateNextDueDate(cursorDue, bill.recurrence, bill.customIntervalDays)
                if (next <= cursorDue) break
                cursorDue = next
            }
        }

        // Build planned savings goal contributions by day offset
        val goalEventsByDay = mutableMapOf<Int, MutableList<Pair<String, Long>>>()
        for (goal in goals) {
            if (goal.status != GoalStatus.ACTIVE) continue
            val plannedAmt = goal.plannedContributionAmount ?: continue
            if (plannedAmt <= 0L || goal.plannedCadence == ContributionCadence.NONE) continue
            val remainingNeeded = (goal.targetAmount - goal.currentSavedAmount).coerceAtLeast(0L)
            if (remainingNeeded <= 0L) continue

            val intervalDays = when (goal.plannedCadence) {
                ContributionCadence.WEEKLY -> 7
                ContributionCadence.MONTHLY -> 30
                ContributionCadence.NONE -> continue
            }
            var offset = intervalDays
            var accumulated = 0L
            while (offset <= horizonDays && accumulated < remainingNeeded) {
                val contrib = minOf(plannedAmt, remainingNeeded - accumulated)
                val evMillis = todayStart + offset.toLong() * DAY_MS
                goalEventsByDay.getOrPut(offset) { mutableListOf() }.add(goal.title to contrib)
                scheduledEvents.add(
                    ScheduledCashFlowEvent(
                        title = goal.title,
                        dateMillis = evMillis,
                        amount = contrib,
                        isOutflow = true,
                        kind = "GOAL"
                    )
                )
                accumulated += contrib
                offset += intervalDays
            }
        }

        val dateFmt = SimpleDateFormat("dd MMM", if (isIndonesian) Locale("in", "ID") else Locale.US)
        val points = ArrayList<CashFlowDayPoint>(horizonDays + 1)

        var runningBalance = startBalance
        var minBalance = startBalance
        var minBalanceDate = todayStart
        var lowBufferDate: Long? = if (startBalance < safetyBufferAmount) todayStart else null
        var negativeDate: Long? = if (startBalance < 0L) todayStart else null

        var totalBillsOut = 0L
        var totalGoalsOut = 0L
        var totalBaselineNet = 0L

        for (day in 0..horizonDays) {
            val dayMillis = todayStart + day.toLong() * DAY_MS
            val dayBills = billEventsByDay[day].orEmpty()
            val dayGoals = goalEventsByDay[day].orEmpty()
            val billsAmt = dayBills.sumOf { it.second }
            val goalsAmt = dayGoals.sumOf { it.second }
            val baselineDelta = if (day == 0) 0L else dailyBaselineNet

            runningBalance = runningBalance + baselineDelta - billsAmt - goalsAmt
            totalBillsOut += billsAmt
            totalGoalsOut += goalsAmt
            totalBaselineNet += baselineDelta

            if (runningBalance < minBalance) {
                minBalance = runningBalance
                minBalanceDate = dayMillis
            }
            if (lowBufferDate == null && safetyBufferAmount > 0L && runningBalance < safetyBufferAmount) {
                lowBufferDate = dayMillis
            }
            if (negativeDate == null && runningBalance < 0L) {
                negativeDate = dayMillis
            }

            points.add(
                CashFlowDayPoint(
                    dayOffset = day,
                    dateMillis = dayMillis,
                    label = dateFmt.format(Date(dayMillis)),
                    projectedBalance = runningBalance,
                    scheduledBillsAmount = billsAmt,
                    plannedGoalsAmount = goalsAmt,
                    baselineNetDelta = baselineDelta,
                    billNames = dayBills.map { it.first }
                )
            )
        }

        val disclaimer = if (isIndonesian) {
            "Estimasi Proyeksi: menggabungkan saldo likuid nyata saat ini, jadwal tagihan aktif, rencana setoran target, dan rata-rata arus kas ${if (spanDays > 0) "$spanDays hari terakhir" else "historis"}. Bukan jaminan saldo aktual."
        } else {
            "Projected Estimate: combines current live liquid balances, active scheduled bills, planned goal contributions, and trailing ${if (spanDays > 0) "$spanDays-day" else "historical"} cash flow averages. Not a guarantee of future balances."
        }

        return CashFlowProjectionResult(
            horizon = horizon,
            startingLiquidBalance = startBalance,
            safetyBufferAmount = safetyBufferAmount,
            projectedEndBalance = runningBalance,
            minimumProjectedBalance = minBalance,
            minimumBalanceDateMillis = minBalanceDate,
            lowBalanceWarningDateMillis = lowBufferDate,
            negativeBalanceWarningDateMillis = negativeDate,
            dailyAverageIncomeBaseline = dailyIncome,
            dailyAverageExpenseBaseline = dailyExpense,
            trailingDaysAnalyzed = spanDays,
            totalScheduledBillsOutflow = totalBillsOut,
            totalPlannedGoalsOutflow = totalGoalsOut,
            totalBaselineNetFlow = totalBaselineNet,
            points = points,
            upcomingEvents = scheduledEvents.sortedBy { it.dateMillis },
            estimateDisclaimer = disclaimer
        )
    }

    private fun startOfDay(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
