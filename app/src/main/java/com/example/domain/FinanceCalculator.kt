package com.example.domain

import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType

object FinanceCalculator {

    /**
     * Available liquid money across active asset accounts: Bank, Cash, E-Wallet.
     * Excludes liability accounts.
     */
    fun calculateLiquidMoney(accounts: List<AccountEntity>): Long {
        return accounts
            .filter { !it.isDeleted && (it.type == AccountType.BANK || it.type == AccountType.CASH || it.type == AccountType.EWALLET) }
            .sumOf { it.currentBalance }
    }

    /**
     * Total liabilities representing positive outstanding debt across all liability accounts.
     */
    fun calculateTotalLiabilities(accounts: List<AccountEntity>): Long {
        return accounts
            .filter { !it.isDeleted && it.type == AccountType.LIABILITY }
            .sumOf { it.currentBalance }
    }

    /**
     * Total stock market value based on current market prices.
     * Indonesian standard: 1 lot = 100 shares.
     */
    fun calculateStockMarketValue(stocks: List<StockHoldingEntity>): Long {
        return stocks.sumOf { stock ->
            if (stock.totalLots > 0) {
                stock.totalLots.toLong() * 100L * stock.currentMarketPrice
            } else 0L
        }
    }

    /**
     * Total mutual fund market value based on current NAV.
     */
    fun calculateMutualFundMarketValue(funds: List<MutualFundHoldingEntity>): Long {
        return funds.sumOf { fund ->
            if (fund.totalUnits > 0.0) {
                (fund.totalUnits * fund.currentNav).toLong()
            } else 0L
        }
    }

    /**
     * Total Net Worth:
     * Liquid Assets + Stock Market Value + Mutual Fund Market Value - Total Liabilities
     */
    fun calculateTotalNetWorth(
        liquidMoney: Long,
        stockMarketValue: Long,
        mutualFundMarketValue: Long,
        totalLiabilities: Long
    ): Long {
        return liquidMoney + stockMarketValue + mutualFundMarketValue - totalLiabilities
    }

    /**
     * Authoritative balance calculation from opening balance + full transaction history.
     */
    fun reconcileAccountBalance(
        account: AccountEntity,
        transactions: List<TransactionEntity>
    ): Long {
        if (account.type == AccountType.LIABILITY) {
            // Liability account:
            // Starts at initial debt.
            // Increased by EXPENSE made with this credit/paylater account.
            // Decreased by DEBT_PAYMENT / TRANSFER where toAccountId == account.id.
            var debt = account.initialBalance
            for (tx in transactions) {
                if (tx.accountId == account.id && tx.type == TransactionType.EXPENSE) {
                    debt += tx.amount
                } else if (tx.toAccountId == account.id && (tx.type == TransactionType.DEBT_PAYMENT || tx.type == TransactionType.TRANSFER)) {
                    debt -= tx.amount
                } else if (tx.accountId == account.id && tx.type == TransactionType.INCOME) {
                    // Refund or credit reversal
                    debt -= tx.amount
                }
            }
            return maxOf(0L, debt)
        } else {
            // Liquid asset account (BANK, CASH, EWALLET):
            var balance = account.initialBalance
            for (tx in transactions) {
                when (tx.type) {
                    TransactionType.INCOME -> {
                        if (tx.accountId == account.id) {
                            balance += tx.amount
                        }
                    }
                    TransactionType.EXPENSE -> {
                        if (tx.accountId == account.id) {
                            balance -= tx.amount
                        }
                    }
                    TransactionType.TRANSFER, TransactionType.DEBT_PAYMENT -> {
                        if (tx.accountId == account.id) {
                            // Outgoing transfer or debt payment
                            balance -= tx.amount
                        }
                        if (tx.toAccountId == account.id) {
                            // Incoming transfer to liquid account
                            balance += tx.amount
                        }
                    }
                    TransactionType.INVESTMENT_BUY -> {
                        if (tx.accountId == account.id) {
                            balance -= tx.amount
                        }
                    }
                    TransactionType.INVESTMENT_SELL -> {
                        if (tx.accountId == account.id) {
                            balance += tx.amount
                        }
                    }
                }
            }
            return balance
        }
    }

    /**
     * Formats integer Rupiah into Indonesian currency display string.
     * Example: 1500000 -> "Rp1.500.000"
     */
    fun formatRupiah(amount: Long, withPrefix: Boolean = true): String {
        val isNegative = amount < 0
        val absAmount = kotlin.math.abs(amount)
        val formattedNumber = String.format(java.util.Locale.GERMAN, "%,d", absAmount)
        val prefix = if (withPrefix) "Rp" else ""
        return if (isNegative) "-$prefix$formattedNumber" else "$prefix$formattedNumber"
    }

    fun formatCurrency(amount: Long, currencyCode: String = "IDR", withSymbol: Boolean = true): String {
        return FxCurrencyEngine.formatCurrency(amount, currencyCode, withSymbol)
    }

    fun formatCompact(amount: Long, currencyCode: String = "IDR"): String {
        val sign = if (amount < 0L) "-" else ""
        val absVal = kotlin.math.abs(amount).toDouble()
        val sym = when (currencyCode.uppercase(java.util.Locale.US)) {
            "IDR" -> "Rp"
            "USD" -> "$"
            "SGD" -> "S$"
            "EUR" -> "€"
            "JPY" -> "¥"
            "GBP" -> "£"
            "AUD" -> "A$"
            "MYR" -> "RM"
            else -> "$currencyCode "
        }
        return when {
            absVal >= 1_000_000_000_000.0 -> String.format(java.util.Locale.US, "%s%s%.1fT", sign, sym, absVal / 1_000_000_000_000.0)
            absVal >= 1_000_000_000.0 -> String.format(java.util.Locale.US, "%s%s%.1fB", sign, sym, absVal / 1_000_000_000.0)
            absVal >= 1_000_000.0 -> String.format(java.util.Locale.US, "%s%s%.1fM", sign, sym, absVal / 1_000_000.0)
            absVal >= 1_000.0 -> String.format(java.util.Locale.US, "%s%s%.0fK", sign, sym, absVal / 1_000.0)
            else -> "$sign$sym${kotlin.math.abs(amount)}"
        }
    }

    /**
     * Calculate savings rate percentage:
     * ((Total Income - Total Expenses) / Total Income) * 100
     */
    fun calculateSavingsRate(totalIncome: Long, totalExpense: Long): Int {
        if (totalIncome <= 0L) return 0
        val surplus = totalIncome - totalExpense
        if (surplus <= 0L) return 0
        return ((surplus.toDouble() / totalIncome.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }

    data class AssetClassBreakdown(
        val bankBalance: Long,
        val ewalletBalance: Long,
        val cashBalance: Long,
        val stockMarketValue: Long,
        val mutualFundMarketValue: Long
    ) {
        val totalGrossAssets: Long
            get() = bankBalance + ewalletBalance + cashBalance + stockMarketValue + mutualFundMarketValue
    }

    data class NetWorthBreakdown(
        val netWorth: Long,
        val totalGrossAssets: Long,
        val totalLiabilities: Long,
        val liquidMoney: Long,
        val totalInvestmentValue: Long,
        val assetClasses: AssetClassBreakdown,
        val liquidAccounts: List<AccountEntity>,
        val liabilityAccounts: List<AccountEntity>,
        val activeStocks: List<StockHoldingEntity>,
        val activeFunds: List<MutualFundHoldingEntity>,
        val lastValuationMillis: Long
    )

    /**
     * Authoritative Net Worth = Liquid Assets (Bank + E-Wallet + Cash)
     * + Stock Market Value + Mutual Fund Market Value - Liabilities.
     * Virtual savings goals and internal transfers are never double-counted.
     */
    fun calculateNetWorthBreakdown(
        accounts: List<AccountEntity>,
        stocks: List<StockHoldingEntity>,
        funds: List<MutualFundHoldingEntity>
    ): NetWorthBreakdown {
        val activeAccounts = accounts.filter { !it.isDeleted }
        val liquidAccounts = activeAccounts.filter { it.type != AccountType.LIABILITY }
        val liabilityAccounts = activeAccounts.filter { it.type == AccountType.LIABILITY }

        val bankBalance = liquidAccounts.filter { it.type == AccountType.BANK }.sumOf { it.currentBalance }
        val ewalletBalance = liquidAccounts.filter { it.type == AccountType.EWALLET }.sumOf { it.currentBalance }
        val cashBalance = liquidAccounts.filter { it.type == AccountType.CASH }.sumOf { it.currentBalance }
        val liquidMoney = bankBalance + ewalletBalance + cashBalance

        val activeStocks = stocks.filter { it.totalLots > 0 }
        val activeFunds = funds.filter { it.totalUnits > 0.0 }

        val stockVal = calculateStockMarketValue(activeStocks)
        val fundVal = calculateMutualFundMarketValue(activeFunds)
        val totalInvest = stockVal + fundVal
        val liabilities = calculateTotalLiabilities(activeAccounts)
        val grossAssets = liquidMoney + totalInvest
        val netWorth = grossAssets - liabilities

        val lastVal = listOfNotNull(
            activeStocks.maxOfOrNull { it.lastUpdatedMillis },
            activeFunds.maxOfOrNull { it.lastUpdatedMillis }
        ).maxOrNull() ?: 0L

        return NetWorthBreakdown(
            netWorth = netWorth,
            totalGrossAssets = grossAssets,
            totalLiabilities = liabilities,
            liquidMoney = liquidMoney,
            totalInvestmentValue = totalInvest,
            assetClasses = AssetClassBreakdown(
                bankBalance = bankBalance,
                ewalletBalance = ewalletBalance,
                cashBalance = cashBalance,
                stockMarketValue = stockVal,
                mutualFundMarketValue = fundVal
            ),
            liquidAccounts = liquidAccounts,
            liabilityAccounts = liabilityAccounts,
            activeStocks = activeStocks,
            activeFunds = activeFunds,
            lastValuationMillis = lastVal
        )
    }
}
