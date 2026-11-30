package com.example.domain

import com.example.data.model.AccountEntity
import com.example.data.model.BillEntity
import com.example.data.model.BillPaymentEntity
import com.example.data.model.CashFlowHorizon
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.WhatIfScenarioEntity
import com.example.data.model.WhatIfScenarioType
import org.json.JSONObject
import kotlin.math.ceil
import kotlin.math.roundToLong

data class WhatIfParameters(
    val type: WhatIfScenarioType = WhatIfScenarioType.PURCHASE,
    val oneTimeAmount: Long = 0L,
    val monthlyDelta: Long = 0L,
    val percentChange: Double = 0.0,
    val horizonMonths: Int = 6,
    val targetGoalId: Long? = null
) {
    fun toJsonString(): String = JSONObject().apply {
        put("type", type.name)
        put("oneTimeAmount", oneTimeAmount)
        put("monthlyDelta", monthlyDelta)
        put("percentChange", percentChange)
        put("horizonMonths", horizonMonths)
        put("targetGoalId", targetGoalId ?: JSONObject.NULL)
    }.toString()

    companion object {
        fun fromJsonString(json: String, fallbackType: WhatIfScenarioType): WhatIfParameters {
            return try {
                val obj = JSONObject(json)
                WhatIfParameters(
                    type = runCatching { WhatIfScenarioType.valueOf(obj.optString("type", fallbackType.name)) }
                        .getOrDefault(fallbackType),
                    oneTimeAmount = obj.optLong("oneTimeAmount", 0L),
                    monthlyDelta = obj.optLong("monthlyDelta", 0L),
                    percentChange = obj.optDouble("percentChange", 0.0),
                    horizonMonths = obj.optInt("horizonMonths", 6).coerceIn(1, 120),
                    targetGoalId = if (obj.isNull("targetGoalId")) null else obj.optLong("targetGoalId")
                )
            } catch (_: Exception) {
                WhatIfParameters(type = fallbackType)
            }
        }
    }
}

data class WhatIfMetricsSnapshot(
    val netWorth: Long,
    val liquidBalance: Long,
    val totalLiabilities: Long,
    val investmentValue: Long,
    val monthlySurplus: Long,
    val projected90DayBalance: Long,
    val estimatedMonthsToTargetGoal: Int?
)

data class WhatIfSimulationResult(
    val scenarioName: String,
    val params: WhatIfParameters,
    val baseline: WhatIfMetricsSnapshot,
    val simulated: WhatIfMetricsSnapshot,
    val netWorthDelta: Long,
    val liquidBalanceDelta: Long,
    val monthlySurplusDelta: Long,
    val projected90DayDelta: Long,
    val summaryPoints: List<String>,
    val isAffordabilitySafe: Boolean
)

object WhatIfSimulatorEngine {

    /**
     * Pure non-mutating simulation: never alters live accounts, transactions, holdings, or goals.
     */
    fun simulate(
        scenarioName: String,
        params: WhatIfParameters,
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        bills: List<BillEntity>,
        billPayments: List<BillPaymentEntity>,
        goals: List<SavingsGoalEntity>,
        stocks: List<StockHoldingEntity>,
        funds: List<MutualFundHoldingEntity>,
        safetyBufferAmount: Long = 0L,
        referenceNowMillis: Long = System.currentTimeMillis(),
        isIndonesian: Boolean = true
    ): WhatIfSimulationResult {
        val baseLiquid = FinanceCalculator.calculateLiquidMoney(accounts)
        val baseLiab = FinanceCalculator.calculateTotalLiabilities(accounts)
        val baseStockVal = FinanceCalculator.calculateStockMarketValue(stocks)
        val baseFundVal = FinanceCalculator.calculateMutualFundMarketValue(funds)
        val baseInvestVal = baseStockVal + baseFundVal
        val baseNetWorth = FinanceCalculator.calculateTotalNetWorth(baseLiquid, baseStockVal, baseFundVal, baseLiab)

        val trailing30Start = referenceNowMillis - 30L * 86_400_000L
        val last30Tx = transactions.filter { it.dateMillis in trailing30Start..referenceNowMillis }
        val baseMonthlyIncome = last30Tx.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val baseMonthlyExpense = last30Tx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val baseMonthlySurplus = baseMonthlyIncome - baseMonthlyExpense

        val baseCashFlow90 = CashFlowSimulatorEngine.project(
            horizon = CashFlowHorizon.DAYS_90,
            accounts = accounts,
            transactions = transactions,
            bills = bills,
            billPayments = billPayments,
            goals = goals,
            safetyBufferAmount = safetyBufferAmount,
            referenceNowMillis = referenceNowMillis,
            isIndonesian = isIndonesian
        )

        val selectedGoal = params.targetGoalId?.let { gid -> goals.find { it.id == gid } } ?: goals.firstOrNull()
        val baseGoalMonths = estimateGoalMonths(selectedGoal, baseMonthlySurplus.coerceAtLeast(0L))

        val baseline = WhatIfMetricsSnapshot(
            netWorth = baseNetWorth,
            liquidBalance = baseLiquid,
            totalLiabilities = baseLiab,
            investmentValue = baseInvestVal,
            monthlySurplus = baseMonthlySurplus,
            projected90DayBalance = baseCashFlow90.projectedEndBalance,
            estimatedMonthsToTargetGoal = baseGoalMonths
        )

        var simLiquid = baseLiquid
        var simLiab = baseLiab
        var simInvest = baseInvestVal
        var simMonthlySurplus = baseMonthlySurplus
        var immediateCashDelta = 0L
        var extraDailyNetDelta = 0L

        when (params.type) {
            WhatIfScenarioType.PURCHASE -> {
                val cost = params.oneTimeAmount.coerceAtLeast(0L)
                simLiquid = baseLiquid - cost
                immediateCashDelta = -cost
            }
            WhatIfScenarioType.EXPENSE_CUT -> {
                val monthlyCut = if (params.monthlyDelta > 0L) params.monthlyDelta
                else ((baseMonthlyExpense * params.percentChange) / 100.0).roundToLong().coerceAtLeast(0L)
                simMonthlySurplus = baseMonthlySurplus + monthlyCut
                extraDailyNetDelta = (monthlyCut / 30.0).roundToLong()
                simLiquid = baseLiquid + (monthlyCut * params.horizonMonths)
            }
            WhatIfScenarioType.SAVINGS_BOOST -> {
                val boost = params.monthlyDelta.coerceAtLeast(0L)
                simMonthlySurplus = baseMonthlySurplus + boost
                extraDailyNetDelta = (boost / 30.0).roundToLong()
                simLiquid = baseLiquid + (boost * params.horizonMonths)
            }
            WhatIfScenarioType.DEBT_PAYOFF -> {
                val payoff = minOf(params.oneTimeAmount.coerceAtLeast(0L), baseLiab)
                simLiquid = baseLiquid - payoff
                simLiab = (baseLiab - payoff).coerceAtLeast(0L)
                immediateCashDelta = -payoff
            }
            WhatIfScenarioType.ALLOCATION_SHIFT -> {
                val shift = minOf(params.oneTimeAmount.coerceAtLeast(0L), baseLiquid)
                simLiquid = baseLiquid - shift
                simInvest = baseInvestVal + shift
                immediateCashDelta = -shift
            }
            WhatIfScenarioType.MARKET_SHOCK -> {
                val delta = (baseInvestVal * (params.percentChange / 100.0)).roundToLong()
                simInvest = (baseInvestVal + delta).coerceAtLeast(0L)
            }
            WhatIfScenarioType.INCOME_SHIFT -> {
                val incomeDelta = if (params.monthlyDelta != 0L) params.monthlyDelta
                else ((baseMonthlyIncome * params.percentChange) / 100.0).roundToLong()
                simMonthlySurplus = baseMonthlySurplus + incomeDelta
                extraDailyNetDelta = (incomeDelta / 30.0).roundToLong()
                simLiquid = baseLiquid + (incomeDelta * params.horizonMonths)
            }
        }

        val simCashFlow90 = CashFlowSimulatorEngine.project(
            horizon = CashFlowHorizon.DAYS_90,
            accounts = accounts,
            transactions = transactions,
            bills = bills,
            billPayments = billPayments,
            goals = goals,
            safetyBufferAmount = safetyBufferAmount,
            referenceNowMillis = referenceNowMillis,
            isIndonesian = isIndonesian,
            extraDailyNetDelta = extraDailyNetDelta,
            immediateOneTimeDelta = immediateCashDelta
        )

        val simNetWorth = when (params.type) {
            WhatIfScenarioType.EXPENSE_CUT,
            WhatIfScenarioType.SAVINGS_BOOST,
            WhatIfScenarioType.INCOME_SHIFT -> simLiquid + simInvest - simLiab
            else -> simLiquid + simInvest - simLiab
        }

        val simGoalContributionRate = when (params.type) {
            WhatIfScenarioType.SAVINGS_BOOST -> params.monthlyDelta.coerceAtLeast(0L)
            WhatIfScenarioType.EXPENSE_CUT,
            WhatIfScenarioType.INCOME_SHIFT -> simMonthlySurplus.coerceAtLeast(0L)
            else -> baseMonthlySurplus.coerceAtLeast(0L)
        }
        val simGoalMonths = estimateGoalMonths(selectedGoal, simGoalContributionRate)

        val simulated = WhatIfMetricsSnapshot(
            netWorth = simNetWorth,
            liquidBalance = simLiquid,
            totalLiabilities = simLiab,
            investmentValue = simInvest,
            monthlySurplus = simMonthlySurplus,
            projected90DayBalance = simCashFlow90.projectedEndBalance,
            estimatedMonthsToTargetGoal = simGoalMonths
        )

        val safeLiquidity = simLiquid >= safetyBufferAmount && simCashFlow90.minimumProjectedBalance >= 0L
        val summaryPoints = buildList {
            if (isIndonesian) {
                add("Estimasi Simulasi (${params.horizonMonths} bulan horizon, tanpa mengubah data asli).")
                add("Perubahan saldo likuid: ${signedRupiah(simulated.liquidBalance - baseline.liquidBalance)}")
                add("Perubahan kekayaan bersih: ${signedRupiah(simulated.netWorth - baseline.netWorth)}")
                if (simGoalMonths != null) {
                    add("Estimasi capai target '${selectedGoal?.title}': $simGoalMonths bulan")
                }
                if (!safeLiquidity) {
                    add("Peringatan: skenario ini berpotensi menurunkan kas di bawah batas aman.")
                }
            } else {
                add("Simulated Estimate (${params.horizonMonths}-month horizon, live balances untouched).")
                add("Liquid balance delta: ${signedRupiah(simulated.liquidBalance - baseline.liquidBalance)}")
                add("Net worth delta: ${signedRupiah(simulated.netWorth - baseline.netWorth)}")
                if (simGoalMonths != null) {
                    add("Estimated time to '${selectedGoal?.title}': $simGoalMonths mo")
                }
                if (!safeLiquidity) {
                    add("Warning: this scenario risks pushing liquid cash below your safety threshold.")
                }
            }
        }

        return WhatIfSimulationResult(
            scenarioName = scenarioName,
            params = params,
            baseline = baseline,
            simulated = simulated,
            netWorthDelta = simulated.netWorth - baseline.netWorth,
            liquidBalanceDelta = simulated.liquidBalance - baseline.liquidBalance,
            monthlySurplusDelta = simulated.monthlySurplus - baseline.monthlySurplus,
            projected90DayDelta = simulated.projected90DayBalance - baseline.projected90DayBalance,
            summaryPoints = summaryPoints,
            isAffordabilitySafe = safeLiquidity
        )
    }

    fun simulateSavedEntity(
        entity: WhatIfScenarioEntity,
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        bills: List<BillEntity>,
        billPayments: List<BillPaymentEntity>,
        goals: List<SavingsGoalEntity>,
        stocks: List<StockHoldingEntity>,
        funds: List<MutualFundHoldingEntity>,
        safetyBufferAmount: Long = 0L,
        isIndonesian: Boolean = true
    ): WhatIfSimulationResult {
        val params = WhatIfParameters.fromJsonString(entity.parametersJson, entity.scenarioType)
        return simulate(
            scenarioName = entity.name,
            params = params,
            accounts = accounts,
            transactions = transactions,
            bills = bills,
            billPayments = billPayments,
            goals = goals,
            stocks = stocks,
            funds = funds,
            safetyBufferAmount = safetyBufferAmount,
            isIndonesian = isIndonesian
        )
    }

    private fun estimateGoalMonths(goal: SavingsGoalEntity?, monthlyRate: Long): Int? {
        if (goal == null) return null
        val remaining = (goal.targetAmount - goal.currentSavedAmount).coerceAtLeast(0L)
        if (remaining == 0L) return 0
        val effectiveRate = goal.plannedContributionAmount?.takeIf { it > 0L } ?: monthlyRate
        if (effectiveRate <= 0L) return null
        return ceil(remaining.toDouble() / effectiveRate.toDouble()).toInt().coerceAtLeast(1)
    }

    private fun signedRupiah(value: Long): String =
        if (value >= 0L) "+${FinanceCalculator.formatRupiah(value)}"
        else FinanceCalculator.formatRupiah(value)
}
