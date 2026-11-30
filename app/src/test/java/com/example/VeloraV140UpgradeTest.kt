package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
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
import com.example.data.model.AssetType
import com.example.data.model.BillCategory
import com.example.data.model.BillEntity
import com.example.data.model.BillPaymentEntity
import com.example.data.model.BillRecurrence
import com.example.data.model.BillStatus
import com.example.data.model.CashFlowHorizon
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.ContributionCadence
import com.example.data.model.GoalCategory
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
import com.example.data.model.WhatIfScenarioType
import com.example.data.remote.MutualFundNavParser
import com.example.data.repository.VeloraRepository
import com.example.domain.CashFlowSimulatorEngine
import com.example.domain.ConcentrationRiskLevel
import com.example.domain.PortfolioAnalyticsEngine
import com.example.domain.VeloraIntelligenceEngine
import com.example.domain.WhatIfParameters
import com.example.domain.WhatIfSimulatorEngine
import com.example.security.BackupCryptoEngine
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.VeloraEnStrings
import com.example.ui.localization.VeloraIdStrings
import com.example.ui.screens.CashFlowSimulatorScreen
import com.example.ui.screens.InvestmentIntelligenceScreen
import com.example.ui.screens.VeloraIntelligenceScreen
import com.example.ui.screens.WealthHubScreen
import com.example.ui.screens.WhatIfSimulatorScreen
import com.example.ui.theme.VeloraTheme
import com.example.ui.viewmodel.VeloraViewModel
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VeloraV140UpgradeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var logoStorage: InvestmentLogoStorage
    private lateinit var repository: VeloraRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "investment_logos").deleteRecursively()
        File(context.filesDir, "investment_logos_staging").deleteRecursively()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        logoStorage = InvestmentLogoStorage(context)
        repository = VeloraRepository(db, logoStorage)
    }

    @After
    fun tearDown() {
        db.close()
        File(context.filesDir, "investment_logos").deleteRecursively()
        File(context.filesDir, "investment_logos_staging").deleteRecursively()
    }

    private fun createTestPngBytes(color: Int): ByteArray {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        bmp.recycle()
        return out.toByteArray()
    }

    @Test
    fun roomMigration4To5_preservesAllV4Records_addsFundSyncColumns_andEnablesWhatIfTable() {
        val dbName = "migration_test_v4_v5.db"
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(4) {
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
                db.execSQL("""CREATE TABLE IF NOT EXISTS `stock_holdings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `ticker` TEXT NOT NULL, `companyName` TEXT NOT NULL, `totalLots` INTEGER NOT NULL, `totalCostBasis` INTEGER NOT NULL, `avgPricePerShare` INTEGER NOT NULL, `currentMarketPrice` INTEGER NOT NULL, `lastUpdatedMillis` INTEGER NOT NULL, `realizedPnlTotal` INTEGER NOT NULL, `totalDividendsReceived` INTEGER NOT NULL, `logoFileName` TEXT)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_holdings_uuid` ON `stock_holdings` (`uuid`)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_holdings_ticker` ON `stock_holdings` (`ticker`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mutual_fund_holdings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `fundName` TEXT NOT NULL, `fundManager` TEXT NOT NULL, `fundType` TEXT NOT NULL, `totalUnits` REAL NOT NULL, `totalCostBasis` INTEGER NOT NULL, `avgNav` REAL NOT NULL, `currentNav` REAL NOT NULL, `lastUpdatedMillis` INTEGER NOT NULL, `realizedPnlTotal` INTEGER NOT NULL, `totalDistributionsReinvested` REAL NOT NULL, `totalReinvestedUnits` REAL NOT NULL, `logoFileName` TEXT)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_mutual_fund_holdings_uuid` ON `mutual_fund_holdings` (`uuid`)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_mutual_fund_holdings_fundName` ON `mutual_fund_holdings` (`fundName`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `market_price_snapshots` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `assetType` TEXT NOT NULL, `assetKey` TEXT NOT NULL, `priceOrNav` REAL NOT NULL, `recordedAtMillis` INTEGER NOT NULL, `source` TEXT NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_market_price_snapshots_uuid` ON `market_price_snapshots` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_market_price_snapshots_assetType_assetKey_recordedAtMillis` ON `market_price_snapshots` (`assetType`, `assetKey`, `recordedAtMillis`)""")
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

                db.execSQL("""INSERT INTO `accounts` VALUES (1, 'acc-v4-1', 'BCA Prioritas', 'BANK', 50000000, 48000000, '#0060AF', '', 0, 0)""")
                db.execSQL("""INSERT INTO `categories` VALUES (1, 'cat-v4-1', 'Makanan & Minuman', 'NEEDS', 'restaurant', '#E11D48')""")
                db.execSQL("""INSERT INTO `transactions` VALUES (1, 'tx-v4-1', 'Makan Malam', 250000, 1740000000000, 'EXPENSE', 1, NULL, 1, 'v4 note', NULL)""")
                db.execSQL("""INSERT INTO `bills` VALUES (1, 'bill-v4-1', 'Biznet', 'INTERNET', 375000, 1750000000000, 'MONTHLY', 30, 1, 3, 'ACTIVE', NULL, NULL, 1740000000000)""")
                db.execSQL("""INSERT INTO `savings_goals` VALUES (1, 'goal-v4-1', 'Dana Darurat', 'EMERGENCY_FUND', 30000000, 12000000, NULL, 1000000, 'MONTHLY', 1, 'ACTIVE', NULL, 1740000000000)""")
                db.execSQL("""INSERT INTO `mutual_fund_holdings` VALUES (1, 'fnd-v4-1', 'Sucorinvest Equity', 'Sucor AM', 'EQUITY', 1200.5, 2400000, 1999.16, 2150.0, 1745000000000, 0, 10000.0, 4.5, 'fund_1_logo.png')""")
                db.execSQL("""INSERT INTO `market_price_snapshots` VALUES (1, 'snap-v4-1', 'MUTUAL_FUND', 'Sucorinvest Equity', 2150.0, 1745000000000, 'MANUAL')""")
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
            assertEquals(48_000_000L, migratedDb.accountDao().getAccountById(1L)?.currentBalance)
            assertEquals("Makan Malam", migratedDb.transactionDao().getAllTransactionsSync().single().title)
            assertEquals("Biznet", migratedDb.billDao().getAllBillsSync().single().name)
            assertEquals(12_000_000L, migratedDb.savingsGoalDao().getAllGoalsSync().single().currentSavedAmount)

            val fund = migratedDb.mutualFundHoldingDao().getFundByName("Sucorinvest Equity")
            assertNotNull(fund)
            assertEquals("fund_1_logo.png", fund!!.logoFileName)
            assertEquals("MANUAL", fund.navSource)
            assertEquals("MANUAL", fund.lastSyncStatus)
            assertEquals(1745000000000L, fund.valuationDateMillis)
            assertNull(fund.productCode)

            val snap = migratedDb.marketPriceSnapshotDao().getAllSnapshotsSync().single()
            assertEquals(1745000000000L, snap.valuationDateMillis)

            val migratedRepo = VeloraRepository(migratedDb, logoStorage)
            val scenarioId = migratedRepo.saveWhatIfScenario(
                name = "Beli MacBook",
                scenarioType = WhatIfScenarioType.PURCHASE,
                parametersJson = WhatIfParameters(
                    type = WhatIfScenarioType.PURCHASE,
                    oneTimeAmount = 18_000_000L
                ).toJsonString()
            )
            assertTrue(scenarioId > 0L)
            assertEquals(1, migratedDb.whatIfScenarioDao().getAllScenariosSync().size)
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun backupV5RoundTrip_andBackwardCompatibleV4Restore_preserveAllV140Data() = runBlocking<Unit> {
        val accId = repository.createAccount("Mandiri", AccountType.BANK, 20_000_000L, "#003D79")
        val due = 1_780_000_000_000L
        repository.createBill("First Media", BillCategory.INTERNET, 420_000L, due, BillRecurrence.MONTHLY, linkedAccountId = accId)
        repository.createSavingsGoal("Laptop Pro", GoalCategory.LAPTOP, 24_000_000L, 6_000_000L)

        repository.recordMutualFundBuy(
            fundName = "Sucorinvest Money Market",
            fundManager = "Sucor AM",
            fundType = MutualFundType.MONEY_MARKET,
            unitsToBuy = 1000.0,
            navPerUnit = 1950.25,
            fee = 0L,
            dateMillis = due - 86_400_000L,
            sourceAccountId = accId,
            notes = "Initial MMF"
        )
        val fund = db.mutualFundHoldingDao().getFundByName("Sucorinvest Money Market")!!
        repository.updateMutualFundIdentifiers(
            fundId = fund.id,
            productCode = "SUCMMF01",
            isinCode = "IDN000123401",
            externalProviderId = "sucor-mmf"
        )
        val stockLogoFile = run {
            repository.recordStockBuy("BBCA", "Bank Central Asia", 2, 9_500L, 0L, due - 86_400_000L, accId, null)
            val stock = db.stockHoldingDao().getStockByTicker("BBCA")!!
            repository.setStockLogoBytes(stock.id, createTestPngBytes(android.graphics.Color.CYAN))
        }
        val origBytes = logoStorage.readLogoBytes(stockLogoFile)!!

        val params = WhatIfParameters(
            type = WhatIfScenarioType.SAVINGS_BOOST,
            monthlyDelta = 1_500_000L,
            horizonMonths = 12
        )
        repository.saveWhatIfScenario("Boost Tabungan", WhatIfScenarioType.SAVINGS_BOOST, params.toJsonString(), "Aggressive plan")

        // 1. Verify v5 backup export & encrypted round-trip
        val v5Json = repository.exportBackupJson()
        val parsedObj = JSONObject(v5Json)
        assertTrue(parsedObj.getInt("version") >= 5)
        assertEquals(1, parsedObj.getJSONArray("what_if_scenarios").length())

        val encrypted = BackupCryptoEngine.encryptBackup(v5Json, "VeloraV140!")
        db.clearAllTables()
        File(context.filesDir, "investment_logos").deleteRecursively()

        val decrypted = BackupCryptoEngine.decryptBackup(encrypted, "VeloraV140!")
        repository.restoreBackupJson(decrypted)

        val restoredFund = db.mutualFundHoldingDao().getFundByName("Sucorinvest Money Market")!!
        assertEquals("SUCMMF01", restoredFund.productCode)
        assertEquals("IDN000123401", restoredFund.isinCode)
        assertEquals("sucor-mmf", restoredFund.externalProviderId)

        val restoredScenarios = db.whatIfScenarioDao().getAllScenariosSync()
        assertEquals(1, restoredScenarios.size)
        assertEquals("Boost Tabungan", restoredScenarios.single().name)
        assertEquals(WhatIfScenarioType.SAVINGS_BOOST, restoredScenarios.single().scenarioType)

        val restoredStock = db.stockHoldingDao().getStockByTicker("BBCA")!!
        assertTrue(origBytes.contentEquals(logoStorage.readLogoBytes(restoredStock.logoFileName)))

        // 2. Verify backward-compatible v4 JSON restore (no what_if_scenarios & no v5 fund keys)
        db.clearAllTables()
        File(context.filesDir, "investment_logos").deleteRecursively()
        val legacyV4Obj = JSONObject(v5Json).apply {
            put("version", 4)
            remove("what_if_scenarios")
            val fundsArr = getJSONArray("mutual_funds")
            for (i in 0 until fundsArr.length()) {
                val fObj = fundsArr.getJSONObject(i)
                fObj.remove("productCode")
                fObj.remove("isinCode")
                fObj.remove("externalProviderId")
                fObj.remove("navSource")
                fObj.remove("valuationDateMillis")
                fObj.remove("lastSyncStatus")
                fObj.remove("lastSyncMessage")
            }
        }
        repository.restoreBackupJson(legacyV4Obj.toString())
        assertEquals(1, db.accountDao().getAllAccountsSync().size)
        assertEquals(1, db.mutualFundHoldingDao().getAllFundsSync().size)
        assertEquals(0, db.whatIfScenarioDao().getAllScenariosSync().size)
    }

    @Test
    fun mutualFundNavParserAndSyncDeduplication_enforceStrictMatching_andSingleSnapshotPerJakartaDay() = runBlocking<Unit> {
        val jsonFeed = """
            [
              {
                "productCode": "SUCEQ01",
                "isinCode": "IDN000998801",
                "externalId": "sucor-equity",
                "productName": "Sucorinvest Equity Fund",
                "manager": "PT Sucorinvest Asset Management",
                "nav": 2540.75,
                "valuationDate": "2026-05-14"
              }
            ]
        """.trimIndent()

        val (jsonQuotes, jsonDir) = MutualFundNavParser.parseFeedJson(jsonFeed, SnapshotSource.COMMUNITY_FEED)
        assertEquals(1, jsonQuotes.size)
        assertEquals(1, jsonDir.size)
        assertEquals(2540.75, jsonQuotes.first().nav, 0.001)

        val csvFeed = """
            productCode,valuationDate,nav,productName
            SUCMMF02,2026-05-14,"1820,45",Sucorinvest Money Market
            IDN000777700,2026-05-14,1510.20,Batavia Dana Kas
        """.trimIndent()
        val csvQuotes = MutualFundNavParser.parseCsvFeed(csvFeed, SnapshotSource.CSV_IMPORT)
        assertEquals(2, csvQuotes.size)
        assertEquals(1820.45, csvQuotes[0].nav, 0.001)
        assertEquals("IDN000777700", csvQuotes[1].isinCode)

        // Holding with SAME display name but NO identifiers -> must NOT match (UNMAPPED strict rule)
        val unmappedHolding = MutualFundHoldingEntity(
            id = 1L,
            fundName = "Sucorinvest Equity Fund",
            fundManager = "Sucor AM",
            fundType = MutualFundType.EQUITY,
            totalUnits = 100.0,
            totalCostBasis = 200_000L,
            avgNav = 2000.0,
            currentNav = 2000.0,
            lastUpdatedMillis = 1_700_000_000_000L,
            productCode = null,
            isinCode = null,
            externalProviderId = null
        )
        assertFalse(MutualFundNavParser.hasValidIdentifiers(unmappedHolding))
        assertNull(MutualFundNavParser.matchQuoteForHolding(unmappedHolding, jsonQuotes))

        // Holding with productCode / isinCode / externalId matches deterministically
        val mappedByCode = unmappedHolding.copy(productCode = "suceq01")
        assertEquals("SUCEQ01", MutualFundNavParser.matchQuoteForHolding(mappedByCode, jsonQuotes)?.productCode)

        val mappedByIsin = unmappedHolding.copy(isinCode = "IDN000998801")
        assertEquals(2540.75, MutualFundNavParser.matchQuoteForHolding(mappedByIsin, jsonQuotes)?.nav ?: 0.0, 0.001)

        // Repository same-day Asia/Jakarta snapshot deduplication
        val accId = repository.createAccount("BCA", AccountType.BANK, 10_000_000L, "#0060AF")
        val jakarta = TimeZone.getTimeZone("Asia/Jakarta")
        val day1Morning = Calendar.getInstance(jakarta).apply { set(2026, Calendar.MAY, 14, 9, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        val day1Evening = Calendar.getInstance(jakarta).apply { set(2026, Calendar.MAY, 14, 21, 30, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        val day2Morning = Calendar.getInstance(jakarta).apply { set(2026, Calendar.MAY, 15, 9, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis

        repository.recordMutualFundBuy("Sucor Equity", "Sucor AM", MutualFundType.EQUITY, 100.0, 2500.0, 0L, day1Morning, accId, null)
        val savedFund = db.mutualFundHoldingDao().getFundByName("Sucor Equity")!!

        // Update twice on same Asia/Jakarta calendar day -> still 1 snapshot for day1
        repository.updateFundMarketNav(savedFund.id, 2525.0, SnapshotSource.COMMUNITY_FEED, day1Morning, day1Morning, "SYNCED")
        repository.updateFundMarketNav(savedFund.id, 2540.75, SnapshotSource.CUSTOM_URL, day1Evening, day1Evening, "SYNCED")
        val snapsAfterDay1 = db.marketPriceSnapshotDao().getSnapshotsForAssetSync(AssetType.MUTUAL_FUND, "Sucor Equity")
        assertEquals(1, snapsAfterDay1.size)
        assertEquals(2540.75, snapsAfterDay1.single().priceOrNav, 0.001)

        // Update on day 2 -> creates a second distinct snapshot
        repository.updateFundMarketNav(savedFund.id, 2560.0, SnapshotSource.COMMUNITY_FEED, day2Morning, day2Morning, "SYNCED")
        val snapsAfterDay2 = db.marketPriceSnapshotDao().getSnapshotsForAssetSync(AssetType.MUTUAL_FUND, "Sucor Equity")
        assertEquals(2, snapsAfterDay2.size)
    }

    @Test
    fun portfolioAnalyticsEngine_verifiesXirr_HHI_and5DaySnapshotGate() {
        val dayMs = 86_400_000L
        val now = 1_780_000_000_000L
        val oneYearAgo = now - (365.25 * dayMs).toLong()

        // 1. Insufficient history (< 2 dates) returns null XIRR
        assertNull(PortfolioAnalyticsEngine.calculateXirr(listOf(now to -1_000_000.0)))
        assertNull(PortfolioAnalyticsEngine.calculateXirr(listOf(now to -1_000_000.0, now + 1000L to 1_100_000.0)))

        // 2. -10,000,000 invested 1 year ago worth 11,000,000 today -> ~10.0% XIRR
        val xirr = PortfolioAnalyticsEngine.calculateXirr(
            listOf(oneYearAgo to -10_000_000.0, now to 11_000_000.0)
        )
        assertNotNull(xirr)
        assertEquals(10.0, xirr!!, 0.25)

        // 3. Single concentrated stock -> HHI == 1.0 -> HIGH concentration; < 5 snapshot days -> null volatility/drawdown
        val singleStock = StockHoldingEntity(
            id = 1L, ticker = "BBCA", companyName = "BCA", totalLots = 10,
            totalCostBasis = 10_000_000L, avgPricePerShare = 10_000L,
            currentMarketPrice = 11_000L, lastUpdatedMillis = now
        )
        val ledger = listOf(
            InvestmentTransactionEntity(
                id = 1L, assetType = AssetType.STOCK, assetId = 1L, tickerOrName = "BBCA",
                actionType = InvestmentAction.BUY, unitsOrLots = 10.0,
                pricePerUnit = 10_000L, grossAmount = 10_000_000L, feeAmount = 0L,
                dateMillis = oneYearAgo, sourceAccountId = 1L
            )
        )
        val threeSnaps = listOf(10_200.0, 10_600.0, 11_000.0).mapIndexed { idx, p ->
            val ts = now - (3 - idx) * dayMs
            MarketPriceSnapshotEntity(id = idx + 1L, assetType = AssetType.STOCK, assetKey = "BBCA", priceOrNav = p, recordedAtMillis = ts, valuationDateMillis = ts)
        }
        val intelUnder5 = PortfolioAnalyticsEngine.analyzeAdvancedPortfolio(
            stocks = listOf(singleStock), funds = emptyList(), ledger = ledger, snapshots = threeSnaps, nowMillis = now
        )
        assertEquals(ConcentrationRiskLevel.HIGH, intelUnder5.concentrationLevel)
        assertEquals(1.0, intelUnder5.concentrationHhi, 0.001)
        assertEquals(3, intelUnder5.snapshotDaysCount)
        assertNull(intelUnder5.volatilityAnnualizedPct)
        assertNull(intelUnder5.maxDrawdownPct)

        // 4. >= 5 distinct snapshot days unlocks volatility & max drawdown; balanced multi-asset lowers HHI
        val diversifiedStocks = (1..6).map { i ->
            StockHoldingEntity(
                id = i.toLong(), ticker = "T$i", companyName = "Co $i", totalLots = 1,
                totalCostBasis = 1_000_000L, avgPricePerShare = 10_000L,
                currentMarketPrice = 10_000L, lastUpdatedMillis = now
            )
        }
        val diversifiedLedger = diversifiedStocks.map { s ->
            InvestmentTransactionEntity(
                id = s.id, assetType = AssetType.STOCK, assetId = s.id, tickerOrName = s.ticker,
                actionType = InvestmentAction.BUY, unitsOrLots = 1.0, pricePerUnit = 10_000L,
                grossAmount = 1_000_000L, feeAmount = 0L, dateMillis = now - 10 * dayMs, sourceAccountId = 1L
            )
        }
        val sixSnaps = listOf(9_800.0, 10_400.0, 9_500.0, 10_100.0, 9_900.0, 10_000.0).mapIndexed { idx, p ->
            val ts = now - (6 - idx) * dayMs
            MarketPriceSnapshotEntity(id = idx + 10L, assetType = AssetType.STOCK, assetKey = "T1", priceOrNav = p, recordedAtMillis = ts, valuationDateMillis = ts)
        }
        val intelWithHistory = PortfolioAnalyticsEngine.analyzeAdvancedPortfolio(
            stocks = diversifiedStocks, funds = emptyList(), ledger = diversifiedLedger, snapshots = sixSnaps, nowMillis = now
        )
        assertEquals(ConcentrationRiskLevel.LOW, intelWithHistory.concentrationLevel)
        assertTrue(intelWithHistory.concentrationHhi < 0.18)
        assertTrue(intelWithHistory.snapshotDaysCount >= 5)
        assertNotNull(intelWithHistory.volatilityAnnualizedPct)
        assertNotNull(intelWithHistory.maxDrawdownPct)
    }

    @Test
    fun cashFlowAndWhatIfAndIntelligenceEngines_computeAccurateNonMutatingProjectionsAndBreakdowns() {
        val dayMs = 86_400_000L
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 15, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = cal.timeInMillis

        val bca = AccountEntity(id = 1L, name = "BCA", type = AccountType.BANK, initialBalance = 15_000_000L, currentBalance = 15_000_000L)
        val cc = AccountEntity(id = 2L, name = "Kartu Kredit", type = AccountType.LIABILITY, initialBalance = 2_000_000L, currentBalance = 2_000_000L)
        val foodCat = CategoryEntity(id = 10L, name = "Makanan & Minuman", group = CategoryGroup.NEEDS, iconName = "restaurant", colorHex = "#FF0000")
        val salaryCat = CategoryEntity(id = 11L, name = "Gaji", group = CategoryGroup.INCOME, iconName = "work", colorHex = "#00FF00")

        val txs = listOf(
            // Real operating income & expenses this month
            TransactionEntity(id = 1L, title = "Gaji", amount = 12_000_000L, dateMillis = now - 5 * dayMs, type = TransactionType.INCOME, accountId = 1L, categoryId = salaryCat.id),
            TransactionEntity(id = 2L, title = "Makan Siang", amount = 900_000L, dateMillis = now - 2 * dayMs, type = TransactionType.EXPENSE, accountId = 1L, categoryId = foodCat.id),
            TransactionEntity(id = 3L, title = "Bill Tx Linked", amount = 500_000L, dateMillis = now - 3 * dayMs, type = TransactionType.EXPENSE, accountId = 1L, categoryId = foodCat.id),
            // Non-cashflow items that MUST NOT skew operating cashflow baseline
            TransactionEntity(id = 4L, title = "Transfer Internal", amount = 5_000_000L, dateMillis = now - 2 * dayMs, type = TransactionType.TRANSFER, accountId = 1L, toAccountId = 3L),
            TransactionEntity(id = 5L, title = "Bayar CC", amount = 2_000_000L, dateMillis = now - 2 * dayMs, type = TransactionType.DEBT_PAYMENT, accountId = 1L, toAccountId = 2L),
            TransactionEntity(id = 6L, title = "Beli Saham", amount = 4_000_000L, dateMillis = now - 2 * dayMs, type = TransactionType.INVESTMENT_BUY, accountId = 1L),
            // Prior 3 months smaller food spend so 900k triggers anomaly (>1.35x avg)
            TransactionEntity(id = 7L, title = "Makan Maret", amount = 300_000L, dateMillis = now - 60 * dayMs, type = TransactionType.EXPENSE, accountId = 1L, categoryId = foodCat.id),
            TransactionEntity(id = 8L, title = "Makan Feb", amount = 300_000L, dateMillis = now - 85 * dayMs, type = TransactionType.EXPENSE, accountId = 1L, categoryId = foodCat.id)
        )

        val bill = BillEntity(
            id = 1L, name = "Internet", category = BillCategory.INTERNET,
            amount = 500_000L, dueDateMillis = now + 5 * dayMs, recurrence = BillRecurrence.MONTHLY, status = BillStatus.ACTIVE
        )
        val priorBillPayment = BillPaymentEntity(
            id = 1L, billId = 1L, paidAmount = 500_000L, paidAtMillis = now - 3 * dayMs,
            cycleDueDateMillis = now - 25 * dayMs, accountId = 1L, linkedTransactionId = 3L // excludes tx id 3 from baseline!
        )
        val goal = SavingsGoalEntity(
            id = 1L, title = "Dana Darurat", category = GoalCategory.EMERGENCY_FUND,
            targetAmount = 10_000_000L, currentSavedAmount = 4_000_000L,
            plannedContributionAmount = 1_000_000L, plannedCadence = ContributionCadence.MONTHLY, status = GoalStatus.ACTIVE
        )

        // 1. CashFlowSimulatorEngine over 7D, 30D, 90D, 365D
        val cf30 = CashFlowSimulatorEngine.project(
            horizon = CashFlowHorizon.DAYS_30,
            accounts = listOf(bca, cc),
            transactions = txs,
            bills = listOf(bill),
            billPayments = listOf(priorBillPayment),
            goals = listOf(goal),
            safetyBufferAmount = 2_000_000L,
            referenceNowMillis = now,
            isIndonesian = true
        )
        assertEquals(31, cf30.points.size)
        assertEquals(15_000_000L, cf30.startingLiquidBalance)
        assertEquals(500_000L, cf30.totalScheduledBillsOutflow)
        assertEquals(1_000_000L, cf30.totalPlannedGoalsOutflow)
        assertTrue(cf30.estimateDisclaimer.contains("Estimasi Proyeksi"))
        assertEquals(91, CashFlowSimulatorEngine.project(CashFlowHorizon.DAYS_90, listOf(bca), txs, listOf(bill), emptyList(), listOf(goal), 0L, now).points.size)
        assertEquals(366, CashFlowSimulatorEngine.project(CashFlowHorizon.DAYS_365, listOf(bca), txs, listOf(bill), emptyList(), listOf(goal), 0L, now).points.size)

        // 2. WhatIfSimulatorEngine Scenario A (Purchase) vs Scenario B (Savings Boost), non-mutating
        val simPurchase = WhatIfSimulatorEngine.simulate(
            scenarioName = "Beli Laptop",
            params = WhatIfParameters(type = WhatIfScenarioType.PURCHASE, oneTimeAmount = 12_000_000L),
            accounts = listOf(bca, cc), transactions = txs, bills = listOf(bill), billPayments = listOf(priorBillPayment),
            goals = listOf(goal), stocks = emptyList(), funds = emptyList(), safetyBufferAmount = 5_000_000L, referenceNowMillis = now, isIndonesian = true
        )
        assertEquals(-12_000_000L, simPurchase.liquidBalanceDelta)
        assertFalse(simPurchase.isAffordabilitySafe) // 15M - 12M = 3M < 5M buffer!
        assertEquals(15_000_000L, bca.currentBalance) // untouched

        val simBoost = WhatIfSimulatorEngine.simulate(
            scenarioName = "Tabung Ekstra",
            params = WhatIfParameters(type = WhatIfScenarioType.SAVINGS_BOOST, monthlyDelta = 1_500_000L, horizonMonths = 4),
            accounts = listOf(bca, cc), transactions = txs, bills = listOf(bill), billPayments = listOf(priorBillPayment),
            goals = listOf(goal), stocks = emptyList(), funds = emptyList(), safetyBufferAmount = 5_000_000L, referenceNowMillis = now, isIndonesian = true
        )
        assertEquals(6_000_000L, simBoost.liquidBalanceDelta)
        assertTrue(simBoost.isAffordabilitySafe)

        // 3. VeloraIntelligenceEngine Q&A + Anomaly detection + Grounded prompt summary
        val intelCtx = VeloraIntelligenceEngine.buildWealthContext(
            accounts = listOf(bca, cc), transactions = txs, categories = listOf(foodCat, salaryCat),
            budgets = emptyList(), bills = listOf(bill), billPayments = listOf(priorBillPayment),
            goals = listOf(goal), stocks = emptyList(), funds = emptyList(), ledger = emptyList(), snapshots = emptyList(),
            safetyBufferAmount = 2_000_000L, referenceNowMillis = now, isIndonesian = false
        )
        assertNotNull(intelCtx.unusualSpikeCategory)
        val insights = VeloraIntelligenceEngine.generatePersonalizedInsights(intelCtx, isIndonesian = false)
        assertTrue(insights.any { it.id == "spending_anomaly" })

        val laptopAnswer = VeloraIntelligenceEngine.answerQuestion(
            question = "Can I afford to buy a laptop worth Rp12 million?",
            accounts = listOf(bca, cc), transactions = txs, categories = listOf(foodCat, salaryCat),
            budgets = emptyList(), bills = listOf(bill), billPayments = listOf(priorBillPayment),
            goals = listOf(goal), stocks = emptyList(), funds = emptyList(), ledger = emptyList(), snapshots = emptyList(),
            safetyBufferAmount = 2_000_000L, referenceNowMillis = now, isIndonesian = false
        )
        assertTrue(laptopAnswer.directAnswer.contains("Yes"))
        assertTrue(laptopAnswer.breakdown.isEstimate)

        val goalAnswer = VeloraIntelligenceEngine.answerQuestion(
            question = "If I save Rp500,000 every month, when will I reach my goal?",
            accounts = listOf(bca, cc), transactions = txs, categories = listOf(foodCat, salaryCat),
            budgets = emptyList(), bills = listOf(bill), billPayments = listOf(priorBillPayment),
            goals = listOf(goal), stocks = emptyList(), funds = emptyList(), ledger = emptyList(), snapshots = emptyList(),
            safetyBufferAmount = 2_000_000L, referenceNowMillis = now, isIndonesian = false
        )
        // Remaining on goal: 10M - 4M = 6M; 6M / 500k = 12 months
        assertTrue(goalAnswer.directAnswer.contains("12"))
        assertTrue(intelCtx.toGroundedPromptSummary(false).contains("Liquid Cash"))
    }

    @Test
    fun composeUi_allFiveV140Screens_renderInDarkAndLightAndBothLanguages() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = VeloraViewModel(app)
        val darkState = mutableStateOf(true)
        val langState = mutableStateOf(AppLanguage.ID)
        val screenState = mutableStateOf("HUB")

        composeTestRule.setContent {
            val lang = langState.value
            val strings = if (lang == AppLanguage.ID) VeloraIdStrings else VeloraEnStrings
            VeloraTheme(darkTheme = darkState.value) {
                CompositionLocalProvider(
                    LocalAppStrings provides strings,
                    LocalAppLanguage provides lang
                ) {
                    when (screenState.value) {
                        "HUB" -> WealthHubScreen(
                            viewModel = vm,
                            onBack = {},
                            onOpenIntelligence = {},
                            onOpenCashFlow = {},
                            onOpenWhatIf = {},
                            onOpenInvestmentIntel = {},
                            onOpenNetWorth = {},
                            onOpenHealthScore = {},
                            onOpenWeeklyRecap = {}
                        )
                        "INTEL" -> VeloraIntelligenceScreen(viewModel = vm, onBack = {})
                        "CASHFLOW" -> CashFlowSimulatorScreen(viewModel = vm, onBack = {})
                        "WHATIF" -> WhatIfSimulatorScreen(viewModel = vm, onBack = {})
                        "INV_INTEL" -> InvestmentIntelligenceScreen(viewModel = vm, onBack = {})
                    }
                }
            }
        }

        // 1. Wealth Hub (Warm Obsidian + ID)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wealth_hub_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wealth_hub_screen").performScrollToNode(hasTestTag("wealth_hub_net_worth_card"))
        composeTestRule.onNodeWithTag("wealth_hub_net_worth_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wealth_hub_health_card").assertIsDisplayed()

        // 2. VELORA Intelligence (Dark + ID -> ask question -> switch to Light + EN)
        screenState.value = "INTEL"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("velora_intelligence_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("velora_intelligence_screen").performScrollToNode(hasTestTag("intelligence_question_input"))
        composeTestRule.onNodeWithTag("intelligence_question_input").performTextInput("Kemana uang saya bulan ini?")
        composeTestRule.onNodeWithTag("intelligence_ask_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("velora_intelligence_screen").performScrollToNode(hasTestTag("intelligence_answer_card"))
        composeTestRule.onNodeWithTag("intelligence_answer_card").assertIsDisplayed()

        // Switch theme to Warm Platinum (light) + English
        darkState.value = false
        langState.value = AppLanguage.EN
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("velora_intelligence_screen").performScrollToNode(hasTestTag("intelligence_gemini_card"))
        composeTestRule.onNodeWithTag("intelligence_gemini_card").assertIsDisplayed()

        // 3. Cash Flow Simulator (Light Platinum + EN)
        screenState.value = "CASHFLOW"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cash_flow_simulator_screen").assertIsDisplayed()

        // 4. What-If Simulator (Light Platinum + EN)
        screenState.value = "WHATIF"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("what_if_simulator_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("what_if_simulator_screen").performScrollToNode(hasTestTag("what_if_type_PURCHASE"))
        composeTestRule.onNodeWithTag("what_if_type_PURCHASE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("what_if_simulator_screen").performScrollToNode(hasTestTag("what_if_comparison_card"))
        composeTestRule.onNodeWithTag("what_if_comparison_card").assertIsDisplayed()

        // 5. Investment Intelligence (Warm Obsidian + EN)
        darkState.value = true
        screenState.value = "INV_INTEL"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("investment_intelligence_screen").assertIsDisplayed()
    }
}
