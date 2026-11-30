package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import com.example.MainAppContent
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.InvestmentLogoStorage
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.BillCategory
import com.example.data.model.BillRecurrence
import com.example.data.model.BudgetEntity
import com.example.data.model.BudgetPeriodType
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.DebtKind
import com.example.data.model.FxRateEntity
import com.example.data.model.FxRateSource
import com.example.data.model.RecurringExecutionStatus
import com.example.data.model.RecurringScheduleType
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.repository.RecurringExecutionOutcome
import com.example.data.repository.VeloraRepository
import com.example.data.repository.VeloraV2Repository
import com.example.domain.BudgetEngine2
import com.example.domain.DebtAndPayoffEngine
import com.example.domain.DebtOverviewItem
import com.example.domain.FxCurrencyEngine
import com.example.domain.MonthlyReportEngine
import com.example.domain.PayoffStrategy
import com.example.domain.ReceiptOcrParser
import com.example.domain.SafeToSpendEngine
import com.example.domain.SpendingInsightsEngine2
import com.example.domain.SplitAllocationInput
import com.example.domain.SplitTransactionEngine
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.VeloraEnStrings
import com.example.ui.screens.WealthHubScreen
import com.example.ui.theme.VeloraTheme
import com.example.ui.viewmodel.VeloraViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VeloraV200UpgradeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: VeloraRepository
    private lateinit var v2Repo: VeloraV2Repository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = VeloraRepository(db, InvestmentLogoStorage(context))
        v2Repo = VeloraV2Repository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun createV7DatabaseCallback(insertDuplicateBillPayments: Boolean): SupportSQLiteOpenHelper.Callback {
        return object : SupportSQLiteOpenHelper.Callback(7) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `accounts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `initialBalance` INTEGER NOT NULL, `currentBalance` INTEGER NOT NULL, `colorHex` TEXT NOT NULL, `accountNumber` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_accounts_uuid` ON `accounts` (`uuid`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `title` TEXT NOT NULL, `amount` INTEGER NOT NULL, `dateMillis` INTEGER NOT NULL, `type` TEXT NOT NULL, `accountId` INTEGER NOT NULL, `toAccountId` INTEGER, `categoryId` INTEGER, `notes` TEXT, `linkedInvestmentTxId` INTEGER)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_transactions_uuid` ON `transactions` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_toAccountId` ON `transactions` (`toAccountId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions` (`categoryId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_dateMillis` ON `transactions` (`dateMillis`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `investment_transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `assetType` TEXT NOT NULL, `assetId` INTEGER NOT NULL, `tickerOrName` TEXT NOT NULL, `actionType` TEXT NOT NULL, `unitsOrLots` REAL NOT NULL, `pricePerUnit` INTEGER NOT NULL, `grossAmount` INTEGER NOT NULL, `feeAmount` INTEGER NOT NULL, `costBasisDeducted` INTEGER, `realizedProfitLoss` INTEGER, `dateMillis` INTEGER NOT NULL, `sourceAccountId` INTEGER NOT NULL, `notes` TEXT, `pricePerUnitDecimal` REAL NOT NULL, `grossAmountDecimal` REAL NOT NULL, `dividendPerShareDecimal` REAL NOT NULL, `eligibleShares` INTEGER NOT NULL, `switchGroupUuid` TEXT DEFAULT NULL, `linkedAssetId` INTEGER DEFAULT NULL, `linkedAssetName` TEXT DEFAULT NULL, `settlementStatus` TEXT NOT NULL DEFAULT 'SETTLED', `estimatedUnitsOrLots` REAL DEFAULT NULL, `estimatedPricePerUnitDecimal` REAL DEFAULT NULL, `navValuationDateMillis` INTEGER DEFAULT NULL, `settledAtMillis` INTEGER DEFAULT NULL, `reversedAtMillis` INTEGER DEFAULT NULL, `reversalOfLedgerId` INTEGER DEFAULT NULL, `recordDateMillis` INTEGER DEFAULT NULL, `eligibleUnitsSnapshot` REAL DEFAULT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_investment_transactions_uuid` ON `investment_transactions` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_investment_transactions_assetId` ON `investment_transactions` (`assetId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_investment_transactions_dateMillis` ON `investment_transactions` (`dateMillis`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_investment_transactions_switchGroupUuid` ON `investment_transactions` (`switchGroupUuid`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `stock_holdings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `ticker` TEXT NOT NULL, `companyName` TEXT NOT NULL, `totalLots` INTEGER NOT NULL, `totalCostBasis` INTEGER NOT NULL, `avgPricePerShare` INTEGER NOT NULL, `currentMarketPrice` INTEGER NOT NULL, `lastUpdatedMillis` INTEGER NOT NULL, `realizedPnlTotal` INTEGER NOT NULL, `totalDividendsReceived` INTEGER NOT NULL, `logoFileName` TEXT, `exchange` TEXT NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_holdings_uuid` ON `stock_holdings` (`uuid`)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_holdings_ticker` ON `stock_holdings` (`ticker`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mutual_fund_holdings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `fundName` TEXT NOT NULL, `fundManager` TEXT NOT NULL, `fundType` TEXT NOT NULL, `totalUnits` REAL NOT NULL, `totalCostBasis` INTEGER NOT NULL, `avgNav` REAL NOT NULL, `currentNav` REAL NOT NULL, `lastUpdatedMillis` INTEGER NOT NULL, `realizedPnlTotal` INTEGER NOT NULL, `totalDistributionsReinvested` REAL NOT NULL, `totalReinvestedUnits` REAL NOT NULL, `logoFileName` TEXT, `productCode` TEXT, `isinCode` TEXT, `externalProviderId` TEXT, `navSource` TEXT NOT NULL, `valuationDateMillis` INTEGER NOT NULL, `lastSyncStatus` TEXT NOT NULL, `lastSyncMessage` TEXT, `currency` TEXT NOT NULL, `ojkName` TEXT)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_mutual_fund_holdings_uuid` ON `mutual_fund_holdings` (`uuid`)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_mutual_fund_holdings_fundName` ON `mutual_fund_holdings` (`fundName`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `market_price_snapshots` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `assetType` TEXT NOT NULL, `assetKey` TEXT NOT NULL, `priceOrNav` REAL NOT NULL, `recordedAtMillis` INTEGER NOT NULL, `source` TEXT NOT NULL, `valuationDateMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_market_price_snapshots_uuid` ON `market_price_snapshots` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_market_price_snapshots_assetType_assetKey_recordedAtMillis` ON `market_price_snapshots` (`assetType`, `assetKey`, `recordedAtMillis`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_market_price_snapshots_assetType_assetKey_valuationDateMillis` ON `market_price_snapshots` (`assetType`, `assetKey`, `valuationDateMillis`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `group` TEXT NOT NULL, `iconName` TEXT NOT NULL, `colorHex` TEXT NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_uuid` ON `categories` (`uuid`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `budgets` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `categoryId` INTEGER NOT NULL, `monthYear` TEXT NOT NULL, `limitAmount` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_uuid` ON `budgets` (`uuid`)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_categoryId_monthYear` ON `budgets` (`categoryId`, `monthYear`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `bills` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, `amount` INTEGER NOT NULL, `dueDateMillis` INTEGER NOT NULL, `recurrence` TEXT NOT NULL, `customIntervalDays` INTEGER NOT NULL, `linkedAccountId` INTEGER, `reminderDaysBefore` INTEGER NOT NULL, `status` TEXT NOT NULL, `notes` TEXT, `lastPaidAtMillis` INTEGER, `createdAtMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_bills_uuid` ON `bills` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_bills_dueDateMillis` ON `bills` (`dueDateMillis`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_bills_status` ON `bills` (`status`)""")
                if (insertDuplicateBillPayments) {
                    db.execSQL("""CREATE TABLE IF NOT EXISTS `bill_payments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `billId` INTEGER NOT NULL, `paidAmount` INTEGER NOT NULL, `paidAtMillis` INTEGER NOT NULL, `cycleDueDateMillis` INTEGER NOT NULL, `accountId` INTEGER, `linkedTransactionId` INTEGER, `notes` TEXT)""")
                    db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_bill_payments_uuid` ON `bill_payments` (`uuid`)""")
                    db.execSQL("""CREATE INDEX IF NOT EXISTS `index_bill_payments_billId` ON `bill_payments` (`billId`)""")
                } else {
                    db.execSQL("""CREATE TABLE IF NOT EXISTS `bill_payments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `billId` INTEGER NOT NULL, `paidAmount` INTEGER NOT NULL, `paidAtMillis` INTEGER NOT NULL, `cycleDueDateMillis` INTEGER NOT NULL, `accountId` INTEGER, `linkedTransactionId` INTEGER, `notes` TEXT)""")
                    db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_bill_payments_uuid` ON `bill_payments` (`uuid`)""")
                    db.execSQL("""CREATE INDEX IF NOT EXISTS `index_bill_payments_billId` ON `bill_payments` (`billId`)""")
                    db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_bill_payments_billId_cycleDueDateMillis` ON `bill_payments` (`billId`, `cycleDueDateMillis`)""")
                }
                db.execSQL("""CREATE TABLE IF NOT EXISTS `savings_goals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `targetAmount` INTEGER NOT NULL, `currentSavedAmount` INTEGER NOT NULL, `targetDateMillis` INTEGER, `plannedContributionAmount` INTEGER, `plannedCadence` TEXT NOT NULL, `linkedAccountId` INTEGER, `status` TEXT NOT NULL, `notes` TEXT, `createdAtMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_savings_goals_uuid` ON `savings_goals` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_savings_goals_status` ON `savings_goals` (`status`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `goal_contributions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `goalId` INTEGER NOT NULL, `amount` INTEGER NOT NULL, `contributedAtMillis` INTEGER NOT NULL, `type` TEXT NOT NULL, `fromAccountId` INTEGER, `toAccountId` INTEGER, `linkedTransactionId` INTEGER, `notes` TEXT)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_goal_contributions_uuid` ON `goal_contributions` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_goal_contributions_goalId` ON `goal_contributions` (`goalId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_goal_contributions_contributedAtMillis` ON `goal_contributions` (`contributedAtMillis`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `what_if_scenarios` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `scenarioType` TEXT NOT NULL, `parametersJson` TEXT NOT NULL, `notes` TEXT, `createdAtMillis` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_what_if_scenarios_uuid` ON `what_if_scenarios` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_what_if_scenarios_updatedAtMillis` ON `what_if_scenarios` (`updatedAtMillis`)""")

                db.execSQL("""INSERT INTO `accounts` VALUES (10, 'acc-v7-10', 'BCA Prioritas', 'BANK', 50000000, 48000000, '#0060AF', '1234', 0, 0)""")
                db.execSQL("""INSERT INTO `categories` VALUES (5, 'cat-v7-5', 'Makanan & Minuman', 'NEEDS', 'restaurant', '#F59E0B')""")
                db.execSQL("""INSERT INTO `transactions` VALUES (77, 'tx-v7-77', 'Sate Khas', 2000000, 1750000000000, 'EXPENSE', 10, NULL, 5, 'Lunch', NULL)""")
                db.execSQL("""INSERT INTO `budgets` VALUES (3, 'bud-v7-3', 5, '2026-06', 4500000)""")
                db.execSQL("""INSERT INTO `bills` VALUES (12, 'bill-v7-12', 'Fiber Internet', 'INTERNET', 450000, 1752000000000, 'MONTHLY', 30, 10, 3, 'ACTIVE', NULL, 1749500000000, 1740000000000)""")
                db.execSQL("""INSERT INTO `bill_payments` VALUES (1, 'bp-v7-1', 12, 450000, 1749500000000, 1749500000000, 10, 77, 'Paid on time')""")
                if (insertDuplicateBillPayments) {
                    db.execSQL("""INSERT INTO `bill_payments` VALUES (2, 'bp-v7-dup', 12, 450000, 1749500001000, 1749500000000, 10, 77, 'Duplicate cycle row')""")
                }
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }
    }

    @Test
    fun roomMigration7To8_preservesAllExistingDataAndUpgradesBudgetsAndBackfillsExecutions() {
        val dbName = "velora_v7_v8_clean.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(createV7DatabaseCallback(insertDuplicateBillPayments = false))
                .build()
        )
        helper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        runBlocking {
            val acc = migratedDb.accountDao().getAccountById(10L)
            assertNotNull(acc)
            assertEquals("BCA Prioritas", acc!!.name)
            assertEquals("IDR", acc.currencyCode)
            assertEquals(48_000_000L, acc.currentBalance)

            val tx = migratedDb.transactionDao().getTransactionById(77L)
            assertNotNull(tx)
            assertEquals(2_000_000L, tx!!.amount)
            assertEquals(2_000_000L, tx.originalAmount)
            assertEquals("IDR", tx.originalCurrency)

            val budgets = migratedDb.budgetDao().getAllBudgetsSync()
            assertEquals(1, budgets.size)
            assertEquals(3L, budgets.single().id)
            assertEquals(4_500_000L, budgets.single().limitAmount)
            assertEquals(BudgetPeriodType.MONTHLY, budgets.single().periodType)
            assertEquals("2026-06", budgets.single().periodKey)
            assertEquals(-1L, budgets.single().accountScopeKey)

            // Legacy bill_payments backfilled into recurring_executions + lock
            val execs = migratedDb.recurringExecutionDao().getExecutionsForBillSync(12L)
            assertEquals(1, execs.size)
            assertEquals(RecurringExecutionStatus.SUCCESS, execs.single().executionStatus)
            assertEquals("Fiber Internet", execs.single().titleSnapshot)
            assertNotNull(migratedDb.recurringCycleLockDao().getLock(12L, 1749500000000L))
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun roomMigration7To8_duplicateBillPaymentsAbortsNonDestructively() {
        val dbName = "velora_v7_v8_dup_abort.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(createV7DatabaseCallback(insertDuplicateBillPayments = true))
                .build()
        )
        helper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        val result = runCatching {
            migratedDb.openHelper.writableDatabase
        }
        assertTrue("Duplicate bill_payments must abort migration strictly", result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("duplicate bill_payments") == true)

        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun recurring2_atomicTwoTransactionLock_successFailureRollbackRetryAndConcurrentLock() = runBlocking {
        val accId = repository.createAccount("Mandiri Tabungan", AccountType.BANK, 10_000_000L, "#003D79")
        val cycleDue = 1_750_000_000_000L
        val billId = v2Repo.createRecurringSchedule(
            name = "Cloud Workspace",
            scheduleType = RecurringScheduleType.EXPENSE,
            category = BillCategory.SUBSCRIPTION,
            categoryId = null,
            amount = 250_000L,
            dueDateMillis = cycleDue,
            recurrence = BillRecurrence.MONTHLY,
            customIntervalDays = 30,
            linkedAccountId = accId,
            toAccountId = null,
            autoPostEnabled = true,
            reminderDaysBefore = 3,
            notes = "Monthly invoice"
        )

        // 1. Mid-transaction fault rolls back Tx1 (releases cycle lock, 0 transactions created)
        //    and persists FAILED execution in Tx2 with retryCount = 1.
        val failOutcome = v2Repo.executeRecurringCycleAtomically(
            billId = billId,
            attemptedAtMillis = cycleDue + 10_000L,
            workerRunId = "worker-run-1",
            triggerSource = "WORKER",
            overrideFailureSimulationForTest = { error("Injected disk constraint fault") }
        )
        assertTrue(failOutcome is RecurringExecutionOutcome.Failed)
        assertEquals(0, db.transactionDao().getAllTransactionsSync().size)
        assertEquals(10_000_000L, db.accountDao().getAccountById(accId)!!.currentBalance)
        assertNull(db.recurringCycleLockDao().getLock(billId, cycleDue))

        val execsAfterFail = db.recurringExecutionDao().getExecutionsForBillSync(billId)
        assertEquals(1, execsAfterFail.size)
        assertEquals(RecurringExecutionStatus.FAILED, execsAfterFail.single().executionStatus)
        assertEquals(1, execsAfterFail.single().retryCount)
        assertTrue(execsAfterFail.single().failureReason!!.contains("Injected disk constraint fault"))

        // 2. Safe retry without creating duplicates
        val successOutcome = v2Repo.executeRecurringCycleAtomically(
            billId = billId,
            attemptedAtMillis = cycleDue + 20_000L,
            workerRunId = "worker-run-2",
            triggerSource = "RETRY"
        )
        assertTrue(successOutcome is RecurringExecutionOutcome.Success)
        assertEquals(1, db.transactionDao().getAllTransactionsSync().size)
        assertEquals(9_750_000L, db.accountDao().getAccountById(accId)!!.currentBalance)
        assertNotNull(db.recurringCycleLockDao().getLock(billId, cycleDue))

        // 3. Rewind bill dueDate back to locked cycle to simulate concurrent second worker -> AlreadyLocked
        val bill = db.billDao().getBillById(billId)!!
        db.billDao().update(bill.copy(dueDateMillis = cycleDue))
        val dupOutcome = v2Repo.executeRecurringCycleAtomically(
            billId = billId,
            attemptedAtMillis = cycleDue + 30_000L,
            workerRunId = "worker-run-3",
            triggerSource = "WORKER"
        )
        assertTrue(dupOutcome is RecurringExecutionOutcome.AlreadyLocked)
        assertEquals(1, db.transactionDao().getAllTransactionsSync().size)
    }

    @Test
    fun recurring2_editNextOccurrenceVsFutureTemplate_preservesExecutionHistory() = runBlocking {
        val accId = repository.createAccount("BCA", AccountType.BANK, 15_000_000L, "#0060AF")
        val firstDue = 1_750_000_000_000L
        val billId = v2Repo.createRecurringSchedule(
            name = "Gym Membership",
            scheduleType = RecurringScheduleType.EXPENSE,
            category = BillCategory.SUBSCRIPTION,
            categoryId = null,
            amount = 500_000L,
            dueDateMillis = firstDue,
            recurrence = BillRecurrence.MONTHLY,
            customIntervalDays = 30,
            linkedAccountId = accId,
            toAccountId = null,
            autoPostEnabled = true,
            reminderDaysBefore = 2,
            notes = null
        )

        // Execute Cycle 1 (history amount = 500,000)
        assertTrue(v2Repo.executeRecurringCycleAtomically(billId, firstDue) is RecurringExecutionOutcome.Success)

        // Override ONLY next occurrence to 650,000 without mutating future template or Cycle 1 history
        v2Repo.saveNextOccurrenceOverride(
            billId = billId,
            overrideTitle = "Gym + PT Promo",
            overrideAmount = 650_000L,
            overrideAccountId = null,
            overrideToAccountId = null,
            overrideCategoryId = null,
            overrideDueDateMillis = null
        )
        val cycle2Outcome = v2Repo.executeRecurringCycleAtomically(billId, firstDue + 86_400_000L)
        assertTrue(cycle2Outcome is RecurringExecutionOutcome.Success)

        // Update future template for Cycle 3+
        v2Repo.saveFutureTemplateEdit(
            billId = billId,
            newName = "Gym Platinum",
            newAmount = 750_000L,
            newDueDateMillis = db.billDao().getBillById(billId)!!.dueDateMillis,
            newRecurrence = BillRecurrence.MONTHLY,
            newCustomDays = 30,
            newScheduleType = RecurringScheduleType.EXPENSE,
            newCategoryId = null,
            newAccountId = accId,
            newToAccountId = null,
            newAutoPostEnabled = true,
            newReminderDays = 3,
            newNotes = "Upgraded tier"
        )

        val history = db.recurringExecutionDao().getExecutionsForBillSync(billId).sortedBy { it.attemptedAtMillis }
        assertEquals(2, history.size)
        assertEquals(500_000L, history[0].amountSnapshot)
        assertEquals("Gym Membership", history[0].titleSnapshot)
        assertEquals(650_000L, history[1].amountSnapshot)
        assertEquals("Gym + PT Promo", history[1].titleSnapshot)
        assertEquals(750_000L, db.billDao().getBillById(billId)!!.amount)
    }

    @Test
    fun multiCurrency_noFabricatedRatesAndMissingPairFlagsIncomplete() {
        val idrAccount = AccountEntity(id = 1L, name = "BCA", type = AccountType.BANK, currentBalance = 16_000_000L, currencyCode = "IDR")
        val usdAccount = AccountEntity(id = 2L, name = "Wise USD", type = AccountType.BANK, currentBalance = 1_000L, currencyCode = "USD")

        // Identity resolves to 1.0, missing pair returns null (zero fabricated rates)
        val same = FxCurrencyEngine.resolveRate("IDR", "IDR", emptyList())
        assertNotNull(same)
        assertEquals(1.0, same!!.first, 0.0001)
        assertEquals(FxRateSource.IDENTITY, same.second)
        assertNull(FxCurrencyEngine.resolveRate("USD", "IDR", emptyList()))

        // Incomplete summary when USD->IDR rate missing
        val incompleteSummary = FxCurrencyEngine.summarizeNetWorthInBase(
            baseCurrency = "IDR",
            accounts = listOf(idrAccount, usdAccount),
            stocks = emptyList(),
            funds = emptyList(),
            fxRates = emptyList()
        )
        assertTrue(incompleteSummary.hasIncompleteConversion)
        assertTrue(("USD" to "IDR") in incompleteSummary.missingPairs)
        assertEquals(16_000_000L, incompleteSummary.convertedNetWorth)
        assertEquals(1_000L, incompleteSummary.accountBreakdown.first { it.account.id == 2L }.nativeAmount)

        // Manual rate resolves completely & leaves native balance unchanged
        val manualRate = FxRateEntity(
            sourceCurrency = "USD",
            targetCurrency = "IDR",
            rate = 16_200.0,
            effectiveAtMillis = 1_700_000_000_000L,
            updatedAtMillis = 1_700_000_000_000L,
            rateSource = FxRateSource.MANUAL
        )
        val fullSummary = FxCurrencyEngine.summarizeNetWorthInBase(
            baseCurrency = "IDR",
            accounts = listOf(idrAccount, usdAccount),
            stocks = emptyList(),
            funds = emptyList(),
            fxRates = listOf(manualRate)
        )
        assertFalse(fullSummary.hasIncompleteConversion)
        assertEquals(32_200_000L, fullSummary.convertedNetWorth)
    }

    @Test
    fun splitTransactions_rejectsMismatchAndAvoidsDoubleCounting() = runBlocking {
        val accId = repository.createAccount("Gopay", AccountType.EWALLET, 1_000_000L, "#00AED6")
        val badResult = SplitTransactionEngine.buildSplitsByAmounts(
            parentTransactionId = 0L,
            parentAmount = 300_000L,
            inputs = listOf(
                SplitAllocationInput(categoryId = 1L, amount = 100_000L),
                SplitAllocationInput(categoryId = 2L, amount = 150_000L)
            )
        )
        assertFalse(badResult.isValid)
        assertEquals(50_000L, badResult.remainingDelta)

        val txId = v2Repo.saveExpenseWithSplits(
            title = "Supermarket Run",
            totalAmount = 300_000L,
            dateMillis = 1_750_000_000_000L,
            accountId = accId,
            notes = "Groceries + Household",
            splitInputs = listOf(
                SplitAllocationInput(categoryId = 10L, percentage = 60.0),
                SplitAllocationInput(categoryId = 20L, percentage = 40.0)
            ),
            byPercentages = true
        )
        assertEquals(700_000L, db.accountDao().getAccountById(accId)!!.currentBalance)
        val allTx = db.transactionDao().getAllTransactionsSync()
        val allSplits = db.transactionSplitDao().getSplitsForTransactionSync(txId)
        assertEquals(2, allSplits.size)

        val byCat = SplitTransactionEngine.attributeExpensesByCategory(allTx, allSplits)
        assertEquals(180_000L, byCat[10L])
        assertEquals(120_000L, byCat[20L])
        assertEquals(300_000L, byCat.values.sum())
    }

    @Test
    fun debtTracker_recordsPaymentWithoutDoubleCountingExpenseAndPayoffComparison() = runBlocking {
        val bankId = repository.createAccount("BCA", AccountType.BANK, 25_000_000L, "#0060AF")
        val profileId = v2Repo.createOrUpdateDebtWithSchedule(
            lenderName = "Shopee PayLater",
            debtKind = DebtKind.PAYLATER,
            originalPrincipal = 3_000_000L,
            interestRateApr = 0.0,
            totalFees = 0L,
            totalInstallmentsCount = 3,
            minimumPayment = 1_000_000L,
            firstDueDateMillis = 1_750_000_000_000L
        )
        val profile = db.debtProfileDao().getById(profileId)!!
        assertEquals(3_000_000L, db.accountDao().getAccountById(profile.accountId)!!.currentBalance)

        // Pay 1,000,000 principal -> creates DEBT_PAYMENT (never EXPENSE), reducing liability to 2,000,000
        v2Repo.recordDebtPaymentDetailed(
            debtProfileId = profileId,
            payFromLiquidAccountId = bankId,
            principalPaid = 1_000_000L,
            interestPaid = 0L,
            feePaid = 0L,
            paidAtMillis = 1_750_000_000_000L
        )

        val updatedProfile = db.debtProfileDao().getById(profileId)!!
        val updatedLiabAcc = db.accountDao().getAccountById(profile.accountId)!!
        assertEquals(2_000_000L, updatedLiabAcc.currentBalance)
        assertEquals(2_000_000L, updatedProfile.outstandingPrincipal)
        assertEquals(2, updatedProfile.remainingInstallmentsCount)

        // Operating EXPENSE sum must remain 0 (no double counting!)
        val expenseTotal = db.transactionDao().getAllTransactionsSync()
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        assertEquals(0L, expenseTotal)

        // Avalanche vs Snowball comparison on two debts
        val dLowAprSmallBal = DebtOverviewItem(
            profile = updatedProfile.copy(id = 1L, lenderName = "ZeroAPR", interestRateApr = 0.0, minimumPayment = 200_000L),
            account = null,
            remainingBalance = 1_000_000L,
            totalInstallments = 5,
            remainingInstallments = 5,
            overdueInstallmentsCount = 0,
            nextInstallment = null,
            paymentHistory = emptyList(),
            effectiveStatus = com.example.data.model.DebtStatus.ACTIVE
        )
        val dHighAprLargerBal = DebtOverviewItem(
            profile = updatedProfile.copy(id = 2L, lenderName = "HighAPR Card", interestRateApr = 36.0, minimumPayment = 300_000L),
            account = null,
            remainingBalance = 5_000_000L,
            totalInstallments = 12,
            remainingInstallments = 12,
            overdueInstallmentsCount = 0,
            nextInstallment = null,
            paymentHistory = emptyList(),
            effectiveStatus = com.example.data.model.DebtStatus.ACTIVE
        )
        val snowball = DebtAndPayoffEngine.simulatePayoff(PayoffStrategy.SNOWBALL, listOf(dLowAprSmallBal, dHighAprLargerBal), extraMonthlyPayment = 500_000L)
        val avalanche = DebtAndPayoffEngine.simulatePayoff(PayoffStrategy.AVALANCHE, listOf(dLowAprSmallBal, dHighAprLargerBal), extraMonthlyPayment = 500_000L)
        assertEquals(listOf("ZeroAPR", "HighAPR Card"), snowball.orderOfPayoffNames)
        assertEquals(listOf("HighAPR Card", "ZeroAPR"), avalanche.orderOfPayoffNames)
        assertTrue(avalanche.totalInterestPaid <= snowball.totalInterestPaid)
    }

    @Test
    fun receiptOcrParser_extractsDraftUnpersistedAndFlagsTaxMismatch() = runBlocking {
        val rawReceipt = """
            KOPI KENANGAN QRIS
            15/06/2026
            Kopi Susu Mantan 24000
            Roti Coklat 18000
            SUBTOTAL 42000
            PB1 10% 4200
            GRAND TOTAL 52000
        """.trimIndent()

        val draft = ReceiptOcrParser.parseRawReceiptText(rawReceipt)
        assertEquals(2, draft.lineItems.size)
        assertEquals(42_000L, draft.subtotal)
        assertEquals(4_200L, draft.taxAmount)
        assertEquals(52_000L, draft.totalAmount)
        assertTrue("Expected subtotal+tax != total to flag mismatch", draft.hasSubtotalTaxMismatch)

        // Parsing must NOT auto-persist before user confirmation!
        assertEquals(0, db.receiptRecordDao().getAllReceiptsSync().size)
        assertEquals(0, db.transactionDao().getAllTransactionsSync().size)
    }

    @Test
    fun monthlyReportAndSpendingInsights_computesMetricsExportsCsvAndDetectsSparseHistory() {
        val acc = AccountEntity(id = 1L, name = "BCA", type = AccountType.BANK, initialBalance = 20_000_000L, currentBalance = 27_000_000L)
        val foodCat = CategoryEntity(id = 1L, name = "Food", group = CategoryGroup.NEEDS)

        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.JUNE)
            set(Calendar.DAY_OF_MONTH, 10)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        val juneMillis = cal.timeInMillis
        cal.add(Calendar.MONTH, -1)
        val mayMillis = cal.timeInMillis

        val txs = listOf(
            TransactionEntity(id = 1L, title = "Salary", amount = 10_000_000L, dateMillis = juneMillis, type = TransactionType.INCOME, accountId = 1L),
            TransactionEntity(id = 2L, title = "Warung Padang", amount = 3_000_000L, dateMillis = juneMillis, type = TransactionType.EXPENSE, accountId = 1L, categoryId = 1L),
            TransactionEntity(id = 3L, title = "May Groceries", amount = 2_000_000L, dateMillis = mayMillis, type = TransactionType.EXPENSE, accountId = 1L, categoryId = 1L)
        )

        val report = MonthlyReportEngine.generate(
            monthKey = "2026-06",
            accounts = listOf(acc),
            transactions = txs,
            splits = emptyList(),
            categories = listOf(foodCat),
            stocks = emptyList(),
            funds = emptyList(),
            ledger = emptyList(),
            snapshots = emptyList()
        )
        assertEquals(10_000_000L, report.totalIncome)
        assertEquals(3_000_000L, report.totalExpense)
        assertEquals(7_000_000L, report.surplusOrDeficit)
        assertEquals(70, report.savingRatePercent)
        assertEquals(50.0, report.expenseMomDeltaPercent ?: 0.0, 0.01)

        val csv = MonthlyReportEngine.generateMonthlyCsv(report, isIndonesian = false)
        assertTrue(csv.contains("TotalIncome,10000000"))
        assertTrue(csv.contains("TotalExpense,3000000"))

        val insights = SpendingInsightsEngine2.analyze(txs, emptyList(), listOf(foodCat), currentMonthKey = "2026-06")
        assertEquals(1, insights.distinctHistoryMonths)
        assertTrue("Less than 3 prior active months must flag sparse history", insights.hasSparseHistory)
    }

    @Test
    fun safeToSpend_deduplicatesWeeklyAndMonthlyBudgetsOnSameScope() {
        val acc = AccountEntity(id = 1L, name = "BCA", type = AccountType.BANK, initialBalance = 10_000_000L, currentBalance = 10_000_000L)
        val foodCat = CategoryEntity(id = 5L, name = "Food", group = CategoryGroup.NEEDS)
        val monthKey = BudgetEngine2.currentMonthKey()
        val weekKey = BudgetEngine2.currentWeekKey()

        val monthlyBudget = BudgetEntity(id = 1L, categoryId = 5L, monthYear = monthKey, limitAmount = 2_000_000L, periodType = BudgetPeriodType.MONTHLY, periodKey = monthKey, accountScopeKey = -1L)
        val weeklyBudget = BudgetEntity(id = 2L, categoryId = 5L, monthYear = monthKey, limitAmount = 600_000L, periodType = BudgetPeriodType.WEEKLY, periodKey = weekKey, accountScopeKey = -1L)

        val evals = BudgetEngine2.evaluateBudgets(listOf(monthlyBudget, weeklyBudget), emptyList(), emptyList(), listOf(foodCat), listOf(acc))
        val breakdown = SafeToSpendEngine.calculate(
            accounts = listOf(acc),
            goals = listOf(SavingsGoalEntity(id = 1L, title = "Emergency", category = com.example.data.model.GoalCategory.EMERGENCY_FUND, targetAmount = 5_000_000L, currentSavedAmount = 1_000_000L)),
            bills = emptyList(),
            budgetEvaluations = evals
        )
        // Monthly (2,000,000) takes precedence over overlapping Weekly (600,000) instead of subtracting 2,600,000
        assertEquals(2_000_000L, breakdown.remainingBudgetCommitments)
        assertEquals(10_000_000L - 1_000_000L - 2_000_000L, breakdown.safeToSpendAmount)
    }

    @Test
    fun backupV6AndPreviewSummary_preservesV2TablesAndCounts() = runBlocking {
        val accId = repository.createAccount("CIMB", AccountType.BANK, 8_000_000L, "#790008")
        v2Repo.upsertFxRate("USD", "IDR", 16_150.0)
        v2Repo.createOrUpdateDebtWithSchedule("KPR", DebtKind.MORTGAGE, 100_000_000L, 6.5, 0L, 12, 1_500_000L, 1_750_000_000_000L)
        val json = repository.exportBackupJson()

        val preview = v2Repo.previewBackupSummary(json)
        assertEquals(6, preview.schemaVersion)
        assertEquals(2, preview.accountsCount) // CIMB + KPR Liability
        assertEquals(1, preview.debtProfilesCount)
        assertEquals(1, preview.fxRatesCount)

        val freshDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val freshRepo = VeloraRepository(freshDb, InvestmentLogoStorage(context))
        freshRepo.restoreBackupJson(json)

        assertEquals(2, freshDb.accountDao().getAllAccountsSync().size)
        assertEquals(1, freshDb.debtProfileDao().getAllDebtProfilesSync().size)
        assertEquals(1, freshDb.fxRateDao().getAllRatesSync().size)
        assertEquals(16_150.0, freshDb.fxRateDao().getAllRatesSync().single().rate, 0.01)
        freshDb.close()
    }

    @Test
    fun composeUi_wealthHub_displaysAllHubCardsAndRoutesActions() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = VeloraViewModel(app)
        var openedReports = false
        var openedCalendar = false

        composeTestRule.setContent {
            VeloraTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraEnStrings,
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    WealthHubScreen(
                        viewModel = vm,
                        isTopLevelTab = true,
                        onBack = {},
                        onOpenIntelligence = {},
                        onOpenCashFlow = {},
                        onOpenWhatIf = {},
                        onOpenInvestmentIntel = {},
                        onOpenNetWorth = {},
                        onOpenHealthScore = {},
                        onOpenWeeklyRecap = {},
                        onOpenMonthlyReport = { openedReports = true },
                        onOpenFinancialCalendar = { openedCalendar = true }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wealth_hub_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wealth_hub_screen").performScrollToNode(hasTestTag("wealth_hub_monthly_report_card"))
        composeTestRule.onNodeWithTag("wealth_hub_monthly_report_card").performClick()
        assertTrue(openedReports)
        composeTestRule.onNodeWithTag("wealth_hub_screen").performScrollToNode(hasTestTag("wealth_hub_calendar_card"))
        composeTestRule.onNodeWithTag("wealth_hub_calendar_card").performClick()
        assertTrue(openedCalendar)
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-xhdpi")
    fun composeUi_mainAppContent_fivePrimaryTabsSwitchToWealthHub() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = VeloraViewModel(app)

        composeTestRule.setContent {
            VeloraTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraEnStrings,
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    MainAppContent(viewModel = vm)
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("main_bottom_navigation").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_3").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_4").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wealth_hub_screen").assertIsDisplayed()
    }
}
