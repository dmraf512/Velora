package com.example

import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundType
import com.example.data.model.SnapshotSource
import com.example.data.remote.MutualFundNavParser
import com.example.data.remote.ProviderFetchResult
import com.example.data.remote.ReksadanaIdProviderAdapter
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assume
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

/**
 * Explicit live endpoint probe isolated behind `-Dvelora.liveTests=true`.
 * Standard deterministic test runs skip this test so offline CI never depends on external networks.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VeloraLiveEndpointIntegrationTest {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun fetchPreview(url: String): String {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "VELORA-Android/2.0.2")
                .build()
            client.newCall(req).execute().use { resp ->
                val contentType = resp.header("Content-Type") ?: "unknown"
                val body = resp.body?.string().orEmpty()
                "HTTP ${resp.code} | ct=$contentType | len=${body.length} | head=${body.take(280).replace("\n", "\\n")}"
            }
        } catch (e: Exception) {
            "EXC ${e.javaClass.simpleName}: ${e.message}"
        }
    }

    @Test
    fun probeLiveReksadanaEndpoints() = runBlocking {
        Assume.assumeTrue(
            "Live endpoint tests require -Dvelora.liveTests=true",
            java.lang.Boolean.getBoolean("velora.liveTests")
        )

        val urls = listOf(
            "https://reksadana.risanb.com/csv/funds.csv",
            "https://reksadana.risanb.com/api/funds.json",
            "https://raw.githubusercontent.com/risan/reksadana-id/main/data/funds.csv",
            "https://raw.githubusercontent.com/risan/reksadana-id/main/data/products.json",
            "https://raw.githubusercontent.com/risan/reksadana-id/main/data/bibit/funds.csv",
            "https://raw.githubusercontent.com/risan/reksadana-id/main/data/kontan/funds.csv"
        )
        urls.forEach { u ->
            println("PROBE $u -> ${fetchPreview(u)}")
        }

        // Verify JSON bulk directory parsing independently
        val jsonBulk = runCatching {
            val req = Request.Builder()
                .url("https://reksadana.risanb.com/api/funds.json")
                .header("User-Agent", "VELORA-Android/2.0.2")
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val parsed = if (resp.isSuccessful) {
                    MutualFundNavParser.parseFeedJsonStrict(body, SnapshotSource.COMMUNITY_FEED, "risanb")
                } else null
                "HTTP ${resp.code} ct=${resp.header("Content-Type")} parsed=$parsed"
            }
        }.getOrElse { "EXC ${it.message}" }
        println("LIVE_JSON_DIR_PARSE -> $jsonBulk")

        val adapter = ReksadanaIdProviderAdapter(client = client)
        val dir = adapter.fetchDirectory()
        when (dir) {
            is ProviderFetchResult.Success -> {
                println("DIR_SUCCESS count=${dir.value.size}")
                val rd3206 = dir.value.filter {
                    it.allExternalIdsLower().contains("rd3206") ||
                        it.name.contains("Sucorinvest", ignoreCase = true)
                }.take(3)
                rd3206.forEach { e ->
                    println("MATCH_ENTRY name=${e.name} | extId=${e.externalId} | bibit=${e.bibitId} | bareksa=${e.bareksaId} | kontan=${e.kontanId} | makmur=${e.makmurId} | nav=${e.latestNav} | date=${e.valuationDateMillis} | src=${e.providerSource} | ojk=${e.ojkCode}")
                    val slug = e.externalId
                    if (!slug.isNullOrBlank()) {
                        println("  PROBE_SLUG_JSON -> ${fetchPreview("https://reksadana.risanb.com/api/funds/$slug.json")}")
                        println("  PROBE_SLUG_CSV  -> ${fetchPreview("https://reksadana.risanb.com/csv/nav/$slug.csv")}")
                    }
                    e.bibitIds().firstOrNull()?.let { bId ->
                        println("  PROBE_BIBIT_NAV -> ${fetchPreview("https://raw.githubusercontent.com/risan/reksadana-id/main/data/bibit/nav/$bId.csv")}")
                    }
                    e.kontanIds().firstOrNull()?.let { kId ->
                        println("  PROBE_KONTAN_NAV -> ${fetchPreview("https://raw.githubusercontent.com/risan/reksadana-id/main/data/kontan/nav/$kId.csv")}")
                    }
                    e.bareksaIds().firstOrNull()?.let { brId ->
                        println("  PROBE_BAREKSA_NAV -> ${fetchPreview("https://raw.githubusercontent.com/risan/reksadana-id/main/data/bareksa/nav/$brId.csv")}")
                    }
                    e.makmurIds().firstOrNull()?.let { mId ->
                        println("  PROBE_MAKMUR_NAV -> ${fetchPreview("https://raw.githubusercontent.com/risan/reksadana-id/main/data/makmur/nav/$mId.csv")}")
                    }
                }
                val sample = rd3206.firstOrNull()
                if (sample != null) {
                    val holding = MutualFundHoldingEntity(
                        id = 1L,
                        fundName = sample.name,
                        fundManager = sample.manager,
                        fundType = sample.fundType ?: MutualFundType.EQUITY,
                        totalUnits = 100.0,
                        totalCostBasis = 100_000L,
                        avgNav = 1000.0,
                        currentNav = 1000.0,
                        lastUpdatedMillis = 0L,
                        productCode = sample.productCode,
                        isinCode = sample.isinCode,
                        externalProviderId = sample.encodedExternalProviderId() ?: sample.resolvedExternalId(),
                        navSource = SnapshotSource.TRANSACTION.name,
                        valuationDateMillis = 0L
                    )
                    val quote = adapter.fetchFundQuote(holding, sample)
                    println("LIVE_QUOTE_RESULT -> $quote")
                }
            }
            is ProviderFetchResult.Failure -> {
                println("DIR_FAILURE status=${dir.status} diag=${dir.diagnosticStatus} http=${dir.httpCode} msg=${dir.message}")
            }
        }
    }

    @Test
    fun probeMajorisRd832Endpoints() = runBlocking {
        Assume.assumeTrue(
            "Live endpoint tests require -Dvelora.liveTests=true",
            java.lang.Boolean.getBoolean("velora.liveTests")
        )

        val candidates = listOf(
            "slug_json_primary" to "https://reksadana.risanb.com/api/funds/RD832.json",
            "slug_csv_primary" to "https://reksadana.risanb.com/csv/nav/RD832.csv",
            "slug_api_csv_unverified" to "https://reksadana.risanb.com/api/funds/RD832/nav.csv",
            "bibit_json_raw_unverified" to "https://raw.githubusercontent.com/risan/reksadana-id/main/data/bibit/funds/RD832.json",
            "bibit_nav_csv_raw_unverified" to "https://raw.githubusercontent.com/risan/reksadana-id/main/data/bibit/nav/RD832.csv",
            "kontan_nav_csv_raw_unverified" to "https://raw.githubusercontent.com/risan/reksadana-id/main/data/kontan/nav/15396.csv",
            "bareksa_nav_csv_raw_unverified" to "https://raw.githubusercontent.com/risan/reksadana-id/main/data/bareksa/nav/3035.csv",
            "bibit_nav_csv_cdn_unverified" to "https://cdn.jsdelivr.net/gh/risan/reksadana-id@main/data/bibit/nav/RD832.csv",
            "kontan_nav_csv_cdn_unverified" to "https://cdn.jsdelivr.net/gh/risan/reksadana-id@main/data/kontan/nav/15396.csv",
            "bareksa_nav_csv_cdn_unverified" to "https://cdn.jsdelivr.net/gh/risan/reksadana-id@main/data/bareksa/nav/3035.csv",
            "bibit_funds_csv_raw" to "https://raw.githubusercontent.com/risan/reksadana-id/main/data/bibit/funds.csv",
            "kontan_funds_csv_raw" to "https://raw.githubusercontent.com/risan/reksadana-id/main/data/kontan/funds.csv",
            "master_funds_csv_primary" to "https://reksadana.risanb.com/csv/funds.csv",
            "master_funds_json_primary" to "https://reksadana.risanb.com/api/funds.json"
        )

        val dummyEntry = com.example.data.remote.MutualFundDirectoryEntry(
            productCode = "RD832",
            externalId = "RD832",
            bibitId = "RD832",
            bareksaId = "3035",
            kontanId = "15396",
            name = "Majoris Pasar Uang Syariah Indonesia",
            manager = "Majoris Asset Management"
        )

        val dateFmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("Asia/Jakarta")
        }

        for ((label, url) in candidates) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "VELORA-Android/2.0.3")
                    .build()
                client.newCall(req).execute().use { resp ->
                    val ct = resp.header("Content-Type") ?: "unknown"
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        println("RD832_PROBE|$label|HTTP=${resp.code}|ct=$ct|url=$url")
                    } else if (label.endsWith("funds_csv_raw") || label == "master_funds_csv_primary") {
                        val parsed = MutualFundNavParser.parseDirectoryCsvStrict(body, SnapshotSource.COMMUNITY_FEED, "reksadana_id")
                        when (parsed) {
                            is ProviderFetchResult.Success -> {
                                val row = parsed.value.first.firstOrNull {
                                    it.allExternalIdsLower().any { id -> id in setOf("rd832", "15396", "3035") } ||
                                        it.productName.equals("Majoris Pasar Uang Syariah Indonesia", ignoreCase = true)
                                } ?: parsed.value.second.firstOrNull {
                                    it.allExternalIdsLower().any { id -> id in setOf("rd832", "15396", "3035") }
                                }
                                val desc = when (row) {
                                    is com.example.data.remote.MutualFundNavQuote ->
                                        "nav=${row.nav}|date=${row.valuationDateMillis.takeIf { it > 0 }?.let { dateFmt.format(java.util.Date(it)) }}|src=${row.providerSource}|ext=${row.externalId}|b=${row.bibitId}|br=${row.bareksaId}|k=${row.kontanId}"
                                    is com.example.data.remote.MutualFundDirectoryEntry ->
                                        "DIR_ONLY nav=${row.latestNav}|date=${row.valuationDateMillis.takeIf { it > 0 }?.let { dateFmt.format(java.util.Date(it)) }}|src=${row.providerSource}|ext=${row.externalId}"
                                    else -> "NOT_FOUND"
                                }
                                println("RD832_PROBE|$label|HTTP=${resp.code}|ct=$ct|$desc")
                            }
                            is ProviderFetchResult.Failure -> {
                                println("RD832_PROBE|$label|HTTP=${resp.code}|PARSE_FAIL=${parsed.message}")
                            }
                        }
                    } else if (url.endsWith(".json")) {
                        val schemaHint = runCatching {
                            val trimmed = body.trim()
                            if (trimmed.startsWith("[")) {
                                val arr = org.json.JSONArray(trimmed)
                                var hit = "len=${arr.length()}"
                                for (i in 0 until arr.length()) {
                                    val o = arr.optJSONObject(i) ?: continue
                                    val s = o.toString()
                                    if (s.contains("RD832", ignoreCase = true) || s.contains("Majoris Pasar Uang Syariah", ignoreCase = true)) {
                                        hit = "arr[${arr.length()}] sample=${o.toString().take(320)}"
                                        break
                                    }
                                }
                                hit
                            } else {
                                val o = org.json.JSONObject(trimmed)
                                val keys = o.keys().asSequence().toList()
                                val subHints = keys.mapNotNull { k ->
                                    when (val v = o.opt(k)) {
                                        is org.json.JSONArray -> "$k=Array(${v.length()})[first=${v.opt(0)?.toString()?.take(120)}]"
                                        is org.json.JSONObject -> "$k=Obj(${v.toString().take(120)})"
                                        else -> null
                                    }
                                }
                                "keys=$keys subs=${subHints.joinToString(" ; ")}"
                            }
                        }.getOrElse { "ERR:${it.message}" }
                        val parsed = MutualFundNavParser.parseFeedJsonStrict(body, SnapshotSource.COMMUNITY_FEED, "reksadana_id")
                        when (parsed) {
                            is ProviderFetchResult.Success -> {
                                val q = parsed.value.first.firstOrNull {
                                    label != "master_funds_json_primary" ||
                                        it.allExternalIdsLower().contains("rd832") ||
                                        it.productName.contains("Majoris Pasar Uang Syariah", ignoreCase = true)
                                }
                                val dStr = q?.valuationDateMillis?.takeIf { it > 0 }?.let { dateFmt.format(java.util.Date(it)) } ?: "none"
                                println("RD832_PROBE|$label|HTTP=${resp.code}|ct=$ct|nav=${q?.nav}|date=$dStr|src=${q?.providerSource}|len=${body.length}|schema=$schemaHint")
                            }
                            is ProviderFetchResult.Failure -> {
                                println("RD832_PROBE|$label|HTTP=${resp.code}|PARSE_FAIL=${parsed.message}|schema=$schemaHint")
                            }
                        }
                    } else {
                        val parsed = MutualFundNavParser.parsePerFundNavCsvStrict(body, dummyEntry, SnapshotSource.COMMUNITY_FEED, "reksadana_id")
                        val firstLine = body.lines().firstOrNull { it.isNotBlank() }.orEmpty()
                        val tailLines = body.lines().filter { it.isNotBlank() }.takeLast(3).joinToString(" ; ")
                        when (parsed) {
                            is ProviderFetchResult.Success -> {
                                val q = parsed.value
                                val dStr = dateFmt.format(java.util.Date(q.valuationDateMillis))
                                println("RD832_PROBE|$label|HTTP=${resp.code}|ct=$ct|nav=${q.nav}|date=$dStr|src=${q.providerSource}|head=[$firstLine]|tail=[$tailLines]")
                            }
                            is ProviderFetchResult.Failure -> {
                                println("RD832_PROBE|$label|HTTP=${resp.code}|PARSE_FAIL=${parsed.message}|head=[$firstLine]|tail=[$tailLines]")
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                println("RD832_PROBE|$label|EXC=${e.javaClass.simpleName}:${e.message}|url=$url")
            }
        }

        // End-to-end adapter & registry arbitration probe with Majoris RD832 (Bibit=RD832, Bareksa=3035, Kontan=15396)
        val adapter = ReksadanaIdProviderAdapter(client = client)
        val storedDayNov22 = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Jakarta")).apply {
            set(2026, java.util.Calendar.NOVEMBER, 22, 0, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        val holding = MutualFundHoldingEntity(
            id = 832L,
            fundName = "Majoris Pasar Uang Syariah Indonesia",
            fundManager = "PT Majoris Asset Management",
            fundType = MutualFundType.MONEY_MARKET,
            totalUnits = 100.0,
            totalCostBasis = 150_721L,
            avgNav = 1507.21,
            currentNav = 1507.21,
            lastUpdatedMillis = storedDayNov22,
            productCode = "RD832",
            externalProviderId = com.example.data.remote.PlatformIdentifierCodec.encode(
                slug = "RD832",
                bibit = "RD832",
                kontan = "15396",
                bareksa = "3035"
            ),
            navSource = SnapshotSource.COMMUNITY_FEED.name,
            valuationDateMillis = storedDayNov22,
            providerSource = "bibit"
        )
        val adapterCandidates = adapter.fetchCandidateQuotes(holding, dummyEntry)
        adapterCandidates.forEach { cand ->
            when (val r = cand.result) {
                is ProviderFetchResult.Success -> {
                    val dStr = dateFmt.format(java.util.Date(r.value.valuationDateMillis))
                    println("RD832_CANDIDATE|${cand.endpointLabel}|HTTP=${cand.httpCode}|origin=${cand.providerOrigin}|nav=${r.value.nav}|date=$dStr|prov=${r.value.providerSource}|url=${cand.sanitizedTarget}")
                }
                is ProviderFetchResult.Failure -> {
                    println("RD832_CANDIDATE|${cand.endpointLabel}|HTTP=${cand.httpCode ?: r.httpCode}|origin=${cand.providerOrigin}|FAIL=${r.status}:${r.message}|url=${cand.sanitizedTarget}")
                }
            }
        }
        val registry = com.example.data.remote.MutualFundProviderRegistry(listOf(adapter))
        val bulkQuotes = registry.fetchBulkQuotesByProvider()
        val outcomeNov22 = registry.syncFund(
            holding = holding,
            directory = listOf(dummyEntry),
            bulkQuotesByProvider = bulkQuotes,
            nowMillis = storedDayNov22 + 12 * 3600_000L
        )
        println("RD832_REGISTRY_VS_NOV22|status=${outcomeNov22.status}|diag=${outcomeNov22.diagnosticStatus}|msg=${outcomeNov22.message}|attempts=${outcomeNov22.attempts.size}")
        outcomeNov22.attempts.forEach { a ->
            val dStr = a.candidateValuationDateMillis?.let { dateFmt.format(java.util.Date(it)) } ?: "none"
            println("RD832_ATTEMPT|${a.endpointLabel}|HTTP=${a.httpCode}|origin=${a.providerOrigin}|nav=${a.candidateNav}|date=$dStr|dec=${a.decision}|reason=${a.reason}")
        }
        // Also simulate fresh holding (no stored valuationDateMillis) to see what live winner is selected
        val freshOutcome = registry.syncFund(
            holding = holding.copy(valuationDateMillis = 0L, navSource = SnapshotSource.TRANSACTION.name, providerSource = null),
            directory = listOf(dummyEntry),
            bulkQuotesByProvider = bulkQuotes,
            nowMillis = storedDayNov22 + 12 * 3600_000L
        )
        val winDate = freshOutcome.quote?.valuationDateMillis?.takeIf { it > 0L }?.let { dateFmt.format(java.util.Date(it)) } ?: "none"
        println("RD832_REGISTRY_FRESH|status=${freshOutcome.status}|nav=${freshOutcome.quote?.nav}|date=$winDate|prov=${freshOutcome.quote?.providerSource}|msg=${freshOutcome.message}")
    }
}
