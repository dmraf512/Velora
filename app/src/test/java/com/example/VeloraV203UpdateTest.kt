package com.example

import android.app.UiModeManager
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.InvestmentLogoStorage
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundSyncStatus
import com.example.data.model.MutualFundType
import com.example.data.model.SnapshotSource
import com.example.data.remote.EndpointCandidateResult
import com.example.data.remote.MarketSyncService
import com.example.data.remote.MutualFundDirectoryEntry
import com.example.data.remote.MutualFundNavParser
import com.example.data.remote.MutualFundNavProviderAdapter
import com.example.data.remote.MutualFundNavQuote
import com.example.data.remote.MutualFundProviderRegistry
import com.example.data.remote.MutualFundSyncDiagnosticsStore
import com.example.data.remote.NavResolutionDecision
import com.example.data.remote.NavResolutionPolicy
import com.example.data.remote.NavSourceTier
import com.example.data.remote.PlatformIdentifierCodec
import com.example.data.remote.ProviderAttemptDecision
import com.example.data.remote.ProviderAttemptDiagnostic
import com.example.data.remote.ProviderCapabilities
import com.example.data.remote.ProviderFetchResult
import com.example.data.repository.VeloraRepository
import com.example.ui.components.MutualFundDetailDialog
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.VeloraEnStrings
import com.example.ui.screens.IntroScreen
import com.example.ui.theme.ThemeStartupMirror
import com.example.ui.theme.VeloraTheme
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VeloraV203UpdateTest {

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
        File(context.filesDir, "velora_fund_sync_diagnostics.json").delete()
        context.getSharedPreferences("velora_startup_theme_mirror", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @After
    fun tearDown() {
        db.close()
        File(context.filesDir, "mutual_fund_directory_cache.json").delete()
        File(context.filesDir, "velora_fund_sync_diagnostics.json").delete()
    }

    private fun jakartaDayMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int = 0): Long {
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

    private class FakeCandidateAdapter(
        override val capabilities: ProviderCapabilities,
        private val candidates: List<EndpointCandidateResult>
    ) : MutualFundNavProviderAdapter {
        override fun supportsFund(holding: MutualFundHoldingEntity, directoryEntry: MutualFundDirectoryEntry?): Boolean = true
        override suspend fun fetchDirectory(): ProviderFetchResult<List<MutualFundDirectoryEntry>> =
            ProviderFetchResult.Success(emptyList())

        override suspend fun fetchFundQuote(
            holding: MutualFundHoldingEntity,
            directoryEntry: MutualFundDirectoryEntry?
        ): ProviderFetchResult<MutualFundNavQuote> {
            return candidates.firstOrNull { it.result is ProviderFetchResult.Success }?.result
                ?: ProviderFetchResult.Failure(MutualFundSyncStatus.FUND_NOT_FOUND, "None")
        }

        override suspend fun fetchCandidateQuotes(
            holding: MutualFundHoldingEntity,
            directoryEntry: MutualFundDirectoryEntry?
        ): List<EndpointCandidateResult> = candidates
    }

    private fun fakeHolding(
        id: Long = 832L,
        nav: Double = 1505.0,
        valuationDayMillis: Long = 0L,
        navSource: String = SnapshotSource.COMMUNITY_FEED.name,
        providerSource: String? = "bibit"
    ): MutualFundHoldingEntity {
        return MutualFundHoldingEntity(
            id = id,
            fundName = "Majoris Pasar Uang Syariah Indonesia",
            fundManager = "PT Majoris Asset Management",
            fundType = MutualFundType.MONEY_MARKET,
            totalUnits = 100.0,
            totalCostBasis = 150_500L,
            avgNav = 1505.0,
            currentNav = nav,
            lastUpdatedMillis = valuationDayMillis,
            productCode = "RD832",
            externalProviderId = PlatformIdentifierCodec.encode("RD832", bibit = "RD832", bareksa = "3035", kontan = "15396"),
            navSource = navSource,
            valuationDateMillis = valuationDayMillis,
            providerSource = providerSource
        )
    }

    // -----------------------------------------------------------------------------------------
    // 1. DETERMINISTIC ORDER-INDEPENDENT CANDIDATE ARBITRATION
    // -----------------------------------------------------------------------------------------

    @Test
    fun arbitration_selectsNewestValidDateAcrossAllProviders_independentOfOrder() = runBlocking {
        val nov18 = jakartaDayMillis(2026, Calendar.NOVEMBER, 18)
        val oct08 = jakartaDayMillis(2026, Calendar.OCTOBER, 8)
        val nov20 = jakartaDayMillis(2026, Calendar.NOVEMBER, 20)
        val nov21 = jakartaDayMillis(2026, Calendar.NOVEMBER, 21)

        val holding = fakeHolding(nav = 1505.0, valuationDayMillis = nov18, providerSource = "bibit")
        val capsA = ProviderCapabilities("prov_a", "Provider A", SnapshotSource.COMMUNITY_FEED, false, false, true)
        val capsB = ProviderCapabilities("prov_b", "Provider B", SnapshotSource.COMMUNITY_FEED, false, false, true)

        val cStale = EndpointCandidateResult(
            endpointLabel = "Kontan Old",
            providerOrigin = "kontan",
            sanitizedTarget = "https://example.com/kontan.csv",
            httpCode = 200,
            result = ProviderFetchResult.Success(
                MutualFundNavQuote(
                    productCode = "RD832",
                    externalId = "RD832",
                    productName = "Majoris Pasar Uang Syariah Indonesia",
                    nav = 1497.43,
                    valuationDateMillis = oct08,
                    source = SnapshotSource.COMMUNITY_FEED,
                    providerSource = "kontan"
                )
            )
        )
        val cNov20Bibit = EndpointCandidateResult(
            endpointLabel = "Bibit Nov20",
            providerOrigin = "bibit",
            sanitizedTarget = "https://example.com/bibit.csv",
            httpCode = 200,
            result = ProviderFetchResult.Success(
                MutualFundNavQuote(
                    productCode = "RD832",
                    externalId = "RD832",
                    productName = "Majoris Pasar Uang Syariah Indonesia",
                    nav = 1507.2054,
                    valuationDateMillis = nov20,
                    source = SnapshotSource.COMMUNITY_FEED,
                    providerSource = "bibit"
                )
            )
        )
        val cNov21Kontan = EndpointCandidateResult(
            endpointLabel = "Bareksa Nov21",
            providerOrigin = "bareksa",
            sanitizedTarget = "https://example.com/bareksa.csv",
            httpCode = 200,
            result = ProviderFetchResult.Success(
                MutualFundNavQuote(
                    productCode = "RD832",
                    externalId = "RD832",
                    productName = "Majoris Pasar Uang Syariah Indonesia",
                    nav = 1507.85,
                    valuationDateMillis = nov21,
                    source = SnapshotSource.COMMUNITY_FEED,
                    providerSource = "bareksa"
                )
            )
        )

        val adapterAForward = FakeCandidateAdapter(capsA, listOf(cStale, cNov20Bibit))
        val adapterBForward = FakeCandidateAdapter(capsB, listOf(cNov21Kontan))
        val resForward = MutualFundProviderRegistry(listOf(adapterAForward, adapterBForward)).syncFund(
            holding = holding,
            directory = emptyList(),
            nowMillis = nov21 + 12 * 3600_000L
        )

        val adapterAReversed = FakeCandidateAdapter(capsA, listOf(cNov20Bibit, cStale))
        val adapterBReversed = FakeCandidateAdapter(capsB, listOf(cNov21Kontan))
        val resReversed = MutualFundProviderRegistry(listOf(adapterBReversed, adapterAReversed)).syncFund(
            holding = holding,
            directory = emptyList(),
            nowMillis = nov21 + 12 * 3600_000L
        )

        assertEquals(MutualFundSyncStatus.SUCCESS, resForward.status)
        assertEquals(MutualFundSyncStatus.SUCCESS, resReversed.status)
        assertEquals(1507.85, resForward.quote?.nav ?: 0.0, 0.0001)
        assertEquals(1507.85, resReversed.quote?.nav ?: 0.0, 0.0001)
        assertEquals(nov21, resForward.quote?.valuationDateMillis)
        assertEquals(nov21, resReversed.quote?.valuationDateMillis)
        assertEquals("bareksa", resForward.quote?.providerSource)
        assertEquals("bareksa", resReversed.quote?.providerSource)
        assertTrue(resForward.attempts.any { it.decision == ProviderAttemptDecision.APPLIED && it.providerOrigin == "bareksa" })
        assertTrue(resForward.attempts.any { it.decision == ProviderAttemptDecision.REJECTED_STALE && it.providerOrigin == "kontan" })
        assertTrue(resForward.attempts.any { it.decision == ProviderAttemptDecision.SKIPPED_OUTRANKED && it.providerOrigin == "bibit" })
    }

    // -----------------------------------------------------------------------------------------
    // 2. STALE PRIMARY FALLBACK & ALL-STALE PRESERVATION WITH DIAGNOSTICS
    // -----------------------------------------------------------------------------------------

    @Test
    fun syncSingleMutualFund_fallsBackWhenPrimaryFailsOrStale_andPreservesNavWhenAllStale(): Unit = runBlocking {
        val accId = repository.createAccount("BCA", AccountType.BANK, 10_000_000L, "#0060AF", "4455")
        val nov18 = jakartaDayMillis(2026, Calendar.NOVEMBER, 18)
        val oct08 = jakartaDayMillis(2026, Calendar.OCTOBER, 8)
        val nov20 = jakartaDayMillis(2026, Calendar.NOVEMBER, 20)
        val nov22 = jakartaDayMillis(2026, Calendar.NOVEMBER, 22)

        val fundId = repository.recordMutualFundBuy(
            fundName = "Majoris Pasar Uang Syariah Indonesia",
            fundManager = "PT Majoris Asset Management",
            fundType = MutualFundType.MONEY_MARKET,
            unitsToBuy = 100.0,
            navPerUnit = 1505.0,
            fee = 0L,
            dateMillis = nov18,
            sourceAccountId = accId,
            notes = null,
            productCode = "RD832",
            externalProviderId = PlatformIdentifierCodec.encode("RD832", bibit = "RD832", bareksa = "3035", kontan = "15396")
        )

        val caps = ProviderCapabilities("reksadana_id", "Reksadana ID", SnapshotSource.COMMUNITY_FEED, false, false, true)
        val fallbackAdapter = FakeCandidateAdapter(
            caps,
            listOf(
                EndpointCandidateResult(
                    endpointLabel = "Slug API CSV",
                    providerOrigin = "reksadana_id",
                    sanitizedTarget = "https://reksadana.risanb.com/api/funds/RD832/nav.csv",
                    httpCode = 404,
                    result = ProviderFetchResult.Failure(MutualFundSyncStatus.FUND_NOT_FOUND, "HTTP 404", httpCode = 404)
                ),
                EndpointCandidateResult(
                    endpointLabel = "Kontan CSV",
                    providerOrigin = "kontan",
                    sanitizedTarget = "https://raw.githubusercontent.com/risan/reksadana-id/main/data/kontan/nav/15396.csv",
                    httpCode = 200,
                    result = ProviderFetchResult.Success(
                        MutualFundNavQuote(
                            productCode = "RD832",
                            externalId = "15396",
                            productName = "Majoris Pasar Uang Syariah Indonesia",
                            nav = 1497.43,
                            valuationDateMillis = oct08,
                            source = SnapshotSource.COMMUNITY_FEED,
                            providerSource = "kontan"
                        )
                    )
                ),
                EndpointCandidateResult(
                    endpointLabel = "Bareksa CSV",
                    providerOrigin = "bareksa",
                    sanitizedTarget = "https://raw.githubusercontent.com/risan/reksadana-id/main/data/bareksa/nav/3035.csv",
                    httpCode = 200,
                    result = ProviderFetchResult.Success(
                        MutualFundNavQuote(
                            productCode = "RD832",
                            externalId = "3035",
                            productName = "Majoris Pasar Uang Syariah Indonesia",
                            nav = 1507.2054,
                            valuationDateMillis = nov20,
                            source = SnapshotSource.COMMUNITY_FEED,
                            providerSource = "bareksa"
                        )
                    )
                )
            )
        )

        val outcome = MarketSyncService.syncSingleMutualFund(
            context = context,
            repository = repository,
            fundId = fundId,
            isIndonesian = false,
            providersOverride = listOf(fallbackAdapter),
            nowMillis = nov22 + 12 * 3600_000L,
            skipNetworkCheckForTest = true
        )
        assertEquals(MutualFundSyncStatus.SUCCESS, outcome.status)
        val updated = repository.getAllFundsSync().first { it.id == fundId }
        assertEquals(1507.2054, updated.currentNav, 0.0001)
        assertEquals(nov20, updated.valuationDateMillis)

        // Now advance stored valuation date to Nov 22 (1507.21), sync against Nov 20 / Oct 08 -> STALE_DATA, stored NAV retained
        repository.updateFundMarketNav(
            fundId = fundId,
            newNav = 1507.21,
            source = SnapshotSource.COMMUNITY_FEED,
            timestampMillis = nov22,
            valuationDateMillis = nov22,
            syncStatus = MutualFundSyncStatus.SUCCESS.name,
            providerSource = "bibit"
        )
        val staleOutcome = MarketSyncService.syncSingleMutualFund(
            context = context,
            repository = repository,
            fundId = fundId,
            isIndonesian = false,
            providersOverride = listOf(fallbackAdapter),
            nowMillis = nov22 + 15 * 3600_000L,
            skipNetworkCheckForTest = true
        )
        assertEquals(MutualFundSyncStatus.STALE_DATA, staleOutcome.status)
        val afterStale = repository.getAllFundsSync().first { it.id == fundId }
        assertEquals(1507.21, afterStale.currentNav, 0.0001)
        assertEquals(nov22, afterStale.valuationDateMillis)

        val persistedAttempts = MutualFundSyncDiagnosticsStore(context).loadAll(nov22 + 15 * 3600_000L)[fundId].orEmpty()
        assertEquals(3, persistedAttempts.size)
        assertEquals(2, persistedAttempts.count { it.decision == ProviderAttemptDecision.REJECTED_STALE })
        assertEquals(1, persistedAttempts.count { it.decision == ProviderAttemptDecision.UNAVAILABLE && it.httpCode == 404 })
    }

    // -----------------------------------------------------------------------------------------
    // 3. SAME-DATE CONFLICT PROTECTION (>0.05%) & RANK-0 UNKNOWN LEGACY TIER
    // -----------------------------------------------------------------------------------------

    @Test
    fun arbitration_blocksSameDateDivergenceOverTolerance_andUnknownLegacyNeverOutranks() = runBlocking {
        val nov20 = jakartaDayMillis(2026, Calendar.NOVEMBER, 20)
        val holding = fakeHolding(nav = 1500.0, valuationDayMillis = 0L, navSource = SnapshotSource.TRANSACTION.name, providerSource = null)
        val caps = ProviderCapabilities("reksadana_id", "Reksadana ID", SnapshotSource.COMMUNITY_FEED, false, false, true)

        val conflictingAdapter = FakeCandidateAdapter(
            caps,
            listOf(
                EndpointCandidateResult(
                    endpointLabel = "Bibit CSV",
                    providerOrigin = "bibit",
                    sanitizedTarget = "https://example.com/bibit.csv",
                    httpCode = 200,
                    result = ProviderFetchResult.Success(
                        MutualFundNavQuote(
                            productCode = "RD832",
                            externalId = "RD832",
                            productName = "Majoris Pasar Uang Syariah Indonesia",
                            nav = 1507.20,
                            valuationDateMillis = nov20,
                            source = SnapshotSource.COMMUNITY_FEED,
                            providerSource = "bibit"
                        )
                    )
                ),
                EndpointCandidateResult(
                    endpointLabel = "Bareksa CSV",
                    providerOrigin = "bareksa",
                    sanitizedTarget = "https://example.com/bareksa.csv",
                    httpCode = 200,
                    result = ProviderFetchResult.Success(
                        MutualFundNavQuote(
                            productCode = "RD832",
                            externalId = "3035",
                            productName = "Majoris Pasar Uang Syariah Indonesia",
                            nav = 1511.50,
                            valuationDateMillis = nov20,
                            source = SnapshotSource.COMMUNITY_FEED,
                            providerSource = "bareksa"
                        )
                    )
                )
            )
        )

        val outcome = MutualFundProviderRegistry(listOf(conflictingAdapter)).syncFund(
            holding = holding,
            directory = emptyList(),
            nowMillis = nov20 + 12 * 3600_000L
        )
        assertEquals(MutualFundSyncStatus.SOURCE_CONFLICT, outcome.status)
        assertNull(outcome.quote)
        assertTrue(outcome.attempts.all { it.decision == ProviderAttemptDecision.REJECTED_CONFLICT })

        // Verify UNKNOWN_LEGACY_PROVIDER stays rank 0
        assertEquals(NavSourceTier.UNKNOWN_LEGACY_PROVIDER, NavResolutionPolicy.classifyTier(SnapshotSource.COMMUNITY_FEED, null))
        assertEquals(NavSourceTier.UNKNOWN_LEGACY_PROVIDER, NavResolutionPolicy.classifyTier(SnapshotSource.COMMUNITY_FEED, "1507.2054"))
        assertEquals(NavSourceTier.UNKNOWN_LEGACY_PROVIDER, NavResolutionPolicy.classifyTier(SnapshotSource.COMMUNITY_FEED, "unverified_token"))
        assertEquals(NavSourceTier.DAILY_PROVIDER, NavResolutionPolicy.classifyTier(SnapshotSource.COMMUNITY_FEED, "bibit"))
        assertEquals(NavSourceTier.BAREKSA_MONTHLY, NavResolutionPolicy.classifyTier(SnapshotSource.COMMUNITY_FEED, "bareksa-monthly"))
        assertTrue(NavResolutionTierRankCheck())
    }

    private fun NavResolutionTierRankCheck(): Boolean {
        return NavSourceTier.UNKNOWN_LEGACY_PROVIDER.rank == 0 &&
            NavSourceTier.TRANSACTION.rank < NavSourceTier.BAREKSA_MONTHLY.rank &&
            NavSourceTier.BAREKSA_MONTHLY.rank < NavSourceTier.DAILY_PROVIDER.rank &&
            NavSourceTier.DAILY_PROVIDER.rank < NavSourceTier.CUSTOM_URL.rank &&
            NavSourceTier.CUSTOM_URL.rank < NavSourceTier.CSV_IMPORT.rank &&
            NavSourceTier.CSV_IMPORT.rank < NavSourceTier.MANUAL.rank
    }

    // -----------------------------------------------------------------------------------------
    // 4. TIMEZONE-SAFE DATE PARSING & LIVE SCHEMA REGRESSIONS
    // -----------------------------------------------------------------------------------------

    @Test
    fun dateParsing_preservesAsiaJakartaCalendarDayAcrossIsoFormats() {
        val nov20 = MutualFundNavParser.parseValuationDateMillisOrNull("2026-11-20")
        assertNotNull(nov20)
        assertEquals("2026-11-20", dateYmd(nov20!!))

        // 2026-11-20T16:59:59Z -> 23:59:59 WIB (still 2026-11-20 in Asia/Jakarta)
        val utcBeforeMidnightWib = MutualFundNavParser.parseValuationDateMillisOrNull("2026-11-20T16:59:59Z")
        assertNotNull(utcBeforeMidnightWib)
        assertEquals("2026-11-20", dateYmd(utcBeforeMidnightWib!!))

        // 2026-11-20T17:00:00Z -> 00:00:00 WIB on 2026-11-21
        val utcMidnightWib = MutualFundNavParser.parseValuationDateMillisOrNull("2026-11-20T17:00:00Z")
        assertNotNull(utcMidnightWib)
        assertEquals("2026-11-21", dateYmd(utcMidnightWib!!))

        val offsetWib = MutualFundNavParser.parseValuationDateMillisOrNull("2026-11-20T09:15:00+07:00")
        assertNotNull(offsetWib)
        assertEquals("2026-11-20", dateYmd(offsetWib!!))
    }

    @Test
    fun liveSchemaRegressions_parseRd832NestedJsonAndBibitNumericCsvWithoutSourceCorruption() {
        val now = jakartaDayMillis(2026, Calendar.NOVEMBER, 22, 12)
        val dummyEntry = MutualFundDirectoryEntry(
            name = "Majoris Pasar Uang Syariah Indonesia",
            manager = "PT Majoris Asset Management",
            externalId = "RD832",
            bibitId = "RD832",
            bareksaId = "3035",
            kontanId = "15396",
            productCode = "RD832"
        )

        // /api/funds/RD832.json nested `history.nav` schema
        val slugJson = """
            {
              "id": "RD832",
              "name": "Majoris Pasar Uang Syariah Indonesia",
              "manager": "PT Majoris Asset Management",
              "type": "Money Market",
              "history": {
                "nav": [
                  {"date": "2026-11-19", "nav": 1506.90},
                  {"date": "2026-11-20", "nav": 1507.2054}
                ]
              }
            }
        """.trimIndent()
        val parsedSlugJson = MutualFundNavParser.parseFeedJsonStrict(
            jsonBody = slugJson,
            source = SnapshotSource.COMMUNITY_FEED,
            providerId = "reksadana_id"
        )
        assertTrue(parsedSlugJson is ProviderFetchResult.Success)
        val slugQuote = (parsedSlugJson as ProviderFetchResult.Success).value.first.single()
        assertEquals(1507.2054, slugQuote.nav, 0.0001)
        assertEquals("2026-11-20", dateYmd(slugQuote.valuationDateMillis))

        // bibit/funds/RD832.json nested `nav: { date, value }` schema
        val bibitJson = """
            {
              "id": "RD832",
              "name": "Majoris Pasar Uang Syariah Indonesia",
              "nav": {
                "date": "2026-11-20",
                "value": 1507.2054
              }
            }
        """.trimIndent()
        val parsedBibitJson = MutualFundNavParser.parseFeedJsonStrict(
            jsonBody = bibitJson,
            source = SnapshotSource.COMMUNITY_FEED,
            providerId = "reksadana_id",
            defaultProviderSource = "bibit"
        )
        assertTrue(parsedBibitJson is ProviderFetchResult.Success)
        val bibitJsonQuote = (parsedBibitJson as ProviderFetchResult.Success).value.first.single()
        assertEquals(1507.2054, bibitJsonQuote.nav, 0.0001)
        assertEquals("2026-11-20", dateYmd(bibitJsonQuote.valuationDateMillis))
        assertEquals("bibit", bibitJsonQuote.providerSource)

        // bibit/nav/RD832.csv with 3rd column `nav_adjusted` (numeric, NOT `source`)
        val bibitCsv = """
            date,nav,nav_adjusted
            2026-11-19,1506.9000,1506.9000
            2026-11-20,1507.2054,1507.2054
        """.trimIndent()
        val parsedBibitCsv = MutualFundNavParser.parsePerFundNavCsvStrict(
            csvText = bibitCsv,
            entry = dummyEntry,
            source = SnapshotSource.COMMUNITY_FEED,
            providerId = "reksadana_id",
            nowMillis = now,
            defaultProviderSource = "bibit"
        )
        assertTrue(parsedBibitCsv is ProviderFetchResult.Success)
        val bibitCsvQuote = (parsedBibitCsv as ProviderFetchResult.Success).value
        assertEquals(1507.2054, bibitCsvQuote.nav, 0.0001)
        assertEquals("2026-11-20", dateYmd(bibitCsvQuote.valuationDateMillis))
        assertEquals("bibit", bibitCsvQuote.providerSource)
    }

    // -----------------------------------------------------------------------------------------
    // 5. DIAGNOSTICS STORE SANITIZATION & BOUNDED RETENTION
    // -----------------------------------------------------------------------------------------

    @Test
    fun diagnosticsStore_sanitizesSecretsAndCapsFundsAttemptsAndTtl() {
        val store = MutualFundSyncDiagnosticsStore(context)
        val baseNow = jakartaDayMillis(2026, Calendar.NOVEMBER, 22, 12)

        val twentyAttempts = (1..20).map { i ->
            ProviderAttemptDiagnostic(
                endpointLabel = "Feed $i",
                providerOrigin = "custom_url",
                sanitizedTarget = "https://private.example.com/nav/rd832?apiKey=TOPSECRET$i&token=XYZ#frag",
                httpCode = 200,
                candidateNav = 1500.0 + i,
                candidateValuationDateMillis = baseNow,
                decision = if (i == 1) ProviderAttemptDecision.APPLIED else ProviderAttemptDecision.SKIPPED_OUTRANKED,
                reason = "Header Authorization Bearer eyJhbGciOiJIUzI1NiJ9.payload$i accepted"
            )
        }

        // Write 30 funds across timestamps; oldest fund is 8 days old (> 7-day TTL)
        store.recordForFund(999L, twentyAttempts.take(2), baseNow - 8L * 86_400_000L)
        for (fId in 1L..28L) {
            store.recordForFund(fId, twentyAttempts, baseNow + fId * 1000L)
        }

        val loaded = store.loadAll(baseNow + 30_000L)
        assertFalse(loaded.containsKey(999L))
        assertTrue(loaded.size <= MutualFundSyncDiagnosticsStore.MAX_CACHED_FUNDS)
        val sample = loaded[28L]!!
        assertEquals(MutualFundSyncDiagnosticsStore.MAX_ATTEMPTS_PER_FUND, sample.size)
        assertEquals("https://private.example.com/nav/rd832", sample.first().sanitizedTarget)
        assertFalse(sample.first().reason.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertTrue(sample.first().reason.contains("Bearer REDACTED"))
    }

    // -----------------------------------------------------------------------------------------
    // 6. SYNCHRONOUS THEME MIRROR, 1.5s SPLASH TIMING & DIAGNOSTIC UI DISCLOSURE
    // -----------------------------------------------------------------------------------------

    @Test
    fun themeStartupMirror_persistsAndRestoresLightAndDarkThemesSynchronously() {
        assertEquals(AppTheme.DARK, ThemeStartupMirror.getSavedTheme(context))
        assertEquals(ThemeStartupMirror.DARK_BG_COLOR_INT, ThemeStartupMirror.backgroundColorInt(AppTheme.DARK))

        ThemeStartupMirror.saveTheme(context, AppTheme.LIGHT)
        ThemeStartupMirror.applyFrameworkNightMode(context, AppTheme.LIGHT)
        assertEquals(AppTheme.LIGHT, ThemeStartupMirror.getSavedTheme(context))
        assertEquals(ThemeStartupMirror.LIGHT_BG_COLOR_INT, ThemeStartupMirror.backgroundColorInt(AppTheme.LIGHT))

        ThemeStartupMirror.saveTheme(context, AppTheme.DARK)
        ThemeStartupMirror.applyFrameworkNightMode(context, AppTheme.DARK)
        assertEquals(AppTheme.DARK, ThemeStartupMirror.getSavedTheme(context))
    }

    @Test
    fun database_v9UpgradePreservesExistingHoldingsAndSyncMetadataAcrossReopen() = runBlocking {
        val dbName = "velora_v203_retention_test.db"
        context.deleteDatabase(dbName)
        val nov22Midnight = jakartaDayMillis(2026, Calendar.NOVEMBER, 22, 0)
        val nov22SyncTime = jakartaDayMillis(2026, Calendar.NOVEMBER, 22, 14)

        val firstDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        try {
            val repo1 = VeloraRepository(firstDb, logoStorage)
            val accId = repo1.createAccount("Mandiri", AccountType.BANK, 5_000_000L, "#003D79", "8899")
            val fundId = repo1.recordMutualFundBuy(
                fundName = "Majoris Pasar Uang Syariah Indonesia",
                fundManager = "PT Majoris Asset Management",
                fundType = MutualFundType.MONEY_MARKET,
                unitsToBuy = 100.0,
                navPerUnit = 1507.21,
                fee = 0L,
                dateMillis = nov22SyncTime,
                sourceAccountId = accId,
                notes = "2.0.2 baseline holding",
                productCode = "RD832",
                externalProviderId = PlatformIdentifierCodec.encode("RD832", bibit = "RD832", bareksa = "3035", kontan = "15396")
            )
            repo1.updateFundMarketNav(
                fundId = fundId,
                newNav = 1507.21,
                source = SnapshotSource.COMMUNITY_FEED,
                timestampMillis = nov22SyncTime,
                valuationDateMillis = nov22Midnight,
                syncStatus = MutualFundSyncStatus.SUCCESS.name,
                providerSource = "bibit"
            )
        } finally {
            firstDb.close()
        }

        val reopenedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        try {
            assertEquals(9, reopenedDb.openHelper.readableDatabase.version)
            val funds = VeloraRepository(reopenedDb, logoStorage).getAllFundsSync()
            assertEquals(1, funds.size)
            val fund = funds.single()
            assertEquals("RD832", fund.productCode)
            assertEquals(1507.21, fund.currentNav, 0.0001)
            assertEquals("bibit", fund.providerSource)
            assertEquals(nov22Midnight, fund.valuationDateMillis)
            assertEquals(nov22SyncTime, fund.lastUpdatedMillis)
        } finally {
            reopenedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun introScreen_ceremonialRevealRunsFull1500msBeforeAutoCompletion() {
        var finishCount = 0
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppStrings provides VeloraEnStrings,
                LocalAppLanguage provides AppLanguage.EN
            ) {
                VeloraTheme(darkTheme = true) {
                    IntroScreen(
                        onFinished = { finishCount++ },
                        reducedMotionOverride = false
                    )
                }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(1200)
        assertEquals(0, finishCount)
        composeTestRule.onNodeWithTag("velora_intro_wordmark").assertIsDisplayed()
        composeTestRule.onNodeWithTag("intro_skip_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeTestRule.mainClock.advanceTimeBy(450)
        assertEquals(1, finishCount)
    }

    @Test
    fun introScreen_reducedMotionSettlesPromptly() {
        var finishCount = 0
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppStrings provides VeloraEnStrings,
                LocalAppLanguage provides AppLanguage.EN
            ) {
                VeloraTheme(darkTheme = false) {
                    IntroScreen(
                        onFinished = { finishCount++ },
                        reducedMotionOverride = true
                    )
                }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(300)
        assertEquals(0, finishCount)
        composeTestRule.mainClock.advanceTimeBy(250)
        assertEquals(1, finishCount)
    }

    @Test
    fun mutualFundDetailDialog_expandsProviderDiagnosticBreakdownOnClick() {
        val nov20 = jakartaDayMillis(2026, Calendar.NOVEMBER, 20)
        val holding = fakeHolding(nav = 1507.21, valuationDayMillis = jakartaDayMillis(2026, Calendar.NOVEMBER, 22))
        val attempts = listOf(
            ProviderAttemptDiagnostic(
                endpointLabel = "Bibit CSV",
                providerOrigin = "bibit",
                sanitizedTarget = "https://raw.githubusercontent.com/risan/reksadana-id/main/data/bibit/nav/RD832.csv",
                httpCode = 200,
                candidateNav = 1507.2054,
                candidateValuationDateMillis = nov20,
                decision = ProviderAttemptDecision.REJECTED_STALE,
                reason = "Incoming NAV date is older than stored valuation date; stored NAV retained"
            )
        )

        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppStrings provides VeloraEnStrings,
                LocalAppLanguage provides AppLanguage.EN
            ) {
                VeloraTheme(darkTheme = false) {
                    MutualFundDetailDialog(
                        fund = holding,
                        ledgerEntries = emptyList(),
                        hideBalance = false,
                        onDismiss = {},
                        onUpdateNav = {},
                        onBuyMore = {},
                        onSell = {},
                        onRecordDistribution = { _, _, _, _, cb -> cb(true, null) },
                        onEditLedger = { _, cb -> cb(true, null) },
                        onDeleteLedger = { _, cb -> cb(true, null) },
                        syncAttempts = attempts
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fund_detail_list")
            .performScrollToNode(hasTestTag("fund_sync_diagnostics_toggle"))
        composeTestRule.onNodeWithTag("fund_sync_diagnostics_toggle")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("fund_sync_diagnostics_list")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Bibit CSV (bibit)")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("STALE")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
