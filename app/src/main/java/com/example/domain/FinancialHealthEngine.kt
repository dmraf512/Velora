package com.example.domain

import com.example.data.model.AccountEntity
import com.example.data.model.BillEntity
import com.example.data.model.BillPaymentEntity
import com.example.data.model.BillStatus
import com.example.data.model.BudgetEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import java.util.Calendar
import kotlin.math.roundToInt

enum class IndicatorStatus {
    ACTUAL_DATA,
    NOT_APPLICABLE
}

enum class HealthGrade {
    EXCELLENT,
    GOOD,
    FAIR,
    NEEDS_ATTENTION,
    INSUFFICIENT_DATA
}

data class HealthIndicatorBreakdown(
    val id: String,
    val title: String,
    val nominalWeightPct: Int,
    val effectiveWeightPct: Int,
    val score: Int?, // 0..100 when ACTUAL_DATA, null when NOT_APPLICABLE
    val status: IndicatorStatus,
    val metricSummary: String,
    val formulaExplanation: String
)

data class FinancialHealthReport(
    val overallScore: Int?, // 0..100 or null when no applicable data exists
    val grade: HealthGrade,
    val indicators: List<HealthIndicatorBreakdown>,
    val activeWeightTotal: Int,
    val actionRecommendations: List<String>,
    val disclaimer: String
)

object FinancialHealthEngine {

    fun evaluate(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        bills: List<BillEntity>,
        billPayments: List<BillPaymentEntity>,
        referenceNowMillis: Long = System.currentTimeMillis(),
        isIndonesian: Boolean = true
    ): FinancialHealthReport {
        val cal = Calendar.getInstance().apply { timeInMillis = referenceNowMillis }
        val curMonth = cal.get(Calendar.MONTH)
        val curYear = cal.get(Calendar.YEAR)
        val curMonthKey = "%04d-%02d".format(curYear, curMonth + 1)

        val monthTxs = transactions.filter { tx ->
            cal.timeInMillis = tx.dateMillis
            cal.get(Calendar.MONTH) == curMonth && cal.get(Calendar.YEAR) == curYear
        }

        val monthlyIncome = monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val monthlyExpense = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }

        // 1. Cash Flow Balance (nominal 25%)
        val cashFlowRaw: Pair<Int?, String> = if (monthlyIncome == 0L && monthlyExpense == 0L) {
            null to (if (isIndonesian) "Belum ada arus kas bulan ini" else "No cash flow recorded this month")
        } else if (monthlyIncome <= 0L) {
            25 to (if (isIndonesian) "Pengeluaran ${FinanceCalculator.formatRupiah(monthlyExpense)} tanpa pemasukan bulan ini" else "Expenses ${FinanceCalculator.formatRupiah(monthlyExpense)} with zero recorded income this month")
        } else {
            val ratio = (monthlyIncome - monthlyExpense).toDouble() / monthlyIncome.toDouble()
            val score = when {
                ratio >= 0.30 -> 100
                ratio >= 0.10 -> 80 + (((ratio - 0.10) / 0.20) * 20.0).roundToInt()
                ratio >= 0.0 -> 60 + ((ratio / 0.10) * 20.0).roundToInt()
                else -> (60.0 + ratio * 80.0).roundToInt().coerceIn(0, 59)
            }
            val summary = "${FinanceCalculator.formatRupiah(monthlyIncome)} - ${FinanceCalculator.formatRupiah(monthlyExpense)}"
            score to summary
        }

        // 2. Budget Discipline (nominal 25%)
        val activeBudgets = budgets.filter { it.monthYear == curMonthKey && it.limitAmount > 0L }
        val budgetRaw: Pair<Int?, String> = if (activeBudgets.isEmpty()) {
            null to (if (isIndonesian) "Belum ada anggaran bulanan aktif" else "No active monthly budgets set")
        } else {
            val ratios = activeBudgets.map { b ->
                val spent = monthTxs.filter { it.type == TransactionType.EXPENSE && it.categoryId == b.categoryId }.sumOf { it.amount }
                spent.toDouble() / b.limitAmount.toDouble()
            }
            val underLimit = ratios.count { it <= 1.0 }
            val avgRatio = ratios.average()
            val base = (underLimit.toDouble() / activeBudgets.size.toDouble()) * 70.0
            val cushion = ((1.15 - avgRatio).coerceIn(0.0, 0.45) / 0.45) * 30.0
            val score = (base + cushion).roundToInt().coerceIn(0, 100)
            val summary = if (isIndonesian) {
                "$underLimit/${activeBudgets.size} anggaran terkendali"
            } else {
                "$underLimit/${activeBudgets.size} budgets within limit"
            }
            score to summary
        }

        // 3. Savings Rate (nominal 20%)
        val savingsRaw: Pair<Int?, String> = if (monthlyIncome <= 0L) {
            null to (if (isIndonesian) "Membutuhkan data pemasukan bulan ini" else "Requires income entries this month")
        } else {
            val rate = FinanceCalculator.calculateSavingsRate(monthlyIncome, monthlyExpense)
            val score = when {
                rate >= 30 -> 100
                rate >= 20 -> 85 + (((rate - 20) / 10.0) * 15.0).roundToInt()
                rate >= 10 -> 65 + (((rate - 10) / 10.0) * 20.0).roundToInt()
                rate > 0 -> 40 + ((rate / 10.0) * 25.0).roundToInt()
                else -> 20
            }
            val summary = if (isIndonesian) "Rasio tabungan $rate%" else "$rate% savings rate"
            score to summary
        }

        // 4. Bill Payment Consistency (nominal 15%)
        val trackedBills = bills.filter { it.status == BillStatus.ACTIVE || it.status == BillStatus.COMPLETED }
        val billsRaw: Pair<Int?, String> = if (trackedBills.isEmpty() && billPayments.isEmpty()) {
            null to (if (isIndonesian) "Belum ada tagihan berulang tercatat" else "No recurring bills tracked")
        } else {
            val activeBills = bills.filter { it.status == BillStatus.ACTIVE }
            val overdueCount = activeBills.count { it.dueDateMillis < startOfDay(referenceNowMillis) }
            val onTimePayments = billPayments.count { it.paidAtMillis <= endOfDay(it.cycleDueDateMillis) }
            val totalPayments = billPayments.size

            val baseScore = if (totalPayments > 0) {
                ((onTimePayments.toDouble() / totalPayments.toDouble()) * 100.0).roundToInt()
            } else {
                100
            }
            val score = (baseScore - overdueCount * 25).coerceIn(0, 100)
            val summary = if (isIndonesian) {
                if (overdueCount > 0) "$overdueCount tagihan terlambat • $onTimePayments/$totalPayments tepat waktu"
                else if (totalPayments > 0) "$onTimePayments/$totalPayments dibayar tepat waktu"
                else "${activeBills.size} tagihan aktif tanpa tunggakan"
            } else {
                if (overdueCount > 0) "$overdueCount overdue • $onTimePayments/$totalPayments paid on time"
                else if (totalPayments > 0) "$onTimePayments/$totalPayments paid on time"
                else "${activeBills.size} active bills with none overdue"
            }
            score to summary
        }

        // 5. Liquidity vs Obligations (nominal 15%)
        val activeAccounts = accounts.filter { !it.isDeleted }
        val liquid = FinanceCalculator.calculateLiquidMoney(activeAccounts)
        val liabilities = FinanceCalculator.calculateTotalLiabilities(activeAccounts)
        val monthlyBillsObligation = BillTrackerEngine.estimateMonthlyRecurringTotal(bills)
        val totalNearTermObligations = liabilities + monthlyBillsObligation

        val liquidityRaw: Pair<Int?, String> = if (activeAccounts.isEmpty() || (liquid == 0L && totalNearTermObligations == 0L)) {
            null to (if (isIndonesian) "Belum ada saldo likuid atau kewajiban" else "No liquid balance or obligations recorded")
        } else if (totalNearTermObligations <= 0L) {
            val score = if (liquid > 0L) 100 else 50
            val summary = if (isIndonesian) {
                "Likuid ${FinanceCalculator.formatRupiah(liquid)} • Tanpa kewajiban tercatat"
            } else {
                "Liquid ${FinanceCalculator.formatRupiah(liquid)} • Zero recorded obligations"
            }
            score to summary
        } else {
            val coverage = liquid.toDouble() / totalNearTermObligations.toDouble()
            val score = when {
                coverage >= 3.0 -> 100
                coverage >= 1.5 -> 80 + (((coverage - 1.5) / 1.5) * 20.0).roundToInt()
                coverage >= 1.0 -> 60 + (((coverage - 1.0) / 0.5) * 20.0).roundToInt()
                else -> (coverage * 60.0).roundToInt().coerceIn(0, 59)
            }
            val ratioFmt = String.format(java.util.Locale.US, "%.1fx", coverage)
            val summary = if (isIndonesian) {
                "Rasio cakupan $ratioFmt (${FinanceCalculator.formatRupiah(liquid)} vs ${FinanceCalculator.formatRupiah(totalNearTermObligations)})"
            } else {
                "$ratioFmt coverage (${FinanceCalculator.formatRupiah(liquid)} vs ${FinanceCalculator.formatRupiah(totalNearTermObligations)})"
            }
            score to summary
        }

        val rawIndicators = listOf(
            Triple("cash_flow", 25, cashFlowRaw),
            Triple("budget_discipline", 25, budgetRaw),
            Triple("savings_rate", 20, savingsRaw),
            Triple("bill_consistency", 15, billsRaw),
            Triple("liquidity_obligations", 15, liquidityRaw)
        )

        val applicableNominalWeightSum = rawIndicators
            .filter { it.third.first != null }
            .sumOf { it.second }

        val breakdowns = rawIndicators.map { (id, nominalWeight, pair) ->
            val score = pair.first
            val effectiveWeight = if (score != null && applicableNominalWeightSum > 0) {
                ((nominalWeight.toDouble() / applicableNominalWeightSum.toDouble()) * 100.0).roundToInt()
            } else 0

            val (title, formula) = when (id) {
                "cash_flow" -> (if (isIndonesian) "Keseimbangan Arus Kas" else "Cash Flow Balance") to
                    (if (isIndonesian) "Surplus bulan ini dibandingkan pemasukan bulan ini" else "Current month surplus divided by monthly income")
                "budget_discipline" -> (if (isIndonesian) "Disiplin Anggaran" else "Budget Discipline") to
                    (if (isIndonesian) "Jumlah kategori anggaran di bawah batas & margin aman" else "Budgets within limit and remaining headroom")
                "savings_rate" -> (if (isIndonesian) "Rasio Tabungan" else "Savings Rate") to
                    (if (isIndonesian) "((Pemasukan - Pengeluaran) / Pemasukan) × 100% (Target ≥ 20%)" else "((Income - Expense) / Income) × 100% (Benchmark ≥ 20%)")
                "bill_consistency" -> (if (isIndonesian) "Konsistensi Tagihan" else "Bill Consistency") to
                    (if (isIndonesian) "Pembayaran tepat waktu dikurangi penalti tagihan terlambat" else "On-time cycle payments minus overdue bill penalties")
                else -> (if (isIndonesian) "Likuiditas vs Kewajiban" else "Liquidity vs. Obligations") to
                    (if (isIndonesian) "Kas likuid dibanding liabilitas + komitmen tagihan bulanan" else "Liquid cash relative to liabilities + monthly bill obligations")
            }

            HealthIndicatorBreakdown(
                id = id,
                title = title,
                nominalWeightPct = nominalWeight,
                effectiveWeightPct = effectiveWeight,
                score = score,
                status = if (score != null) IndicatorStatus.ACTUAL_DATA else IndicatorStatus.NOT_APPLICABLE,
                metricSummary = pair.second,
                formulaExplanation = formula
            )
        }

        val overallScore: Int? = if (applicableNominalWeightSum == 0) {
            null
        } else {
            val weighted = breakdowns
                .filter { it.score != null }
                .sumOf { (it.score!!.toDouble() * it.nominalWeightPct.toDouble()) } / applicableNominalWeightSum.toDouble()
            weighted.roundToInt().coerceIn(0, 100)
        }

        val grade = when {
            overallScore == null -> HealthGrade.INSUFFICIENT_DATA
            overallScore >= 85 -> HealthGrade.EXCELLENT
            overallScore >= 70 -> HealthGrade.GOOD
            overallScore >= 50 -> HealthGrade.FAIR
            else -> HealthGrade.NEEDS_ATTENTION
        }

        val recommendations = buildRecommendations(
            breakdowns = breakdowns,
            overallScore = overallScore,
            isIndonesian = isIndonesian
        )

        val disclaimer = if (isIndonesian) {
            "Catatan: Skor ini dihitung 100% secara lokal dari data yang Anda catat sebagai indikator disiplin keuangan pribadi—bukan skor kredit resmi atau nasihat keuangan profesional."
        } else {
            "Note: This score is computed locally from your recorded VELORA entries as a personal clarity benchmark—not an official credit score or financial advice."
        }

        return FinancialHealthReport(
            overallScore = overallScore,
            grade = grade,
            indicators = breakdowns,
            activeWeightTotal = applicableNominalWeightSum,
            actionRecommendations = recommendations,
            disclaimer = disclaimer
        )
    }

    private fun buildRecommendations(
        breakdowns: List<HealthIndicatorBreakdown>,
        overallScore: Int?,
        isIndonesian: Boolean
    ): List<String> {
        if (overallScore == null) {
            return listOf(
                if (isIndonesian) {
                    "Catat pemasukan, pengeluaran, anggaran, atau tagihan pertama Anda untuk membuka evaluasi kesehatan finansial lengkap."
                } else {
                    "Record income, expenses, budgets, or recurring bills to unlock your full Financial Health breakdown."
                }
            )
        }
        val tips = mutableListOf<String>()
        val missingCount = breakdowns.count { it.status == IndicatorStatus.NOT_APPLICABLE }
        if (missingCount > 0) {
            val naNames = breakdowns.filter { it.status == IndicatorStatus.NOT_APPLICABLE }.joinToString(", ") { it.title }
            tips += if (isIndonesian) {
                "Lengkapi data $naNames agar bobot skor semakin komprehensif."
            } else {
                "Add data for $naNames so every weighted pillar contributes directly."
            }
        }
        breakdowns.filter { it.score != null && it.score < 70 }.sortedBy { it.score }.forEach { low ->
            tips += when (low.id) {
                "cash_flow" -> if (isIndonesian) "Jaga arus kas tetap positif dengan memangkas pengeluaran non-esensial bulan ini." else "Restore positive monthly cash flow by trimming non-essential expenses."
                "budget_discipline" -> if (isIndonesian) "Tinjau kategori anggaran yang melampaui batas agar alokasi tetap terjaga." else "Review budget categories nearing or exceeding their monthly limit."
                "savings_rate" -> if (isIndonesian) "Tingkatkan porsi tabungan mendekati 20%+ dari pemasukan bulanan Anda." else "Aim to raise monthly net savings toward 20%+ of your income."
                "bill_consistency" -> if (isIndonesian) "Lunasi tagihan yang terlambat atau jatuh tempo agar riwayat pembayaran kembali optimal." else "Settle overdue or upcoming bills promptly to keep bill consistency high."
                else -> if (isIndonesian) "Perkuat cadangan kas likuid agar melampaui total liabilitas dan kewajiban bulanan." else "Build liquid cash reserves to comfortably exceed liabilities and recurring bills."
            }
        }
        if (tips.isEmpty()) {
            tips += if (isIndonesian) {
                "Fondasi keuangan Anda sangat solid di seluruh indikator aktif. Pertahankan disiplin pencatatan dan cadangan likuiditas."
            } else {
                "All active indicators look strong. Maintain your current cash flow discipline and liquidity buffer."
            }
        }
        return tips.take(3)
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

    private fun endOfDay(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }
}
