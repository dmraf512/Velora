package com.example.domain

import com.example.data.model.AssetType
import com.example.data.model.CorporateActionEntity
import com.example.data.model.CorporateActionType
import com.example.data.model.InvestmentAction
import com.example.data.model.InvestmentJournalEntryEntity
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.MarketPriceSnapshotEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TargetAllocationEntity
import kotlin.math.abs
import kotlin.math.roundToLong

data class RebalanceActionItem(
    val assetClassKey: String,
    val labelEn: String,
    val labelId: String,
    val actualValueRupiah: Long,
    val actualPercent: Double,
    val targetPercent: Double,
    val driftPercent: Double,
    val suggestedDeltaRupiah: Long
)

data class PortfolioAllocationReport(
    val totalMarketValue: Long,
    val totalTargetPercent: Double,
    val items: List<RebalanceActionItem>,
    val maxDriftPercent: Double
)

data class UpcomingCorporateActionItem(
    val action: CorporateActionEntity,
    val ownedSharesOrUnits: Double,
    val estimatedGrossCashPayout: Long?,
    val nextMilestoneDateMillis: Long,
    val milestoneKind: String
)

data class DividendCalendarSummary(
    val upcomingActions: List<UpcomingCorporateActionItem>,
    val pastDividendsTotal: Long,
    val estimatedUpcomingCashDividends: Long
)

data class InvestmentJournalSummary(
    val entries: List<InvestmentJournalEntryEntity>,
    val totalEntries: Int,
    val averageConviction: Double,
    val disciplinedCount: Int
)

object InvestmentIntelEngines2 {

    fun filterByBrokerTag(
        brokerTag: String?,
        stocks: List<StockHoldingEntity>,
        funds: List<MutualFundHoldingEntity>,
        ledger: List<InvestmentTransactionEntity>
    ): Triple<List<StockHoldingEntity>, List<MutualFundHoldingEntity>, List<InvestmentTransactionEntity>> {
        if (brokerTag.isNullOrBlank()) return Triple(stocks, funds, ledger)
        val tag = brokerTag.trim()
        val fStocks = stocks.filter { it.brokerTag.equals(tag, ignoreCase = true) }
        val fFunds = funds.filter { it.brokerTag.equals(tag, ignoreCase = true) }
        val fStockIds = fStocks.map { it.id }.toHashSet()
        val fFundIds = fFunds.map { it.id }.toHashSet()
        val fLedger = ledger.filter {
            it.brokerTag.equals(tag, ignoreCase = true) ||
                (it.assetType == AssetType.STOCK && it.assetId in fStockIds) ||
                (it.assetType == AssetType.MUTUAL_FUND && it.assetId in fFundIds)
        }
        return Triple(fStocks, fFunds, fLedger)
    }

    fun analyzeAllocationAndRebalance(
        stocks: List<StockHoldingEntity>,
        funds: List<MutualFundHoldingEntity>,
        targets: List<TargetAllocationEntity>
    ): PortfolioAllocationReport {
        val intel = PortfolioAnalyticsEngine.analyzeAdvancedPortfolio(
            stocks = stocks,
            funds = funds,
            ledger = emptyList(),
            snapshots = emptyList()
        )
        val totalVal = intel.totalCurrentMarketValue
        val slicesByKey = intel.allocationByAssetClass.associateBy { it.categoryKey }
        val targetMap = targets.associateBy { it.assetClassKey }
        val allKeys = (slicesByKey.keys + targetMap.keys).distinct()

        val defaultLabels = mapOf(
            "STOCK" to ("Saham IDX" to "IDX Stocks"),
            "EQUITY_FUND" to ("RD Saham" to "Equity Funds"),
            "INDEX_FUND" to ("RD Indeks" to "Index Funds"),
            "SHARIA_FUND" to ("RD Syariah" to "Sharia Funds"),
            "BALANCED_FUND" to ("RD Campuran" to "Mixed Funds"),
            "FIXED_INCOME_FUND" to ("RD Pendapatan Tetap" to "Fixed Income Funds"),
            "MONEY_MARKET_FUND" to ("RD Pasar Uang" to "Money Market Funds")
        )

        val items = allKeys.map { key ->
            val slice = slicesByKey[key]
            val targetPct = targetMap[key]?.targetPercent ?: 0.0
            val actualVal = slice?.valueRupiah ?: 0L
            val actualPct = slice?.percentage ?: 0.0
            val driftPct = actualPct - targetPct
            val targetVal = if (totalVal > 0L) ((totalVal.toDouble() * targetPct) / 100.0).roundToLong() else 0L
            val delta = targetVal - actualVal
            val labels = defaultLabels[key] ?: (key to key)

            RebalanceActionItem(
                assetClassKey = key,
                labelEn = slice?.labelEn ?: labels.second,
                labelId = slice?.labelId ?: labels.first,
                actualValueRupiah = actualVal,
                actualPercent = actualPct,
                targetPercent = targetPct,
                driftPercent = driftPct,
                suggestedDeltaRupiah = delta
            )
        }.sortedByDescending { abs(it.driftPercent) }

        return PortfolioAllocationReport(
            totalMarketValue = totalVal,
            totalTargetPercent = targets.sumOf { it.targetPercent },
            items = items,
            maxDriftPercent = items.maxOfOrNull { abs(it.driftPercent) } ?: 0.0
        )
    }

    fun buildDividendAndCorporateActionCalendar(
        actions: List<CorporateActionEntity>,
        stocks: List<StockHoldingEntity>,
        funds: List<MutualFundHoldingEntity>,
        ledger: List<InvestmentTransactionEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): DividendCalendarSummary {
        val stockByKey = stocks.associateBy { it.ticker.uppercase() }
        val fundByKey = funds.associateBy { it.fundName }

        val mapped = actions.map { action ->
            val ownedUnits = when (action.assetType) {
                AssetType.STOCK -> (stockByKey[action.assetKey.uppercase()]?.totalLots?.toDouble() ?: 0.0) * 100.0
                AssetType.MUTUAL_FUND -> fundByKey[action.assetKey]?.totalUnits ?: 0.0
            }
            val estCash = if ((action.actionType == CorporateActionType.CASH_DIVIDEND || action.actionType == CorporateActionType.REINVESTED_DISTRIBUTION) && ownedUnits > 0.0 && action.valueOrRatio > 0.0) {
                (ownedUnits * action.valueOrRatio).roundToLong()
            } else null

            val milestone = when {
                action.exDateMillis != null && action.exDateMillis >= nowMillis -> action.exDateMillis to "EX_DATE"
                action.cumDateMillis != null && action.cumDateMillis >= nowMillis -> action.cumDateMillis to "CUM_DATE"
                else -> action.paymentDateMillis to "PAYMENT_DATE"
            }

            UpcomingCorporateActionItem(
                action = action,
                ownedSharesOrUnits = ownedUnits,
                estimatedGrossCashPayout = estCash,
                nextMilestoneDateMillis = milestone.first,
                milestoneKind = milestone.second
            )
        }.sortedBy { it.nextMilestoneDateMillis }

        val pastDividends = ledger
            .filter {
                it.isSettled() &&
                    (it.actionType == InvestmentAction.DIVIDEND_CASH || it.actionType == InvestmentAction.DIVIDEND_REINVESTMENT)
            }
            .sumOf { it.grossAmount }

        val upcomingEst = mapped
            .filter { it.action.paymentDateMillis >= nowMillis }
            .sumOf { it.estimatedGrossCashPayout ?: 0L }

        return DividendCalendarSummary(
            upcomingActions = mapped,
            pastDividendsTotal = pastDividends,
            estimatedUpcomingCashDividends = upcomingEst
        )
    }

    fun summarizeJournal(entries: List<InvestmentJournalEntryEntity>): InvestmentJournalSummary {
        if (entries.isEmpty()) return InvestmentJournalSummary(emptyList(), 0, 0.0, 0)
        return InvestmentJournalSummary(
            entries = entries.sortedByDescending { it.createdAtMillis },
            totalEntries = entries.size,
            averageConviction = entries.map { it.convictionScore }.average(),
            disciplinedCount = entries.count { it.emotionTag.equals("DISCIPLINED", ignoreCase = true) }
        )
    }
}
