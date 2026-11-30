package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.InvestmentLogoStorage
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.AssetType
import com.example.data.model.InvestmentAction
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundType
import com.example.data.remote.MutualFundDirectoryEntry
import com.example.data.repository.VeloraRepository
import com.example.domain.InvestmentAccountingEngine
import com.example.domain.MutualFundSwitchEngine
import com.example.domain.SwitchReversalBlockReason
import com.example.domain.SwitchReversalEligibility
import com.example.domain.SwitchSettlementStatuses
import com.example.ui.components.MutualFundDetailDialog
import com.example.ui.components.MutualFundSwitchingSheet
import com.example.ui.components.SwitchReversalDialog
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.VeloraEnStrings
import com.example.ui.localization.VeloraIdStrings
import com.example.ui.theme.VeloraTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VeloraV146MutualFundSwitchingTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var logoStorage: InvestmentLogoStorage
    private lateinit var repository: VeloraRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        logoStorage = InvestmentLogoStorage(context)
        repository = VeloraRepository(db, logoStorage)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun roomMigration6To7_preservesAllExistingDataAndAddsSwitchMetadata() {
        val dbName = "migration_test_v6_v7.db"
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(6) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `accounts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `initialBalance` INTEGER NOT NULL, `currentBalance` INTEGER NOT NULL, `colorHex` TEXT NOT NULL, `accountNumber` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_accounts_uuid` ON `accounts` (`uuid`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `title` TEXT NOT NULL, `amount` INTEGER NOT NULL, `dateMillis` INTEGER NOT NULL, `type` TEXT NOT NULL, `accountId` INTEGER NOT NULL, `toAccountId` INTEGER, `categoryId` INTEGER, `notes` TEXT, `linkedInvestmentTxId` INTEGER)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_transactions_uuid` ON `transactions` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_toAccountId` ON `transactions` (`toAccountId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions` (`categoryId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_dateMillis` ON `transactions` (`dateMillis`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `investment_transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `assetType` TEXT NOT NULL, `assetId` INTEGER NOT NULL, `tickerOrName` TEXT NOT NULL, `actionType` TEXT NOT NULL, `unitsOrLots` REAL NOT NULL, `pricePerUnit` INTEGER NOT NULL, `grossAmount` INTEGER NOT NULL, `feeAmount` INTEGER NOT NULL, `costBasisDeducted` INTEGER, `realizedProfitLoss` INTEGER, `dateMillis` INTEGER NOT NULL, `sourceAccountId` INTEGER NOT NULL, `notes` TEXT, `pricePerUnitDecimal` REAL NOT NULL, `grossAmountDecimal` REAL NOT NULL, `dividendPerShareDecimal` REAL NOT NULL, `eligibleShares` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_investment_transactions_uuid` ON `investment_transactions` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_investment_transactions_assetId` ON `investment_transactions` (`assetId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_investment_transactions_dateMillis` ON `investment_transactions` (`dateMillis`)""")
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
                db.execSQL("""CREATE TABLE IF NOT EXISTS `bill_payments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `billId` INTEGER NOT NULL, `paidAmount` INTEGER NOT NULL, `paidAtMillis` INTEGER NOT NULL, `cycleDueDateMillis` INTEGER NOT NULL, `accountId` INTEGER, `linkedTransactionId` INTEGER, `notes` TEXT)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_bill_payments_uuid` ON `bill_payments` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_bill_payments_billId` ON `bill_payments` (`billId`)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_bill_payments_billId_cycleDueDateMillis` ON `bill_payments` (`billId`, `cycleDueDateMillis`)""")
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

                db.execSQL("""INSERT INTO `accounts` VALUES (1, 'acc-v6-1', 'BCA', 'BANK', 50000000, 45000000, '#0060AF', '', 0, 0)""")
                db.execSQL("""INSERT INTO `mutual_fund_holdings` VALUES (1, 'fnd-v6-1', 'Sucorinvest Money Market Fund', 'Sucor AM', 'MONEY_MARKET', 1000.0, 2000000, 2000.0, 2200.0, 1750000000000, 0, 0.0, 0.0, NULL, 'RD1024', NULL, 'RD1024', 'MANUAL', 1750000000000, 'MAPPED', NULL, 'IDR', 'REKSA DANA SUCORINVEST MONEY MARKET FUND')""")
                db.execSQL("""INSERT INTO `investment_transactions` VALUES (1, 'led-v6-1', 'MUTUAL_FUND', 1, 'Sucorinvest Money Market Fund', 'BUY', 1000.0, 2000, 2000000, 0, NULL, NULL, 1750000000000, 1, 'v6 initial buy', 2000.0, 2000000.0, 0.0, 0)""")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        helper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        runBlocking {
            val fund = migratedDb.mutualFundHoldingDao().getFundByName("Sucorinvest Money Market Fund")
            assertNotNull(fund)
            assertEquals(1000.0, fund!!.totalUnits, 0.0001)

            val ledger = migratedDb.investmentLedgerDao().getAllLedgerSync()
            assertEquals(1, ledger.size)
            assertEquals(SwitchSettlementStatuses.SETTLED, ledger.single().settlementStatus)
            assertTrue(ledger.single().isSettled())
            assertFalse(ledger.single().isSwitchRelated())
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun switchingAccounting_partialFullFeesRoundingAndExistingDest_isExact() = runBlocking<Unit> {
        val accId = repository.createAccount("BCA", AccountType.BANK, 20_000_000L, "#0060AF")
        val initialCash = db.accountDao().getAccountById(accId)!!.currentBalance

        // Buy 1000 units of Fund A at Rp 2,000 = Rp 2,000,000 basis
        repository.recordMutualFundBuy(
            fundName = "Sucorinvest Money Market Fund",
            fundManager = "PT Sucorinvest Asset Management",
            fundType = MutualFundType.MONEY_MARKET,
            unitsToBuy = 1000.0,
            navPerUnit = 2000.0,
            fee = 0L,
            dateMillis = 1_700_000_000_000L,
            sourceAccountId = accId,
            notes = null,
            productCode = "RD1024"
        )
        val cashAfterBuy = db.accountDao().getAccountById(accId)!!.currentBalance
        assertEquals(initialCash - 2_000_000L, cashAfterBuy)

        // Pre-existing Destination Holding Fund B: 200 units @ Rp 1,500 = Rp 300,000 basis
        repository.recordMutualFundBuy(
            fundName = "Sucorinvest Equity Fund",
            fundManager = "PT Sucorinvest Asset Management",
            fundType = MutualFundType.EQUITY,
            unitsToBuy = 200.0,
            navPerUnit = 1500.0,
            fee = 0L,
            dateMillis = 1_700_050_000_000L,
            sourceAccountId = accId,
            notes = null,
            productCode = "RD1088"
        )
        val cashBeforeSwitch = db.accountDao().getAccountById(accId)!!.currentBalance

        val fundA = db.mutualFundHoldingDao().getFundByName("Sucorinvest Money Market Fund")!!
        val fundB = db.mutualFundHoldingDao().getFundByName("Sucorinvest Equity Fund")!!

        // Partial switch: 400 units @ estimated 2400 -> confirmed source NAV 2500 (gross 1,000,000), fee 10,000 (deducted ONCE!)
        // Source costBasisDeducted = 400 * 2000 = 800,000; realized P&L = 1,000,000 - 800,000 - 10,000 = +190,000
        // Dest netSwitchedCostBasis = 1,000,000 - 10,000 = 990,000 @ confirmed dest NAV 2,000 -> +495 units
        val switchUuid1 = repository.submitPendingMutualFundSwitch(
            sourceFundId = fundA.id,
            destFundName = fundB.fundName,
            destFundManager = fundB.fundManager,
            destFundType = fundB.fundType,
            unitsToSwitch = 400.0,
            estimatedSourceNav = 2400.0,
            estimatedDestNav = 1980.0,
            estimatedFee = 10_000L,
            submittedAtMillis = 1_700_100_000_000L
        )
        repository.confirmPendingMutualFundSwitch(
            switchGroupUuid = switchUuid1,
            confirmedSourceNav = 2500.0,
            confirmedFee = 10_000L,
            confirmedDestNav = 2000.0,
            settlementTimestampMillis = 1_700_150_000_000L
        )

        val updatedA = db.mutualFundHoldingDao().getFundById(fundA.id)!!
        val updatedB = db.mutualFundHoldingDao().getFundById(fundB.id)!!
        assertEquals(600.0, updatedA.totalUnits, 0.0001)
        assertEquals(1_200_000L, updatedA.totalCostBasis)
        assertEquals(190_000L, updatedA.realizedPnlTotal)

        assertEquals(695.0, updatedB.totalUnits, 0.0001) // 200 + 495
        assertEquals(1_290_000L, updatedB.totalCostBasis) // 300,000 + 990,000 (fee NOT double deducted)
        assertEquals(1_290_000.0 / 695.0, updatedB.avgNav, 0.01)

        // Switching must NEVER touch liquid bank cash balance or create TransactionEntity records
        assertEquals(cashBeforeSwitch, db.accountDao().getAccountById(accId)!!.currentBalance)
        val legs = db.investmentLedgerDao().getLedgerBySwitchGroupUuid(switchUuid1)
        val legOut = legs.first { it.actionType == InvestmentAction.SWITCH_OUT }
        val legIn = legs.first { it.actionType == InvestmentAction.SWITCH_IN }
        assertEquals(10_000L, legOut.feeAmount)
        assertEquals(0L, legIn.feeAmount)
        assertEquals(990_000L, legIn.grossAmount)
        assertEquals(190_000L, legOut.realizedProfitLoss)

        // Now perform 100% Full Switch of remaining 600 units of Fund A into brand-new Fund C with fractional units/NAV
        val switchUuid2 = repository.submitPendingMutualFundSwitch(
            sourceFundId = updatedA.id,
            destFundName = "Sucorinvest Sharia Equity",
            destFundManager = "PT Sucorinvest Asset Management",
            destFundType = MutualFundType.EQUITY,
            unitsToSwitch = 600.0,
            estimatedSourceNav = 2600.0,
            estimatedDestNav = 1234.56,
            estimatedFee = 5_000L,
            submittedAtMillis = 1_700_200_000_000L,
            destDirectoryEntry = MutualFundDirectoryEntry(
                productCode = "RD1099",
                isinCode = "IDN000999901",
                externalId = "sucor-sharia-eq",
                name = "Sucorinvest Sharia Equity",
                manager = "PT Sucorinvest Asset Management",
                fundType = MutualFundType.EQUITY
            )
        )
        repository.confirmPendingMutualFundSwitch(
            switchGroupUuid = switchUuid2,
            confirmedSourceNav = 2600.0,
            confirmedFee = 5_000L,
            confirmedDestNav = 1234.56,
            settlementTimestampMillis = 1_700_250_000_000L
        )

        val closedA = db.mutualFundHoldingDao().getFundById(fundA.id)!!
        assertEquals(0.0, closedA.totalUnits, 0.00001)
        assertEquals(0L, closedA.totalCostBasis)
        assertEquals(0.0, closedA.avgNav, 0.00001)
        // Cumulative realized P&L = 190,000 + (1,560,000 - 1,200,000 - 5,000 = 355,000) = 545,000
        assertEquals(545_000L, closedA.realizedPnlTotal)

        val fundC = db.mutualFundHoldingDao().getFundByName("Sucorinvest Sharia Equity")!!
        assertEquals(1_555_000L, fundC.totalCostBasis)
        assertEquals(1_555_000.0 / 1234.56, fundC.totalUnits, 0.0001)
        assertEquals("RD1099", fundC.productCode)
        assertEquals("IDN000999901", fundC.isinCode)
    }

    @Test
    fun pendingSwitchLifecycle_reservesUnitsPreventsOversellAndCancelsImmutably() = runBlocking<Unit> {
        val accId = repository.createAccount("Mandiri", AccountType.BANK, 20_000_000L, "#003D79")
        repository.recordMutualFundBuy(
            fundName = "Majoris Pasar Uang Syariah",
            fundManager = "PT Majoris Asset Management",
            fundType = MutualFundType.MONEY_MARKET,
            unitsToBuy = 100.0,
            navPerUnit = 2000.0,
            fee = 0L,
            dateMillis = 1_700_000_000_000L,
            sourceAccountId = accId,
            notes = null
        )
        val fundA = db.mutualFundHoldingDao().getFundByName("Majoris Pasar Uang Syariah")!!

        // Reserve 60 units in PENDING switch
        val pendingUuid1 = repository.submitPendingMutualFundSwitch(
            sourceFundId = fundA.id,
            destFundName = "Majoris Obligasi",
            destFundManager = "PT Majoris Asset Management",
            destFundType = MutualFundType.FIXED_INCOME,
            unitsToSwitch = 60.0,
            estimatedSourceNav = 2100.0,
            estimatedDestNav = 1500.0,
            submittedAtMillis = 1_700_100_000_000L
        )

        // Settled balance stays 100 units while PENDING; availableUnits drops to 40
        assertEquals(100.0, db.mutualFundHoldingDao().getFundById(fundA.id)!!.totalUnits, 0.0001)
        val availAfterReserve = MutualFundSwitchEngine.calculateAvailableUnits(
            100.0,
            db.investmentLedgerDao().getLedgerByAssetSync(fundA.id, AssetType.MUTUAL_FUND)
        )
        assertEquals(40.0, availAfterReserve, 0.0001)

        // Duplicate identical PENDING switch within 5 min must fail
        val dupFailed = runCatching {
            repository.submitPendingMutualFundSwitch(
                sourceFundId = fundA.id,
                destFundName = "Majoris Obligasi",
                destFundManager = "PT Majoris Asset Management",
                destFundType = MutualFundType.FIXED_INCOME,
                unitsToSwitch = 60.0,
                estimatedSourceNav = 2100.0,
                estimatedDestNav = 1500.0,
                submittedAtMillis = 1_700_100_030_000L
            )
        }.isFailure
        assertTrue(dupFailed)

        // Selling 50 units (> 40 available) must fail due to pending unit reservation
        val oversellFailed = runCatching {
            repository.recordMutualFundSell(fundA.id, 50.0, 2100.0, 0L, 1_700_110_000_000L, accId, null)
        }.isFailure
        assertTrue(oversellFailed)

        // Cancel pending switch -> rows NEVER deleted, marked CANCELLED, availableUnits restored to 100
        repository.cancelPendingMutualFundSwitch(pendingUuid1, reasonNote = "User changed mind")
        val cancelledLegs = db.investmentLedgerDao().getLedgerBySwitchGroupUuid(pendingUuid1)
        assertEquals(2, cancelledLegs.size)
        assertTrue(cancelledLegs.all { it.settlementStatus == SwitchSettlementStatuses.CANCELLED })

        val availAfterCancel = MutualFundSwitchEngine.calculateAvailableUnits(
            100.0,
            db.investmentLedgerDao().getLedgerByAssetSync(fundA.id, AssetType.MUTUAL_FUND)
        )
        assertEquals(100.0, availAfterCancel, 0.0001)

        // Submit new switch of 50 units and settle with explicit custodian dest unit override
        val pendingUuid2 = repository.submitPendingMutualFundSwitch(
            sourceFundId = fundA.id,
            destFundName = "Majoris Obligasi",
            destFundManager = "PT Majoris Asset Management",
            destFundType = MutualFundType.FIXED_INCOME,
            unitsToSwitch = 50.0,
            estimatedSourceNav = 2100.0,
            estimatedDestNav = 1500.0,
            submittedAtMillis = 1_700_200_000_000L
        )
        repository.confirmPendingMutualFundSwitch(
            switchGroupUuid = pendingUuid2,
            confirmedSourceNav = 2200.0,
            confirmedFee = 0L,
            confirmedDestNav = 1600.0,
            confirmedDestUnitsOverride = 68.75,
            settlementTimestampMillis = 1_700_250_000_000L
        )
        val settledLegs = db.investmentLedgerDao().getLedgerBySwitchGroupUuid(pendingUuid2)
        val settledIn = settledLegs.first { it.actionType == InvestmentAction.SWITCH_IN }
        assertEquals(SwitchSettlementStatuses.SETTLED, settledIn.settlementStatus)
        assertEquals(68.75, settledIn.unitsOrLots, 0.0001)
        assertEquals(2100.0 * 50.0 / 1500.0, settledIn.estimatedUnitsOrLots ?: 0.0, 0.0001)
    }

    @Test
    fun settledSwitchReversal_createsPairedReversalRecordsReplaysZeroDuplicateEffectAndProtectsSingleLegs() = runBlocking<Unit> {
        val accId = repository.createAccount("BNI", AccountType.BANK, 20_000_000L, "#FF6600")
        repository.recordMutualFundBuy("Fund Alpha", "AM One", MutualFundType.MONEY_MARKET, 500.0, 1000.0, 0L, 1_700_000_000_000L, accId, null)
        val fundA = db.mutualFundHoldingDao().getFundByName("Fund Alpha")!!

        val swUuid = repository.submitPendingMutualFundSwitch(
            sourceFundId = fundA.id,
            destFundName = "Fund Beta",
            destFundManager = "AM One",
            destFundType = MutualFundType.FIXED_INCOME,
            unitsToSwitch = 200.0,
            estimatedSourceNav = 1200.0,
            estimatedDestNav = 2000.0,
            estimatedFee = 5_000L,
            submittedAtMillis = 1_700_100_000_000L
        )
        repository.confirmPendingMutualFundSwitch(
            switchGroupUuid = swUuid,
            confirmedSourceNav = 1200.0,
            confirmedFee = 5_000L,
            confirmedDestNav = 2000.0,
            settlementTimestampMillis = 1_700_120_000_000L
        )

        val legs = db.investmentLedgerDao().getLedgerBySwitchGroupUuid(swUuid)
        val legOut = legs.first { it.actionType == InvestmentAction.SWITCH_OUT }
        val legIn = legs.first { it.actionType == InvestmentAction.SWITCH_IN }

        // Single-leg direct edit or delete must be rejected
        assertTrue(runCatching { repository.editInvestmentTransaction(legOut.copy(unitsOrLots = 100.0)) }.isFailure)
        assertTrue(runCatching { repository.deleteInvestmentTransaction(legIn.id) }.isFailure)

        // Reverse clean settled switch
        repository.reverseSettledMutualFundSwitch(swUuid, reasonNote = "Audit correction")

        val allGroupRows = db.investmentLedgerDao().getLedgerBySwitchGroupUuid(swUuid)
        assertEquals(4, allGroupRows.size) // 2 REVERSED originals + 2 SWITCH_REVERSAL audit records
        assertEquals(2, allGroupRows.count { it.settlementStatus == SwitchSettlementStatuses.REVERSED })
        val reversals = allGroupRows.filter { it.actionType == InvestmentAction.SWITCH_REVERSAL }
        assertEquals(2, reversals.size)
        assertTrue(reversals.any { it.reversalOfLedgerId == legOut.id })
        assertTrue(reversals.any { it.reversalOfLedgerId == legIn.id })

        val revertedA = db.mutualFundHoldingDao().getFundById(fundA.id)!!
        val fundB = db.mutualFundHoldingDao().getFundByName("Fund Beta")!!
        assertEquals(500.0, revertedA.totalUnits, 0.0001)
        assertEquals(500_000L, revertedA.totalCostBasis)
        assertEquals(0L, revertedA.realizedPnlTotal)
        assertEquals(0.0, fundB.totalUnits, 0.0001)
        assertEquals(0L, fundB.totalCostBasis)

        // Idempotency check: repeated replay must never create duplicate P&L or basis
        val replayA = InvestmentAccountingEngine.recomputeMutualFundFromLedger(
            revertedA,
            db.investmentLedgerDao().getLedgerByAssetSync(fundA.id, AssetType.MUTUAL_FUND)
        )
        assertEquals(500.0, replayA.updatedFund.totalUnits, 0.0001)
        assertEquals(500_000L, replayA.updatedFund.totalCostBasis)
        assertEquals(0L, replayA.updatedFund.realizedPnlTotal)
    }

    @Test
    fun reversalDependencyProtection_blocksSubsequentSellOrFollowOnSwitchUntilLifoReversed() = runBlocking<Unit> {
        val accId = repository.createAccount("BRI", AccountType.BANK, 30_000_000L, "#00529C")
        repository.recordMutualFundBuy("Fund A", "AM Alpha", MutualFundType.MONEY_MARKET, 1000.0, 1000.0, 0L, 1_700_000_000_000L, accId, null)
        val fundA = db.mutualFundHoldingDao().getFundByName("Fund A")!!

        // Switch 1: A (500 units) -> B (250 units @ 2000)
        val sw1 = repository.submitPendingMutualFundSwitch(
            fundA.id, "Fund B", "AM Alpha", MutualFundType.BALANCED,
            500.0, 1000.0, 2000.0, 0L, submittedAtMillis = 1_700_100_000_000L
        )
        repository.confirmPendingMutualFundSwitch(sw1, 1000.0, 0L, 2000.0, settlementTimestampMillis = 1_700_110_000_000L)
        val fundB = db.mutualFundHoldingDao().getFundByName("Fund B")!!

        // Subsequent BUY on B (100 units) does NOT block reversal of Switch 1
        repository.recordMutualFundBuy("Fund B", "AM Alpha", MutualFundType.BALANCED, 100.0, 2200.0, 0L, 1_700_120_000_000L, accId, null)
        assertTrue(repository.checkSwitchReversalEligibility(sw1) is SwitchReversalEligibility.Allowed)

        // Switch 2 (follow-on): B (200 units) -> C
        val sw2 = repository.submitPendingMutualFundSwitch(
            fundB.id, "Fund C", "AM Alpha", MutualFundType.EQUITY,
            200.0, 2200.0, 1000.0, 0L, submittedAtMillis = 1_700_200_000_000L
        )
        repository.confirmPendingMutualFundSwitch(sw2, 2200.0, 0L, 1000.0, settlementTimestampMillis = 1_700_210_000_000L)

        // Reversing Switch 1 now MUST be blocked because Fund B has a downstream SWITCH_OUT after Switch 1!
        val checkSw1 = repository.checkSwitchReversalEligibility(sw1)
        assertTrue(checkSw1 is SwitchReversalEligibility.Blocked)
        assertTrue(runCatching { repository.reverseSettledMutualFundSwitch(sw1) }.isFailure)

        // LIFO order: Reverse Switch 2 first -> succeeds!
        repository.reverseSettledMutualFundSwitch(sw2)
        // Now Switch 1 can be reversed cleanly -> succeeds and preserves the subsequent BUY (100 units @ 2200) on B!
        assertTrue(repository.checkSwitchReversalEligibility(sw1) is SwitchReversalEligibility.Allowed)
        repository.reverseSettledMutualFundSwitch(sw1)

        val finalA = db.mutualFundHoldingDao().getFundByName("Fund A")!!
        val finalB = db.mutualFundHoldingDao().getFundByName("Fund B")!!
        val finalC = db.mutualFundHoldingDao().getFundByName("Fund C")!!
        assertEquals(1000.0, finalA.totalUnits, 0.0001)
        assertEquals(100.0, finalB.totalUnits, 0.0001)
        assertEquals(220_000L, finalB.totalCostBasis)
        assertEquals(0.0, finalC.totalUnits, 0.0001)

        // Test subsequent SELL on destination blocks reversal of a fresh switch
        val sw3 = repository.submitPendingMutualFundSwitch(
            finalA.id, "Fund B", "AM Alpha", MutualFundType.BALANCED,
            300.0, 1000.0, 2000.0, 0L, submittedAtMillis = 1_700_300_000_000L
        )
        repository.confirmPendingMutualFundSwitch(sw3, 1000.0, 0L, 2000.0, settlementTimestampMillis = 1_700_310_000_000L)
        repository.recordMutualFundSell(finalB.id, 100.0, 2100.0, 0L, 1_700_320_000_000L, accId, null)

        val checkSw3 = repository.checkSwitchReversalEligibility(sw3)
        assertTrue(checkSw3 is SwitchReversalEligibility.Blocked)
        assertEquals(
            SwitchReversalBlockReason.DEST_SUBSEQUENT_REDEMPTION_OR_SWITCH,
            (checkSw3 as SwitchReversalEligibility.Blocked).reason
        )
    }

    @Test
    fun reversalDividendEntitlementProtection_coversBeforeAfterAndMissingRecordDate() = runBlocking<Unit> {
        val accId = repository.createAccount("CIMB", AccountType.BANK, 20_000_000L, "#990000")
        repository.recordMutualFundBuy("SourceDivFund", "AM Div", MutualFundType.FIXED_INCOME, 1000.0, 1000.0, 0L, 1_700_000_000_000L, accId, null)
        val srcFund = db.mutualFundHoldingDao().getFundByName("SourceDivFund")!!

        // Dividend BEFORE switch: must remain intact before & after reversal, and never block reversal
        repository.recordMutualFundDistribution(
            fundId = srcFund.id,
            distributionAmount = 50_000.0,
            navAtDistribution = 1000.0,
            dateMillis = 1_700_050_000_000L,
            notes = "Pre-switch distribution",
            recordDateMillis = 1_700_040_000_000L,
            eligibleUnitsSnapshot = 1000.0
        ) // srcFund now has 1050.0 units

        // Switch 400 units -> DestDivFund
        val swUuid = repository.submitPendingMutualFundSwitch(
            srcFund.id, "DestDivFund", "AM Div", MutualFundType.FIXED_INCOME,
            400.0, 1000.0, 1000.0, 0L, submittedAtMillis = 1_700_100_000_000L
        )
        repository.confirmPendingMutualFundSwitch(swUuid, 1000.0, 0L, 1000.0, settlementTimestampMillis = 1_700_120_000_000L)
        val dstFund = db.mutualFundHoldingDao().getFundByName("DestDivFund")!!

        // Case 1: Subsequent DIVIDEND_CASH on Dest with missing recordDateMillis -> conservatively BLOCKED
        repository.recordMutualFundCashDividend(
            fundId = dstFund.id,
            amount = 20_000L,
            dateMillis = 1_700_200_000_000L,
            destinationAccountId = accId,
            recordDateMillis = null
        )
        val blockMissingRec = repository.checkSwitchReversalEligibility(swUuid)
        assertTrue(blockMissingRec is SwitchReversalEligibility.Blocked)
        assertEquals(
            SwitchReversalBlockReason.DIVIDEND_RECORD_DATE_UNAVAILABLE,
            (blockMissingRec as SwitchReversalEligibility.Blocked).reason
        )

        // Remove that cash dividend entry (regular non-switch row) for next case
        val cashDivId = db.investmentLedgerDao().getLedgerByAssetSync(dstFund.id, AssetType.MUTUAL_FUND)
            .first { it.actionType == InvestmentAction.DIVIDEND_CASH }.id
        repository.deleteInvestmentTransaction(cashDivId)

        // Case 2: Subsequent DIVIDEND_REINVESTMENT on Source with recordDateMillis >= switchDate -> BLOCKED
        repository.recordMutualFundDistribution(
            fundId = srcFund.id,
            distributionAmount = 10_000.0,
            navAtDistribution = 1000.0,
            dateMillis = 1_700_250_000_000L,
            notes = "Post-switch record date div",
            recordDateMillis = 1_700_180_000_000L,
            eligibleUnitsSnapshot = 650.0
        )
        val blockPostRec = repository.checkSwitchReversalEligibility(swUuid)
        assertTrue(blockPostRec is SwitchReversalEligibility.Blocked)
        assertEquals(
            SwitchReversalBlockReason.DIVIDEND_ENTITLEMENT_DEPENDENT,
            (blockPostRec as SwitchReversalEligibility.Blocked).reason
        )

        // Replace with dividend settled after switch, whose recordDateMillis is BEFORE switchDate (1_700_060_000_000 < 1_700_120_000_000)
        // where pre-switch eligible units were 1050.0 -> ALLOWED cleanly and pre-switch/post-settled dividend preserved!
        val postDivId = db.investmentLedgerDao().getLedgerByAssetSync(srcFund.id, AssetType.MUTUAL_FUND)
            .first { it.actionType == InvestmentAction.DIVIDEND_REINVESTMENT && it.dateMillis == 1_700_250_000_000L }.id
        repository.deleteInvestmentTransaction(postDivId)

        repository.recordMutualFundCashDividend(
            fundId = srcFund.id,
            amount = 25_000L,
            dateMillis = 1_700_300_000_000L,
            destinationAccountId = accId,
            recordDateMillis = 1_700_060_000_000L,
            eligibleUnitsSnapshot = 1050.0,
            notes = "Ex-date prior to switch, payout after switch"
        )
        val allowedPreRec = repository.checkSwitchReversalEligibility(swUuid)
        assertTrue(allowedPreRec is SwitchReversalEligibility.Allowed)

        repository.reverseSettledMutualFundSwitch(swUuid)
        // Both pre-switch reinvestment (+50 units) and ex-prior payout dividend remain untouched on Source!
        val srcAfter = db.mutualFundHoldingDao().getFundById(srcFund.id)!!
        assertEquals(1050.0, srcAfter.totalUnits, 0.0001)
        val srcDivRows = db.investmentLedgerDao().getLedgerByAssetSync(srcFund.id, AssetType.MUTUAL_FUND)
            .filter { it.actionType == InvestmentAction.DIVIDEND_CASH || it.actionType == InvestmentAction.DIVIDEND_REINVESTMENT }
        assertEquals(2, srcDivRows.size)
        assertEquals(50_000.0, srcDivRows.first { it.actionType == InvestmentAction.DIVIDEND_REINVESTMENT }.effectiveGrossAmount(), 0.01)
        assertEquals(25_000L, srcDivRows.first { it.actionType == InvestmentAction.DIVIDEND_CASH }.grossAmount)
    }

    @Test
    fun backupJsonRoundTrip_preservesSwitchPairsReversalLinksAndDividendMetadata() = runBlocking<Unit> {
        val accId = repository.createAccount("BCA", AccountType.BANK, 20_000_000L, "#0060AF")
        repository.recordMutualFundBuy("BackupSrc", "AM Backup", MutualFundType.MONEY_MARKET, 500.0, 1000.0, 0L, 1_700_000_000_000L, accId, null)
        val src = db.mutualFundHoldingDao().getFundByName("BackupSrc")!!

        val revGroup = repository.submitPendingMutualFundSwitch(
            src.id, "BackupDst", "AM Backup", MutualFundType.FIXED_INCOME,
            100.0, 1000.0, 1000.0, 0L, submittedAtMillis = 1_700_050_000_000L
        )
        repository.confirmPendingMutualFundSwitch(revGroup, 1000.0, 0L, 1000.0, settlementTimestampMillis = 1_700_060_000_000L)
        repository.reverseSettledMutualFundSwitch(revGroup)

        val pendGroup = repository.submitPendingMutualFundSwitch(
            src.id, "BackupDst", "AM Backup", MutualFundType.FIXED_INCOME,
            50.0, 1000.0, 1000.0, 0L, submittedAtMillis = 1_700_100_000_000L
        )

        val backupJson = repository.exportBackupJson()

        val freshDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val freshRepo = VeloraRepository(freshDb, logoStorage)
        freshRepo.restoreBackupJson(backupJson)

        val restoredDst = freshDb.mutualFundHoldingDao().getFundByName("BackupDst")!!
        val restoredRevRows = freshDb.investmentLedgerDao().getLedgerBySwitchGroupUuid(revGroup)
        assertEquals(4, restoredRevRows.size)
        val restoredOut = restoredRevRows.first { it.actionType == InvestmentAction.SWITCH_OUT }
        val restoredRevOut = restoredRevRows.first { it.actionType == InvestmentAction.SWITCH_REVERSAL && it.assetId == restoredOut.assetId }
        assertEquals(restoredOut.id, restoredRevOut.reversalOfLedgerId)
        assertEquals(restoredDst.id, restoredOut.linkedAssetId)

        val restoredPendRows = freshDb.investmentLedgerDao().getLedgerBySwitchGroupUuid(pendGroup)
        assertEquals(2, restoredPendRows.size)
        assertTrue(restoredPendRows.all { it.settlementStatus == SwitchSettlementStatuses.PENDING })

        freshDb.close()
    }

    @Test
    fun composeUi_detailDialog_switchButtonTriggersFlow() {
        val sourceHolding = MutualFundHoldingEntity(
            id = 10L,
            fundName = "Sucorinvest Money Market Fund",
            fundManager = "PT Sucorinvest Asset Management",
            fundType = MutualFundType.MONEY_MARKET,
            totalUnits = 1000.0,
            totalCostBasis = 1_800_000L,
            avgNav = 1800.0,
            currentNav = 1900.0,
            lastUpdatedMillis = 1_700_000_000_000L
        )
        var detailSwitchClicked = false
        composeTestRule.setContent {
            VeloraTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraEnStrings,
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    MutualFundDetailDialog(
                        fund = sourceHolding,
                        ledgerEntries = emptyList(),
                        hideBalance = false,
                        onDismiss = {},
                        onUpdateNav = {},
                        onBuyMore = {},
                        onSell = {},
                        onRecordDistribution = { _, _, _, _, cb -> cb(true, null) },
                        onEditLedger = { _, cb -> cb(true, null) },
                        onDeleteLedger = { _, cb -> cb(true, null) },
                        onSwitch = { detailSwitchClicked = true }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fund_detail_list").performScrollToNode(hasTestTag("fund_switch_button"))
        composeTestRule.onNodeWithTag("fund_switch_button").assertIsEnabled().performClick()
        assertTrue(detailSwitchClicked)
    }

    @Test
    fun composeUi_switchingSheet_sameManagerToggleAndPendingSubmit() {
        val sourceHolding = MutualFundHoldingEntity(
            id = 10L,
            fundName = "Sucorinvest Money Market Fund",
            fundManager = "PT Sucorinvest Asset Management",
            fundType = MutualFundType.MONEY_MARKET,
            totalUnits = 1000.0,
            totalCostBasis = 1_800_000L,
            avgNav = 1800.0,
            currentNav = 1900.0,
            lastUpdatedMillis = 1_700_000_000_000L
        )
        val sameMgrDir = MutualFundDirectoryEntry(
            productCode = "RD1055",
            externalId = "sucor-mixed",
            name = "Sucorinvest Citra Dana Berimbang",
            manager = "PT Sucorinvest Asset Management",
            fundType = MutualFundType.BALANCED,
            latestNav = 2100.0,
            valuationDateMillis = 1_700_000_000_000L
        )
        val otherMgrDir = MutualFundDirectoryEntry(
            productCode = "RD2479",
            externalId = "majoris-syariah",
            name = "Majoris Pasar Uang Syariah",
            manager = "PT Majoris Asset Management",
            fundType = MutualFundType.MONEY_MARKET,
            latestNav = 1500.0,
            valuationDateMillis = 1_700_000_000_000L
        )
        var submittedDestName: String? = null
        var submittedUnits = 0.0
        composeTestRule.setContent {
            VeloraTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraEnStrings,
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    MutualFundSwitchingSheet(
                        sourceFund = sourceHolding,
                        availableUnits = 800.0,
                        reservedPendingUnits = 200.0,
                        allFunds = listOf(sourceHolding),
                        directoryEntries = listOf(sameMgrDir, otherMgrDir),
                        isFetchingDirectory = false,
                        onFetchDirectory = {},
                        onDismiss = {},
                        onSubmitPendingSwitch = { destName, _, _, units, _, _, _, _, _, _, _, cb ->
                            submittedDestName = destName
                            submittedUnits = units
                            cb(true, null)
                        }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("switch_sheet_list").performScrollToNode(hasTestTag("switch_filter_all_directory"))
        composeTestRule.onNodeWithTag("switch_filter_all_directory").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("switch_sheet_list").performScrollToNode(hasTestTag("switch_dest_search_input"))
        composeTestRule.onNodeWithTag("switch_dest_search_input").performTextReplacement("Majoris")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("switch_sheet_list").performScrollToNode(hasTestTag("switch_dest_candidate_0"))
        composeTestRule.onNodeWithTag("switch_dest_candidate_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("switch_sheet_list").performScrollToNode(hasTestTag("switch_pct_50"))
        composeTestRule.onNodeWithTag("switch_pct_50").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("switch_review_summary_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("switch_submit_pending_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Majoris Pasar Uang Syariah", submittedDestName)
        assertTrue(abs(submittedUnits - 400.0) < 0.01) // 50% of 800 available units
    }

    @Test
    fun composeUi_reversalBlockedDialog_disablesConfirmAndShowsBanner() {
        composeTestRule.setContent {
            VeloraTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraEnStrings,
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    SwitchReversalDialog(
                        switchGroupUuid = "grp-blocked-1",
                        sourceOrDestLabel = "Fund A ↔ Fund B",
                        onCheckEligibility = { _, cb ->
                            cb(
                                SwitchReversalEligibility.Blocked(
                                    reason = SwitchReversalBlockReason.DIVIDEND_ENTITLEMENT_DEPENDENT,
                                    messageId = "Diblokir dividen",
                                    messageEn = "Blocked due to record-date dividend entitlement."
                                )
                            )
                        },
                        onDismiss = {},
                        onConfirmReverse = { cb -> cb(false, null) }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("switch_reversal_blocked_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("switch_reversal_confirm_button").assertIsNotEnabled()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun composeUi_switchingSheet_footerButtonsRemainVisibleAfterSelectingDestinationAndUnits() {
        val sourceHolding = MutualFundHoldingEntity(
            id = 10L,
            fundName = "Sucorinvest Shariah Balanced Fund",
            fundManager = "PT Sucorinvest Asset Management",
            fundType = MutualFundType.BALANCED,
            totalUnits = 55.7494,
            totalCostBasis = 140_000L,
            avgNav = 2511.2,
            currentNav = 2469.82,
            lastUpdatedMillis = 1_700_000_000_000L,
            productCode = "RD3819"
        )
        val sameMgrDest = MutualFundDirectoryEntry(
            productCode = "RD1024",
            externalId = "sucor-mmf",
            name = "Sucorinvest Money Market Fund",
            manager = "PT Sucorinvest Asset Management",
            fundType = MutualFundType.MONEY_MARKET,
            latestNav = 2004.94,
            valuationDateMillis = 1_700_000_000_000L
        )

        composeTestRule.setContent {
            VeloraTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraIdStrings,
                    LocalAppLanguage provides AppLanguage.ID
                ) {
                    MutualFundSwitchingSheet(
                        sourceFund = sourceHolding,
                        availableUnits = 55.7494,
                        reservedPendingUnits = 0.0,
                        allFunds = listOf(sourceHolding),
                        directoryEntries = listOf(sameMgrDest),
                        isFetchingDirectory = false,
                        onFetchDirectory = {},
                        onDismiss = {},
                        onSubmitPendingSwitch = { _, _, _, _, _, _, _, _, _, _, _, cb -> cb(true, null) }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("switch_sheet_list").performScrollToNode(hasTestTag("switch_dest_candidate_0"))
        composeTestRule.onNodeWithTag("switch_dest_candidate_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("switch_sheet_list").performScrollToNode(hasTestTag("switch_pct_100"))
        composeTestRule.onNodeWithTag("switch_pct_100").performClick()
        composeTestRule.waitForIdle()

        // Step 1 footer buttons MUST be visible, positioned inside root, non-overlapping list, & clickable
        val listBounds = composeTestRule.onNodeWithTag("switch_sheet_list").getUnclippedBoundsInRoot()
        val footerBounds = composeTestRule.onNodeWithTag("switch_sheet_footer").getUnclippedBoundsInRoot()
        val cancelBounds = composeTestRule.onNodeWithTag("switch_cancel_button").getUnclippedBoundsInRoot()
        val reviewBounds = composeTestRule.onNodeWithTag("switch_review_summary_button").getUnclippedBoundsInRoot()
        assertTrue(listBounds.bottom <= footerBounds.top + 0.5.dp)
        assertTrue(footerBounds.bottom <= 640.5.dp)
        assertTrue(cancelBounds.bottom <= footerBounds.bottom + 0.5.dp)
        assertTrue(reviewBounds.bottom <= footerBounds.bottom + 0.5.dp)

        composeTestRule.onNodeWithTag("switch_sheet_footer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("switch_cancel_button").assertIsDisplayed().assertIsEnabled()
        composeTestRule.onNodeWithTag("switch_review_summary_button").assertIsDisplayed().assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        // Step 2 footer buttons MUST also be visible, non-overlapping, & enabled
        val step2FooterBounds = composeTestRule.onNodeWithTag("switch_sheet_footer").getUnclippedBoundsInRoot()
        assertTrue(step2FooterBounds.bottom <= 640.5.dp)
        composeTestRule.onNodeWithTag("switch_sheet_footer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("switch_back_step_button").assertIsDisplayed().assertIsEnabled()
        composeTestRule.onNodeWithTag("switch_submit_pending_button").assertIsDisplayed().assertIsEnabled()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun composeUi_switchingSheet_positionsButtonsAboveNavigationBarsAndImeInsets() {
        val sourceHolding = MutualFundHoldingEntity(
            id = 10L,
            fundName = "Sucorinvest Shariah Balanced Fund",
            fundManager = "PT Sucorinvest Asset Management",
            fundType = MutualFundType.BALANCED,
            totalUnits = 55.7494,
            totalCostBasis = 140_000L,
            avgNav = 2511.2,
            currentNav = 2469.82,
            lastUpdatedMillis = 1_700_000_000_000L,
            productCode = "RD3819"
        )
        val sameMgrDest = MutualFundDirectoryEntry(
            productCode = "RD1024",
            externalId = "sucor-mmf",
            name = "Sucorinvest Money Market Fund",
            manager = "PT Sucorinvest Asset Management",
            fundType = MutualFundType.MONEY_MARKET,
            latestNav = 2004.94,
            valuationDateMillis = 1_700_000_000_000L
        )
        var rootView: android.view.View? = null
        var dismissed = false

        composeTestRule.setContent {
            rootView = LocalView.current
            VeloraTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraIdStrings,
                    LocalAppLanguage provides AppLanguage.ID
                ) {
                    MutualFundSwitchingSheet(
                        sourceFund = sourceHolding,
                        availableUnits = 55.7494,
                        reservedPendingUnits = 0.0,
                        allFunds = listOf(sourceHolding),
                        directoryEntries = listOf(sameMgrDest),
                        isFetchingDirectory = false,
                        onFetchDirectory = {},
                        onDismiss = { dismissed = true },
                        onSubmitPendingSwitch = { _, _, _, _, _, _, _, _, _, _, _, cb -> cb(true, null) }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Dispatch realistic 3-button navigation bar (48dp = 96px @ xhdpi) + status bar (32dp = 64px @ xhdpi)
        composeTestRule.runOnUiThread {
            val v = rootView!!
            val insetsNav = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 64, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 96))
                .build()
            ViewCompat.dispatchApplyWindowInsets(v, insetsNav)
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("switch_sheet_list").performScrollToNode(hasTestTag("switch_dest_candidate_0"))
        composeTestRule.onNodeWithTag("switch_dest_candidate_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("switch_sheet_list").performScrollToNode(hasTestTag("switch_pct_100"))
        composeTestRule.onNodeWithTag("switch_pct_100").performClick()
        composeTestRule.waitForIdle()

        // Both buttons MUST sit strictly above the 48dp navigation bar (bottom <= 640 - 48 = 592dp)
        val cancelNavBounds = composeTestRule.onNodeWithTag("switch_cancel_button").getUnclippedBoundsInRoot()
        val reviewNavBounds = composeTestRule.onNodeWithTag("switch_review_summary_button").getUnclippedBoundsInRoot()
        assertTrue(
            "Cancel button bottom (${cancelNavBounds.bottom}) must be above 48dp nav bar (<= 592.dp)",
            cancelNavBounds.bottom <= 592.5.dp
        )
        assertTrue(
            "Confirm button bottom (${reviewNavBounds.bottom}) must be above 48dp nav bar (<= 592.dp)",
            reviewNavBounds.bottom <= 592.5.dp
        )

        // Now simulate keyboard (IME = 220dp = 440px @ xhdpi) opening alongside navigationBars
        composeTestRule.runOnUiThread {
            val v = rootView!!
            val insetsIme = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 64, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 96))
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, 440))
                .build()
            ViewCompat.dispatchApplyWindowInsets(v, insetsIme)
        }
        composeTestRule.waitForIdle()

        val cancelImeBounds = composeTestRule.onNodeWithTag("switch_cancel_button").getUnclippedBoundsInRoot()
        val reviewImeBounds = composeTestRule.onNodeWithTag("switch_review_summary_button").getUnclippedBoundsInRoot()
        assertTrue(
            "Cancel button bottom (${cancelImeBounds.bottom}) must rise above 220dp IME (<= 420.dp)",
            cancelImeBounds.bottom <= 420.5.dp
        )
        assertTrue(
            "Confirm button bottom (${reviewImeBounds.bottom}) must rise above 220dp IME (<= 420.dp)",
            reviewImeBounds.bottom <= 420.5.dp
        )

        // Verify cancel button actually remains clickable
        composeTestRule.onNodeWithTag("switch_cancel_button").assertIsDisplayed().assertIsEnabled().performClick()
        composeTestRule.waitForIdle()
        assertTrue(dismissed)
    }
}
