package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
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
import com.example.data.remote.CustomUrlProviderAdapter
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
import com.example.data.repository.VeloraRepository
import com.example.ui.components.BuyInvestmentDialog
import com.example.ui.components.MutualFundDetailDialog
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.VeloraEnStrings
import com.example.ui.screens.MutualFundHoldingCard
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
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VeloraUniversalMutualFundSyncTest {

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
            .addInterceptor(Interceptor { chain ->
                val url = chain.request().url.toString()
                handler(url)
            })
            .build()
    }

    private fun textResponse(
        url: String,
        code: Int,
        body: String,
        contentType: String = "text/plain"
    ): Response {
        val req = okhttp3.Request.Builder().url(url).build()
        return Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code in 200..299) "OK" else "Error")
            .body(body.toResponseBody(contentType.toMediaType()))
            .build()
    }

    @Test
    fun fundDirectoryParser_andPersistentCache_supportAllManagersAndFundTypes() = runBlocking {
        val fundsCsv = """
            id,current_id,name,other_names,manager,type,currency,sharia,launch_date,bibit,bareksa,kontan,makmur,ojk
            majoris-pasar-uang-syariah-indonesia,majoris-pasar-uang-syariah-indonesia,Majoris Pasar Uang Syariah Indonesia,,PT Majoris Asset Management,Money Market,IDR,true,2019-06-20,3265,2411,MAJORISPU,,MPUSI01
            sucorinvest-money-market-fund,sucorinvest-money-market-fund,Sucorinvest Money Market Fund,,PT Sucorinvest Asset Management,Money Market,IDR,false,2014-10-20,255,141,SUCORMM,,SUCMM01
            manulife-obligasi-unggulan-kelas-a,manulife-obligasi-unggulan-kelas-a,Manulife Obligasi Unggulan Kelas A,,PT Manulife Aset Manajemen Indonesia,Fixed Income,IDR,false,2004-08-01,88,205,MANOU,,MANOU01
            schroder-dana-prestasi-plus,schroder-dana-prestasi-plus,Schroder Dana Prestasi Plus,,PT Schroder Investment Management Indonesia,Equity,IDR,false,2000-09-25,15,44,SCHDPP,,SCHDP01
            bnp-paribas-equitra,bnp-paribas-equitra,BNP Paribas Equitra,,PT BNP Paribas Asset Management,Mixed,IDR,false,1997-01-01,55,77,BNPEQ,,BNPEQ01
            avrist-indeks-lq45,avrist-indeks-lq45,Avrist Indeks LQ45,,PT Avrist Asset Management,Index,IDR,false,2018-03-10,410,512,AVRLQ,,AVRLQ45
            bnp-paribas-pesona-syariah,bnp-paribas-pesona-syariah,BNP Paribas Pesona Syariah,,PT BNP Paribas Asset Management,Equity,IDR,true,2007-04-16,120,190,BNPSYA,,BNPSY01
        """.trimIndent()

        val parsed = MutualFundNavParser.parseDirectoryCsvStrict(fundsCsv)
        assertTrue(parsed is ProviderFetchResult.Success)
        val entries = (parsed as ProviderFetchResult.Success).value.second
        assertEquals(7, entries.size)

        val majoris = entries.first { it.name.contains("Majoris") }
        assertEquals(MutualFundType.MONEY_MARKET, majoris.fundType)
        assertTrue(majoris.isSharia)
        assertEquals("PT Majoris Asset Management", majoris.manager)
        assertEquals("3265", majoris.bibitId)
        assertEquals("MPUSI01", majoris.ojkCode)

        assertEquals(MutualFundType.MONEY_MARKET, entries[1].fundType)
        assertFalse(entries[1].isSharia)
        assertEquals(MutualFundType.FIXED_INCOME, entries[2].fundType)
        assertEquals(MutualFundType.EQUITY, entries[3].fundType)
        assertEquals(MutualFundType.BALANCED, entries[4].fundType)
        assertEquals(MutualFundType.INDEX, entries[5].fundType)
        assertTrue(entries[6].isSharia)

        val cache = MutualFundDirectoryCache(context)
        val savedAt = 1_780_000_000_000L
        cache.save(entries, savedAt)
        val reloaded = cache.load()
        assertEquals(savedAt, reloaded.updatedAtMillis)
        assertEquals(7, reloaded.entries.size)
        assertTrue(reloaded.entries.any { it.fundType == MutualFundType.INDEX && it.name == "Avrist Indeks LQ45" })
        assertTrue(reloaded.entries.any { it.isSharia && it.name == "BNP Paribas Pesona Syariah" })
    }

    @Test
    fun matcherEngine_enforcesIsinOverExternalIdOverProductCode_andNeverMapsByNameAlone() {
        val quotes = listOf(
            MutualFundNavQuote(
                productCode = "CODE-A",
                isinCode = "IDN000111101",
                externalId = "ext-a",
                productName = "Majoris Pasar Uang Syariah Indonesia",
                managerName = "PT Majoris Asset Management",
                nav = 1234.56,
                valuationDateMillis = 1_780_000_000_000L,
                source = SnapshotSource.COMMUNITY_FEED
            ),
            MutualFundNavQuote(
                productCode = "SHARED",
                isinCode = "IDN000222202",
                externalId = "ext-b",
                productName = "Sucorinvest Money Market Fund",
                managerName = "PT Sucorinvest Asset Management",
                nav = 1988.40,
                valuationDateMillis = 1_780_000_000_000L,
                source = SnapshotSource.COMMUNITY_FEED
            )
        )

        // Holding without any identifiers -> NEVER auto-matched solely by name & manager
        val noIdHolding = MutualFundHoldingEntity(
            id = 1L,
            fundName = "Majoris Pasar Uang Syariah Indonesia",
            fundManager = "PT Majoris Asset Management",
            fundType = MutualFundType.MONEY_MARKET,
            totalUnits = 100.0,
            totalCostBasis = 120_000L,
            avgNav = 1200.0,
            currentNav = 1200.0,
            lastUpdatedMillis = 1_700_000_000_000L
        )
        assertFalse(MutualFundMatcher.hasValidIdentifiers(noIdHolding))
        assertNull(MutualFundMatcher.matchQuoteForHolding(noIdHolding, quotes))

        // Priority test: ISIN wins over External ID and Product Code even when code points elsewhere
        val isinPriorityHolding = noIdHolding.copy(
            isinCode = "IDN000111101",
            externalProviderId = "ext-b",
            productCode = "SHARED"
        )
        assertEquals(1234.56, MutualFundMatcher.matchQuoteForHolding(isinPriorityHolding, quotes)?.nav ?: 0.0, 0.001)

        // Priority test: External ID wins over Product Code
        val extPriorityHolding = noIdHolding.copy(
            fundName = "Sucorinvest Money Market Fund",
            fundManager = "Sucor AM",
            externalProviderId = "ext-b",
            productCode = "CODE-A"
        )
        assertEquals(1988.40, MutualFundMatcher.matchQuoteForHolding(extPriorityHolding, quotes)?.nav ?: 0.0, 0.001)

        // Conflicting supporting name verification rejects accidental mis-mapped ISIN
        val mismatchedHolding = noIdHolding.copy(
            fundName = "Schroder Dana Prestasi Plus",
            fundManager = "PT Schroder Investment Management",
            isinCode = "IDN000111101" // Belongs to Majoris!
        )
        assertNull(MutualFundMatcher.matchQuoteForHolding(mismatchedHolding, quotes))

        // Invalid ISIN format flagged clearly
        val badIsin = noIdHolding.copy(isinCode = "INVALID")
        assertFalse(MutualFundMatcher.validateIdentifiers(badIsin).isValid)
    }

    @Test
    fun syncPortfolioPrices_updatesDiverseMutualFunds_distinguishesDates_andDeduplicatesSnapshots() = runBlocking {
        val now = jakartaDayMillis(2026, Calendar.MAY, 15, hour = 19)
        val valDateDay1 = jakartaDayMillis(2026, Calendar.MAY, 15, hour = 0)
        val valDateStr = dateYmd(valDateDay1)
        val prevDayStr = dateYmd(jakartaDayMillis(2026, Calendar.MAY, 14, hour = 0))

        val fundsCsv = """
            id,current_id,name,other_names,manager,type,currency,sharia,launch_date,bibit,bareksa,kontan,makmur,ojk
            majoris-pasar-uang-syariah-indonesia,majoris-pasar-uang-syariah-indonesia,Majoris Pasar Uang Syariah Indonesia,,PT Majoris Asset Management,Money Market,IDR,true,2019-06-20,3265,,,,MPUSI
            sucorinvest-money-market-fund,sucorinvest-money-market-fund,Sucorinvest Money Market Fund,,PT Sucorinvest Asset Management,Money Market,IDR,false,2014-10-20,255,,,,SUCMM
            manulife-obligasi-unggulan-kelas-a,manulife-obligasi-unggulan-kelas-a,Manulife Obligasi Unggulan Kelas A,,PT Manulife Aset Manajemen Indonesia,Fixed Income,IDR,false,2004-08-01,88,,,,MANOU
            schroder-dana-prestasi-plus,schroder-dana-prestasi-plus,Schroder Dana Prestasi Plus,,PT Schroder Investment Management Indonesia,Equity,IDR,false,2000-09-25,15,,,,SCHDP
            bnp-paribas-pesona-syariah,bnp-paribas-pesona-syariah,BNP Paribas Pesona Syariah,,PT BNP Paribas Asset Management,Equity,IDR,true,2007-04-16,120,,,,BNPSY
        """.trimIndent()

        val client = buildMockClient { url ->
            when {
                url.endsWith("/data/funds.csv") -> textResponse(url, 200, fundsCsv, "text/csv")
                url.endsWith("/api/funds/majoris-pasar-uang-syariah-indonesia.json") -> textResponse(
                    url,
                    200,
                    """{"id":"majoris-pasar-uang-syariah-indonesia","name":"Majoris Pasar Uang Syariah Indonesia","manager":"PT Majoris Asset Management","ojk":"MPUSI","nav":1412.78,"date":"$valDateStr"}""",
                    "application/json"
                )
                url.endsWith("/api/funds/sucorinvest-money-market-fund/nav.csv") -> textResponse(
                    url,
                    200,
                    "date,nav\n$prevDayStr,1980.10\n$valDateStr,1982.35",
                    "text/csv"
                )
                url.endsWith("/api/funds/manulife-obligasi-unggulan-kelas-a/nav.csv") -> textResponse(
                    url,
                    200,
                    "date,nav\n$valDateStr,3421.90",
                    "text/csv"
                )
                url.endsWith("/api/funds/schroder-dana-prestasi-plus.json") -> textResponse(
                    url,
                    200,
                    """{"id":"schroder-dana-prestasi-plus","name":"Schroder Dana Prestasi Plus","history":[{"date":"$prevDayStr","nav":32100.0},{"date":"$valDateStr","nav":32450.25}]}""",
                    "application/json"
                )
                url.endsWith("/data/bibit/nav/120.csv") -> textResponse(
                    url,
                    200,
                    "date,nav\n$valDateStr,2675.60",
                    "text/csv"
                )
                else -> textResponse(url, 404, "Not found")
            }
        }

        val accId = repository.createAccount("BCA", AccountType.BANK, 100_000_000L, "#0060AF")
        repository.recordMutualFundBuy("Majoris Pasar Uang Syariah Indonesia", "PT Majoris Asset Management", MutualFundType.MONEY_MARKET, 1000.0, 1400.0, 0L, now - 86_400_000L, accId, null, productCode = "MPUSI", externalProviderId = "majoris-pasar-uang-syariah-indonesia")
        repository.recordMutualFundBuy("Sucorinvest Money Market Fund", "PT Sucorinvest Asset Management", MutualFundType.MONEY_MARKET, 500.0, 1950.0, 0L, now - 86_400_000L, accId, null, externalProviderId = "sucorinvest-money-market-fund")
        repository.recordMutualFundBuy("Manulife Obligasi Unggulan Kelas A", "PT Manulife Aset Manajemen Indonesia", MutualFundType.FIXED_INCOME, 300.0, 3400.0, 0L, now - 86_400_000L, accId, null, externalProviderId = "manulife-obligasi-unggulan-kelas-a")
        repository.recordMutualFundBuy("Schroder Dana Prestasi Plus", "PT Schroder Investment Management Indonesia", MutualFundType.EQUITY, 100.0, 31000.0, 0L, now - 86_400_000L, accId, null, productCode = "SCHDP")
        repository.recordMutualFundBuy("BNP Paribas Pesona Syariah", "PT BNP Paribas Asset Management", MutualFundType.SHARIA, 400.0, 2600.0, 0L, now - 86_400_000L, accId, null, externalProviderId = "bnp-paribas-pesona-syariah")

        val summary = MarketSyncService.syncPortfolioPrices(
            context = context,
            repository = repository,
            isIndonesian = false,
            providersOverride = listOf(ReksadanaIdProviderAdapter(client)),
            nowMillis = now,
            skipNetworkCheckForTest = true
        )

        assertEquals("SYNCED", summary.status)
        assertEquals(5, summary.updatedFundsCount)
        assertEquals(5, summary.totalFundsCount)

        val f1 = db.mutualFundHoldingDao().getFundByName("Majoris Pasar Uang Syariah Indonesia")!!
        val f2 = db.mutualFundHoldingDao().getFundByName("Sucorinvest Money Market Fund")!!
        val f3 = db.mutualFundHoldingDao().getFundByName("Manulife Obligasi Unggulan Kelas A")!!
        val f4 = db.mutualFundHoldingDao().getFundByName("Schroder Dana Prestasi Plus")!!
        val f5 = db.mutualFundHoldingDao().getFundByName("BNP Paribas Pesona Syariah")!!

        assertEquals(1412.78, f1.currentNav, 0.001)
        assertEquals(1982.35, f2.currentNav, 0.001)
        assertEquals(3421.90, f3.currentNav, 0.001)
        assertEquals(32450.25, f4.currentNav, 0.001)
        assertEquals(2675.60, f5.currentNav, 0.001)

        listOf(f1, f2, f3, f4, f5).forEach {
            assertEquals(MutualFundSyncStatus.SUCCESS.name, it.lastSyncStatus)
            assertEquals(valDateDay1, it.valuationDateMillis)
            assertEquals(now, it.lastUpdatedMillis)
            assertTrue("Valuation date must differ from sync timestamp", it.valuationDateMillis != it.lastUpdatedMillis)
        }

        // Sync again on same valuation day at a later hour -> NO duplicate snapshot created, history preserved
        val secondRunNow = now + 3_600_000L
        MarketSyncService.syncPortfolioPrices(
            context = context,
            repository = repository,
            isIndonesian = false,
            providersOverride = listOf(ReksadanaIdProviderAdapter(client)),
            nowMillis = secondRunNow,
            skipNetworkCheckForTest = true
        )
        val majorisSnaps = db.marketPriceSnapshotDao().getSnapshotsForAssetSync(AssetType.MUTUAL_FUND, f1.fundName)
        // Expected: 1 buy snapshot (yesterday) + 1 sync snapshot (today) = 2 distinct days, NOT 3
        assertEquals(2, majorisSnaps.size)
    }

    @Test
    fun syncEngine_reportsAllEightSpecificStatuses_andPreservesLastKnownNavOnFailure() = runBlocking {
        val now = jakartaDayMillis(2026, Calendar.MAY, 15, hour = 17)
        val freshDate = dateYmd(jakartaDayMillis(2026, Calendar.MAY, 15, hour = 0))
        val staleDate = dateYmd(jakartaDayMillis(2026, Calendar.MARCH, 1, hour = 0))

        val accId = repository.createAccount("Mandiri", AccountType.BANK, 50_000_000L, "#003D79")
        val txDate = now - 5 * 86_400_000L

        // 1. SUCCESS
        repository.recordMutualFundBuy("Fund Success", "Manajer A", MutualFundType.MONEY_MARKET, 100.0, 1500.0, 0L, txDate, accId, null, productCode = "FN-OK", externalProviderId = "fn-ok")
        // 2. FUND_NOT_FOUND (HTTP 404)
        repository.recordMutualFundBuy("Fund Missing", "Manajer A", MutualFundType.FIXED_INCOME, 100.0, 2100.0, 0L, txDate, accId, null, productCode = "FN-404", externalProviderId = "fn-404")
        // 3. FUND_NOT_SUPPORTED (Foreign ISIN not covered by Indonesian providers)
        repository.recordMutualFundBuy("US Vanguard Global", "Vanguard", MutualFundType.INDEX, 50.0, 50000.0, 0L, txDate, accId, null, isinCode = "US9229087690")
        // 4. INVALID_MAPPING (No IDs at all)
        repository.recordMutualFundBuy("Unmapped Mixed Fund", "Manajer B", MutualFundType.BALANCED, 100.0, 1800.0, 0L, txDate, accId, null)
        // 5. NETWORK_ERROR (IOException)
        repository.recordMutualFundBuy("Fund Network Drop", "Manajer C", MutualFundType.EQUITY, 100.0, 3200.0, 0L, txDate, accId, null, externalProviderId = "fn-net")
        // 6. PROVIDER_ERROR (HTTP 503)
        repository.recordMutualFundBuy("Fund Server 503", "Manajer C", MutualFundType.EQUITY, 100.0, 4100.0, 0L, txDate, accId, null, externalProviderId = "fn-503")
        // 7. PARSE_ERROR (Malformed HTML / invalid JSON)
        repository.recordMutualFundBuy("Fund Corrupt Payload", "Manajer D", MutualFundType.SHARIA, 100.0, 1900.0, 0L, txDate, accId, null, externalProviderId = "fn-parse")
        // 8. STALE_DATA (March date > 10 days old)
        repository.recordMutualFundBuy("Fund Stale Nav", "Manajer E", MutualFundType.MONEY_MARKET, 100.0, 1650.0, 0L, txDate, accId, null, externalProviderId = "fn-stale")

        val client = buildMockClient { url ->
            when {
                url.endsWith("/data/funds.csv") -> textResponse(url, 404, "no csv")
                url.endsWith("/api/funds/fn-ok.json") -> textResponse(url, 200, """{"id":"fn-ok","name":"Fund Success","nav":1555.0,"date":"$freshDate"}""", "application/json")
                url.endsWith("/api/funds/fn-404.json") || url.endsWith("/api/funds/fn-404/nav.csv") -> textResponse(url, 404, "Not Found")
                url.contains("fn-net") -> throw IOException("Simulated timeout")
                url.contains("fn-503") -> textResponse(url, 503, "Service Unavailable")
                url.endsWith("/api/funds/fn-parse.json") -> textResponse(url, 200, "<html><body>Bad Gateway</body></html>", "text/html")
                url.endsWith("/api/funds/fn-parse/nav.csv") -> textResponse(url, 200, "not,a,valid,nav,csv", "text/csv")
                url.endsWith("/api/funds/fn-stale.json") -> textResponse(url, 200, """{"id":"fn-stale","name":"Fund Stale Nav","nav":1100.0,"date":"$staleDate"}""", "application/json")
                else -> textResponse(url, 404, "Not Found")
            }
        }

        val summary = MarketSyncService.syncPortfolioPrices(
            context = context,
            repository = repository,
            isIndonesian = false,
            providersOverride = listOf(ReksadanaIdProviderAdapter(client)),
            nowMillis = now,
            staleThresholdDays = 10,
            skipNetworkCheckForTest = true
        )

        assertEquals(1, summary.updatedFundsCount)
        assertEquals(8, summary.totalFundsCount)

        val sOk = db.mutualFundHoldingDao().getFundByName("Fund Success")!!
        val s404 = db.mutualFundHoldingDao().getFundByName("Fund Missing")!!
        val sUnsup = db.mutualFundHoldingDao().getFundByName("US Vanguard Global")!!
        val sInv = db.mutualFundHoldingDao().getFundByName("Unmapped Mixed Fund")!!
        val sNet = db.mutualFundHoldingDao().getFundByName("Fund Network Drop")!!
        val sProv = db.mutualFundHoldingDao().getFundByName("Fund Server 503")!!
        val sParse = db.mutualFundHoldingDao().getFundByName("Fund Corrupt Payload")!!
        val sStale = db.mutualFundHoldingDao().getFundByName("Fund Stale Nav")!!

        assertEquals(MutualFundSyncStatus.SUCCESS.name, sOk.lastSyncStatus)
        assertEquals(1555.0, sOk.currentNav, 0.001)

        assertEquals(MutualFundSyncStatus.FUND_NOT_FOUND.name, s404.lastSyncStatus)
        assertEquals(2100.0, s404.currentNav, 0.001)

        assertEquals(MutualFundSyncStatus.FUND_NOT_SUPPORTED.name, sUnsup.lastSyncStatus)
        assertEquals(50000.0, sUnsup.currentNav, 0.001)

        assertEquals(MutualFundSyncStatus.INVALID_MAPPING.name, sInv.lastSyncStatus)
        assertEquals(1800.0, sInv.currentNav, 0.001)

        assertEquals(MutualFundSyncStatus.NETWORK_ERROR.name, sNet.lastSyncStatus)
        assertEquals(3200.0, sNet.currentNav, 0.001)

        assertEquals(MutualFundSyncStatus.PROVIDER_ERROR.name, sProv.lastSyncStatus)
        assertEquals(4100.0, sProv.currentNav, 0.001)

        assertEquals(MutualFundSyncStatus.PARSE_ERROR.name, sParse.lastSyncStatus)
        assertEquals(1900.0, sParse.currentNav, 0.001)

        assertEquals(MutualFundSyncStatus.STALE_DATA.name, sStale.lastSyncStatus)
        assertEquals(1650.0, sStale.currentNav, 0.001) // Never overwritten with stale 1100.0
    }

    @Test
    fun customProviderAdapter_integratesWithRegistryCoverageAndFallback() = runBlocking {
        val now = jakartaDayMillis(2026, Calendar.MAY, 15, hour = 16)
        val freshDate = dateYmd(now)
        val mockClient = buildMockClient { url ->
            if (url == "https://nav.example.com/feed.json") {
                textResponse(
                    url,
                    200,
                    """[{"productCode":"BKM-MM","isinCode":"IDN000888801","name":"Batavia Dana Kas Maxima","manager":"PT Batavia Prosperindo Aset Manajemen","type":"Money Market","nav":1790.45,"valuationDate":"$freshDate"}]""",
                    "application/json"
                )
            } else {
                textResponse(url, 404, "Not found")
            }
        }
        val restrictedAdapter = object : MutualFundNavProviderAdapter {
            override val capabilities = ProviderCapabilities(
                providerId = "mm_only",
                displayName = "Money Market Only",
                snapshotSource = SnapshotSource.CUSTOM_URL,
                supportedTypes = setOf(MutualFundType.MONEY_MARKET)
            )
            override fun supportsFund(holding: MutualFundHoldingEntity, directoryEntry: MutualFundDirectoryEntry?): Boolean =
                holding.fundType == MutualFundType.MONEY_MARKET
            override suspend fun fetchDirectory() = ProviderFetchResult.Success(emptyList<MutualFundDirectoryEntry>())
            override suspend fun fetchFundQuote(holding: MutualFundHoldingEntity, directoryEntry: MutualFundDirectoryEntry?) =
                ProviderFetchResult.Failure(MutualFundSyncStatus.FUND_NOT_FOUND, "Not found")
        }

        val registry = MutualFundProviderRegistry(
            listOf(restrictedAdapter, CustomUrlProviderAdapter(mockClient, "https://nav.example.com/feed.json"))
        )
        val bulk = registry.fetchBulkQuotesByProvider()

        val mmHolding = MutualFundHoldingEntity(
            id = 1L, fundName = "Batavia Dana Kas Maxima", fundManager = "Batavia", fundType = MutualFundType.MONEY_MARKET,
            totalUnits = 100.0, totalCostBasis = 175_000L, avgNav = 1750.0, currentNav = 1750.0, lastUpdatedMillis = now,
            isinCode = "IDN000888801"
        )
        val outcome = registry.syncFund(mmHolding, emptyList(), bulk, now)
        assertEquals(MutualFundSyncStatus.SUCCESS, outcome.status)
        assertEquals(1790.45, outcome.quote?.nav ?: 0.0, 0.001)
    }

    @Test
    fun buyDialogAndHoldingCard_provideDirectorySearchAndClearSyncStatus() {
        val sampleDir = listOf(
            MutualFundDirectoryEntry(
                productCode = "MPUSI",
                isinCode = "IDN000444401",
                externalId = "majoris-pasar-uang-syariah-indonesia",
                name = "Majoris Pasar Uang Syariah Indonesia",
                manager = "PT Majoris Asset Management",
                latestNav = 1415.25,
                fundType = MutualFundType.MONEY_MARKET,
                isSharia = true
            ),
            MutualFundDirectoryEntry(
                productCode = "AVRLQ45",
                isinCode = "IDN000555502",
                externalId = "avrist-indeks-lq45",
                name = "Avrist Indeks LQ45",
                manager = "PT Avrist Asset Management",
                latestNav = 1050.80,
                fundType = MutualFundType.INDEX,
                isSharia = false
            )
        )
        val accounts = listOf(
            com.example.data.model.AccountEntity(id = 1L, name = "BCA", type = AccountType.BANK, initialBalance = 10_000_000L, currentBalance = 10_000_000L)
        )

        var capturedCode: String? = null
        var capturedIsin: String? = null
        var capturedExtId: String? = null

        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppLanguage provides AppLanguage.EN,
                LocalAppStrings provides VeloraEnStrings
            ) {
                VeloraTheme(darkTheme = true) {
                    BuyInvestmentDialog(
                        accounts = accounts,
                        initialTab = 1,
                        directoryEntries = sampleDir,
                        onDismiss = {},
                        onConfirmStock = { _, _, _, _, _, _, _ -> },
                        onConfirmFund = { _, _, _, _, _, _, _, _ -> },
                        onConfirmFundWithIds = { _, _, _, _, _, _, _, code, isin, extId, cb ->
                            capturedCode = code
                            capturedIsin = isin
                            capturedExtId = extId
                            cb(true, null)
                        }
                    )
                }
            }
        }

        // User searches by product name without needing to understand IDs
        composeTestRule.onNodeWithTag("buy_fund_directory_toggle").performClick()
        composeTestRule.onNodeWithTag("buy_fund_directory_search_input").performScrollTo().performTextInput("Majoris")
        composeTestRule.onNodeWithText("Majoris Pasar Uang Syariah Indonesia").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("buy_fund_units_input").performScrollTo().performTextInput("100")
        composeTestRule.onNodeWithTag("buy_investment_confirm_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("MPUSI", capturedCode)
        assertEquals("IDN000444401", capturedIsin)
        assertEquals("majoris-pasar-uang-syariah-indonesia", capturedExtId)
    }

    @Test
    fun holdingCardAndDetailSheet_renderExactStatusLabelsAndValuationVsSyncTimes() {
        val sampleFund = MutualFundHoldingEntity(
            id = 42L,
            fundName = "Avrist Indeks LQ45",
            fundManager = "PT Avrist Asset Management",
            fundType = MutualFundType.INDEX,
            totalUnits = 250.0,
            totalCostBasis = 250_000L,
            avgNav = 1000.0,
            currentNav = 1050.80,
            lastUpdatedMillis = 1_780_000_000_000L,
            valuationDateMillis = 1_779_910_000_000L,
            productCode = "AVRLQ45",
            navSource = SnapshotSource.COMMUNITY_FEED.name,
            lastSyncStatus = MutualFundSyncStatus.STALE_DATA.name,
            lastSyncMessage = "Provider NAV date is stale; retaining stored NAV"
        )

        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppLanguage provides AppLanguage.EN,
                LocalAppStrings provides VeloraEnStrings
            ) {
                VeloraTheme(darkTheme = true) {
                    MutualFundHoldingCard(
                        fund = sampleFund,
                        hideBalance = false,
                        onCardClick = {},
                        onUpdateNavClick = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("STALE DATA • AVRLQ45", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("NAV Date:", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Synced:", substring = true).assertIsDisplayed()
    }
}
