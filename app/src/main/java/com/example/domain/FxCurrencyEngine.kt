package com.example.domain

import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.FxRateEntity
import com.example.data.model.FxRateSource
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TransactionEntity
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class FxConversionResult(
    val convertedAmount: Long?,
    val appliedRate: Double?,
    val source: FxRateSource?,
    val isMissingRate: Boolean,
    val missingPair: Pair<String, String>?
)

data class ConsolidatedAccountBalance(
    val account: AccountEntity,
    val nativeAmount: Long,
    val convertedAmountInBase: Long?,
    val missingRate: Boolean
)

data class ConsolidatedCurrencySummary(
    val baseCurrency: String,
    val convertedLiquidAssets: Long,
    val convertedInvestments: Long,
    val convertedLiabilities: Long,
    val convertedNetWorth: Long,
    val missingPairs: List<Pair<String, String>>,
    val hasIncompleteConversion: Boolean,
    val accountBreakdown: List<ConsolidatedAccountBalance>
)

object FxCurrencyEngine {

    val SUPPORTED_CURRENCIES = listOf("IDR", "USD", "SGD", "EUR", "JPY", "MYR", "AUD", "GBP")

    fun resolveRate(
        sourceCurrency: String,
        targetCurrency: String,
        fxRates: List<FxRateEntity>,
        asOfMillis: Long = System.currentTimeMillis()
    ): Pair<Double, FxRateSource>? {
        val src = sourceCurrency.trim().uppercase(Locale.US).ifBlank { "IDR" }
        val dst = targetCurrency.trim().uppercase(Locale.US).ifBlank { "IDR" }
        if (src == dst) {
            return 1.0 to FxRateSource.IDENTITY
        }
        val direct = fxRates
            .filter {
                it.sourceCurrency.equals(src, ignoreCase = true) &&
                    it.targetCurrency.equals(dst, ignoreCase = true) &&
                    it.effectiveAtMillis <= asOfMillis &&
                    it.rate > 0.0
            }
            .maxWithOrNull(compareBy<FxRateEntity> { it.effectiveAtMillis }.thenBy { it.updatedAtMillis }.thenBy { it.id })
        if (direct != null) {
            return direct.rate to direct.rateSource
        }

        val reverse = fxRates
            .filter {
                it.sourceCurrency.equals(dst, ignoreCase = true) &&
                    it.targetCurrency.equals(src, ignoreCase = true) &&
                    it.effectiveAtMillis <= asOfMillis &&
                    it.rate > 0.0
            }
            .maxWithOrNull(compareBy<FxRateEntity> { it.effectiveAtMillis }.thenBy { it.updatedAtMillis }.thenBy { it.id })
        if (reverse != null) {
            return (1.0 / reverse.rate) to reverse.rateSource
        }

        return null
    }

    fun convertAmount(
        amount: Long,
        sourceCurrency: String,
        targetCurrency: String,
        fxRates: List<FxRateEntity>,
        asOfMillis: Long = System.currentTimeMillis()
    ): FxConversionResult {
        val src = sourceCurrency.trim().uppercase(Locale.US).ifBlank { "IDR" }
        val dst = targetCurrency.trim().uppercase(Locale.US).ifBlank { "IDR" }
        val resolved = resolveRate(src, dst, fxRates, asOfMillis)
        return if (resolved != null) {
            val (rate, source) = resolved
            FxConversionResult(
                convertedAmount = (amount.toDouble() * rate).roundToLong(),
                appliedRate = rate,
                source = source,
                isMissingRate = false,
                missingPair = null
            )
        } else {
            FxConversionResult(
                convertedAmount = null,
                appliedRate = null,
                source = null,
                isMissingRate = true,
                missingPair = src to dst
            )
        }
    }

    fun convertTransactionToBase(
        tx: TransactionEntity,
        accountsById: Map<Long, AccountEntity>,
        baseCurrency: String,
        fxRates: List<FxRateEntity>
    ): FxConversionResult {
        val txCurrency = tx.originalCurrency.trim().uppercase(Locale.US)
            .ifBlank { accountsById[tx.accountId]?.currencyCode?.uppercase(Locale.US) ?: "IDR" }
        val dst = baseCurrency.trim().uppercase(Locale.US).ifBlank { "IDR" }
        if (txCurrency == dst) {
            return FxConversionResult(tx.amount, 1.0, FxRateSource.IDENTITY, false, null)
        }
        if (tx.baseCurrencyAtTx.equals(dst, ignoreCase = true) && (tx.fxRateToBaseApplied ?: 0.0) > 0.0) {
            val rate = tx.fxRateToBaseApplied!!
            val src = runCatching { FxRateSource.valueOf(tx.fxRateSourceAtTx) }.getOrDefault(FxRateSource.MANUAL)
            return FxConversionResult((tx.originalAmount.toDouble() * rate).roundToLong(), rate, src, false, null)
        }
        return convertAmount(tx.originalAmount, txCurrency, dst, fxRates, tx.dateMillis)
    }

    fun summarizeNetWorthInBase(
        baseCurrency: String,
        accounts: List<AccountEntity>,
        stocks: List<StockHoldingEntity>,
        funds: List<MutualFundHoldingEntity>,
        fxRates: List<FxRateEntity>,
        asOfMillis: Long = System.currentTimeMillis()
    ): ConsolidatedCurrencySummary {
        val base = baseCurrency.trim().uppercase(Locale.US).ifBlank { "IDR" }
        val missingPairs = linkedSetOf<Pair<String, String>>()
        val accountBreakdown = mutableListOf<ConsolidatedAccountBalance>()

        var liquidSum = 0L
        var liabilitySum = 0L

        for (account in accounts.filter { !it.isDeleted }) {
            val res = convertAmount(account.currentBalance, account.currencyCode, base, fxRates, asOfMillis)
            if (res.isMissingRate && res.missingPair != null) {
                missingPairs.add(res.missingPair)
            }
            val converted = res.convertedAmount
            if (converted != null) {
                if (account.type == AccountType.LIABILITY) liabilitySum += converted else liquidSum += converted
            }
            accountBreakdown.add(
                ConsolidatedAccountBalance(
                    account = account,
                    nativeAmount = account.currentBalance,
                    convertedAmountInBase = converted,
                    missingRate = res.isMissingRate
                )
            )
        }

        var investSum = 0L
        for (stock in stocks.filter { it.totalLots > 0 }) {
            val nativeVal = stock.totalLots.toLong() * 100L * stock.currentMarketPrice
            val res = convertAmount(nativeVal, "IDR", base, fxRates, asOfMillis)
            if (res.isMissingRate && res.missingPair != null) missingPairs.add(res.missingPair)
            investSum += res.convertedAmount ?: 0L
        }
        for (fund in funds.filter { it.totalUnits > 0.00001 }) {
            val nativeVal = (fund.totalUnits * fund.currentNav).roundToLong()
            val res = convertAmount(nativeVal, fund.currency, base, fxRates, asOfMillis)
            if (res.isMissingRate && res.missingPair != null) missingPairs.add(res.missingPair)
            investSum += res.convertedAmount ?: 0L
        }

        return ConsolidatedCurrencySummary(
            baseCurrency = base,
            convertedLiquidAssets = liquidSum,
            convertedInvestments = investSum,
            convertedLiabilities = liabilitySum,
            convertedNetWorth = liquidSum + investSum - liabilitySum,
            missingPairs = missingPairs.toList(),
            hasIncompleteConversion = missingPairs.isNotEmpty(),
            accountBreakdown = accountBreakdown
        )
    }

    fun formatCurrency(amount: Long, currencyCode: String = "IDR", withSymbol: Boolean = true): String {
        val code = currencyCode.trim().uppercase(Locale.US).ifBlank { "IDR" }
        if (code == "IDR") {
            return FinanceCalculator.formatRupiah(amount, withPrefix = withSymbol)
        }
        val negative = amount < 0L
        val absVal = abs(amount)
        val formatted = NumberFormat.getNumberInstance(Locale.US).format(absVal)
        val symbol = when (code) {
            "USD" -> "$"
            "SGD" -> "S$"
            "EUR" -> "€"
            "GBP" -> "£"
            "JPY" -> "¥"
            "MYR" -> "RM "
            "AUD" -> "A$"
            else -> "$code "
        }
        val prefix = if (withSymbol) symbol else ""
        return if (negative) "-$prefix$formatted" else "$prefix$formatted"
    }
}
