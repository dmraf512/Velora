package com.example.domain

import com.example.data.model.AccountEntity
import com.example.data.model.BillEntity
import com.example.data.model.BillStatus
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.GoalCategory
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionSplitEntity
import com.example.data.model.TransactionType
import kotlin.math.ceil
import kotlin.math.roundToLong

data class EmergencyFundStatus(
    val targetCoverageMonths: Int,
    val estimatedMonthlyEssentialBurn: Long,
    val targetReserveAmount: Long,
    val dedicatedEmergencyFundSaved: Long,
    val totalLiquidCash: Long,
    val fundedCoverageMonths: Double,
    val progressPercent: Int,
    val shortfallAmount: Long,
    val recommendedMonthlyTopUp: Long,
    val burnBasisNote: String
)

object EmergencyFundEngine {

    fun evaluate(
        targetCoverageMonths: Int,
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        splits: List<TransactionSplitEntity>,
        categories: List<CategoryEntity>,
        bills: List<BillEntity>,
        goals: List<SavingsGoalEntity>,
        referenceNowMillis: Long = System.currentTimeMillis()
    ): EmergencyFundStatus {
        val safeMonths = targetCoverageMonths.coerceIn(1, 24)
        val ninetyDaysAgo = referenceNowMillis - 90L * 86_400_000L
        val recentExpenses = transactions.filter {
            it.type == TransactionType.EXPENSE &&
                !it.isReconciliationAdjustment &&
                it.dateMillis in ninetyDaysAgo..referenceNowMillis
        }

        val needsCatIds = categories.filter { it.group == CategoryGroup.NEEDS }.map { it.id }.toHashSet()
        val attributed = SplitTransactionEngine.attributeExpensesByCategory(recentExpenses, splits)
        val needsExpenses90d = attributed
            .filterKeys { it != null && it in needsCatIds }
            .values
            .sum()

        val spanMonths = if (recentExpenses.isEmpty()) 0.0 else {
            val earliest = recentExpenses.minOf { it.dateMillis }
            val days = ((referenceNowMillis - earliest).coerceAtLeast(30L * 86_400_000L)).toDouble() / 86_400_000.0
            (days / 30.0).coerceIn(1.0, 3.0)
        }

        val avgMonthlyNeeds = if (spanMonths > 0.0) (needsExpenses90d.toDouble() / spanMonths).roundToLong() else 0L
        val recurringObligations = BillTrackerEngine.estimateMonthlyRecurringTotal(bills.filter { it.status == BillStatus.ACTIVE })
        val monthlyBurn = maxOf(avgMonthlyNeeds, recurringObligations).coerceAtLeast(0L)

        val targetReserve = monthlyBurn * safeMonths.toLong()
        val emergencyGoalsSaved = goals
            .filter { it.category == GoalCategory.EMERGENCY_FUND }
            .sumOf { it.currentSavedAmount.coerceAtLeast(0L) }
        val liquidCash = FinanceCalculator.calculateLiquidMoney(accounts).coerceAtLeast(0L)

        val fundedReserve = if (emergencyGoalsSaved > 0L) emergencyGoalsSaved else liquidCash
        val coveredMonths = if (monthlyBurn > 0L) fundedReserve.toDouble() / monthlyBurn.toDouble() else 0.0
        val pct = if (targetReserve > 0L) ((fundedReserve.toDouble() / targetReserve.toDouble()) * 100.0).roundToLong().toInt().coerceIn(0, 100) else 0
        val shortfall = (targetReserve - fundedReserve).coerceAtLeast(0L)
        val monthlyTopUp = if (shortfall > 0L) ceil(shortfall.toDouble() / 6.0).toLong() else 0L

        val basisNote = if (monthlyBurn == 0L) {
            "Record NEEDS expenses or active recurring bills to calibrate your essential monthly burn."
        } else {
            "Derived from essential NEEDS spending (${FinanceCalculator.formatRupiah(avgMonthlyNeeds)}/mo) & active recurring obligations (${FinanceCalculator.formatRupiah(recurringObligations)}/mo)."
        }

        return EmergencyFundStatus(
            targetCoverageMonths = safeMonths,
            estimatedMonthlyEssentialBurn = monthlyBurn,
            targetReserveAmount = targetReserve,
            dedicatedEmergencyFundSaved = emergencyGoalsSaved,
            totalLiquidCash = liquidCash,
            fundedCoverageMonths = coveredMonths,
            progressPercent = pct,
            shortfallAmount = shortfall,
            recommendedMonthlyTopUp = monthlyTopUp,
            burnBasisNote = basisNote
        )
    }
}
