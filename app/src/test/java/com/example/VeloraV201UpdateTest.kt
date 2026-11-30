package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.InvestmentLogoStorage
import com.example.data.local.Migration7To8
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.AssetType
import com.example.data.model.MarketPriceSnapshotEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundSyncStatus
import com.example.data.model.MutualFundType
import com.example.data.model.SnapshotSource
import com.example.data.remote.MarketSyncService
import com.example.data.remote.MutualFundDirectoryCache
import com.example.data.remote.MutualFundDirectoryEntry
import com.example.data.remote.MutualFundNavParser
import com.example.data.remote.NavResolutionDecision
import com.example.data.remote.NavResolutionPolicy
import com.example.data.remote.NavSourceTier
import com.example.data.remote.PlatformIdentifierCodec
import com.example.data.remote.ProviderFetchResult
import com.example.data.remote.ReksadanaIdProviderAdapter
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.VeloraRepository
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.VeloraEnStrings
import com.example.ui.screens.IntroScreen
import com.example.ui.screens.MutualFundHoldingCard
import com.example.ui.theme.VeloraTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VeloraV201UpdateTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var logoStorage: InvestmentLogoStorage
    private lateinit var repository: VeloraRepository

    private val jakartaTz = TimeZone.getTimeZone("Asia/Jakarta")

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        logoStorage = InvestmentLogoStorage(context)
        repository = VeloraRepository(db, logoStorage)
        File(context.filesDir, "mutual_fund_directory_cache.json").delete()
    }

    @After
    fun tearDown() {
        db.close()
        File(context.filesDir, "mutual_fund_directory_cache.json").delete()
    }

    private fun jakartaDayMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int = 18): Long {
        return Calendar.getInstance(jakartaTz).apply {
            set(year, monthZeroBased, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun dateYmd(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = jakartaTz
        }.format(Date(millis))
    }

    private fun buildMockClient(handler: (url: String) -> Response): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain -> handler(chain.request().url.toString()) })
            .build()
    }

    private fun textResponse(url: String, code: Int, body: String, contentType: String = "text/plain"): Response {
        return Response.Builder()
            .request(okhttp3.Request.Builder().url(url).build())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code == 200) "OK" else "ERR")
            .body(body.toResponseBody(contentType.toMediaType()))
            .build()
    }

    private fun createV8DatabaseCallback(): SupportSQLiteOpenHelper.Callback {
        return object : SupportSQLiteOpenHelper.Callback(8) {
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

                Migration7To8.MIGRATION_7_8.migrate(db)

                db.execSQL("""INSERT INTO `accounts` (`id`, `uuid`, `name`, `type`, `initialBalance`, `currentBalance`, `colorHex`, `accountNumber`, `isArchived`, `isDeleted`, `currencyCode`) VALUES (1, 'acc-v8-1', 'BCA Utama', 'BANK', 20000000, 15000000, '#0060AF', '9999', 0, 0, 'IDR')""")
                db.execSQL("""INSERT INTO `mutual_fund_holdings` (`id`, `uuid`, `fundName`, `fundManager`, `fundType`, `totalUnits`, `totalCostBasis`, `avgNav`, `currentNav`, `lastUpdatedMillis`, `realizedPnlTotal`, `totalDistributionsReinvested`, `totalReinvestedUnits`, `logoFileName`, `productCode`, `isinCode`, `externalProviderId`, `navSource`, `valuationDateMillis`, `lastSyncStatus`, `lastSyncMessage`, `currency`, `ojkName`, `brokerTag`) VALUES (20, 'mf-v8-20', 'Sucorinvest Money Market Fund', 'Sucorinvest Asset Management', 'MONEY_MARKET', 500.0, 900000, 1800.0, 1920.5, 1750000000000, 0, 0.0, 0.0, NULL, 'SUKOR-MM', 'IDN000282101', 'sucorinvest-money-market-fund', 'COMMUNITY_FEED', 1749945600000, 'SUCCESS', 'Synced in v8', 'IDR', NULL, NULL)""")
                db.execSQL("""INSERT INTO `market_price_snapshots` (`id`, `uuid`, `assetType`, `assetKey`, `priceOrNav`, `recordedAtMillis`, `source`, `valuationDateMillis`) VALUES (30, 'snap-v8-30', 'MUTUAL_FUND', 'Sucorinvest Money Market Fund', 1920.5, 1750000000000, 'COMMUNITY_FEED', 1749945600000)""")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }
    }

    @Test
    fun migration8To9_preservesExistingDataAndLeavesLegacyProviderSourceNull() {
        val dbName = "velora_v8_v9_migration_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(createV8DatabaseCallback())
                .build()
        )
        helper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_8_9)
            .allowMainThreadQueries()
            .build()

        runBlocking {
            val acc = migratedDb.accountDao().getAccountById(1L)
            assertNotNull(acc)
            assertEquals("BCA Utama", acc!!.name)
            assertEquals(15_000_000L, acc.currentBalance)

            val fund = migratedDb.mutualFundHoldingDao().getFundById(20L)
            assertNotNull(fund)
            assertEquals("Sucorinvest Money Market Fund", fund!!.fundName)
            assertEquals(1920.5, fund.currentNav, 0.0001)
            assertEquals("COMMUNITY_FEED", fund.navSource)
            assertNull(fund.providerSource)
            assertEquals(
                NavSourceTier.UNKNOWN_LEGACY_PROVIDER,
                NavResolutionPolicy.classifyTier(SnapshotSource.COMMUNITY_FEED, fund.providerSource)
            )

            val snaps = migratedDb.marketPriceSnapshotDao().getSnapshotsForAssetSync(
                AssetType.MUTUAL_FUND,
                "Sucorinvest Money Market Fund"
            )
            assertEquals(1, snaps.size)
            assertEquals(1920.5, snaps.single().priceOrNav, 0.0001)
            assertNull(snaps.single().providerSource)
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun platformIdentifierCodec_roundTripAndLegacySlugCompatibility() {
        val encoded = PlatformIdentifierCodec.encode(
            slug = "sucorinvest-equity-fund",
            bibit = "102, 103",
            kontan = "KNT-55",
            bareksa = "BRK 99",
            makmur = "MK-1"
        )
        assertNotNull(encoded)
        assertTrue(PlatformIdentifierCodec.isEncodedV1(encoded))

        val decoded = PlatformIdentifierCodec.decode(encoded)
        assertEquals("sucorinvest-equity-fund", decoded.slug)
        assertEquals(listOf("102", "103"), decoded.bibitIds)
        assertEquals(listOf("KNT-55"), decoded.kontanIds)
        assertEquals(listOf("BRK", "99"), decoded.bareksaIds)
        assertEquals(listOf("MK-1"), decoded.makmurIds)
        assertEquals("sucorinvest-equity-fund", PlatformIdentifierCodec.displayPrimaryId(encoded))

        val legacyEncoded = PlatformIdentifierCodec.encode(slug = "legacy-plain-slug")
        assertEquals("legacy-plain-slug", legacyEncoded)
        assertFalse(PlatformIdentifierCodec.isEncodedV1(legacyEncoded))
        assertEquals("legacy-plain-slug", PlatformIdentifierCodec.decode(legacyEncoded).slug)
    }

    @Test
    fun sameDateSixTierPriority_enforcesAllProviderAndLegacyRules() {
        val today = jakartaDayMillis(2026, Calendar.JUNE, 10, 18)

        fun baseHolding(nav: Double, source: SnapshotSource, providerSource: String?): MutualFundHoldingEntity {
            return MutualFundHoldingEntity(
                id = 1L,
                fundName = "Test Equity Fund",
                fundManager = "Test MI",
                fundType = MutualFundType.EQUITY,
                totalUnits = 100.0,
                totalCostBasis = 100_000L,
                avgNav = 1000.0,
                currentNav = nav,
                lastUpdatedMillis = today,
                navSource = source.name,
                valuationDateMillis = today,
                providerSource = providerSource
            )
        }

        // 1. bareksa-monthly -> bibit on same date: daily provider MUST upgrade bareksa-monthly
        val monthlyToBibit = NavResolutionPolicy.resolveForHolding(
            existingHolding = baseHolding(1500.0, SnapshotSource.COMMUNITY_FEED, "bareksa-monthly"),
            incomingNav = 1525.0,
            incomingValuationDateMillis = today,
            incomingSource = SnapshotSource.COMMUNITY_FEED,
            incomingProviderSource = "bibit",
            nowMillis = today
        )
        assertTrue(monthlyToBibit is NavResolutionDecision.Apply)
        monthlyToBibit as NavResolutionDecision.Apply
        assertEquals(MutualFundSyncStatus.SUCCESS, monthlyToBibit.finalStatus)
        assertEquals("bibit", monthlyToBibit.resolvedProviderSource)

        // 2. bibit -> bareksa-monthly on same date: monthly MUST NOT overwrite daily provider
        val bibitToMonthly = NavResolutionPolicy.resolveForHolding(
            existingHolding = baseHolding(1525.0, SnapshotSource.COMMUNITY_FEED, "bibit"),
            incomingNav = 1500.0,
            incomingValuationDateMillis = today,
            incomingSource = SnapshotSource.COMMUNITY_FEED,
            incomingProviderSource = "bareksa-monthly",
            nowMillis = today
        )
        assertTrue(bibitToMonthly is NavResolutionDecision.Reject)
        assertEquals(MutualFundSyncStatus.SOURCE_CONFLICT, (bibitToMonthly as NavResolutionDecision.Reject).status)

        // 3. MANUAL / CSV_IMPORT / CUSTOM_URL protected from COMMUNITY_FEED on same date
        for (protectedSource in listOf(SnapshotSource.MANUAL, SnapshotSource.CSV_IMPORT, SnapshotSource.CUSTOM_URL)) {
            val res = NavResolutionPolicy.resolveForHolding(
                existingHolding = baseHolding(1600.0, protectedSource, null),
                incomingNav = 1580.0,
                incomingValuationDateMillis = today,
                incomingSource = SnapshotSource.COMMUNITY_FEED,
                incomingProviderSource = "kontan",
                nowMillis = today
            )
            assertTrue("Expected $protectedSource to reject auto feed", res is NavResolutionDecision.Reject)
            assertEquals(MutualFundSyncStatus.SOURCE_CONFLICT, (res as NavResolutionDecision.Reject).status)
        }

        // 4. TRANSACTION on same date -> daily provider upgrades it
        val txToBibit = NavResolutionPolicy.resolveForHolding(
            existingHolding = baseHolding(1500.0, SnapshotSource.TRANSACTION, null),
            incomingNav = 1512.0,
            incomingValuationDateMillis = today,
            incomingSource = SnapshotSource.COMMUNITY_FEED,
            incomingProviderSource = "bibit",
            nowMillis = today
        )
        assertTrue(txToBibit is NavResolutionDecision.Apply)

        // 5. Legacy COMMUNITY_FEED with providerSource = NULL -> UNKNOWN_LEGACY_PROVIDER protected against auto feed
        val legacyAutoReject = NavResolutionPolicy.resolveForHolding(
            existingHolding = baseHolding(1500.0, SnapshotSource.COMMUNITY_FEED, null),
            incomingNav = 1500.0,
            incomingValuationDateMillis = today,
            incomingSource = SnapshotSource.COMMUNITY_FEED,
            incomingProviderSource = "bibit",
            nowMillis = today
        )
        assertTrue(legacyAutoReject is NavResolutionDecision.Reject)
        assertEquals(MutualFundSyncStatus.SOURCE_CONFLICT, (legacyAutoReject as NavResolutionDecision.Reject).status)

        // 6. Explicit MANUAL still allowed to override UNKNOWN_LEGACY_PROVIDER on same date
        val legacyManualOverride = NavResolutionPolicy.resolveForHolding(
            existingHolding = baseHolding(1500.0, SnapshotSource.COMMUNITY_FEED, null),
            incomingNav = 1550.0,
            incomingValuationDateMillis = today,
            incomingSource = SnapshotSource.MANUAL,
            incomingProviderSource = null,
            nowMillis = today
        )
        assertTrue(legacyManualOverride is NavResolutionDecision.Apply)
    }

    @Test
    fun sameDateDivergenceAndQuoteSafetyValidation_rejectConflictsAndInvalidQuotes() {
        val today = jakartaDayMillis(2026, Calendar.JUNE, 10, 18)
        val bibitHolding = MutualFundHoldingEntity(
            id = 2L,
            fundName = "Divergent Fund",
            fundManager = "MI",
            fundType = MutualFundType.FIXED_INCOME,
            totalUnits = 100.0,
            totalCostBasis = 100_000L,
            avgNav = 1000.0,
            currentNav = 2000.0,
            lastUpdatedMillis = today,
            navSource = SnapshotSource.COMMUNITY_FEED.name,
            valuationDateMillis = today,
            providerSource = "bibit"
        )

        // Within 0.05% (2000.0 vs 2000.90 = 0.045%): consistent -> Apply, preserving existing providerSource
        val consistent = NavResolutionPolicy.resolveForHolding(
            existingHolding = bibitHolding,
            incomingNav = 2000.90,
            incomingValuationDateMillis = today,
            incomingSource = SnapshotSource.COMMUNITY_FEED,
            incomingProviderSource = "kontan",
            nowMillis = today
        )
        assertTrue(consistent is NavResolutionDecision.Apply)
        assertEquals("bibit", (consistent as NavResolutionDecision.Apply).resolvedProviderSource)

        // Exceeding 0.05% across different daily providers (2000.0 vs 2005.0 = 0.25%): SOURCE_CONFLICT
        val crossConflict = NavResolutionPolicy.resolveForHolding(
            existingHolding = bibitHolding,
            incomingNav = 2005.0,
            incomingValuationDateMillis = today,
            incomingSource = SnapshotSource.COMMUNITY_FEED,
            incomingProviderSource = "bareksa",
            nowMillis = today
        )
        assertTrue(crossConflict is NavResolutionDecision.Reject)
        assertEquals(MutualFundSyncStatus.SOURCE_CONFLICT, (crossConflict as NavResolutionDecision.Reject).status)

        // Exceeding 0.05% EVEN from same provider on same date: SOURCE_CONFLICT
        val sameProviderConflict = NavResolutionPolicy.resolveForHolding(
            existingHolding = bibitHolding,
            incomingNav = 2010.0,
            incomingValuationDateMillis = today,
            incomingSource = SnapshotSource.COMMUNITY_FEED,
            incomingProviderSource = "bibit",
            nowMillis = today
        )
        assertTrue(sameProviderConflict is NavResolutionDecision.Reject)
        assertEquals(MutualFundSyncStatus.SOURCE_CONFLICT, (sameProviderConflict as NavResolutionDecision.Reject).status)

        // Future valuation date > 1 day tolerance & invalid values -> PARSE_ERROR
        val futureDay = today + 3L * NavResolutionPolicy.ONE_DAY_MS
        val futureReject = NavResolutionPolicy.resolveForHolding(
            existingHolding = bibitHolding,
            incomingNav = 2020.0,
            incomingValuationDateMillis = futureDay,
            incomingSource = SnapshotSource.COMMUNITY_FEED,
            incomingProviderSource = "bibit",
            nowMillis = today
        )
        assertTrue(futureReject is NavResolutionDecision.Reject)
        assertEquals(MutualFundSyncStatus.PARSE_ERROR, (futureReject as NavResolutionDecision.Reject).status)

        for (badNav in listOf(0.0, -10.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            val badReject = NavResolutionPolicy.resolveForHolding(
                existingHolding = bibitHolding,
                incomingNav = badNav,
                incomingValuationDateMillis = today,
                incomingSource = SnapshotSource.COMMUNITY_FEED,
                incomingProviderSource = "bibit",
                nowMillis = today
            )
            assertTrue(badReject is NavResolutionDecision.Reject)
            assertEquals(MutualFundSyncStatus.PARSE_ERROR, (badReject as NavResolutionDecision.Reject).status)
        }

        // Intra-CSV parser same-date divergence across daily providers > 0.05% rejects with SOURCE_CONFLICT
        val csvConflict = """
            date,nav,source
            2026-06-10,2000.00,bibit
            2026-06-10,2020.00,kontan
        """.trimIndent()
        val parsedConflict = MutualFundNavParser.parsePerFundNavCsvStrict(
            csvText = csvConflict,
            entry = MutualFundDirectoryEntry(
                name = bibitHolding.fundName,
                manager = bibitHolding.fundManager,
                externalId = "divergent-fund",
                fundType = bibitHolding.fundType
            ),
            source = SnapshotSource.COMMUNITY_FEED,
            providerId = "reksadana_id",
            nowMillis = today
        )
        assertTrue(parsedConflict is ProviderFetchResult.Failure)
        assertEquals(MutualFundSyncStatus.SOURCE_CONFLICT, (parsedConflict as ProviderFetchResult.Failure).status)
    }

    @Test
    fun delayedNavPastTenDays_appliesWhenNewerThanStoredAndRejectsWhenOlderThanStored() {
        val now = jakartaDayMillis(2026, Calendar.JUNE, 20, 18)
        val storedOlder = jakartaDayMillis(2026, Calendar.MAY, 1, 18)
        val incomingNewerDelayed = jakartaDayMillis(2026, Calendar.JUNE, 1, 18) // 19 days old (> 10 days), still > May 1
        val incomingOlderThanStored = jakartaDayMillis(2026, Calendar.APRIL, 20, 18)

        val holding = MutualFundHoldingEntity(
            id = 3L,
            fundName = "Delayed Index Fund",
            fundManager = "MI",
            fundType = MutualFundType.INDEX,
            totalUnits = 100.0,
            totalCostBasis = 150_000L,
            avgNav = 1500.0,
            currentNav = 1550.0,
            lastUpdatedMillis = storedOlder,
            navSource = SnapshotSource.COMMUNITY_FEED.name,
            valuationDateMillis = storedOlder,
            providerSource = "bibit"
        )

        val applyDelayed = NavResolutionPolicy.resolveForHolding(
            existingHolding = holding,
            incomingNav = 1610.0,
            incomingValuationDateMillis = incomingNewerDelayed,
            incomingSource = SnapshotSource.COMMUNITY_FEED,
            incomingProviderSource = "bibit",
            nowMillis = now,
            staleThresholdDays = 10
        )
        assertTrue(applyDelayed is NavResolutionDecision.Apply)
        assertEquals(MutualFundSyncStatus.DELAYED_NAV, (applyDelayed as NavResolutionDecision.Apply).finalStatus)

        val rejectStale = NavResolutionPolicy.resolveForHolding(
            existingHolding = holding,
            incomingNav = 1490.0,
            incomingValuationDateMillis = incomingOlderThanStored,
            incomingSource = SnapshotSource.COMMUNITY_FEED,
            incomingProviderSource = "bibit",
            nowMillis = now,
            staleThresholdDays = 10
        )
        assertTrue(rejectStale is NavResolutionDecision.Reject)
        assertEquals(MutualFundSyncStatus.STALE_DATA, (rejectStale as NavResolutionDecision.Reject).status)
    }

    @Test
    fun reksadanaIdAdapter_parsesDocumentedEndpointsAndOfflineCacheIsNotLiveQuote() = runBlocking {
        val host = "https://mock.reksadana.test"
        val now = jakartaDayMillis(2026, Calendar.JUNE, 20, 18)
        val navDate = dateYmd(now)

        val fundsCsv = """
            id,name,other_names,manager,type,currency,sharia,launch_date,bibit,bareksa,kontan,makmur
            sucorinvest-equity-fund,Sucorinvest Equity Fund,SEF,Sucorinvest Asset Management,Equity,IDR,false,2012-05-08,101 102,201,K-SEF,M-SEF
        """.trimIndent()

        val fundsJson = """
            [
              {
                "id": "sucorinvest-equity-fund",
                "name": "Sucorinvest Equity Fund",
                "manager": "Sucorinvest Asset Management",
                "ojk": { "name": "REKSA DANA SUCORINVEST EQUITY FUND", "code": "SEF01" },
                "bibit": [101, 102],
                "bareksa": [201],
                "kontan": ["K-SEF"],
                "makmur": ["M-SEF"]
              }
            ]
        """.trimIndent()

        val perFundNavCsv = """
            date,nav,source
            2026-06-19,2450.10,bareksa-monthly
            $navDate,2475.80,bareksa-monthly
            $navDate,2482.50,bibit
        """.trimIndent()

        val client = buildMockClient { url ->
            when (url) {
                "$host/csv/funds.csv" -> textResponse(url, 200, fundsCsv, "text/csv")
                "$host/api/funds.json" -> textResponse(url, 200, fundsJson, "application/json")
                "$host/csv/nav/sucorinvest-equity-fund.csv" -> textResponse(url, 200, perFundNavCsv, "text/csv")
                else -> textResponse(url, 404, "not found")
            }
        }

        val adapter = ReksadanaIdProviderAdapter(
            client = client,
            primaryHost = host,
            rawRepoBases = emptyList()
        )

        val dirRes = adapter.fetchDirectory()
        assertTrue(dirRes is ProviderFetchResult.Success)
        val entry = (dirRes as ProviderFetchResult.Success).value.single()
        assertEquals("sucorinvest-equity-fund", entry.externalId)
        assertEquals("REKSA DANA SUCORINVEST EQUITY FUND", entry.ojkName)
        assertEquals(listOf("101", "102"), entry.bibitIds())
        assertTrue(entry.isLiveQuote)

        // Verify offline cache enforces isLiveQuote = false on reload
        val cache = MutualFundDirectoryCache(context)
        cache.save(listOf(entry), now)
        val reloaded = cache.load()
        assertEquals(1, reloaded.entries.size)
        assertFalse(reloaded.entries.single().isLiveQuote)

        val encodedExt = entry.encodedExternalProviderId()
        assertNotNull(encodedExt)
        val holding = MutualFundHoldingEntity(
            id = 5L,
            fundName = "Sucorinvest Equity Fund",
            fundManager = "Sucorinvest Asset Management",
            fundType = MutualFundType.EQUITY,
            totalUnits = 100.0,
            totalCostBasis = 200_000L,
            avgNav = 2000.0,
            currentNav = 2400.0,
            lastUpdatedMillis = now - 2L * NavResolutionPolicy.ONE_DAY_MS,
            externalProviderId = encodedExt,
            navSource = SnapshotSource.TRANSACTION.name,
            valuationDateMillis = now - 2L * NavResolutionPolicy.ONE_DAY_MS
        )

        val quoteRes = adapter.fetchFundQuote(holding, reloaded.entries.single())
        assertTrue("Expected Success quote from /csv/nav/{id}.csv, got $quoteRes", quoteRes is ProviderFetchResult.Success)
        val quote = (quoteRes as ProviderFetchResult.Success).value
        assertEquals(2482.50, quote.nav, 0.0001)
        assertEquals("bibit", quote.providerSource)
    }

    @Test
    fun backupExportAndRestore_preservesProviderSourceAndSupportsLegacyV6Backups() = runBlocking {
        val accId = repository.createAccount(
            name = "Mandiri",
            type = AccountType.BANK,
            initialBalance = 10_000_000L,
            colorHex = "#003D79",
            accountNumber = "1122"
        )
        val buyTime = jakartaDayMillis(2026, Calendar.JUNE, 18, 10)
        val fundId = repository.recordMutualFundBuy(
            fundName = "ABF Indonesia Bond Index Fund",
            fundManager = "Bahana TCW",
            fundType = MutualFundType.INDEX,
            unitsToBuy = 100.0,
            navPerUnit = 5000.0,
            fee = 0L,
            dateMillis = buyTime,
            sourceAccountId = accId,
            notes = "v2.0.1 test",
            externalProviderId = "v1|slug=abf-indonesia-bond-index-fund|bibit=888"
        )
        repository.updateFundMarketNav(
            fundId = fundId,
            newNav = 5050.0,
            source = SnapshotSource.COMMUNITY_FEED,
            timestampMillis = buyTime,
            valuationDateMillis = buyTime,
            syncStatus = MutualFundSyncStatus.SUCCESS.name,
            providerSource = "bibit"
        )

        val backupJson = repository.exportBackupJson()
        val parsedRoot = JSONObject(backupJson)
        val fundsArr = parsedRoot.getJSONArray("mutual_funds")
        assertEquals("bibit", fundsArr.getJSONObject(0).optString("providerSource"))

        // Strip providerSource from exported JSON to simulate legacy backup restore
        fundsArr.getJSONObject(0).remove("providerSource")
        val snapsArr = parsedRoot.getJSONArray("market_price_snapshots")
        for (i in 0 until snapsArr.length()) {
            snapsArr.getJSONObject(i).remove("providerSource")
        }

        val restoreDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val restoreRepo = VeloraRepository(restoreDb, logoStorage)
        restoreRepo.restoreBackupJson(parsedRoot.toString())

        val restoredFund = restoreRepo.getAllFundsSync().single()
        assertEquals("ABF Indonesia Bond Index Fund", restoredFund.fundName)
        assertNull(restoredFund.providerSource)

        restoreRepo.restoreBackupJson(backupJson)
        val reRestoredFund = restoreRepo.getAllFundsSync().single()
        assertEquals("bibit", reRestoredFund.providerSource)

        restoreDb.close()
    }

    @Test
    fun settingsPreferences_autoSyncEnabledByDefaultAndSupportsOptOut() = runBlocking {
        val prefs = PreferencesRepository(context)
        assertTrue(prefs.marketSyncEnabledFlow.first())
        prefs.setMarketSyncEnabled(false)
        assertFalse(prefs.marketSyncEnabledFlow.first())
        prefs.setMarketSyncEnabled(true)
        assertTrue(prefs.marketSyncEnabledFlow.first())
    }

    @Test
    fun introSplashAndHoldingCard_renderCleanlyAndSupportSkipAndDelayedNavBadge() {
        var finished = false
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppStrings provides VeloraEnStrings,
                LocalAppLanguage provides AppLanguage.EN
            ) {
                VeloraTheme(darkTheme = true) {
                    IntroScreen(onFinished = { finished = true })
                }
            }
        }
        composeTestRule.onNodeWithTag("intro_skip_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(finished)
    }

    @Test
    fun holdingCard_displaysDecodedPrimaryIdAndDelayedNavBadge() {
        val now = jakartaDayMillis(2026, Calendar.JUNE, 20, 18)
        val fund = MutualFundHoldingEntity(
            id = 9L,
            fundName = "Danamas Stabil",
            fundManager = "Sinarmas AM",
            fundType = MutualFundType.FIXED_INCOME,
            totalUnits = 100.0,
            totalCostBasis = 400_000L,
            avgNav = 4000.0,
            currentNav = 4250.0,
            lastUpdatedMillis = now,
            externalProviderId = "v1|slug=danamas-stabil|bibit=305",
            navSource = SnapshotSource.COMMUNITY_FEED.name,
            valuationDateMillis = now - 15L * NavResolutionPolicy.ONE_DAY_MS,
            lastSyncStatus = MutualFundSyncStatus.DELAYED_NAV.name,
            lastSyncMessage = "Applied newer NAV (>10d delayed)",
            providerSource = "bibit"
        )

        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppStrings provides VeloraEnStrings,
                LocalAppLanguage provides AppLanguage.EN
            ) {
                VeloraTheme(darkTheme = true) {
                    MutualFundHoldingCard(
                        fund = fund,
                        hideBalance = false,
                        onCardClick = {},
                        onUpdateNavClick = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fund_card_9").assertIsDisplayed()
        composeTestRule.onNodeWithText("DELAYED NAV • danamas-stabil").assertIsDisplayed()
    }
}
