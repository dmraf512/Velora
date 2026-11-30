package com.example.domain

import com.example.data.model.AssetType
import com.example.data.model.InvestmentAction
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.MarketPriceSnapshotEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundType
import com.example.data.model.StockHoldingEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sqrt

enum class PerformanceTimeframe(val label: String, val daysBack: Long?) {
    W1("1W", 7L),
    M1("1M", 30L),
    M3("3M", 90L),
    M6("6M", 180L),
    Y1("1Y", 365L),
    ALL("All", null)
}

data class InvestmentAllocationData(
    val stockMarketValue: Long = 0L,
    val mutualFundMarketValue: Long = 0L,
    val totalMarketValue: Long = 0L,
    val stockPercentage: Double = 0.0,
    val mutualFundPercentage: Double = 0.0
)

data class InvestmentPerformancePoint(
    val timestampMillis: Long,
    val label: String,
    val portfolioValue: Long,
    val investedCostBasis: Long
)

data class InvestmentPerformanceSeries(
    val points: List<InvestmentPerformancePoint>,
    val hasLimitedHistory: Boolean,
    val startValue: Long,
    val endValue: Long,
    val changeAmount: Long,
    val changePercent: Double
)

enum class ConcentrationRiskLevel {
    NONE,
    LOW,
    MODERATE,
    HIGH
}

data class AllocationSlice(
    val labelId: String,
    val labelEn: String,
    val valueRupiah: Long,
    val percentage: Double,
    val categoryKey: String
)

data class AssetIntelligenceRow(
    val assetType: AssetType,
    val key: String,
    val subtitle: String,
    val marketValue: Long,
    val costBasis: Long,
    val unrealizedPnl: Long,
    val realizedPnl: Long,
    val dividendOrDistributionValue: Long,
    val weightPercent: Double,
    val xirrPercent: Double?
)

data class AdvancedInvestmentIntelligence(
    val totalInvestedCapital: Long = 0L,
    val totalCurrentMarketValue: Long = 0L,
    val unrealizedPnl: Long = 0L,
    val realizedPnl: Long = 0L,
    val cashDividendsTotal: Long = 0L,
    val reinvestedDistributionsTotal: Double = 0.0,
    val totalCombinedReturn: Long = 0L,
    val xirrPercent: Double? = null,
    val allocationByAssetClass: List<AllocationSlice> = emptyList(),
    val concentrationHhi: Double = 0.0,
    val concentrationLevel: ConcentrationRiskLevel = ConcentrationRiskLevel.NONE,
    val topHoldingName: String = "",
    val topHoldingWeightPct: Double = 0.0,
    val volatilityAnnualizedPct: Double? = null,
    val maxDrawdownPct: Double? = null,
    val snapshotDaysCount: Int = 0,
    val assetRows: List<AssetIntelligenceRow> = emptyList()
)

data class InvestmentSandboxResult(
    val currentPortfolioValue: Long,
    val shockedPortfolioValue: Long,
    val shockDeltaRupiah: Long,
    val projectedFutureValue: Long,
    val totalAddedContributions: Long,
    val projectedGainOnAdditions: Long,
    val months: Int
)

object PortfolioAnalyticsEngine {

    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private const val YEAR_DAYS = 365.25

    fun calculateAllocation(
        stocks: List<StockHoldingEntity>,
        funds: List<MutualFundHoldingEntity>
    ): InvestmentAllocationData {
        val stockVal = stocks.filter { it.totalLots > 0 }
            .sumOf { it.totalLots.toLong() * 100L * it.currentMarketPrice }
        val fundVal = funds.filter { it.totalUnits > 0.00001 }
            .sumOf { (it.totalUnits * it.currentNav).roundToLong() }
        val total = stockVal + fundVal
        if (total <= 0L) {
            return InvestmentAllocationData()
        }
        val stockPct = (stockVal.toDouble() / total.toDouble()) * 100.0
        val fundPct = (fundVal.toDouble() / total.toDouble()) * 100.0
        return InvestmentAllocationData(
            stockMarketValue = stockVal,
            mutualFundMarketValue = fundVal,
            totalMarketValue = total,
            stockPercentage = stockPct,
            mutualFundPercentage = fundPct
        )
    }

    /**
     * Newton-Raphson XIRR with bisection fallback.
     * Negative flows represent cash paid in (buys); positive flows represent cash out (sells, cash dividends, terminal market value).
     * Returns null (displayed as "Insufficient history") if fewer than 2 distinct dates or invalid cashflows.
     */
    fun calculateXirr(cashFlows: List<Pair<Long, Double>>): Double? {
        if (cashFlows.size < 2) return null
        val hasPositive = cashFlows.any { it.second > 0.01 }
        val hasNegative = cashFlows.any { it.second < -0.01 }
        if (!hasPositive || !hasNegative) return null

        val sorted = cashFlows.sortedBy { it.first }
        val t0 = sorted.first().first
        val tLast = sorted.last().first
        if (tLast - t0 < DAY_MS) return null // Require at least 1 day span between earliest and latest cashflow

        val years = sorted.map { (ts, amt) -> ((ts - t0).toDouble() / (DAY_MS * YEAR_DAYS)) to amt }

        fun npv(rate: Double): Double {
            if (rate <= -0.9999) return Double.NaN
            val base = 1.0 + rate
            var sum = 0.0
            for ((t, cf) in years) {
                sum += cf / base.pow(t)
            }
            return sum
        }

        fun dNpv(rate: Double): Double {
            if (rate <= -0.9999) return Double.NaN
            val base = 1.0 + rate
            var sum = 0.0
            for ((t, cf) in years) {
                if (t > 0.0) {
                    sum -= (t * cf) / base.pow(t + 1.0)
                }
            }
            return sum
        }

        // Newton-Raphson attempts from multiple initial guesses
        for (guess in listOf(0.10, 0.0, 0.25, -0.25)) {
            var rate = guess
            for (iter in 0 until 60) {
                val f = npv(rate)
                val df = dNpv(rate)
                if (f.isNaN() || df.isNaN() || abs(df) < 1e-12) break
                val next = rate - (f / df)
                if (next <= -0.99 || next > 20.0 || next.isNaN()) break
                if (abs(next - rate) < 1e-7) {
                    return (next * 100.0).coerceIn(-99.9, 999.9)
                }
                rate = next
            }
        }

        // Bisection fallback on [-0.95, 10.0]
        var low = -0.95
        var high = 10.0
        var fLow = npv(low)
        var fHigh = npv(high)
        if (fLow.isNaN() || fHigh.isNaN() || fLow * fHigh > 0.0) return null

        for (iter in 0 until 80) {
            val mid = (low + high) / 2.0
            val fMid = npv(mid)
            if (fMid.isNaN()) return null
            if (abs(fMid) < 1e-6 || (high - low) < 1e-7) {
                return (mid * 100.0).coerceIn(-99.9, 999.9)
            }
            if (fLow * fMid <= 0.0) {
                high = mid
                fHigh = fMid
            } else {
                low = mid
                fLow = fMid
            }
        }
        return (((low + high) / 2.0) * 100.0).coerceIn(-99.9, 999.9)
    }

    fun analyzeAdvancedPortfolio(
        stocks: List<StockHoldingEntity>,
        funds: List<MutualFundHoldingEntity>,
        ledger: List<InvestmentTransactionEntity>,
        snapshots: List<MarketPriceSnapshotEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): AdvancedInvestmentIntelligence {
        val activeStocks = stocks.filter { it.totalLots > 0 }
        val activeFunds = funds.filter { it.totalUnits > 0.00001 }

        val stockVal = activeStocks.sumOf { it.totalLots.toLong() * 100L * it.currentMarketPrice }
        val fundVal = activeFunds.sumOf { (it.totalUnits * it.currentNav).roundToLong() }
        val totalVal = stockVal + fundVal

        val stockCost = activeStocks.sumOf { it.totalCostBasis }
        val fundCost = activeFunds.sumOf { it.totalCostBasis }
        val totalInvested = stockCost + fundCost

        val unrealizedPnl = totalVal - totalInvested
        val realizedPnl = stocks.sumOf { it.realizedPnlTotal } + funds.sumOf { it.realizedPnlTotal }
        val cashDividends = stocks.sumOf { it.totalDividendsReceived }
        val reinvestedDist = funds.sumOf { it.totalDistributionsReinvested }
        val totalCombinedReturn = unrealizedPnl + realizedPnl + cashDividends

        // Portfolio XIRR cash flows (SETTLED entries only; switching is internal reallocation)
        val portfolioCashFlows = mutableListOf<Pair<Long, Double>>()
        for (entry in ledger.filter { it.isSettled() }) {
            when (entry.actionType) {
                InvestmentAction.BUY -> portfolioCashFlows.add(entry.dateMillis to -(entry.grossAmount + entry.feeAmount).toDouble())
                InvestmentAction.SELL -> portfolioCashFlows.add(entry.dateMillis to maxOf(0L, entry.grossAmount - entry.feeAmount).toDouble())
                InvestmentAction.DIVIDEND_CASH -> portfolioCashFlows.add(entry.dateMillis to entry.grossAmount.toDouble())
                InvestmentAction.DIVIDEND_REINVESTMENT,
                InvestmentAction.SWITCH_OUT,
                InvestmentAction.SWITCH_IN,
                InvestmentAction.SWITCH_REVERSAL -> Unit // Internal reallocation or non-cash reinvestment
            }
        }
        if (totalVal > 0L) {
            portfolioCashFlows.add(nowMillis to totalVal.toDouble())
        }
        val portfolioXirr = calculateXirr(portfolioCashFlows)

        // Asset class allocation
        val mmVal = activeFunds.filter { it.fundType == MutualFundType.MONEY_MARKET }.sumOf { (it.totalUnits * it.currentNav).roundToLong() }
        val fiVal = activeFunds.filter { it.fundType == MutualFundType.FIXED_INCOME }.sumOf { (it.totalUnits * it.currentNav).roundToLong() }
        val balVal = activeFunds.filter { it.fundType == MutualFundType.BALANCED }.sumOf { (it.totalUnits * it.currentNav).roundToLong() }
        val eqFundVal = activeFunds.filter { it.fundType == MutualFundType.EQUITY }.sumOf { (it.totalUnits * it.currentNav).roundToLong() }
        val idxVal = activeFunds.filter { it.fundType == MutualFundType.INDEX }.sumOf { (it.totalUnits * it.currentNav).roundToLong() }
        val shariaVal = activeFunds.filter { it.fundType == MutualFundType.SHARIA }.sumOf { (it.totalUnits * it.currentNav).roundToLong() }

        val slices = buildList {
            if (stockVal > 0L) add(AllocationSlice("Saham IDX", "IDX Stocks", stockVal, pct(stockVal, totalVal), "STOCK"))
            if (eqFundVal > 0L) add(AllocationSlice("RD Saham", "Equity Funds", eqFundVal, pct(eqFundVal, totalVal), "EQUITY_FUND"))
            if (idxVal > 0L) add(AllocationSlice("RD Indeks", "Index Funds", idxVal, pct(idxVal, totalVal), "INDEX_FUND"))
            if (shariaVal > 0L) add(AllocationSlice("RD Syariah", "Sharia Funds", shariaVal, pct(shariaVal, totalVal), "SHARIA_FUND"))
            if (balVal > 0L) add(AllocationSlice("RD Campuran", "Mixed Funds", balVal, pct(balVal, totalVal), "BALANCED_FUND"))
            if (fiVal > 0L) add(AllocationSlice("RD Pendapatan Tetap", "Fixed Income Funds", fiVal, pct(fiVal, totalVal), "FIXED_INCOME_FUND"))
            if (mmVal > 0L) add(AllocationSlice("RD Pasar Uang", "Money Market Funds", mmVal, pct(mmVal, totalVal), "MONEY_MARKET_FUND"))
        }

        // Per-asset rows & HHI concentration
        val assetRows = mutableListOf<AssetIntelligenceRow>()
        for (s in activeStocks) {
            val mVal = s.totalLots.toLong() * 100L * s.currentMarketPrice
            val flows = ledger.filter { it.assetType == AssetType.STOCK && it.assetId == s.id && it.isSettled() }.mapNotNull {
                when (it.actionType) {
                    InvestmentAction.BUY -> it.dateMillis to -(it.grossAmount + it.feeAmount).toDouble()
                    InvestmentAction.SELL -> it.dateMillis to maxOf(0L, it.grossAmount - it.feeAmount).toDouble()
                    InvestmentAction.DIVIDEND_CASH -> it.dateMillis to it.grossAmount.toDouble()
                    InvestmentAction.DIVIDEND_REINVESTMENT,
                    InvestmentAction.SWITCH_OUT,
                    InvestmentAction.SWITCH_IN,
                    InvestmentAction.SWITCH_REVERSAL -> null
                }
            }.toMutableList()
            if (mVal > 0L) flows.add(nowMillis to mVal.toDouble())
            assetRows.add(
                AssetIntelligenceRow(
                    assetType = AssetType.STOCK,
                    key = s.ticker,
                    subtitle = s.companyName,
                    marketValue = mVal,
                    costBasis = s.totalCostBasis,
                    unrealizedPnl = mVal - s.totalCostBasis,
                    realizedPnl = s.realizedPnlTotal,
                    dividendOrDistributionValue = s.totalDividendsReceived,
                    weightPercent = pct(mVal, totalVal),
                    xirrPercent = calculateXirr(flows)
                )
            )
        }
        for (f in activeFunds) {
            val mVal = (f.totalUnits * f.currentNav).roundToLong()
            val flows = ledger.filter { it.assetType == AssetType.MUTUAL_FUND && it.assetId == f.id && it.isSettled() }.mapNotNull {
                when (it.actionType) {
                    InvestmentAction.BUY -> it.dateMillis to -(it.grossAmount + it.feeAmount).toDouble()
                    InvestmentAction.SELL,
                    InvestmentAction.SWITCH_OUT -> it.dateMillis to maxOf(0L, it.grossAmount - it.feeAmount).toDouble()
                    InvestmentAction.SWITCH_IN -> it.dateMillis to -it.grossAmount.toDouble()
                    else -> null
                }
            }.toMutableList()
            if (mVal > 0L) flows.add(nowMillis to mVal.toDouble())
            assetRows.add(
                AssetIntelligenceRow(
                    assetType = AssetType.MUTUAL_FUND,
                    key = f.fundName,
                    subtitle = f.fundManager,
                    marketValue = mVal,
                    costBasis = f.totalCostBasis,
                    unrealizedPnl = mVal - f.totalCostBasis,
                    realizedPnl = f.realizedPnlTotal,
                    dividendOrDistributionValue = f.totalDistributionsReinvested.roundToLong(),
                    weightPercent = pct(mVal, totalVal),
                    xirrPercent = calculateXirr(flows)
                )
            )
        }
        assetRows.sortByDescending { it.marketValue }

        val hhi = if (totalVal > 0L && assetRows.isNotEmpty()) {
            assetRows.sumOf { row ->
                val share = row.marketValue.toDouble() / totalVal.toDouble()
                share * share
            }
        } else 0.0

        val concentrationLevel = when {
            assetRows.isEmpty() -> ConcentrationRiskLevel.NONE
            hhi >= 0.35 -> ConcentrationRiskLevel.HIGH
            hhi >= 0.18 -> ConcentrationRiskLevel.MODERATE
            else -> ConcentrationRiskLevel.LOW
        }
        val topHolding = assetRows.firstOrNull()

        // Snapshot-gated historical volatility & max drawdown (require >= 5 distinct snapshot valuation days)
        val distinctSnapshotDays = snapshots
            .map { if (it.valuationDateMillis > 0L) it.valuationDateMillis else it.recordedAtMillis }
            .map { ts -> SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ts)) }
            .distinct()
            .size

        var volatilityPct: Double? = null
        var maxDrawdownPct: Double? = null
        if (distinctSnapshotDays >= 5) {
            val series = buildPerformanceSeries(PerformanceTimeframe.ALL, stocks, funds, ledger, snapshots, nowMillis)
            val validPoints = series.points.filter { it.portfolioValue > 0L }
            if (validPoints.size >= 5) {
                // Max drawdown
                var peak = validPoints.first().portfolioValue.toDouble()
                var maxDd = 0.0
                val dailyReturns = mutableListOf<Double>()
                for (i in validPoints.indices) {
                    val v = validPoints[i].portfolioValue.toDouble()
                    if (v > peak) peak = v
                    if (peak > 0.0) {
                        val dd = ((peak - v) / peak) * 100.0
                        if (dd > maxDd) maxDd = dd
                    }
                    if (i > 0) {
                        val prev = validPoints[i - 1].portfolioValue.toDouble()
                        if (prev > 0.0) {
                            dailyReturns.add((v - prev) / prev)
                        }
                    }
                }
                maxDrawdownPct = maxDd
                if (dailyReturns.size >= 4) {
                    val mean = dailyReturns.average()
                    val variance = dailyReturns.sumOf { (it - mean) * (it - mean) } / (dailyReturns.size - 1)
                    volatilityPct = sqrt(variance) * sqrt(252.0) * 100.0
                }
            }
        }

        return AdvancedInvestmentIntelligence(
            totalInvestedCapital = totalInvested,
            totalCurrentMarketValue = totalVal,
            unrealizedPnl = unrealizedPnl,
            realizedPnl = realizedPnl,
            cashDividendsTotal = cashDividends,
            reinvestedDistributionsTotal = reinvestedDist,
            totalCombinedReturn = totalCombinedReturn,
            xirrPercent = portfolioXirr,
            allocationByAssetClass = slices,
            concentrationHhi = hhi,
            concentrationLevel = concentrationLevel,
            topHoldingName = topHolding?.key ?: "",
            topHoldingWeightPct = topHolding?.weightPercent ?: 0.0,
            volatilityAnnualizedPct = volatilityPct,
            maxDrawdownPct = maxDrawdownPct,
            snapshotDaysCount = distinctSnapshotDays,
            assetRows = assetRows
        )
    }

    fun simulateInvestmentSandbox(
        stocks: List<StockHoldingEntity>,
        funds: List<MutualFundHoldingEntity>,
        stockShockPct: Double,
        fundShockPct: Double,
        extraMonthlyContribution: Long,
        assumedAnnualReturnPct: Double,
        months: Int
    ): InvestmentSandboxResult {
        val stockVal = stocks.filter { it.totalLots > 0 }.sumOf { it.totalLots.toLong() * 100L * it.currentMarketPrice }
        val fundVal = funds.filter { it.totalUnits > 0.00001 }.sumOf { (it.totalUnits * it.currentNav).roundToLong() }
        val currentTotal = stockVal + fundVal

        val shockedStock = (stockVal * (1.0 + stockShockPct / 100.0)).coerceAtLeast(0.0)
        val shockedFund = (fundVal * (1.0 + fundShockPct / 100.0)).coerceAtLeast(0.0)
        val shockedTotal = (shockedStock + shockedFund).roundToLong()

        val monthlyRate = (assumedAnnualReturnPct / 100.0) / 12.0
        var compounded = shockedTotal.toDouble()
        val safeMonths = months.coerceIn(1, 120)
        val safeContrib = extraMonthlyContribution.coerceAtLeast(0L).toDouble()
        for (m in 1..safeMonths) {
            compounded = compounded * (1.0 + monthlyRate) + safeContrib
        }
        val addedTotal = extraMonthlyContribution.coerceAtLeast(0L) * safeMonths
        val finalProjected = compounded.roundToLong()
        val projectedGain = finalProjected - shockedTotal - addedTotal

        return InvestmentSandboxResult(
            currentPortfolioValue = currentTotal,
            shockedPortfolioValue = shockedTotal,
            shockDeltaRupiah = shockedTotal - currentTotal,
            projectedFutureValue = finalProjected,
            totalAddedContributions = addedTotal,
            projectedGainOnAdditions = projectedGain,
            months = safeMonths
        )
    }

    private fun pct(part: Long, total: Long): Double =
        if (total <= 0L) 0.0 else (part.toDouble() / total.toDouble()) * 100.0

    fun buildPerformanceSeries(
        timeframe: PerformanceTimeframe,
        stocks: List<StockHoldingEntity>,
        funds: List<MutualFundHoldingEntity>,
        ledger: List<InvestmentTransactionEntity>,
        snapshots: List<MarketPriceSnapshotEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): InvestmentPerformanceSeries {
        val sortedLedger = ledger.sortedWith(compareBy<InvestmentTransactionEntity> { it.dateMillis }.thenBy { it.id })
        val sortedSnapshots = snapshots.sortedWith(compareBy<MarketPriceSnapshotEntity> { it.recordedAtMillis }.thenBy { it.id })

        val minTime = timeframe.daysBack?.let { nowMillis - it * DAY_MS } ?: Long.MIN_VALUE

        val candidateTimestamps = sortedSetOf<Long>()
        sortedLedger.forEach { if (it.dateMillis >= minTime) candidateTimestamps.add(it.dateMillis) }
        sortedSnapshots.forEach { if (it.recordedAtMillis >= minTime) candidateTimestamps.add(it.recordedAtMillis) }

        val activeValueNow = stocks.filter { it.totalLots > 0 }.sumOf { it.totalLots.toLong() * 100L * it.currentMarketPrice } +
            funds.filter { it.totalUnits > 0.00001 }.sumOf { (it.totalUnits * it.currentNav).roundToLong() }

        if (candidateTimestamps.isEmpty() && activeValueNow <= 0L && sortedLedger.isEmpty()) {
            return InvestmentPerformanceSeries(
                points = emptyList(),
                hasLimitedHistory = true,
                startValue = 0L,
                endValue = 0L,
                changeAmount = 0L,
                changePercent = 0.0
            )
        }

        if (timeframe.daysBack != null && (sortedLedger.any { it.dateMillis < minTime } || sortedSnapshots.any { it.recordedAtMillis < minTime })) {
            candidateTimestamps.add(minTime)
        }
        if (activeValueNow > 0L || sortedLedger.isNotEmpty()) {
            candidateTimestamps.add(nowMillis)
        }

        val dateFormat = SimpleDateFormat("dd/MM", Locale.getDefault())
        val points = candidateTimestamps.map { ts ->
            val valuation = evaluatePortfolioAt(ts, sortedLedger, sortedSnapshots, stocks, funds, nowMillis)
            InvestmentPerformancePoint(
                timestampMillis = ts,
                label = dateFormat.format(Date(ts)),
                portfolioValue = valuation.first,
                investedCostBasis = valuation.second
            )
        }

        val distinctDays = points.map { it.label }.distinct().size
        val startVal = points.firstOrNull()?.portfolioValue ?: 0L
        val endVal = points.lastOrNull()?.portfolioValue ?: activeValueNow
        val change = endVal - startVal
        val changePct = if (startVal > 0L) (change.toDouble() / startVal.toDouble()) * 100.0 else 0.0

        return InvestmentPerformanceSeries(
            points = points,
            hasLimitedHistory = distinctDays < 3 || sortedSnapshots.size < 2,
            startValue = startVal,
            endValue = endVal,
            changeAmount = change,
            changePercent = changePct
        )
    }

    private fun evaluatePortfolioAt(
        atMillis: Long,
        sortedLedger: List<InvestmentTransactionEntity>,
        sortedSnapshots: List<MarketPriceSnapshotEntity>,
        currentStocks: List<StockHoldingEntity>,
        currentFunds: List<MutualFundHoldingEntity>,
        nowMillis: Long
    ): Pair<Long, Long> {
        if (atMillis >= nowMillis) {
            val valNow = currentStocks.filter { it.totalLots > 0 }.sumOf { it.totalLots.toLong() * 100L * it.currentMarketPrice } +
                currentFunds.filter { it.totalUnits > 0.00001 }.sumOf { (it.totalUnits * it.currentNav).roundToLong() }
            val costNow = currentStocks.filter { it.totalLots > 0 }.sumOf { it.totalCostBasis } +
                currentFunds.filter { it.totalUnits > 0.00001 }.sumOf { it.totalCostBasis }
            return Pair(valNow, costNow)
        }

        val stockLots = mutableMapOf<String, Int>()
        val stockCost = mutableMapOf<String, Long>()
        val stockLastTxPrice = mutableMapOf<String, Double>()

        val fundUnits = mutableMapOf<String, Double>()
        val fundCost = mutableMapOf<String, Long>()
        val fundLastTxNav = mutableMapOf<String, Double>()

        for (tx in sortedLedger) {
            if (tx.dateMillis > atMillis) break
            if (!tx.isSettled() || tx.actionType == InvestmentAction.SWITCH_REVERSAL) continue
            val key = if (tx.assetType == AssetType.STOCK) tx.tickerOrName.uppercase() else tx.tickerOrName
            when (tx.assetType) {
                AssetType.STOCK -> {
                    val curLots = stockLots[key] ?: 0
                    val curCost = stockCost[key] ?: 0L
                    when (tx.actionType) {
                        InvestmentAction.BUY -> {
                            val addLots = tx.unitsOrLots.roundToLong().toInt()
                            stockLots[key] = curLots + addLots
                            stockCost[key] = curCost + tx.grossAmount + tx.feeAmount
                            stockLastTxPrice[key] = tx.effectivePricePerUnit()
                        }
                        InvestmentAction.SELL -> {
                            val sellLots = minOf(curLots, tx.unitsOrLots.roundToLong().toInt())
                            val remLots = maxOf(0, curLots - sellLots)
                            val avg = if (curLots > 0) curCost.toDouble() / curLots.toDouble() else 0.0
                            stockLots[key] = remLots
                            stockCost[key] = if (remLots > 0) maxOf(0L, curCost - (sellLots * avg).roundToLong()) else 0L
                            stockLastTxPrice[key] = tx.effectivePricePerUnit()
                        }
                        else -> Unit
                    }
                }
                AssetType.MUTUAL_FUND -> {
                    val curUnits = fundUnits[key] ?: 0.0
                    val curCost = fundCost[key] ?: 0L
                    when (tx.actionType) {
                        InvestmentAction.BUY -> {
                            fundUnits[key] = curUnits + tx.unitsOrLots
                            fundCost[key] = curCost + tx.grossAmount + tx.feeAmount
                            fundLastTxNav[key] = tx.effectivePricePerUnit()
                        }
                        InvestmentAction.SWITCH_IN -> {
                            fundUnits[key] = curUnits + tx.unitsOrLots
                            fundCost[key] = curCost + tx.grossAmount
                            fundLastTxNav[key] = tx.effectivePricePerUnit()
                        }
                        InvestmentAction.SELL,
                        InvestmentAction.SWITCH_OUT -> {
                            val sellUnits = minOf(curUnits, tx.unitsOrLots)
                            val remUnits = maxOf(0.0, curUnits - sellUnits)
                            val ratio = if (curUnits > 0.0) remUnits / curUnits else 0.0
                            fundUnits[key] = remUnits
                            fundCost[key] = if (remUnits > 0.0001) (curCost * ratio).roundToLong() else 0L
                            fundLastTxNav[key] = tx.effectivePricePerUnit()
                        }
                        InvestmentAction.DIVIDEND_REINVESTMENT -> {
                            val nav = tx.effectivePricePerUnit()
                            val addUnits = if (nav > 0.0) tx.effectiveGrossAmount() / nav else tx.unitsOrLots
                            fundUnits[key] = curUnits + addUnits
                            fundLastTxNav[key] = nav
                        }
                        else -> Unit
                    }
                }
            }
        }

        val latestSnapshotPrice = mutableMapOf<Pair<AssetType, String>, Double>()
        for (snap in sortedSnapshots) {
            if (snap.recordedAtMillis > atMillis) break
            val key = if (snap.assetType == AssetType.STOCK) snap.assetKey.uppercase() else snap.assetKey
            latestSnapshotPrice[Pair(snap.assetType, key)] = snap.priceOrNav
        }

        var totalValue = 0L
        var totalCost = 0L

        for ((ticker, lots) in stockLots) {
            if (lots > 0) {
                val price = latestSnapshotPrice[Pair(AssetType.STOCK, ticker)]
                    ?: stockLastTxPrice[ticker]
                    ?: currentStocks.find { it.ticker.equals(ticker, ignoreCase = true) }?.currentMarketPrice?.toDouble()
                    ?: 0.0
                totalValue += (lots.toLong() * 100L * price).roundToLong()
                totalCost += stockCost[ticker] ?: 0L
            }
        }

        for ((fundName, units) in fundUnits) {
            if (units > 0.00001) {
                val nav = latestSnapshotPrice[Pair(AssetType.MUTUAL_FUND, fundName)]
                    ?: fundLastTxNav[fundName]
                    ?: currentFunds.find { it.fundName == fundName }?.currentNav
                    ?: 0.0
                totalValue += (units * nav).roundToLong()
                totalCost += fundCost[fundName] ?: 0L
            }
        }

        return Pair(totalValue, totalCost)
    }
}
