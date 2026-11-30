package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AccountEntity
import com.example.data.model.AssetType
import com.example.data.model.BillEntity
import com.example.data.model.BillPaymentEntity
import com.example.data.model.BudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.GoalContributionEntity
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.MarketPriceSnapshotEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.WhatIfScenarioEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts WHERE isDeleted = 0 ORDER BY id ASC")
    fun getAllActiveAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY id ASC")
    fun getAllAccountsSync(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: Long): AccountEntity?

    @Query("SELECT * FROM accounts WHERE uuid = :uuid LIMIT 1")
    suspend fun getAccountByUuid(uuid: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(accounts: List<AccountEntity>)

    @Update
    suspend fun update(account: AccountEntity)

    @Delete
    suspend fun delete(account: AccountEntity)

    @Query("UPDATE accounts SET isDeleted = 1, name = :preservedName WHERE id = :id")
    suspend fun markDeleted(id: Long, preservedName: String)

    @Query("UPDATE accounts SET currentBalance = :balance WHERE id = :id")
    suspend fun updateBalance(id: Long, balance: Long)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllTransactionsSync(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE accountId = :accountId OR toAccountId = :accountId ORDER BY dateMillis DESC")
    fun getTransactionsByAccount(accountId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE dateMillis >= :startMillis AND dateMillis <= :endMillis ORDER BY dateMillis DESC")
    fun getTransactionsBetween(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE uuid = :uuid LIMIT 1")
    suspend fun getTransactionByUuid(uuid: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM transactions WHERE linkedInvestmentTxId = :ledgerId LIMIT 1")
    suspend fun getByLinkedInvestmentTxId(ledgerId: Long): TransactionEntity?

    @Query("DELETE FROM transactions WHERE linkedInvestmentTxId = :ledgerId")
    suspend fun deleteByLinkedInvestmentTxId(ledgerId: Long)
}

@Dao
interface InvestmentLedgerDao {
    @Query("SELECT * FROM investment_transactions ORDER BY dateMillis DESC, id DESC")
    fun getAllLedger(): Flow<List<InvestmentTransactionEntity>>

    @Query("SELECT * FROM investment_transactions ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllLedgerSync(): List<InvestmentTransactionEntity>

    @Query("SELECT * FROM investment_transactions WHERE assetId = :assetId AND assetType = :assetType ORDER BY dateMillis ASC")
    fun getLedgerByAsset(assetId: Long, assetType: AssetType): Flow<List<InvestmentTransactionEntity>>

    @Query("SELECT * FROM investment_transactions WHERE assetId = :assetId AND assetType = :assetType ORDER BY dateMillis ASC")
    suspend fun getLedgerByAssetSync(assetId: Long, assetType: AssetType): List<InvestmentTransactionEntity>

    @Query("SELECT * FROM investment_transactions WHERE id = :id LIMIT 1")
    suspend fun getLedgerById(id: Long): InvestmentTransactionEntity?

    @Query("SELECT * FROM investment_transactions WHERE uuid = :uuid LIMIT 1")
    suspend fun getLedgerByUuid(uuid: String): InvestmentTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: InvestmentTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<InvestmentTransactionEntity>)

    @Update
    suspend fun update(entry: InvestmentTransactionEntity)

    @Delete
    suspend fun delete(entry: InvestmentTransactionEntity)

    @Query("SELECT * FROM investment_transactions WHERE switchGroupUuid = :switchGroupUuid ORDER BY id ASC")
    suspend fun getLedgerBySwitchGroupUuid(switchGroupUuid: String): List<InvestmentTransactionEntity>

    @Query("SELECT * FROM investment_transactions WHERE switchGroupUuid IS NOT NULL AND settlementStatus = 'PENDING' ORDER BY dateMillis DESC, id DESC")
    suspend fun getPendingSwitchLedgerSync(): List<InvestmentTransactionEntity>

    @Query("DELETE FROM investment_transactions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface StockHoldingDao {
    @Query("SELECT * FROM stock_holdings WHERE totalLots > 0 ORDER BY ticker ASC")
    fun getAllActiveStocks(): Flow<List<StockHoldingEntity>>

    @Query("SELECT * FROM stock_holdings ORDER BY ticker ASC")
    fun getAllStocks(): Flow<List<StockHoldingEntity>>

    @Query("SELECT * FROM stock_holdings ORDER BY ticker ASC")
    suspend fun getAllStocksSync(): List<StockHoldingEntity>

    @Query("SELECT * FROM stock_holdings WHERE id = :id LIMIT 1")
    suspend fun getStockById(id: Long): StockHoldingEntity?

    @Query("SELECT * FROM stock_holdings WHERE ticker = :ticker LIMIT 1")
    suspend fun getStockByTicker(ticker: String): StockHoldingEntity?

    @Query("SELECT * FROM stock_holdings WHERE uuid = :uuid LIMIT 1")
    suspend fun getStockByUuid(uuid: String): StockHoldingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(stock: StockHoldingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(stocks: List<StockHoldingEntity>)

    @Update
    suspend fun update(stock: StockHoldingEntity)

    @Delete
    suspend fun delete(stock: StockHoldingEntity)

    @Query("UPDATE stock_holdings SET logoFileName = :logoFileName WHERE id = :id")
    suspend fun updateLogoFileName(id: Long, logoFileName: String?)
}

@Dao
interface MutualFundHoldingDao {
    @Query("SELECT * FROM mutual_fund_holdings WHERE totalUnits > 0 ORDER BY fundName ASC")
    fun getAllActiveFunds(): Flow<List<MutualFundHoldingEntity>>

    @Query("SELECT * FROM mutual_fund_holdings ORDER BY fundName ASC")
    fun getAllFunds(): Flow<List<MutualFundHoldingEntity>>

    @Query("SELECT * FROM mutual_fund_holdings ORDER BY fundName ASC")
    suspend fun getAllFundsSync(): List<MutualFundHoldingEntity>

    @Query("SELECT * FROM mutual_fund_holdings WHERE id = :id LIMIT 1")
    suspend fun getFundById(id: Long): MutualFundHoldingEntity?

    @Query("SELECT * FROM mutual_fund_holdings WHERE fundName = :name LIMIT 1")
    suspend fun getFundByName(name: String): MutualFundHoldingEntity?

    @Query("SELECT * FROM mutual_fund_holdings WHERE uuid = :uuid LIMIT 1")
    suspend fun getFundByUuid(uuid: String): MutualFundHoldingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(fund: MutualFundHoldingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(funds: List<MutualFundHoldingEntity>)

    @Update
    suspend fun update(fund: MutualFundHoldingEntity)

    @Delete
    suspend fun delete(fund: MutualFundHoldingEntity)

    @Query("UPDATE mutual_fund_holdings SET logoFileName = :logoFileName WHERE id = :id")
    suspend fun updateLogoFileName(id: Long, logoFileName: String?)

    @Query(
        """
        UPDATE mutual_fund_holdings
        SET productCode = :productCode, isinCode = :isinCode, externalProviderId = :externalProviderId
        WHERE id = :id
        """
    )
    suspend fun updateIdentifiers(
        id: Long,
        productCode: String?,
        isinCode: String?,
        externalProviderId: String?
    )

    @Query(
        """
        UPDATE mutual_fund_holdings
        SET productCode = :productCode,
            isinCode = :isinCode,
            externalProviderId = :externalProviderId,
            ojkName = :ojkName,
            currency = :currency
        WHERE id = :id
        """
    )
    suspend fun updateIdentifiersWithMetadata(
        id: Long,
        productCode: String?,
        isinCode: String?,
        externalProviderId: String?,
        ojkName: String?,
        currency: String
    )

    @Query(
        """
        UPDATE mutual_fund_holdings
        SET fundManager = :fundManager,
            fundType = :fundType,
            productCode = :productCode,
            isinCode = :isinCode,
            externalProviderId = :externalProviderId,
            ojkName = :ojkName,
            currency = :currency,
            lastSyncStatus = :status,
            lastSyncMessage = :message
        WHERE id = :id
        """
    )
    suspend fun updateConfirmedDirectoryMatch(
        id: Long,
        fundManager: String,
        fundType: com.example.data.model.MutualFundType,
        productCode: String?,
        isinCode: String?,
        externalProviderId: String?,
        ojkName: String?,
        currency: String,
        status: String,
        message: String?
    )

    @Query(
        """
        UPDATE mutual_fund_holdings
        SET lastSyncStatus = :status, lastSyncMessage = :message, navSource = :navSource
        WHERE id = :id
        """
    )
    suspend fun updateSyncStatus(id: Long, status: String, message: String?, navSource: String)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY id ASC")
    fun getAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    suspend fun getAllCategoriesSync(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: Long): CategoryEntity?

    @Query("SELECT * FROM categories WHERE uuid = :uuid LIMIT 1")
    suspend fun getCategoryByUuid(uuid: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE monthYear = :monthYear OR periodKey = :monthYear")
    fun getBudgetsForMonth(monthYear: String): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets ORDER BY id ASC")
    fun getAllBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets ORDER BY id ASC")
    suspend fun getAllBudgetsSync(): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE categoryId = :categoryId AND monthYear = :monthYear AND accountScopeKey = -1 LIMIT 1")
    suspend fun getBudget(categoryId: Long, monthYear: String): BudgetEntity?

    @Query(
        """
        SELECT * FROM budgets
        WHERE categoryId = :categoryId AND periodType = :periodType AND periodKey = :periodKey AND accountScopeKey = :accountScopeKey
        LIMIT 1
        """
    )
    suspend fun getBudgetScoped(
        categoryId: Long,
        periodType: com.example.data.model.BudgetPeriodType,
        periodKey: String,
        accountScopeKey: Long
    ): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE id = :id LIMIT 1")
    suspend fun getBudgetById(id: Long): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE uuid = :uuid LIMIT 1")
    suspend fun getBudgetByUuid(uuid: String): BudgetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budget: BudgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(budgets: List<BudgetEntity>)

    @Update
    suspend fun update(budget: BudgetEntity)

    @Delete
    suspend fun delete(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MarketPriceSnapshotDao {
    @Query("SELECT * FROM market_price_snapshots ORDER BY recordedAtMillis ASC, id ASC")
    fun getAllSnapshots(): Flow<List<MarketPriceSnapshotEntity>>

    @Query("SELECT * FROM market_price_snapshots ORDER BY recordedAtMillis ASC, id ASC")
    suspend fun getAllSnapshotsSync(): List<MarketPriceSnapshotEntity>

    @Query("SELECT * FROM market_price_snapshots WHERE assetType = :assetType AND assetKey = :assetKey ORDER BY recordedAtMillis ASC, id ASC")
    suspend fun getSnapshotsForAssetSync(assetType: AssetType, assetKey: String): List<MarketPriceSnapshotEntity>

    @Query("SELECT * FROM market_price_snapshots WHERE assetType = :assetType AND assetKey = :assetKey ORDER BY recordedAtMillis DESC, id DESC LIMIT 1")
    suspend fun getLatestSnapshotForAssetSync(assetType: AssetType, assetKey: String): MarketPriceSnapshotEntity?

    @Query("SELECT * FROM market_price_snapshots WHERE uuid = :uuid LIMIT 1")
    suspend fun getByUuid(uuid: String): MarketPriceSnapshotEntity?

    @Query(
        """
        SELECT * FROM market_price_snapshots
        WHERE assetType = :assetType AND assetKey = :assetKey AND valuationDateMillis = :valuationDateMillis
        LIMIT 1
        """
    )
    suspend fun getSnapshotForValuationDate(
        assetType: AssetType,
        assetKey: String,
        valuationDateMillis: Long
    ): MarketPriceSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: MarketPriceSnapshotEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(snapshots: List<MarketPriceSnapshotEntity>)
}

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY dueDateMillis ASC, id ASC")
    fun getAllBills(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills ORDER BY dueDateMillis ASC, id ASC")
    suspend fun getAllBillsSync(): List<BillEntity>

    @Query("SELECT * FROM bills WHERE id = :id LIMIT 1")
    suspend fun getBillById(id: Long): BillEntity?

    @Query("SELECT * FROM bills WHERE uuid = :uuid LIMIT 1")
    suspend fun getBillByUuid(uuid: String): BillEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bill: BillEntity): Long

    @Update
    suspend fun update(bill: BillEntity)

    @Delete
    suspend fun delete(bill: BillEntity)

    @Query("DELETE FROM bills WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface BillPaymentDao {
    @Query("SELECT * FROM bill_payments ORDER BY paidAtMillis DESC, id DESC")
    fun getAllPayments(): Flow<List<BillPaymentEntity>>

    @Query("SELECT * FROM bill_payments ORDER BY paidAtMillis DESC, id DESC")
    suspend fun getAllPaymentsSync(): List<BillPaymentEntity>

    @Query("SELECT * FROM bill_payments WHERE billId = :billId ORDER BY paidAtMillis DESC")
    suspend fun getPaymentsForBillSync(billId: Long): List<BillPaymentEntity>

    @Query("SELECT * FROM bill_payments WHERE billId = :billId AND cycleDueDateMillis = :cycleDueDateMillis LIMIT 1")
    suspend fun getByBillAndCycle(billId: Long, cycleDueDateMillis: Long): BillPaymentEntity?

    @Query("SELECT * FROM bill_payments WHERE uuid = :uuid LIMIT 1")
    suspend fun getByUuid(uuid: String): BillPaymentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: BillPaymentEntity): Long

    @Query("DELETE FROM bill_payments WHERE billId = :billId")
    suspend fun deleteByBillId(billId: Long)
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals ORDER BY createdAtMillis DESC, id DESC")
    fun getAllGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getAllGoalsSync(): List<SavingsGoalEntity>

    @Query("SELECT * FROM savings_goals WHERE id = :id LIMIT 1")
    suspend fun getGoalById(id: Long): SavingsGoalEntity?

    @Query("SELECT * FROM savings_goals WHERE uuid = :uuid LIMIT 1")
    suspend fun getGoalByUuid(uuid: String): SavingsGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(goal: SavingsGoalEntity): Long

    @Update
    suspend fun update(goal: SavingsGoalEntity)

    @Delete
    suspend fun delete(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface GoalContributionDao {
    @Query("SELECT * FROM goal_contributions ORDER BY contributedAtMillis DESC, id DESC")
    fun getAllContributions(): Flow<List<GoalContributionEntity>>

    @Query("SELECT * FROM goal_contributions ORDER BY contributedAtMillis DESC, id DESC")
    suspend fun getAllContributionsSync(): List<GoalContributionEntity>

    @Query("SELECT * FROM goal_contributions WHERE goalId = :goalId ORDER BY contributedAtMillis DESC")
    suspend fun getContributionsForGoalSync(goalId: Long): List<GoalContributionEntity>

    @Query("SELECT * FROM goal_contributions WHERE uuid = :uuid LIMIT 1")
    suspend fun getByUuid(uuid: String): GoalContributionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contribution: GoalContributionEntity): Long

    @Query("DELETE FROM goal_contributions WHERE goalId = :goalId")
    suspend fun deleteByGoalId(goalId: Long)
}

@Dao
interface WhatIfScenarioDao {
    @Query("SELECT * FROM what_if_scenarios ORDER BY updatedAtMillis DESC, id DESC")
    fun getAllScenarios(): Flow<List<WhatIfScenarioEntity>>

    @Query("SELECT * FROM what_if_scenarios ORDER BY updatedAtMillis DESC, id DESC")
    suspend fun getAllScenariosSync(): List<WhatIfScenarioEntity>

    @Query("SELECT * FROM what_if_scenarios WHERE id = :id LIMIT 1")
    suspend fun getScenarioById(id: Long): WhatIfScenarioEntity?

    @Query("SELECT * FROM what_if_scenarios WHERE uuid = :uuid LIMIT 1")
    suspend fun getScenarioByUuid(uuid: String): WhatIfScenarioEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(scenario: WhatIfScenarioEntity): Long

    @Update
    suspend fun update(scenario: WhatIfScenarioEntity)

    @Query("DELETE FROM what_if_scenarios WHERE id = :id")
    suspend fun deleteById(id: Long)
}

