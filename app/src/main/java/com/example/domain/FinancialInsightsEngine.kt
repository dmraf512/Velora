package com.example.domain

import com.example.data.model.BudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.localization.localizedCategoryName
import java.util.Calendar

data class InsightCard(
    val title: String,
    val description: String,
    val iconName: String,
    val type: InsightType
)

enum class InsightType {
    INFO,
    WARNING,
    SUCCESS,
    INVESTMENT
}

object FinancialInsightsEngine {

    fun generateInsights(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        budgets: List<BudgetEntity>,
        stocks: List<StockHoldingEntity>,
        isIndonesian: Boolean
    ): List<InsightCard> {
        val insights = mutableListOf<InsightCard>()
        val cal = Calendar.getInstance()
        val currentMonth = cal.get(Calendar.MONTH)
        val currentYear = cal.get(Calendar.YEAR)

        val currentMonthKey = "%04d-%02d".format(currentYear, currentMonth + 1)

        // Filter current month expenses & incomes
        val currentMonthTx = transactions.filter { tx ->
            cal.timeInMillis = tx.dateMillis
            cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear
        }

        val currentMonthExpenses = currentMonthTx.filter { it.type == TransactionType.EXPENSE }
        val currentMonthIncome = currentMonthTx.filter { it.type == TransactionType.INCOME }

        val totalIncome = currentMonthIncome.sumOf { it.amount }
        val totalExpense = currentMonthExpenses.sumOf { it.amount }

        // 1. Savings Rate Insight
        if (totalIncome > 0L) {
            val savingsRate = FinanceCalculator.calculateSavingsRate(totalIncome, totalExpense)
            val title = if (isIndonesian) "Rasio Tabungan Bulan Ini" else "Monthly Savings Rate"
            val desc = if (isIndonesian) {
                "Rasio tabungan Anda saat ini mencapai $savingsRate%. ${if (savingsRate >= 20) "Pengelolaan kas Anda sangat sehat!" else "Pertimbangkan untuk mengoptimalkan pos pengeluaran."}"
            } else {
                "Your current savings rate is $savingsRate%. ${if (savingsRate >= 20) "Excellent cash flow discipline!" else "Consider optimizing discretionary spending."}"
            }
            insights.add(InsightCard(title, desc, "savings", if (savingsRate >= 20) InsightType.SUCCESS else InsightType.INFO))
        }

        // 2. Largest Expense Category
        if (currentMonthExpenses.isNotEmpty()) {
            val categoryMap = categories.associateBy { it.id }
            val expenseByCategory = currentMonthExpenses
                .groupBy { it.categoryId }
                .mapValues { entry -> entry.value.sumOf { it.amount } }

            val topCategoryEntry = expenseByCategory.maxByOrNull { it.value }
            if (topCategoryEntry != null) {
                val rawCatName = categoryMap[topCategoryEntry.key]?.name
                val catName = if (rawCatName != null) {
                    localizedCategoryName(rawCatName, isIndonesian)
                } else {
                    if (isIndonesian) "Lainnya" else "Other"
                }
                val amountStr = FinanceCalculator.formatRupiah(topCategoryEntry.value)
                val title = if (isIndonesian) "Pengeluaran Terbesar" else "Largest Expense"
                val desc = if (isIndonesian) {
                    "Pos pengeluaran terbesar Anda bulan ini adalah $catName sebesar $amountStr."
                } else {
                    "Your largest spending category this month is $catName with $amountStr."
                }
                insights.add(InsightCard(title, desc, "pie_chart", InsightType.INFO))
            }
        }

        // 3. Budget Alert
        val categoryMap = categories.associateBy { it.id }
        for (budget in budgets.filter { it.monthYear == currentMonthKey }) {
            val spentOnCategory = currentMonthExpenses
                .filter { it.categoryId == budget.categoryId }
                .sumOf { it.amount }

            if (budget.limitAmount > 0L) {
                val percentage = ((spentOnCategory.toDouble() / budget.limitAmount.toDouble()) * 100.0).toInt()
                val rawCatName = categoryMap[budget.categoryId]?.name
                val catName = if (rawCatName != null) {
                    localizedCategoryName(rawCatName, isIndonesian)
                } else {
                    if (isIndonesian) "Kategori" else "Category"
                }
                if (percentage >= 100) {
                    val overAmount = spentOnCategory - budget.limitAmount
                    val title = if (isIndonesian) "Melebihi Anggaran!" else "Budget Exceeded!"
                    val desc = if (isIndonesian) {
                        "Kategori $catName telah melampaui batas anggaran sebesar ${FinanceCalculator.formatRupiah(overAmount)} ($percentage%)."
                    } else {
                        "Category $catName has exceeded its budget limit by ${FinanceCalculator.formatRupiah(overAmount)} ($percentage%)."
                    }
                    insights.add(InsightCard(title, desc, "warning", InsightType.WARNING))
                } else if (percentage >= 75) {
                    val title = if (isIndonesian) "Peringatan Anggaran" else "Budget Warning"
                    val desc = if (isIndonesian) {
                        "Anda telah menggunakan $percentage% dari anggaran $catName."
                    } else {
                        "You have used $percentage% of your budget for $catName."
                    }
                    insights.add(InsightCard(title, desc, "warning_amber", InsightType.WARNING))
                }
            }
        }

        // 4. Investment Performance Insight
        val activeStocks = stocks.filter { it.totalLots > 0 }
        if (activeStocks.isNotEmpty()) {
            val totalStockCost = activeStocks.sumOf { it.totalCostBasis }
            val totalStockValue = activeStocks.sumOf { it.totalLots.toLong() * 100L * it.currentMarketPrice }
            val netStockPL = totalStockValue - totalStockCost
            val pct = if (totalStockCost > 0L) (netStockPL.toDouble() / totalStockCost.toDouble()) * 100.0 else 0.0

            val title = if (isIndonesian) "Kinerja Portofolio Saham" else "Stock Portfolio Performance"
            val desc = if (isIndonesian) {
                if (netStockPL >= 0) {
                    "Portofolio saham Anda mencatatkan keuntungan belum terealisasi sebesar ${FinanceCalculator.formatRupiah(netStockPL)} (+${String.format("%.2f", pct)}%)."
                } else {
                    "Portofolio saham Anda mengalami penurunan belum terealisasi sebesar ${FinanceCalculator.formatRupiah(kotlin.math.abs(netStockPL))} (${String.format("%.2f", pct)}%)."
                }
            } else {
                if (netStockPL >= 0) {
                    "Your stock portfolio shows an unrealized gain of ${FinanceCalculator.formatRupiah(netStockPL)} (+${String.format("%.2f", pct)}%)."
                } else {
                    "Your stock portfolio shows an unrealized drawdown of ${FinanceCalculator.formatRupiah(kotlin.math.abs(netStockPL))} (${String.format("%.2f", pct)}%)."
                }
            }
            insights.add(InsightCard(title, desc, "trending_up", if (netStockPL >= 0) InsightType.SUCCESS else InsightType.INVESTMENT))
        }

        return insights
    }
}
