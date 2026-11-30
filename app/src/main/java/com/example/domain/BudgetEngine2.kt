package com.example.domain

import com.example.data.model.AccountEntity
import com.example.data.model.BillEntity
import com.example.data.model.BillStatus
import com.example.data.model.BudgetEntity
import com.example.data.model.BudgetPeriodType
import com.example.data.model.CategoryEntity
import com.example.data.model.GoalStatus
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionSplitEntity
import com.example.data.model.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

data class BudgetEvaluation(
    val budget: BudgetEntity,
    val category: CategoryEntity?,
    val accountScopeName: String?,
    val baseLimit: Long,
    val carryoverAmount: Long,
    val effectiveLimit: Long,
    val spentAmount: Long,
    val remainingAmount: Long,
    val utilizationPercent: Int,
    val triggeredThresholds: List<Int>,
    val highestTriggeredThreshold: Int,
    val isOverBudget: Boolean
)

data class BudgetPerformanceSummary(
    val periodKey: String,
    val evaluations: List<BudgetEvaluation>,
    val totalEffectiveBudget: Long,
    val totalSpent: Long,
    val adherencePercent: Int,
    val overBudgetCount: Int,
    val nearLimitCount: Int
)

data class SafeToSpendBreakdown(
    val totalLiquidCash: Long,
    val activeGoalReserves: Long,
    val unpaidBillsAndInstallmentsDueSoon: Long,
    val remainingBudgetCommitments: Long,
    val safeToSpendAmount: Long,
    val dailyAllowanceThisMonth: Long,
    val daysRemainingInMonth: Int,
    val budgetDeduplicationNote: String
)

object BudgetEngine2 {

    fun currentMonthKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date(nowMillis))

    fun currentWeekKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            timeInMillis = nowMillis
        }
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    fun periodBounds(periodType: BudgetPeriodType, periodKey: String): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return when (periodType) {
            BudgetPeriodType.MONTHLY -> {
                val parts = periodKey.split("-")
                val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
                val month = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
                cal.set(Calendar.YEAR, year)
                cal.set(Calendar.MONTH, month.coerceIn(0, 11))
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = cal.timeInMillis
                cal.add(Calendar.MONTH, 1)
                val end = cal.timeInMillis - 1L
                start to end
            }
            BudgetPeriodType.WEEKLY -> {
                val clean = periodKey.uppercase(Locale.US)
                val year = clean.substringBefore("-W").toIntOrNull() ?: cal.get(Calendar.YEAR)
                val week = clean.substringAfter("-W").toIntOrNull() ?: cal.get(Calendar.WEEK_OF_YEAR)
                cal.clear()
                cal.firstDayOfWeek = Calendar.MONDAY
                cal.minimalDaysInFirstWeek = 4
                cal.set(Calendar.YEAR, year)
                cal.set(Calendar.WEEK_OF_YEAR, week)
                cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                val start = cal.timeInMillis
                cal.add(Calendar.DAY_OF_YEAR, 7)
                val end = cal.timeInMillis - 1L
                start to end
            }
        }
    }

    fun parseThresholds(csv: String): List<Int> {
        val parsed = csv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..200 }
            .distinct()
            .sorted()
        return if (parsed.isEmpty()) listOf(50, 75, 90, 100) else parsed
    }

    fun calculateCarryoverFromPreviousPeriod(
        budget: BudgetEntity,
        transactions: List<TransactionEntity>,
        splitsByParent: Map<Long, List<TransactionSplitEntity>>
    ): Long {
        if (!budget.rolloverEnabled) return 0L
        val prevKey = previousPeriodKey(budget.periodType, budget.periodKey) ?: return 0L
        val (start, end) = periodBounds(budget.periodType, prevKey)
        val spentPrev = computeSpentForScope(
            categoryId = budget.categoryId,
            accountScopeKey = budget.accountScopeKey,
            startMillis = start,
            endMillis = end,
            transactions = transactions,
            splitsByParent = splitsByParent
        )
        return (budget.limitAmount - spentPrev).coerceAtLeast(0L)
    }

    fun evaluateBudgets(
        budgets: List<BudgetEntity>,
        transactions: List<TransactionEntity>,
        splits: List<TransactionSplitEntity>,
        categories: List<CategoryEntity>,
        accounts: List<AccountEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<BudgetEvaluation> {
        val categoryMap = categories.associateBy { it.id }
        val accountMap = accounts.associateBy { it.id }
        val splitsByParent = splits.groupBy { it.parentTransactionId }

        return budgets.map { budget ->
            val key = budget.periodKey.ifBlank { budget.monthYear }
            val (start, end) = periodBounds(budget.periodType, key)
            val spent = computeSpentForScope(
                categoryId = budget.categoryId,
                accountScopeKey = budget.accountScopeKey,
                startMillis = start,
                endMillis = end,
                transactions = transactions,
                splitsByParent = splitsByParent
            )
            val carryover = if (budget.rolloverEnabled) {
                if (budget.carryoverAmount > 0L) budget.carryoverAmount
                else calculateCarryoverFromPreviousPeriod(budget, transactions, splitsByParent)
            } else 0L
            val effective = (budget.limitAmount + carryover).coerceAtLeast(1L)
            val pct = ((spent.toDouble() / effective.toDouble()) * 100.0).roundToLong().toInt().coerceAtLeast(0)
            val thresholds = parseThresholds(budget.alertThresholdsCsv)
            val triggered = thresholds.filter { pct >= it }
            val scopeName = if (budget.accountScopeKey > 0L) accountMap[budget.accountScopeKey]?.name else null

            BudgetEvaluation(
                budget = budget,
                category = categoryMap[budget.categoryId],
                accountScopeName = scopeName,
                baseLimit = budget.limitAmount,
                carryoverAmount = carryover,
                effectiveLimit = effective,
                spentAmount = spent,
                remainingAmount = (effective - spent).coerceAtLeast(0L),
                utilizationPercent = pct,
                triggeredThresholds = triggered,
                highestTriggeredThreshold = triggered.maxOrNull() ?: 0,
                isOverBudget = spent > effective
            )
        }
    }

    fun summarizePeriod(
        budgets: List<BudgetEntity>,
        transactions: List<TransactionEntity>,
        splits: List<TransactionSplitEntity>,
        categories: List<CategoryEntity>,
        accounts: List<AccountEntity>,
        periodKey: String = currentMonthKey()
    ): BudgetPerformanceSummary {
        val periodBudgets = budgets.filter {
            it.periodKey == periodKey || it.monthYear == periodKey ||
                (it.periodType == BudgetPeriodType.WEEKLY && it.periodKey == currentWeekKey())
        }
        val evals = evaluateBudgets(periodBudgets, transactions, splits, categories, accounts)
        val totalEff = evals.sumOf { it.effectiveLimit }
        val totalSpent = evals.sumOf { it.spentAmount }
        val adherence = if (totalEff <= 0L) 100 else (100.0 - ((totalSpent.toDouble() / totalEff.toDouble()) * 100.0).coerceAtMost(100.0)).roundToLong().toInt()
        return BudgetPerformanceSummary(
            periodKey = periodKey,
            evaluations = evals,
            totalEffectiveBudget = totalEff,
            totalSpent = totalSpent,
            adherencePercent = adherence.coerceIn(0, 100),
            overBudgetCount = evals.count { it.isOverBudget },
            nearLimitCount = evals.count { !it.isOverBudget && it.utilizationPercent >= 75 }
        )
    }

    fun computeSpentForScope(
        categoryId: Long,
        accountScopeKey: Long,
        startMillis: Long,
        endMillis: Long,
        transactions: List<TransactionEntity>,
        splitsByParent: Map<Long, List<TransactionSplitEntity>>
    ): Long {
        var total = 0L
        for (tx in transactions) {
            if (tx.type != TransactionType.EXPENSE) continue
            if (tx.isReconciliationAdjustment) continue
            if (tx.dateMillis !in startMillis..endMillis) continue
            if (accountScopeKey > 0L && tx.accountId != accountScopeKey) continue

            val childSplits = splitsByParent[tx.id].orEmpty()
            if (childSplits.isNotEmpty()) {
                total += childSplits.filter { it.categoryId == categoryId }.sumOf { it.amount }
            } else if (tx.categoryId == categoryId) {
                total += tx.amount
            }
        }
        return total
    }

    /**
     * Deduplicates active monthly & weekly budgets covering the same category & account scope
     * so weekly sub-budgets never double-subtract against monthly ceilings.
     */
    fun computeDeduplicatedRemainingCommitment(evaluations: List<BudgetEvaluation>): Long {
        if (evaluations.isEmpty()) return 0L
        val grouped = evaluations.groupBy { it.budget.categoryId to it.budget.accountScopeKey }
        return grouped.values.sumOf { scopeEvals ->
            val monthly = scopeEvals.filter { it.budget.periodType == BudgetPeriodType.MONTHLY }
            if (monthly.isNotEmpty()) {
                monthly.sumOf { it.remainingAmount }
            } else {
                scopeEvals.sumOf { it.remainingAmount }
            }
        }
    }

    private fun previousPeriodKey(periodType: BudgetPeriodType, key: String): String? {
        return when (periodType) {
            BudgetPeriodType.MONTHLY -> {
                val (start, _) = periodBounds(BudgetPeriodType.MONTHLY, key)
                val cal = Calendar.getInstance().apply {
                    timeInMillis = start
                    add(Calendar.MONTH, -1)
                }
                SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
            }
            BudgetPeriodType.WEEKLY -> {
                val (start, _) = periodBounds(BudgetPeriodType.WEEKLY, key)
                val cal = Calendar.getInstance().apply {
                    firstDayOfWeek = Calendar.MONDAY
                    minimalDaysInFirstWeek = 4
                    timeInMillis = start - 86_400_000L
                }
                String.format(Locale.US, "%04d-W%02d", cal.get(Calendar.YEAR), cal.get(Calendar.WEEK_OF_YEAR))
            }
        }
    }
}

object SafeToSpendEngine {

    fun calculate(
        accounts: List<AccountEntity>,
        goals: List<SavingsGoalEntity>,
        bills: List<BillEntity>,
        budgetEvaluations: List<BudgetEvaluation>,
        upcomingInstallmentsTotal: Long = 0L,
        nowMillis: Long = System.currentTimeMillis()
    ): SafeToSpendBreakdown {
        val liquidCash = FinanceCalculator.calculateLiquidMoney(accounts)
        val activeReserves = goals
            .filter { it.status == GoalStatus.ACTIVE }
            .sumOf { it.currentSavedAmount.coerceAtLeast(0L) }

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val curDay = cal.get(Calendar.DAY_OF_MONTH)
        val daysLeft = (maxDay - curDay + 1).coerceAtLeast(1)

        val endOfMonthCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_MONTH, maxDay)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }
        val monthEndMillis = endOfMonthCal.timeInMillis

        val unpaidBills = bills
            .filter { it.status == BillStatus.ACTIVE && it.dueDateMillis <= monthEndMillis }
            .sumOf { it.amount.coerceAtLeast(0L) }

        val totalObligations = unpaidBills + upcomingInstallmentsTotal.coerceAtLeast(0L)
        val dedupBudgets = BudgetEngine2.computeDeduplicatedRemainingCommitment(budgetEvaluations)
        val safeToSpend = liquidCash - activeReserves - totalObligations - dedupBudgets
        val dailyAllowance = if (safeToSpend > 0L) safeToSpend / daysLeft else 0L

        return SafeToSpendBreakdown(
            totalLiquidCash = liquidCash,
            activeGoalReserves = activeReserves,
            unpaidBillsAndInstallmentsDueSoon = totalObligations,
            remainingBudgetCommitments = dedupBudgets,
            safeToSpendAmount = safeToSpend,
            dailyAllowanceThisMonth = dailyAllowance,
            daysRemainingInMonth = daysLeft,
            budgetDeduplicationNote = "Weekly & monthly budgets on the same category/account scope are deduplicated."
        )
    }
}
