package com.example.domain

import com.example.data.model.AssetType
import com.example.data.model.InvestmentAction
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.MutualFundHoldingEntity
import kotlin.math.abs
import kotlin.math.roundToLong

object SwitchSettlementStatuses {
    const val PENDING = "PENDING"
    const val SETTLED = "SETTLED"
    const val CANCELLED = "CANCELLED"
    const val REVERSED = "REVERSED"
    const val REVERSAL = "REVERSAL"
}

enum class SwitchReversalBlockReason {
    SWITCH_NOT_FOUND,
    NOT_SETTLED,
    DEST_UNITS_INSUFFICIENT_OR_RESERVED,
    DEST_SUBSEQUENT_REDEMPTION_OR_SWITCH,
    DIVIDEND_RECORD_DATE_UNAVAILABLE,
    DIVIDEND_ENTITLEMENT_DEPENDENT,
    DEST_COUNTERFACTUAL_MUTATION,
    SOURCE_COUNTERFACTUAL_MUTATION
}

sealed class SwitchReversalEligibility {
    data class Allowed(
        val switchOutLeg: InvestmentTransactionEntity,
        val switchInLeg: InvestmentTransactionEntity
    ) : SwitchReversalEligibility()

    data class Blocked(
        val reason: SwitchReversalBlockReason,
        val messageId: String,
        val messageEn: String
    ) : SwitchReversalEligibility()
}

data class MutualFundSwitchPreview(
    val sourceUnitsToRedeem: Double,
    val isFullSwitch: Boolean,
    val estimatedSourceNav: Double,
    val estimatedGrossRedemption: Long,
    val estimatedFee: Long,
    val estimatedNetProceeds: Long,
    val estimatedDestinationNav: Double,
    val estimatedDestinationUnits: Double,
    val estimatedCostBasisDeducted: Long,
    val estimatedSourceRealizedPnl: Long
)

data class MutualFundSettledSwitchResult(
    val updatedSourceFund: MutualFundHoldingEntity,
    val updatedDestFund: MutualFundHoldingEntity,
    val settledSourceUnits: Double,
    val isFullSwitch: Boolean,
    val confirmedSourceNav: Double,
    val grossRedemption: Long,
    val confirmedFee: Long,
    val costBasisDeducted: Long,
    val sourceRealizedPnl: Long,
    val netSwitchedCostBasis: Long,
    val confirmedDestNav: Double,
    val acquiredDestUnits: Double
)

object MutualFundSwitchEngine {

    private const val UNIT_EPSILON = 0.0001

    /**
     * Computes pending switch-out units currently reserved on a mutual fund holding.
     */
    fun calculatePendingReservedOutUnits(ledgerEntries: List<InvestmentTransactionEntity>): Double =
        ledgerEntries
            .filter {
                it.assetType == AssetType.MUTUAL_FUND &&
                    it.actionType == InvestmentAction.SWITCH_OUT &&
                    it.settlementStatus == SwitchSettlementStatuses.PENDING
            }
            .sumOf { it.unitsOrLots.coerceAtLeast(0.0) }

    fun calculateAvailableUnits(
        settledUnits: Double,
        ledgerEntries: List<InvestmentTransactionEntity>
    ): Double = maxOf(0.0, settledUnits - calculatePendingReservedOutUnits(ledgerEntries))

    /**
     * Calculates non-mutating estimated preview for a PENDING mutual fund switch.
     */
    fun calculateSwitchPreview(
        sourceFund: MutualFundHoldingEntity,
        availableUnits: Double,
        unitsToSwitch: Double,
        estimatedSourceNav: Double,
        estimatedDestNav: Double,
        estimatedFee: Long
    ): MutualFundSwitchPreview {
        require(unitsToSwitch > 0.0) { "Jumlah unit switching harus lebih dari 0" }
        require(unitsToSwitch <= availableUnits + UNIT_EPSILON) {
            "Jumlah unit switching melebihi unit tersedia (${String.format("%.4f", availableUnits)})"
        }
        require(estimatedSourceNav > 0.0) { "NAB sumber harus lebih dari 0" }
        require(estimatedDestNav > 0.0) { "NAB tujuan harus lebih dari 0" }
        require(estimatedFee >= 0L) { "Biaya switching tidak boleh negatif" }

        val clampedUnits = minOf(unitsToSwitch, availableUnits.coerceAtLeast(0.0))
        val isFull = (availableUnits - clampedUnits) <= UNIT_EPSILON &&
            abs(sourceFund.totalUnits - availableUnits) <= UNIT_EPSILON

        val grossRedemption = (clampedUnits * estimatedSourceNav).roundToLong()
        val netProceeds = maxOf(0L, grossRedemption - estimatedFee)
        val estDestUnits = if (estimatedDestNav > 0.0 && netProceeds > 0L) {
            netProceeds.toDouble() / estimatedDestNav
        } else {
            0.0
        }
        val estCostBasisDeducted = if (isFull) {
            sourceFund.totalCostBasis
        } else {
            (clampedUnits * sourceFund.avgNav).roundToLong()
        }
        val estRealizedPnl = grossRedemption - estCostBasisDeducted - estimatedFee

        return MutualFundSwitchPreview(
            sourceUnitsToRedeem = clampedUnits,
            isFullSwitch = isFull,
            estimatedSourceNav = estimatedSourceNav,
            estimatedGrossRedemption = grossRedemption,
            estimatedFee = estimatedFee,
            estimatedNetProceeds = netProceeds,
            estimatedDestinationNav = estimatedDestNav,
            estimatedDestinationUnits = estDestUnits,
            estimatedCostBasisDeducted = estCostBasisDeducted,
            estimatedSourceRealizedPnl = estRealizedPnl
        )
    }

    /**
     * Settles a mutual fund switch atomically:
     * - Realizes P&L on the source fund (gross - proportional costBasis - fee; fee deducted ONCE).
     * - Sets destination cost basis addition = max(0, gross - fee) with NO duplicate fee deduction.
     * - Merges cleanly into either a brand-new (0-unit) or pre-existing destination holding.
     */
    fun processSettledSwitch(
        sourceFund: MutualFundHoldingEntity,
        destFund: MutualFundHoldingEntity,
        unitsToSwitch: Double,
        confirmedSourceNav: Double,
        confirmedFee: Long,
        confirmedDestNav: Double,
        confirmedDestUnitsOverride: Double? = null,
        settlementTimestampMillis: Long,
        sourceValuationDateMillis: Long,
        destValuationDateMillis: Long
    ): MutualFundSettledSwitchResult {
        require(sourceFund.id != destFund.id) { "Reksa dana sumber dan tujuan harus berbeda" }
        require(unitsToSwitch > 0.0) { "Jumlah unit switching harus lebih dari 0" }
        require(unitsToSwitch <= sourceFund.totalUnits + UNIT_EPSILON) {
            "Unit switching melebihi unit kepemilikan saat ini"
        }
        require(confirmedSourceNav > 0.0) { "NAB sumber final harus lebih dari 0" }
        require(confirmedDestNav > 0.0) { "NAB tujuan final harus lebih dari 0" }
        require(confirmedFee >= 0L) { "Biaya switching tidak boleh negatif" }
        if (confirmedDestUnitsOverride != null) {
            require(confirmedDestUnitsOverride > 0.0) { "Unit tujuan final harus lebih dari 0" }
        }

        val clampedUnits = minOf(unitsToSwitch, sourceFund.totalUnits)
        val grossRedemption = (clampedUnits * confirmedSourceNav).roundToLong()
        require(confirmedFee <= grossRedemption) {
            "Biaya switching tidak boleh melebihi nilai pencairan bruto"
        }

        val isFullSwitch = (sourceFund.totalUnits - clampedUnits) <= UNIT_EPSILON
        val costBasisDeducted = if (isFullSwitch) {
            sourceFund.totalCostBasis
        } else {
            (clampedUnits * sourceFund.avgNav).roundToLong()
        }
        // Fee is deducted ONCE here in realized P&L and netted out of proceeds before destination subscription.
        val sourceRealizedPnl = grossRedemption - costBasisDeducted - confirmedFee
        val netSwitchedCostBasis = maxOf(0L, grossRedemption - confirmedFee)

        val remainingSourceUnits = if (isFullSwitch) 0.0 else maxOf(0.0, sourceFund.totalUnits - clampedUnits)
        val remainingSourceBasis = if (!isFullSwitch) maxOf(0L, sourceFund.totalCostBasis - costBasisDeducted) else 0L
        val remainingSourceAvg = if (remainingSourceUnits > 0.0) remainingSourceBasis.toDouble() / remainingSourceUnits else 0.0

        val updatedSource = sourceFund.copy(
            totalUnits = remainingSourceUnits,
            totalCostBasis = remainingSourceBasis,
            avgNav = remainingSourceAvg,
            currentNav = confirmedSourceNav,
            lastUpdatedMillis = maxOf(sourceFund.lastUpdatedMillis, settlementTimestampMillis),
            valuationDateMillis = maxOf(sourceFund.valuationDateMillis, sourceValuationDateMillis),
            realizedPnlTotal = sourceFund.realizedPnlTotal + sourceRealizedPnl
        )

        val acquiredDestUnits = confirmedDestUnitsOverride ?: (netSwitchedCostBasis.toDouble() / confirmedDestNav)
        val newDestUnits = destFund.totalUnits + acquiredDestUnits
        val newDestCostBasis = destFund.totalCostBasis + netSwitchedCostBasis
        val newDestAvgNav = if (newDestUnits > 0.0) newDestCostBasis.toDouble() / newDestUnits else confirmedDestNav

        val updatedDest = destFund.copy(
            totalUnits = newDestUnits,
            totalCostBasis = newDestCostBasis,
            avgNav = newDestAvgNav,
            currentNav = confirmedDestNav,
            lastUpdatedMillis = maxOf(destFund.lastUpdatedMillis, settlementTimestampMillis),
            valuationDateMillis = maxOf(destFund.valuationDateMillis, destValuationDateMillis)
        )

        return MutualFundSettledSwitchResult(
            updatedSourceFund = updatedSource,
            updatedDestFund = updatedDest,
            settledSourceUnits = clampedUnits,
            isFullSwitch = isFullSwitch,
            confirmedSourceNav = confirmedSourceNav,
            grossRedemption = grossRedemption,
            confirmedFee = confirmedFee,
            costBasisDeducted = costBasisDeducted,
            sourceRealizedPnl = sourceRealizedPnl,
            netSwitchedCostBasis = netSwitchedCostBasis,
            confirmedDestNav = confirmedDestNav,
            acquiredDestUnits = acquiredDestUnits
        )
    }

    /**
     * Strict pre-flight validator before reversing a SETTLED switch.
     * Enforces:
     * 1. Available destination units check & pending reservation guard.
     * 2. Subsequent SELL / SWITCH_OUT check on destination fund (prevents unit consumption & basis distortion).
     * 3. Dividend Entitlement Dependency check (DIVIDEND_CASH & DIVIDEND_REINVESTMENT) on BOTH source and dest funds:
     *    conservatively blocks whenever recordDateMillis is unavailable or >= switch date.
     * 4. Full chronological counterfactual replay on BOTH source and dest funds confirming no negative balances
     *    and zero silent mutation to any remaining settled transaction's units, costBasisDeducted, or realizedProfitLoss.
     */
    fun evaluateSwitchReversalDependencies(
        switchGroupUuid: String,
        sourceFund: MutualFundHoldingEntity,
        destFund: MutualFundHoldingEntity,
        sourceFundLedger: List<InvestmentTransactionEntity>,
        destFundLedger: List<InvestmentTransactionEntity>
    ): SwitchReversalEligibility {
        val comparator = compareBy<InvestmentTransactionEntity> { it.dateMillis }.thenBy { it.id }
        val sortedSource = sourceFundLedger.sortedWith(comparator)
        val sortedDest = destFundLedger.sortedWith(comparator)

        val switchOutLeg = sortedSource.firstOrNull {
            it.switchGroupUuid == switchGroupUuid && it.actionType == InvestmentAction.SWITCH_OUT
        }
        val switchInLeg = sortedDest.firstOrNull {
            it.switchGroupUuid == switchGroupUuid && it.actionType == InvestmentAction.SWITCH_IN
        }
        if (switchOutLeg == null || switchInLeg == null) {
            return SwitchReversalEligibility.Blocked(
                reason = SwitchReversalBlockReason.SWITCH_NOT_FOUND,
                messageId = "Pasangan transaksi switching tidak ditemukan lengkap.",
                messageEn = "Linked switching pair could not be found."
            )
        }
        if (switchOutLeg.settlementStatus != SwitchSettlementStatuses.SETTLED ||
            switchInLeg.settlementStatus != SwitchSettlementStatuses.SETTLED
        ) {
            return SwitchReversalEligibility.Blocked(
                reason = SwitchReversalBlockReason.NOT_SETTLED,
                messageId = "Hanya switching berstatus SETTLED yang dapat dibalikkan.",
                messageEn = "Only SETTLED switches can be reversed."
            )
        }

        // Gate 1: Available destination units & pending switch-out reservations
        val pendingDestOut = calculatePendingReservedOutUnits(sortedDest)
        val availableDest = destFund.totalUnits - pendingDestOut
        if (availableDest + UNIT_EPSILON < switchInLeg.unitsOrLots) {
            return SwitchReversalEligibility.Blocked(
                reason = SwitchReversalBlockReason.DEST_UNITS_INSUFFICIENT_OR_RESERVED,
                messageId = "Unit reksa dana tujuan (${destFund.fundName}) dari switching ini sudah berkurang, dijual, atau sedang dipesan pada switching tertunda.",
                messageEn = "Destination units on ${destFund.fundName} acquired from this switch have already been redeemed, switched, or reserved in a pending switch."
            )
        }

        // Any active PENDING SWITCH_OUT on destination fund after this SWITCH_IN uses blended/post-switch units
        val hasPendingDestSwitchAfter = sortedDest.any {
            it.settlementStatus == SwitchSettlementStatuses.PENDING &&
                it.actionType == InvestmentAction.SWITCH_OUT &&
                isStrictlyAfter(it, switchInLeg)
        }
        if (hasPendingDestSwitchAfter) {
            return SwitchReversalEligibility.Blocked(
                reason = SwitchReversalBlockReason.DEST_UNITS_INSUFFICIENT_OR_RESERVED,
                messageId = "Terdapat switching tertunda (PENDING) dari ${destFund.fundName} setelah switching ini. Batalkan switching tertunda tersebut terlebih dahulu.",
                messageEn = "A pending switch out from ${destFund.fundName} exists after this switch. Cancel that pending switch first."
            )
        }

        // Gate 2: Inspect subsequent transactions after SWITCH_IN on Destination Fund
        val settledDest = sortedDest.filter { it.settlementStatus == SwitchSettlementStatuses.SETTLED }
        for (entry in settledDest) {
            if (!isStrictlyAfter(entry, switchInLeg)) continue
            when (entry.actionType) {
                InvestmentAction.SELL, InvestmentAction.SWITCH_OUT -> {
                    return SwitchReversalEligibility.Blocked(
                        reason = SwitchReversalBlockReason.DEST_SUBSEQUENT_REDEMPTION_OR_SWITCH,
                        messageId = "Unit atau modal rata-rata pada ${destFund.fundName} sudah digunakan oleh transaksi jual/switching lanjutan (${entry.tickerOrName}). Balikkan transaksi lanjutan terlebih dahulu.",
                        messageEn = "Units or blended cost basis on ${destFund.fundName} were already used by a subsequent sell or switch. Reverse the downstream transaction first."
                    )
                }
                InvestmentAction.DIVIDEND_CASH, InvestmentAction.DIVIDEND_REINVESTMENT -> {
                    val dividendBlock = checkPostSwitchDividendEntitlement(
                        dividendEntry = entry,
                        switchLeg = switchInLeg,
                        fullSettledLedger = settledDest,
                        fundName = destFund.fundName
                    )
                    if (dividendBlock != null) return dividendBlock
                }
                InvestmentAction.BUY, InvestmentAction.SWITCH_IN, InvestmentAction.SWITCH_REVERSAL -> Unit
            }
        }

        // Gate 3: Inspect subsequent transactions after SWITCH_OUT on Source Fund
        val settledSource = sortedSource.filter { it.settlementStatus == SwitchSettlementStatuses.SETTLED }
        for (entry in settledSource) {
            if (!isStrictlyAfter(entry, switchOutLeg)) continue
            when (entry.actionType) {
                InvestmentAction.DIVIDEND_CASH, InvestmentAction.DIVIDEND_REINVESTMENT -> {
                    val dividendBlock = checkPostSwitchDividendEntitlement(
                        dividendEntry = entry,
                        switchLeg = switchOutLeg,
                        fullSettledLedger = settledSource,
                        fundName = sourceFund.fundName
                    )
                    if (dividendBlock != null) return dividendBlock
                }
                else -> Unit
            }
        }

        // Gate 4: Counterfactual chronological simulation on Destination Fund (without switchInLeg)
        val cfDestEntries = settledDest.filter { it.id != switchInLeg.id }
        val destCheck = validateCounterfactualReplay(destFund, settledDest, cfDestEntries, switchInLeg.dateMillis, isSource = false)
        if (destCheck != null) return destCheck

        // Gate 5: Counterfactual chronological simulation on Source Fund (without switchOutLeg)
        val cfSourceEntries = settledSource.filter { it.id != switchOutLeg.id }
        val sourceCheck = validateCounterfactualReplay(sourceFund, settledSource, cfSourceEntries, switchOutLeg.dateMillis, isSource = true)
        if (sourceCheck != null) return sourceCheck

        return SwitchReversalEligibility.Allowed(
            switchOutLeg = switchOutLeg,
            switchInLeg = switchInLeg
        )
    }

    private fun checkPostSwitchDividendEntitlement(
        dividendEntry: InvestmentTransactionEntity,
        switchLeg: InvestmentTransactionEntity,
        fullSettledLedger: List<InvestmentTransactionEntity>,
        fundName: String
    ): SwitchReversalEligibility.Blocked? {
        val recDate = dividendEntry.recordDateMillis
            ?: return SwitchReversalEligibility.Blocked(
                reason = SwitchReversalBlockReason.DIVIDEND_RECORD_DATE_UNAVAILABLE,
                messageId = "Pembalikan diblokir secara konservatif: terdapat transaksi dividen pada $fundName setelah switching tanpa data tanggal pencatatan (record date), sehingga ketergantungan hak dividen tidak dapat disingkirkan.",
                messageEn = "Reversal conservatively blocked: a dividend entry on $fundName after this switch lacks record-date entitlement metadata, so dependency on switched units cannot be ruled out."
            )

        if (recDate >= switchLeg.dateMillis) {
            return SwitchReversalEligibility.Blocked(
                reason = SwitchReversalBlockReason.DIVIDEND_ENTITLEMENT_DEPENDENT,
                messageId = "Pembalikan diblokir: hak dividen pada $fundName (record date setelah switching) bergantung pada jumlah unit hasil switching. Riwayat dividen tidak boleh diubah diam-diam.",
                messageEn = "Reversal blocked: dividend entitlement on $fundName (record date on/after switch) depended on the post-switch unit count. Historical dividend records cannot be altered."
            )
        }

        // Record date is strictly BEFORE switchLeg.dateMillis: deterministically confirm eligible units at recDate match
        val actualUnitsAtRecord = computeUnitsAtTimestamp(fullSettledLedger, recDate)
        val cfUnitsAtRecord = computeUnitsAtTimestamp(fullSettledLedger.filter { it.id != switchLeg.id }, recDate)
        if (abs(actualUnitsAtRecord - cfUnitsAtRecord) > UNIT_EPSILON ||
            (dividendEntry.eligibleUnitsSnapshot != null &&
                abs(cfUnitsAtRecord - dividendEntry.eligibleUnitsSnapshot) > UNIT_EPSILON)
        ) {
            return SwitchReversalEligibility.Blocked(
                reason = SwitchReversalBlockReason.DIVIDEND_ENTITLEMENT_DEPENDENT,
                messageId = "Pembalikan diblokir: unit berhak dividen pada tanggal pencatatan tidak konsisten jika switching dibalikkan.",
                messageEn = "Reversal blocked: record-date dividend entitlement units would differ if this switch were reversed."
            )
        }
        return null
    }

    private fun computeUnitsAtTimestamp(
        sortedSettledEntries: List<InvestmentTransactionEntity>,
        timestampMillis: Long
    ): Double {
        var units = 0.0
        for (entry in sortedSettledEntries) {
            if (entry.dateMillis > timestampMillis) break
            when (entry.actionType) {
                InvestmentAction.BUY, InvestmentAction.SWITCH_IN -> units += entry.unitsOrLots
                InvestmentAction.SELL, InvestmentAction.SWITCH_OUT -> units = maxOf(0.0, units - entry.unitsOrLots)
                InvestmentAction.DIVIDEND_REINVESTMENT -> {
                    val nav = entry.effectivePricePerUnit()
                    val add = if (nav > 0.0) entry.effectiveGrossAmount() / nav else entry.unitsOrLots
                    units += add
                }
                InvestmentAction.DIVIDEND_CASH, InvestmentAction.SWITCH_REVERSAL -> Unit
            }
        }
        return units
    }

    private fun validateCounterfactualReplay(
        baseFund: MutualFundHoldingEntity,
        originalSettled: List<InvestmentTransactionEntity>,
        counterfactualSettled: List<InvestmentTransactionEntity>,
        removedTimestampMillis: Long,
        isSource: Boolean
    ): SwitchReversalEligibility.Blocked? {
        var units = 0.0
        var costBasis = 0L
        var avgNav = 0.0
        val originalById = originalSettled.associateBy { it.id }

        for (entry in counterfactualSettled) {
            val orig = originalById[entry.id] ?: entry
            when (entry.actionType) {
                InvestmentAction.BUY -> {
                    val nav = entry.effectivePricePerUnit()
                    val gross = (entry.unitsOrLots * nav).roundToLong()
                    units += entry.unitsOrLots
                    costBasis += gross + entry.feeAmount
                    avgNav = if (units > 0.0) costBasis.toDouble() / units else nav
                }
                InvestmentAction.SWITCH_IN -> {
                    // SWITCH_IN uses netSwitchedCostBasis directly in grossAmount; feeAmount = 0
                    units += entry.unitsOrLots
                    costBasis += entry.grossAmount
                    avgNav = if (units > 0.0) costBasis.toDouble() / units else entry.effectivePricePerUnit()
                }
                InvestmentAction.SELL, InvestmentAction.SWITCH_OUT -> {
                    if (entry.unitsOrLots > units + UNIT_EPSILON) {
                        return SwitchReversalEligibility.Blocked(
                            reason = if (isSource) SwitchReversalBlockReason.SOURCE_COUNTERFACTUAL_MUTATION
                            else SwitchReversalBlockReason.DEST_SUBSEQUENT_REDEMPTION_OR_SWITCH,
                            messageId = "Pembalikan diblokir karena akan menyebabkan saldo unit negatif pada transaksi ${baseFund.fundName}.",
                            messageEn = "Reversal blocked because it would cause a negative unit balance on ${baseFund.fundName}."
                        )
                    }
                    val sellUnits = minOf(units, entry.unitsOrLots)
                    val nav = entry.effectivePricePerUnit()
                    val gross = (sellUnits * nav).roundToLong()
                    val isFull = (units - sellUnits) <= UNIT_EPSILON
                    val basisDeducted = if (isFull) costBasis else (sellUnits * avgNav).roundToLong()
                    val pnl = gross - basisDeducted - entry.feeAmount
                    units = if (isFull) 0.0 else maxOf(0.0, units - sellUnits)
                    costBasis = if (!isFull) maxOf(0L, costBasis - basisDeducted) else 0L
                    avgNav = if (units > 0.0) costBasis.toDouble() / units else 0.0

                    if (entry.dateMillis >= removedTimestampMillis) {
                        val unitChanged = abs(sellUnits - orig.unitsOrLots) > UNIT_EPSILON
                        val basisChanged = orig.costBasisDeducted != null && orig.costBasisDeducted != basisDeducted
                        val pnlChanged = orig.realizedProfitLoss != null && orig.realizedProfitLoss != pnl
                        if (unitChanged || basisChanged || pnlChanged) {
                            return SwitchReversalEligibility.Blocked(
                                reason = if (isSource) SwitchReversalBlockReason.SOURCE_COUNTERFACTUAL_MUTATION
                                else SwitchReversalBlockReason.DEST_COUNTERFACTUAL_MUTATION,
                                messageId = "Pembalikan diblokir karena transaksi lanjutan pada ${baseFund.fundName} bergantung pada modal rata-rata atau realised P&L pasca-switching.",
                                messageEn = "Reversal blocked because a subsequent redemption/switch on ${baseFund.fundName} depends on post-switch cost basis or realized P&L."
                            )
                        }
                    }
                }
                InvestmentAction.DIVIDEND_REINVESTMENT -> {
                    val distAmount = entry.effectiveGrossAmount()
                    val nav = entry.effectivePricePerUnit()
                    val addUnits = if (nav > 0.0) distAmount / nav else entry.unitsOrLots
                    units += addUnits
                    avgNav = if (units > 0.0) costBasis.toDouble() / units else 0.0
                }
                InvestmentAction.DIVIDEND_CASH, InvestmentAction.SWITCH_REVERSAL -> Unit
            }
            if (units < -UNIT_EPSILON) {
                return SwitchReversalEligibility.Blocked(
                    reason = if (isSource) SwitchReversalBlockReason.SOURCE_COUNTERFACTUAL_MUTATION
                    else SwitchReversalBlockReason.DEST_COUNTERFACTUAL_MUTATION,
                    messageId = "Pembalikan diblokir untuk mencegah saldo unit negatif pada ${baseFund.fundName}.",
                    messageEn = "Reversal blocked to prevent a negative unit balance on ${baseFund.fundName}."
                )
            }
        }
        return null
    }

    private fun isStrictlyAfter(candidate: InvestmentTransactionEntity, reference: InvestmentTransactionEntity): Boolean {
        return candidate.dateMillis > reference.dateMillis ||
            (candidate.dateMillis == reference.dateMillis && candidate.id > reference.id)
    }
}
