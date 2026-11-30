package com.example.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migration7To8 {
    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Extend accounts with ISO currency code (all existing v7 accounts default to IDR)
            db.execSQL("ALTER TABLE `accounts` ADD COLUMN `currencyCode` TEXT NOT NULL DEFAULT 'IDR'")

            // 2. Extend transactions with multi-currency snapshots, merchant normalization, reconciliation & rules
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `originalCurrency` TEXT NOT NULL DEFAULT 'IDR'")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `originalAmount` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `baseCurrencyAtTx` TEXT NOT NULL DEFAULT 'IDR'")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `fxRateToBaseApplied` REAL DEFAULT 1.0")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `fxRateSourceAtTx` TEXT NOT NULL DEFAULT 'IDENTITY'")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `merchantNormalized` TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `receiptId` INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `splitBillId` INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `isReconciliationAdjustment` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `reconciliationBatchUuid` TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `ruleAppliedId` INTEGER DEFAULT NULL")
            db.execSQL("UPDATE `transactions` SET `originalAmount` = `amount`")

            // 3. Extend investment holdings & ledger with optional broker tag
            db.execSQL("ALTER TABLE `investment_transactions` ADD COLUMN `brokerTag` TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE `stock_holdings` ADD COLUMN `brokerTag` TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE `mutual_fund_holdings` ADD COLUMN `brokerTag` TEXT DEFAULT NULL")

            // 4. Extend bills for Recurring Transactions 2.0
            db.execSQL("ALTER TABLE `bills` ADD COLUMN `scheduleType` TEXT NOT NULL DEFAULT 'EXPENSE'")
            db.execSQL("ALTER TABLE `bills` ADD COLUMN `categoryId` INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE `bills` ADD COLUMN `toAccountId` INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE `bills` ADD COLUMN `autoPostEnabled` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `bills` ADD COLUMN `effectiveFromMillis` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `bills` ADD COLUMN `lastSkippedAtMillis` INTEGER DEFAULT NULL")
            db.execSQL("UPDATE `bills` SET `effectiveFromMillis` = `createdAtMillis`")

            // 5. Extend bill_payments & strictly audit uniqueness before enforcing unique index
            db.execSQL("ALTER TABLE `bill_payments` ADD COLUMN `executionStatus` TEXT NOT NULL DEFAULT 'PAID'")
            db.query(
                """
                SELECT `billId`, `cycleDueDateMillis`, COUNT(*) AS cnt
                FROM `bill_payments`
                GROUP BY `billId`, `cycleDueDateMillis`
                HAVING cnt > 1
                """.trimIndent()
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    throw IllegalStateException(
                        "MIGRATION_7_8 aborted: duplicate bill_payments rows detected for " +
                            "billId=${cursor.getLong(0)}, cycleDueDateMillis=${cursor.getLong(1)}"
                    )
                }
            }
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_bill_payments_billId_cycleDueDateMillis` " +
                    "ON `bill_payments` (`billId`, `cycleDueDateMillis`)"
            )

            // 6. Budgets copy-and-swap (preserves all existing ids/uuids/limits; replaces old 2-col unique index)
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `budgets_v8` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `categoryId` INTEGER NOT NULL,
                    `monthYear` TEXT NOT NULL,
                    `limitAmount` INTEGER NOT NULL,
                    `periodType` TEXT NOT NULL,
                    `periodKey` TEXT NOT NULL,
                    `accountScopeKey` INTEGER NOT NULL,
                    `rolloverEnabled` INTEGER NOT NULL,
                    `carryoverAmount` INTEGER NOT NULL,
                    `alertThresholdsCsv` TEXT NOT NULL,
                    `lastNotifiedThresholdPct` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO `budgets_v8` (
                    `id`, `uuid`, `categoryId`, `monthYear`, `limitAmount`,
                    `periodType`, `periodKey`, `accountScopeKey`,
                    `rolloverEnabled`, `carryoverAmount`, `alertThresholdsCsv`, `lastNotifiedThresholdPct`
                )
                SELECT
                    `id`, `uuid`, `categoryId`, `monthYear`, `limitAmount`,
                    'MONTHLY', `monthYear`, -1,
                    0, 0, '50,75,90,100', 0
                FROM `budgets`
                """.trimIndent()
            )
            db.execSQL("DROP TABLE `budgets`")
            db.execSQL("ALTER TABLE `budgets_v8` RENAME TO `budgets`")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_uuid` ON `budgets` (`uuid`)")
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_categoryId_periodType_periodKey_accountScopeKey` " +
                    "ON `budgets` (`categoryId`, `periodType`, `periodKey`, `accountScopeKey`)"
            )

            // 7. Create all 21 new VELORA 2.0.0 tables & exact Room indices
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `recurring_executions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `billId` INTEGER NOT NULL,
                    `cycleDueDateMillis` INTEGER NOT NULL,
                    `executionStatus` TEXT NOT NULL,
                    `attemptedAtMillis` INTEGER NOT NULL,
                    `linkedTransactionId` INTEGER,
                    `titleSnapshot` TEXT NOT NULL,
                    `amountSnapshot` INTEGER NOT NULL,
                    `accountIdSnapshot` INTEGER,
                    `categoryIdSnapshot` INTEGER,
                    `failureReason` TEXT,
                    `retryCount` INTEGER NOT NULL,
                    `workerRunId` TEXT,
                    `triggerSource` TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_recurring_executions_uuid` ON `recurring_executions` (`uuid`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_executions_billId_cycleDueDateMillis` ON `recurring_executions` (`billId`, `cycleDueDateMillis`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_executions_attemptedAtMillis` ON `recurring_executions` (`attemptedAtMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `recurring_cycle_locks` (
                    `billId` INTEGER NOT NULL,
                    `cycleDueDateMillis` INTEGER NOT NULL,
                    `status` TEXT NOT NULL,
                    `lockedAtMillis` INTEGER NOT NULL,
                    `executionUuid` TEXT NOT NULL,
                    PRIMARY KEY(`billId`, `cycleDueDateMillis`)
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `recurring_occurrence_overrides` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `billId` INTEGER NOT NULL,
                    `cycleDueDateMillis` INTEGER NOT NULL,
                    `overrideTitle` TEXT,
                    `overrideAmount` INTEGER,
                    `overrideAccountId` INTEGER,
                    `overrideToAccountId` INTEGER,
                    `overrideCategoryId` INTEGER,
                    `overrideDueDateMillis` INTEGER,
                    `isSkipped` INTEGER NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_recurring_occurrence_overrides_uuid` ON `recurring_occurrence_overrides` (`uuid`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_recurring_occurrence_overrides_billId_cycleDueDateMillis` ON `recurring_occurrence_overrides` (`billId`, `cycleDueDateMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `transaction_rules` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `priority` INTEGER NOT NULL,
                    `isEnabled` INTEGER NOT NULL,
                    `conditionsJson` TEXT NOT NULL,
                    `actionsJson` TEXT NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_transaction_rules_uuid` ON `transaction_rules` (`uuid`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaction_rules_priority` ON `transaction_rules` (`priority`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `rule_execution_logs` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `ruleId` INTEGER NOT NULL,
                    `ruleNameSnapshot` TEXT NOT NULL,
                    `transactionId` INTEGER,
                    `matchedFieldsJson` TEXT NOT NULL,
                    `appliedActionsJson` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `conflictNote` TEXT,
                    `executedAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_rule_execution_logs_uuid` ON `rule_execution_logs` (`uuid`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_rule_execution_logs_ruleId` ON `rule_execution_logs` (`ruleId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_rule_execution_logs_transactionId` ON `rule_execution_logs` (`transactionId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_rule_execution_logs_executedAtMillis` ON `rule_execution_logs` (`executedAtMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `transaction_splits` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `parentTransactionId` INTEGER NOT NULL,
                    `categoryId` INTEGER,
                    `amount` INTEGER NOT NULL,
                    `percentage` REAL,
                    `notes` TEXT
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_transaction_splits_uuid` ON `transaction_splits` (`uuid`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaction_splits_parentTransactionId` ON `transaction_splits` (`parentTransactionId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaction_splits_categoryId` ON `transaction_splits` (`categoryId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tags` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `colorHex` TEXT NOT NULL,
                    `isTaxDeductible` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_uuid` ON `tags` (`uuid`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_name` ON `tags` (`name`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `transaction_tags` (
                    `transactionId` INTEGER NOT NULL,
                    `tagId` INTEGER NOT NULL,
                    PRIMARY KEY(`transactionId`, `tagId`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaction_tags_tagId` ON `transaction_tags` (`tagId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `merchant_rules` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `matchPattern` TEXT NOT NULL,
                    `normalizedMerchant` TEXT NOT NULL,
                    `defaultCategoryId` INTEGER,
                    `defaultTagIdsCsv` TEXT NOT NULL,
                    `priority` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_merchant_rules_uuid` ON `merchant_rules` (`uuid`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_merchant_rules_priority` ON `merchant_rules` (`priority`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `receipt_records` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `merchantRaw` TEXT NOT NULL,
                    `merchantNormalized` TEXT,
                    `receiptDateMillis` INTEGER NOT NULL,
                    `subtotal` INTEGER NOT NULL,
                    `taxAmount` INTEGER NOT NULL,
                    `serviceCharge` INTEGER NOT NULL,
                    `totalAmount` INTEGER NOT NULL,
                    `currencyCode` TEXT NOT NULL,
                    `lineItemsJson` TEXT NOT NULL,
                    `ocrRawText` TEXT NOT NULL,
                    `confidenceScore` REAL NOT NULL,
                    `imageUriString` TEXT,
                    `createdAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_receipt_records_uuid` ON `receipt_records` (`uuid`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_receipt_records_receiptDateMillis` ON `receipt_records` (`receiptDateMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `split_bills` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `linkedTransactionId` INTEGER,
                    `totalAmount` INTEGER NOT NULL,
                    `ownShareAmount` INTEGER NOT NULL,
                    `currencyCode` TEXT NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL,
                    `isFullySettled` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_split_bills_uuid` ON `split_bills` (`uuid`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_split_bills_linkedTransactionId` ON `split_bills` (`linkedTransactionId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `split_participants` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `splitBillId` INTEGER NOT NULL,
                    `participantName` TEXT NOT NULL,
                    `shareAmount` INTEGER NOT NULL,
                    `isSettled` INTEGER NOT NULL,
                    `settledAmount` INTEGER NOT NULL,
                    `settledAtMillis` INTEGER,
                    `settlementTransactionId` INTEGER
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_split_participants_uuid` ON `split_participants` (`uuid`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_split_participants_splitBillId` ON `split_participants` (`splitBillId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `debt_profiles` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `accountId` INTEGER NOT NULL,
                    `debtKind` TEXT NOT NULL,
                    `lenderName` TEXT NOT NULL,
                    `originalPrincipal` INTEGER NOT NULL,
                    `outstandingPrincipal` INTEGER NOT NULL,
                    `interestRateApr` REAL NOT NULL,
                    `totalAccruedInterest` INTEGER NOT NULL,
                    `totalFeesCharged` INTEGER NOT NULL,
                    `creditLimit` INTEGER NOT NULL,
                    `minimumPayment` INTEGER NOT NULL,
                    `statementDay` INTEGER NOT NULL,
                    `dueDay` INTEGER NOT NULL,
                    `totalInstallmentsCount` INTEGER NOT NULL,
                    `remainingInstallmentsCount` INTEGER NOT NULL,
                    `debtStatus` TEXT NOT NULL,
                    `nextDueDateMillis` INTEGER,
                    `notes` TEXT,
                    `lastSyncedAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_debt_profiles_uuid` ON `debt_profiles` (`uuid`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_debt_profiles_accountId` ON `debt_profiles` (`accountId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `debt_installments` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `debtProfileId` INTEGER NOT NULL,
                    `installmentNumber` INTEGER NOT NULL,
                    `dueDateMillis` INTEGER NOT NULL,
                    `principalDue` INTEGER NOT NULL,
                    `interestDue` INTEGER NOT NULL,
                    `feeDue` INTEGER NOT NULL,
                    `totalDue` INTEGER NOT NULL,
                    `paidAmount` INTEGER NOT NULL,
                    `installmentStatus` TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_debt_installments_uuid` ON `debt_installments` (`uuid`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_installments_debtProfileId` ON `debt_installments` (`debtProfileId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_installments_dueDateMillis` ON `debt_installments` (`dueDateMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `debt_payments` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `debtProfileId` INTEGER NOT NULL,
                    `installmentId` INTEGER,
                    `linkedTransactionId` INTEGER,
                    `principalPaid` INTEGER NOT NULL,
                    `interestPaid` INTEGER NOT NULL,
                    `feePaid` INTEGER NOT NULL,
                    `totalPaid` INTEGER NOT NULL,
                    `paidAtMillis` INTEGER NOT NULL,
                    `notes` TEXT
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_debt_payments_uuid` ON `debt_payments` (`uuid`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_payments_debtProfileId` ON `debt_payments` (`debtProfileId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_payments_linkedTransactionId` ON `debt_payments` (`linkedTransactionId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_payments_paidAtMillis` ON `debt_payments` (`paidAtMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `goal_milestones` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `goalId` INTEGER NOT NULL,
                    `title` TEXT NOT NULL,
                    `targetAmount` INTEGER NOT NULL,
                    `isReached` INTEGER NOT NULL,
                    `reachedAtMillis` INTEGER
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_goal_milestones_uuid` ON `goal_milestones` (`uuid`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_milestones_goalId` ON `goal_milestones` (`goalId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `target_allocations` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `assetClassKey` TEXT NOT NULL,
                    `targetPercent` REAL NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_target_allocations_uuid` ON `target_allocations` (`uuid`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_target_allocations_assetClassKey` ON `target_allocations` (`assetClassKey`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `corporate_actions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `assetType` TEXT NOT NULL,
                    `assetId` INTEGER,
                    `assetKey` TEXT NOT NULL,
                    `actionType` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `cumDateMillis` INTEGER,
                    `exDateMillis` INTEGER,
                    `recordDateMillis` INTEGER,
                    `paymentDateMillis` INTEGER NOT NULL,
                    `valueOrRatio` REAL NOT NULL,
                    `currencyCode` TEXT NOT NULL,
                    `notes` TEXT
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_corporate_actions_uuid` ON `corporate_actions` (`uuid`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_corporate_actions_assetKey` ON `corporate_actions` (`assetKey`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_corporate_actions_exDateMillis` ON `corporate_actions` (`exDateMillis`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_corporate_actions_paymentDateMillis` ON `corporate_actions` (`paymentDateMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `investment_journal_entries` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `assetType` TEXT NOT NULL,
                    `assetId` INTEGER,
                    `assetKey` TEXT NOT NULL,
                    `linkedLedgerId` INTEGER,
                    `thesis` TEXT NOT NULL,
                    `convictionScore` INTEGER NOT NULL,
                    `emotionTag` TEXT NOT NULL,
                    `catalyst` TEXT NOT NULL,
                    `targetPriceOrNav` REAL,
                    `exitPlan` TEXT NOT NULL,
                    `outcomeLesson` TEXT NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_investment_journal_entries_uuid` ON `investment_journal_entries` (`uuid`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_investment_journal_entries_assetKey` ON `investment_journal_entries` (`assetKey`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_investment_journal_entries_createdAtMillis` ON `investment_journal_entries` (`createdAtMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `fx_rates` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `sourceCurrency` TEXT NOT NULL,
                    `targetCurrency` TEXT NOT NULL,
                    `rate` REAL NOT NULL,
                    `effectiveAtMillis` INTEGER NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL,
                    `rateSource` TEXT NOT NULL,
                    `isVerified` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_fx_rates_uuid` ON `fx_rates` (`uuid`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_fx_rates_sourceCurrency_targetCurrency_effectiveAtMillis` ON `fx_rates` (`sourceCurrency`, `targetCurrency`, `effectiveAtMillis`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_fx_rates_sourceCurrency_targetCurrency_updatedAtMillis` ON `fx_rates` (`sourceCurrency`, `targetCurrency`, `updatedAtMillis`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `security_events` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `uuid` TEXT NOT NULL,
                    `eventType` TEXT NOT NULL,
                    `detail` TEXT NOT NULL,
                    `timestampMillis` INTEGER NOT NULL,
                    `isSuccess` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_security_events_uuid` ON `security_events` (`uuid`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_security_events_timestampMillis` ON `security_events` (`timestampMillis`)")

            // 8. Non-destructive backfill of legacy bill_payments into recurring_executions & recurring_cycle_locks
            db.execSQL(
                """
                INSERT OR IGNORE INTO `recurring_executions` (
                    `uuid`, `billId`, `cycleDueDateMillis`, `executionStatus`, `attemptedAtMillis`,
                    `linkedTransactionId`, `titleSnapshot`, `amountSnapshot`, `accountIdSnapshot`,
                    `categoryIdSnapshot`, `failureReason`, `retryCount`, `workerRunId`, `triggerSource`
                )
                SELECT
                    bp.`uuid`,
                    bp.`billId`,
                    bp.`cycleDueDateMillis`,
                    'SUCCESS',
                    bp.`paidAtMillis`,
                    bp.`linkedTransactionId`,
                    COALESCE(b.`name`, 'Recurring Bill'),
                    bp.`paidAmount`,
                    COALESCE(bp.`accountId`, b.`linkedAccountId`),
                    b.`categoryId`,
                    NULL,
                    0,
                    'MIGRATION_7_8',
                    'LEGACY'
                FROM `bill_payments` bp
                LEFT JOIN `bills` b ON b.`id` = bp.`billId`
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO `recurring_cycle_locks` (
                    `billId`, `cycleDueDateMillis`, `status`, `lockedAtMillis`, `executionUuid`
                )
                SELECT
                    bp.`billId`,
                    bp.`cycleDueDateMillis`,
                    'SUCCESS',
                    bp.`paidAtMillis`,
                    bp.`uuid`
                FROM `bill_payments` bp
                """.trimIndent()
            )
        }
    }
}
