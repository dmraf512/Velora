package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.BillEntity
import com.example.data.model.BillPaymentEntity
import com.example.data.model.BudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CorporateActionEntity
import com.example.data.model.DebtInstallmentEntity
import com.example.data.model.DebtPaymentEntity
import com.example.data.model.DebtProfileEntity
import com.example.data.model.FxRateEntity
import com.example.data.model.GoalContributionEntity
import com.example.data.model.GoalMilestoneEntity
import com.example.data.model.InvestmentJournalEntryEntity
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.MarketPriceSnapshotEntity
import com.example.data.model.MerchantRuleEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.ReceiptRecordEntity
import com.example.data.model.RecurringCycleLockEntity
import com.example.data.model.RecurringExecutionEntity
import com.example.data.model.RecurringOccurrenceOverrideEntity
import com.example.data.model.RuleExecutionLogEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.SecurityEventEntity
import com.example.data.model.SplitBillEntity
import com.example.data.model.SplitParticipantEntity
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TagEntity
import com.example.data.model.TargetAllocationEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionRuleEntity
import com.example.data.model.TransactionSplitEntity
import com.example.data.model.TransactionTagCrossRef
import com.example.data.model.WhatIfScenarioEntity

@Database(
    entities = [
        AccountEntity::class,
        TransactionEntity::class,
        InvestmentTransactionEntity::class,
        StockHoldingEntity::class,
        MutualFundHoldingEntity::class,
        MarketPriceSnapshotEntity::class,
        CategoryEntity::class,
        BudgetEntity::class,
        BillEntity::class,
        BillPaymentEntity::class,
        SavingsGoalEntity::class,
        GoalContributionEntity::class,
        WhatIfScenarioEntity::class,
        RecurringExecutionEntity::class,
        RecurringCycleLockEntity::class,
        RecurringOccurrenceOverrideEntity::class,
        TransactionRuleEntity::class,
        RuleExecutionLogEntity::class,
        TransactionSplitEntity::class,
        TagEntity::class,
        TransactionTagCrossRef::class,
        MerchantRuleEntity::class,
        ReceiptRecordEntity::class,
        SplitBillEntity::class,
        SplitParticipantEntity::class,
        DebtProfileEntity::class,
        DebtInstallmentEntity::class,
        DebtPaymentEntity::class,
        GoalMilestoneEntity::class,
        TargetAllocationEntity::class,
        CorporateActionEntity::class,
        InvestmentJournalEntryEntity::class,
        FxRateEntity::class,
        SecurityEventEntity::class
    ],
    version = 9,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun investmentLedgerDao(): InvestmentLedgerDao
    abstract fun stockHoldingDao(): StockHoldingDao
    abstract fun mutualFundHoldingDao(): MutualFundHoldingDao
    abstract fun marketPriceSnapshotDao(): MarketPriceSnapshotDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun billDao(): BillDao
    abstract fun billPaymentDao(): BillPaymentDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun goalContributionDao(): GoalContributionDao
    abstract fun whatIfScenarioDao(): WhatIfScenarioDao

    // VELORA 2.0.0 DAOs
    abstract fun recurringExecutionDao(): RecurringExecutionDao
    abstract fun recurringCycleLockDao(): RecurringCycleLockDao
    abstract fun recurringOccurrenceOverrideDao(): RecurringOccurrenceOverrideDao
    abstract fun transactionRuleDao(): TransactionRuleDao
    abstract fun ruleExecutionLogDao(): RuleExecutionLogDao
    abstract fun transactionSplitDao(): TransactionSplitDao
    abstract fun tagDao(): TagDao
    abstract fun transactionTagDao(): TransactionTagDao
    abstract fun merchantRuleDao(): MerchantRuleDao
    abstract fun receiptRecordDao(): ReceiptRecordDao
    abstract fun splitBillDao(): SplitBillDao
    abstract fun splitParticipantDao(): SplitParticipantDao
    abstract fun debtProfileDao(): DebtProfileDao
    abstract fun debtInstallmentDao(): DebtInstallmentDao
    abstract fun debtPaymentDao(): DebtPaymentDao
    abstract fun goalMilestoneDao(): GoalMilestoneDao
    abstract fun targetAllocationDao(): TargetAllocationDao
    abstract fun corporateActionDao(): CorporateActionDao
    abstract fun investmentJournalDao(): InvestmentJournalDao
    abstract fun fxRateDao(): FxRateDao
    abstract fun securityEventDao(): SecurityEventDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN pricePerUnitDecimal REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN grossAmountDecimal REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN dividendPerShareDecimal REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN eligibleShares INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    UPDATE investment_transactions
                    SET pricePerUnitDecimal = CAST(pricePerUnit AS REAL),
                        grossAmountDecimal = CAST(grossAmount AS REAL)
                    """.trimIndent()
                )

                db.execSQL("ALTER TABLE stock_holdings ADD COLUMN realizedPnlTotal INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stock_holdings ADD COLUMN totalDividendsReceived INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    UPDATE stock_holdings
                    SET realizedPnlTotal = COALESCE(
                        (SELECT SUM(realizedProfitLoss) FROM investment_transactions
                         WHERE assetType = 'STOCK' AND assetId = stock_holdings.id AND actionType = 'SELL' AND realizedProfitLoss IS NOT NULL),
                        0
                    )
                    """.trimIndent()
                )

                db.execSQL("ALTER TABLE mutual_fund_holdings ADD COLUMN realizedPnlTotal INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE mutual_fund_holdings ADD COLUMN totalDistributionsReinvested REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE mutual_fund_holdings ADD COLUMN totalReinvestedUnits REAL NOT NULL DEFAULT 0.0")
                db.execSQL(
                    """
                    UPDATE mutual_fund_holdings
                    SET realizedPnlTotal = COALESCE(
                        (SELECT SUM(realizedProfitLoss) FROM investment_transactions
                         WHERE assetType = 'MUTUAL_FUND' AND assetId = mutual_fund_holdings.id AND actionType = 'SELL' AND realizedProfitLoss IS NOT NULL),
                        0
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `market_price_snapshots` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `assetType` TEXT NOT NULL,
                        `assetKey` TEXT NOT NULL,
                        `priceOrNav` REAL NOT NULL,
                        `recordedAtMillis` INTEGER NOT NULL,
                        `source` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_market_price_snapshots_uuid` ON `market_price_snapshots` (`uuid`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_market_price_snapshots_assetType_assetKey_recordedAtMillis` ON `market_price_snapshots` (`assetType`, `assetKey`, `recordedAtMillis`)")

                db.execSQL(
                    """
                    INSERT INTO market_price_snapshots (uuid, assetType, assetKey, priceOrNav, recordedAtMillis, source)
                    SELECT lower(hex(randomblob(16))), 'STOCK', ticker, CAST(currentMarketPrice AS REAL), lastUpdatedMillis, 'MANUAL'
                    FROM stock_holdings
                    WHERE currentMarketPrice > 0
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO market_price_snapshots (uuid, assetType, assetKey, priceOrNav, recordedAtMillis, source)
                    SELECT lower(hex(randomblob(16))), 'MUTUAL_FUND', fundName, currentNav, lastUpdatedMillis, 'MANUAL'
                    FROM mutual_fund_holdings
                    WHERE currentNav > 0.0
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stock_holdings ADD COLUMN logoFileName TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE mutual_fund_holdings ADD COLUMN logoFileName TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bills` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `dueDateMillis` INTEGER NOT NULL,
                        `recurrence` TEXT NOT NULL,
                        `customIntervalDays` INTEGER NOT NULL,
                        `linkedAccountId` INTEGER,
                        `reminderDaysBefore` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `notes` TEXT,
                        `lastPaidAtMillis` INTEGER,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_bills_uuid` ON `bills` (`uuid`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bills_dueDateMillis` ON `bills` (`dueDateMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bills_status` ON `bills` (`status`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bill_payments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `billId` INTEGER NOT NULL,
                        `paidAmount` INTEGER NOT NULL,
                        `paidAtMillis` INTEGER NOT NULL,
                        `cycleDueDateMillis` INTEGER NOT NULL,
                        `accountId` INTEGER,
                        `linkedTransactionId` INTEGER,
                        `notes` TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_bill_payments_uuid` ON `bill_payments` (`uuid`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bill_payments_billId` ON `bill_payments` (`billId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_bill_payments_billId_cycleDueDateMillis` ON `bill_payments` (`billId`, `cycleDueDateMillis`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `savings_goals` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `targetAmount` INTEGER NOT NULL,
                        `currentSavedAmount` INTEGER NOT NULL,
                        `targetDateMillis` INTEGER,
                        `plannedContributionAmount` INTEGER,
                        `plannedCadence` TEXT NOT NULL,
                        `linkedAccountId` INTEGER,
                        `status` TEXT NOT NULL,
                        `notes` TEXT,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_savings_goals_uuid` ON `savings_goals` (`uuid`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_goals_status` ON `savings_goals` (`status`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `goal_contributions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `goalId` INTEGER NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `contributedAtMillis` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `fromAccountId` INTEGER,
                        `toAccountId` INTEGER,
                        `linkedTransactionId` INTEGER,
                        `notes` TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_goal_contributions_uuid` ON `goal_contributions` (`uuid`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_contributions_goalId` ON `goal_contributions` (`goalId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_contributions_contributedAtMillis` ON `goal_contributions` (`contributedAtMillis`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE mutual_fund_holdings ADD COLUMN `productCode` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE mutual_fund_holdings ADD COLUMN `isinCode` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE mutual_fund_holdings ADD COLUMN `externalProviderId` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE mutual_fund_holdings ADD COLUMN `navSource` TEXT NOT NULL DEFAULT 'MANUAL'")
                db.execSQL("ALTER TABLE mutual_fund_holdings ADD COLUMN `valuationDateMillis` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE mutual_fund_holdings ADD COLUMN `lastSyncStatus` TEXT NOT NULL DEFAULT 'MANUAL'")
                db.execSQL("ALTER TABLE mutual_fund_holdings ADD COLUMN `lastSyncMessage` TEXT DEFAULT NULL")
                db.execSQL(
                    """
                    UPDATE mutual_fund_holdings
                    SET valuationDateMillis = lastUpdatedMillis
                    WHERE lastUpdatedMillis > 0
                    """.trimIndent()
                )

                db.execSQL("ALTER TABLE market_price_snapshots ADD COLUMN `valuationDateMillis` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    UPDATE market_price_snapshots
                    SET valuationDateMillis = recordedAtMillis
                    WHERE recordedAtMillis > 0
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_market_price_snapshots_assetType_assetKey_valuationDateMillis` ON `market_price_snapshots` (`assetType`, `assetKey`, `valuationDateMillis`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `what_if_scenarios` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `scenarioType` TEXT NOT NULL,
                        `parametersJson` TEXT NOT NULL,
                        `notes` TEXT,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_what_if_scenarios_uuid` ON `what_if_scenarios` (`uuid`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_what_if_scenarios_updatedAtMillis` ON `what_if_scenarios` (`updatedAtMillis`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stock_holdings ADD COLUMN `exchange` TEXT NOT NULL DEFAULT 'IDX'")
                db.execSQL("ALTER TABLE mutual_fund_holdings ADD COLUMN `currency` TEXT NOT NULL DEFAULT 'IDR'")
                db.execSQL("ALTER TABLE mutual_fund_holdings ADD COLUMN `ojkName` TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN `switchGroupUuid` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN `linkedAssetId` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN `linkedAssetName` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN `settlementStatus` TEXT NOT NULL DEFAULT 'SETTLED'")
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN `estimatedUnitsOrLots` REAL DEFAULT NULL")
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN `estimatedPricePerUnitDecimal` REAL DEFAULT NULL")
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN `navValuationDateMillis` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN `settledAtMillis` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN `reversedAtMillis` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN `reversalOfLedgerId` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN `recordDateMillis` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE investment_transactions ADD COLUMN `eligibleUnitsSnapshot` REAL DEFAULT NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_investment_transactions_switchGroupUuid` ON `investment_transactions` (`switchGroupUuid`)")
            }
        }

        val MIGRATION_7_8 = Migration7To8.MIGRATION_7_8

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `mutual_fund_holdings` ADD COLUMN `providerSource` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `market_price_snapshots` ADD COLUMN `providerSource` TEXT DEFAULT NULL")
            }
        }

        val ALL_MIGRATIONS = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9
        )

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "velora_finance.db"
                ).addMigrations(*ALL_MIGRATIONS)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
