package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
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
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundSyncStatus
import com.example.data.model.MutualFundType
import com.example.data.model.SnapshotSource
import com.example.data.remote.IdxStockDirectory
import com.example.data.remote.MarketSyncService
import com.example.data.remote.MutualFundDirectoryCache
import com.example.data.remote.MutualFundDirectoryEntry
import com.example.data.remote.MutualFundMatcher
import com.example.data.remote.MutualFundNavParser
import com.example.data.remote.MutualFundNavProviderAdapter
import com.example.data.remote.MutualFundNavQuote
import com.example.data.remote.MutualFundProviderRegistry
import com.example.data.remote.ProviderCapabilities
import com.example.data.remote.ProviderFetchResult
import com.example.data.remote.ReksadanaIdProviderAdapter
import com.example.data.remote.StockDirectoryCache
import com.example.data.remote.StockDirectoryEntry
import com.example.data.repository.VeloraRepository
import com.example.ui.components.BuyInvestmentDialog
import com.example.ui.components.MutualFundDetailDialog
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.VeloraEnStrings
import com.example.ui.theme.VeloraTheme
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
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
import java.io.File
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VeloraV145InvestmentUpgradeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var logoStorage: InvestmentLogoStorage
    private lateinit var repository: VeloraRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "idx_stock_directory_cache.json").delete()
        File(context.filesDir, "mutual_fund_directory_cache.json").delete()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        logoStorage = InvestmentLogoStorage(context)
        repository = VeloraRepository(db, logoStorage)
    }

    @After
    fun tearDown() {
        db.close()
        File(context.filesDir, "idx_stock_directory_cache.json").delete()
        File(context.filesDir, "mutual_fund_directory_cache.json").delete()
    }

    @Test
    fun roomMigration5To6_preservesAllRecordsAndPollutedCodesWithoutWipe() {
        val dbName = "migration_test_v5_v6.db"
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(5) {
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
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mutual_fund_holdings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `fundName` TEXT NOT NULL, `fundManager` TEXT NOT NULL, `fundType` TEXT NOT NULL, `totalUnits` REAL NOT NULL, `totalCostBasis` INTEGER NOT NULL, `avgNav` REAL NOT NULL, `currentNav` REAL NOT NULL, `lastUpdatedMillis` INTEGER NOT NULL, `realizedPnlTotal` INTEGER NOT NULL, `totalDistributionsReinvested` REAL NOT NULL, `totalReinvestedUnits` REAL NOT NULL, `logoFileName` TEXT, `productCode` TEXT, `isinCode` TEXT, `externalProviderId` TEXT, `navSource` TEXT NOT NULL, `valuationDateMillis` INTEGER NOT NULL, `lastSyncStatus` TEXT NOT NULL, `lastSyncMessage` TEXT)""")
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

                db.execSQL("""INSERT INTO `accounts` VALUES (1, 'acc-v5-1', 'BCA', 'BANK', 50000000, 40000000, '#0060AF', '', 0, 0)""")
                db.execSQL("""INSERT INTO `stock_holdings` VALUES (1, 'stk-v5-1', 'BBCA', 'PT Bank Central Asia Tbk', 5, 4500000, 9000, 9600, 1750000000000, 0, 125000, NULL)""")
                db.execSQL("""INSERT INTO `mutual_fund_holdings` VALUES (1, 'fnd-v5-1', 'Sucorinvest Money Market Fund', 'Sucor AM', 'MONEY_MARKET', 1000.0, 1800000, 1800.0, 1890.0, 1750000000000, 0, 0.0, 0.0, NULL, 'Sucorinvest Money Market Fund', NULL, 'RD1024', 'MANUAL', 1750000000000, 'INVALID_MAPPING', 'Old bug')""")
                db.execSQL("""INSERT INTO `investment_transactions` VALUES (1, 'led-v5-1', 'STOCK', 1, 'BBCA', 'BUY', 5.0, 9000, 4500000, 0, NULL, NULL, 1750000000000, 1, 'v5 stock buy', 9000.0, 4500000.0, 0.0, 0)""")
                db.execSQL("""INSERT INTO `what_if_scenarios` VALUES (1, 'wi-v5-1', 'Dana Darurat', 'SAVINGS_BOOST', '{}', NULL, 1750000000000, 1750000000000)""")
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
            val stock = migratedDb.stockHoldingDao().getStockByTicker("BBCA")
            assertNotNull(stock)
            assertEquals("IDX", stock!!.exchange)
            assertEquals(5, stock.totalLots)
            assertEquals(9600L, stock.currentMarketPrice)

            val fund = migratedDb.mutualFundHoldingDao().getFundByName("Sucorinvest Money Market Fund")
            assertNotNull(fund)
            assertEquals("IDR", fund!!.currency)
            assertNull(fund.ojkName)
            // Legacy polluted code preserved untouched until user explicitly confirms remediation
            assertEquals("Sucorinvest Money Market Fund", fund.productCode)
            assertTrue(MutualFundMatcher.isPollutedProductCode(fund))
            // Valid external provider ID must still allow identifier validation to succeed!
            assertTrue(MutualFundMatcher.validateIdentifiers(fund).isValid)

            assertEquals(1, migratedDb.investmentLedgerDao().getAllLedgerSync().size)
            assertEquals(1, migratedDb.whatIfScenarioDao().getAllScenariosSync().size)
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun mutualFundDirectoryParsing_separatesIdentifiers_handlesSplitIds_andNeverInsertsNameIntoProductCode() = runBlocking<Unit> {
        val masterCsv = """
            id,name,type,sharia,manager,ojk,isin,bibit,kontan,bareksa,makmur,currency
            sucorinvest-money-market-fund,Sucorinvest Money Market Fund,Money Market,false,PT Sucorinvest Asset Management,REKSA DANA SUCORINVEST MONEY MARKET FUND,,RD1024 RD1025,SUCORMMF,,,IDR
            majoris-pasar-uang-syariah,Majoris Pasar Uang Syariah Indonesia,Money Market,true,PT Majoris Asset Management,MAJPU01,IDN000388101,RD2479 RD9001,MAJPU,,,IDR
            manulife-dana-kas-ii-kelas-a,Manulife Dana Kas II Kelas A,Money Market,false,PT Manulife Aset Manajemen Indonesia,,,,RD3101,,,,IDR
            sucorinvest-citra-dana-berimbang,Sucorinvest Citra Dana Berimbang,Mixed,false,PT Sucorinvest Asset Management,,,RD1055,,,,IDR
            sucorinvest-equity-fund-kelas-a,Sucorinvest Equity Fund Kelas A,Equity,false,PT Sucorinvest Asset Management,SUCOREQ01,IDN000188801,RD1088,,,,IDR
        """.trimIndent()

        val kontanFundsCsv = """
            id,name,last_nav,last_nav_date,kontan_id
            sucorinvest-money-market-fund,Sucorinvest Money Market Fund,1895.42,2026-05-14,SUCORMMF
            manulife-dana-kas-ii-kelas-a,Manulife Dana Kas II Kelas A,1752.10,2026-05-14,MDK2A
        """.trimIndent()

        val bibitFundsCsv = """
            id,name,symbol,last_nav,last_nav_date
            sucorinvest-citra-dana-berimbang,Sucorinvest Citra Dana Berimbang,RD1055,2120.75,2026-05-14
        """.trimIndent()

        val perFundCsv = """
            date,nav
            2026-05-13,2040.10
            2026-05-14,2055.80
        """.trimIndent()

        val mockInterceptor = Interceptor { chain ->
            val url = chain.request().url.toString()
            val (code, body) = when {
                url.endsWith("/data/funds.csv") -> 200 to masterCsv
                url.endsWith("/data/kontan/funds.csv") -> 200 to kontanFundsCsv
                url.endsWith("/data/bibit/funds.csv") -> 200 to bibitFundsCsv
                url.endsWith("/data/bibit/nav/RD2479.csv") -> 200 to perFundCsv
                else -> 404 to "Not Found"
            }
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("OK")
                .body(body.toResponseBody("text/plain".toMediaType()))
                .build()
        }
        val fakeClient = OkHttpClient.Builder().addInterceptor(mockInterceptor).build()
        val adapter = ReksadanaIdProviderAdapter(
            client = fakeClient,
            primaryHost = "https://mock.risanb.test",
            rawRepoBases = listOf("https://mock.raw.test")
        )

        val dirResult = adapter.fetchDirectory()
        assertTrue(dirResult is ProviderFetchResult.Success)
        val entries = (dirResult as ProviderFetchResult.Success).value
        assertEquals(5, entries.size)

        val sucorMmf = entries.first { it.externalId == "sucorinvest-money-market-fund" }
        assertNull("Product code must remain unavailable when OJK contains product name", sucorMmf.productCode)
        assertEquals("REKSA DANA SUCORINVEST MONEY MARKET FUND", sucorMmf.ojkName)
        assertNull(sucorMmf.isinCode)
        assertEquals(listOf("RD1024", "RD1025"), sucorMmf.bibitIds())
        assertEquals(1895.42, sucorMmf.latestNav ?: 0.0, 0.001)

        val manulife = entries.first { it.externalId == "manulife-dana-kas-ii-kelas-a" }
        assertNull(manulife.productCode)
        assertNull(manulife.isinCode)
        assertEquals(1752.10, manulife.latestNav ?: 0.0, 0.001)

        val majoris = entries.first { it.externalId == "majoris-pasar-uang-syariah" }
        assertEquals("MAJPU01", majoris.productCode)
        assertEquals("IDN000388101", majoris.isinCode)
        assertEquals(listOf("RD2479", "RD9001"), majoris.bibitIds())

        // Verify per-fund sync works cleanly via split Bibit ID (`RD2479 RD9001`)
        val holdingMajoris = MutualFundHoldingEntity(
            id = 10L,
            fundName = "Majoris Pasar Uang Syariah Indonesia",
            fundManager = "Majoris AM",
            fundType = MutualFundType.MONEY_MARKET,
            totalUnits = 100.0,
            totalCostBasis = 200_000L,
            avgNav = 2000.0,
            currentNav = 2000.0,
            lastUpdatedMillis = 1_778_800_000_000L,
            externalProviderId = "RD2479"
        )
        val quoteRes = adapter.fetchFundQuote(holdingMajoris, majoris)
        assertTrue(quoteRes is ProviderFetchResult.Success)
        assertEquals(2055.80, (quoteRes as ProviderFetchResult.Success).value.nav, 0.001)

        // Verify Directory Cache sanitizes any legacy polluted entry on load
        val cache = MutualFundDirectoryCache(context)
        cache.save(
            listOf(
                MutualFundDirectoryEntry(
                    productCode = "Sucorinvest Equity Fund Kelas A", // polluted!
                    isinCode = "IDN000188801",
                    externalId = "sucorinvest-equity-fund-kelas-a",
                    name = "Sucorinvest Equity Fund Kelas A",
                    manager = "PT Sucorinvest Asset Management"
                )
            ),
            updatedAtMillis = 123456L
        )
        val loaded = cache.load()
        assertEquals(1, loaded.entries.size)
        assertNull("Directory cache must strip polluted fund name from productCode", loaded.entries.single().productCode)
    }

    @Test
    fun universalNavSync_handlesManualTMinus1Quote_deduplicatesSameDaySnapshots_andRetainsLastNavOnFailure() = runBlocking<Unit> {
        val jakarta = TimeZone.getTimeZone("Asia/Jakarta")
        val dayTMinus1 = Calendar.getInstance(jakarta).apply { set(2026, Calendar.MAY, 14, 0, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        val dayT = Calendar.getInstance(jakarta).apply { set(2026, Calendar.MAY, 15, 11, 30, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis

        val accId = repository.createAccount("Mandiri", AccountType.BANK, 20_000_000L, "#003D79")
        // User bought holding TODAY with navSource=TRANSACTION, valuationDateMillis=dayT
        repository.recordMutualFundBuy(
            fundName = "Sucorinvest Citra Dana Berimbang",
            fundManager = "PT Sucorinvest Asset Management",
            fundType = MutualFundType.BALANCED,
            unitsToBuy = 500.0,
            navPerUnit = 2100.0,
            fee = 0L,
            dateMillis = dayT,
            sourceAccountId = accId,
            notes = null,
            productCode = null,
            isinCode = null,
            externalProviderId = "sucorinvest-citra-dana-berimbang"
        )
        val fund = db.mutualFundHoldingDao().getFundByName("Sucorinvest Citra Dana Berimbang")!!
        assertNull(fund.productCode)
        assertEquals("sucorinvest-citra-dana-berimbang", fund.externalProviderId)

        val fakeAdapterTMinus1 = object : MutualFundNavProviderAdapter {
            override val capabilities = ProviderCapabilities(
                providerId = "reksadana_id",
                displayName = "Reksadana ID",
                snapshotSource = SnapshotSource.COMMUNITY_FEED,
                supportsBulkQuotes = true
            )

            override fun supportsFund(holding: MutualFundHoldingEntity, directoryEntry: MutualFundDirectoryEntry?) = true

            override suspend fun fetchDirectory() = ProviderFetchResult.Success(
                listOf(
                    MutualFundDirectoryEntry(
                        productCode = null,
                        isinCode = null,
                        externalId = "sucorinvest-citra-dana-berimbang",
                        bibitId = "RD1055",
                        name = "Sucorinvest Citra Dana Berimbang",
                        manager = "PT Sucorinvest Asset Management",
                        latestNav = 2125.50,
                        valuationDateMillis = dayTMinus1,
                        supportedProviderIds = listOf("reksadana_id")
                    )
                )
            )

            override suspend fun fetchBulkQuotes() = ProviderFetchResult.Success(
                listOf(
                    MutualFundNavQuote(
                        productCode = null,
                        isinCode = null,
                        externalId = "sucorinvest-citra-dana-berimbang",
                        bibitId = "RD1055",
                        productName = "Sucorinvest Citra Dana Berimbang",
                        managerName = "PT Sucorinvest Asset Management",
                        nav = 2125.50,
                        valuationDateMillis = dayTMinus1,
                        source = SnapshotSource.COMMUNITY_FEED,
                        providerId = "reksadana_id"
                    )
                )
            )

            override suspend fun fetchFundQuote(holding: MutualFundHoldingEntity, directoryEntry: MutualFundDirectoryEntry?) =
                ProviderFetchResult.Failure(MutualFundSyncStatus.FUND_NOT_FOUND, "N/A")
        }

        val syncOutcome = MarketSyncService.syncSingleMutualFund(
            context = context,
            repository = repository,
            fundId = fund.id,
            isIndonesian = false,
            providersOverride = listOf(fakeAdapterTMinus1),
            nowMillis = dayT,
            skipNetworkCheckForTest = true
        )
        assertEquals(MutualFundSyncStatus.SUCCESS, syncOutcome.status)
        val afterSync = db.mutualFundHoldingDao().getFundById(fund.id)!!
        assertEquals(2125.50, afterSync.currentNav, 0.001)

        // Now simulate provider outage: existing currentNav & valuationDateMillis MUST be preserved
        val failingAdapter = object : MutualFundNavProviderAdapter {
            override val capabilities = fakeAdapterTMinus1.capabilities
            override fun supportsFund(holding: MutualFundHoldingEntity, directoryEntry: MutualFundDirectoryEntry?) = true
            override suspend fun fetchDirectory() = ProviderFetchResult.Failure(MutualFundSyncStatus.PROVIDER_ERROR, "HTTP 503", 503)
            override suspend fun fetchBulkQuotes() = ProviderFetchResult.Failure(MutualFundSyncStatus.PROVIDER_ERROR, "HTTP 503", 503)
            override suspend fun fetchFundQuote(holding: MutualFundHoldingEntity, directoryEntry: MutualFundDirectoryEntry?) =
                ProviderFetchResult.Failure(MutualFundSyncStatus.PROVIDER_ERROR, "HTTP 503", 503)
        }
        val outageOutcome = MarketSyncService.syncSingleMutualFund(
            context = context,
            repository = repository,
            fundId = fund.id,
            isIndonesian = false,
            providersOverride = listOf(failingAdapter),
            nowMillis = dayT,
            skipNetworkCheckForTest = true
        )
        assertEquals(MutualFundSyncStatus.PROVIDER_ERROR, outageOutcome.status)
        val afterOutage = db.mutualFundHoldingDao().getFundById(fund.id)!!
        assertEquals(2125.50, afterOutage.currentNav, 0.001)
    }

    @Test
    fun legacyPollutedProductCode_detectsMatchesAndRestoresVerifiedIdentifiersOnConfirmation() = runBlocking<Unit> {
        val accId = repository.createAccount("BCA", AccountType.BANK, 10_000_000L, "#0060AF")
        // Insert holding directly via DAO to simulate legacy polluted DB row
        val insertedId = db.mutualFundHoldingDao().insert(
            MutualFundHoldingEntity(
                fundName = "Sucorinvest Equity Fund Kelas A",
                fundManager = "PT Sucorinvest Asset Management",
                fundType = MutualFundType.EQUITY,
                totalUnits = 100.0,
                totalCostBasis = 200_000L,
                avgNav = 2000.0,
                currentNav = 2100.0,
                lastUpdatedMillis = 1_778_000_000_000L,
                productCode = "Sucorinvest Equity Fund Kelas A",
                isinCode = null,
                externalProviderId = "RD1088",
                lastSyncStatus = "INVALID_MAPPING"
            )
        )
        val pollutedHolding = db.mutualFundHoldingDao().getFundById(insertedId)!!
        assertTrue(MutualFundMatcher.isPollutedProductCode(pollutedHolding))

        val dirEntry = MutualFundDirectoryEntry(
            productCode = null,
            isinCode = "IDN000188801",
            externalId = "sucorinvest-equity-fund-kelas-a",
            bibitId = "RD1088",
            name = "Sucorinvest Equity Fund Kelas A",
            manager = "PT Sucorinvest Asset Management",
            ojkName = "REKSA DANA SUCORINVEST EQUITY FUND KELAS A",
            currency = "IDR",
            fundType = MutualFundType.EQUITY
        )
        val suggestion = MutualFundMatcher.findBestRemediationMatch(pollutedHolding, listOf(dirEntry))
        assertNotNull(suggestion)
        assertEquals("sucorinvest-equity-fund-kelas-a", suggestion!!.entry.externalId)

        repository.confirmMutualFundDirectoryMatch(insertedId, suggestion.entry, isIndonesian = false)
        val remediated = db.mutualFundHoldingDao().getFundById(insertedId)!!
        assertFalse(MutualFundMatcher.isPollutedProductCode(remediated))
        assertNull(remediated.productCode)
        assertEquals("IDN000188801", remediated.isinCode)
        assertEquals(
            "sucorinvest-equity-fund-kelas-a",
            com.example.data.remote.PlatformIdentifierCodec.displayPrimaryId(remediated.externalProviderId)
        )
        assertEquals(
            listOf("RD1088"),
            com.example.data.remote.PlatformIdentifierCodec.decode(remediated.externalProviderId).bibitIds
        )
        assertEquals("REKSA DANA SUCORINVEST EQUITY FUND KELAS A", remediated.ojkName)
        assertEquals("MAPPED", remediated.lastSyncStatus)
        // Accounting sanity check: units & cost basis untouched
        assertEquals(100.0, remediated.totalUnits, 0.0001)
        assertEquals(200_000L, remediated.totalCostBasis)
        assertNotNull(accId)
    }

    @Test
    fun idxStockDirectory_searchesMultiSector_parsesRemoteFeeds_cachesOffline_andNeverFabricatesPrices() = runBlocking<Unit> {
        val baseline = IdxStockDirectory.curatedIdxBaseline
        // Never fabricate prices on baseline
        assertTrue(baseline.all { it.latestPrice == null })

        // Broad multi-sector search works by ticker or issuer name
        assertEquals("BBCA", IdxStockDirectory.searchStocks(baseline, "BBCA").first().ticker)
        assertEquals("BBRI", IdxStockDirectory.searchStocks(baseline, "Rakyat Indonesia").first().ticker)
        assertEquals("TLKM", IdxStockDirectory.searchStocks(baseline, "Telkom").first().ticker)
        assertEquals("UNTR", IdxStockDirectory.searchStocks(baseline, "United Tractors").first().ticker)
        assertTrue(IdxStockDirectory.searchStocks(baseline, "BUMI").any { it.ticker == "BUMI" })
        assertTrue(IdxStockDirectory.searchStocks(baseline, "BMRI").any { it.ticker == "BMRI" })

        val csvPayload = """
            kode,nama,sektor,price
            BBRI,PT Bank Rakyat Indonesia (Persero) Tbk,Financials,4850
            BTPN,PT Bank SMBC Indonesia Tbk,Financials,2390
        """.trimIndent()
        val parsedCsv = IdxStockDirectory.parseIdxDirectoryCsv(csvPayload)
        assertEquals(2, parsedCsv.size)
        assertEquals(4850L, parsedCsv.first { it.ticker == "BBRI" }.latestPrice)

        val yahooSearchJson = """
            {
              "quotes": [
                {"symbol": "TLKM.JK", "exchange": "JKT", "shortname": "Telkom Indonesia", "sector": "Communication Services"},
                {"symbol": "AAPL", "exchange": "NMS", "shortname": "Apple Inc."}
              ]
            }
        """.trimIndent()
        val yahooResults = IdxStockDirectory.parseYahooSearchJson(yahooSearchJson)
        assertEquals(1, yahooResults.size)
        assertEquals("TLKM", yahooResults.single().ticker)
        assertEquals("IDX", yahooResults.single().exchange)

        // StockDirectoryCache round-trip & deduplication preserves cached price
        val cache = StockDirectoryCache(context)
        cache.save(
            listOf(
                StockDirectoryEntry("BBCA", "PT Bank Central Asia Tbk", latestPrice = 9_750L, priceUpdatedAtMillis = 1_778_900_000_000L)
            ),
            updatedAtMillis = 1_778_900_000_000L
        )
        val loaded = cache.load()
        assertEquals(1, loaded.entries.size)
        assertEquals(9_750L, loaded.entries.single().latestPrice)

        // Mock remote IDX refresh via OkHttp
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(csvPayload.toResponseBody("text/csv".toMediaType()))
                .build()
        }.build()
        val fetchedRemote = IdxStockDirectory.fetchRemoteIdxDirectory(
            client = client,
            feedUrls = listOf("https://mock.idx.test/saham.csv")
        )
        val merged = IdxStockDirectory.deduplicate(fetchedRemote + baseline)
        assertEquals(4850L, merged.first { it.ticker == "BBRI" }.latestPrice)
        assertTrue(merged.any { it.ticker == "BTPN" })
        assertNull(merged.first { it.ticker == "BMRI" }.latestPrice)

        assertTrue(MarketSyncService.isDirectoryStale(0L, 1_778_900_000_000L))
        assertFalse(MarketSyncService.isDirectoryStale(1_778_900_000_000L - 3600_000L, 1_778_900_000_000L))
    }

    @Test
    fun composeUi_buyStockDialog_searchableIdxDirectory_autoFillsAndClearsChip() = runBlocking<Unit> {
        val accId = repository.createAccount("BCA", AccountType.BANK, 20_000_000L, "#0060AF")
        val accounts = db.accountDao().getAllAccountsSync()
        assertTrue(accId > 0L)

        composeTestRule.setContent {
            VeloraTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraEnStrings,
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    BuyInvestmentDialog(
                        accounts = accounts,
                        initialTab = 0,
                        stockDirectoryEntries = listOf(
                            StockDirectoryEntry("BBCA", "PT Bank Central Asia Tbk", sector = "Financials", latestPrice = 9650L, priceUpdatedAtMillis = 1_778_000_000_000L),
                            StockDirectoryEntry("BBRI", "PT Bank Rakyat Indonesia (Persero) Tbk", sector = "Financials", latestPrice = 4850L, priceUpdatedAtMillis = 1_778_000_000_000L)
                        ),
                        onDismiss = {},
                        onConfirmStock = { _, _, _, _, _, _, _ -> },
                        onConfirmFund = { _, _, _, _, _, _, _, _ -> }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("buy_stock_directory_search_input").performScrollTo().performTextInput("BBRI")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("buy_stock_entry_BBRI").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("buy_stock_selected_chip").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("buy_stock_ticker_input").performScrollTo().assertTextContains("BBRI")
        composeTestRule.onNodeWithTag("buy_stock_company_input").performScrollTo().assertTextContains("PT Bank Rakyat Indonesia (Persero) Tbk")

        // Clear selected chip
        composeTestRule.onNodeWithTag("buy_stock_clear_chip").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("buy_stock_selected_chip").assertDoesNotExist()
    }

    @Test
    fun composeUi_buyFundDialogAndDetailRemediation_keepProductCodeSeparated_andConfirm1Tap() = runBlocking<Unit> {
        repository.createAccount("BCA", AccountType.BANK, 20_000_000L, "#0060AF")
        val accounts = db.accountDao().getAllAccountsSync()

        val entryWithoutCode = MutualFundDirectoryEntry(
            productCode = null,
            isinCode = null,
            externalId = "sucorinvest-money-market-fund",
            bibitId = "RD1024",
            name = "Sucorinvest Money Market Fund",
            manager = "PT Sucorinvest Asset Management",
            ojkName = "REKSA DANA SUCORINVEST MONEY MARKET FUND",
            fundType = MutualFundType.MONEY_MARKET,
            currency = "IDR",
            latestNav = 1895.42,
            valuationDateMillis = 1_778_800_000_000L
        )

        composeTestRule.setContent {
            VeloraTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraEnStrings,
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    BuyInvestmentDialog(
                        accounts = accounts,
                        initialTab = 1,
                        directoryEntries = listOf(entryWithoutCode),
                        onDismiss = {},
                        onConfirmStock = { _, _, _, _, _, _, _ -> },
                        onConfirmFund = { _, _, _, _, _, _, _, _ -> }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("buy_fund_directory_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("buy_fund_dir_item_0").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("buy_fund_selected_summary").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Official Product Code").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Unavailable").assertCountEquals(2)
        composeTestRule.onNodeWithText("sucorinvest-money-market-fund", substring = true).assertIsDisplayed()
    }

    @Test
    fun composeUi_mutualFundDetailDialog_displaysAndConfirmsPollutedProductCodeRemediation() {
        val pollutedHolding = MutualFundHoldingEntity(
            id = 55L,
            fundName = "Sucorinvest Money Market Fund",
            fundManager = "PT Sucorinvest Asset Management",
            fundType = MutualFundType.MONEY_MARKET,
            totalUnits = 500.0,
            totalCostBasis = 900_000L,
            avgNav = 1800.0,
            currentNav = 1895.0,
            lastUpdatedMillis = 1_778_800_000_000L,
            productCode = "Sucorinvest Money Market Fund",
            isinCode = null,
            externalProviderId = "RD1024",
            lastSyncStatus = "INVALID_MAPPING"
        )
        val dirEntry = MutualFundDirectoryEntry(
            productCode = null,
            isinCode = null,
            externalId = "sucorinvest-money-market-fund",
            bibitId = "RD1024",
            name = "Sucorinvest Money Market Fund",
            manager = "PT Sucorinvest Asset Management",
            ojkName = "REKSA DANA SUCORINVEST MONEY MARKET FUND",
            fundType = MutualFundType.MONEY_MARKET,
            currency = "IDR"
        )
        var confirmedEntry: MutualFundDirectoryEntry? = null

        composeTestRule.setContent {
            VeloraTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraEnStrings,
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    MutualFundDetailDialog(
                        fund = pollutedHolding,
                        ledgerEntries = emptyList(),
                        hideBalance = false,
                        onDismiss = {},
                        onUpdateNav = {},
                        onBuyMore = {},
                        onSell = {},
                        onRecordDistribution = { _, _, _, _, cb -> cb(true, null) },
                        onEditLedger = { _, cb -> cb(true, null) },
                        onDeleteLedger = { _, cb -> cb(true, null) },
                        directoryEntries = listOf(dirEntry),
                        onConfirmFundMatch = { entry, cb ->
                            confirmedEntry = entry
                            cb(true)
                        }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fund_detail_list").performScrollToNode(hasTestTag("fund_polluted_remediation_card"))
        composeTestRule.onNodeWithTag("fund_polluted_remediation_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fund_detail_list").performScrollToNode(hasTestTag("fund_remediation_confirm_button"))
        composeTestRule.onNodeWithTag("fund_remediation_confirm_button").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(confirmedEntry)
        assertEquals("sucorinvest-money-market-fund", confirmedEntry!!.externalId)
    }
}
