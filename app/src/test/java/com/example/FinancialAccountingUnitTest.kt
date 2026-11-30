package com.example

import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.domain.FinanceCalculator
import com.example.domain.InvestmentAccountingEngine
import com.example.security.BackupCryptoEngine
import com.example.security.SecurityManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FinancialAccountingUnitTest {

    @Test
    fun test1_internalTransfer_neutralNetWorth() {
        // Initial state: SeaBank = Rp1.000.000, BCA = Rp500.000
        val seaBank = AccountEntity(id = 1L, name = "SeaBank", type = AccountType.BANK, initialBalance = 1_000_000L, currentBalance = 1_000_000L)
        val bca = AccountEntity(id = 2L, name = "BCA", type = AccountType.BANK, initialBalance = 500_000L, currentBalance = 500_000L)

        val transferTx = TransactionEntity(
            id = 101L,
            title = "Transfer to BCA",
            amount = 200_000L,
            dateMillis = System.currentTimeMillis(),
            type = TransactionType.TRANSFER,
            accountId = 1L, // from SeaBank
            toAccountId = 2L // to BCA
        )

        val txList = listOf(transferTx)
        val seaBankReconciled = FinanceCalculator.reconcileAccountBalance(seaBank, txList)
        val bcaReconciled = FinanceCalculator.reconcileAccountBalance(bca, txList)

        assertEquals(800_000L, seaBankReconciled)
        assertEquals(700_000L, bcaReconciled)

        val updatedAccounts = listOf(
            seaBank.copy(currentBalance = seaBankReconciled),
            bca.copy(currentBalance = bcaReconciled)
        )
        val totalLiquid = FinanceCalculator.calculateLiquidMoney(updatedAccounts)
        assertEquals(1_500_000L, totalLiquid)

        val netWorth = FinanceCalculator.calculateTotalNetWorth(totalLiquid, 0L, 0L, 0L)
        assertEquals(1_500_000L, netWorth)
    }

    @Test
    fun test2_expense_deductionAndBudgetIsolation() {
        val seaBank = AccountEntity(id = 1L, name = "SeaBank", type = AccountType.BANK, initialBalance = 1_000_000L, currentBalance = 1_000_000L)

        val expenseTx = TransactionEntity(
            id = 102L,
            title = "Food",
            amount = 100_000L,
            dateMillis = System.currentTimeMillis(),
            type = TransactionType.EXPENSE,
            accountId = 1L,
            categoryId = 10L
        )

        val reconciledBalance = FinanceCalculator.reconcileAccountBalance(seaBank, listOf(expenseTx))
        assertEquals(900_000L, reconciledBalance)
    }

    @Test
    fun test3_investmentPurchase_netWorthPreserved() {
        val bca = AccountEntity(id = 2L, name = "BCA", type = AccountType.BANK, initialBalance = 1_000_000L, currentBalance = 1_000_000L)

        // Buy 3 lots of BBCA @ Rp1.000/share (300 shares = Rp300.000)
        val buyResult = InvestmentAccountingEngine.processStockBuy(
            currentStock = null,
            ticker = "BBCA",
            companyName = "Bank Central Asia",
            lotsToBuy = 3,
            pricePerShare = 1_000L,
            buyFee = 0L
        )

        assertEquals(300_000L, buyResult.totalCashRequired)
        assertEquals(3, buyResult.updatedStock.totalLots)
        assertEquals(1_000L, buyResult.updatedStock.avgPricePerShare)

        val buyTx = TransactionEntity(
            id = 103L,
            title = "Beli Saham BBCA",
            amount = buyResult.totalCashRequired,
            dateMillis = System.currentTimeMillis(),
            type = TransactionType.INVESTMENT_BUY,
            accountId = 2L
        )

        val bcaBalance = FinanceCalculator.reconcileAccountBalance(bca, listOf(buyTx))
        assertEquals(700_000L, bcaBalance)

        val stockMarketValue = FinanceCalculator.calculateStockMarketValue(listOf(buyResult.updatedStock))
        assertEquals(300_000L, stockMarketValue)

        val netWorth = FinanceCalculator.calculateTotalNetWorth(
            liquidMoney = bcaBalance,
            stockMarketValue = stockMarketValue,
            mutualFundMarketValue = 0L,
            totalLiabilities = 0L
        )
        assertEquals(1_000_000L, netWorth)
    }

    @Test
    fun test4_investmentPriceIncrease_unrealizedGain() {
        val stock = StockHoldingEntity(
            id = 1L,
            ticker = "BBCA",
            companyName = "Bank Central Asia",
            totalLots = 3, // 300 shares
            totalCostBasis = 300_000L,
            avgPricePerShare = 1_000L,
            currentMarketPrice = 1_166L, // Market value = 3 * 100 * 1166 = 349.800 ~ 350.000
            lastUpdatedMillis = System.currentTimeMillis()
        )

        // Market price increases to 1.167 (market value = 350.100)
        val updatedStock = stock.copy(currentMarketPrice = 1_167L)
        val marketValue = updatedStock.totalLots.toLong() * 100L * updatedStock.currentMarketPrice
        val (unrealizedPL, _) = InvestmentAccountingEngine.calculateStockUnrealizedPL(updatedStock)

        assertEquals(350_100L, marketValue)
        assertEquals(50_100L, unrealizedPL)
    }

    @Test
    fun test5_weightedAverageStockPurchaseWithFees() {
        // Buy 1: 10 lots @ Rp1.000/share with fee Rp5.000
        val buy1 = InvestmentAccountingEngine.processStockBuy(
            currentStock = null,
            ticker = "TLKM",
            companyName = "Telkom Indonesia",
            lotsToBuy = 10,
            pricePerShare = 1_000L,
            buyFee = 5_000L
        )
        assertEquals(10, buy1.updatedStock.totalLots)
        assertEquals(1_005_000L, buy1.updatedStock.totalCostBasis)
        assertEquals(1_005L, buy1.updatedStock.avgPricePerShare)

        // Buy 2: 10 lots @ Rp1.200/share with fee Rp6.000
        val buy2 = InvestmentAccountingEngine.processStockBuy(
            currentStock = buy1.updatedStock,
            ticker = "TLKM",
            companyName = "Telkom Indonesia",
            lotsToBuy = 10,
            pricePerShare = 1_200L,
            buyFee = 6_000L
        )
        assertEquals(20, buy2.updatedStock.totalLots)
        // Total Cost Basis = 1.005.000 + (10 * 100 * 1.200) + 6.000 = 1.005.000 + 1.206.000 = 2.211.000
        assertEquals(2_211_000L, buy2.updatedStock.totalCostBasis)
        // Avg Price = 2.211.000 / 2.000 shares = 1.105
        assertEquals(1_105L, buy2.updatedStock.avgPricePerShare)
    }

    @Test
    fun test6_partialStockSale_realizedPLAndFees() {
        val stockHolding = StockHoldingEntity(
            id = 5L,
            ticker = "TLKM",
            companyName = "Telkom Indonesia",
            totalLots = 20,
            totalCostBasis = 2_210_000L,
            avgPricePerShare = 1_105L,
            currentMarketPrice = 1_200L,
            lastUpdatedMillis = System.currentTimeMillis()
        )

        // Sell 5 lots @ Rp1.500/share with fee Rp5.000
        // Shares sold = 5 * 100 = 500 shares
        // Gross proceeds = 500 * 1500 = Rp750.000
        // Cost basis of sold shares = 500 * 1105 = Rp552.500
        // Net cash received = 750.000 - 5.000 = Rp745.000
        // Realized P&L = 750.000 - 552.500 - 5.000 = Rp192.500
        val sellResult = InvestmentAccountingEngine.processStockSell(
            currentStock = stockHolding,
            lotsToSell = 5,
            sellingPricePerShare = 1_500L,
            sellFee = 5_000L
        )

        assertEquals(15, sellResult.updatedStock.totalLots)
        assertEquals(750_000L, sellResult.grossProceeds)
        assertEquals(745_000L, sellResult.netCashReceived)
        assertEquals(552_500L, sellResult.costBasisDeducted)
        assertEquals(192_500L, sellResult.realizedProfitLoss)
    }

    @Test
    fun test7_creditPurchase_increasesLiabilityWithoutDeductingLiquid() {
        val liquidBca = AccountEntity(id = 1L, name = "BCA", type = AccountType.BANK, initialBalance = 1_000_000L, currentBalance = 1_000_000L)
        val creditCard = AccountEntity(id = 2L, name = "BCA Credit Card", type = AccountType.LIABILITY, initialBalance = 0L, currentBalance = 0L)

        // Purchase Rp200.000 on credit card
        val expenseTx = TransactionEntity(
            id = 201L,
            title = "Belanja Supermarket",
            amount = 200_000L,
            dateMillis = System.currentTimeMillis(),
            type = TransactionType.EXPENSE,
            accountId = 2L // sourced from liability
        )

        val txList = listOf(expenseTx)
        val bcaBalance = FinanceCalculator.reconcileAccountBalance(liquidBca, txList)
        val creditDebt = FinanceCalculator.reconcileAccountBalance(creditCard, txList)

        // Liquid account remains 1.000.000
        assertEquals(1_000_000L, bcaBalance)
        // Debt increases to 200.000
        assertEquals(200_000L, creditDebt)

        val netWorth = FinanceCalculator.calculateTotalNetWorth(
            liquidMoney = bcaBalance,
            stockMarketValue = 0L,
            mutualFundMarketValue = 0L,
            totalLiabilities = creditDebt
        )
        // Net worth decreases from 1.000.000 to 800.000
        assertEquals(800_000L, netWorth)
    }

    @Test
    fun test8_debtRepayment_preservesNetWorthAndZeroDoubleCounting() {
        val liquidBca = AccountEntity(id = 1L, name = "BCA", type = AccountType.BANK, initialBalance = 1_000_000L, currentBalance = 1_000_000L)
        val creditCard = AccountEntity(id = 2L, name = "BCA Credit Card", type = AccountType.LIABILITY, initialBalance = 200_000L, currentBalance = 200_000L)

        // Repay Rp200.000 debt from BCA
        val payDebtTx = TransactionEntity(
            id = 202L,
            title = "Bayar Tagihan Kartu Kredit",
            amount = 200_000L,
            dateMillis = System.currentTimeMillis(),
            type = TransactionType.DEBT_PAYMENT,
            accountId = 1L, // from BCA
            toAccountId = 2L // to Credit Card
        )

        val txList = listOf(payDebtTx)
        val bcaBalance = FinanceCalculator.reconcileAccountBalance(liquidBca, txList)
        val creditDebt = FinanceCalculator.reconcileAccountBalance(creditCard, txList)

        // BCA decreases by 200.000 to 800.000
        assertEquals(800_000L, bcaBalance)
        // Outstanding debt decreases to 0
        assertEquals(0L, creditDebt)

        // Net worth remains 800.000 (800.000 liquid - 0 debt = 800.000)
        val netWorth = FinanceCalculator.calculateTotalNetWorth(
            liquidMoney = bcaBalance,
            stockMarketValue = 0L,
            mutualFundMarketValue = 0L,
            totalLiabilities = creditDebt
        )
        assertEquals(800_000L, netWorth)
    }

    @Test
    fun test9_encryptedBackupAndIntegrity() {
        val samplePayload = """{"version":1,"accounts":[{"uuid":"acc-1","name":"BCA","currentBalance":500000}]}"""
        val passphrase = "VeloraSecurePassphrase!2026"

        val encryptedBytes = BackupCryptoEngine.encryptBackup(samplePayload, passphrase)
        assertTrue(encryptedBytes.isNotEmpty())

        val decryptedPayload = BackupCryptoEngine.decryptBackup(encryptedBytes, passphrase)
        assertEquals(samplePayload, decryptedPayload)
    }

    @Test
    fun test10_pbkdf2PinHashing() {
        val pin = "123456"
        val salt = SecurityManager.generateSalt()
        val hash1 = SecurityManager.hashPin(pin, salt)
        val hash2 = SecurityManager.hashPin(pin, salt)

        assertEquals(hash1, hash2)

        val wrongHash = SecurityManager.hashPin("654321", salt)
        assertFalse(hash1 == wrongHash)
    }
}
