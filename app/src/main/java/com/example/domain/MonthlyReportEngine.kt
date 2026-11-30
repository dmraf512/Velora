package com.example.domain

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.AccountEntity
import com.example.data.model.BudgetPeriodType
import com.example.data.model.CategoryEntity
import com.example.data.model.InvestmentAction
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.MarketPriceSnapshotEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionSplitEntity
import com.example.data.model.TransactionType
import com.example.ui.localization.localizedCategoryName
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

data class CategorySpendSummary(
    val categoryId: Long?,
    val categoryNameId: String,
    val categoryNameEn: String,
    val amount: Long,
    val sharePercent: Double
)

data class MonthlyFinancialReportData(
    val monthKey: String,
    val totalIncome: Long,
    val totalExpense: Long,
    val surplusOrDeficit: Long,
    val savingRatePercent: Int,
    val priorMonthIncome: Long,
    val priorMonthExpense: Long,
    val incomeMomDeltaPercent: Double?,
    val expenseMomDeltaPercent: Double?,
    val currentNetWorth: Long,
    val netWorthChangeApprox: Long,
    val largestSpendingCategories: List<CategorySpendSummary>,
    val portfolioMarketValue: Long,
    val portfolioUnrealizedPnl: Long,
    val monthlyRealizedPnlAndDividends: Long,
    val transactionCount: Int
)

object MonthlyReportEngine {

    fun generate(
        monthKey: String,
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        splits: List<TransactionSplitEntity>,
        categories: List<CategoryEntity>,
        stocks: List<StockHoldingEntity>,
        funds: List<MutualFundHoldingEntity>,
        ledger: List<InvestmentTransactionEntity>,
        snapshots: List<MarketPriceSnapshotEntity>
    ): MonthlyFinancialReportData {
        val (startMillis, endMillis) = BudgetEngine2.periodBounds(BudgetPeriodType.MONTHLY, monthKey)
        val prevKey = previousMonthKey(monthKey)
        val (prevStart, prevEnd) = BudgetEngine2.periodBounds(BudgetPeriodType.MONTHLY, prevKey)

        val monthTx = transactions.filter {
            it.dateMillis in startMillis..endMillis && !it.isReconciliationAdjustment
        }
        val prevTx = transactions.filter {
            it.dateMillis in prevStart..prevEnd && !it.isReconciliationAdjustment
        }

        val income = monthTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val expense = monthTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val surplus = income - expense
        val savingRate = FinanceCalculator.calculateSavingsRate(income, expense)

        val prevIncome = prevTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val prevExpense = prevTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val incomeDelta = if (prevIncome > 0L) ((income - prevIncome).toDouble() / prevIncome.toDouble()) * 100.0 else null
        val expenseDelta = if (prevExpense > 0L) ((expense - prevExpense).toDouble() / prevExpense.toDouble()) * 100.0 else null

        val catMap = categories.associateBy { it.id }
        val attributed = SplitTransactionEngine.attributeExpensesByCategory(monthTx, splits)
        val topCategories = attributed.entries
            .filter { it.value > 0L }
            .sortedByDescending { it.value }
            .take(6)
            .map { (catId, amt) ->
                val rawName = catId?.let { catMap[it]?.name } ?: "Uncategorized"
                val pct = if (expense > 0L) (amt.toDouble() / expense.toDouble()) * 100.0 else 0.0
                CategorySpendSummary(
                    categoryId = catId,
                    categoryNameId = if (catId == null) "Tanpa Kategori" else localizedCategoryName(rawName, true),
                    categoryNameEn = if (catId == null) "Uncategorized" else localizedCategoryName(rawName, false),
                    amount = amt,
                    sharePercent = pct
                )
            }

        val nwBreakdown = FinanceCalculator.calculateNetWorthBreakdown(accounts, stocks, funds)
        val investIntel = PortfolioAnalyticsEngine.analyzeAdvancedPortfolio(stocks, funds, ledger, snapshots)

        val monthlyRealizedOrDiv = ledger
            .filter { it.isSettled() && it.dateMillis in startMillis..endMillis }
            .sumOf { entry ->
                when (entry.actionType) {
                    InvestmentAction.SELL -> entry.realizedProfitLoss ?: 0L
                    InvestmentAction.DIVIDEND_CASH -> entry.grossAmount
                    else -> 0L
                }
            }

        // Net worth monthly change estimated from operating surplus + net monthly realized/dividend gains
        val netWorthChange = surplus + monthlyRealizedOrDiv

        return MonthlyFinancialReportData(
            monthKey = monthKey,
            totalIncome = income,
            totalExpense = expense,
            surplusOrDeficit = surplus,
            savingRatePercent = savingRate,
            priorMonthIncome = prevIncome,
            priorMonthExpense = prevExpense,
            incomeMomDeltaPercent = incomeDelta,
            expenseMomDeltaPercent = expenseDelta,
            currentNetWorth = nwBreakdown.netWorth,
            netWorthChangeApprox = netWorthChange,
            largestSpendingCategories = topCategories,
            portfolioMarketValue = investIntel.totalCurrentMarketValue,
            portfolioUnrealizedPnl = investIntel.unrealizedPnl,
            monthlyRealizedPnlAndDividends = monthlyRealizedOrDiv,
            transactionCount = monthTx.size
        )
    }

    fun generateMonthlyCsv(report: MonthlyFinancialReportData, isIndonesian: Boolean): String {
        val sb = StringBuilder()
        sb.append(if (isIndonesian) "Bagian,Metrik,Nilai\n" else "Section,Metric,Value\n")
        sb.append("Period,Month,${report.monthKey}\n")
        sb.append("CashFlow,TotalIncome,${report.totalIncome}\n")
        sb.append("CashFlow,TotalExpense,${report.totalExpense}\n")
        sb.append("CashFlow,SurplusOrDeficit,${report.surplusOrDeficit}\n")
        sb.append("CashFlow,SavingRatePercent,${report.savingRatePercent}\n")
        sb.append("NetWorth,CurrentNetWorth,${report.currentNetWorth}\n")
        sb.append("NetWorth,MonthlyNetWorthChange,${report.netWorthChangeApprox}\n")
        sb.append("MoM,PriorMonthIncome,${report.priorMonthIncome}\n")
        sb.append("MoM,PriorMonthExpense,${report.priorMonthExpense}\n")
        sb.append("Investments,PortfolioMarketValue,${report.portfolioMarketValue}\n")
        sb.append("Investments,UnrealizedPnL,${report.portfolioUnrealizedPnl}\n")
        sb.append("Investments,MonthlyRealizedAndDividends,${report.monthlyRealizedPnlAndDividends}\n")
        report.largestSpendingCategories.forEach { cat ->
            val label = if (isIndonesian) cat.categoryNameId else cat.categoryNameEn
            sb.append("TopCategory,\"${label.replace("\"", "\"\"")}\",${cat.amount}\n")
        }
        return sb.toString()
    }

    fun generateMonthlyPdf(
        outputStream: OutputStream,
        report: MonthlyFinancialReportData,
        isIndonesian: Boolean
    ) {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = Color.parseColor("#080A0F")
        canvas.drawRect(0f, 0f, 595f, 104f, paint)
        paint.color = Color.parseColor("#E5C158")
        paint.textSize = 22f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("VELORA MONTHLY REPORT", 36f, 46f, paint)

        paint.color = Color.WHITE
        paint.textSize = 12f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText(
            if (isIndonesian) "Periode Laporan: ${report.monthKey}" else "Reporting Period: ${report.monthKey}",
            36f,
            72f,
            paint
        )

        var y = 138f
        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 13f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val rows = listOf(
            (if (isIndonesian) "Total Pemasukan" else "Total Income") to FinanceCalculator.formatRupiah(report.totalIncome),
            (if (isIndonesian) "Total Pengeluaran" else "Total Expenses") to FinanceCalculator.formatRupiah(report.totalExpense),
            (if (isIndonesian) "Surplus / Defisit" else "Monthly Surplus / Deficit") to FinanceCalculator.formatRupiah(report.surplusOrDeficit),
            (if (isIndonesian) "Rasio Tabungan" else "Saving Rate") to "${report.savingRatePercent}%",
            (if (isIndonesian) "Kekayaan Bersih Saat Ini" else "Current Net Worth") to FinanceCalculator.formatRupiah(report.currentNetWorth),
            (if (isIndonesian) "Perubahan Kekayaan Bulan Ini" else "Monthly Net Worth Change") to FinanceCalculator.formatRupiah(report.netWorthChangeApprox),
            (if (isIndonesian) "Nilai Portofolio Investasi" else "Portfolio Market Value") to FinanceCalculator.formatRupiah(report.portfolioMarketValue),
            (if (isIndonesian) "P&L Belum Terealisasi" else "Unrealized Portfolio P&L") to FinanceCalculator.formatRupiah(report.portfolioUnrealizedPnl),
            (if (isIndonesian) "Realisasi & Dividen Bulan Ini" else "Monthly Realized & Dividends") to FinanceCalculator.formatRupiah(report.monthlyRealizedPnlAndDividends)
        )
        rows.forEach { (k, v) ->
            paint.typeface = Typeface.DEFAULT
            paint.color = Color.DKGRAY
            canvas.drawText(k, 36f, y, paint)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = Color.parseColor("#0F172A")
            canvas.drawText(v, 360f, y, paint)
            y += 26f
        }

        y += 14f
        paint.textSize = 14f
        paint.color = Color.parseColor("#0F172A")
        canvas.drawText(
            if (isIndonesian) "Kategori Pengeluaran Terbesar" else "Largest Spending Categories",
            36f,
            y,
            paint
        )
        y += 22f
        paint.textSize = 11f
        paint.typeface = Typeface.DEFAULT
        report.largestSpendingCategories.forEach { cat ->
            val label = if (isIndonesian) cat.categoryNameId else cat.categoryNameEn
            canvas.drawText("$label (${cat.sharePercent.roundToLong()}%)", 42f, y, paint)
            canvas.drawText(FinanceCalculator.formatRupiah(cat.amount), 360f, y, paint)
            y += 22f
        }

        doc.finishPage(page)
        doc.writeTo(outputStream)
        doc.close()
    }

    private fun previousMonthKey(monthKey: String): String {
        val (start, _) = BudgetEngine2.periodBounds(BudgetPeriodType.MONTHLY, monthKey)
        val cal = Calendar.getInstance().apply {
            timeInMillis = start
            add(Calendar.MONTH, -1)
        }
        return SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
    }
}
