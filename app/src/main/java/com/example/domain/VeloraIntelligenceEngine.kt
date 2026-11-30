package com.example.domain

import com.example.data.model.AccountEntity
import com.example.data.model.BillEntity
import com.example.data.model.BillPaymentEntity
import com.example.data.model.BillStatus
import com.example.data.model.BudgetEntity
import com.example.data.model.CashFlowHorizon
import com.example.data.model.CategoryEntity
import com.example.data.model.MarketPriceSnapshotEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.InvestmentTransactionEntity
import com.example.ui.localization.localizedCategoryName
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToLong

data class CalculationBreakdown(
    val formulaLabel: String,
    val steps: List<String>,
    val dataPeriodLabel: String,
    val isEstimate: Boolean = false
)

data class IntelligenceInsightItem(
    val id: String,
    val title: String,
    val headlineMetric: String,
    val explanation: String,
    val severity: String, // "INFO", "SUCCESS", "WARNING"
    val breakdown: CalculationBreakdown
)

data class IntelligenceAnswer(
    val question: String,
    val directAnswer: String,
    val breakdown: CalculationBreakdown,
    val followUpPrompts: List<String>,
    val usedGeminiEnhancement: Boolean = false
)

data class WealthContextSnapshot(
    val netWorth: Long,
    val liquidBalance: Long,
    val totalLiabilities: Long,
    val investmentMarketValue: Long,
    val monthlyIncome: Long,
    val monthlyExpense: Long,
    val monthlySurplus: Long,
    val savingsRatePercent: Int,
    val weeklyExpense: Long,
    val topCategoryName: String?,
    val topCategoryAmount: Long,
    val categoryTotalsThisMonth: List<Pair<String, Long>>,
    val unusualSpikeCategory: String?,
    val unusualSpikeRatio: Double?,
    val upcomingBillsTotal: Long,
    val upcomingBillsCount: Int,
    val cashFlow30DayEndBalance: Long,
    val cashFlow30DayMinBalance: Long,
    val safetyBufferAmount: Long,
    val portfolioXirrPercent: Double?,
    val portfolioConcentrationLevel: ConcentrationRiskLevel,
    val primaryGoalTitle: String?,
    val primaryGoalRemaining: Long
) {
    fun toGroundedPromptSummary(isIndonesian: Boolean): String {
        val fmt = { v: Long -> FinanceCalculator.formatRupiah(v) }
        return buildString {
            appendLine("=== VERIFIED VELORA LOCAL DATABASE SNAPSHOT (DO NOT ALTER NUMBERS) ===")
            appendLine("Net Worth: ${fmt(netWorth)}")
            appendLine("Liquid Cash & Bank/E-Wallet: ${fmt(liquidBalance)}")
            appendLine("Total Liabilities: ${fmt(totalLiabilities)}")
            appendLine("Investment Portfolio Market Value: ${fmt(investmentMarketValue)}")
            appendLine("Current Month Income: ${fmt(monthlyIncome)}")
            appendLine("Current Month Expense (excl. transfers/debt/investments): ${fmt(monthlyExpense)}")
            appendLine("Current Month Surplus: ${fmt(monthlySurplus)} (Savings Rate: $savingsRatePercent%)")
            appendLine("Trailing 7-Day Expense: ${fmt(weeklyExpense)}")
            appendLine("Safety Cash Buffer: ${fmt(safetyBufferAmount)}")
            appendLine("30-Day Projected End Balance (Estimate): ${fmt(cashFlow30DayEndBalance)} (Min: ${fmt(cashFlow30DayMinBalance)})")
            appendLine("Active Unpaid Monthly Bills Estimate: ${fmt(upcomingBillsTotal)} across $upcomingBillsCount active bill(s)")
            if (categoryTotalsThisMonth.isNotEmpty()) {
                appendLine("Top Spending Categories This Month: " + categoryTotalsThisMonth.take(5).joinToString(", ") { "${it.first}=${fmt(it.second)}" })
            }
            if (unusualSpikeCategory != null && unusualSpikeRatio != null) {
                appendLine("Spending Anomaly Detected: $unusualSpikeCategory is ${String.format(Locale.US, "%.1f", unusualSpikeRatio)}x trailing 3-month average")
            }
            if (portfolioXirrPercent != null) {
                appendLine("Portfolio XIRR: ${String.format(Locale.US, "%.2f", portfolioXirrPercent)}% p.a. (Concentration: $portfolioConcentrationLevel)")
            }
            if (primaryGoalTitle != null) {
                appendLine("Primary Goal '$primaryGoalTitle' Remaining: ${fmt(primaryGoalRemaining)}")
            }
            appendLine("Language required: ${if (isIndonesian) "Indonesian" else "English"}")
        }
    }
}

object VeloraIntelligenceEngine {

    private const val DAY_MS = 86_400_000L

    fun buildWealthContext(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        budgets: List<BudgetEntity>,
        bills: List<BillEntity>,
        billPayments: List<BillPaymentEntity>,
        goals: List<SavingsGoalEntity>,
        stocks: List<StockHoldingEntity>,
        funds: List<MutualFundHoldingEntity>,
        ledger: List<InvestmentTransactionEntity>,
        snapshots: List<MarketPriceSnapshotEntity>,
        safetyBufferAmount: Long = 0L,
        referenceNowMillis: Long = System.currentTimeMillis(),
        isIndonesian: Boolean = true
    ): WealthContextSnapshot {
        val liquid = FinanceCalculator.calculateLiquidMoney(accounts)
        val liab = FinanceCalculator.calculateTotalLiabilities(accounts)
        val stockVal = FinanceCalculator.calculateStockMarketValue(stocks)
        val fundVal = FinanceCalculator.calculateMutualFundMarketValue(funds)
        val investVal = stockVal + fundVal
        val netWorth = FinanceCalculator.calculateTotalNetWorth(liquid, stockVal, fundVal, liab)

        val cal = Calendar.getInstance().apply { timeInMillis = referenceNowMillis }
        val curMonth = cal.get(Calendar.MONTH)
        val curYear = cal.get(Calendar.YEAR)

        val monthTx = transactions.filter { tx ->
            cal.timeInMillis = tx.dateMillis
            cal.get(Calendar.MONTH) == curMonth && cal.get(Calendar.YEAR) == curYear
        }
        val monthIncome = monthTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val monthExpenses = monthTx.filter { it.type == TransactionType.EXPENSE }
        val monthExpenseTotal = monthExpenses.sumOf { it.amount }
        val monthSurplus = monthIncome - monthExpenseTotal
        val savingsRate = FinanceCalculator.calculateSavingsRate(monthIncome, monthExpenseTotal)

        val weekStart = referenceNowMillis - 7L * DAY_MS
        val weekExpense = transactions.filter {
            it.type == TransactionType.EXPENSE && it.dateMillis in weekStart..referenceNowMillis
        }.sumOf { it.amount }

        val catMap = categories.associateBy { it.id }
        val categoryTotals = monthExpenses
            .groupBy { it.categoryId }
            .map { (catId, list) ->
                val rawName = catMap[catId]?.name
                val name = if (rawName != null) localizedCategoryName(rawName, isIndonesian)
                else if (isIndonesian) "Lainnya" else "Other"
                name to list.sumOf { it.amount }
            }
            .sortedByDescending { it.second }

        val topCat = categoryTotals.firstOrNull()

        // Detect anomaly vs trailing 90 days (excluding current month)
        val monthStartCal = Calendar.getInstance().apply {
            timeInMillis = referenceNowMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val currentMonthStartMillis = monthStartCal.timeInMillis
        val trailing90Start = currentMonthStartMillis - 90L * DAY_MS
        val priorExpenses = transactions.filter {
            it.type == TransactionType.EXPENSE && it.dateMillis in trailing90Start until currentMonthStartMillis
        }
        var spikeCat: String? = null
        var spikeRatio: Double? = null
        if (priorExpenses.isNotEmpty() && categoryTotals.isNotEmpty()) {
            val priorMonthlyAvgByCat = priorExpenses
                .groupBy { it.categoryId }
                .mapValues { (_, list) -> list.sumOf { it.amount }.toDouble() / 3.0 }
            for ((catId, list) in monthExpenses.groupBy { it.categoryId }) {
                val curTotal = list.sumOf { it.amount }.toDouble()
                val avg = priorMonthlyAvgByCat[catId] ?: 0.0
                if (avg > 50_000.0 && curTotal > avg * 1.35) {
                    val ratio = curTotal / avg
                    if (spikeRatio == null || ratio > spikeRatio) {
                        val rawName = catMap[catId]?.name
                        spikeCat = if (rawName != null) localizedCategoryName(rawName, isIndonesian)
                        else if (isIndonesian) "Lainnya" else "Other"
                        spikeRatio = ratio
                    }
                }
            }
        }

        val billSummary = BillTrackerEngine.summarize(bills, referenceNowMillis)
        val cashFlow30 = CashFlowSimulatorEngine.project(
            horizon = CashFlowHorizon.DAYS_30,
            accounts = accounts,
            transactions = transactions,
            bills = bills,
            billPayments = billPayments,
            goals = goals,
            safetyBufferAmount = safetyBufferAmount,
            referenceNowMillis = referenceNowMillis,
            isIndonesian = isIndonesian
        )

        val advInv = PortfolioAnalyticsEngine.analyzeAdvancedPortfolio(
            stocks = stocks,
            funds = funds,
            ledger = ledger,
            snapshots = snapshots,
            nowMillis = referenceNowMillis
        )

        val primaryGoal = goals.firstOrNull { it.targetAmount > it.currentSavedAmount } ?: goals.firstOrNull()
        val goalRemaining = primaryGoal?.let { (it.targetAmount - it.currentSavedAmount).coerceAtLeast(0L) } ?: 0L

        return WealthContextSnapshot(
            netWorth = netWorth,
            liquidBalance = liquid,
            totalLiabilities = liab,
            investmentMarketValue = investVal,
            monthlyIncome = monthIncome,
            monthlyExpense = monthExpenseTotal,
            monthlySurplus = monthSurplus,
            savingsRatePercent = savingsRate,
            weeklyExpense = weekExpense,
            topCategoryName = topCat?.first,
            topCategoryAmount = topCat?.second ?: 0L,
            categoryTotalsThisMonth = categoryTotals,
            unusualSpikeCategory = spikeCat,
            unusualSpikeRatio = spikeRatio,
            upcomingBillsTotal = billSummary.totalMonthlyRecurringEstimate,
            upcomingBillsCount = billSummary.activeCount,
            cashFlow30DayEndBalance = cashFlow30.projectedEndBalance,
            cashFlow30DayMinBalance = cashFlow30.minimumProjectedBalance,
            safetyBufferAmount = safetyBufferAmount,
            portfolioXirrPercent = advInv.xirrPercent,
            portfolioConcentrationLevel = advInv.concentrationLevel,
            primaryGoalTitle = primaryGoal?.title,
            primaryGoalRemaining = goalRemaining
        )
    }

    fun generatePersonalizedInsights(
        context: WealthContextSnapshot,
        isIndonesian: Boolean
    ): List<IntelligenceInsightItem> {
        val fmt = { v: Long -> FinanceCalculator.formatRupiah(v) }
        val items = mutableListOf<IntelligenceInsightItem>()

        if (context.topCategoryName != null && context.topCategoryAmount > 0L) {
            val pct = if (context.monthlyExpense > 0L) {
                ((context.topCategoryAmount.toDouble() / context.monthlyExpense.toDouble()) * 100.0).roundToLong()
            } else 0L
            items.add(
                IntelligenceInsightItem(
                    id = "top_spend",
                    title = if (isIndonesian) "Kategori Pengeluaran Terbesar" else "Top Spending Driver",
                    headlineMetric = "${context.topCategoryName} • ${fmt(context.topCategoryAmount)}",
                    explanation = if (isIndonesian) {
                        "Menyumbang $pct% dari total pengeluaran bulan ini (${fmt(context.monthlyExpense)})."
                    } else {
                        "Accounts for $pct% of your spending this month (${fmt(context.monthlyExpense)})."
                    },
                    severity = "INFO",
                    breakdown = CalculationBreakdown(
                        formulaLabel = if (isIndonesian) "Jumlah Pengeluaran Kategori / Total Pengeluaran Bulan Ini" else "Category Expense / Total Monthly Expense",
                        steps = listOf(
                            "${context.topCategoryName}: ${fmt(context.topCategoryAmount)}",
                            "${if (isIndonesian) "Total pengeluaran bulan ini" else "Monthly expense"}: ${fmt(context.monthlyExpense)}",
                            "${if (isIndonesian) "Porsi" else "Share"}: $pct%"
                        ),
                        dataPeriodLabel = if (isIndonesian) "Bulan berjalan (transaksi EXPENSE)" else "Current month (EXPENSE only)",
                        isEstimate = false
                    )
                )
            )
        }

        if (context.unusualSpikeCategory != null && context.unusualSpikeRatio != null) {
            val ratioText = String.format(Locale.US, "%.1fx", context.unusualSpikeRatio)
            items.add(
                IntelligenceInsightItem(
                    id = "spending_anomaly",
                    title = if (isIndonesian) "Deteksi Pola Pengeluaran Tidak Biasa" else "Unusual Spending Spike Detected",
                    headlineMetric = "${context.unusualSpikeCategory} ($ratioText)",
                    explanation = if (isIndonesian) {
                        "Pengeluaran pada ${context.unusualSpikeCategory} lebih tinggi $ratioText dibanding rata-rata 3 bulan terakhir."
                    } else {
                        "Spending in ${context.unusualSpikeCategory} is $ratioText above your trailing 3-month monthly average."
                    },
                    severity = "WARNING",
                    breakdown = CalculationBreakdown(
                        formulaLabel = if (isIndonesian) "Pengeluaran Bulan Ini / Rata-rata 3 Bulan Terakhir" else "Current Month Spend / 3-Month Avg",
                        steps = listOf(
                            "${if (isIndonesian) "Rasio kenaikan" else "Spike ratio"}: $ratioText (> 1.35x threshold)",
                            if (isIndonesian) "Rekomendasi: evaluasi pos ini untuk potensi penghematan." else "Recommendation: review discretionary purchases in this category."
                        ),
                        dataPeriodLabel = if (isIndonesian) "Perbandingan 90 hari historis" else "Trailing 90-day baseline",
                        isEstimate = false
                    )
                )
            )
        }

        // Potential savings recommendation based on surplus or top category
        val suggestedMonthlyCut = if (context.topCategoryAmount > 0L) (context.topCategoryAmount * 0.15).roundToLong() else 0L
        if (context.monthlyIncome > 0L || suggestedMonthlyCut > 0L) {
            val savingsHealthy = context.savingsRatePercent >= 20
            items.add(
                IntelligenceInsightItem(
                    id = "savings_opportunity",
                    title = if (isIndonesian) "Rekomendasi Optimasi Tabungan" else "Savings Optimization Potential",
                    headlineMetric = if (savingsHealthy) "${context.savingsRatePercent}% Savings Rate"
                    else "+${fmt(suggestedMonthlyCut)} / bln",
                    explanation = if (isIndonesian) {
                        if (savingsHealthy) "Rasio tabungan Anda ${context.savingsRatePercent}% sudah melampaui tolok ukur sehat 20%."
                        else "Efisiensi 15% pada ${context.topCategoryName ?: "pengeluaran"} berpotensi menambah tabungan ${fmt(suggestedMonthlyCut)}/bulan."
                    } else {
                        if (savingsHealthy) "Your ${context.savingsRatePercent}% savings rate exceeds the 20% healthy benchmark."
                        else "Trimming 15% from ${context.topCategoryName ?: "discretionary spend"} could free ${fmt(suggestedMonthlyCut)}/month."
                    },
                    severity = if (savingsHealthy) "SUCCESS" else "INFO",
                    breakdown = CalculationBreakdown(
                        formulaLabel = if (isIndonesian) "(Pemasukan - Pengeluaran) / Pemasukan" else "(Income - Expense) / Income",
                        steps = listOf(
                            "${if (isIndonesian) "Pemasukan" else "Income"}: ${fmt(context.monthlyIncome)}",
                            "${if (isIndonesian) "Pengeluaran" else "Expense"}: ${fmt(context.monthlyExpense)}",
                            "${if (isIndonesian) "Surplus" else "Surplus"}: ${fmt(context.monthlySurplus)} (${context.savingsRatePercent}%)"
                        ),
                        dataPeriodLabel = if (isIndonesian) "Bulan berjalan" else "Current month",
                        isEstimate = !savingsHealthy
                    )
                )
            )
        }

        if (context.investmentMarketValue > 0L) {
            val xirrStr = context.portfolioXirrPercent?.let { "${String.format(Locale.US, "%.2f", it)}% p.a." }
                ?: if (isIndonesian) "Riwayat belum cukup" else "Insufficient history"
            items.add(
                IntelligenceInsightItem(
                    id = "portfolio_intel",
                    title = if (isIndonesian) "Ringkasan Cerdas Portofolio" else "Portfolio Risk & Return",
                    headlineMetric = "${fmt(context.investmentMarketValue)} • XIRR $xirrStr",
                    explanation = if (isIndonesian) {
                        "Tingkat konsentrasi portofolio saat ini berada pada level ${context.portfolioConcentrationLevel.name}."
                    } else {
                        "Portfolio concentration risk is currently rated ${context.portfolioConcentrationLevel.name}."
                    },
                    severity = if (context.portfolioConcentrationLevel == ConcentrationRiskLevel.HIGH) "WARNING" else "SUCCESS",
                    breakdown = CalculationBreakdown(
                        formulaLabel = "XIRR + Herfindahl-Hirschman Index (HHI)",
                        steps = listOf(
                            "${if (isIndonesian) "Nilai Pasar" else "Market Value"}: ${fmt(context.investmentMarketValue)}",
                            "XIRR: $xirrStr",
                            "${if (isIndonesian) "Konsentrasi" else "Concentration"}: ${context.portfolioConcentrationLevel.name}"
                        ),
                        dataPeriodLabel = if (isIndonesian) "Data real ledger & snapshot" else "Live ledger & snapshots",
                        isEstimate = false
                    )
                )
            )
        }

        return items
    }

    fun answerQuestion(
        question: String,
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        budgets: List<BudgetEntity>,
        bills: List<BillEntity>,
        billPayments: List<BillPaymentEntity>,
        goals: List<SavingsGoalEntity>,
        stocks: List<StockHoldingEntity>,
        funds: List<MutualFundHoldingEntity>,
        ledger: List<InvestmentTransactionEntity>,
        snapshots: List<MarketPriceSnapshotEntity>,
        safetyBufferAmount: Long = 0L,
        referenceNowMillis: Long = System.currentTimeMillis(),
        isIndonesian: Boolean = true
    ): IntelligenceAnswer {
        val ctx = buildWealthContext(
            accounts, transactions, categories, budgets, bills, billPayments,
            goals, stocks, funds, ledger, snapshots, safetyBufferAmount, referenceNowMillis, isIndonesian
        )
        val qLower = question.lowercase(Locale.getDefault())
        val fmt = { v: Long -> FinanceCalculator.formatRupiah(v) }
        val followUps = defaultFollowUpQuestions(isIndonesian)

        // 1. Affordability query ("can I afford", "mampu beli", "bisa beli", "laptop", etc.)
        if (qLower.contains("afford") || qLower.contains("beli") || qLower.contains("mampu") || qLower.contains("cukup")) {
            val targetAmount = extractRupiahAmount(question) ?: 0L
            if (targetAmount > 0L) {
                val postPurchaseLiquid = ctx.liquidBalance - targetAmount
                val post30DayMin = ctx.cashFlow30DayMinBalance - targetAmount
                val comfortable = postPurchaseLiquid >= ctx.safetyBufferAmount && post30DayMin >= 0L
                val answer = if (isIndonesian) {
                    val statusText = if (comfortable) {
                        "Ya, secara likuiditas Anda mampu membeli senilai ${fmt(targetAmount)} tanpa mengganggu saldo negatif 30 hari ke depan."
                    } else if (postPurchaseLiquid >= 0L) {
                        "Saldo saat ini cukup, namun pembelian ${fmt(targetAmount)} berisiko menekan kas di bawah batas aman atau tagihan 30 hari ke depan (proyeksi minimum: ${fmt(post30DayMin)})."
                    } else {
                        "Belum disarankan secara tunai: saldo likuid Anda (${fmt(ctx.liquidBalance)}) kurang ${fmt(-postPurchaseLiquid)} dari ${fmt(targetAmount)}."
                    }
                    statusText
                } else {
                    if (comfortable) {
                        "Yes — your liquid balance (${fmt(ctx.liquidBalance)}) covers ${fmt(targetAmount)} while keeping your 30-day projected minimum balance positive (${fmt(post30DayMin)})."
                    } else if (postPurchaseLiquid >= 0L) {
                        "Tight liquidity warning: while current cash covers ${fmt(targetAmount)}, your 30-day projected minimum balance drops to ${fmt(post30DayMin)} after scheduled bills."
                    } else {
                        "Not advisable in cash right now: your liquid balance (${fmt(ctx.liquidBalance)}) is ${fmt(-postPurchaseLiquid)} short of ${fmt(targetAmount)}."
                    }
                }
                return IntelligenceAnswer(
                    question = question,
                    directAnswer = answer,
                    breakdown = CalculationBreakdown(
                        formulaLabel = if (isIndonesian) "Saldo Likuid - Harga Pembelian - Tagihan 30 Hari" else "Liquid Balance - Purchase - 30d Bills",
                        steps = listOf(
                            "${if (isIndonesian) "Saldo Likuid Saat Ini" else "Current Liquid Cash"}: ${fmt(ctx.liquidBalance)}",
                            "${if (isIndonesian) "Harga Target Pembelian" else "Target Purchase"}: -${fmt(targetAmount)}",
                            "${if (isIndonesian) "Sisa Likuid Segera" else "Immediate Post-Purchase"}: ${fmt(postPurchaseLiquid)}",
                            "${if (isIndonesian) "Proyeksi Minimum 30 Hari (Estimasi)" else "Projected 30-Day Minimum (Estimate)"}: ${fmt(post30DayMin)}"
                        ),
                        dataPeriodLabel = if (isIndonesian) "Saldo nyata + proyeksi 30 hari" else "Live balance + 30d projection",
                        isEstimate = true
                    ),
                    followUpPrompts = followUps
                )
            }
        }

        // 2. Savings Goal Pace query ("if I save", "kapan tercapai", "target", "goal")
        if ((qLower.contains("save") || qLower.contains("nabung") || qLower.contains("simpan") || qLower.contains("goal") || qLower.contains("target")) && extractRupiahAmount(question) != null) {
            val monthlySave = extractRupiahAmount(question)!!.coerceAtLeast(1L)
            val goal = goals.firstOrNull { it.targetAmount > it.currentSavedAmount }
            val remaining = goal?.let { (it.targetAmount - it.currentSavedAmount).coerceAtLeast(0L) } ?: (monthlySave * 12L)
            val months = ceil(remaining.toDouble() / monthlySave.toDouble()).toInt().coerceAtLeast(1)
            val goalLabel = goal?.title ?: if (isIndonesian) "Target 12x Setoran" else "12-Month Milestone"
            val answer = if (isIndonesian) {
                if (goal != null) {
                    "Dengan menyisihkan ${fmt(monthlySave)}/bulan, sisa kekurangan target '${goal.title}' sebesar ${fmt(remaining)} diperkirakan tercapai dalam ~$months bulan."
                } else {
                    "Dengan menabung ${fmt(monthlySave)}/bulan, dalam 12 bulan Anda akan mengumpulkan ${fmt(monthlySave * 12L)}."
                }
            } else {
                if (goal != null) {
                    "Saving ${fmt(monthlySave)}/month clears the remaining ${fmt(remaining)} on '${goal.title}' in approximately $months month(s)."
                } else {
                    "Saving ${fmt(monthlySave)}/month accumulates ${fmt(monthlySave * 12L)} over 12 months."
                }
            }
            return IntelligenceAnswer(
                question = question,
                directAnswer = answer,
                breakdown = CalculationBreakdown(
                    formulaLabel = if (isIndonesian) "Sisa Kekurangan Target / Setoran Bulanan" else "Remaining Goal / Monthly Saving",
                    steps = listOf(
                        "${if (isIndonesian) "Target" else "Goal"}: $goalLabel",
                        "${if (isIndonesian) "Sisa dibutuhkan" else "Remaining needed"}: ${fmt(remaining)}",
                        "${if (isIndonesian) "Setoran simulasi" else "Simulated contribution"}: ${fmt(monthlySave)} / ${if (isIndonesian) "bulan" else "month"}",
                        "${if (isIndonesian) "Estimasi waktu" else "Estimated duration"}: $months ${if (isIndonesian) "bulan" else "month(s)"}"
                    ),
                    dataPeriodLabel = if (isIndonesian) "Estimasi proyeksi target" else "Goal pace estimate",
                    isEstimate = true
                ),
                followUpPrompts = followUps
            )
        }

        // 3. Specific category / weekly food spending query
        if (qLower.contains("food") || qLower.contains("makan") || qLower.contains("week") || qLower.contains("minggu")) {
            val isWeekly = qLower.contains("week") || qLower.contains("minggu")
            val windowStart = if (isWeekly) referenceNowMillis - 7L * DAY_MS else {
                Calendar.getInstance().apply {
                    timeInMillis = referenceNowMillis
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                }.timeInMillis
            }
            val windowExpenses = transactions.filter {
                it.type == TransactionType.EXPENSE && it.dateMillis in windowStart..referenceNowMillis
            }
            val foodCatIds = categories.filter {
                it.name.contains("food", ignoreCase = true) || it.name.contains("makan", ignoreCase = true)
            }.map { it.id }.toSet()

            val targetExpenses = if (qLower.contains("food") || qLower.contains("makan")) {
                windowExpenses.filter { it.categoryId in foodCatIds || it.title.contains("makan", true) || it.title.contains("kopi", true) || it.title.contains("food", true) }
            } else {
                windowExpenses
            }
            val total = targetExpenses.sumOf { it.amount }
            val periodLabel = if (isWeekly) {
                if (isIndonesian) "7 hari terakhir" else "Last 7 days"
            } else {
                if (isIndonesian) "Bulan ini" else "This month"
            }
            val scopeLabel = if (qLower.contains("food") || qLower.contains("makan")) {
                if (isIndonesian) "Makanan & Minuman" else "Food & Dining"
            } else {
                if (isIndonesian) "Total Pengeluaran" else "Total Spending"
            }
            val answer = if (isIndonesian) {
                "$scopeLabel ($periodLabel): ${fmt(total)} dari ${targetExpenses.size} transaksi pengeluaran."
            } else {
                "$scopeLabel ($periodLabel): ${fmt(total)} across ${targetExpenses.size} expense transaction(s)."
            }
            return IntelligenceAnswer(
                question = question,
                directAnswer = answer,
                breakdown = CalculationBreakdown(
                    formulaLabel = if (isIndonesian) "Akumulasi Transaksi EXPENSE Terfilter" else "Sum of Filtered EXPENSE Transactions",
                    steps = listOf(
                        "${if (isIndonesian) "Periode" else "Period"}: $periodLabel",
                        "${if (isIndonesian) "Jumlah transaksi" else "Transactions matched"}: ${targetExpenses.size}",
                        "Total: ${fmt(total)}"
                    ),
                    dataPeriodLabel = periodLabel,
                    isEstimate = false
                ),
                followUpPrompts = followUps
            )
        }

        // 4. Net worth / investment / balance query
        if (qLower.contains("net worth") || qLower.contains("kekayaan") || qLower.contains("invest") || qLower.contains("saldo") || qLower.contains("balance")) {
            val answer = if (isIndonesian) {
                "Kekayaan bersih Anda saat ini ${fmt(ctx.netWorth)} (Kas & Bank ${fmt(ctx.liquidBalance)} + Investasi ${fmt(ctx.investmentMarketValue)} - Hutang ${fmt(ctx.totalLiabilities)})."
            } else {
                "Your current Net Worth is ${fmt(ctx.netWorth)} (Liquid Cash ${fmt(ctx.liquidBalance)} + Investments ${fmt(ctx.investmentMarketValue)} - Liabilities ${fmt(ctx.totalLiabilities)})."
            }
            return IntelligenceAnswer(
                question = question,
                directAnswer = answer,
                breakdown = CalculationBreakdown(
                    formulaLabel = "Net Worth = Liquid + Investments - Liabilities",
                    steps = listOf(
                        "${if (isIndonesian) "Kas Likuid" else "Liquid Cash"}: ${fmt(ctx.liquidBalance)}",
                        "${if (isIndonesian) "Portofolio Investasi" else "Investment Portfolio"}: ${fmt(ctx.investmentMarketValue)}",
                        "${if (isIndonesian) "Total Liabilitas" else "Total Liabilities"}: -${fmt(ctx.totalLiabilities)}",
                        "Net Worth: ${fmt(ctx.netWorth)}"
                    ),
                    dataPeriodLabel = if (isIndonesian) "Saldo nyata saat ini" else "Live database snapshot",
                    isEstimate = false
                ),
                followUpPrompts = followUps
            )
        }

        // 5. Default / "Where did my money go this month?" comprehensive summary
        val topBreakdownLines = ctx.categoryTotalsThisMonth.take(3).mapIndexed { idx, (name, amt) ->
            "${idx + 1}. $name: ${fmt(amt)}"
        }.ifEmpty {
            listOf(if (isIndonesian) "Belum ada transaksi pengeluaran bulan ini." else "No expense transactions recorded this month.")
        }
        val answer = if (isIndonesian) {
            if (ctx.topCategoryName != null) {
                "Bulan ini total pengeluaran Anda ${fmt(ctx.monthlyExpense)} vs pemasukan ${fmt(ctx.monthlyIncome)}. Pos terbesar adalah ${ctx.topCategoryName} (${fmt(ctx.topCategoryAmount)})."
            } else {
                "Bulan ini Anda mencatat pemasukan ${fmt(ctx.monthlyIncome)} dan pengeluaran ${fmt(ctx.monthlyExpense)}, dengan saldo likuid ${fmt(ctx.liquidBalance)}."
            }
        } else {
            if (ctx.topCategoryName != null) {
                "This month you spent ${fmt(ctx.monthlyExpense)} against ${fmt(ctx.monthlyIncome)} income. Your largest category is ${ctx.topCategoryName} (${fmt(ctx.topCategoryAmount)})."
            } else {
                "This month you recorded ${fmt(ctx.monthlyIncome)} income and ${fmt(ctx.monthlyExpense)} expense, with ${fmt(ctx.liquidBalance)} liquid cash."
            }
        }
        return IntelligenceAnswer(
            question = question,
            directAnswer = answer,
            breakdown = CalculationBreakdown(
                formulaLabel = if (isIndonesian) "Ringkasan Arus Kas & Kategori Bulan Ini" else "Monthly Cash Flow & Category Breakdown",
                steps = listOf(
                    "${if (isIndonesian) "Pemasukan" else "Income"}: ${fmt(ctx.monthlyIncome)}",
                    "${if (isIndonesian) "Pengeluaran" else "Expense"}: ${fmt(ctx.monthlyExpense)}",
                    "${if (isIndonesian) "Surplus" else "Surplus"}: ${fmt(ctx.monthlySurplus)}"
                ) + topBreakdownLines,
                dataPeriodLabel = if (isIndonesian) "Bulan berjalan" else "Current month",
                isEstimate = false
            ),
            followUpPrompts = followUps
        )
    }

    fun defaultFollowUpQuestions(isIndonesian: Boolean): List<String> {
        return if (isIndonesian) {
            listOf(
                "Kemana sebagian besar uang saya bulan ini?",
                "Berapa pengeluaran makan saya minggu ini?",
                "Apakah saya mampu membeli laptop seharga Rp12 juta?",
                "Jika saya menabung Rp500 ribu per bulan, kapan target saya tercapai?"
            )
        } else {
            listOf(
                "Where did most of my money go this month?",
                "How much did I spend on food this week?",
                "Can I afford to buy a laptop worth Rp12 million?",
                "If I save Rp500,000 every month, when will I reach my goal?"
            )
        }
    }

    /**
     * Extracts IDR monetary values from natural language strings like "Rp12 juta", "12jt", "Rp500.000", "500rb".
     */
    fun extractRupiahAmount(input: String): Long? {
        val normalized = input.lowercase(Locale.getDefault())
            .replace("rp", " ")
            .replace("idr", " ")
        val regex = Regex("""(\d+(?:[.,]\d+)?)\s*(juta|jt|million|mil|m|ribu|rb|k)?""")
        val matches = regex.findAll(normalized).toList()
        var best: Long? = null
        for (match in matches) {
            val rawNum = match.groupValues[1]
            val suffix = match.groupValues[2]
            val parsedNum = if (suffix.isNotEmpty()) {
                LocaleNumberParser.parseDoubleAmount(rawNum)
            } else {
                // Plain number with thousand separators like 500.000 or 12000000
                rawNum.replace(".", "").replace(",", "").toDoubleOrNull()
            } ?: continue

            val multiplier = when (suffix) {
                "juta", "jt", "million", "mil", "m" -> 1_000_000.0
                "ribu", "rb", "k" -> 1_000.0
                else -> 1.0
            }
            val value = (parsedNum * multiplier).roundToLong()
            if (value >= 1_000L && (best == null || value > best)) {
                best = value
            }
        }
        return best
    }
}
