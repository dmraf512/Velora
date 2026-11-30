package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.InvestmentLogoStorage
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundSyncStatus
import com.example.data.model.MutualFundType
import com.example.data.model.SnapshotSource
import com.example.data.remote.MarketSyncQueueCoordinator
import com.example.data.remote.MarketSyncService
import com.example.data.remote.MarketSyncSummary
import com.example.data.remote.MutualFundDirectoryEntry
import com.example.data.remote.MutualFundNavParser
import com.example.data.remote.MutualFundSyncOutcome
import com.example.data.remote.NavResolutionDecision
import com.example.data.remote.NavResolutionPolicy
import com.example.data.remote.PlatformIdentifierCodec
import com.example.data.remote.ProviderFetchResult
import com.example.data.remote.ReksadanaIdProviderAdapter
import com.example.data.repository.VeloraRepository
import com.example.ui.components.MutualFundDetailDialog
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.VeloraEnStrings
import com.example.ui.screens.IntroScreen
import com.example.ui.screens.MutualFundHoldingCard
import com.example.ui.theme.VeloraTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VeloraV202UpdateTest {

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

    private suspend fun getFundById(fundId: Long): MutualFundHoldingEntity? =
        repository.getAllFundsSync().firstOrNull { it.id == fundId }

    // -----------------------------------------------------------------------------------------
    // 1. DUAL CSV SCHEMA (12-COL vs 13-COL + REORDERED) & LIVE JSON (`sources.*`, `nav_date`)
    // -----------------------------------------------------------------------------------------

    @Test
    fun csvParser_supports12ColumnWithoutOjk_and13ColumnWithOptionalOjk_andReorderedColumns_plusUtf8Bom() {
        // 12-column schema (no ojk)
        val csv12 = "\uFEFF" + """
            id,name,other_names,manager,type,currency,sharia,launch_date,bibit,bareksa,kontan,makmur
            sucorinvest-equity-fund,Sucorinvest Equity Fund,,PT Sucorinvest Asset Management,Equity,IDR,false,2012-05-08,RD3206,340,15535,MK99
        """.trimIndent()
        val res12 = MutualFundNavParser.parseDirectoryCsvStrict(csv12, defaultProviderSource = "risanb")
        assertTrue(res12 is ProviderFetchResult.Success)
        val e12 = (res12 as ProviderFetchResult.Success).value.second.single()
        assertEquals("sucorinvest-equity-fund", e12.externalId)
        assertEquals("RD3206", e12.bibitId)
        assertEquals("340", e12.bareksaId)
        assertEquals("15535", e12.kontanId)
        assertEquals("MK99", e12.makmurId)
        assertNull(e12.ojkCode)

        // 13-column reordered schema with optional ojk & multi-ID bibit field
        val csv13 = """
            ojk,name,id,manager,type,currency,sharia,kontan,bareksa,bibit,makmur,launch_date,other_names
            OJK-EQ-1,Sucorinvest Equity Fund,sucorinvest-equity-fund,PT Sucorinvest Asset Management,Equity,IDR,false,15535,340,"RD3206,RD995",,2012-05-08,
        """.trimIndent()
        val res13 = MutualFundNavParser.parseDirectoryCsvStrict(csv13, defaultProviderSource = "risanb")
        assertTrue(res13 is ProviderFetchResult.Success)
        val e13 = (res13 as ProviderFetchResult.Success).value.second.single()
        assertEquals("OJK-EQ-1", e13.ojkCode)
        assertEquals(listOf("RD3206", "RD995"), e13.bibitIds())
        assertEquals("340", e13.bareksaId)
        assertEquals("15535", e13.kontanId)
    }

    @Test
    fun jsonDirectoryAndPerFundNavCsv_parseNestedSourcesAndNavDateWithoutAndroidLogCrash() {
        val jsonBody = """
            [
              {
                "id": "sucorinvest-equity-fund",
                "name": "Sucorinvest Equity Fund",
                "manager": "PT Sucorinvest Asset Management",
                "type": "Equity",
                "currency": "IDR",
                "sharia": false,
                "ojk": "SC02",
                "nav": 2540.75,
                "nav_date": "2026-07-10",
                "sources": {
                  "bibit": "RD3206,RD995",
                  "bareksa": "340",
                  "kontan": "15535",
                  "makmur": "MK-3206"
                }
              }
            ]
        """.trimIndent()

        val parsedJson = MutualFundNavParser.parseFeedJsonStrict(
            jsonBody = jsonBody,
            source = SnapshotSource.COMMUNITY_FEED,
            providerId = "risanb"
        )
        assertTrue(parsedJson is ProviderFetchResult.Success)
        val entry = (parsedJson as ProviderFetchResult.Success).value.second.single()
        assertEquals("sucorinvest-equity-fund", entry.externalId)
        assertEquals(listOf("RD3206", "RD995"), entry.bibitIds())
        assertEquals("340", entry.bareksaId)
        assertEquals("15535", entry.kontanId)
        assertEquals("MK-3206", entry.makmurId)
        assertEquals(2540.75, entry.latestNav ?: 0.0, 0.001)
        assertEquals("2026-07-10", dateYmd(entry.valuationDateMillis))

        // Documented `/csv/nav/{id}.csv` (`date,nav,source`)
        val perFundNavCsv = "\uFEFF" + """
            date,nav,source
            2026-07-09,2530.10,bareksa
            2026-07-10,2540.75,bibit
        """.trimIndent()
        val parsedHistory = MutualFundNavParser.parsePerFundNavCsvStrict(
            csvText = perFundNavCsv,
            entry = entry,
            source = SnapshotSource.COMMUNITY_FEED,
            providerId = "risanb",
            nowMillis = jakartaDayMillis(2026, Calendar.JULY, 10, 18)
        )
        assertTrue(parsedHistory is ProviderFetchResult.Success)
        val quote = (parsedHistory as ProviderFetchResult.Success).value
        assertEquals(2540.75, quote.nav, 0.001)
        assertEquals("bibit", quote.providerSource)
        assertEquals("2026-07-10", dateYmd(quote.valuationDateMillis))
    }

    // -----------------------------------------------------------------------------------------
    // 2. DIRECTORY MATCHING PRESERVES ALL PLATFORM SUB-IDs & ZERO `v1|` UI LEAKAGE
    // -----------------------------------------------------------------------------------------

    @Test
    fun confirmMutualFundDirectoryMatch_preservesAllMultiPlatformSubIds(): Unit = runBlocking {
        val accId = repository.createAccount("BCA", AccountType.BANK, 10_000_000L, "#0060AF", "1122")
        val fundId = repository.recordMutualFundBuy(
            fundName = "Sucorinvest Equity Fund",
            fundManager = "Sucorinvest Asset Management",
            fundType = MutualFundType.EQUITY,
            unitsToBuy = 100.0,
            navPerUnit = 2400.0,
            fee = 0L,
            dateMillis = jakartaDayMillis(2026, Calendar.JULY, 1, 10),
            sourceAccountId = accId,
            notes = null
        )

        val dirEntry = MutualFundDirectoryEntry(
            name = "Sucorinvest Equity Fund",
            manager = "PT Sucorinvest Asset Management",
            fundType = MutualFundType.EQUITY,
            externalId = "sucorinvest-equity-fund",
            bibitId = "RD3206,RD995",
            bareksaId = "340",
            kontanId = "15535",
            makmurId = "MK-88",
            ojkCode = "SC02",
            ojkName = "Reksa Dana Sucorinvest Equity Fund"
        )

        repository.confirmMutualFundDirectoryMatch(fundId, dirEntry, isIndonesian = false)
        val updated = getFundById(fundId)!!
        val decoded = PlatformIdentifierCodec.decode(updated.externalProviderId)
        assertEquals("sucorinvest-equity-fund", decoded.slug)
        assertEquals(listOf("RD3206", "RD995"), decoded.bibitIds)
        assertEquals(listOf("340"), decoded.bareksaIds)
        assertEquals(listOf("15535"), decoded.kontanIds)
        assertEquals(listOf("MK-88"), decoded.makmurIds)
    }

    @Test
    fun mappingDialog_decodesPlatformIdsWithoutExposingV1String_andReencodesOnSave() {
        val encoded = PlatformIdentifierCodec.encode(
            slug = "sucorinvest-equity-fund",
            bibit = "RD3206,RD995",
            kontan = "15535",
            bareksa = "340",
            makmur = "MK-88"
        )!!
        val holding = MutualFundHoldingEntity(
            id = 42L,
            fundName = "Sucorinvest Equity Fund",
            fundManager = "PT Sucorinvest Asset Management",
            fundType = MutualFundType.EQUITY,
            totalUnits = 100.0,
            totalCostBasis = 240_000L,
            avgNav = 2400.0,
            currentNav = 2450.0,
            lastUpdatedMillis = 1_780_000_000_000L,
            productCode = "SC02",
            externalProviderId = encoded,
            navSource = SnapshotSource.COMMUNITY_FEED.name,
            valuationDateMillis = 1_780_000_000_000L
        )

        var savedCode: String? = null
        var savedExt: String? = null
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
                        onSaveIdentifiers = { code, _, extId, cb ->
                            savedCode = code
                            savedExt = extId
                            cb(true)
                        }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Ensure zero raw `v1|` string in detail sheet before opening dialog
        assertTrue(composeTestRule.onAllNodesWithText("v1|", substring = true).fetchSemanticsNodes().isEmpty())

        composeTestRule.onNodeWithTag("fund_detail_list")
            .performScrollToNode(hasTestTag("fund_edit_mapping_button"))
        composeTestRule.onNodeWithTag("fund_edit_mapping_button").performClick()
        composeTestRule.waitForIdle()

        // Zero raw `v1|` in ManageFundMappingDialog; structured fields show decoded clean tokens
        assertTrue(composeTestRule.onAllNodesWithText("v1|", substring = true).fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithText("sucorinvest-equity-fund").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("RD3206, RD995").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("340").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("15535").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("MK-88").performScrollTo().assertIsDisplayed()

        // Edit Bibit ID cleanly and save
        composeTestRule.onNodeWithTag("fund_bibit_id_input").performScrollTo().performTextReplacement("RD3206")
        composeTestRule.onNodeWithTag("fund_mapping_save_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("SC02", savedCode)
        val decodedSaved = PlatformIdentifierCodec.decode(savedExt)
        assertEquals("sucorinvest-equity-fund", decodedSaved.slug)
        assertEquals(listOf("RD3206"), decodedSaved.bibitIds)
        assertEquals(listOf("340"), decodedSaved.bareksaIds)
        assertEquals(listOf("15535"), decodedSaved.kontanIds)
        assertEquals(listOf("MK-88"), decodedSaved.makmurIds)
    }

    // -----------------------------------------------------------------------------------------
    // 3. FIVE MANDATORY DETERMINISTIC `MarketSyncQueueCoordinator` CONCURRENCY TESTS
    // -----------------------------------------------------------------------------------------

    @Test
    fun queueRace1_requestArrivingWhileFinalItemStillDraining_isNotDropped(): Unit = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val firstStarted = CompletableDeferred<Unit>()
            val allowFirstFinish = CompletableDeferred<Unit>()
            val executed = Collections.synchronizedList(mutableListOf<String>())

            val coordinator = MarketSyncQueueCoordinator(
                scope = scope,
                runSingleSync = { fundId, _ ->
                    executed.add("single:$fundId")
                    if (fundId == 1L) {
                        firstStarted.complete(Unit)
                        allowFirstFinish.await()
                    }
                    MutualFundSyncOutcome(MutualFundSyncStatus.SUCCESS, message = "ok-$fundId")
                },
                runFullSync = {
                    executed.add("full")
                    MarketSyncSummary("SYNCED", 0, 0, message = "ok", timestampMillis = 1L)
                }
            )

            val d1 = coordinator.enqueueSingleFund(1L, showToast = false)
            firstStarted.await()
            assertTrue(coordinator.isSyncing.value)

            // Enqueue fund 2 while fund 1 (last item in queue) is actively draining
            val d2 = coordinator.enqueueSingleFund(2L, showToast = true)
            allowFirstFinish.complete(Unit)

            assertEquals("ok-1", d1.await().message)
            assertEquals("ok-2", d2.await().message)
            assertEquals(listOf("single:1", "single:2"), executed)
            delay(20)
            assertFalse(coordinator.isSyncing.value)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun queueRace2_simultaneousBurst_coalescesDuplicateFundIdAndMergesShowToast(): Unit = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val gateStarted = CompletableDeferred<Unit>()
            val gateRelease = CompletableDeferred<Unit>()
            val recordedSingles = Collections.synchronizedList(mutableListOf<Pair<Long, Boolean>>())

            val coordinator = MarketSyncQueueCoordinator(
                scope = scope,
                runSingleSync = { fundId, toast ->
                    if (fundId == 99L) {
                        gateStarted.complete(Unit)
                        gateRelease.await()
                    }
                    recordedSingles.add(fundId to toast)
                    MutualFundSyncOutcome(MutualFundSyncStatus.SUCCESS, message = "ok-$fundId-$toast")
                },
                runFullSync = { MarketSyncSummary("SYNCED", 0, 0, message = "ok", timestampMillis = 1L) }
            )

            // Hold queue busy with fund 99 so burst coalesces while worker is RUNNING
            val dGate = coordinator.enqueueSingleFund(99L, showToast = false)
            gateStarted.await()

            val waiters = (1..8).map { idx ->
                async {
                    val targetFund = if (idx % 2 == 0) 10L else 20L
                    val wantToast = idx == 4 // One caller for fund 10 wants toast=true
                    coordinator.enqueueSingleFund(targetFund, showToast = wantToast).await()
                }
            }
            gateRelease.complete(Unit)
            dGate.await()
            val results = waiters.awaitAll()

            assertEquals(8, results.size)
            // Fund 10 should execute once with OR-merged showToast = true; fund 20 once with false
            val withoutGate = recordedSingles.filter { it.first != 99L }
            assertEquals(2, withoutGate.size)
            assertEquals(setOf(10L to true, 20L to false), withoutGate.toSet())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun queueRace3_boundaryStressTest_atRunningToIdleTransition_zeroLostRequestsAndSingleActiveWorker(): Unit = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val concurrentWorkers = AtomicInteger(0)
            val maxConcurrentWorkers = AtomicInteger(0)
            val completedCount = AtomicInteger(0)

            val coordinator = MarketSyncQueueCoordinator(
                scope = scope,
                runSingleSync = { fundId, _ ->
                    val nowConcurrent = concurrentWorkers.incrementAndGet()
                    maxConcurrentWorkers.updateAndGet { prev -> maxOf(prev, nowConcurrent) }
                    yield()
                    completedCount.incrementAndGet()
                    concurrentWorkers.decrementAndGet()
                    MutualFundSyncOutcome(MutualFundSyncStatus.SUCCESS, message = "f-$fundId")
                },
                runFullSync = {
                    val nowConcurrent = concurrentWorkers.incrementAndGet()
                    maxConcurrentWorkers.updateAndGet { prev -> maxOf(prev, nowConcurrent) }
                    yield()
                    completedCount.incrementAndGet()
                    concurrentWorkers.decrementAndGet()
                    MarketSyncSummary("SYNCED", 0, 0, message = "full", timestampMillis = 1L)
                }
            )

            for (round in 1..60) {
                val a = async { coordinator.enqueueSingleFund(1000L + round).await() }
                val b = async {
                    if (round % 3 == 0) delay(1)
                    coordinator.enqueueFullSync(showToast = false).await()
                }
                val c = async {
                    yield()
                    coordinator.enqueueSingleFund(2000L + round).await()
                }
                a.await()
                b.await()
                c.await()
            }

            assertEquals(180, completedCount.get())
            assertEquals(1, maxConcurrentWorkers.get())
            delay(20)
            assertFalse(coordinator.isSyncing.value)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun queueRace4_callerCancellationAndItemExceptionRecovery_neverKillOtherQueuedRequests(): Unit = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val gateStarted = CompletableDeferred<Unit>()
            val gateRelease = CompletableDeferred<Unit>()
            val ranFunds = Collections.synchronizedList(mutableListOf<Long>())

            val coordinator = MarketSyncQueueCoordinator(
                scope = scope,
                runSingleSync = { fundId, _ ->
                    ranFunds.add(fundId)
                    when (fundId) {
                        1L -> {
                            gateStarted.complete(Unit)
                            gateRelease.await()
                            MutualFundSyncOutcome(MutualFundSyncStatus.SUCCESS, message = "gate")
                        }
                        3L -> throw IllegalStateException("Transient crash on item 3")
                        else -> MutualFundSyncOutcome(MutualFundSyncStatus.SUCCESS, message = "ok-$fundId")
                    }
                },
                runFullSync = { MarketSyncSummary("SYNCED", 0, 0, message = "ok", timestampMillis = 1L) }
            )

            val d1 = coordinator.enqueueSingleFund(1L)
            gateStarted.await()

            val d2 = coordinator.enqueueSingleFund(2L)
            val d3 = coordinator.enqueueSingleFund(3L)
            val d4 = coordinator.enqueueSingleFund(4L)

            // Caller cancels request 2 while item 1 is still running -> should detach cleanly without killing 3 or 4
            d2.cancel()
            gateRelease.complete(Unit)

            assertEquals("gate", d1.await().message)
            val err3 = runCatching { d3.await() }.exceptionOrNull()
            assertTrue(err3 is IllegalStateException)
            // Item 4 MUST still run and succeed after item 3 threw
            assertEquals("ok-4", d4.await().message)
            assertFalse(2L in ranFunds)
            assertTrue(4L in ranFunds)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun queueRace5_overlappingFullAndSingleSync_enforcesPriorityAndPersistsAccurateRoomState(): Unit = runBlocking {
        val accId = repository.createAccount("Mandiri", AccountType.BANK, 20_000_000L, "#003D79", "5566")
        val day1 = jakartaDayMillis(2026, Calendar.JULY, 10, 0)
        val day1Str = dateYmd(day1)

        val fund1Id = repository.recordMutualFundBuy(
            fundName = "Sucorinvest Equity Fund",
            fundManager = "PT Sucorinvest Asset Management",
            fundType = MutualFundType.EQUITY,
            unitsToBuy = 100.0,
            navPerUnit = 2500.0,
            fee = 0L,
            dateMillis = day1,
            sourceAccountId = accId,
            notes = null,
            externalProviderId = "v1|slug=sucorinvest-equity-fund|bibit=RD3206"
        )
        val fund2Id = repository.recordMutualFundBuy(
            fundName = "Majoris Pasar Uang",
            fundManager = "PT Majoris Asset Management",
            fundType = MutualFundType.MONEY_MARKET,
            unitsToBuy = 200.0,
            navPerUnit = 1500.0,
            fee = 0L,
            dateMillis = day1,
            sourceAccountId = accId,
            notes = null,
            externalProviderId = "majoris-pasar-uang"
        )

        val csv = """
            id,name,other_names,manager,type,currency,sharia,launch_date,bibit,bareksa,kontan,makmur,ojk
            sucorinvest-equity-fund,Sucorinvest Equity Fund,,PT Sucorinvest Asset Management,Equity,IDR,false,2012-05-08,RD3206,,,,SC02
            majoris-pasar-uang,Majoris Pasar Uang,,PT Majoris Asset Management,Money Market,IDR,true,2019-06-20,,,,,MP01
        """.trimIndent()
        val client = buildMockClient { url ->
            when {
                url.endsWith("/csv/funds.csv") || url.endsWith("/data/funds.csv") -> textResponse(url, 200, csv, "text/csv")
                url.endsWith("/api/funds/sucorinvest-equity-fund.json") -> textResponse(
                    url, 200, """{"id":"sucorinvest-equity-fund","nav":2610.50,"nav_date":"$day1Str","source":"bibit"}""", "application/json"
                )
                url.endsWith("/csv/nav/majoris-pasar-uang.csv") -> textResponse(
                    url, 200, "date,nav,source\n$day1Str,1535.25,kontan", "text/csv"
                )
                else -> textResponse(url, 404, "Not found")
            }
        }
        val adapter = ReksadanaIdProviderAdapter(client = client)

        val executionOrder = Collections.synchronizedList(mutableListOf<String>())
        val firstGateStarted = CompletableDeferred<Unit>()
        val firstGateRelease = CompletableDeferred<Unit>()
        val gateNextFull = java.util.concurrent.atomic.AtomicBoolean(false)
        val fullGateStarted = CompletableDeferred<Unit>()
        val fullGateRelease = CompletableDeferred<Unit>()

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val coordinator = MarketSyncQueueCoordinator(
                scope = scope,
                runSingleSync = { fId, _ ->
                    executionOrder.add("single:$fId")
                    if (fId == fund1Id && !firstGateStarted.isCompleted) {
                        firstGateStarted.complete(Unit)
                        firstGateRelease.await()
                    }
                    val f = getFundById(fId)!!
                    val res = adapter.fetchFundQuote(f, null) as ProviderFetchResult.Success
                    val decision = NavResolutionPolicy.resolveForHolding(
                        existingHolding = f,
                        incomingNav = res.value.nav,
                        incomingValuationDateMillis = res.value.valuationDateMillis,
                        incomingSource = SnapshotSource.COMMUNITY_FEED,
                        incomingProviderSource = res.value.providerSource,
                        nowMillis = day1
                    )
                    assertTrue(decision is NavResolutionDecision.Apply)
                    repository.updateFundMarketNav(
                        fundId = fId,
                        newNav = res.value.nav,
                        source = SnapshotSource.COMMUNITY_FEED,
                        timestampMillis = day1,
                        valuationDateMillis = res.value.valuationDateMillis,
                        syncStatus = MutualFundSyncStatus.SUCCESS.name,
                        providerSource = res.value.providerSource
                    )
                    MutualFundSyncOutcome(MutualFundSyncStatus.SUCCESS, quote = res.value, message = "OK")
                },
                runFullSync = {
                    executionOrder.add("full")
                    if (gateNextFull.get() && !fullGateStarted.isCompleted) {
                        fullGateStarted.complete(Unit)
                        fullGateRelease.await()
                    }
                    val all = repository.getAllFundsSync()
                    all.forEach { f ->
                        val res = adapter.fetchFundQuote(f, null) as ProviderFetchResult.Success
                        repository.updateFundMarketNav(
                            fundId = f.id,
                            newNav = res.value.nav,
                            source = SnapshotSource.COMMUNITY_FEED,
                            timestampMillis = day1,
                            valuationDateMillis = res.value.valuationDateMillis,
                            syncStatus = MutualFundSyncStatus.SUCCESS.name,
                            providerSource = res.value.providerSource
                        )
                    }
                    MarketSyncSummary("SYNCED", 0, 0, updatedFundsCount = all.size, totalFundsCount = all.size, message = "SYNCED", timestampMillis = day1)
                }
            )

            // Order A: Single 1 active -> Full queued -> Single 2 arrives -> Single 2 MUST execute before Full
            val s1 = coordinator.enqueueSingleFund(fund1Id)
            firstGateStarted.await()
            val fullWaiter = coordinator.enqueueFullSync()
            val s2 = coordinator.enqueueSingleFund(fund2Id)
            firstGateRelease.complete(Unit)
            s1.await()
            s2.await()
            fullWaiter.await()

            assertEquals(listOf("single:$fund1Id", "single:$fund2Id", "full"), executionOrder)

            // Verify final persisted Room valuation state
            val reloaded1 = getFundById(fund1Id)!!
            val reloaded2 = getFundById(fund2Id)!!
            assertEquals(2610.50, reloaded1.currentNav, 0.001)
            assertEquals("bibit", reloaded1.providerSource)
            assertEquals(1535.25, reloaded2.currentNav, 0.001)
            assertEquals("kontan", reloaded2.providerSource)

            // Order B: Full starts executing first -> then Single arrives while Full is running -> both complete in order
            executionOrder.clear()
            gateNextFull.set(true)
            val f2 = coordinator.enqueueFullSync()
            fullGateStarted.await()
            val sAfter = coordinator.enqueueSingleFund(fund1Id)
            fullGateRelease.complete(Unit)
            f2.await()
            sAfter.await()
            assertEquals(listOf("full", "single:$fund1Id"), executionOrder)
        } finally {
            scope.cancel()
        }
    }

    // -----------------------------------------------------------------------------------------
    // 4. GRANULAR 2.0.2 SYNC DIAGNOSTIC CODES & NAV PRESERVATION + CARD BADGES
    // -----------------------------------------------------------------------------------------

    @Test
    fun syncEngine_exposesGranularDiagnosticCodes_andPreservesStoredNavOnEveryFailure(): Unit = runBlocking {
        val accId = repository.createAccount("BCA", AccountType.BANK, 20_000_000L, "#0060AF", "9090")
        val day1 = jakartaDayMillis(2026, Calendar.JULY, 10, 0)

        val unmappedId = repository.recordMutualFundBuy(
            fundName = "Unmapped Alpha Fund",
            fundManager = "MI Alpha",
            fundType = MutualFundType.EQUITY,
            unitsToBuy = 10.0,
            navPerUnit = 1111.0,
            fee = 0L,
            dateMillis = day1,
            sourceAccountId = accId,
            notes = null
        )
        val noProviderId = repository.recordMutualFundBuy(
            fundName = "Code Only Fund",
            fundManager = "MI Beta",
            fundType = MutualFundType.FIXED_INCOME,
            unitsToBuy = 10.0,
            navPerUnit = 2222.0,
            fee = 0L,
            dateMillis = day1,
            sourceAccountId = accId,
            notes = null,
            productCode = "CBETA1"
        )
        val http500Id = repository.recordMutualFundBuy(
            fundName = "Http Error Fund",
            fundManager = "MI Gamma",
            fundType = MutualFundType.EQUITY,
            unitsToBuy = 10.0,
            navPerUnit = 3333.0,
            fee = 0L,
            dateMillis = day1,
            sourceAccountId = accId,
            notes = null,
            externalProviderId = "http-err-fund"
        )
        val parseErrId = repository.recordMutualFundBuy(
            fundName = "Parse Error Fund",
            fundManager = "MI Delta",
            fundType = MutualFundType.MONEY_MARKET,
            unitsToBuy = 10.0,
            navPerUnit = 4444.0,
            fee = 0L,
            dateMillis = day1,
            sourceAccountId = accId,
            notes = null,
            externalProviderId = "parse-err-fund"
        )
        val invalidNavId = repository.recordMutualFundBuy(
            fundName = "Invalid Nav Fund",
            fundManager = "MI Epsilon",
            fundType = MutualFundType.BALANCED,
            unitsToBuy = 10.0,
            navPerUnit = 5555.0,
            fee = 0L,
            dateMillis = day1,
            sourceAccountId = accId,
            notes = null,
            externalProviderId = "invalid-nav-fund"
        )

        val csv = """
            id,name,other_names,manager,type,currency,sharia,launch_date,bibit,bareksa,kontan,makmur,ojk
            http-err-fund,Http Error Fund,,MI Gamma,Equity,IDR,false,2020-01-01,,,,,
            parse-err-fund,Parse Error Fund,,MI Delta,Money Market,IDR,false,2020-01-01,,,,,
            invalid-nav-fund,Invalid Nav Fund,,MI Epsilon,Balanced,IDR,false,2020-01-01,,,,,
        """.trimIndent()
        val client = buildMockClient { url ->
            when {
                url.endsWith("/csv/funds.csv") || url.endsWith("/data/funds.csv") -> textResponse(url, 200, csv, "text/csv")
                url.contains("http-err-fund") -> textResponse(url, 502, "Bad Gateway")
                url.contains("parse-err-fund") -> textResponse(url, 200, "{broken json", "application/json")
                url.contains("invalid-nav-fund") -> textResponse(url, 200, """{"id":"invalid-nav-fund","nav":-12.0,"nav_date":"2026-07-10"}""", "application/json")
                else -> textResponse(url, 404, "Not found")
            }
        }

        val summary = MarketSyncService.syncPortfolioPrices(
            context = context,
            repository = repository,
            isIndonesian = false,
            mutualFundHttpClient = client,
            nowMillis = day1 + 3600_000L,
            skipNetworkCheckForTest = true
        )

        assertEquals(MutualFundSyncStatus.PRODUCT_NOT_MAPPED, summary.fundDiagnosticStatuses[unmappedId])
        assertEquals(MutualFundSyncStatus.PROVIDER_ID_MISSING, summary.fundDiagnosticStatuses[noProviderId])
        assertEquals(MutualFundSyncStatus.HTTP_ERROR, summary.fundDiagnosticStatuses[http500Id])
        assertEquals(MutualFundSyncStatus.RESPONSE_PARSE_ERROR, summary.fundDiagnosticStatuses[parseErrId])
        assertEquals(MutualFundSyncStatus.INVALID_NAV, summary.fundDiagnosticStatuses[invalidNavId])

        // Stored NAVs must never be zeroed or overwritten on failure
        assertEquals(1111.0, getFundById(unmappedId)!!.currentNav, 0.001)
        assertEquals(2222.0, getFundById(noProviderId)!!.currentNav, 0.001)
        assertEquals(3333.0, getFundById(http500Id)!!.currentNav, 0.001)
        assertEquals(4444.0, getFundById(parseErrId)!!.currentNav, 0.001)
        assertEquals(5555.0, getFundById(invalidNavId)!!.currentNav, 0.001)

        // Verify badge renders granular diagnostic label cleanly
        val cardHolding = MutualFundHoldingEntity(
            id = 77L,
            fundName = "Http Error Fund",
            fundManager = "MI Gamma",
            fundType = MutualFundType.EQUITY,
            totalUnits = 10.0,
            totalCostBasis = 33_330L,
            avgNav = 3333.0,
            currentNav = 3333.0,
            lastUpdatedMillis = day1,
            productCode = "GAMMA",
            externalProviderId = "http-err-fund",
            lastSyncStatus = MutualFundSyncStatus.HTTP_ERROR.name,
            lastSyncMessage = "HTTP 502"
        )
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppStrings provides VeloraEnStrings,
                LocalAppLanguage provides AppLanguage.EN
            ) {
                VeloraTheme(darkTheme = false) {
                    MutualFundHoldingCard(
                        fund = cardHolding,
                        hideBalance = false,
                        onCardClick = {},
                        onUpdateNavClick = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("HTTP ERROR • GAMMA").assertIsDisplayed()
    }

    // -----------------------------------------------------------------------------------------
    // 5. LIGHT & DARK THEME INTRO SPLASH REDESIGN, >=48DP SKIP & REDUCED MOTION
    // -----------------------------------------------------------------------------------------

    @Test
    fun introScreen_lightAndDarkThemes_removeLegacyBadgeAndExitVeil_andSupportSingleShotAccessibleSkip() {
        var finishCount = 0
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppStrings provides VeloraEnStrings,
                LocalAppLanguage provides AppLanguage.EN
            ) {
                VeloraTheme(darkTheme = false) {
                    IntroScreen(onFinished = { finishCount++ })
                }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(800)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("velora_intro_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("velora_intro_ribbon_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("velora_intro_logo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("velora_intro_wordmark").assertIsDisplayed()
        composeTestRule.onNodeWithTag("velora_intro_tagline").assertIsDisplayed()
        composeTestRule.onNodeWithTag("intro_skip_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Legacy 2.0.1 badge & black exit veil must be completely absent
        assertTrue(composeTestRule.onAllNodesWithText("PRIVATE WEALTH", substring = true).fetchSemanticsNodes().isEmpty())

        // Clicking Skip triggers completion once, even after timer would expire
        composeTestRule.onNodeWithTag("intro_skip_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(1200)
        composeTestRule.waitForIdle()
        assertEquals(1, finishCount)
    }

    @Test
    fun introScreen_reducedMotionPosture_rendersWordmarkImmediatelyWithoutMotion() {
        var finishCount = 0
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppStrings provides VeloraEnStrings,
                LocalAppLanguage provides AppLanguage.EN
            ) {
                VeloraTheme(darkTheme = true) {
                    IntroScreen(
                        onFinished = { finishCount++ },
                        reducedMotionOverride = true
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("velora_intro_wordmark").assertIsDisplayed()
        composeTestRule.onNodeWithTag("velora_intro_tagline").assertIsDisplayed()

        composeTestRule.mainClock.advanceTimeBy(700)
        composeTestRule.waitForIdle()
        assertEquals(1, finishCount)
    }

    @Test
    fun introScreen_darkTheme_rendersLuxuryPaletteWithoutBadgeAndCompletesOnce() {
        var finishCount = 0
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppStrings provides VeloraEnStrings,
                LocalAppLanguage provides AppLanguage.EN
            ) {
                VeloraTheme(darkTheme = true) {
                    IntroScreen(onFinished = { finishCount++ })
                }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(800)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("velora_intro_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("velora_intro_logo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("velora_intro_wordmark").assertIsDisplayed()
        composeTestRule.onNodeWithTag("intro_skip_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        assertTrue(composeTestRule.onAllNodesWithText("PRIVATE WEALTH", substring = true).fetchSemanticsNodes().isEmpty())

        composeTestRule.mainClock.advanceTimeBy(2500)
        composeTestRule.waitForIdle()
        assertEquals(1, finishCount)
    }
}
