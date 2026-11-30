package com.example.data.repository

import android.net.Uri
import android.util.Log
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.InvestmentLogoStorage
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AssetType
import com.example.data.model.BillCategory
import com.example.data.model.BillEntity
import com.example.data.model.BillPaymentEntity
import com.example.data.model.BillRecurrence
import com.example.data.model.BillStatus
import com.example.data.model.BudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.ContributionCadence
import com.example.data.model.GoalCategory
import com.example.data.model.GoalContributionEntity
import com.example.data.model.GoalContributionType
import com.example.data.model.GoalStatus
import com.example.data.model.InvestmentAction
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.MarketPriceSnapshotEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundType
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.SnapshotSource
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.WhatIfScenarioEntity
import com.example.data.model.WhatIfScenarioType
import com.example.data.remote.MutualFundDirectoryEntry
import com.example.data.remote.MutualFundNavParser
import com.example.domain.BillTrackerEngine
import com.example.domain.FinanceCalculator
import com.example.domain.InvestmentAccountingEngine
import com.example.domain.MutualFundSwitchEngine
import com.example.domain.ParsedTransactionDraft
import com.example.domain.SwitchReversalEligibility
import com.example.domain.SwitchSettlementStatuses
import com.example.security.Base64Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToLong

class VeloraRepository(
    private val db: AppDatabase,
    private val logoStorage: InvestmentLogoStorage? = null
) {
    private val accountDao = db.accountDao()
    private val transactionDao = db.transactionDao()
    private val ledgerDao = db.investmentLedgerDao()
    private val stockDao = db.stockHoldingDao()
    private val fundDao = db.mutualFundHoldingDao()
    private val snapshotDao = db.marketPriceSnapshotDao()
    private val categoryDao = db.categoryDao()
    private val budgetDao = db.budgetDao()
    private val billDao = db.billDao()
    private val billPaymentDao = db.billPaymentDao()
    private val savingsGoalDao = db.savingsGoalDao()
    private val goalContributionDao = db.goalContributionDao()
    private val whatIfScenarioDao = db.whatIfScenarioDao()
    val v2: VeloraV2Repository = VeloraV2Repository(db)

    val activeAccounts: Flow<List<AccountEntity>> = accountDao.getAllActiveAccounts()
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactions()
    val allLedger: Flow<List<InvestmentTransactionEntity>> = ledgerDao.getAllLedger()
    val activeStocks: Flow<List<StockHoldingEntity>> = stockDao.getAllActiveStocks()
    val allStocks: Flow<List<StockHoldingEntity>> = stockDao.getAllStocks()
    val activeFunds: Flow<List<MutualFundHoldingEntity>> = fundDao.getAllActiveFunds()
    val allFunds: Flow<List<MutualFundHoldingEntity>> = fundDao.getAllFunds()
    val allSnapshots: Flow<List<MarketPriceSnapshotEntity>> = snapshotDao.getAllSnapshots()
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.getAllCategories()
    val allBudgets: Flow<List<BudgetEntity>> = budgetDao.getAllBudgets()
    val allBills: Flow<List<BillEntity>> = billDao.getAllBills()
    val allBillPayments: Flow<List<BillPaymentEntity>> = billPaymentDao.getAllPayments()
    val allSavingsGoals: Flow<List<SavingsGoalEntity>> = savingsGoalDao.getAllGoals()
    val allGoalContributions: Flow<List<GoalContributionEntity>> = goalContributionDao.getAllContributions()
    val allWhatIfScenarios: Flow<List<WhatIfScenarioEntity>> = whatIfScenarioDao.getAllScenarios()

    fun getBudgetsForMonth(monthYear: String): Flow<List<BudgetEntity>> =
        budgetDao.getBudgetsForMonth(monthYear)

    fun getTransactionsBetween(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>> =
        transactionDao.getTransactionsBetween(startMillis, endMillis)

    suspend fun getAllStocksSync(): List<StockHoldingEntity> = stockDao.getAllStocksSync()
    suspend fun getAllFundsSync(): List<MutualFundHoldingEntity> = fundDao.getAllFundsSync()

    suspend fun initializeDefaultDataIfEmpty() {
        db.withTransaction {
            val accounts = accountDao.getAllAccountsSync()
            if (accounts.isEmpty()) {
                val defaults = listOf(
                    AccountEntity(name = "SeaBank", type = AccountType.BANK, initialBalance = 0L, currentBalance = 0L, colorHex = "#FF5722"),
                    AccountEntity(name = "BCA", type = AccountType.BANK, initialBalance = 0L, currentBalance = 0L, colorHex = "#00569B"),
                    AccountEntity(name = "Cash", type = AccountType.CASH, initialBalance = 0L, currentBalance = 0L, colorHex = "#10B981"),
                    AccountEntity(name = "GoPay", type = AccountType.EWALLET, initialBalance = 0L, currentBalance = 0L, colorHex = "#00AED6"),
                    AccountEntity(name = "DANA", type = AccountType.EWALLET, initialBalance = 0L, currentBalance = 0L, colorHex = "#118EEA")
                )
                accountDao.insertAll(defaults)
            }

            val categories = categoryDao.getAllCategoriesSync()
            if (categories.isEmpty()) {
                val defaultCategories = listOf(
                    CategoryEntity(name = "Food & Dining", group = CategoryGroup.NEEDS, iconName = "restaurant", colorHex = "#F59E0B"),
                    CategoryEntity(name = "Groceries", group = CategoryGroup.NEEDS, iconName = "shopping_cart", colorHex = "#10B981"),
                    CategoryEntity(name = "Transportation", group = CategoryGroup.NEEDS, iconName = "directions_car", colorHex = "#3B82F6"),
                    CategoryEntity(name = "Bills & Utilities", group = CategoryGroup.NEEDS, iconName = "receipt_long", colorHex = "#EF4444"),
                    CategoryEntity(name = "Education", group = CategoryGroup.NEEDS, iconName = "school", colorHex = "#8B5CF6"),
                    CategoryEntity(name = "Health & Medical", group = CategoryGroup.NEEDS, iconName = "medical_services", colorHex = "#EC4899"),
                    CategoryEntity(name = "Entertainment", group = CategoryGroup.WANTS, iconName = "movie", colorHex = "#6366F1"),
                    CategoryEntity(name = "Shopping", group = CategoryGroup.WANTS, iconName = "local_mall", colorHex = "#F43F5E"),
                    CategoryEntity(name = "Hobbies", group = CategoryGroup.WANTS, iconName = "sports_esports", colorHex = "#14B8A6"),
                    CategoryEntity(name = "Travel & Holiday", group = CategoryGroup.WANTS, iconName = "flight", colorHex = "#06B6D4"),
                    CategoryEntity(name = "Subscriptions", group = CategoryGroup.WANTS, iconName = "subscriptions", colorHex = "#A855F7"),
                    CategoryEntity(name = "Gifts & Donations", group = CategoryGroup.OTHER, iconName = "volunteer_activism", colorHex = "#EAB308"),
                    CategoryEntity(name = "Other Expenses", group = CategoryGroup.OTHER, iconName = "more_horiz", colorHex = "#64748B"),
                    CategoryEntity(name = "Salary", group = CategoryGroup.INCOME, iconName = "payments", colorHex = "#10B981"),
                    CategoryEntity(name = "Monthly Allowance", group = CategoryGroup.INCOME, iconName = "savings", colorHex = "#059669"),
                    CategoryEntity(name = "Freelance & Consulting", group = CategoryGroup.INCOME, iconName = "work", colorHex = "#0D9488"),
                    CategoryEntity(name = "Business Income", group = CategoryGroup.INCOME, iconName = "storefront", colorHex = "#0284C7"),
                    CategoryEntity(name = "Gifts Received", group = CategoryGroup.INCOME, iconName = "card_giftcard", colorHex = "#D97706"),
                    CategoryEntity(name = "Other Income", group = CategoryGroup.INCOME, iconName = "attach_money", colorHex = "#16A34A")
                )
                categoryDao.insertAll(defaultCategories)
            }
        }
    }

    suspend fun createAccount(
        name: String,
        type: AccountType,
        initialBalance: Long,
        colorHex: String,
        accountNumber: String = "",
        currencyCode: String = "IDR"
    ): Long {
        val account = AccountEntity(
            name = name.trim(),
            type = type,
            initialBalance = initialBalance,
            currentBalance = initialBalance,
            colorHex = colorHex,
            accountNumber = accountNumber,
            currencyCode = currencyCode.trim().uppercase().ifBlank { "IDR" }
        )
        return accountDao.insert(account)
    }

    suspend fun updateAccount(account: AccountEntity) {
        db.withTransaction {
            accountDao.update(account)
            reconcileSingleAccountBalance(account.id)
        }
    }

    suspend fun deleteAccountSafely(accountId: Long, preservedLabelTemplate: String = "Deleted Account (%s)") {
        db.withTransaction {
            val account = accountDao.getAccountById(accountId) ?: return@withTransaction
            val txs = transactionDao.getAllTransactionsSync().filter { it.accountId == accountId || it.toAccountId == accountId }
            if (txs.isEmpty()) {
                accountDao.delete(account)
            } else {
                val preservedName = String.format(preservedLabelTemplate, account.name)
                accountDao.markDeleted(accountId, preservedName)
            }
        }
    }

    suspend fun recordIncome(
        title: String,
        amount: Long,
        dateMillis: Long,
        destinationAccountId: Long,
        categoryId: Long?,
        notes: String?
    ): Long {
        return db.withTransaction {
            val tx = TransactionEntity(
                title = title.trim(),
                amount = amount,
                dateMillis = dateMillis,
                type = TransactionType.INCOME,
                accountId = destinationAccountId,
                categoryId = categoryId,
                notes = notes?.trim()
            )
            val txId = transactionDao.insert(tx)
            reconcileSingleAccountBalance(destinationAccountId)
            txId
        }
    }

    suspend fun recordExpense(
        title: String,
        amount: Long,
        dateMillis: Long,
        sourceAccountId: Long,
        categoryId: Long?,
        notes: String?
    ): Long {
        return db.withTransaction {
            val tx = TransactionEntity(
                title = title.trim(),
                amount = amount,
                dateMillis = dateMillis,
                type = TransactionType.EXPENSE,
                accountId = sourceAccountId,
                categoryId = categoryId,
                notes = notes?.trim()
            )
            val txId = transactionDao.insert(tx)
            reconcileSingleAccountBalance(sourceAccountId)
            txId
        }
    }

    suspend fun recordInternalTransfer(
        title: String,
        amount: Long,
        dateMillis: Long,
        fromAccountId: Long,
        toAccountId: Long,
        notes: String?,
        isIndonesian: Boolean = true
    ): Long {
        require(fromAccountId != toAccountId) {
            if (isIndonesian) "Akun sumber dan tujuan tidak boleh sama" else "Source and destination accounts cannot be the same"
        }
        return db.withTransaction {
            val defaultTitle = if (isIndonesian) "Transfer Internal" else "Internal Transfer"
            val tx = TransactionEntity(
                title = if (title.isBlank()) defaultTitle else title.trim(),
                amount = amount,
                dateMillis = dateMillis,
                type = TransactionType.TRANSFER,
                accountId = fromAccountId,
                toAccountId = toAccountId,
                notes = notes?.trim()
            )
            val txId = transactionDao.insert(tx)
            reconcileSingleAccountBalance(fromAccountId)
            reconcileSingleAccountBalance(toAccountId)
            txId
        }
    }

    suspend fun recordDebtPayment(
        title: String,
        amount: Long,
        dateMillis: Long,
        liquidAccountId: Long,
        liabilityAccountId: Long,
        notes: String?,
        isIndonesian: Boolean = true
    ): Long {
        return db.withTransaction {
            val defaultTitle = if (isIndonesian) "Pembayaran Tagihan / Hutang" else "Debt / Bill Payment"
            val tx = TransactionEntity(
                title = if (title.isBlank()) defaultTitle else title.trim(),
                amount = amount,
                dateMillis = dateMillis,
                type = TransactionType.DEBT_PAYMENT,
                accountId = liquidAccountId,
                toAccountId = liabilityAccountId,
                notes = notes?.trim()
            )
            val txId = transactionDao.insert(tx)
            reconcileSingleAccountBalance(liquidAccountId)
            reconcileSingleAccountBalance(liabilityAccountId)
            txId
        }
    }

    suspend fun recordStockBuy(
        ticker: String,
        companyName: String,
        lotsToBuy: Int,
        pricePerShare: Long,
        fee: Long,
        dateMillis: Long,
        sourceAccountId: Long,
        notes: String?,
        isIndonesian: Boolean = true,
        exchange: String = "IDX"
    ) {
        val cleanTicker = ticker.uppercase().trim()
        db.withTransaction {
            require(accountDao.getAccountById(sourceAccountId) != null) {
                if (isIndonesian) "Akun sumber dana tidak ditemukan" else "Funding source account not found"
            }
            val existingStock = stockDao.getStockByTicker(cleanTicker)
            val buyResult = InvestmentAccountingEngine.processStockBuy(
                currentStock = existingStock,
                ticker = cleanTicker,
                companyName = companyName,
                lotsToBuy = lotsToBuy,
                pricePerShare = pricePerShare,
                buyFee = fee,
                timestamp = dateMillis,
                exchange = exchange
            )
            val savedStockId = if (existingStock != null) {
                stockDao.update(buyResult.updatedStock)
                existingStock.id
            } else {
                stockDao.insert(buyResult.updatedStock)
            }

            val ledgerEntry = InvestmentTransactionEntity(
                assetType = AssetType.STOCK,
                assetId = savedStockId,
                tickerOrName = cleanTicker,
                actionType = InvestmentAction.BUY,
                unitsOrLots = lotsToBuy.toDouble(),
                pricePerUnit = pricePerShare,
                grossAmount = buyResult.grossCost,
                feeAmount = fee,
                dateMillis = dateMillis,
                sourceAccountId = sourceAccountId,
                notes = notes?.trim(),
                pricePerUnitDecimal = pricePerShare.toDouble(),
                grossAmountDecimal = buyResult.grossCost.toDouble()
            )
            val ledgerId = ledgerDao.insert(ledgerEntry)

            val txTitle = if (isIndonesian) {
                "Beli Saham $cleanTicker ($lotsToBuy Lot)"
            } else {
                "Buy Stock $cleanTicker ($lotsToBuy ${if (lotsToBuy == 1) "Lot" else "Lots"})"
            }
            val cashTx = TransactionEntity(
                title = txTitle,
                amount = buyResult.totalCashRequired,
                dateMillis = dateMillis,
                type = TransactionType.INVESTMENT_BUY,
                accountId = sourceAccountId,
                notes = notes?.trim(),
                linkedInvestmentTxId = ledgerId
            )
            transactionDao.insert(cashTx)
            reconcileSingleAccountBalance(sourceAccountId)

            upsertValuationSnapshot(
                assetType = AssetType.STOCK,
                assetKey = cleanTicker,
                priceOrNav = pricePerShare.toDouble(),
                recordedAtMillis = dateMillis,
                valuationDateMillis = dateMillis,
                source = SnapshotSource.TRANSACTION
            )
        }
    }

    suspend fun recordStockSell(
        stockId: Long,
        lotsToSell: Int,
        sellingPricePerShare: Long,
        fee: Long,
        dateMillis: Long,
        destinationAccountId: Long,
        notes: String?,
        isIndonesian: Boolean = true
    ) {
        db.withTransaction {
            require(accountDao.getAccountById(destinationAccountId) != null) {
                if (isIndonesian) "Akun tujuan dana tidak ditemukan" else "Proceeds destination account not found"
            }
            val currentStock = stockDao.getStockById(stockId)
                ?: throw IllegalArgumentException(if (isIndonesian) "Saham tidak ditemukan" else "Stock holding not found")
            val sellResult = InvestmentAccountingEngine.processStockSell(
                currentStock = currentStock,
                lotsToSell = lotsToSell,
                sellingPricePerShare = sellingPricePerShare,
                sellFee = fee,
                timestamp = dateMillis
            )
            stockDao.update(sellResult.updatedStock)

            val ledgerEntry = InvestmentTransactionEntity(
                assetType = AssetType.STOCK,
                assetId = stockId,
                tickerOrName = currentStock.ticker,
                actionType = InvestmentAction.SELL,
                unitsOrLots = lotsToSell.toDouble(),
                pricePerUnit = sellingPricePerShare,
                grossAmount = sellResult.grossProceeds,
                feeAmount = fee,
                costBasisDeducted = sellResult.costBasisDeducted,
                realizedProfitLoss = sellResult.realizedProfitLoss,
                dateMillis = dateMillis,
                sourceAccountId = destinationAccountId,
                notes = notes?.trim(),
                pricePerUnitDecimal = sellingPricePerShare.toDouble(),
                grossAmountDecimal = sellResult.grossProceeds.toDouble()
            )
            val ledgerId = ledgerDao.insert(ledgerEntry)

            val txTitle = if (isIndonesian) {
                "Jual Saham ${currentStock.ticker} ($lotsToSell Lot)"
            } else {
                "Sell Stock ${currentStock.ticker} ($lotsToSell ${if (lotsToSell == 1) "Lot" else "Lots"})"
            }
            val cashTx = TransactionEntity(
                title = txTitle,
                amount = sellResult.netCashReceived,
                dateMillis = dateMillis,
                type = TransactionType.INVESTMENT_SELL,
                accountId = destinationAccountId,
                notes = notes?.trim(),
                linkedInvestmentTxId = ledgerId
            )
            transactionDao.insert(cashTx)
            reconcileSingleAccountBalance(destinationAccountId)

            upsertValuationSnapshot(
                assetType = AssetType.STOCK,
                assetKey = currentStock.ticker,
                priceOrNav = sellingPricePerShare.toDouble(),
                recordedAtMillis = dateMillis,
                valuationDateMillis = dateMillis,
                source = SnapshotSource.TRANSACTION
            )
        }
    }

    suspend fun recordStockDividend(
        stockId: Long,
        dividendPerShare: Double,
        eligibleShares: Long,
        totalDividendOverride: Long?,
        dateMillis: Long,
        destinationAccountId: Long,
        notes: String?,
        isIndonesian: Boolean = true
    ) {
        db.withTransaction {
            require(accountDao.getAccountById(destinationAccountId) != null) {
                if (isIndonesian) "Akun penerima dividen tidak ditemukan" else "Dividend receiving account not found"
            }
            val currentStock = stockDao.getStockById(stockId)
                ?: throw IllegalArgumentException(if (isIndonesian) "Saham tidak ditemukan" else "Stock holding not found")

            val result = InvestmentAccountingEngine.processStockCashDividend(
                currentStock = currentStock,
                dividendPerShare = dividendPerShare,
                eligibleShares = eligibleShares,
                totalDividendOverride = totalDividendOverride
            )

            // Prevent accidental duplicate dividend record on the same day with identical amount
            val existingLedger = ledgerDao.getLedgerByAssetSync(stockId, AssetType.STOCK)
            val isDuplicate = existingLedger.any {
                it.actionType == InvestmentAction.DIVIDEND_CASH &&
                    isSameDay(it.dateMillis, dateMillis) &&
                    it.grossAmount == result.totalDividendReceived
            }
            require(!isDuplicate) {
                if (isIndonesian) {
                    "Dividen saham dengan nominal dan tanggal yang sama sudah tercatat"
                } else {
                    "A stock dividend with the same amount and date is already recorded"
                }
            }

            stockDao.update(result.updatedStock)

            val ledgerEntry = InvestmentTransactionEntity(
                assetType = AssetType.STOCK,
                assetId = stockId,
                tickerOrName = currentStock.ticker,
                actionType = InvestmentAction.DIVIDEND_CASH,
                unitsOrLots = (eligibleShares.toDouble() / 100.0),
                pricePerUnit = result.dividendPerShare.roundToLong(),
                grossAmount = result.totalDividendReceived,
                feeAmount = 0L,
                dateMillis = dateMillis,
                sourceAccountId = destinationAccountId,
                notes = notes?.trim(),
                pricePerUnitDecimal = result.dividendPerShare,
                grossAmountDecimal = result.totalDividendReceived.toDouble(),
                dividendPerShareDecimal = result.dividendPerShare,
                eligibleShares = result.eligibleShares
            )
            val ledgerId = ledgerDao.insert(ledgerEntry)

            val cashTx = TransactionEntity(
                title = if (isIndonesian) "Dividen Saham ${currentStock.ticker}" else "Stock Dividend ${currentStock.ticker}",
                amount = result.totalDividendReceived,
                dateMillis = dateMillis,
                type = TransactionType.INCOME,
                accountId = destinationAccountId,
                notes = notes?.trim(),
                linkedInvestmentTxId = ledgerId
            )
            transactionDao.insert(cashTx)
            reconcileSingleAccountBalance(destinationAccountId)
        }
    }

    suspend fun recordMutualFundBuy(
        fundName: String,
        fundManager: String,
        fundType: MutualFundType,
        unitsToBuy: Double,
        navPerUnit: Double,
        fee: Long,
        dateMillis: Long,
        sourceAccountId: Long,
        notes: String?,
        isIndonesian: Boolean = true,
        productCode: String? = null,
        isinCode: String? = null,
        externalProviderId: String? = null,
        currency: String = "IDR",
        ojkName: String? = null,
        valuationDateMillis: Long? = null
    ): Long {
        val cleanName = fundName.trim()
        val cleanExt = externalProviderId?.trim()?.takeIf { it.isNotEmpty() }
        val cleanCode = com.example.data.remote.MutualFundNavParser.sanitizeProductCodeCandidate(
            raw = productCode,
            fundName = cleanName,
            slugId = cleanExt
        )
        val cleanIsin = isinCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        val cleanCurrency = currency.trim().ifBlank { "IDR" }.uppercase()
        val cleanOjkName = ojkName?.trim()?.takeIf { it.isNotEmpty() }
        try {
            return db.withTransaction {
                require(cleanName.isNotBlank()) {
                    if (isIndonesian) "Nama reksa dana wajib diisi" else "Mutual fund name is required"
                }
                require(accountDao.getAccountById(sourceAccountId) != null) {
                    if (isIndonesian) "Akun sumber dana tidak ditemukan" else "Funding source account not found"
                }

                val existingFund = fundDao.getFundByName(cleanName)
                val buyResult = InvestmentAccountingEngine.processMutualFundBuy(
                    currentFund = existingFund,
                    fundName = cleanName,
                    fundManager = fundManager,
                    fundType = fundType,
                    unitsToBuy = unitsToBuy,
                    navPerUnit = navPerUnit,
                    buyFee = fee,
                    timestamp = dateMillis,
                    currency = cleanCurrency,
                    ojkName = cleanOjkName
                )
                val resolvedExistingCode = existingFund?.productCode?.let { prevCode ->
                    com.example.data.remote.MutualFundNavParser.sanitizeProductCodeCandidate(
                        raw = prevCode,
                        fundName = existingFund.fundName,
                        slugId = existingFund.externalProviderId
                    ) ?: prevCode
                }
                val hasNewOrExistingId = (cleanCode ?: resolvedExistingCode) != null ||
                    (cleanIsin ?: existingFund?.isinCode) != null ||
                    (cleanExt ?: existingFund?.externalProviderId) != null
                val resolvedValDate = when {
                    valuationDateMillis != null && valuationDateMillis > 0L -> normalizeValuationDayMillis(valuationDateMillis)
                    (existingFund?.valuationDateMillis ?: 0L) > 0L -> existingFund!!.valuationDateMillis
                    else -> normalizeValuationDayMillis(dateMillis)
                }
                val fundToPersist = buyResult.updatedFund.copy(
                    productCode = cleanCode ?: resolvedExistingCode,
                    isinCode = cleanIsin ?: existingFund?.isinCode,
                    externalProviderId = cleanExt ?: existingFund?.externalProviderId,
                    currency = existingFund?.currency?.takeIf { it.isNotBlank() } ?: cleanCurrency,
                    ojkName = existingFund?.ojkName ?: cleanOjkName,
                    valuationDateMillis = resolvedValDate,
                    navSource = existingFund?.navSource ?: SnapshotSource.TRANSACTION.name,
                    providerSource = existingFund?.providerSource,
                    lastSyncStatus = when {
                        existingFund != null && existingFund.lastSyncStatus !in setOf("MANUAL", "UNMAPPED", "INVALID_MAPPING") ->
                            existingFund.lastSyncStatus
                        hasNewOrExistingId -> "MAPPED"
                        else -> "MANUAL"
                    }
                )
                val fundId = if (existingFund != null) {
                    fundDao.update(fundToPersist)
                    existingFund.id
                } else {
                    fundDao.insert(fundToPersist)
                }

                val ledgerEntry = InvestmentTransactionEntity(
                    assetType = AssetType.MUTUAL_FUND,
                    assetId = fundId,
                    tickerOrName = cleanName,
                    actionType = InvestmentAction.BUY,
                    unitsOrLots = unitsToBuy,
                    pricePerUnit = navPerUnit.roundToLong(),
                    grossAmount = buyResult.grossCost,
                    feeAmount = fee,
                    dateMillis = dateMillis,
                    sourceAccountId = sourceAccountId,
                    notes = notes?.trim(),
                    pricePerUnitDecimal = navPerUnit,
                    grossAmountDecimal = unitsToBuy * navPerUnit
                )
                val ledgerId = ledgerDao.insert(ledgerEntry)

                val cashTx = TransactionEntity(
                    title = if (isIndonesian) "Beli Reksa Dana $cleanName" else "Buy Mutual Fund $cleanName",
                    amount = buyResult.totalCashRequired,
                    dateMillis = dateMillis,
                    type = TransactionType.INVESTMENT_BUY,
                    accountId = sourceAccountId,
                    notes = notes?.trim(),
                    linkedInvestmentTxId = ledgerId
                )
                transactionDao.insert(cashTx)
                reconcileSingleAccountBalance(sourceAccountId)

                upsertValuationSnapshot(
                    assetType = AssetType.MUTUAL_FUND,
                    assetKey = cleanName,
                    priceOrNav = navPerUnit,
                    recordedAtMillis = dateMillis,
                    valuationDateMillis = dateMillis,
                    source = SnapshotSource.TRANSACTION
                )
                fundId
            }
        } catch (e: Exception) {
            Log.e("VeloraRepository", "Failed to record mutual fund purchase for $cleanName", e)
            throw e
        }
    }

    suspend fun recordMutualFundSell(
        fundId: Long,
        unitsToSell: Double,
        sellingNav: Double,
        fee: Long,
        dateMillis: Long,
        destinationAccountId: Long,
        notes: String?,
        isIndonesian: Boolean = true
    ) {
        db.withTransaction {
            require(accountDao.getAccountById(destinationAccountId) != null) {
                if (isIndonesian) "Akun tujuan dana tidak ditemukan" else "Proceeds destination account not found"
            }
            val currentFund = fundDao.getFundById(fundId)
                ?: throw IllegalArgumentException(if (isIndonesian) "Reksa dana tidak ditemukan" else "Mutual fund holding not found")
            val existingLedger = ledgerDao.getLedgerByAssetSync(fundId, AssetType.MUTUAL_FUND)
            val availableUnits = MutualFundSwitchEngine.calculateAvailableUnits(currentFund.totalUnits, existingLedger)
            require(unitsToSell <= availableUnits + 0.0001) {
                if (isIndonesian) {
                    "Unit tersedia hanya ${String.format("%.4f", availableUnits)} karena sebagian unit sedang dipesan untuk switching tertunda"
                } else {
                    "Only ${String.format("%.4f", availableUnits)} units are available because some units are reserved by a pending switch"
                }
            }
            val sellResult = InvestmentAccountingEngine.processMutualFundSell(
                currentFund = currentFund,
                unitsToSell = unitsToSell,
                sellingNav = sellingNav,
                sellFee = fee,
                timestamp = dateMillis
            )
            fundDao.update(sellResult.updatedFund)

            val ledgerEntry = InvestmentTransactionEntity(
                assetType = AssetType.MUTUAL_FUND,
                assetId = fundId,
                tickerOrName = currentFund.fundName,
                actionType = InvestmentAction.SELL,
                unitsOrLots = unitsToSell,
                pricePerUnit = sellingNav.roundToLong(),
                grossAmount = sellResult.grossProceeds,
                feeAmount = fee,
                costBasisDeducted = sellResult.costBasisDeducted,
                realizedProfitLoss = sellResult.realizedProfitLoss,
                dateMillis = dateMillis,
                sourceAccountId = destinationAccountId,
                notes = notes?.trim(),
                pricePerUnitDecimal = sellingNav,
                grossAmountDecimal = unitsToSell * sellingNav
            )
            val ledgerId = ledgerDao.insert(ledgerEntry)

            val cashTx = TransactionEntity(
                title = if (isIndonesian) "Jual Reksa Dana ${currentFund.fundName}" else "Sell Mutual Fund ${currentFund.fundName}",
                amount = sellResult.netCashReceived,
                dateMillis = dateMillis,
                type = TransactionType.INVESTMENT_SELL,
                accountId = destinationAccountId,
                notes = notes?.trim(),
                linkedInvestmentTxId = ledgerId
            )
            transactionDao.insert(cashTx)
            reconcileSingleAccountBalance(destinationAccountId)

            upsertValuationSnapshot(
                assetType = AssetType.MUTUAL_FUND,
                assetKey = currentFund.fundName,
                priceOrNav = sellingNav,
                recordedAtMillis = dateMillis,
                valuationDateMillis = dateMillis,
                source = SnapshotSource.TRANSACTION
            )
        }
    }

    /**
     * Records a reinvested mutual fund dividend distribution (DIVIDEND_REINVESTMENT).
     * Never modifies any bank, cash, or e-wallet account balance and never records cash income.
     */
    suspend fun recordMutualFundDistribution(
        fundId: Long,
        distributionAmount: Double,
        navAtDistribution: Double,
        dateMillis: Long,
        notes: String?,
        isIndonesian: Boolean = true,
        recordDateMillis: Long? = null,
        eligibleUnitsSnapshot: Double? = null
    ) {
        db.withTransaction {
            val currentFund = fundDao.getFundById(fundId)
                ?: throw IllegalArgumentException(if (isIndonesian) "Reksa dana tidak ditemukan" else "Mutual fund holding not found")

            val existingLedger = ledgerDao.getLedgerByAssetSync(fundId, AssetType.MUTUAL_FUND)
            val isDuplicate = existingLedger.any {
                it.actionType == InvestmentAction.DIVIDEND_REINVESTMENT &&
                    isSameDay(it.dateMillis, dateMillis) &&
                    abs(it.effectiveGrossAmount() - distributionAmount) < 0.01
            }
            require(!isDuplicate) {
                if (isIndonesian) {
                    "Distribusi dividen dengan nominal dan tanggal yang sama sudah tercatat"
                } else {
                    "A dividend distribution with the same amount and date is already recorded"
                }
            }

            val resolvedSnapshot = eligibleUnitsSnapshot ?: recordDateMillis?.let { currentFund.totalUnits }
            val result = InvestmentAccountingEngine.processMutualFundDistributionReinvestment(
                currentFund = currentFund,
                distributionAmount = distributionAmount,
                navAtDistribution = navAtDistribution,
                timestamp = dateMillis
            )
            fundDao.update(result.updatedFund)

            val ledgerEntry = InvestmentTransactionEntity(
                assetType = AssetType.MUTUAL_FUND,
                assetId = fundId,
                tickerOrName = currentFund.fundName,
                actionType = InvestmentAction.DIVIDEND_REINVESTMENT,
                unitsOrLots = result.additionalUnits,
                pricePerUnit = navAtDistribution.roundToLong(),
                grossAmount = distributionAmount.roundToLong(),
                feeAmount = 0L,
                dateMillis = dateMillis,
                sourceAccountId = 0L, // Reinvested directly; no cash account involved
                notes = notes?.trim(),
                pricePerUnitDecimal = navAtDistribution,
                grossAmountDecimal = distributionAmount,
                recordDateMillis = recordDateMillis,
                eligibleUnitsSnapshot = resolvedSnapshot
            )
            ledgerDao.insert(ledgerEntry)

            upsertValuationSnapshot(
                assetType = AssetType.MUTUAL_FUND,
                assetKey = currentFund.fundName,
                priceOrNav = navAtDistribution,
                recordedAtMillis = dateMillis,
                valuationDateMillis = dateMillis,
                source = SnapshotSource.TRANSACTION
            )
        }
    }

    /**
     * Records a mutual fund cash dividend (DIVIDEND_CASH) with optional record-date metadata.
     */
    suspend fun recordMutualFundCashDividend(
        fundId: Long,
        amount: Long,
        dateMillis: Long,
        destinationAccountId: Long = 0L,
        recordDateMillis: Long? = null,
        eligibleUnitsSnapshot: Double? = null,
        notes: String? = null,
        isIndonesian: Boolean = true
    ) {
        require(amount > 0L) {
            if (isIndonesian) "Nominal dividen harus lebih dari 0" else "Dividend amount must be greater than 0"
        }
        db.withTransaction {
            val currentFund = fundDao.getFundById(fundId)
                ?: throw IllegalArgumentException(if (isIndonesian) "Reksa dana tidak ditemukan" else "Mutual fund holding not found")
            if (destinationAccountId > 0L) {
                require(accountDao.getAccountById(destinationAccountId) != null) {
                    if (isIndonesian) "Akun penerima dividen tidak ditemukan" else "Dividend receiving account not found"
                }
            }
            val resolvedSnapshot = eligibleUnitsSnapshot ?: recordDateMillis?.let { currentFund.totalUnits }
            val ledgerId = ledgerDao.insert(
                InvestmentTransactionEntity(
                    assetType = AssetType.MUTUAL_FUND,
                    assetId = fundId,
                    tickerOrName = currentFund.fundName,
                    actionType = InvestmentAction.DIVIDEND_CASH,
                    unitsOrLots = resolvedSnapshot ?: currentFund.totalUnits,
                    pricePerUnit = if (currentFund.currentNav > 0.0) currentFund.currentNav.roundToLong() else 0L,
                    grossAmount = amount,
                    feeAmount = 0L,
                    dateMillis = dateMillis,
                    sourceAccountId = destinationAccountId,
                    notes = notes?.trim(),
                    pricePerUnitDecimal = currentFund.currentNav,
                    grossAmountDecimal = amount.toDouble(),
                    recordDateMillis = recordDateMillis,
                    eligibleUnitsSnapshot = resolvedSnapshot
                )
            )
            if (destinationAccountId > 0L) {
                transactionDao.insert(
                    TransactionEntity(
                        title = if (isIndonesian) "Dividen Tunai ${currentFund.fundName}" else "Cash Dividend ${currentFund.fundName}",
                        amount = amount,
                        dateMillis = dateMillis,
                        type = TransactionType.INCOME,
                        accountId = destinationAccountId,
                        notes = notes?.trim(),
                        linkedInvestmentTxId = ledgerId
                    )
                )
                reconcileSingleAccountBalance(destinationAccountId)
            }
        }
    }

    // =====================================================
    // MUTUAL FUND PRODUCT SWITCHING (v1.4.6)
    // =====================================================

    /**
     * Submits a Bibit-style PENDING Mutual Fund Switch without mutating settled holdings
     * or liquid cash balances. Reserves pendingSwitchOutUnits on the source fund so units
     * cannot be double-sold or double-switched before settlement.
     */
    suspend fun submitPendingMutualFundSwitch(
        sourceFundId: Long,
        destFundName: String,
        destFundManager: String,
        destFundType: MutualFundType,
        unitsToSwitch: Double,
        estimatedSourceNav: Double,
        estimatedDestNav: Double,
        estimatedFee: Long = 0L,
        sourceValuationDateMillis: Long = System.currentTimeMillis(),
        destValuationDateMillis: Long = System.currentTimeMillis(),
        submittedAtMillis: Long = System.currentTimeMillis(),
        notes: String? = null,
        destDirectoryEntry: MutualFundDirectoryEntry? = null,
        isIndonesian: Boolean = true
    ): String {
        val cleanDestName = destFundName.trim()
        require(cleanDestName.isNotBlank()) {
            if (isIndonesian) "Pilih reksa dana tujuan terlebih dahulu" else "Please select a destination mutual fund"
        }
        return db.withTransaction {
            val sourceFund = fundDao.getFundById(sourceFundId)
                ?: throw IllegalArgumentException(if (isIndonesian) "Reksa dana sumber tidak ditemukan" else "Source mutual fund holding not found")

            val allFunds = fundDao.getAllFundsSync()
            val dirProdCode = destDirectoryEntry?.let {
                MutualFundNavParser.sanitizeProductCodeCandidate(
                    raw = it.productCode ?: it.ojkCode,
                    fundName = cleanDestName,
                    slugId = it.resolvedExternalId()
                )
            }
            val dirIsin = destDirectoryEntry?.isinCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
            val dirExtId = destDirectoryEntry?.resolvedExternalId()?.trim()?.takeIf { it.isNotEmpty() }

            val existingDest = fundDao.getFundByName(cleanDestName)
                ?: allFunds.firstOrNull { f ->
                    (dirIsin != null && f.isinCode.equals(dirIsin, ignoreCase = true)) ||
                        (dirProdCode != null && f.productCode.equals(dirProdCode, ignoreCase = true)) ||
                        (dirExtId != null && f.externalProviderId.equals(dirExtId, ignoreCase = true))
                }

            require(existingDest?.id != sourceFund.id && !cleanDestName.equals(sourceFund.fundName, ignoreCase = true)) {
                if (isIndonesian) "Reksa dana sumber dan tujuan harus berbeda" else "Source and destination mutual funds must be different"
            }

            val sourceLedger = ledgerDao.getLedgerByAssetSync(sourceFund.id, AssetType.MUTUAL_FUND)
            val isDuplicatePending = sourceLedger.any {
                it.actionType == InvestmentAction.SWITCH_OUT &&
                    it.settlementStatus == SwitchSettlementStatuses.PENDING &&
                    it.linkedAssetName.equals(cleanDestName, ignoreCase = true) &&
                    abs(it.unitsOrLots - unitsToSwitch) <= 0.0001 &&
                    abs(submittedAtMillis - it.dateMillis) <= 5L * 60L * 1000L
            }
            require(!isDuplicatePending) {
                if (isIndonesian) {
                    "Permintaan switching serupa yang masih PENDING sudah tercatat."
                } else {
                    "A duplicate PENDING switch with the same parameters already exists."
                }
            }

            val availableUnits = MutualFundSwitchEngine.calculateAvailableUnits(sourceFund.totalUnits, sourceLedger)
            val preview = MutualFundSwitchEngine.calculateSwitchPreview(
                sourceFund = sourceFund,
                availableUnits = availableUnits,
                unitsToSwitch = unitsToSwitch,
                estimatedSourceNav = estimatedSourceNav,
                estimatedDestNav = estimatedDestNav,
                estimatedFee = estimatedFee
            )

            val resolvedDestManager = destFundManager.trim().ifBlank {
                destDirectoryEntry?.manager?.trim().takeIf { !it.isNullOrBlank() } ?: sourceFund.fundManager
            }
            val resolvedDestName = existingDest?.fundName ?: cleanDestName
            val destFundId = if (existingDest != null) {
                existingDest.id
            } else {
                val hasVerifiedId = dirProdCode != null || dirIsin != null || dirExtId != null
                fundDao.insert(
                    MutualFundHoldingEntity(
                        fundName = cleanDestName,
                        fundManager = resolvedDestManager,
                        fundType = destFundType,
                        totalUnits = 0.0,
                        totalCostBasis = 0L,
                        avgNav = 0.0,
                        currentNav = estimatedDestNav,
                        lastUpdatedMillis = submittedAtMillis,
                        realizedPnlTotal = 0L,
                        totalDistributionsReinvested = 0.0,
                        totalReinvestedUnits = 0.0,
                        productCode = dirProdCode,
                        isinCode = dirIsin,
                        externalProviderId = dirExtId,
                        navSource = if (hasVerifiedId) "DIRECTORY" else "MANUAL",
                        valuationDateMillis = normalizeValuationDayMillis(destValuationDateMillis),
                        lastSyncStatus = if (hasVerifiedId) "MAPPED" else "MANUAL",
                        currency = destDirectoryEntry?.currency?.trim()?.ifBlank { "IDR" }?.uppercase() ?: "IDR",
                        ojkName = destDirectoryEntry?.ojkName?.trim()?.takeIf { it.isNotEmpty() }
                    )
                )
            }

            val switchGroupUuid = UUID.randomUUID().toString()
            val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }
            val normalizedSrcValDate = normalizeValuationDayMillis(sourceValuationDateMillis)
            val normalizedDstValDate = normalizeValuationDayMillis(destValuationDateMillis)

            ledgerDao.insert(
                InvestmentTransactionEntity(
                    assetType = AssetType.MUTUAL_FUND,
                    assetId = sourceFund.id,
                    tickerOrName = sourceFund.fundName,
                    actionType = InvestmentAction.SWITCH_OUT,
                    unitsOrLots = preview.sourceUnitsToRedeem,
                    pricePerUnit = preview.estimatedSourceNav.roundToLong(),
                    grossAmount = preview.estimatedGrossRedemption,
                    feeAmount = preview.estimatedFee,
                    costBasisDeducted = preview.estimatedCostBasisDeducted,
                    realizedProfitLoss = preview.estimatedSourceRealizedPnl,
                    dateMillis = submittedAtMillis,
                    sourceAccountId = 0L,
                    notes = cleanNotes,
                    pricePerUnitDecimal = preview.estimatedSourceNav,
                    grossAmountDecimal = preview.sourceUnitsToRedeem * preview.estimatedSourceNav,
                    switchGroupUuid = switchGroupUuid,
                    linkedAssetId = destFundId,
                    linkedAssetName = resolvedDestName,
                    settlementStatus = SwitchSettlementStatuses.PENDING,
                    estimatedUnitsOrLots = preview.sourceUnitsToRedeem,
                    estimatedPricePerUnitDecimal = preview.estimatedSourceNav,
                    navValuationDateMillis = normalizedSrcValDate
                )
            )

            ledgerDao.insert(
                InvestmentTransactionEntity(
                    assetType = AssetType.MUTUAL_FUND,
                    assetId = destFundId,
                    tickerOrName = resolvedDestName,
                    actionType = InvestmentAction.SWITCH_IN,
                    unitsOrLots = preview.estimatedDestinationUnits,
                    pricePerUnit = preview.estimatedDestinationNav.roundToLong(),
                    grossAmount = preview.estimatedNetProceeds,
                    feeAmount = 0L,
                    dateMillis = submittedAtMillis,
                    sourceAccountId = 0L,
                    notes = cleanNotes,
                    pricePerUnitDecimal = preview.estimatedDestinationNav,
                    grossAmountDecimal = preview.estimatedNetProceeds.toDouble(),
                    switchGroupUuid = switchGroupUuid,
                    linkedAssetId = sourceFund.id,
                    linkedAssetName = sourceFund.fundName,
                    settlementStatus = SwitchSettlementStatuses.PENDING,
                    estimatedUnitsOrLots = preview.estimatedDestinationUnits,
                    estimatedPricePerUnitDecimal = preview.estimatedDestinationNav,
                    navValuationDateMillis = normalizedDstValDate
                )
            )
            switchGroupUuid
        }
    }

    /**
     * Confirms settlement of a PENDING mutual fund switch with final NAVs, fee, valuation dates,
     * and optional unit override. Updates both legs from PENDING -> SETTLED and updates both holdings
     * atomically without creating liquid cash transactions.
     */
    suspend fun confirmPendingMutualFundSwitch(
        switchGroupUuid: String,
        confirmedSourceNav: Double,
        confirmedFee: Long,
        confirmedDestNav: Double,
        confirmedDestUnitsOverride: Double? = null,
        settlementTimestampMillis: Long = System.currentTimeMillis(),
        sourceValuationDateMillis: Long = settlementTimestampMillis,
        destValuationDateMillis: Long = settlementTimestampMillis,
        notes: String? = null,
        isIndonesian: Boolean = true
    ) {
        db.withTransaction {
            val legs = ledgerDao.getLedgerBySwitchGroupUuid(switchGroupUuid)
            val switchOut = legs.firstOrNull { it.actionType == InvestmentAction.SWITCH_OUT }
                ?: throw IllegalArgumentException(if (isIndonesian) "Leg keluar switching tidak ditemukan" else "Switch out leg not found")
            val switchIn = legs.firstOrNull { it.actionType == InvestmentAction.SWITCH_IN }
                ?: throw IllegalArgumentException(if (isIndonesian) "Leg masuk switching tidak ditemukan" else "Switch in leg not found")

            require(
                switchOut.settlementStatus == SwitchSettlementStatuses.PENDING &&
                    switchIn.settlementStatus == SwitchSettlementStatuses.PENDING
            ) {
                if (isIndonesian) "Hanya switching berstatus PENDING yang dapat dikonfirmasi." else "Only PENDING switches can be confirmed."
            }

            val sourceFund = fundDao.getFundById(switchOut.assetId)
                ?: throw IllegalArgumentException(if (isIndonesian) "Reksa dana sumber tidak ditemukan" else "Source mutual fund not found")
            val destFund = fundDao.getFundById(switchIn.assetId)
                ?: throw IllegalArgumentException(if (isIndonesian) "Reksa dana tujuan tidak ditemukan" else "Destination mutual fund not found")

            val result = MutualFundSwitchEngine.processSettledSwitch(
                sourceFund = sourceFund,
                destFund = destFund,
                unitsToSwitch = switchOut.unitsOrLots,
                confirmedSourceNav = confirmedSourceNav,
                confirmedFee = confirmedFee,
                confirmedDestNav = confirmedDestNav,
                confirmedDestUnitsOverride = confirmedDestUnitsOverride,
                settlementTimestampMillis = settlementTimestampMillis,
                sourceValuationDateMillis = normalizeValuationDayMillis(sourceValuationDateMillis),
                destValuationDateMillis = normalizeValuationDayMillis(destValuationDateMillis)
            )

            fundDao.update(result.updatedSourceFund)
            fundDao.update(result.updatedDestFund)

            val updatedNote = notes?.trim()?.takeIf { it.isNotEmpty() }
            val srcValNorm = normalizeValuationDayMillis(sourceValuationDateMillis)
            val dstValNorm = normalizeValuationDayMillis(destValuationDateMillis)

            ledgerDao.update(
                switchOut.copy(
                    unitsOrLots = result.settledSourceUnits,
                    pricePerUnit = confirmedSourceNav.roundToLong(),
                    grossAmount = result.grossRedemption,
                    feeAmount = result.confirmedFee,
                    costBasisDeducted = result.costBasisDeducted,
                    realizedProfitLoss = result.sourceRealizedPnl,
                    dateMillis = settlementTimestampMillis,
                    notes = updatedNote ?: switchOut.notes,
                    pricePerUnitDecimal = confirmedSourceNav,
                    grossAmountDecimal = result.settledSourceUnits * confirmedSourceNav,
                    settlementStatus = SwitchSettlementStatuses.SETTLED,
                    navValuationDateMillis = srcValNorm,
                    settledAtMillis = settlementTimestampMillis
                )
            )

            ledgerDao.update(
                switchIn.copy(
                    unitsOrLots = result.acquiredDestUnits,
                    pricePerUnit = confirmedDestNav.roundToLong(),
                    grossAmount = result.netSwitchedCostBasis,
                    feeAmount = 0L,
                    dateMillis = settlementTimestampMillis,
                    notes = updatedNote ?: switchIn.notes,
                    pricePerUnitDecimal = confirmedDestNav,
                    grossAmountDecimal = result.acquiredDestUnits * confirmedDestNav,
                    settlementStatus = SwitchSettlementStatuses.SETTLED,
                    navValuationDateMillis = dstValNorm,
                    settledAtMillis = settlementTimestampMillis
                )
            )

            upsertValuationSnapshot(
                assetType = AssetType.MUTUAL_FUND,
                assetKey = sourceFund.fundName,
                priceOrNav = confirmedSourceNav,
                recordedAtMillis = settlementTimestampMillis,
                valuationDateMillis = srcValNorm,
                source = SnapshotSource.TRANSACTION
            )
            upsertValuationSnapshot(
                assetType = AssetType.MUTUAL_FUND,
                assetKey = destFund.fundName,
                priceOrNav = confirmedDestNav,
                recordedAtMillis = settlementTimestampMillis,
                valuationDateMillis = dstValNorm,
                source = SnapshotSource.TRANSACTION
            )
        }
    }

    /**
     * Cancels a PENDING switch while preserving immutable audit history:
     * updates both linked legs to CANCELLED without deleting rows and releases reserved units.
     */
    suspend fun cancelPendingMutualFundSwitch(
        switchGroupUuid: String,
        reasonNote: String? = null,
        isIndonesian: Boolean = true
    ) {
        db.withTransaction {
            val legs = ledgerDao.getLedgerBySwitchGroupUuid(switchGroupUuid)
            val switchOut = legs.firstOrNull { it.actionType == InvestmentAction.SWITCH_OUT }
                ?: throw IllegalArgumentException(if (isIndonesian) "Transaksi switching tidak ditemukan" else "Switch transaction not found")
            val switchIn = legs.firstOrNull { it.actionType == InvestmentAction.SWITCH_IN }
                ?: throw IllegalArgumentException(if (isIndonesian) "Pasangan switching tidak ditemukan" else "Linked switch leg not found")

            require(
                switchOut.settlementStatus == SwitchSettlementStatuses.PENDING &&
                    switchIn.settlementStatus == SwitchSettlementStatuses.PENDING
            ) {
                if (isIndonesian) "Hanya switching berstatus PENDING yang dapat dibatalkan." else "Only PENDING switches can be cancelled."
            }

            val now = System.currentTimeMillis()
            val cleanReason = reasonNote?.trim()?.takeIf { it.isNotEmpty() }
            val mergedOutNote = listOfNotNull(switchOut.notes, cleanReason).joinToString(" • ").ifBlank { null }
            val mergedInNote = listOfNotNull(switchIn.notes, cleanReason).joinToString(" • ").ifBlank { null }

            ledgerDao.update(
                switchOut.copy(
                    settlementStatus = SwitchSettlementStatuses.CANCELLED,
                    reversedAtMillis = now,
                    notes = mergedOutNote
                )
            )
            ledgerDao.update(
                switchIn.copy(
                    settlementStatus = SwitchSettlementStatuses.CANCELLED,
                    reversedAtMillis = now,
                    notes = mergedInNote
                )
            )
        }
    }

    /**
     * Checks whether a SETTLED switch can be safely reversed without corrupting destination unit availability,
     * downstream sells/switches, dividend record-date entitlements, or source/destination cost basis.
     */
    suspend fun checkSwitchReversalEligibility(switchGroupUuid: String): SwitchReversalEligibility =
        db.withTransaction {
            val legs = ledgerDao.getLedgerBySwitchGroupUuid(switchGroupUuid)
            val switchOut = legs.firstOrNull { it.actionType == InvestmentAction.SWITCH_OUT }
            val switchIn = legs.firstOrNull { it.actionType == InvestmentAction.SWITCH_IN }
            if (switchOut == null || switchIn == null) {
                return@withTransaction SwitchReversalEligibility.Blocked(
                    reason = com.example.domain.SwitchReversalBlockReason.SWITCH_NOT_FOUND,
                    messageId = "Pasangan transaksi switching tidak ditemukan lengkap.",
                    messageEn = "Linked switching pair could not be found."
                )
            }
            val sourceFund = fundDao.getFundById(switchOut.assetId)
            val destFund = fundDao.getFundById(switchIn.assetId)
            if (sourceFund == null || destFund == null) {
                return@withTransaction SwitchReversalEligibility.Blocked(
                    reason = com.example.domain.SwitchReversalBlockReason.SWITCH_NOT_FOUND,
                    messageId = "Data reksa dana sumber atau tujuan tidak ditemukan.",
                    messageEn = "Source or destination mutual fund holding could not be found."
                )
            }
            val sourceLedger = ledgerDao.getLedgerByAssetSync(sourceFund.id, AssetType.MUTUAL_FUND)
            val destLedger = ledgerDao.getLedgerByAssetSync(destFund.id, AssetType.MUTUAL_FUND)
            MutualFundSwitchEngine.evaluateSwitchReversalDependencies(
                switchGroupUuid = switchGroupUuid,
                sourceFund = sourceFund,
                destFund = destFund,
                sourceFundLedger = sourceLedger,
                destFundLedger = destLedger
            )
        }

    /**
     * Reverses a SETTLED mutual fund switch atomically:
     * 1. Enforces all dependency, consumption, and dividend entitlement guards inside DB transaction.
     * 2. Marks original linked legs as REVERSED (retaining immutable history).
     * 3. Inserts paired SWITCH_REVERSAL audit entries referencing reversalOfLedgerId and switchGroupUuid.
     * 4. Replays both source and destination fund ledgers deterministically (zero duplicate financial effect).
     */
    suspend fun reverseSettledMutualFundSwitch(
        switchGroupUuid: String,
        reasonNote: String? = null,
        isIndonesian: Boolean = true
    ) {
        db.withTransaction {
            val legs = ledgerDao.getLedgerBySwitchGroupUuid(switchGroupUuid)
            val switchOut = legs.firstOrNull { it.actionType == InvestmentAction.SWITCH_OUT }
                ?: throw IllegalArgumentException(if (isIndonesian) "Transaksi switching tidak ditemukan" else "Switch transaction not found")
            val switchIn = legs.firstOrNull { it.actionType == InvestmentAction.SWITCH_IN }
                ?: throw IllegalArgumentException(if (isIndonesian) "Pasangan switching tidak ditemukan" else "Linked switch leg not found")

            val sourceFund = fundDao.getFundById(switchOut.assetId)
                ?: throw IllegalArgumentException(if (isIndonesian) "Reksa dana sumber tidak ditemukan" else "Source mutual fund not found")
            val destFund = fundDao.getFundById(switchIn.assetId)
                ?: throw IllegalArgumentException(if (isIndonesian) "Reksa dana tujuan tidak ditemukan" else "Destination mutual fund not found")

            val sourceLedger = ledgerDao.getLedgerByAssetSync(sourceFund.id, AssetType.MUTUAL_FUND)
            val destLedger = ledgerDao.getLedgerByAssetSync(destFund.id, AssetType.MUTUAL_FUND)
            val eligibility = MutualFundSwitchEngine.evaluateSwitchReversalDependencies(
                switchGroupUuid = switchGroupUuid,
                sourceFund = sourceFund,
                destFund = destFund,
                sourceFundLedger = sourceLedger,
                destFundLedger = destLedger
            )
            if (eligibility is SwitchReversalEligibility.Blocked) {
                throw IllegalStateException(if (isIndonesian) eligibility.messageId else eligibility.messageEn)
            }

            val allowed = eligibility as SwitchReversalEligibility.Allowed
            val now = System.currentTimeMillis()
            val cleanReason = reasonNote?.trim()?.takeIf { it.isNotEmpty() }
            val auditLabelOut = cleanReason
                ?: if (isIndonesian) "Pembalikan switching ke ${allowed.switchOutLeg.linkedAssetName}" else "Reversal of switch to ${allowed.switchOutLeg.linkedAssetName}"
            val auditLabelIn = cleanReason
                ?: if (isIndonesian) "Pembalikan switching dari ${allowed.switchInLeg.linkedAssetName}" else "Reversal of switch from ${allowed.switchInLeg.linkedAssetName}"

            ledgerDao.update(
                allowed.switchOutLeg.copy(
                    settlementStatus = SwitchSettlementStatuses.REVERSED,
                    reversedAtMillis = now
                )
            )
            ledgerDao.update(
                allowed.switchInLeg.copy(
                    settlementStatus = SwitchSettlementStatuses.REVERSED,
                    reversedAtMillis = now
                )
            )

            ledgerDao.insert(
                InvestmentTransactionEntity(
                    assetType = AssetType.MUTUAL_FUND,
                    assetId = allowed.switchOutLeg.assetId,
                    tickerOrName = allowed.switchOutLeg.tickerOrName,
                    actionType = InvestmentAction.SWITCH_REVERSAL,
                    unitsOrLots = allowed.switchOutLeg.unitsOrLots,
                    pricePerUnit = allowed.switchOutLeg.pricePerUnit,
                    grossAmount = allowed.switchOutLeg.grossAmount,
                    feeAmount = allowed.switchOutLeg.feeAmount,
                    costBasisDeducted = allowed.switchOutLeg.costBasisDeducted,
                    realizedProfitLoss = allowed.switchOutLeg.realizedProfitLoss?.let { -it },
                    dateMillis = now,
                    sourceAccountId = 0L,
                    notes = auditLabelOut,
                    pricePerUnitDecimal = allowed.switchOutLeg.pricePerUnitDecimal,
                    grossAmountDecimal = allowed.switchOutLeg.grossAmountDecimal,
                    switchGroupUuid = switchGroupUuid,
                    linkedAssetId = allowed.switchOutLeg.linkedAssetId,
                    linkedAssetName = allowed.switchOutLeg.linkedAssetName,
                    settlementStatus = SwitchSettlementStatuses.REVERSAL,
                    reversalOfLedgerId = allowed.switchOutLeg.id,
                    reversedAtMillis = now
                )
            )

            ledgerDao.insert(
                InvestmentTransactionEntity(
                    assetType = AssetType.MUTUAL_FUND,
                    assetId = allowed.switchInLeg.assetId,
                    tickerOrName = allowed.switchInLeg.tickerOrName,
                    actionType = InvestmentAction.SWITCH_REVERSAL,
                    unitsOrLots = allowed.switchInLeg.unitsOrLots,
                    pricePerUnit = allowed.switchInLeg.pricePerUnit,
                    grossAmount = allowed.switchInLeg.grossAmount,
                    feeAmount = 0L,
                    dateMillis = now,
                    sourceAccountId = 0L,
                    notes = auditLabelIn,
                    pricePerUnitDecimal = allowed.switchInLeg.pricePerUnitDecimal,
                    grossAmountDecimal = allowed.switchInLeg.grossAmountDecimal,
                    switchGroupUuid = switchGroupUuid,
                    linkedAssetId = allowed.switchInLeg.linkedAssetId,
                    linkedAssetName = allowed.switchInLeg.linkedAssetName,
                    settlementStatus = SwitchSettlementStatuses.REVERSAL,
                    reversalOfLedgerId = allowed.switchInLeg.id,
                    reversedAtMillis = now
                )
            )

            replayAssetLedger(AssetType.MUTUAL_FUND, sourceFund.id)
            replayAssetLedger(AssetType.MUTUAL_FUND, destFund.id)
        }
    }

    suspend fun editInvestmentTransaction(
        edited: InvestmentTransactionEntity,
        isIndonesian: Boolean = true
    ) {
        db.withTransaction {
            val existing = ledgerDao.getLedgerById(edited.id)
                ?: throw IllegalArgumentException(
                    if (isIndonesian) "Transaksi investasi tidak ditemukan" else "Investment transaction not found"
                )
            if (existing.isSwitchRelated()) {
                throw IllegalStateException(
                    if (isIndonesian) {
                        "Transaksi switching terhubung tidak dapat diubah terpisah. Gunakan konfirmasi, pembatalan, atau pembalikan berpasangan."
                    } else {
                        "Linked switch transactions cannot be edited independently. Use settle confirmation, cancel, or paired reversal."
                    }
                )
            }
            ledgerDao.update(edited)

            val affectedAccounts = mutableSetOf<Long>()
            if (existing.sourceAccountId > 0L) affectedAccounts.add(existing.sourceAccountId)
            if (edited.sourceAccountId > 0L) affectedAccounts.add(edited.sourceAccountId)

            replayAssetLedger(edited.assetType, edited.assetId)

            val linkedCashTx = transactionDao.getByLinkedInvestmentTxId(edited.id)
            if (linkedCashTx != null) {
                val refreshed = ledgerDao.getLedgerById(edited.id) ?: edited
                val newCashAmount = when (refreshed.actionType) {
                    InvestmentAction.BUY -> refreshed.grossAmount + refreshed.feeAmount
                    InvestmentAction.SELL -> maxOf(0L, refreshed.grossAmount - refreshed.feeAmount)
                    InvestmentAction.DIVIDEND_CASH -> refreshed.grossAmount
                    InvestmentAction.DIVIDEND_REINVESTMENT,
                    InvestmentAction.SWITCH_OUT,
                    InvestmentAction.SWITCH_IN,
                    InvestmentAction.SWITCH_REVERSAL -> 0L
                }
                if (newCashAmount > 0L && refreshed.sourceAccountId > 0L) {
                    transactionDao.update(
                        linkedCashTx.copy(
                            amount = newCashAmount,
                            dateMillis = refreshed.dateMillis,
                            accountId = refreshed.sourceAccountId,
                            notes = refreshed.notes
                        )
                    )
                } else {
                    transactionDao.delete(linkedCashTx)
                }
            }

            for (accId in affectedAccounts) {
                reconcileSingleAccountBalance(accId)
            }
        }
    }

    suspend fun deleteInvestmentTransaction(ledgerId: Long) {
        db.withTransaction {
            val entry = ledgerDao.getLedgerById(ledgerId) ?: return@withTransaction
            if (entry.isSwitchRelated()) {
                throw IllegalStateException(
                    "Linked switching entries cannot be permanently deleted. Cancel a pending switch or reverse a settled switch to preserve audit history."
                )
            }
            ledgerDao.deleteById(ledgerId)

            val linkedCash = transactionDao.getByLinkedInvestmentTxId(ledgerId)
            if (linkedCash != null) {
                transactionDao.delete(linkedCash)
                reconcileSingleAccountBalance(linkedCash.accountId)
            }

            replayAssetLedger(entry.assetType, entry.assetId)
        }
    }

    private suspend fun replayAssetLedger(assetType: AssetType, assetId: Long) {
        val remainingEntries = ledgerDao.getLedgerByAssetSync(assetId, assetType)
        when (assetType) {
            AssetType.STOCK -> {
                val stock = stockDao.getStockById(assetId) ?: return
                val replay = InvestmentAccountingEngine.recomputeStockFromLedger(stock, remainingEntries)
                stockDao.update(replay.updatedStock)
                replay.updatedLedgerEntries.forEach { ledgerDao.update(it) }
            }
            AssetType.MUTUAL_FUND -> {
                val fund = fundDao.getFundById(assetId) ?: return
                val replay = InvestmentAccountingEngine.recomputeMutualFundFromLedger(fund, remainingEntries)
                fundDao.update(replay.updatedFund)
                replay.updatedLedgerEntries.forEach { ledgerDao.update(it) }
            }
        }
    }

    fun normalizeValuationDayMillis(timestampMillis: Long): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            timeInMillis = timestampMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private suspend fun upsertValuationSnapshot(
        assetType: AssetType,
        assetKey: String,
        priceOrNav: Double,
        recordedAtMillis: Long,
        valuationDateMillis: Long,
        source: SnapshotSource,
        providerSource: String? = null
    ) {
        val normalizedDay = normalizeValuationDayMillis(
            if (valuationDateMillis > 0L) valuationDateMillis else recordedAtMillis
        )
        val existing = snapshotDao.getSnapshotForValuationDate(assetType, assetKey, normalizedDay)
        if (existing != null) {
            snapshotDao.insert(
                existing.copy(
                    priceOrNav = priceOrNav,
                    recordedAtMillis = recordedAtMillis,
                    source = source,
                    valuationDateMillis = normalizedDay,
                    providerSource = providerSource
                )
            )
        } else {
            snapshotDao.insert(
                MarketPriceSnapshotEntity(
                    assetType = assetType,
                    assetKey = assetKey,
                    priceOrNav = priceOrNav,
                    recordedAtMillis = recordedAtMillis,
                    source = source,
                    valuationDateMillis = normalizedDay,
                    providerSource = providerSource
                )
            )
        }
    }

    suspend fun updateStockMarketPrice(
        stockId: Long,
        newPrice: Long,
        source: SnapshotSource = SnapshotSource.MANUAL,
        timestampMillis: Long = System.currentTimeMillis(),
        isIndonesian: Boolean = true
    ) {
        require(newPrice > 0L) {
            if (isIndonesian) "Harga pasar harus lebih dari 0" else "Market price must be greater than 0"
        }
        db.withTransaction {
            val stock = stockDao.getStockById(stockId) ?: return@withTransaction
            stockDao.update(stock.copy(currentMarketPrice = newPrice, lastUpdatedMillis = timestampMillis))
            upsertValuationSnapshot(
                assetType = AssetType.STOCK,
                assetKey = stock.ticker,
                priceOrNav = newPrice.toDouble(),
                recordedAtMillis = timestampMillis,
                valuationDateMillis = timestampMillis,
                source = source
            )
        }
    }

    suspend fun updateFundMarketNav(
        fundId: Long,
        newNav: Double,
        source: SnapshotSource = SnapshotSource.MANUAL,
        timestampMillis: Long = System.currentTimeMillis(),
        valuationDateMillis: Long = timestampMillis,
        syncStatus: String = "MANUAL",
        syncMessage: String? = null,
        isIndonesian: Boolean = true,
        currency: String? = null,
        ojkName: String? = null,
        providerSource: String? = null
    ) {
        require(newNav.isFinite() && newNav > 0.0) {
            if (isIndonesian) "NAB per unit harus lebih dari 0" else "NAV per unit must be greater than 0"
        }
        db.withTransaction {
            val fund = fundDao.getFundById(fundId) ?: return@withTransaction
            val normalizedValuation = normalizeValuationDayMillis(
                if (valuationDateMillis > 0L) valuationDateMillis else timestampMillis
            )
            val normalizedProvSource = com.example.data.remote.NavResolutionPolicy.normalizeProviderSource(source, providerSource)
            fundDao.update(
                fund.copy(
                    currentNav = newNav,
                    lastUpdatedMillis = timestampMillis,
                    valuationDateMillis = normalizedValuation,
                    navSource = source.name,
                    lastSyncStatus = syncStatus,
                    lastSyncMessage = syncMessage,
                    currency = currency?.trim()?.ifBlank { null }?.uppercase() ?: fund.currency,
                    ojkName = ojkName?.trim()?.takeIf { it.isNotEmpty() } ?: fund.ojkName,
                    providerSource = normalizedProvSource
                )
            )
            upsertValuationSnapshot(
                assetType = AssetType.MUTUAL_FUND,
                    assetKey = fund.fundName,
                priceOrNav = newNav,
                recordedAtMillis = timestampMillis,
                valuationDateMillis = normalizedValuation,
                source = source,
                providerSource = normalizedProvSource
            )
        }
    }

    suspend fun updateMutualFundIdentifiers(
        fundId: Long,
        productCode: String?,
        isinCode: String?,
        externalProviderId: String?,
        ojkName: String? = null,
        currency: String? = null
    ) {
        val cleanExt = externalProviderId?.trim()?.takeIf { it.isNotEmpty() }
        val cleanIsin = isinCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        db.withTransaction {
            val existing = fundDao.getFundById(fundId)
            val sanitizedCode = com.example.data.remote.MutualFundNavParser.sanitizeProductCodeCandidate(
                raw = productCode,
                fundName = existing?.fundName,
                slugId = cleanExt
            )
            val resolvedOjkName = ojkName?.trim()?.takeIf { it.isNotEmpty() } ?: existing?.ojkName
            val resolvedCurrency = currency?.trim()?.ifBlank { null }?.uppercase() ?: existing?.currency ?: "IDR"
            fundDao.updateIdentifiersWithMetadata(
                id = fundId,
                productCode = sanitizedCode,
                isinCode = cleanIsin,
                externalProviderId = cleanExt,
                ojkName = resolvedOjkName,
                currency = resolvedCurrency
            )
            val fund = fundDao.getFundById(fundId)
            if (fund != null) {
                val validation = com.example.data.remote.MutualFundMatcher.validateIdentifiers(fund)
                if (!validation.isValid) {
                    fundDao.updateSyncStatus(fundId, "INVALID_MAPPING", validation.reason, fund.navSource)
                } else if (fund.lastSyncStatus in setOf("UNMAPPED", "INVALID_MAPPING", "MANUAL", "FEED_UNAVAILABLE")) {
                    fundDao.updateSyncStatus(fundId, "MAPPED", null, fund.navSource)
                }
            }
        }
    }

    suspend fun confirmMutualFundDirectoryMatch(
        fundId: Long,
        entry: com.example.data.remote.MutualFundDirectoryEntry,
        isIndonesian: Boolean = true
    ) {
        db.withTransaction {
            val existing = fundDao.getFundById(fundId) ?: return@withTransaction
            val cleanCode = com.example.data.remote.MutualFundNavParser.sanitizeProductCodeCandidate(
                raw = entry.productCode ?: entry.ojkCode,
                fundName = entry.name,
                slugId = entry.resolvedExternalId()
            )
            val cleanIsin = entry.isinCode?.trim()?.uppercase()?.takeIf {
                com.example.data.remote.MutualFundMatcher.isValidIsinFormat(it)
            } ?: existing.isinCode?.takeIf {
                com.example.data.remote.MutualFundMatcher.isValidIsinFormat(it)
            }
            val cleanExt = entry.encodedExternalProviderId()
                ?: entry.resolvedExternalId()
                ?: existing.externalProviderId
            val resolvedOjkName = entry.ojkName ?: existing.ojkName
            val resolvedCurrency = entry.currency.ifBlank { existing.currency.ifBlank { "IDR" } }
            val resolvedManager = entry.manager.ifBlank { existing.fundManager }
            val resolvedType = entry.fundType ?: existing.fundType
            val msg = if (isIndonesian) {
                "Pemetaan terverifikasi: ${entry.name}"
            } else {
                "Verified mapping confirmed: ${entry.name}"
            }
            fundDao.updateConfirmedDirectoryMatch(
                id = fundId,
                fundManager = resolvedManager,
                fundType = resolvedType,
                productCode = cleanCode,
                isinCode = cleanIsin,
                externalProviderId = cleanExt,
                ojkName = resolvedOjkName,
                currency = resolvedCurrency,
                status = "MAPPED",
                message = msg
            )
        }
    }

    suspend fun markMutualFundSyncStatus(
        fundId: Long,
        status: String,
        message: String?,
        navSource: String
    ) {
        db.withTransaction {
            fundDao.updateSyncStatus(fundId, status, message, navSource)
        }
    }

    suspend fun saveWhatIfScenario(
        name: String,
        scenarioType: WhatIfScenarioType,
        parametersJson: String,
        notes: String? = null,
        existingId: Long? = null
    ): Long {
        val now = System.currentTimeMillis()
        val cleanName = name.trim().ifEmpty { "Scenario" }
        return db.withTransaction {
            if (existingId != null && existingId > 0L) {
                val existing = whatIfScenarioDao.getScenarioById(existingId)
                if (existing != null) {
                    whatIfScenarioDao.update(
                        existing.copy(
                            name = cleanName,
                            scenarioType = scenarioType,
                            parametersJson = parametersJson,
                            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                            updatedAtMillis = now
                        )
                    )
                    return@withTransaction existing.id
                }
            }
            whatIfScenarioDao.insert(
                WhatIfScenarioEntity(
                    name = cleanName,
                    scenarioType = scenarioType,
                    parametersJson = parametersJson,
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        }
    }

    suspend fun renameWhatIfScenario(scenarioId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        db.withTransaction {
            val existing = whatIfScenarioDao.getScenarioById(scenarioId) ?: return@withTransaction
            whatIfScenarioDao.update(existing.copy(name = clean, updatedAtMillis = System.currentTimeMillis()))
        }
    }

    suspend fun deleteWhatIfScenario(scenarioId: Long) {
        db.withTransaction {
            whatIfScenarioDao.deleteById(scenarioId)
        }
    }

    suspend fun getAllScenariosSync(): List<WhatIfScenarioEntity> = whatIfScenarioDao.getAllScenariosSync()

    suspend fun deleteTransaction(tx: TransactionEntity) {
        if (tx.linkedInvestmentTxId != null) {
            deleteInvestmentTransaction(tx.linkedInvestmentTxId)
            return
        }
        db.withTransaction {
            transactionDao.delete(tx)
            reconcileSingleAccountBalance(tx.accountId)
            tx.toAccountId?.let { reconcileSingleAccountBalance(it) }
        }
    }

    suspend fun updateTransaction(tx: TransactionEntity, previousTx: TransactionEntity) {
        db.withTransaction {
            transactionDao.update(tx)
            val affectedAccounts = setOfNotNull(tx.accountId, tx.toAccountId, previousTx.accountId, previousTx.toAccountId)
            for (accId in affectedAccounts) {
                reconcileSingleAccountBalance(accId)
            }
        }
    }

    suspend fun reconcileSingleAccountBalance(accountId: Long) {
        val account = accountDao.getAccountById(accountId) ?: return
        val allTx = transactionDao.getAllTransactionsSync()
        val calculatedBalance = FinanceCalculator.reconcileAccountBalance(account, allTx)
        accountDao.updateBalance(accountId, calculatedBalance)
    }

    suspend fun reconcileAllBalances() {
        db.withTransaction {
            val allAccounts = accountDao.getAllAccountsSync()
            val allTx = transactionDao.getAllTransactionsSync()
            for (acc in allAccounts) {
                val balance = FinanceCalculator.reconcileAccountBalance(acc, allTx)
                accountDao.updateBalance(acc.id, balance)
            }
        }
    }

    suspend fun setBudget(categoryId: Long, monthYear: String, limitAmount: Long) {
        db.withTransaction {
            val existing = budgetDao.getBudget(categoryId, monthYear)
            if (existing != null) {
                budgetDao.update(existing.copy(limitAmount = limitAmount))
            } else {
                budgetDao.insert(BudgetEntity(categoryId = categoryId, monthYear = monthYear, limitAmount = limitAmount))
            }
        }
    }

    // =====================================================
    // SMART TRANSACTION INPUT COMMIT (v1.3.0)
    // =====================================================

    suspend fun saveParsedTransaction(
        draft: ParsedTransactionDraft,
        isIndonesian: Boolean = true
    ): Long {
        val amount = draft.amount ?: throw IllegalArgumentException(
            if (isIndonesian) "Nominal transaksi harus lebih dari 0" else "Transaction amount must be greater than 0"
        )
        require(amount > 0L) {
            if (isIndonesian) "Nominal transaksi harus lebih dari 0" else "Transaction amount must be greater than 0"
        }
        val sourceId = draft.sourceAccountId ?: throw IllegalArgumentException(
            if (isIndonesian) "Pilih akun sumber terlebih dahulu" else "Please select a source account"
        )
        return when (draft.type) {
            TransactionType.INCOME -> recordIncome(
                title = draft.title,
                amount = amount,
                dateMillis = draft.dateMillis,
                destinationAccountId = sourceId,
                categoryId = draft.categoryId,
                notes = draft.notes
            )
            TransactionType.EXPENSE -> recordExpense(
                title = draft.title,
                amount = amount,
                dateMillis = draft.dateMillis,
                sourceAccountId = sourceId,
                categoryId = draft.categoryId,
                notes = draft.notes
            )
            TransactionType.TRANSFER -> {
                val destId = draft.destinationAccountId ?: throw IllegalArgumentException(
                    if (isIndonesian) "Pilih akun tujuan transfer" else "Please select a destination account"
                )
                recordInternalTransfer(
                    title = draft.title,
                    amount = amount,
                    dateMillis = draft.dateMillis,
                    fromAccountId = sourceId,
                    toAccountId = destId,
                    notes = draft.notes,
                    isIndonesian = isIndonesian
                )
            }
            TransactionType.DEBT_PAYMENT -> {
                val destId = draft.destinationAccountId ?: throw IllegalArgumentException(
                    if (isIndonesian) "Pilih akun liabilitas tujuan" else "Please select a liability account"
                )
                recordDebtPayment(
                    title = draft.title,
                    amount = amount,
                    dateMillis = draft.dateMillis,
                    liquidAccountId = sourceId,
                    liabilityAccountId = destId,
                    notes = draft.notes,
                    isIndonesian = isIndonesian
                )
            }
            else -> throw IllegalArgumentException("Unsupported smart input transaction type: ${draft.type}")
        }
    }

    // =====================================================
    // BILL & SUBSCRIPTION TRACKER (v1.3.0)
    // =====================================================

    suspend fun createBill(
        name: String,
        category: BillCategory,
        amount: Long,
        dueDateMillis: Long,
        recurrence: BillRecurrence,
        customIntervalDays: Int = 30,
        linkedAccountId: Long? = null,
        reminderDaysBefore: Int = 3,
        notes: String? = null,
        isIndonesian: Boolean = true
    ): Long {
        require(name.isNotBlank()) {
            if (isIndonesian) "Nama tagihan wajib diisi" else "Bill name is required"
        }
        require(amount > 0L) {
            if (isIndonesian) "Nominal tagihan harus lebih dari 0" else "Bill amount must be greater than 0"
        }
        val bill = BillEntity(
            name = name.trim(),
            category = category,
            amount = amount,
            dueDateMillis = dueDateMillis,
            recurrence = recurrence,
            customIntervalDays = customIntervalDays.coerceAtLeast(1),
            linkedAccountId = linkedAccountId,
            reminderDaysBefore = reminderDaysBefore.coerceIn(0, 30),
            status = BillStatus.ACTIVE,
            notes = notes?.trim()?.takeIf { it.isNotEmpty() }
        )
        return billDao.insert(bill)
    }

    suspend fun updateBill(bill: BillEntity, isIndonesian: Boolean = true) {
        require(bill.name.isNotBlank()) {
            if (isIndonesian) "Nama tagihan wajib diisi" else "Bill name is required"
        }
        require(bill.amount > 0L) {
            if (isIndonesian) "Nominal tagihan harus lebih dari 0" else "Bill amount must be greater than 0"
        }
        billDao.update(bill.copy(name = bill.name.trim(), notes = bill.notes?.trim()?.takeIf { it.isNotEmpty() }))
    }

    suspend fun setBillStatus(billId: Long, status: BillStatus) {
        db.withTransaction {
            val bill = billDao.getBillById(billId) ?: return@withTransaction
            billDao.update(bill.copy(status = status))
        }
    }

    suspend fun deleteBill(billId: Long) {
        db.withTransaction {
            billPaymentDao.deleteByBillId(billId)
            billDao.deleteById(billId)
        }
    }

    /**
     * Marks the current cycle of a bill as paid atomically:
     * - Guards against duplicate payment in the exact same billing cycle.
     * - Optionally records an EXPENSE or DEBT_PAYMENT transaction and reconciles account balances.
     * - Advances dueDateMillis to the next cycle cleanly.
     */
    suspend fun markBillPaid(
        billId: Long,
        paidAmount: Long,
        accountId: Long?,
        alsoRecordTransaction: Boolean,
        paidAtMillis: Long = System.currentTimeMillis(),
        notes: String? = null,
        isIndonesian: Boolean = true
    ): Long {
        require(paidAmount > 0L) {
            if (isIndonesian) "Nominal pembayaran harus lebih dari 0" else "Payment amount must be greater than 0"
        }
        return db.withTransaction {
            val bill = billDao.getBillById(billId)
                ?: throw IllegalArgumentException(if (isIndonesian) "Tagihan tidak ditemukan" else "Bill not found")

            val existingForCycle = billPaymentDao.getByBillAndCycle(bill.id, bill.dueDateMillis)
            require(existingForCycle == null) {
                if (isIndonesian) "Tagihan periode ini sudah ditandai lunas" else "This billing cycle is already marked paid"
            }

            var linkedTxId: Long? = null
            if (alsoRecordTransaction) {
                val chosenAccId = accountId ?: bill.linkedAccountId
                    ?: throw IllegalArgumentException(if (isIndonesian) "Pilih akun pembayaran" else "Select a payment account")
                val chosenAcc = accountDao.getAccountById(chosenAccId)
                    ?: throw IllegalArgumentException(if (isIndonesian) "Akun pembayaran tidak ditemukan" else "Payment account not found")

                val billsCategoryId = categoryDao.getAllCategoriesSync().firstOrNull {
                    it.name.contains("Bills", ignoreCase = true) ||
                        it.name.contains("Tagihan", ignoreCase = true) ||
                        (bill.category == BillCategory.SUBSCRIPTION && it.name.contains("Sub", ignoreCase = true))
                }?.id

                val txTitle = if (isIndonesian) "Bayar ${bill.name}" else "Paid ${bill.name}"
                val tx = TransactionEntity(
                    title = txTitle,
                    amount = paidAmount,
                    dateMillis = paidAtMillis,
                    type = TransactionType.EXPENSE,
                    accountId = chosenAcc.id,
                    categoryId = billsCategoryId,
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() } ?: bill.notes
                )
                linkedTxId = transactionDao.insert(tx)
                reconcileSingleAccountBalance(chosenAcc.id)
            }

            val paymentId = billPaymentDao.insert(
                BillPaymentEntity(
                    billId = bill.id,
                    paidAmount = paidAmount,
                    paidAtMillis = paidAtMillis,
                    cycleDueDateMillis = bill.dueDateMillis,
                    accountId = accountId ?: bill.linkedAccountId,
                    linkedTransactionId = linkedTxId,
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() }
                )
            )

            val nextDue = BillTrackerEngine.calculateNextDueDate(
                currentDueMillis = bill.dueDateMillis,
                recurrence = bill.recurrence,
                customIntervalDays = bill.customIntervalDays
            )
            billDao.update(
                bill.copy(
                    dueDateMillis = nextDue,
                    lastPaidAtMillis = paidAtMillis
                )
            )
            paymentId
        }
    }

    // =====================================================
    // SAVINGS GOALS & VIRTUAL RESERVES (v1.3.0)
    // =====================================================

    suspend fun createSavingsGoal(
        title: String,
        category: GoalCategory,
        targetAmount: Long,
        initialSavedAmount: Long = 0L,
        targetDateMillis: Long? = null,
        plannedContributionAmount: Long? = null,
        plannedCadence: ContributionCadence = ContributionCadence.MONTHLY,
        linkedAccountId: Long? = null,
        notes: String? = null,
        isIndonesian: Boolean = true
    ): Long {
        require(title.isNotBlank()) {
            if (isIndonesian) "Judul target tabungan wajib diisi" else "Goal title is required"
        }
        require(targetAmount > 0L) {
            if (isIndonesian) "Target nominal harus lebih dari 0" else "Target amount must be greater than 0"
        }
        val cleanSaved = initialSavedAmount.coerceAtLeast(0L)
        return db.withTransaction {
            val goal = SavingsGoalEntity(
                title = title.trim(),
                category = category,
                targetAmount = targetAmount,
                currentSavedAmount = cleanSaved,
                targetDateMillis = targetDateMillis,
                plannedContributionAmount = plannedContributionAmount?.takeIf { it > 0L },
                plannedCadence = plannedCadence,
                linkedAccountId = linkedAccountId,
                status = if (cleanSaved >= targetAmount) GoalStatus.COMPLETED else GoalStatus.ACTIVE,
                notes = notes?.trim()?.takeIf { it.isNotEmpty() }
            )
            val goalId = savingsGoalDao.insert(goal)
            if (cleanSaved > 0L) {
                goalContributionDao.insert(
                    GoalContributionEntity(
                        goalId = goalId,
                        amount = cleanSaved,
                        contributedAtMillis = System.currentTimeMillis(),
                        type = GoalContributionType.VIRTUAL_ALLOCATION,
                        notes = if (isIndonesian) "Alokasi awal" else "Initial allocation"
                    )
                )
            }
            goalId
        }
    }

    suspend fun updateSavingsGoal(goal: SavingsGoalEntity, isIndonesian: Boolean = true) {
        require(goal.title.isNotBlank()) {
            if (isIndonesian) "Judul target tabungan wajib diisi" else "Goal title is required"
        }
        require(goal.targetAmount > 0L) {
            if (isIndonesian) "Target nominal harus lebih dari 0" else "Target amount must be greater than 0"
        }
        savingsGoalDao.update(goal.copy(title = goal.title.trim(), notes = goal.notes?.trim()?.takeIf { it.isNotEmpty() }))
    }

    suspend fun setGoalStatus(goalId: Long, status: GoalStatus) {
        db.withTransaction {
            val goal = savingsGoalDao.getGoalById(goalId) ?: return@withTransaction
            savingsGoalDao.update(goal.copy(status = status))
        }
    }

    suspend fun deleteSavingsGoal(goalId: Long) {
        db.withTransaction {
            goalContributionDao.deleteByGoalId(goalId)
            savingsGoalDao.deleteById(goalId)
        }
    }

    /**
     * Records a contribution toward a Savings Goal.
     * - When [createRealTransfer] is false (default): virtual allocation only; real account balances remain unchanged.
     * - When [createRealTransfer] is true: atomically performs an internal TRANSFER between two liquid accounts
     *   and links the transaction ID, preserving Total Net Worth with zero inflation.
     */
    suspend fun addGoalContribution(
        goalId: Long,
        amount: Long,
        createRealTransfer: Boolean,
        fromAccountId: Long? = null,
        toAccountId: Long? = null,
        contributedAtMillis: Long = System.currentTimeMillis(),
        notes: String? = null,
        isIndonesian: Boolean = true
    ): Long {
        require(amount > 0L) {
            if (isIndonesian) "Nominal kontribusi harus lebih dari 0" else "Contribution amount must be greater than 0"
        }
        return db.withTransaction {
            val goal = savingsGoalDao.getGoalById(goalId)
                ?: throw IllegalArgumentException(if (isIndonesian) "Target tabungan tidak ditemukan" else "Savings goal not found")

            var linkedTxId: Long? = null
            var contribType = GoalContributionType.VIRTUAL_ALLOCATION
            if (createRealTransfer) {
                val srcId = fromAccountId ?: throw IllegalArgumentException(
                    if (isIndonesian) "Pilih akun sumber dana" else "Select source account"
                )
                val dstId = toAccountId ?: throw IllegalArgumentException(
                    if (isIndonesian) "Pilih akun tujuan simpanan" else "Select destination savings account"
                )
                require(srcId != dstId) {
                    if (isIndonesian) "Akun sumber dan tujuan tidak boleh sama" else "Source and destination accounts cannot be the same"
                }
                val title = if (isIndonesian) "Setoran Target: ${goal.title}" else "Goal Transfer: ${goal.title}"
                val tx = TransactionEntity(
                    title = title,
                    amount = amount,
                    dateMillis = contributedAtMillis,
                    type = TransactionType.TRANSFER,
                    accountId = srcId,
                    toAccountId = dstId,
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() }
                )
                linkedTxId = transactionDao.insert(tx)
                reconcileSingleAccountBalance(srcId)
                reconcileSingleAccountBalance(dstId)
                contribType = GoalContributionType.LINKED_TRANSFER
            }

            val contribId = goalContributionDao.insert(
                GoalContributionEntity(
                    goalId = goal.id,
                    amount = amount,
                    contributedAtMillis = contributedAtMillis,
                    type = contribType,
                    fromAccountId = fromAccountId,
                    toAccountId = toAccountId,
                    linkedTransactionId = linkedTxId,
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() }
                )
            )

            val updatedSaved = goal.currentSavedAmount + amount
            val updatedStatus = if (updatedSaved >= goal.targetAmount) GoalStatus.COMPLETED else GoalStatus.ACTIVE
            savingsGoalDao.update(
                goal.copy(
                    currentSavedAmount = updatedSaved,
                    status = updatedStatus
                )
            )
            contribId
        }
    }

    private fun isSameDay(ts1: Long, ts2: Long): Boolean {
        val c1 = Calendar.getInstance().apply { timeInMillis = ts1 }
        val c2 = Calendar.getInstance().apply { timeInMillis = ts2 }
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
    }

    suspend fun setStockLogoFromUri(stockId: Long, uri: Uri): String = withContext(Dispatchers.IO) {
        val storage = requireLogoStorage()
        val stagedFile = storage.prepareNormalizedPngFromUri(uri)
        commitStockLogo(stockId, stagedFile, storage)
    }

    suspend fun setStockLogoBytes(stockId: Long, rawBytes: ByteArray): String = withContext(Dispatchers.IO) {
        val storage = requireLogoStorage()
        val stagedFile = storage.prepareNormalizedPngFromBytes(rawBytes)
        commitStockLogo(stockId, stagedFile, storage)
    }

    private suspend fun commitStockLogo(
        stockId: Long,
        stagedFile: File,
        storage: InvestmentLogoStorage
    ): String {
        var promotedFileName: String? = null
        var oldFileName: String? = null
        try {
            val existingStock = stockDao.getStockById(stockId)
                ?: throw IllegalArgumentException("Stock holding not found")
            oldFileName = existingStock.logoFileName
            val newFileName = storage.promoteStagedFile(stagedFile, "stock", stockId.toString())
            promotedFileName = newFileName

            db.withTransaction {
                val freshStock = stockDao.getStockById(stockId)
                    ?: throw IllegalArgumentException("Stock holding not found")
                oldFileName = freshStock.logoFileName
                stockDao.updateLogoFileName(stockId, newFileName)
            }

            if (!oldFileName.isNullOrBlank() && oldFileName != newFileName) {
                storage.deleteLogoFileQuietly(oldFileName)
            }
            return newFileName
        } catch (t: Throwable) {
            storage.deleteLogoFileQuietly(promotedFileName)
            throw t
        } finally {
            storage.deleteStagedFileQuietly(stagedFile)
        }
    }

    suspend fun removeStockLogo(stockId: Long) = withContext(Dispatchers.IO) {
        var oldFileName: String? = null
        db.withTransaction {
            val stock = stockDao.getStockById(stockId)
                ?: throw IllegalArgumentException("Stock holding not found")
            oldFileName = stock.logoFileName
            stockDao.updateLogoFileName(stockId, null)
        }
        logoStorage?.deleteLogoFileQuietly(oldFileName)
    }

    suspend fun setMutualFundLogoFromUri(fundId: Long, uri: Uri): String = withContext(Dispatchers.IO) {
        val storage = requireLogoStorage()
        val stagedFile = storage.prepareNormalizedPngFromUri(uri)
        commitMutualFundLogo(fundId, stagedFile, storage)
    }

    suspend fun setMutualFundLogoBytes(fundId: Long, rawBytes: ByteArray): String = withContext(Dispatchers.IO) {
        val storage = requireLogoStorage()
        val stagedFile = storage.prepareNormalizedPngFromBytes(rawBytes)
        commitMutualFundLogo(fundId, stagedFile, storage)
    }

    private suspend fun commitMutualFundLogo(
        fundId: Long,
        stagedFile: File,
        storage: InvestmentLogoStorage
    ): String {
        var promotedFileName: String? = null
        var oldFileName: String? = null
        try {
            val existingFund = fundDao.getFundById(fundId)
                ?: throw IllegalArgumentException("Mutual fund holding not found")
            oldFileName = existingFund.logoFileName
            val newFileName = storage.promoteStagedFile(stagedFile, "fund", fundId.toString())
            promotedFileName = newFileName

            db.withTransaction {
                val freshFund = fundDao.getFundById(fundId)
                    ?: throw IllegalArgumentException("Mutual fund holding not found")
                oldFileName = freshFund.logoFileName
                fundDao.updateLogoFileName(fundId, newFileName)
            }

            if (!oldFileName.isNullOrBlank() && oldFileName != newFileName) {
                storage.deleteLogoFileQuietly(oldFileName)
            }
            return newFileName
        } catch (t: Throwable) {
            storage.deleteLogoFileQuietly(promotedFileName)
            throw t
        } finally {
            storage.deleteStagedFileQuietly(stagedFile)
        }
    }

    suspend fun removeMutualFundLogo(fundId: Long) = withContext(Dispatchers.IO) {
        var oldFileName: String? = null
        db.withTransaction {
            val fund = fundDao.getFundById(fundId)
                ?: throw IllegalArgumentException("Mutual fund holding not found")
            oldFileName = fund.logoFileName
            fundDao.updateLogoFileName(fundId, null)
        }
        logoStorage?.deleteLogoFileQuietly(oldFileName)
    }

    /**
     * Reconciles local investment logo files with Room DB references on cold startup:
     * 1) Purges any leftover staging files from aborted uploads/restores.
     * 2) Clears broken DB logoFileName references whose local files no longer exist.
     * 3) Deletes any orphaned disk logo files no longer referenced by any holding.
     */
    suspend fun reconcileInvestmentLogos() = withContext(Dispatchers.IO) {
        val storage = logoStorage ?: return@withContext
        storage.clearStagingDirectory()

        val validReferencedNames = mutableSetOf<String>()
        db.withTransaction {
            stockDao.getAllStocksSync().forEach { stock ->
                val logo = stock.logoFileName
                if (!logo.isNullOrBlank()) {
                    if (storage.resolveExistingLogoFile(logo) != null) {
                        validReferencedNames.add(logo)
                    } else {
                        stockDao.updateLogoFileName(stock.id, null)
                    }
                }
            }
            fundDao.getAllFundsSync().forEach { fund ->
                val logo = fund.logoFileName
                if (!logo.isNullOrBlank()) {
                    if (storage.resolveExistingLogoFile(logo) != null) {
                        validReferencedNames.add(logo)
                    } else {
                        fundDao.updateLogoFileName(fund.id, null)
                    }
                }
            }
        }

        storage.listCommittedFileNames().forEach { fileName ->
            if (fileName !in validReferencedNames) {
                storage.deleteLogoFileQuietly(fileName)
            }
        }
    }

    private fun requireLogoStorage(): InvestmentLogoStorage =
        logoStorage ?: throw IllegalStateException("InvestmentLogoStorage is not configured")

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        db.withTransaction {
            val root = JSONObject()
            root.put("version", 6)
            root.put("timestamp", System.currentTimeMillis())

            val accountsArray = JSONArray()
            accountDao.getAllAccountsSync().forEach {
                accountsArray.put(JSONObject().apply {
                    put("id", it.id)
                    put("uuid", it.uuid)
                    put("name", it.name)
                    put("type", it.type.name)
                    put("initialBalance", it.initialBalance)
                    put("currentBalance", it.currentBalance)
                    put("colorHex", it.colorHex)
                    put("accountNumber", it.accountNumber)
                    put("isArchived", it.isArchived)
                    put("isDeleted", it.isDeleted)
                    put("currencyCode", it.currencyCode)
                })
            }
            root.put("accounts", accountsArray)

            val txArray = JSONArray()
            transactionDao.getAllTransactionsSync().forEach {
                txArray.put(JSONObject().apply {
                    put("id", it.id)
                    put("uuid", it.uuid)
                    put("title", it.title)
                    put("amount", it.amount)
                    put("dateMillis", it.dateMillis)
                    put("type", it.type.name)
                    put("accountId", it.accountId)
                    put("toAccountId", it.toAccountId ?: JSONObject.NULL)
                    put("categoryId", it.categoryId ?: JSONObject.NULL)
                    put("notes", it.notes ?: JSONObject.NULL)
                    put("linkedInvestmentTxId", it.linkedInvestmentTxId ?: JSONObject.NULL)
                    put("originalCurrency", it.originalCurrency)
                    put("originalAmount", it.originalAmount)
                    put("baseCurrencyAtTx", it.baseCurrencyAtTx)
                    put("fxRateToBaseApplied", it.fxRateToBaseApplied ?: JSONObject.NULL)
                    put("fxRateSourceAtTx", it.fxRateSourceAtTx)
                    put("merchantNormalized", it.merchantNormalized ?: JSONObject.NULL)
                    put("receiptId", it.receiptId ?: JSONObject.NULL)
                    put("splitBillId", it.splitBillId ?: JSONObject.NULL)
                    put("isReconciliationAdjustment", it.isReconciliationAdjustment)
                    put("reconciliationBatchUuid", it.reconciliationBatchUuid ?: JSONObject.NULL)
                    put("ruleAppliedId", it.ruleAppliedId ?: JSONObject.NULL)
                })
            }
            root.put("transactions", txArray)

            val ledgerArray = JSONArray()
            ledgerDao.getAllLedgerSync().forEach {
                ledgerArray.put(JSONObject().apply {
                    put("id", it.id)
                    put("uuid", it.uuid)
                    put("assetType", it.assetType.name)
                    put("assetId", it.assetId)
                    put("tickerOrName", it.tickerOrName)
                    put("actionType", it.actionType.name)
                    put("unitsOrLots", it.unitsOrLots)
                    put("pricePerUnit", it.pricePerUnit)
                    put("grossAmount", it.grossAmount)
                    put("feeAmount", it.feeAmount)
                    put("costBasisDeducted", it.costBasisDeducted ?: JSONObject.NULL)
                    put("realizedProfitLoss", it.realizedProfitLoss ?: JSONObject.NULL)
                    put("dateMillis", it.dateMillis)
                    put("sourceAccountId", it.sourceAccountId)
                    put("notes", it.notes ?: JSONObject.NULL)
                    put("pricePerUnitDecimal", it.pricePerUnitDecimal)
                    put("grossAmountDecimal", it.grossAmountDecimal)
                    put("dividendPerShareDecimal", it.dividendPerShareDecimal)
                    put("eligibleShares", it.eligibleShares)
                    put("switchGroupUuid", it.switchGroupUuid ?: JSONObject.NULL)
                    put("linkedAssetId", it.linkedAssetId ?: JSONObject.NULL)
                    put("linkedAssetName", it.linkedAssetName ?: JSONObject.NULL)
                    put("settlementStatus", it.settlementStatus)
                    put("estimatedUnitsOrLots", it.estimatedUnitsOrLots ?: JSONObject.NULL)
                    put("estimatedPricePerUnitDecimal", it.estimatedPricePerUnitDecimal ?: JSONObject.NULL)
                    put("navValuationDateMillis", it.navValuationDateMillis ?: JSONObject.NULL)
                    put("settledAtMillis", it.settledAtMillis ?: JSONObject.NULL)
                    put("reversedAtMillis", it.reversedAtMillis ?: JSONObject.NULL)
                    put("reversalOfLedgerId", it.reversalOfLedgerId ?: JSONObject.NULL)
                    put("recordDateMillis", it.recordDateMillis ?: JSONObject.NULL)
                    put("eligibleUnitsSnapshot", it.eligibleUnitsSnapshot ?: JSONObject.NULL)
                })
            }
            root.put("investment_transactions", ledgerArray)

            val referencedLogoFiles = linkedSetOf<String>()

            val stocksArray = JSONArray()
            stockDao.getAllStocksSync().forEach {
                if (!it.logoFileName.isNullOrBlank()) {
                    referencedLogoFiles.add(it.logoFileName)
                }
                stocksArray.put(JSONObject().apply {
                    put("id", it.id)
                    put("uuid", it.uuid)
                    put("ticker", it.ticker)
                    put("companyName", it.companyName)
                    put("totalLots", it.totalLots)
                    put("totalCostBasis", it.totalCostBasis)
                    put("avgPricePerShare", it.avgPricePerShare)
                    put("currentMarketPrice", it.currentMarketPrice)
                    put("lastUpdatedMillis", it.lastUpdatedMillis)
                    put("realizedPnlTotal", it.realizedPnlTotal)
                    put("totalDividendsReceived", it.totalDividendsReceived)
                    put("logoFileName", it.logoFileName ?: JSONObject.NULL)
                    put("exchange", it.exchange)
                })
            }
            root.put("stocks", stocksArray)

            val fundsArray = JSONArray()
            fundDao.getAllFundsSync().forEach {
                if (!it.logoFileName.isNullOrBlank()) {
                    referencedLogoFiles.add(it.logoFileName)
                }
                fundsArray.put(JSONObject().apply {
                    put("id", it.id)
                    put("uuid", it.uuid)
                    put("fundName", it.fundName)
                    put("fundManager", it.fundManager)
                    put("fundType", it.fundType.name)
                    put("totalUnits", it.totalUnits)
                    put("totalCostBasis", it.totalCostBasis)
                    put("avgNav", it.avgNav)
                    put("currentNav", it.currentNav)
                    put("lastUpdatedMillis", it.lastUpdatedMillis)
                    put("realizedPnlTotal", it.realizedPnlTotal)
                    put("totalDistributionsReinvested", it.totalDistributionsReinvested)
                    put("totalReinvestedUnits", it.totalReinvestedUnits)
                    put("logoFileName", it.logoFileName ?: JSONObject.NULL)
                    put("productCode", it.productCode ?: JSONObject.NULL)
                    put("isinCode", it.isinCode ?: JSONObject.NULL)
                    put("externalProviderId", it.externalProviderId ?: JSONObject.NULL)
                    put("navSource", it.navSource)
                    put("valuationDateMillis", it.valuationDateMillis)
                    put("lastSyncStatus", it.lastSyncStatus)
                    put("lastSyncMessage", it.lastSyncMessage ?: JSONObject.NULL)
                    put("currency", it.currency)
                    put("ojkName", it.ojkName ?: JSONObject.NULL)
                    put("providerSource", it.providerSource ?: JSONObject.NULL)
                })
            }
            root.put("mutual_funds", fundsArray)

            val logosObject = JSONObject()
            if (referencedLogoFiles.isNotEmpty()) {
                val storage = requireLogoStorage()
                referencedLogoFiles.forEach { fileName ->
                    val bytes = storage.readLogoBytes(fileName)
                        ?: throw IllegalStateException("Missing custom logo file during export: $fileName")
                    logosObject.put(fileName, Base64Utils.encode(bytes))
                }
            }
            root.put("investment_logos", logosObject)

            val snapshotsArray = JSONArray()
            snapshotDao.getAllSnapshotsSync().forEach {
                snapshotsArray.put(JSONObject().apply {
                    put("uuid", it.uuid)
                    put("assetType", it.assetType.name)
                    put("assetKey", it.assetKey)
                    put("priceOrNav", it.priceOrNav)
                    put("recordedAtMillis", it.recordedAtMillis)
                    put("source", it.source.name)
                    put("valuationDateMillis", it.valuationDateMillis)
                    put("providerSource", it.providerSource ?: JSONObject.NULL)
                })
            }
            root.put("market_price_snapshots", snapshotsArray)

            val categoriesArray = JSONArray()
            categoryDao.getAllCategoriesSync().forEach {
                categoriesArray.put(JSONObject().apply {
                    put("id", it.id)
                    put("uuid", it.uuid)
                    put("name", it.name)
                    put("group", it.group.name)
                    put("iconName", it.iconName)
                    put("colorHex", it.colorHex)
                })
            }
            root.put("categories", categoriesArray)

            val budgetsArray = JSONArray()
            budgetDao.getAllBudgetsSync().forEach {
                budgetsArray.put(JSONObject().apply {
                    put("uuid", it.uuid)
                    put("categoryId", it.categoryId)
                    put("monthYear", it.monthYear)
                    put("limitAmount", it.limitAmount)
                    put("periodType", it.periodType.name)
                    put("periodKey", it.periodKey)
                    put("accountScopeKey", it.accountScopeKey)
                    put("rolloverEnabled", it.rolloverEnabled)
                    put("carryoverAmount", it.carryoverAmount)
                    put("alertThresholdsCsv", it.alertThresholdsCsv)
                    put("lastNotifiedThresholdPct", it.lastNotifiedThresholdPct)
                })
            }
            root.put("budgets", budgetsArray)

            val billsArray = JSONArray()
            billDao.getAllBillsSync().forEach {
                billsArray.put(JSONObject().apply {
                    put("id", it.id)
                    put("uuid", it.uuid)
                    put("name", it.name)
                    put("category", it.category.name)
                    put("amount", it.amount)
                    put("dueDateMillis", it.dueDateMillis)
                    put("recurrence", it.recurrence.name)
                    put("customIntervalDays", it.customIntervalDays)
                    put("linkedAccountId", it.linkedAccountId ?: JSONObject.NULL)
                    put("reminderDaysBefore", it.reminderDaysBefore)
                    put("status", it.status.name)
                    put("notes", it.notes ?: JSONObject.NULL)
                    put("lastPaidAtMillis", it.lastPaidAtMillis ?: JSONObject.NULL)
                    put("createdAtMillis", it.createdAtMillis)
                    put("scheduleType", it.scheduleType.name)
                    put("categoryId", it.categoryId ?: JSONObject.NULL)
                    put("toAccountId", it.toAccountId ?: JSONObject.NULL)
                    put("autoPostEnabled", it.autoPostEnabled)
                    put("effectiveFromMillis", it.effectiveFromMillis)
                    put("lastSkippedAtMillis", it.lastSkippedAtMillis ?: JSONObject.NULL)
                })
            }
            root.put("bills", billsArray)

            val billPaymentsArray = JSONArray()
            billPaymentDao.getAllPaymentsSync().forEach {
                billPaymentsArray.put(JSONObject().apply {
                    put("uuid", it.uuid)
                    put("billId", it.billId)
                    put("paidAmount", it.paidAmount)
                    put("paidAtMillis", it.paidAtMillis)
                    put("cycleDueDateMillis", it.cycleDueDateMillis)
                    put("accountId", it.accountId ?: JSONObject.NULL)
                    put("linkedTransactionId", it.linkedTransactionId ?: JSONObject.NULL)
                    put("notes", it.notes ?: JSONObject.NULL)
                })
            }
            root.put("bill_payments", billPaymentsArray)

            val goalsArray = JSONArray()
            savingsGoalDao.getAllGoalsSync().forEach {
                goalsArray.put(JSONObject().apply {
                    put("id", it.id)
                    put("uuid", it.uuid)
                    put("title", it.title)
                    put("category", it.category.name)
                    put("targetAmount", it.targetAmount)
                    put("currentSavedAmount", it.currentSavedAmount)
                    put("targetDateMillis", it.targetDateMillis ?: JSONObject.NULL)
                    put("plannedContributionAmount", it.plannedContributionAmount ?: JSONObject.NULL)
                    put("plannedCadence", it.plannedCadence.name)
                    put("linkedAccountId", it.linkedAccountId ?: JSONObject.NULL)
                    put("status", it.status.name)
                    put("notes", it.notes ?: JSONObject.NULL)
                    put("createdAtMillis", it.createdAtMillis)
                })
            }
            root.put("savings_goals", goalsArray)

            val goalContributionsArray = JSONArray()
            goalContributionDao.getAllContributionsSync().forEach {
                goalContributionsArray.put(JSONObject().apply {
                    put("uuid", it.uuid)
                    put("goalId", it.goalId)
                    put("amount", it.amount)
                    put("contributedAtMillis", it.contributedAtMillis)
                    put("type", it.type.name)
                    put("fromAccountId", it.fromAccountId ?: JSONObject.NULL)
                    put("toAccountId", it.toAccountId ?: JSONObject.NULL)
                    put("linkedTransactionId", it.linkedTransactionId ?: JSONObject.NULL)
                    put("notes", it.notes ?: JSONObject.NULL)
                })
            }
            root.put("goal_contributions", goalContributionsArray)

            val scenariosArray = JSONArray()
            whatIfScenarioDao.getAllScenariosSync().forEach {
                scenariosArray.put(JSONObject().apply {
                    put("id", it.id)
                    put("uuid", it.uuid)
                    put("name", it.name)
                    put("scenarioType", it.scenarioType.name)
                    put("parametersJson", it.parametersJson)
                    put("notes", it.notes ?: JSONObject.NULL)
                    put("createdAtMillis", it.createdAtMillis)
                    put("updatedAtMillis", it.updatedAtMillis)
                })
            }
            root.put("what_if_scenarios", scenariosArray)

            // VELORA 2.0.0 payload v6 additions
            val fxArray = JSONArray()
            db.fxRateDao().getAllRatesSync().forEach {
                fxArray.put(JSONObject().apply {
                    put("uuid", it.uuid)
                    put("sourceCurrency", it.sourceCurrency)
                    put("targetCurrency", it.targetCurrency)
                    put("rate", it.rate)
                    put("effectiveAtMillis", it.effectiveAtMillis)
                    put("updatedAtMillis", it.updatedAtMillis)
                    put("rateSource", it.rateSource.name)
                    put("isVerified", it.isVerified)
                })
            }
            root.put("fx_rates", fxArray)

            val splitsArray = JSONArray()
            db.transactionSplitDao().getAllSplitsSync().forEach {
                splitsArray.put(JSONObject().apply {
                    put("uuid", it.uuid)
                    put("parentTransactionId", it.parentTransactionId)
                    put("categoryId", it.categoryId ?: JSONObject.NULL)
                    put("amount", it.amount)
                    put("percentage", it.percentage ?: JSONObject.NULL)
                    put("notes", it.notes ?: JSONObject.NULL)
                })
            }
            root.put("transaction_splits", splitsArray)

            val rulesArray = JSONArray()
            db.transactionRuleDao().getAllRulesSync().forEach {
                rulesArray.put(JSONObject().apply {
                    put("id", it.id)
                    put("uuid", it.uuid)
                    put("name", it.name)
                    put("priority", it.priority)
                    put("isEnabled", it.isEnabled)
                    put("conditionsJson", it.conditionsJson)
                    put("actionsJson", it.actionsJson)
                    put("createdAtMillis", it.createdAtMillis)
                    put("updatedAtMillis", it.updatedAtMillis)
                })
            }
            root.put("transaction_rules", rulesArray)

            val recurringExecsArray = JSONArray()
            db.recurringExecutionDao().getAllExecutionsSync().forEach {
                recurringExecsArray.put(JSONObject().apply {
                    put("uuid", it.uuid)
                    put("billId", it.billId)
                    put("cycleDueDateMillis", it.cycleDueDateMillis)
                    put("executionStatus", it.executionStatus.name)
                    put("attemptedAtMillis", it.attemptedAtMillis)
                    put("linkedTransactionId", it.linkedTransactionId ?: JSONObject.NULL)
                    put("titleSnapshot", it.titleSnapshot)
                    put("amountSnapshot", it.amountSnapshot)
                    put("accountIdSnapshot", it.accountIdSnapshot ?: JSONObject.NULL)
                    put("categoryIdSnapshot", it.categoryIdSnapshot ?: JSONObject.NULL)
                    put("failureReason", it.failureReason ?: JSONObject.NULL)
                    put("retryCount", it.retryCount)
                    put("workerRunId", it.workerRunId ?: JSONObject.NULL)
                    put("triggerSource", it.triggerSource)
                })
            }
            root.put("recurring_executions", recurringExecsArray)

            val debtProfilesArray = JSONArray()
            db.debtProfileDao().getAllDebtProfilesSync().forEach {
                debtProfilesArray.put(JSONObject().apply {
                    put("id", it.id)
                    put("uuid", it.uuid)
                    put("accountId", it.accountId)
                    put("debtKind", it.debtKind.name)
                    put("lenderName", it.lenderName)
                    put("originalPrincipal", it.originalPrincipal)
                    put("outstandingPrincipal", it.outstandingPrincipal)
                    put("interestRateApr", it.interestRateApr)
                    put("totalAccruedInterest", it.totalAccruedInterest)
                    put("totalFeesCharged", it.totalFeesCharged)
                    put("creditLimit", it.creditLimit)
                    put("minimumPayment", it.minimumPayment)
                    put("statementDay", it.statementDay)
                    put("dueDay", it.dueDay)
                    put("totalInstallmentsCount", it.totalInstallmentsCount)
                    put("remainingInstallmentsCount", it.remainingInstallmentsCount)
                    put("debtStatus", it.debtStatus.name)
                    put("nextDueDateMillis", it.nextDueDateMillis ?: JSONObject.NULL)
                    put("notes", it.notes ?: JSONObject.NULL)
                    put("lastSyncedAtMillis", it.lastSyncedAtMillis)
                })
            }
            root.put("debt_profiles", debtProfilesArray)

            val debtInstallmentsArray = JSONArray()
            db.debtInstallmentDao().getAllInstallmentsSync().forEach {
                debtInstallmentsArray.put(JSONObject().apply {
                    put("id", it.id)
                    put("uuid", it.uuid)
                    put("debtProfileId", it.debtProfileId)
                    put("installmentNumber", it.installmentNumber)
                    put("dueDateMillis", it.dueDateMillis)
                    put("principalDue", it.principalDue)
                    put("interestDue", it.interestDue)
                    put("feeDue", it.feeDue)
                    put("totalDue", it.totalDue)
                    put("paidAmount", it.paidAmount)
                    put("installmentStatus", it.installmentStatus.name)
                })
            }
            root.put("debt_installments", debtInstallmentsArray)

            val debtPaymentsArray = JSONArray()
            db.debtPaymentDao().getAllDebtPaymentsSync().forEach {
                debtPaymentsArray.put(JSONObject().apply {
                    put("uuid", it.uuid)
                    put("debtProfileId", it.debtProfileId)
                    put("installmentId", it.installmentId ?: JSONObject.NULL)
                    put("linkedTransactionId", it.linkedTransactionId ?: JSONObject.NULL)
                    put("principalPaid", it.principalPaid)
                    put("interestPaid", it.interestPaid)
                    put("feePaid", it.feePaid)
                    put("totalPaid", it.totalPaid)
                    put("paidAtMillis", it.paidAtMillis)
                    put("notes", it.notes ?: JSONObject.NULL)
                })
            }
            root.put("debt_payments", debtPaymentsArray)

            val corporateActionsArray = JSONArray()
            db.corporateActionDao().getAllActionsSync().forEach {
                corporateActionsArray.put(JSONObject().apply {
                    put("uuid", it.uuid)
                    put("assetType", it.assetType.name)
                    put("assetId", it.assetId ?: JSONObject.NULL)
                    put("assetKey", it.assetKey)
                    put("actionType", it.actionType.name)
                    put("title", it.title)
                    put("cumDateMillis", it.cumDateMillis ?: JSONObject.NULL)
                    put("exDateMillis", it.exDateMillis ?: JSONObject.NULL)
                    put("recordDateMillis", it.recordDateMillis ?: JSONObject.NULL)
                    put("paymentDateMillis", it.paymentDateMillis)
                    put("valueOrRatio", it.valueOrRatio)
                    put("currencyCode", it.currencyCode)
                    put("notes", it.notes ?: JSONObject.NULL)
                })
            }
            root.put("corporate_actions", corporateActionsArray)

            val journalArray = JSONArray()
            db.investmentJournalDao().getAllEntriesSync().forEach {
                journalArray.put(JSONObject().apply {
                    put("uuid", it.uuid)
                    put("assetType", it.assetType.name)
                    put("assetId", it.assetId ?: JSONObject.NULL)
                    put("assetKey", it.assetKey)
                    put("linkedLedgerId", it.linkedLedgerId ?: JSONObject.NULL)
                    put("thesis", it.thesis)
                    put("convictionScore", it.convictionScore)
                    put("emotionTag", it.emotionTag)
                    put("catalyst", it.catalyst)
                    put("targetPriceOrNav", it.targetPriceOrNav ?: JSONObject.NULL)
                    put("exitPlan", it.exitPlan)
                    put("outcomeLesson", it.outcomeLesson)
                    put("createdAtMillis", it.createdAtMillis)
                    put("updatedAtMillis", it.updatedAtMillis)
                })
            }
            root.put("investment_journal_entries", journalArray)

            val targetAllocArray = JSONArray()
            db.targetAllocationDao().getAllTargetsSync().forEach {
                targetAllocArray.put(JSONObject().apply {
                    put("uuid", it.uuid)
                    put("assetClassKey", it.assetClassKey)
                    put("targetPercent", it.targetPercent)
                    put("updatedAtMillis", it.updatedAtMillis)
                })
            }
            root.put("target_allocations", targetAllocArray)

            root.toString(2)
        }
    }

    suspend fun restoreBackupJson(jsonString: String) = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonString)
        val version = root.optInt("version", 0)
        if (version <= 0) {
            throw IllegalArgumentException("Invalid VELORA backup format")
        }
        val storage = logoStorage
        val logosObject = root.optJSONObject("investment_logos")

        val referencedLogoKeys = linkedMapOf<String, Pair<String, String>>() // backupName -> (prefix, key)
        if (root.has("stocks")) {
            val array = root.getJSONArray("stocks")
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                if (obj.has("logoFileName") && !obj.isNull("logoFileName")) {
                    val fileName = obj.optString("logoFileName").trim()
                    if (fileName.isNotEmpty() && fileName !in referencedLogoKeys) {
                        referencedLogoKeys[fileName] = "stock" to obj.optString("ticker", "restore")
                    }
                }
            }
        }
        if (root.has("mutual_funds")) {
            val array = root.getJSONArray("mutual_funds")
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                if (obj.has("logoFileName") && !obj.isNull("logoFileName")) {
                    val fileName = obj.optString("logoFileName").trim()
                    if (fileName.isNotEmpty() && fileName !in referencedLogoKeys) {
                        referencedLogoKeys[fileName] = "fund" to "restore"
                    }
                }
            }
        }

        val stagedMap = mutableMapOf<String, File>()
        val promotedMap = mutableMapOf<String, String>()
        val oldLogosToDelete = mutableSetOf<String>()

        try {
            if (referencedLogoKeys.isNotEmpty() && storage != null) {
                for ((backupLogoName, _) in referencedLogoKeys) {
                    val encoded = logosObject?.optString(backupLogoName, "")?.trim().orEmpty()
                    if (encoded.isEmpty()) {
                        throw IllegalArgumentException("Backup missing image data for $backupLogoName")
                    }
                    val rawBytes = Base64Utils.decode(encoded)
                    if (rawBytes.isEmpty()) {
                        throw IllegalArgumentException("Corrupt base64 image data for $backupLogoName")
                    }
                    stagedMap[backupLogoName] = storage.prepareNormalizedPngFromBytes(rawBytes)
                }

                for ((backupLogoName, stagedFile) in stagedMap) {
                    val (prefix, entityKey) = referencedLogoKeys[backupLogoName] ?: ("asset" to "restore")
                    promotedMap[backupLogoName] = storage.promoteStagedFile(stagedFile, prefix, entityKey)
                }
            }

            try {
                val activeLogosAfterRestore = mutableSetOf<String>()
                db.withTransaction {
                    val accountIdMap = mutableMapOf<Long, Long>()
                    val categoryIdMap = mutableMapOf<Long, Long>()
                    val stockIdMap = mutableMapOf<Long, Long>()
                    val fundIdMap = mutableMapOf<Long, Long>()
                    val ledgerIdMap = mutableMapOf<Long, Long>()
                    val txIdMap = mutableMapOf<Long, Long>()
                    val billIdMap = mutableMapOf<Long, Long>()
                    val goalIdMap = mutableMapOf<Long, Long>()

                    if (root.has("accounts")) {
                        val array = root.getJSONArray("accounts")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val uuid = obj.getString("uuid")
                            val existing = accountDao.getAccountByUuid(uuid)
                            val account = AccountEntity(
                                id = existing?.id ?: 0L,
                                uuid = uuid,
                                name = obj.getString("name"),
                                type = AccountType.valueOf(obj.getString("type")),
                                initialBalance = obj.getLong("initialBalance"),
                                currentBalance = obj.getLong("currentBalance"),
                                colorHex = obj.optString("colorHex", "#D4AF37"),
                                accountNumber = obj.optString("accountNumber", ""),
                                isArchived = obj.optBoolean("isArchived", false),
                                isDeleted = obj.optBoolean("isDeleted", false),
                                currencyCode = obj.optString("currencyCode", "IDR").ifBlank { "IDR" }
                            )
                            val savedId = accountDao.insert(account)
                            if (obj.has("id")) accountIdMap[obj.getLong("id")] = savedId
                        }
                    }

                    if (root.has("stocks")) {
                        val array = root.getJSONArray("stocks")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val uuid = obj.getString("uuid")
                            val existing = stockDao.getStockByUuid(uuid)
                            val existingValidLogo = existing?.logoFileName?.takeIf {
                                storage == null || storage.resolveExistingLogoFile(it) != null
                            }
                            val resolvedLogo = if (obj.has("logoFileName")) {
                                val backupLogo = if (obj.isNull("logoFileName")) null else obj.optString("logoFileName").trim().ifEmpty { null }
                                if (backupLogo != null && storage != null) promotedMap[backupLogo] else null
                            } else {
                                existingValidLogo
                            }
                            if (!existing?.logoFileName.isNullOrBlank() && existing?.logoFileName != resolvedLogo) {
                                oldLogosToDelete.add(existing!!.logoFileName!!)
                            }
                            val stock = StockHoldingEntity(
                                id = existing?.id ?: 0L,
                                uuid = uuid,
                                ticker = obj.getString("ticker"),
                                companyName = obj.getString("companyName"),
                                totalLots = obj.getInt("totalLots"),
                                totalCostBasis = obj.getLong("totalCostBasis"),
                                avgPricePerShare = obj.getLong("avgPricePerShare"),
                                currentMarketPrice = obj.getLong("currentMarketPrice"),
                                lastUpdatedMillis = obj.getLong("lastUpdatedMillis"),
                                realizedPnlTotal = obj.optLong("realizedPnlTotal", 0L),
                                totalDividendsReceived = obj.optLong("totalDividendsReceived", 0L),
                                logoFileName = resolvedLogo,
                                exchange = obj.optString("exchange", existing?.exchange ?: "IDX").ifBlank { "IDX" }
                            )
                            val savedId = stockDao.insert(stock)
                            if (obj.has("id")) stockIdMap[obj.getLong("id")] = savedId
                        }
                    }

                    if (root.has("mutual_funds")) {
                        val array = root.getJSONArray("mutual_funds")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val uuid = obj.getString("uuid")
                            val existing = fundDao.getFundByUuid(uuid)
                            val existingValidLogo = existing?.logoFileName?.takeIf {
                                storage == null || storage.resolveExistingLogoFile(it) != null
                            }
                            val resolvedLogo = if (obj.has("logoFileName")) {
                                val backupLogo = if (obj.isNull("logoFileName")) null else obj.optString("logoFileName").trim().ifEmpty { null }
                                if (backupLogo != null && storage != null) promotedMap[backupLogo] else null
                            } else {
                                existingValidLogo
                            }
                            if (!existing?.logoFileName.isNullOrBlank() && existing?.logoFileName != resolvedLogo) {
                                oldLogosToDelete.add(existing!!.logoFileName!!)
                            }
                            val fund = MutualFundHoldingEntity(
                                id = existing?.id ?: 0L,
                                uuid = uuid,
                                fundName = obj.getString("fundName"),
                                fundManager = obj.getString("fundManager"),
                                fundType = MutualFundType.valueOf(obj.getString("fundType")),
                                totalUnits = obj.getDouble("totalUnits"),
                                totalCostBasis = obj.getLong("totalCostBasis"),
                                avgNav = obj.getDouble("avgNav"),
                                currentNav = obj.getDouble("currentNav"),
                                lastUpdatedMillis = obj.getLong("lastUpdatedMillis"),
                                realizedPnlTotal = obj.optLong("realizedPnlTotal", 0L),
                                totalDistributionsReinvested = obj.optDouble("totalDistributionsReinvested", 0.0),
                                totalReinvestedUnits = obj.optDouble("totalReinvestedUnits", 0.0),
                                logoFileName = resolvedLogo,
                                productCode = if (obj.has("productCode") && !obj.isNull("productCode")) obj.optString("productCode").takeIf { it.isNotBlank() } else existing?.productCode,
                                isinCode = if (obj.has("isinCode") && !obj.isNull("isinCode")) obj.optString("isinCode").takeIf { it.isNotBlank() } else existing?.isinCode,
                                externalProviderId = if (obj.has("externalProviderId") && !obj.isNull("externalProviderId")) obj.optString("externalProviderId").takeIf { it.isNotBlank() } else existing?.externalProviderId,
                                navSource = obj.optString("navSource", existing?.navSource ?: "MANUAL"),
                                valuationDateMillis = obj.optLong("valuationDateMillis", existing?.valuationDateMillis ?: obj.getLong("lastUpdatedMillis")),
                                lastSyncStatus = obj.optString("lastSyncStatus", existing?.lastSyncStatus ?: "MANUAL"),
                                lastSyncMessage = if (obj.has("lastSyncMessage") && !obj.isNull("lastSyncMessage")) obj.optString("lastSyncMessage").takeIf { it.isNotBlank() } else existing?.lastSyncMessage,
                                currency = obj.optString("currency", existing?.currency ?: "IDR").ifBlank { "IDR" },
                                ojkName = if (obj.has("ojkName") && !obj.isNull("ojkName")) obj.optString("ojkName").takeIf { it.isNotBlank() } else existing?.ojkName,
                                providerSource = if (obj.has("providerSource")) {
                                    if (obj.isNull("providerSource")) null else obj.optString("providerSource").trim().takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                                } else {
                                    existing?.providerSource
                                }
                            )
                            val savedId = fundDao.insert(fund)
                            if (obj.has("id")) fundIdMap[obj.getLong("id")] = savedId
                        }
                    }

                    if (root.has("investment_transactions")) {
                        val array = root.getJSONArray("investment_transactions")
                        val pendingReversalRefs = mutableListOf<Pair<Long, Long>>() // savedId -> rawReversalOfId
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val uuid = obj.getString("uuid")
                            val existing = ledgerDao.getLedgerByUuid(uuid)
                            val pricePerUnit = obj.getLong("pricePerUnit")
                            val grossAmount = obj.getLong("grossAmount")
                            val assetType = AssetType.valueOf(obj.getString("assetType"))
                            val rawAssetId = obj.getLong("assetId")
                            val mappedAssetId = when (assetType) {
                                AssetType.STOCK -> stockIdMap[rawAssetId] ?: rawAssetId
                                AssetType.MUTUAL_FUND -> fundIdMap[rawAssetId] ?: rawAssetId
                            }
                            val rawSrcAcc = obj.getLong("sourceAccountId")
                            val mappedSrcAcc = if (rawSrcAcc > 0L) accountIdMap[rawSrcAcc] ?: rawSrcAcc else 0L
                            val rawLinkedAsset = if (obj.has("linkedAssetId") && !obj.isNull("linkedAssetId")) obj.getLong("linkedAssetId") else null
                            val mappedLinkedAsset = rawLinkedAsset?.let { fundIdMap[it] ?: it }
                            val rawReversalOf = if (obj.has("reversalOfLedgerId") && !obj.isNull("reversalOfLedgerId")) obj.getLong("reversalOfLedgerId") else null
                            val entry = InvestmentTransactionEntity(
                                id = existing?.id ?: 0L,
                                uuid = uuid,
                                assetType = assetType,
                                assetId = mappedAssetId,
                                tickerOrName = obj.getString("tickerOrName"),
                                actionType = InvestmentAction.valueOf(obj.getString("actionType")),
                                unitsOrLots = obj.getDouble("unitsOrLots"),
                                pricePerUnit = pricePerUnit,
                                grossAmount = grossAmount,
                                feeAmount = obj.optLong("feeAmount", 0L),
                                costBasisDeducted = if (obj.isNull("costBasisDeducted")) null else obj.getLong("costBasisDeducted"),
                                realizedProfitLoss = if (obj.isNull("realizedProfitLoss")) null else obj.getLong("realizedProfitLoss"),
                                dateMillis = obj.getLong("dateMillis"),
                                sourceAccountId = mappedSrcAcc,
                                notes = if (obj.isNull("notes")) null else obj.getString("notes"),
                                pricePerUnitDecimal = obj.optDouble("pricePerUnitDecimal", pricePerUnit.toDouble()),
                                grossAmountDecimal = obj.optDouble("grossAmountDecimal", grossAmount.toDouble()),
                                dividendPerShareDecimal = obj.optDouble("dividendPerShareDecimal", 0.0),
                                eligibleShares = obj.optLong("eligibleShares", 0L),
                                switchGroupUuid = if (obj.has("switchGroupUuid") && !obj.isNull("switchGroupUuid")) obj.optString("switchGroupUuid").takeIf { it.isNotBlank() } else null,
                                linkedAssetId = mappedLinkedAsset,
                                linkedAssetName = if (obj.has("linkedAssetName") && !obj.isNull("linkedAssetName")) obj.optString("linkedAssetName").takeIf { it.isNotBlank() } else null,
                                settlementStatus = obj.optString("settlementStatus", SwitchSettlementStatuses.SETTLED).ifBlank { SwitchSettlementStatuses.SETTLED },
                                estimatedUnitsOrLots = if (obj.has("estimatedUnitsOrLots") && !obj.isNull("estimatedUnitsOrLots")) obj.getDouble("estimatedUnitsOrLots") else null,
                                estimatedPricePerUnitDecimal = if (obj.has("estimatedPricePerUnitDecimal") && !obj.isNull("estimatedPricePerUnitDecimal")) obj.getDouble("estimatedPricePerUnitDecimal") else null,
                                navValuationDateMillis = if (obj.has("navValuationDateMillis") && !obj.isNull("navValuationDateMillis")) obj.getLong("navValuationDateMillis") else null,
                                settledAtMillis = if (obj.has("settledAtMillis") && !obj.isNull("settledAtMillis")) obj.getLong("settledAtMillis") else null,
                                reversedAtMillis = if (obj.has("reversedAtMillis") && !obj.isNull("reversedAtMillis")) obj.getLong("reversedAtMillis") else null,
                                reversalOfLedgerId = rawReversalOf?.let { ledgerIdMap[it] ?: it },
                                recordDateMillis = if (obj.has("recordDateMillis") && !obj.isNull("recordDateMillis")) obj.getLong("recordDateMillis") else null,
                                eligibleUnitsSnapshot = if (obj.has("eligibleUnitsSnapshot") && !obj.isNull("eligibleUnitsSnapshot")) obj.getDouble("eligibleUnitsSnapshot") else null
                            )
                            val savedId = ledgerDao.insert(entry)
                            if (obj.has("id")) ledgerIdMap[obj.getLong("id")] = savedId
                            if (rawReversalOf != null) {
                                pendingReversalRefs.add(savedId to rawReversalOf)
                            }
                        }
                        for ((savedId, rawRef) in pendingReversalRefs) {
                            val mappedRef = ledgerIdMap[rawRef] ?: rawRef
                            val row = ledgerDao.getLedgerById(savedId)
                            if (row != null && row.reversalOfLedgerId != mappedRef) {
                                ledgerDao.update(row.copy(reversalOfLedgerId = mappedRef))
                            }
                        }
                    }

                    if (root.has("market_price_snapshots")) {
                        val array = root.getJSONArray("market_price_snapshots")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val uuid = obj.getString("uuid")
                            val existing = snapshotDao.getByUuid(uuid)
                            val recordedAt = obj.getLong("recordedAtMillis")
                            val snapSource = runCatching {
                                SnapshotSource.valueOf(obj.optString("source", SnapshotSource.MANUAL.name))
                            }.getOrDefault(SnapshotSource.MANUAL)
                            val snap = MarketPriceSnapshotEntity(
                                id = existing?.id ?: 0L,
                                uuid = uuid,
                                assetType = AssetType.valueOf(obj.getString("assetType")),
                                assetKey = obj.getString("assetKey"),
                                priceOrNav = obj.getDouble("priceOrNav"),
                                recordedAtMillis = recordedAt,
                                source = snapSource,
                                valuationDateMillis = obj.optLong("valuationDateMillis", recordedAt),
                                providerSource = if (obj.has("providerSource") && !obj.isNull("providerSource")) {
                                    obj.optString("providerSource").trim().takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                                } else null
                            )
                            snapshotDao.insert(snap)
                        }
                    }

                    if (root.has("categories")) {
                        val array = root.getJSONArray("categories")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val uuid = obj.getString("uuid")
                            val existing = categoryDao.getCategoryByUuid(uuid)
                            val cat = CategoryEntity(
                                id = existing?.id ?: 0L,
                                uuid = uuid,
                                name = obj.getString("name"),
                                group = CategoryGroup.valueOf(obj.getString("group")),
                                iconName = obj.optString("iconName", "category"),
                                colorHex = obj.optString("colorHex", "#D4AF37")
                            )
                            val savedId = categoryDao.insert(cat)
                            if (obj.has("id")) categoryIdMap[obj.getLong("id")] = savedId
                        }
                    }

                    if (root.has("transactions")) {
                        val array = root.getJSONArray("transactions")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val uuid = obj.getString("uuid")
                            val existing = transactionDao.getTransactionByUuid(uuid)
                            val rawAcc = obj.getLong("accountId")
                            val rawToAcc = if (obj.isNull("toAccountId")) null else obj.getLong("toAccountId")
                            val rawCat = if (obj.isNull("categoryId")) null else obj.getLong("categoryId")
                            val rawLinkedInv = if (obj.isNull("linkedInvestmentTxId")) null else obj.getLong("linkedInvestmentTxId")
                            val tx = TransactionEntity(
                                id = existing?.id ?: 0L,
                                uuid = uuid,
                                title = obj.getString("title"),
                                amount = obj.getLong("amount"),
                                dateMillis = obj.getLong("dateMillis"),
                                type = TransactionType.valueOf(obj.getString("type")),
                                accountId = accountIdMap[rawAcc] ?: rawAcc,
                                toAccountId = rawToAcc?.let { accountIdMap[it] ?: it },
                                categoryId = rawCat?.let { categoryIdMap[it] ?: it },
                                notes = if (obj.isNull("notes")) null else obj.getString("notes"),
                                linkedInvestmentTxId = rawLinkedInv?.let { ledgerIdMap[it] ?: it },
                                originalCurrency = obj.optString("originalCurrency", "IDR").ifBlank { "IDR" },
                                originalAmount = obj.optLong("originalAmount", obj.getLong("amount")),
                                baseCurrencyAtTx = obj.optString("baseCurrencyAtTx", "IDR").ifBlank { "IDR" },
                                fxRateToBaseApplied = if (obj.has("fxRateToBaseApplied") && !obj.isNull("fxRateToBaseApplied")) obj.optDouble("fxRateToBaseApplied", 1.0) else 1.0,
                                fxRateSourceAtTx = obj.optString("fxRateSourceAtTx", "IDENTITY"),
                                merchantNormalized = if (obj.has("merchantNormalized") && !obj.isNull("merchantNormalized")) obj.optString("merchantNormalized").ifBlank { null } else null,
                                isReconciliationAdjustment = obj.optBoolean("isReconciliationAdjustment", false),
                                reconciliationBatchUuid = if (obj.has("reconciliationBatchUuid") && !obj.isNull("reconciliationBatchUuid")) obj.optString("reconciliationBatchUuid").ifBlank { null } else null
                            )
                            val savedId = transactionDao.insert(tx)
                            if (obj.has("id")) txIdMap[obj.getLong("id")] = savedId
                        }
                    }

                    if (root.has("budgets")) {
                        val array = root.getJSONArray("budgets")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val uuid = obj.getString("uuid")
                            val existing = budgetDao.getBudgetByUuid(uuid)
                            val rawCat = obj.getLong("categoryId")
                            val monthYear = obj.getString("monthYear")
                            val periodType = runCatching {
                                com.example.data.model.BudgetPeriodType.valueOf(obj.optString("periodType", "MONTHLY"))
                            }.getOrDefault(com.example.data.model.BudgetPeriodType.MONTHLY)
                            val rawScope = obj.optLong("accountScopeKey", -1L)
                            val mappedScope = if (rawScope > 0L) accountIdMap[rawScope] ?: rawScope else -1L
                            val budget = BudgetEntity(
                                id = existing?.id ?: 0L,
                                uuid = uuid,
                                categoryId = categoryIdMap[rawCat] ?: rawCat,
                                monthYear = monthYear,
                                limitAmount = obj.getLong("limitAmount"),
                                periodType = periodType,
                                periodKey = obj.optString("periodKey", monthYear).ifBlank { monthYear },
                                accountScopeKey = mappedScope,
                                rolloverEnabled = obj.optBoolean("rolloverEnabled", false),
                                carryoverAmount = obj.optLong("carryoverAmount", 0L),
                                alertThresholdsCsv = obj.optString("alertThresholdsCsv", "50,75,90,100"),
                                lastNotifiedThresholdPct = obj.optInt("lastNotifiedThresholdPct", 0)
                            )
                            budgetDao.insert(budget)
                        }
                    }

                    if (root.has("bills")) {
                        val array = root.getJSONArray("bills")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val uuid = obj.getString("uuid")
                            val existing = billDao.getBillByUuid(uuid)
                            val rawAcc = if (obj.isNull("linkedAccountId")) null else obj.getLong("linkedAccountId")
                            val rawToAcc = if (!obj.has("toAccountId") || obj.isNull("toAccountId")) null else obj.getLong("toAccountId")
                            val rawCatId = if (!obj.has("categoryId") || obj.isNull("categoryId")) null else obj.getLong("categoryId")
                            val bill = BillEntity(
                                id = existing?.id ?: 0L,
                                uuid = uuid,
                                name = obj.getString("name"),
                                category = BillCategory.valueOf(obj.getString("category")),
                                amount = obj.getLong("amount"),
                                dueDateMillis = obj.getLong("dueDateMillis"),
                                recurrence = BillRecurrence.valueOf(obj.optString("recurrence", BillRecurrence.MONTHLY.name)),
                                customIntervalDays = obj.optInt("customIntervalDays", 30),
                                linkedAccountId = rawAcc?.let { accountIdMap[it] ?: it },
                                reminderDaysBefore = obj.optInt("reminderDaysBefore", 3),
                                status = BillStatus.valueOf(obj.optString("status", BillStatus.ACTIVE.name)),
                                notes = if (obj.isNull("notes")) null else obj.getString("notes"),
                                lastPaidAtMillis = if (obj.isNull("lastPaidAtMillis")) null else obj.getLong("lastPaidAtMillis"),
                                createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                                scheduleType = runCatching {
                                    com.example.data.model.RecurringScheduleType.valueOf(obj.optString("scheduleType", "EXPENSE"))
                                }.getOrDefault(com.example.data.model.RecurringScheduleType.EXPENSE),
                                categoryId = rawCatId?.let { categoryIdMap[it] ?: it },
                                toAccountId = rawToAcc?.let { accountIdMap[it] ?: it },
                                autoPostEnabled = obj.optBoolean("autoPostEnabled", false),
                                effectiveFromMillis = obj.optLong("effectiveFromMillis", obj.optLong("createdAtMillis", System.currentTimeMillis())),
                                lastSkippedAtMillis = if (obj.has("lastSkippedAtMillis") && !obj.isNull("lastSkippedAtMillis")) obj.getLong("lastSkippedAtMillis") else null
                            )
                            val savedId = billDao.insert(bill)
                            if (obj.has("id")) billIdMap[obj.getLong("id")] = savedId
                        }
                    }

                    if (root.has("bill_payments")) {
                        val array = root.getJSONArray("bill_payments")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val uuid = obj.getString("uuid")
                            val existing = billPaymentDao.getByUuid(uuid)
                            val rawBillId = obj.getLong("billId")
                            val rawAcc = if (obj.isNull("accountId")) null else obj.getLong("accountId")
                            val rawTx = if (obj.isNull("linkedTransactionId")) null else obj.getLong("linkedTransactionId")
                            val payment = BillPaymentEntity(
                                id = existing?.id ?: 0L,
                                uuid = uuid,
                                billId = billIdMap[rawBillId] ?: rawBillId,
                                paidAmount = obj.getLong("paidAmount"),
                                paidAtMillis = obj.getLong("paidAtMillis"),
                                cycleDueDateMillis = obj.getLong("cycleDueDateMillis"),
                                accountId = rawAcc?.let { accountIdMap[it] ?: it },
                                linkedTransactionId = rawTx?.let { txIdMap[it] ?: it },
                                notes = if (obj.isNull("notes")) null else obj.getString("notes")
                            )
                            billPaymentDao.insert(payment)
                        }
                    }

                    if (root.has("savings_goals")) {
                        val array = root.getJSONArray("savings_goals")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val uuid = obj.getString("uuid")
                            val existing = savingsGoalDao.getGoalByUuid(uuid)
                            val rawAcc = if (obj.isNull("linkedAccountId")) null else obj.getLong("linkedAccountId")
                            val goal = SavingsGoalEntity(
                                id = existing?.id ?: 0L,
                                uuid = uuid,
                                title = obj.getString("title"),
                                category = GoalCategory.valueOf(obj.getString("category")),
                                targetAmount = obj.getLong("targetAmount"),
                                currentSavedAmount = obj.getLong("currentSavedAmount"),
                                targetDateMillis = if (obj.isNull("targetDateMillis")) null else obj.getLong("targetDateMillis"),
                                plannedContributionAmount = if (obj.isNull("plannedContributionAmount")) null else obj.getLong("plannedContributionAmount"),
                                plannedCadence = ContributionCadence.valueOf(obj.optString("plannedCadence", ContributionCadence.MONTHLY.name)),
                                linkedAccountId = rawAcc?.let { accountIdMap[it] ?: it },
                                status = GoalStatus.valueOf(obj.optString("status", GoalStatus.ACTIVE.name)),
                                notes = if (obj.isNull("notes")) null else obj.getString("notes"),
                                createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                            )
                            val savedId = savingsGoalDao.insert(goal)
                            if (obj.has("id")) goalIdMap[obj.getLong("id")] = savedId
                        }
                    }

                    if (root.has("goal_contributions")) {
                        val array = root.getJSONArray("goal_contributions")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val uuid = obj.getString("uuid")
                            val existing = goalContributionDao.getByUuid(uuid)
                            val rawGoalId = obj.getLong("goalId")
                            val rawFrom = if (obj.isNull("fromAccountId")) null else obj.getLong("fromAccountId")
                            val rawTo = if (obj.isNull("toAccountId")) null else obj.getLong("toAccountId")
                            val rawTx = if (obj.isNull("linkedTransactionId")) null else obj.getLong("linkedTransactionId")
                            val contribution = GoalContributionEntity(
                                id = existing?.id ?: 0L,
                                uuid = uuid,
                                goalId = goalIdMap[rawGoalId] ?: rawGoalId,
                                amount = obj.getLong("amount"),
                                contributedAtMillis = obj.getLong("contributedAtMillis"),
                                type = GoalContributionType.valueOf(obj.optString("type", GoalContributionType.VIRTUAL_ALLOCATION.name)),
                                fromAccountId = rawFrom?.let { accountIdMap[it] ?: it },
                                toAccountId = rawTo?.let { accountIdMap[it] ?: it },
                                linkedTransactionId = rawTx?.let { txIdMap[it] ?: it },
                                notes = if (obj.isNull("notes")) null else obj.getString("notes")
                            )
                            goalContributionDao.insert(contribution)
                        }
                    }

                    if (root.has("what_if_scenarios")) {
                        val array = root.getJSONArray("what_if_scenarios")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val uuid = obj.getString("uuid")
                            val existing = whatIfScenarioDao.getScenarioByUuid(uuid)
                            val scenarioType = runCatching {
                                WhatIfScenarioType.valueOf(obj.getString("scenarioType"))
                            }.getOrDefault(WhatIfScenarioType.PURCHASE)
                            val scenario = WhatIfScenarioEntity(
                                id = existing?.id ?: 0L,
                                uuid = uuid,
                                name = obj.getString("name"),
                                scenarioType = scenarioType,
                                parametersJson = obj.optString("parametersJson", "{}"),
                                notes = if (obj.isNull("notes")) null else obj.optString("notes").takeIf { it.isNotBlank() },
                                createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                                updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                            )
                            whatIfScenarioDao.insert(scenario)
                        }
                    }

                    // VELORA 2.0.0 payload v6 restoration (safe no-op on v1..v5 backups)
                    if (root.has("fx_rates")) {
                        val array = root.getJSONArray("fx_rates")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            db.fxRateDao().insert(
                                com.example.data.model.FxRateEntity(
                                    uuid = obj.getString("uuid"),
                                    sourceCurrency = obj.getString("sourceCurrency"),
                                    targetCurrency = obj.getString("targetCurrency"),
                                    rate = obj.getDouble("rate"),
                                    effectiveAtMillis = obj.getLong("effectiveAtMillis"),
                                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                                    rateSource = runCatching {
                                        com.example.data.model.FxRateSource.valueOf(obj.optString("rateSource", "MANUAL"))
                                    }.getOrDefault(com.example.data.model.FxRateSource.MANUAL),
                                    isVerified = obj.optBoolean("isVerified", true)
                                )
                            )
                        }
                    }

                    if (root.has("transaction_splits")) {
                        val array = root.getJSONArray("transaction_splits")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val rawParent = obj.getLong("parentTransactionId")
                            val rawCat = if (obj.isNull("categoryId")) null else obj.getLong("categoryId")
                            db.transactionSplitDao().insert(
                                com.example.data.model.TransactionSplitEntity(
                                    uuid = obj.getString("uuid"),
                                    parentTransactionId = txIdMap[rawParent] ?: rawParent,
                                    categoryId = rawCat?.let { categoryIdMap[it] ?: it },
                                    amount = obj.getLong("amount"),
                                    percentage = if (obj.isNull("percentage")) null else obj.getDouble("percentage"),
                                    notes = if (obj.isNull("notes")) null else obj.getString("notes")
                                )
                            )
                        }
                    }

                    if (root.has("transaction_rules")) {
                        val array = root.getJSONArray("transaction_rules")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            db.transactionRuleDao().insert(
                                com.example.data.model.TransactionRuleEntity(
                                    uuid = obj.getString("uuid"),
                                    name = obj.getString("name"),
                                    priority = obj.optInt("priority", 100),
                                    isEnabled = obj.optBoolean("isEnabled", true),
                                    conditionsJson = obj.getString("conditionsJson"),
                                    actionsJson = obj.getString("actionsJson"),
                                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                                )
                            )
                        }
                    }

                    val debtIdMap = mutableMapOf<Long, Long>()
                    if (root.has("debt_profiles")) {
                        val array = root.getJSONArray("debt_profiles")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val rawAcc = obj.getLong("accountId")
                            val savedId = db.debtProfileDao().insert(
                                com.example.data.model.DebtProfileEntity(
                                    uuid = obj.getString("uuid"),
                                    accountId = accountIdMap[rawAcc] ?: rawAcc,
                                    debtKind = runCatching {
                                        com.example.data.model.DebtKind.valueOf(obj.optString("debtKind", "CREDIT_CARD"))
                                    }.getOrDefault(com.example.data.model.DebtKind.CREDIT_CARD),
                                    lenderName = obj.optString("lenderName", ""),
                                    originalPrincipal = obj.optLong("originalPrincipal", 0L),
                                    outstandingPrincipal = obj.optLong("outstandingPrincipal", 0L),
                                    interestRateApr = obj.optDouble("interestRateApr", 0.0),
                                    totalAccruedInterest = obj.optLong("totalAccruedInterest", 0L),
                                    totalFeesCharged = obj.optLong("totalFeesCharged", 0L),
                                    creditLimit = obj.optLong("creditLimit", 0L),
                                    minimumPayment = obj.optLong("minimumPayment", 0L),
                                    statementDay = obj.optInt("statementDay", 1),
                                    dueDay = obj.optInt("dueDay", 20),
                                    totalInstallmentsCount = obj.optInt("totalInstallmentsCount", 1),
                                    remainingInstallmentsCount = obj.optInt("remainingInstallmentsCount", 1),
                                    debtStatus = runCatching {
                                        com.example.data.model.DebtStatus.valueOf(obj.optString("debtStatus", "ACTIVE"))
                                    }.getOrDefault(com.example.data.model.DebtStatus.ACTIVE),
                                    nextDueDateMillis = if (obj.isNull("nextDueDateMillis")) null else obj.getLong("nextDueDateMillis"),
                                    notes = if (obj.isNull("notes")) null else obj.getString("notes"),
                                    lastSyncedAtMillis = obj.optLong("lastSyncedAtMillis", System.currentTimeMillis())
                                )
                            )
                            if (obj.has("id")) debtIdMap[obj.getLong("id")] = savedId
                        }
                    }

                    if (root.has("debt_installments")) {
                        val array = root.getJSONArray("debt_installments")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val rawProf = obj.getLong("debtProfileId")
                            db.debtInstallmentDao().insert(
                                com.example.data.model.DebtInstallmentEntity(
                                    uuid = obj.getString("uuid"),
                                    debtProfileId = debtIdMap[rawProf] ?: rawProf,
                                    installmentNumber = obj.getInt("installmentNumber"),
                                    dueDateMillis = obj.getLong("dueDateMillis"),
                                    principalDue = obj.getLong("principalDue"),
                                    interestDue = obj.optLong("interestDue", 0L),
                                    feeDue = obj.optLong("feeDue", 0L),
                                    totalDue = obj.getLong("totalDue"),
                                    paidAmount = obj.optLong("paidAmount", 0L),
                                    installmentStatus = runCatching {
                                        com.example.data.model.InstallmentStatus.valueOf(obj.optString("installmentStatus", "UPCOMING"))
                                    }.getOrDefault(com.example.data.model.InstallmentStatus.UPCOMING)
                                )
                            )
                        }
                    }

                    if (root.has("debt_payments")) {
                        val array = root.getJSONArray("debt_payments")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val rawProf = obj.getLong("debtProfileId")
                            val rawTx = if (obj.isNull("linkedTransactionId")) null else obj.getLong("linkedTransactionId")
                            db.debtPaymentDao().insert(
                                com.example.data.model.DebtPaymentEntity(
                                    uuid = obj.getString("uuid"),
                                    debtProfileId = debtIdMap[rawProf] ?: rawProf,
                                    linkedTransactionId = rawTx?.let { txIdMap[it] ?: it },
                                    principalPaid = obj.getLong("principalPaid"),
                                    interestPaid = obj.optLong("interestPaid", 0L),
                                    feePaid = obj.optLong("feePaid", 0L),
                                    totalPaid = obj.getLong("totalPaid"),
                                    paidAtMillis = obj.getLong("paidAtMillis"),
                                    notes = if (obj.isNull("notes")) null else obj.getString("notes")
                                )
                            )
                        }
                    }

                    if (root.has("corporate_actions")) {
                        val array = root.getJSONArray("corporate_actions")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            db.corporateActionDao().insert(
                                com.example.data.model.CorporateActionEntity(
                                    uuid = obj.getString("uuid"),
                                    assetType = AssetType.valueOf(obj.getString("assetType")),
                                    assetKey = obj.getString("assetKey"),
                                    actionType = com.example.data.model.CorporateActionType.valueOf(obj.getString("actionType")),
                                    title = obj.getString("title"),
                                    cumDateMillis = if (obj.isNull("cumDateMillis")) null else obj.getLong("cumDateMillis"),
                                    exDateMillis = if (obj.isNull("exDateMillis")) null else obj.getLong("exDateMillis"),
                                    recordDateMillis = if (obj.isNull("recordDateMillis")) null else obj.getLong("recordDateMillis"),
                                    paymentDateMillis = obj.getLong("paymentDateMillis"),
                                    valueOrRatio = obj.optDouble("valueOrRatio", 0.0),
                                    currencyCode = obj.optString("currencyCode", "IDR"),
                                    notes = if (obj.isNull("notes")) null else obj.getString("notes")
                                )
                            )
                        }
                    }

                    if (root.has("investment_journal_entries")) {
                        val array = root.getJSONArray("investment_journal_entries")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            db.investmentJournalDao().insert(
                                com.example.data.model.InvestmentJournalEntryEntity(
                                    uuid = obj.getString("uuid"),
                                    assetType = AssetType.valueOf(obj.getString("assetType")),
                                    assetKey = obj.getString("assetKey"),
                                    thesis = obj.getString("thesis"),
                                    convictionScore = obj.optInt("convictionScore", 3),
                                    emotionTag = obj.optString("emotionTag", "DISCIPLINED"),
                                    catalyst = obj.optString("catalyst", ""),
                                    targetPriceOrNav = if (obj.isNull("targetPriceOrNav")) null else obj.getDouble("targetPriceOrNav"),
                                    exitPlan = obj.optString("exitPlan", ""),
                                    outcomeLesson = obj.optString("outcomeLesson", ""),
                                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                                )
                            )
                        }
                    }

                    if (root.has("target_allocations")) {
                        val array = root.getJSONArray("target_allocations")
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            db.targetAllocationDao().insert(
                                com.example.data.model.TargetAllocationEntity(
                                    uuid = obj.getString("uuid"),
                                    assetClassKey = obj.getString("assetClassKey"),
                                    targetPercent = obj.getDouble("targetPercent"),
                                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                                )
                            )
                        }
                    }

                    reconcileAllBalances()
                    stockDao.getAllStocksSync().mapNotNullTo(activeLogosAfterRestore) { it.logoFileName }
                    fundDao.getAllFundsSync().mapNotNullTo(activeLogosAfterRestore) { it.logoFileName }
                }

                if (storage != null) {
                    oldLogosToDelete.forEach { oldLogo ->
                        if (oldLogo !in activeLogosAfterRestore) {
                            storage.deleteLogoFileQuietly(oldLogo)
                        }
                    }
                    promotedMap.values.forEach { promoted ->
                        if (promoted !in activeLogosAfterRestore) {
                            storage.deleteLogoFileQuietly(promoted)
                        }
                    }
                }
            } catch (t: Throwable) {
                if (storage != null) {
                    promotedMap.values.forEach { promoted ->
                        storage.deleteLogoFileQuietly(promoted)
                    }
                }
                throw t
            }
        } finally {
            if (storage != null) {
                stagedMap.values.forEach { staged ->
                    storage.deleteStagedFileQuietly(staged)
                }
                storage.clearStagingDirectory()
            }
        }
    }
}
