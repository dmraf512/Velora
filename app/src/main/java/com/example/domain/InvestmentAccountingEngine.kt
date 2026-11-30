package com.example.domain

import com.example.data.model.AssetType
import com.example.data.model.InvestmentAction
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundType
import com.example.data.model.SnapshotSource
import com.example.data.model.StockHoldingEntity
import kotlin.math.roundToLong

data class StockBuyResult(
    val updatedStock: StockHoldingEntity,
    val grossCost: Long,
    val fee: Long,
    val totalCashRequired: Long
)

data class StockSellResult(
    val updatedStock: StockHoldingEntity,
    val grossProceeds: Long,
    val fee: Long,
    val netCashReceived: Long,
    val costBasisDeducted: Long,
    val realizedProfitLoss: Long
)

data class StockDividendResult(
    val updatedStock: StockHoldingEntity,
    val totalDividendReceived: Long,
    val dividendPerShare: Double,
    val eligibleShares: Long
)

data class MutualFundBuyResult(
    val updatedFund: MutualFundHoldingEntity,
    val grossCost: Long,
    val fee: Long,
    val totalCashRequired: Long
)

data class MutualFundSellResult(
    val updatedFund: MutualFundHoldingEntity,
    val grossProceeds: Long,
    val fee: Long,
    val netCashReceived: Long,
    val costBasisDeducted: Long,
    val realizedProfitLoss: Long
)

data class MutualFundDistributionResult(
    val updatedFund: MutualFundHoldingEntity,
    val distributionAmount: Double,
    val navAtDistribution: Double,
    val additionalUnits: Double
)

data class StockLedgerReplayResult(
    val updatedStock: StockHoldingEntity,
    val updatedLedgerEntries: List<InvestmentTransactionEntity>
)

data class MutualFundLedgerReplayResult(
    val updatedFund: MutualFundHoldingEntity,
    val updatedLedgerEntries: List<InvestmentTransactionEntity>
)

data class StockPortfolioSummary(
    val totalInvestedCapital: Long = 0L,
    val currentMarketValue: Long = 0L,
    val unrealizedPnl: Long = 0L,
    val unrealizedPnlPercent: Double = 0.0,
    val realizedPnl: Long = 0L,
    val totalDividendsReceived: Long = 0L,
    val totalPnl: Long = 0L,
    val totalPnlPercent: Double = 0.0
)

data class MutualFundPortfolioSummary(
    val totalInvestedCapital: Long = 0L,
    val currentMarketValue: Long = 0L,
    val unrealizedPnl: Long = 0L,
    val unrealizedPnlPercent: Double = 0.0,
    val realizedPnl: Long = 0L,
    val totalUnitsOwned: Double = 0.0,
    val totalDistributionsReinvested: Double = 0.0,
    val totalPnl: Long = 0L,
    val totalPnlPercent: Double = 0.0
)

object InvestmentAccountingEngine {

    /**
     * Calculate stock purchase with fee capitalized into cost basis and weighted average cost.
     * Indonesian standard: 1 lot = 100 shares.
     */
    fun processStockBuy(
        currentStock: StockHoldingEntity?,
        ticker: String,
        companyName: String,
        lotsToBuy: Int,
        pricePerShare: Long,
        buyFee: Long,
        timestamp: Long = System.currentTimeMillis(),
        exchange: String = "IDX"
    ): StockBuyResult {
        require(ticker.isNotBlank()) { "Ticker saham tidak boleh kosong" }
        require(lotsToBuy > 0) { "Jumlah lot harus lebih dari 0" }
        require(pricePerShare > 0L) { "Harga per lembar harus lebih dari 0" }
        require(buyFee >= 0L) { "Biaya transaksi tidak boleh negatif" }

        val grossCost = lotsToBuy.toLong() * 100L * pricePerShare
        val totalCashRequired = grossCost + buyFee

        val prevLots = currentStock?.totalLots ?: 0
        val prevCostBasis = currentStock?.totalCostBasis ?: 0L

        val newLots = prevLots + lotsToBuy
        val newCostBasis = prevCostBasis + totalCashRequired
        val newTotalShares = newLots.toLong() * 100L
        val newAvgPrice = if (newTotalShares > 0L) newCostBasis / newTotalShares else pricePerShare
        val cleanExchange = exchange.trim().ifBlank { "IDX" }.uppercase()

        val updatedStock = currentStock?.copy(
            companyName = if (companyName.isNotBlank()) companyName.trim() else currentStock.companyName,
            totalLots = newLots,
            totalCostBasis = newCostBasis,
            avgPricePerShare = newAvgPrice,
            currentMarketPrice = pricePerShare,
            lastUpdatedMillis = timestamp,
            exchange = currentStock.exchange.ifBlank { cleanExchange }
        ) ?: StockHoldingEntity(
            ticker = ticker.uppercase().trim(),
            companyName = if (companyName.isNotBlank()) companyName.trim() else ticker.uppercase().trim(),
            totalLots = newLots,
            totalCostBasis = newCostBasis,
            avgPricePerShare = newAvgPrice,
            currentMarketPrice = pricePerShare,
            lastUpdatedMillis = timestamp,
            exchange = cleanExchange
        )

        return StockBuyResult(
            updatedStock = updatedStock,
            grossCost = grossCost,
            fee = buyFee,
            totalCashRequired = totalCashRequired
        )
    }

    /**
     * Calculate stock sale with realized P&L taking into account cost basis and exit fee.
     */
    fun processStockSell(
        currentStock: StockHoldingEntity,
        lotsToSell: Int,
        sellingPricePerShare: Long,
        sellFee: Long,
        timestamp: Long = System.currentTimeMillis()
    ): StockSellResult {
        require(lotsToSell > 0) { "Jumlah lot dijual harus lebih dari 0" }
        require(lotsToSell <= currentStock.totalLots) { "Tidak dapat menjual melebihi kepemilikan (${currentStock.totalLots} lot)" }
        require(sellingPricePerShare > 0L) { "Harga jual harus lebih dari 0" }
        require(sellFee >= 0L) { "Biaya transaksi tidak boleh negatif" }

        val sharesToSell = lotsToSell.toLong() * 100L
        val grossProceeds = sharesToSell * sellingPricePerShare
        val netCashReceived = grossProceeds - sellFee

        val costBasisDeducted = if (lotsToSell == currentStock.totalLots) {
            currentStock.totalCostBasis
        } else {
            sharesToSell * currentStock.avgPricePerShare
        }
        val realizedProfitLoss = grossProceeds - costBasisDeducted - sellFee

        val remainingLots = currentStock.totalLots - lotsToSell
        val remainingCostBasis = if (remainingLots > 0) {
            maxOf(0L, currentStock.totalCostBasis - costBasisDeducted)
        } else 0L
        val remainingAvgPrice = if (remainingLots > 0) {
            remainingCostBasis / (remainingLots.toLong() * 100L)
        } else 0L

        val updatedStock = currentStock.copy(
            totalLots = remainingLots,
            totalCostBasis = remainingCostBasis,
            avgPricePerShare = remainingAvgPrice,
            currentMarketPrice = sellingPricePerShare,
            lastUpdatedMillis = timestamp,
            realizedPnlTotal = currentStock.realizedPnlTotal + realizedProfitLoss
        )

        return StockSellResult(
            updatedStock = updatedStock,
            grossProceeds = grossProceeds,
            fee = sellFee,
            netCashReceived = netCashReceived,
            costBasisDeducted = costBasisDeducted,
            realizedProfitLoss = realizedProfitLoss
        )
    }

    /**
     * Records a cash dividend paid on a stock holding.
     * Cash is credited to a liquid account separately; share lots and cost basis remain unchanged.
     */
    fun processStockCashDividend(
        currentStock: StockHoldingEntity,
        dividendPerShare: Double,
        eligibleShares: Long,
        totalDividendOverride: Long? = null
    ): StockDividendResult {
        require(eligibleShares > 0L) { "Jumlah lembar saham berhak dividen harus lebih dari 0" }
        val totalDividend = totalDividendOverride ?: (eligibleShares.toDouble() * dividendPerShare).roundToLong()
        require(totalDividend > 0L) { "Total dividen harus lebih dari 0" }
        val effectiveDps = if (dividendPerShare > 0.0) dividendPerShare else totalDividend.toDouble() / eligibleShares.toDouble()

        val updatedStock = currentStock.copy(
            totalDividendsReceived = currentStock.totalDividendsReceived + totalDividend
        )
        return StockDividendResult(
            updatedStock = updatedStock,
            totalDividendReceived = totalDividend,
            dividendPerShare = effectiveDps,
            eligibleShares = eligibleShares
        )
    }

    /**
     * Calculate mutual fund purchase with capitalized fees and full decimal NAV accuracy.
     */
    fun processMutualFundBuy(
        currentFund: MutualFundHoldingEntity?,
        fundName: String,
        fundManager: String,
        fundType: MutualFundType,
        unitsToBuy: Double,
        navPerUnit: Double,
        buyFee: Long,
        timestamp: Long = System.currentTimeMillis(),
        currency: String = "IDR",
        ojkName: String? = null
    ): MutualFundBuyResult {
        require(fundName.isNotBlank()) { "Nama reksa dana tidak boleh kosong" }
        require(unitsToBuy > 0.0) { "Jumlah unit harus lebih dari 0" }
        require(navPerUnit > 0.0) { "NAB per unit harus lebih dari 0" }
        require(buyFee >= 0L) { "Biaya pembelian tidak boleh negatif" }

        val grossCost = (unitsToBuy * navPerUnit).roundToLong()
        val totalCashRequired = grossCost + buyFee

        val prevUnits = currentFund?.totalUnits ?: 0.0
        val prevCostBasis = currentFund?.totalCostBasis ?: 0L

        val newUnits = prevUnits + unitsToBuy
        val newCostBasis = prevCostBasis + totalCashRequired
        val newAvgNav = if (newUnits > 0.0) newCostBasis.toDouble() / newUnits else navPerUnit
        val cleanCurrency = currency.trim().ifBlank { "IDR" }.uppercase()
        val cleanOjkName = ojkName?.trim()?.takeIf { it.isNotEmpty() }

        val updatedFund = currentFund?.copy(
            fundManager = if (fundManager.isNotBlank()) fundManager.trim() else currentFund.fundManager,
            fundType = fundType,
            totalUnits = newUnits,
            totalCostBasis = newCostBasis,
            avgNav = newAvgNav,
            currentNav = navPerUnit,
            lastUpdatedMillis = timestamp,
            currency = currentFund.currency.ifBlank { cleanCurrency },
            ojkName = currentFund.ojkName ?: cleanOjkName
        ) ?: MutualFundHoldingEntity(
            fundName = fundName.trim(),
            fundManager = if (fundManager.isNotBlank()) fundManager.trim() else "-",
            fundType = fundType,
            totalUnits = newUnits,
            totalCostBasis = newCostBasis,
            avgNav = newAvgNav,
            currentNav = navPerUnit,
            lastUpdatedMillis = timestamp,
            navSource = SnapshotSource.TRANSACTION.name,
            currency = cleanCurrency,
            ojkName = cleanOjkName
        )

        return MutualFundBuyResult(
            updatedFund = updatedFund,
            grossCost = grossCost,
            fee = buyFee,
            totalCashRequired = totalCashRequired
        )
    }

    /**
     * Calculate mutual fund redemption (partial or full sell) with realized P&L.
     */
    fun processMutualFundSell(
        currentFund: MutualFundHoldingEntity,
        unitsToSell: Double,
        sellingNav: Double,
        sellFee: Long,
        timestamp: Long = System.currentTimeMillis()
    ): MutualFundSellResult {
        require(unitsToSell > 0.0) { "Jumlah unit dijual harus lebih dari 0" }
        require(unitsToSell <= currentFund.totalUnits + 0.0001) { "Tidak dapat menjual melebihi unit yang dimiliki" }
        require(sellingNav > 0.0) { "NAB jual harus lebih dari 0" }
        require(sellFee >= 0L) { "Biaya penjualan tidak boleh negatif" }

        val clampedUnits = minOf(unitsToSell, currentFund.totalUnits)
        val grossProceeds = (clampedUnits * sellingNav).roundToLong()
        val netCashReceived = grossProceeds - sellFee

        val isFullRedemption = (currentFund.totalUnits - clampedUnits) <= 0.0001
        val costBasisDeducted = if (isFullRedemption) {
            currentFund.totalCostBasis
        } else {
            (clampedUnits * currentFund.avgNav).roundToLong()
        }
        val realizedProfitLoss = grossProceeds - costBasisDeducted - sellFee

        val remainingUnits = if (isFullRedemption) 0.0 else maxOf(0.0, currentFund.totalUnits - clampedUnits)
        val remainingCostBasis = if (!isFullRedemption) {
            maxOf(0L, currentFund.totalCostBasis - costBasisDeducted)
        } else 0L
        val remainingAvgNav = if (remainingUnits > 0.0) remainingCostBasis.toDouble() / remainingUnits else 0.0

        val updatedFund = currentFund.copy(
            totalUnits = remainingUnits,
            totalCostBasis = remainingCostBasis,
            avgNav = remainingAvgNav,
            currentNav = sellingNav,
            lastUpdatedMillis = timestamp,
            realizedPnlTotal = currentFund.realizedPnlTotal + realizedProfitLoss
        )

        return MutualFundSellResult(
            updatedFund = updatedFund,
            grossProceeds = grossProceeds,
            fee = sellFee,
            netCashReceived = netCashReceived,
            costBasisDeducted = costBasisDeducted,
            realizedProfitLoss = realizedProfitLoss
        )
    }

    /**
     * Reinvested Mutual Fund Dividend Distribution (DIVIDEND_REINVESTMENT):
     * - Additional Units = distributionAmount / navAtDistribution
     * - Increases totalUnits
     * - Keeps Cash Invested Capital (totalCostBasis) UNCHANGED so effective avgNav lowers
     *   and investment returns naturally reflect the extra units without double counting
     * - Never touches cash/bank/e-wallet balances
     */
    fun processMutualFundDistributionReinvestment(
        currentFund: MutualFundHoldingEntity,
        distributionAmount: Double,
        navAtDistribution: Double,
        timestamp: Long = System.currentTimeMillis()
    ): MutualFundDistributionResult {
        require(distributionAmount > 0.0) { "Nominal dividen distribusi harus lebih dari 0" }
        require(navAtDistribution > 0.0) { "NAB saat distribusi harus lebih dari 0" }

        val additionalUnits = distributionAmount / navAtDistribution
        val newTotalUnits = currentFund.totalUnits + additionalUnits
        // Keep cash invested capital (totalCostBasis) unchanged per confirmed accounting design
        val newAvgNav = if (newTotalUnits > 0.0) {
            currentFund.totalCostBasis.toDouble() / newTotalUnits
        } else 0.0

        val updatedFund = currentFund.copy(
            totalUnits = newTotalUnits,
            avgNav = newAvgNav,
            currentNav = navAtDistribution,
            lastUpdatedMillis = maxOf(currentFund.lastUpdatedMillis, timestamp),
            totalDistributionsReinvested = currentFund.totalDistributionsReinvested + distributionAmount,
            totalReinvestedUnits = currentFund.totalReinvestedUnits + additionalUnits
        )

        return MutualFundDistributionResult(
            updatedFund = updatedFund,
            distributionAmount = distributionAmount,
            navAtDistribution = navAtDistribution,
            additionalUnits = additionalUnits
        )
    }

    /**
     * Deterministically replays a stock's chronological ledger after edits or deletions.
     */
    fun recomputeStockFromLedger(
        baseStock: StockHoldingEntity,
        sortedEntries: List<InvestmentTransactionEntity>
    ): StockLedgerReplayResult {
        var lots = 0
        var costBasis = 0L
        var avgPrice = 0L
        var realizedTotal = 0L
        var dividendsTotal = 0L
        var latestMarketPrice = baseStock.currentMarketPrice
        var latestTimestamp = baseStock.lastUpdatedMillis
        val updatedEntries = mutableListOf<InvestmentTransactionEntity>()

        for (entry in sortedEntries.sortedWith(compareBy<InvestmentTransactionEntity> { it.dateMillis }.thenBy { it.id })) {
            when (entry.actionType) {
                InvestmentAction.BUY -> {
                    val buyLots = entry.unitsOrLots.roundToLong().toInt()
                    val price = entry.pricePerUnit
                    val gross = buyLots.toLong() * 100L * price
                    val totalCost = gross + entry.feeAmount
                    lots += buyLots
                    costBasis += totalCost
                    val totalShares = lots.toLong() * 100L
                    avgPrice = if (totalShares > 0L) costBasis / totalShares else price
                    latestTimestamp = maxOf(latestTimestamp, entry.dateMillis)
                    updatedEntries.add(
                        entry.copy(
                            grossAmount = gross,
                            grossAmountDecimal = gross.toDouble(),
                            pricePerUnitDecimal = price.toDouble()
                        )
                    )
                }
                InvestmentAction.SELL -> {
                    val sellLots = minOf(lots, entry.unitsOrLots.roundToLong().toInt())
                    val sharesSold = sellLots.toLong() * 100L
                    val sellPrice = entry.pricePerUnit
                    val grossProceeds = sharesSold * sellPrice
                    val basisDeducted = if (sellLots == lots) costBasis else sharesSold * avgPrice
                    val pnl = grossProceeds - basisDeducted - entry.feeAmount
                    lots = maxOf(0, lots - sellLots)
                    costBasis = if (lots > 0) maxOf(0L, costBasis - basisDeducted) else 0L
                    avgPrice = if (lots > 0) costBasis / (lots.toLong() * 100L) else 0L
                    realizedTotal += pnl
                    latestTimestamp = maxOf(latestTimestamp, entry.dateMillis)
                    updatedEntries.add(
                        entry.copy(
                            unitsOrLots = sellLots.toDouble(),
                            grossAmount = grossProceeds,
                            grossAmountDecimal = grossProceeds.toDouble(),
                            costBasisDeducted = basisDeducted,
                            realizedProfitLoss = pnl
                        )
                    )
                }
                InvestmentAction.DIVIDEND_CASH -> {
                    dividendsTotal += entry.grossAmount
                    updatedEntries.add(entry)
                }
                InvestmentAction.DIVIDEND_REINVESTMENT,
                InvestmentAction.SWITCH_OUT,
                InvestmentAction.SWITCH_IN,
                InvestmentAction.SWITCH_REVERSAL -> {
                    updatedEntries.add(entry)
                }
            }
        }

        val recomputed = baseStock.copy(
            totalLots = lots,
            totalCostBasis = costBasis,
            avgPricePerShare = avgPrice,
            currentMarketPrice = latestMarketPrice,
            lastUpdatedMillis = latestTimestamp,
            realizedPnlTotal = realizedTotal,
            totalDividendsReceived = dividendsTotal
        )
        return StockLedgerReplayResult(recomputed, updatedEntries)
    }

    /**
     * Deterministically replays a mutual fund's chronological ledger after edits or deletions.
     */
    fun recomputeMutualFundFromLedger(
        baseFund: MutualFundHoldingEntity,
        sortedEntries: List<InvestmentTransactionEntity>
    ): MutualFundLedgerReplayResult {
        var units = 0.0
        var costBasis = 0L
        var avgNav = 0.0
        var realizedTotal = 0L
        var distributionsReinvested = 0.0
        var reinvestedUnits = 0.0
        val currentNav = baseFund.currentNav
        var latestTimestamp = baseFund.lastUpdatedMillis
        val updatedEntries = mutableListOf<InvestmentTransactionEntity>()

        for (entry in sortedEntries.sortedWith(compareBy<InvestmentTransactionEntity> { it.dateMillis }.thenBy { it.id })) {
            if (entry.settlementStatus != SwitchSettlementStatuses.SETTLED ||
                entry.actionType == InvestmentAction.SWITCH_REVERSAL
            ) {
                updatedEntries.add(entry)
                continue
            }
            when (entry.actionType) {
                InvestmentAction.BUY -> {
                    val nav = entry.effectivePricePerUnit()
                    val gross = (entry.unitsOrLots * nav).roundToLong()
                    val totalCost = gross + entry.feeAmount
                    units += entry.unitsOrLots
                    costBasis += totalCost
                    avgNav = if (units > 0.0) costBasis.toDouble() / units else nav
                    latestTimestamp = maxOf(latestTimestamp, entry.dateMillis)
                    updatedEntries.add(
                        entry.copy(
                            grossAmount = gross,
                            grossAmountDecimal = entry.unitsOrLots * nav,
                            pricePerUnitDecimal = nav,
                            pricePerUnit = nav.roundToLong()
                        )
                    )
                }
                InvestmentAction.SWITCH_IN -> {
                    // Net switched cost basis is already stored in grossAmount with feeAmount = 0L
                    val nav = entry.effectivePricePerUnit()
                    units += entry.unitsOrLots
                    costBasis += entry.grossAmount
                    avgNav = if (units > 0.0) costBasis.toDouble() / units else nav
                    latestTimestamp = maxOf(latestTimestamp, entry.dateMillis)
                    updatedEntries.add(entry)
                }
                InvestmentAction.SELL, InvestmentAction.SWITCH_OUT -> {
                    val sellUnits = minOf(units, entry.unitsOrLots)
                    val nav = entry.effectivePricePerUnit()
                    val gross = (sellUnits * nav).roundToLong()
                    val isFull = (units - sellUnits) <= 0.0001
                    val basisDeducted = if (isFull) costBasis else (sellUnits * avgNav).roundToLong()
                    val pnl = gross - basisDeducted - entry.feeAmount
                    units = if (isFull) 0.0 else maxOf(0.0, units - sellUnits)
                    costBasis = if (!isFull) maxOf(0L, costBasis - basisDeducted) else 0L
                    avgNav = if (units > 0.0) costBasis.toDouble() / units else 0.0
                    realizedTotal += pnl
                    latestTimestamp = maxOf(latestTimestamp, entry.dateMillis)
                    updatedEntries.add(
                        entry.copy(
                            unitsOrLots = sellUnits,
                            grossAmount = gross,
                            grossAmountDecimal = sellUnits * nav,
                            costBasisDeducted = basisDeducted,
                            realizedProfitLoss = pnl
                        )
                    )
                }
                InvestmentAction.DIVIDEND_REINVESTMENT -> {
                    val distAmount = entry.effectiveGrossAmount()
                    val nav = entry.effectivePricePerUnit()
                    val addUnits = if (nav > 0.0) distAmount / nav else entry.unitsOrLots
                    units += addUnits
                    avgNav = if (units > 0.0) costBasis.toDouble() / units else 0.0
                    distributionsReinvested += distAmount
                    reinvestedUnits += addUnits
                    latestTimestamp = maxOf(latestTimestamp, entry.dateMillis)
                    updatedEntries.add(
                        entry.copy(
                            unitsOrLots = addUnits,
                            pricePerUnitDecimal = nav,
                            grossAmountDecimal = distAmount
                        )
                    )
                }
                InvestmentAction.DIVIDEND_CASH, InvestmentAction.SWITCH_REVERSAL -> {
                    updatedEntries.add(entry)
                }
            }
        }

        val recomputed = baseFund.copy(
            totalUnits = units,
            totalCostBasis = costBasis,
            avgNav = avgNav,
            currentNav = currentNav,
            lastUpdatedMillis = latestTimestamp,
            realizedPnlTotal = realizedTotal,
            totalDistributionsReinvested = distributionsReinvested,
            totalReinvestedUnits = reinvestedUnits
        )
        return MutualFundLedgerReplayResult(recomputed, updatedEntries)
    }

    /**
     * Calculate unrealized profit or loss for stock holding:
     * Current Market Value - Total Cost Basis
     */
    fun calculateStockUnrealizedPL(stock: StockHoldingEntity): Pair<Long, Double> {
        if (stock.totalLots <= 0) return Pair(0L, 0.0)
        val marketValue = stock.totalLots.toLong() * 100L * stock.currentMarketPrice
        val profitLoss = marketValue - stock.totalCostBasis
        val percentage = if (stock.totalCostBasis > 0L) {
            (profitLoss.toDouble() / stock.totalCostBasis.toDouble()) * 100.0
        } else 0.0
        return Pair(profitLoss, percentage)
    }

    /**
     * Calculate unrealized profit or loss for mutual fund holding:
     * Current Market Value - Total Cost Basis
     * Note: Reinvested distribution units are already included in totalUnits, so marketValue naturally reflects them.
     */
    fun calculateFundUnrealizedPL(fund: MutualFundHoldingEntity): Pair<Long, Double> {
        if (fund.totalUnits <= 0.0) return Pair(0L, 0.0)
        val marketValue = (fund.totalUnits * fund.currentNav).roundToLong()
        val profitLoss = marketValue - fund.totalCostBasis
        val percentage = if (fund.totalCostBasis > 0L) {
            (profitLoss.toDouble() / fund.totalCostBasis.toDouble()) * 100.0
        } else 0.0
        return Pair(profitLoss, percentage)
    }

    fun summarizeStockPortfolio(allStocks: List<StockHoldingEntity>): StockPortfolioSummary {
        val active = allStocks.filter { it.totalLots > 0 }
        val totalInvested = active.sumOf { it.totalCostBasis }
        val marketValue = active.sumOf { it.totalLots.toLong() * 100L * it.currentMarketPrice }
        val unrealized = marketValue - totalInvested
        val unrealizedPct = if (totalInvested > 0L) (unrealized.toDouble() / totalInvested.toDouble()) * 100.0 else 0.0
        val realized = allStocks.sumOf { it.realizedPnlTotal }
        val dividends = allStocks.sumOf { it.totalDividendsReceived }
        val totalPnl = unrealized + realized + dividends
        val totalPnlPct = if (totalInvested > 0L) (totalPnl.toDouble() / totalInvested.toDouble()) * 100.0 else 0.0

        return StockPortfolioSummary(
            totalInvestedCapital = totalInvested,
            currentMarketValue = marketValue,
            unrealizedPnl = unrealized,
            unrealizedPnlPercent = unrealizedPct,
            realizedPnl = realized,
            totalDividendsReceived = dividends,
            totalPnl = totalPnl,
            totalPnlPercent = totalPnlPct
        )
    }

    fun summarizeMutualFundPortfolio(allFunds: List<MutualFundHoldingEntity>): MutualFundPortfolioSummary {
        val active = allFunds.filter { it.totalUnits > 0.00001 }
        val totalInvested = active.sumOf { it.totalCostBasis }
        val marketValue = active.sumOf { (it.totalUnits * it.currentNav).roundToLong() }
        val unrealized = marketValue - totalInvested
        val unrealizedPct = if (totalInvested > 0L) (unrealized.toDouble() / totalInvested.toDouble()) * 100.0 else 0.0
        val realized = allFunds.sumOf { it.realizedPnlTotal }
        val totalUnits = active.sumOf { it.totalUnits }
        val totalDistributions = allFunds.sumOf { it.totalDistributionsReinvested }
        // Do NOT add totalDistributions on top of unrealized because reinvested units are already reflected in marketValue
        val totalPnl = unrealized + realized
        val totalPnlPct = if (totalInvested > 0L) (totalPnl.toDouble() / totalInvested.toDouble()) * 100.0 else 0.0

        return MutualFundPortfolioSummary(
            totalInvestedCapital = totalInvested,
            currentMarketValue = marketValue,
            unrealizedPnl = unrealized,
            unrealizedPnlPercent = unrealizedPct,
            realizedPnl = realized,
            totalUnitsOwned = totalUnits,
            totalDistributionsReinvested = totalDistributions,
            totalPnl = totalPnl,
            totalPnlPercent = totalPnlPct
        )
    }
}

