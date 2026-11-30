package com.example.domain

import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import java.util.Calendar
import kotlin.math.abs

data class WeeklyCategoryBreakdown(
    val categoryId: Long?,
    val rawCategoryName: String,
    val totalAmount: Long,
    val percentageOfExpense: Int,
    val transactionCount: Int
)

data class WeeklyDailyPoint(
    val dayIndex: Int, // 0 = Mon .. 6 = Sun
    val dayLabel: String,
    val expenseAmount: Long,
    val incomeAmount: Long
)

data class WeeklyRecapSummary(
    val weekOffset: Int,
    val weekStartMillis: Long,
    val weekEndMillis: Long,
    val weeklyIncome: Long,
    val weeklyExpense: Long,
    val netCashFlow: Long,
    val transactionCount: Int,
    val largestCategory: WeeklyCategoryBreakdown?,
    val categoryBreakdown: List<WeeklyCategoryBreakdown>,
    val dailyTrend: List<WeeklyDailyPoint>,
    val previousWeekIncome: Long,
    val previousWeekExpense: Long,
    val hasPriorWeekData: Boolean,
    val incomeDeltaPct: Int?,
    val expenseDeltaPct: Int?,
    val notableChanges: List<String>
) {
    val isEmpty: Boolean
        get() = transactionCount == 0
}

object WeeklyRecapEngine {

    /**
     * Computes strict Monday 00:00:00.000 to Sunday 23:59:59.999 bounds for [weekOffset]
     * (0 = current week, -1 = previous week, etc.).
     */
    fun getWeekBounds(weekOffset: Int, referenceNowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            timeInMillis = referenceNowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val daysFromMonday = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
        cal.add(Calendar.DAY_OF_YEAR, -daysFromMonday + (weekOffset * 7))
        val start = cal.timeInMillis

        cal.add(Calendar.DAY_OF_YEAR, 6)
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        val end = cal.timeInMillis

        return start to end
    }

    fun calculate(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        weekOffset: Int = 0,
        referenceNowMillis: Long = System.currentTimeMillis(),
        isIndonesian: Boolean = true
    ): WeeklyRecapSummary {
        val (weekStart, weekEnd) = getWeekBounds(weekOffset, referenceNowMillis)
        val (prevStart, prevEnd) = getWeekBounds(weekOffset - 1, referenceNowMillis)

        // Exclude transfers, debt payments, and investment buy/sell to keep spending/income pure
        val weekCashFlowTxs = transactions.filter {
            it.dateMillis in weekStart..weekEnd &&
                (it.type == TransactionType.INCOME || it.type == TransactionType.EXPENSE)
        }
        val prevWeekCashFlowTxs = transactions.filter {
            it.dateMillis in prevStart..prevEnd &&
                (it.type == TransactionType.INCOME || it.type == TransactionType.EXPENSE)
        }

        val weeklyIncome = weekCashFlowTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val weeklyExpenseTxs = weekCashFlowTxs.filter { it.type == TransactionType.EXPENSE }
        val weeklyExpense = weeklyExpenseTxs.sumOf { it.amount }
        val netCashFlow = weeklyIncome - weeklyExpense

        val categoryMap = categories.associateBy { it.id }
        val breakdown = weeklyExpenseTxs
            .groupBy { it.categoryId }
            .map { (catId, txs) ->
                val rawName = catId?.let { categoryMap[it]?.name }
                    ?: if (isIndonesian) "Lainnya" else "Uncategorized"
                val total = txs.sumOf { it.amount }
                val pct = if (weeklyExpense > 0L) {
                    ((total.toDouble() / weeklyExpense.toDouble()) * 100.0).toInt().coerceIn(0, 100)
                } else 0
                WeeklyCategoryBreakdown(
                    categoryId = catId,
                    rawCategoryName = rawName,
                    totalAmount = total,
                    percentageOfExpense = pct,
                    transactionCount = txs.size
                )
            }
            .sortedByDescending { it.totalAmount }

        val dayLabels = if (isIndonesian) {
            listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
        } else {
            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        }

        val cal = Calendar.getInstance()
        val dailyTrend = (0..6).map { idx ->
            val dayTxs = weekCashFlowTxs.filter { tx ->
                cal.timeInMillis = tx.dateMillis
                val dow = cal.get(Calendar.DAY_OF_WEEK)
                val normalized = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
                normalized == idx
            }
            WeeklyDailyPoint(
                dayIndex = idx,
                dayLabel = dayLabels[idx],
                expenseAmount = dayTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
                incomeAmount = dayTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
            )
        }

        val prevIncome = prevWeekCashFlowTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val prevExpense = prevWeekCashFlowTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val hasPrior = prevWeekCashFlowTxs.isNotEmpty()

        val incomeDeltaPct = if (hasPrior && prevIncome > 0L) {
            (((weeklyIncome - prevIncome).toDouble() / prevIncome.toDouble()) * 100.0).toInt()
        } else null

        val expenseDeltaPct = if (hasPrior && prevExpense > 0L) {
            (((weeklyExpense - prevExpense).toDouble() / prevExpense.toDouble()) * 100.0).toInt()
        } else null

        val notableChanges = mutableListOf<String>()
        if (weekCashFlowTxs.isNotEmpty()) {
            if (expenseDeltaPct != null) {
                if (expenseDeltaPct > 10) {
                    notableChanges += if (isIndonesian) {
                        "Pengeluaran naik $expenseDeltaPct% dibanding minggu sebelumnya (${FinanceCalculator.formatRupiah(weeklyExpense - prevExpense)} lebih tinggi)."
                    } else {
                        "Spending rose $expenseDeltaPct% vs. the prior week (${FinanceCalculator.formatRupiah(weeklyExpense - prevExpense)} higher)."
                    }
                } else if (expenseDeltaPct < -10) {
                    val drop = abs(expenseDeltaPct)
                    notableChanges += if (isIndonesian) {
                        "Pengeluaran turun $drop% dibanding minggu sebelumnya (${FinanceCalculator.formatRupiah(prevExpense - weeklyExpense)} lebih hemat)."
                    } else {
                        "Spending dropped $drop% vs. the prior week (${FinanceCalculator.formatRupiah(prevExpense - weeklyExpense)} saved)."
                    }
                }
            }
            val topCat = breakdown.firstOrNull()
            if (topCat != null && topCat.percentageOfExpense >= 35) {
                notableChanges += if (isIndonesian) {
                    "${topCat.rawCategoryName} mendominasi ${topCat.percentageOfExpense}% pengeluaran minggu ini."
                } else {
                    "${topCat.rawCategoryName} accounted for ${topCat.percentageOfExpense}% of your weekly expenses."
                }
            }
            if (weeklyIncome > 0L && netCashFlow > 0L) {
                val rate = FinanceCalculator.calculateSavingsRate(weeklyIncome, weeklyExpense)
                notableChanges += if (isIndonesian) {
                    "Surplus mingguan positif sebesar ${FinanceCalculator.formatRupiah(netCashFlow)} (rasio tabungan $rate%)."
                } else {
                    "Positive weekly surplus of ${FinanceCalculator.formatRupiah(netCashFlow)} ($rate% savings rate)."
                }
            } else if (weeklyExpense > weeklyIncome && weeklyIncome > 0L) {
                notableChanges += if (isIndonesian) {
                    "Pengeluaran melebihi pemasukan minggu ini sebesar ${FinanceCalculator.formatRupiah(weeklyExpense - weeklyIncome)}."
                } else {
                    "Expenses exceeded income this week by ${FinanceCalculator.formatRupiah(weeklyExpense - weeklyIncome)}."
                }
            }
        }

        return WeeklyRecapSummary(
            weekOffset = weekOffset,
            weekStartMillis = weekStart,
            weekEndMillis = weekEnd,
            weeklyIncome = weeklyIncome,
            weeklyExpense = weeklyExpense,
            netCashFlow = netCashFlow,
            transactionCount = weekCashFlowTxs.size,
            largestCategory = breakdown.firstOrNull(),
            categoryBreakdown = breakdown,
            dailyTrend = dailyTrend,
            previousWeekIncome = prevIncome,
            previousWeekExpense = prevExpense,
            hasPriorWeekData = hasPrior,
            incomeDeltaPct = incomeDeltaPct,
            expenseDeltaPct = expenseDeltaPct,
            notableChanges = notableChanges
        )
    }
}
