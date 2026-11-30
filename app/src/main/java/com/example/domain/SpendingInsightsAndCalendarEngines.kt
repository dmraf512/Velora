package com.example.domain

import com.example.data.model.BillEntity
import com.example.data.model.BillStatus
import com.example.data.model.BudgetPeriodType
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.CorporateActionEntity
import com.example.data.model.DebtInstallmentEntity
import com.example.data.model.DebtProfileEntity
import com.example.data.model.InstallmentStatus
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionSplitEntity
import com.example.data.model.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

data class CategoryMover(
    val categoryName: String,
    val currentAmount: Long,
    val priorAmount: Long,
    val deltaAmount: Long,
    val deltaPercent: Double?
)

data class MerchantSpendRank(
    val merchantName: String,
    val totalAmount: Long,
    val txCount: Int
)

data class SpendingAnomalyItem(
    val transaction: TransactionEntity,
    val categoryBaselineAverage: Long,
    val multipleOfBaseline: Double
)

data class SpendingInsightsReport(
    val currentMonthKey: String,
    val currentMonthExpense: Long,
    val priorMonthExpense: Long,
    val momChangePercent: Double?,
    val trailingThreeMonthAverage: Long,
    val distinctHistoryMonths: Int,
    val hasSparseHistory: Boolean,
    val categoryIncreases: List<CategoryMover>,
    val categoryDecreases: List<CategoryMover>,
    val topMerchants: List<MerchantSpendRank>,
    val needsTotal: Long,
    val wantsTotal: Long,
    val otherTotal: Long,
    val anomalies: List<SpendingAnomalyItem>
)

object SpendingInsightsEngine2 {

    fun analyze(
        transactions: List<TransactionEntity>,
        splits: List<TransactionSplitEntity>,
        categories: List<CategoryEntity>,
        currentMonthKey: String = BudgetEngine2.currentMonthKey()
    ): SpendingInsightsReport {
        val (curStart, curEnd) = BudgetEngine2.periodBounds(BudgetPeriodType.MONTHLY, currentMonthKey)
        val prevKey = offsetMonthKey(currentMonthKey, -1)
        val (prevStart, prevEnd) = BudgetEngine2.periodBounds(BudgetPeriodType.MONTHLY, prevKey)
        val prev3Key = offsetMonthKey(currentMonthKey, -3)
        val (m3Start, _) = BudgetEngine2.periodBounds(BudgetPeriodType.MONTHLY, prev3Key)

        val cleanExpenses = transactions.filter {
            it.type == TransactionType.EXPENSE && !it.isReconciliationAdjustment
        }

        val curTx = cleanExpenses.filter { it.dateMillis in curStart..curEnd }
        val prevTx = cleanExpenses.filter { it.dateMillis in prevStart..prevEnd }
        val prior3Tx = cleanExpenses.filter { it.dateMillis in m3Start until curStart }

        val curTotal = curTx.sumOf { it.amount }
        val prevTotal = prevTx.sumOf { it.amount }
        val momPct = if (prevTotal > 0L) ((curTotal - prevTotal).toDouble() / prevTotal.toDouble()) * 100.0 else null

        val monthFormatter = SimpleDateFormat("yyyy-MM", Locale.US)
        val priorMonthsPresent = prior3Tx.map { monthFormatter.format(Date(it.dateMillis)) }.distinct()
        val distinctCount = priorMonthsPresent.size
        val sparse = distinctCount < 3
        val trailing3Avg = if (distinctCount > 0) (prior3Tx.sumOf { it.amount } / distinctCount) else 0L

        val catMap = categories.associateBy { it.id }
        val curByCat = SplitTransactionEngine.attributeExpensesByCategory(curTx, splits)
        val prevByCat = SplitTransactionEngine.attributeExpensesByCategory(prevTx, splits)

        val movers = (curByCat.keys + prevByCat.keys).distinct().map { catId ->
            val curAmt = curByCat[catId] ?: 0L
            val prevAmt = prevByCat[catId] ?: 0L
            val delta = curAmt - prevAmt
            val pct = if (prevAmt > 0L) (delta.toDouble() / prevAmt.toDouble()) * 100.0 else null
            CategoryMover(
                categoryName = catId?.let { catMap[it]?.name } ?: "Uncategorized",
                currentAmount = curAmt,
                priorAmount = prevAmt,
                deltaAmount = delta,
                deltaPercent = pct
            )
        }
        val increases = movers.filter { it.deltaAmount > 0L }.sortedByDescending { it.deltaAmount }.take(5)
        val decreases = movers.filter { it.deltaAmount < 0L }.sortedBy { it.deltaAmount }.take(5)

        val topMerchants = curTx
            .groupBy { it.merchantNormalized?.takeIf { m -> m.isNotBlank() } ?: TransactionRulesEngine.normalizeMerchantName(it.title, emptyList()) }
            .map { (name, list) ->
                MerchantSpendRank(name, list.sumOf { it.amount }, list.size)
            }
            .sortedByDescending { it.totalAmount }
            .take(5)

        var needsTotal = 0L
        var wantsTotal = 0L
        var otherTotal = 0L
        curByCat.forEach { (catId, amt) ->
            when (catMap[catId]?.group) {
                CategoryGroup.NEEDS -> needsTotal += amt
                CategoryGroup.WANTS -> wantsTotal += amt
                else -> otherTotal += amt
            }
        }

        // Anomalies: single expense >= 1.85x category median/average baseline from prior transactions
        val avgByCat = prior3Tx.groupBy { it.categoryId }
            .mapValues { (_, list) -> if (list.size >= 2) (list.sumOf { it.amount } / list.size) else 0L }
        val anomalies = curTx.mapNotNull { tx ->
            val base = avgByCat[tx.categoryId] ?: 0L
            if (base > 0L && tx.amount >= (base * 1.85).roundToLong()) {
                SpendingAnomalyItem(
                    transaction = tx,
                    categoryBaselineAverage = base,
                    multipleOfBaseline = tx.amount.toDouble() / base.toDouble()
                )
            } else null
        }.sortedByDescending { it.multipleOfBaseline }.take(5)

        return SpendingInsightsReport(
            currentMonthKey = currentMonthKey,
            currentMonthExpense = curTotal,
            priorMonthExpense = prevTotal,
            momChangePercent = momPct,
            trailingThreeMonthAverage = trailing3Avg,
            distinctHistoryMonths = distinctCount,
            hasSparseHistory = sparse,
            categoryIncreases = increases,
            categoryDecreases = decreases,
            topMerchants = topMerchants,
            needsTotal = needsTotal,
            wantsTotal = wantsTotal,
            otherTotal = otherTotal,
            anomalies = anomalies
        )
    }

    private fun offsetMonthKey(monthKey: String, deltaMonths: Int): String {
        val (start, _) = BudgetEngine2.periodBounds(BudgetPeriodType.MONTHLY, monthKey)
        val cal = Calendar.getInstance().apply {
            timeInMillis = start
            add(Calendar.MONTH, deltaMonths)
        }
        return SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
    }
}

enum class CalendarItemType {
    TRANSACTION_SUMMARY,
    RECURRING_BILL,
    DEBT_DUE,
    CORPORATE_ACTION,
    GOAL_TARGET,
    PENDING_SWITCH_SETTLEMENT
}

data class CalendarDayEvent(
    val dayOfMonth: Int,
    val dateMillis: Long,
    val type: CalendarItemType,
    val title: String,
    val amount: Long?,
    val isInflow: Boolean = false
)

data class FinancialCalendarDay(
    val dayOfMonth: Int,
    val dateMillis: Long,
    val totalIncome: Long,
    val totalExpense: Long,
    val events: List<CalendarDayEvent>
)

data class FinancialCalendarMonth(
    val monthKey: String,
    val days: List<FinancialCalendarDay>,
    val allEvents: List<CalendarDayEvent>
)

object FinancialCalendarEngine {

    fun buildMonth(
        monthKey: String,
        transactions: List<TransactionEntity>,
        bills: List<BillEntity>,
        debtProfiles: List<DebtProfileEntity>,
        debtInstallments: List<DebtInstallmentEntity>,
        corporateActions: List<CorporateActionEntity>,
        goals: List<SavingsGoalEntity>,
        investmentLedger: List<InvestmentTransactionEntity>
    ): FinancialCalendarMonth {
        val (startMillis, endMillis) = BudgetEngine2.periodBounds(BudgetPeriodType.MONTHLY, monthKey)
        val cal = Calendar.getInstance().apply { timeInMillis = startMillis }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val eventsByDay = (1..maxDay).associateWith { mutableListOf<CalendarDayEvent>() }
        val incomeByDay = mutableMapOf<Int, Long>()
        val expenseByDay = mutableMapOf<Int, Long>()

        fun dayOf(ts: Long): Int? {
            if (ts !in startMillis..endMillis) return null
            val c = Calendar.getInstance().apply { timeInMillis = ts }
            return c.get(Calendar.DAY_OF_MONTH)
        }

        transactions
            .filter { !it.isReconciliationAdjustment && it.dateMillis in startMillis..endMillis }
            .forEach { tx ->
                val d = dayOf(tx.dateMillis) ?: return@forEach
                when (tx.type) {
                    TransactionType.INCOME -> incomeByDay[d] = (incomeByDay[d] ?: 0L) + tx.amount
                    TransactionType.EXPENSE -> expenseByDay[d] = (expenseByDay[d] ?: 0L) + tx.amount
                    else -> Unit
                }
                eventsByDay[d]?.add(
                    CalendarDayEvent(
                        dayOfMonth = d,
                        dateMillis = tx.dateMillis,
                        type = CalendarItemType.TRANSACTION_SUMMARY,
                        title = tx.title,
                        amount = tx.amount,
                        isInflow = tx.type == TransactionType.INCOME
                    )
                )
            }

        bills.filter { it.status == BillStatus.ACTIVE }.forEach { bill ->
            val d = dayOf(bill.dueDateMillis) ?: return@forEach
            eventsByDay[d]?.add(
                CalendarDayEvent(d, bill.dueDateMillis, CalendarItemType.RECURRING_BILL, bill.name, bill.amount, isInflow = false)
            )
        }

        debtInstallments.filter { it.installmentStatus != InstallmentStatus.PAID }.forEach { inst ->
            val d = dayOf(inst.dueDateMillis) ?: return@forEach
            eventsByDay[d]?.add(
                CalendarDayEvent(d, inst.dueDateMillis, CalendarItemType.DEBT_DUE, "Installment #${inst.installmentNumber}", inst.totalDue, isInflow = false)
            )
        }
        debtProfiles.forEach { prof ->
            val due = prof.nextDueDateMillis ?: return@forEach
            val d = dayOf(due) ?: return@forEach
            if (debtInstallments.none { it.debtProfileId == prof.id && dayOf(it.dueDateMillis) == d }) {
                eventsByDay[d]?.add(
                    CalendarDayEvent(d, due, CalendarItemType.DEBT_DUE, prof.lenderName.ifBlank { "Debt Due" }, prof.minimumPayment, isInflow = false)
                )
            }
        }

        corporateActions.forEach { ca ->
            ca.exDateMillis?.let { exTs ->
                dayOf(exTs)?.let { d ->
                    eventsByDay[d]?.add(CalendarDayEvent(d, exTs, CalendarItemType.CORPORATE_ACTION, "Ex: ${ca.assetKey} (${ca.title})", null, true))
                }
            }
            dayOf(ca.paymentDateMillis)?.let { d ->
                eventsByDay[d]?.add(CalendarDayEvent(d, ca.paymentDateMillis, CalendarItemType.CORPORATE_ACTION, "Pay: ${ca.assetKey} (${ca.title})", ca.valueOrRatio.roundToLong().takeIf { it > 0L }, true))
            }
        }

        goals.forEach { goal ->
            val targetDate = goal.targetDateMillis ?: return@forEach
            val d = dayOf(targetDate) ?: return@forEach
            eventsByDay[d]?.add(CalendarDayEvent(d, targetDate, CalendarItemType.GOAL_TARGET, "Goal: ${goal.title}", goal.targetAmount, true))
        }

        investmentLedger.filter { it.settlementStatus == "PENDING" }.forEach { entry ->
            val settleDate = entry.navValuationDateMillis ?: entry.dateMillis
            val d = dayOf(settleDate) ?: return@forEach
            eventsByDay[d]?.add(CalendarDayEvent(d, settleDate, CalendarItemType.PENDING_SWITCH_SETTLEMENT, "Switch Settlement: ${entry.tickerOrName}", entry.grossAmount, false))
        }

        val days = (1..maxDay).map { day ->
            val dayCal = Calendar.getInstance().apply {
                timeInMillis = startMillis
                set(Calendar.DAY_OF_MONTH, day)
            }
            FinancialCalendarDay(
                dayOfMonth = day,
                dateMillis = dayCal.timeInMillis,
                totalIncome = incomeByDay[day] ?: 0L,
                totalExpense = expenseByDay[day] ?: 0L,
                events = eventsByDay[day].orEmpty()
            )
        }
        return FinancialCalendarMonth(
            monthKey = monthKey,
            days = days,
            allEvents = days.flatMap { it.events }.sortedBy { it.dateMillis }
        )
    }
}
