package com.example.data.remote

import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundSyncStatus
import com.example.data.model.MutualFundType
import com.example.data.model.SnapshotSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

data class EndpointCandidateResult(
    val endpointLabel: String,
    val providerOrigin: String,
    val sanitizedTarget: String,
    val httpCode: Int? = null,
    val result: ProviderFetchResult<MutualFundNavQuote>,
    val isUnverified: Boolean = false
)

interface MutualFundNavProviderAdapter {
    val capabilities: ProviderCapabilities

    fun supportsFund(
        holding: MutualFundHoldingEntity,
        directoryEntry: MutualFundDirectoryEntry?
    ): Boolean

    suspend fun fetchDirectory(): ProviderFetchResult<List<MutualFundDirectoryEntry>>

    suspend fun fetchBulkQuotes(): ProviderFetchResult<List<MutualFundNavQuote>> =
        ProviderFetchResult.Success(emptyList())

    suspend fun fetchFundQuote(
        holding: MutualFundHoldingEntity,
        directoryEntry: MutualFundDirectoryEntry?
    ): ProviderFetchResult<MutualFundNavQuote>

    suspend fun fetchCandidateQuotes(
        holding: MutualFundHoldingEntity,
        directoryEntry: MutualFundDirectoryEntry?
    ): List<EndpointCandidateResult> {
        val single = fetchFundQuote(holding, directoryEntry)
        val origin = NavResolutionPolicy.normalizeProviderSource(
            capabilities.snapshotSource,
            capabilities.providerId
        ) ?: capabilities.providerId
        return listOf(
            EndpointCandidateResult(
                endpointLabel = capabilities.displayName,
                providerOrigin = origin,
                sanitizedTarget = DiagnosticSanitizer.sanitizeTargetUrl(capabilities.providerId),
                httpCode = (single as? ProviderFetchResult.Failure)?.httpCode,
                result = single
            )
        )
    }
}

data class MutualFundSyncOutcome(
    val status: MutualFundSyncStatus,
    val quote: MutualFundNavQuote? = null,
    val matchedDirectoryEntry: MutualFundDirectoryEntry? = null,
    val providerId: String? = null,
    val message: String,
    val diagnosticStatus: MutualFundSyncStatus = status,
    val httpCode: Int? = null,
    val attempts: List<ProviderAttemptDiagnostic> = emptyList()
)

/**
 * Adapter for the Reksadana ID public dataset & documented endpoints
 * (`reksadana.risanb.com` + `github.com/risan/reksadana-id`):
 * - Documented directory & API: `/csv/funds.csv`, `/api/funds.json`
 * - Documented per-fund endpoints: `/api/funds/{id}.json`, `/csv/nav/{id}.csv` (`date,nav,source`)
 * - Legacy/dataset fallback endpoints: `/data/funds.csv`, `/data/bibit|kontan/funds.csv`,
 *   `/data/bibit|kontan|bareksa|makmur/nav/{id}.csv`, `/api/funds/{id}/nav.csv`
 */
class ReksadanaIdProviderAdapter(
    private val client: OkHttpClient,
    private val primaryHost: String = "https://reksadana.risanb.com",
    private val rawRepoBases: List<String> = listOf(
        "https://raw.githubusercontent.com/risan/reksadana-id/main",
        "https://cdn.jsdelivr.net/gh/risan/reksadana-id@main"
    )
) : MutualFundNavProviderAdapter {

    override val capabilities: ProviderCapabilities = ProviderCapabilities(
        providerId = "reksadana_id",
        displayName = "Reksadana ID",
        snapshotSource = SnapshotSource.COMMUNITY_FEED,
        supportsDirectory = true,
        supportsBulkQuotes = true,
        supportsPerFundQuote = true,
        supportedTypes = MutualFundType.values().toSet(),
        supportedCurrencies = setOf("IDR", "USD"),
        supportsShariaFunds = true
    )

    override fun supportsFund(
        holding: MutualFundHoldingEntity,
        directoryEntry: MutualFundDirectoryEntry?
    ): Boolean {
        if (holding.fundType !in capabilities.supportedTypes) return false
        if (directoryEntry != null) {
            if (directoryEntry.currency.uppercase(Locale.ROOT) !in capabilities.supportedCurrencies) return false
            return !directoryEntry.externalId.isNullOrBlank() ||
                !directoryEntry.bibitId.isNullOrBlank() ||
                !directoryEntry.bareksaId.isNullOrBlank() ||
                !directoryEntry.makmurId.isNullOrBlank() ||
                !directoryEntry.kontanId.isNullOrBlank() ||
                directoryEntry.latestNav != null
        }
        val cleanIsin = holding.isinCode?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
        if (cleanIsin != null && !cleanIsin.startsWith("ID")) {
            return false
        }
        return !holding.externalProviderId.isNullOrBlank() ||
            MutualFundNavParser.sanitizeProductCodeCandidate(
                holding.productCode,
                holding.fundName,
                holding.externalProviderId
            ) != null ||
            cleanIsin != null
    }

    override suspend fun fetchDirectory(): ProviderFetchResult<List<MutualFundDirectoryEntry>> = withContext(Dispatchers.IO) {
        val merged = linkedMapOf<String, MutualFundDirectoryEntry>()
        var lastFailure: ProviderFetchResult.Failure? = null

        val csvUrls = buildList {
            add("$primaryHost/csv/funds.csv")
            add("$primaryHost/data/funds.csv")
            rawRepoBases.forEach { base -> add("$base/data/funds.csv") }
        }
        for (url in csvUrls) {
            when (val res = executeTextGet(url, treat404AsNotFound = true)) {
                is ProviderFetchResult.Success -> {
                    when (val parsed = MutualFundNavParser.parseDirectoryCsvStrict(res.value, SnapshotSource.COMMUNITY_FEED, capabilities.providerId)) {
                        is ProviderFetchResult.Success -> {
                            parsed.value.second.forEach { entry ->
                                val key = entryKey(entry)
                                merged[key] = entry.copy(isLiveQuote = true)
                            }
                            if (merged.isNotEmpty()) break
                        }
                        is ProviderFetchResult.Failure -> lastFailure = parsed
                    }
                }
                is ProviderFetchResult.Failure -> lastFailure = res
            }
        }

        // Documented summary JSON API (/api/funds.json) carries ojk and array sub-IDs
        val jsonUrls = buildList {
            add("$primaryHost/api/funds.json")
            rawRepoBases.forEach { base -> add("$base/data/products.json") }
        }
        for (url in jsonUrls) {
            when (val res = executeTextGet(url, treat404AsNotFound = true)) {
                is ProviderFetchResult.Success -> {
                    when (val parsed = MutualFundNavParser.parseFeedJsonStrict(res.value, SnapshotSource.COMMUNITY_FEED, capabilities.providerId)) {
                        is ProviderFetchResult.Success -> {
                            mergeEnrichmentEntries(merged, parsed.value.second)
                            if (parsed.value.second.isNotEmpty()) break
                        }
                        is ProviderFetchResult.Failure -> if (merged.isEmpty() && lastFailure == null) lastFailure = parsed
                    }
                }
                is ProviderFetchResult.Failure -> if (merged.isEmpty() && lastFailure == null) lastFailure = res
            }
        }

        // Optional enrichment with bibit/funds.csv and kontan/funds.csv when available
        val enrichmentCsvPaths = listOf("data/kontan/funds.csv" to "kontan", "data/bibit/funds.csv" to "bibit")
        for ((path, origin) in enrichmentCsvPaths) {
            val urls = buildList {
                rawRepoBases.forEach { base -> add("$base/$path") }
                add("$primaryHost/$path")
            }
            for (url in urls) {
                val res = executeTextGet(url, treat404AsNotFound = true)
                if (res is ProviderFetchResult.Success) {
                    val parsed = MutualFundNavParser.parseDirectoryCsvStrict(
                        csvText = res.value,
                        source = SnapshotSource.COMMUNITY_FEED,
                        providerId = capabilities.providerId,
                        defaultProviderSource = origin
                    )
                    if (parsed is ProviderFetchResult.Success && parsed.value.second.isNotEmpty()) {
                        mergeEnrichmentEntries(merged, parsed.value.second)
                        break
                    }
                }
            }
        }

        if (merged.isNotEmpty()) {
            ProviderFetchResult.Success(merged.values.sortedBy { it.name })
        } else {
            lastFailure ?: ProviderFetchResult.Failure(MutualFundSyncStatus.FUND_NOT_FOUND, "Mutual fund directory returned no products")
        }
    }

    private fun entryKey(entry: MutualFundDirectoryEntry): String =
        (entry.externalId ?: entry.isinCode ?: entry.productCode ?: entry.name).lowercase(Locale.ROOT)

    private fun mergeEnrichmentEntries(
        target: MutableMap<String, MutualFundDirectoryEntry>,
        enrichment: List<MutualFundDirectoryEntry>
    ) {
        if (enrichment.isEmpty()) return
        val byExtId = mutableMapOf<String, String>()
        target.forEach { (key, item) ->
            item.allExternalIdsLower().forEach { id -> byExtId[id] = key }
        }
        for (item in enrichment) {
            val matchedKey = item.externalId?.lowercase(Locale.ROOT)?.takeIf { target.containsKey(it) }
                ?: item.allExternalIdsLower().firstNotNullOfOrNull { byExtId[it] }
                ?: entryKey(item)
            val existing = target[matchedKey]
            val mergedItem = if (existing != null) {
                val itemWinsNav = when {
                    existing.latestNav == null -> item.latestNav != null
                    item.latestNav == null -> false
                    item.valuationDateMillis > existing.valuationDateMillis -> true
                    item.valuationDateMillis == existing.valuationDateMillis -> {
                        NavResolutionPolicy.classifyTier(SnapshotSource.COMMUNITY_FEED, item.providerSource).rank >
                            NavResolutionPolicy.classifyTier(SnapshotSource.COMMUNITY_FEED, existing.providerSource).rank
                    }
                    else -> false
                }
                val bestNav = if (itemWinsNav) item.latestNav else existing.latestNav
                val bestDate = maxOf(existing.valuationDateMillis, item.valuationDateMillis)
                val bestProv = if (itemWinsNav) (item.providerSource ?: existing.providerSource) else (existing.providerSource ?: item.providerSource)
                existing.copy(
                    productCode = existing.productCode ?: item.productCode,
                    isinCode = existing.isinCode ?: item.isinCode,
                    externalId = existing.externalId ?: item.externalId,
                    bibitId = existing.bibitId ?: item.bibitId,
                    bareksaId = existing.bareksaId ?: item.bareksaId,
                    makmurId = existing.makmurId ?: item.makmurId,
                    kontanId = existing.kontanId ?: item.kontanId,
                    ojkCode = existing.ojkCode ?: item.ojkCode,
                    ojkName = existing.ojkName ?: item.ojkName,
                    currency = existing.currency.ifBlank { item.currency },
                    latestNav = bestNav,
                    valuationDateMillis = bestDate,
                    providerSource = bestProv,
                    isLiveQuote = existing.isLiveQuote || item.isLiveQuote
                )
            } else {
                item
            }
            target[matchedKey] = mergedItem
            mergedItem.allExternalIdsLower().forEach { id -> byExtId[id] = matchedKey }
        }
    }

    override suspend fun fetchBulkQuotes(): ProviderFetchResult<List<MutualFundNavQuote>> = withContext(Dispatchers.IO) {
        var lastFailure: ProviderFetchResult.Failure? = null
        val collected = linkedMapOf<String, MutualFundNavQuote>()

        fun acceptQuote(q: MutualFundNavQuote) {
            val k = (q.externalId ?: q.isinCode ?: q.productCode ?: q.productName).lowercase(Locale.ROOT)
            val prev = collected[k]
            if (prev == null || q.valuationDateMillis > prev.valuationDateMillis) {
                collected[k] = q
            } else if (q.valuationDateMillis == prev.valuationDateMillis) {
                val qRank = NavResolutionPolicy.classifyTier(q.source, q.providerSource).rank
                val prevRank = NavResolutionPolicy.classifyTier(prev.source, prev.providerSource).rank
                if (qRank > prevRank) {
                    collected[k] = q
                }
            }
        }

        val jsonUrls = buildList {
            add("$primaryHost/api/funds.json")
            rawRepoBases.forEach { base -> add("$base/data/products.json") }
        }
        for (url in jsonUrls) {
            when (val res = executeTextGet(url, treat404AsNotFound = true)) {
                is ProviderFetchResult.Success -> {
                    when (val parsed = MutualFundNavParser.parseFeedJsonStrict(res.value, SnapshotSource.COMMUNITY_FEED, capabilities.providerId)) {
                        is ProviderFetchResult.Success -> {
                            if (parsed.value.first.isNotEmpty()) {
                                parsed.value.first.forEach(::acceptQuote)
                                break
                            }
                        }
                        is ProviderFetchResult.Failure -> lastFailure = parsed
                    }
                }
                is ProviderFetchResult.Failure -> lastFailure = res
            }
        }

        val bulkCsvPaths = listOf("data/kontan/funds.csv" to "kontan", "data/bibit/funds.csv" to "bibit")
        for ((path, origin) in bulkCsvPaths) {
            val urls = buildList {
                rawRepoBases.forEach { base -> add("$base/$path") }
                add("$primaryHost/$path")
            }
            for (url in urls) {
                when (val res = executeTextGet(url, treat404AsNotFound = true)) {
                    is ProviderFetchResult.Success -> {
                        when (val parsed = MutualFundNavParser.parseDirectoryCsvStrict(
                            csvText = res.value,
                            source = SnapshotSource.COMMUNITY_FEED,
                            providerId = capabilities.providerId,
                            defaultProviderSource = origin
                        )) {
                            is ProviderFetchResult.Success -> {
                                if (parsed.value.first.isNotEmpty()) {
                                    parsed.value.first.forEach(::acceptQuote)
                                    break
                                }
                            }
                            is ProviderFetchResult.Failure -> lastFailure = parsed
                        }
                    }
                    is ProviderFetchResult.Failure -> lastFailure = res
                }
            }
        }

        if (collected.isNotEmpty()) {
            ProviderFetchResult.Success(collected.values.toList())
        } else {
            lastFailure ?: ProviderFetchResult.Success(emptyList())
        }
    }

    private data class HttpTextResponse(
        val httpCode: Int?,
        val result: ProviderFetchResult<String>
    )

    private fun buildEffectiveEntry(
        holding: MutualFundHoldingEntity,
        directoryEntry: MutualFundDirectoryEntry?
    ): MutualFundDirectoryEntry {
        val cleanProdCode = MutualFundNavParser.sanitizeProductCodeCandidate(
            holding.productCode,
            holding.fundName,
            holding.externalProviderId
        )
        val decodedIds = PlatformIdentifierCodec.decode(holding.externalProviderId)
        return directoryEntry ?: MutualFundDirectoryEntry(
            productCode = cleanProdCode,
            isinCode = holding.isinCode?.trim()?.uppercase(Locale.ROOT)?.takeIf { MutualFundMatcher.isValidIsinFormat(it) },
            externalId = decodedIds.slug ?: holding.externalProviderId?.trim()?.takeIf { it.isNotEmpty() && !PlatformIdentifierCodec.isEncodedV1(it) },
            bibitId = decodedIds.bibitIds.takeIf { it.isNotEmpty() }?.joinToString(" "),
            bareksaId = decodedIds.bareksaIds.takeIf { it.isNotEmpty() }?.joinToString(" "),
            makmurId = decodedIds.makmurIds.takeIf { it.isNotEmpty() }?.joinToString(" "),
            kontanId = decodedIds.kontanIds.takeIf { it.isNotEmpty() }?.joinToString(" "),
            name = holding.fundName,
            manager = holding.fundManager,
            fundType = holding.fundType,
            isSharia = holding.fundType == MutualFundType.SHARIA ||
                holding.fundName.contains("syariah", true) ||
                holding.fundName.contains("sharia", true),
            currency = holding.currency.ifBlank { "IDR" },
            ojkName = holding.ojkName
        )
    }

    override suspend fun fetchCandidateQuotes(
        holding: MutualFundHoldingEntity,
        directoryEntry: MutualFundDirectoryEntry?
    ): List<EndpointCandidateResult> = withContext(Dispatchers.IO) {
        val decodedIds = PlatformIdentifierCodec.decode(holding.externalProviderId)
        val entry = buildEffectiveEntry(holding, directoryEntry)
        val slugId = entry.externalId?.trim()?.takeIf {
            it.isNotEmpty() && !it.contains(' ') && !PlatformIdentifierCodec.isEncodedV1(it)
        } ?: decodedIds.slug
        val bibitIds = (entry.bibitIds() + decodedIds.bibitIds).distinct()
        val bareksaIds = (entry.bareksaIds() + decodedIds.bareksaIds).distinct()
        val makmurIds = (entry.makmurIds() + decodedIds.makmurIds).distinct()
        val kontanIds = (entry.kontanIds() + decodedIds.kontanIds).distinct()

        val hasAnyTargetId = slugId != null || bibitIds.isNotEmpty() || bareksaIds.isNotEmpty() || kontanIds.isNotEmpty() || makmurIds.isNotEmpty()
        if (!hasAnyTargetId && (!entry.isLiveQuote || entry.latestNav == null || entry.valuationDateMillis <= 0L)) {
            return@withContext listOf(
                EndpointCandidateResult(
                    endpointLabel = "Reksadana ID Identifier Check",
                    providerOrigin = capabilities.providerId,
                    sanitizedTarget = DiagnosticSanitizer.sanitizeTargetUrl(primaryHost),
                    httpCode = null,
                    result = ProviderFetchResult.Failure(
                        status = MutualFundSyncStatus.FUND_NOT_FOUND,
                        message = "No external provider slug or platform ID mapped for ${holding.fundName}",
                        diagnosticStatus = MutualFundSyncStatus.PROVIDER_ID_MISSING
                    )
                )
            )
        }

        val candidates = mutableListOf<EndpointCandidateResult>()

        fun enrichQuote(quote: MutualFundNavQuote, fallbackOrigin: String?): MutualFundNavQuote {
            val normalizedProv = MutualFundNavParser.normalizeFeedSourceIdentity(
                embeddedSource = quote.providerSource,
                endpointOrigin = fallbackOrigin,
                snapshotSource = SnapshotSource.COMMUNITY_FEED,
                adapterProviderId = capabilities.providerId
            )
            return quote.copy(
                productCode = quote.productCode ?: entry.productCode,
                isinCode = quote.isinCode ?: entry.isinCode,
                externalId = quote.externalId ?: entry.externalId,
                ojkCode = quote.ojkCode ?: entry.ojkCode,
                ojkName = quote.ojkName ?: entry.ojkName,
                currency = quote.currency.ifBlank { entry.currency },
                providerSource = normalizedProv
            )
        }

        suspend fun probeJsonEndpoint(
            label: String,
            urlsInFallbackOrder: List<String>,
            defaultOrigin: String?
        ) {
            var lastCand: EndpointCandidateResult? = null
            for (url in urlsInFallbackOrder) {
                val http = executeHttpTextGet(url, treat404AsNotFound = true)
                val sanitizedUrl = DiagnosticSanitizer.sanitizeTargetUrl(url)
                when (val textRes = http.result) {
                    is ProviderFetchResult.Success -> {
                        when (val parsed = MutualFundNavParser.parseFeedJsonStrict(
                            jsonBody = textRes.value,
                            source = SnapshotSource.COMMUNITY_FEED,
                            providerId = capabilities.providerId,
                            defaultProviderSource = defaultOrigin
                        )) {
                            is ProviderFetchResult.Success -> {
                                val rawQuote = parsed.value.first.firstOrNull()
                                if (rawQuote != null) {
                                    val enriched = enrichQuote(rawQuote, defaultOrigin)
                                    val origin = enriched.providerSource ?: defaultOrigin ?: capabilities.providerId
                                    candidates.add(
                                        EndpointCandidateResult(
                                            endpointLabel = label,
                                            providerOrigin = origin,
                                            sanitizedTarget = sanitizedUrl,
                                            httpCode = http.httpCode ?: 200,
                                            result = ProviderFetchResult.Success(enriched, parsed.fetchedAtMillis)
                                        )
                                    )
                                    return
                                } else {
                                    lastCand = EndpointCandidateResult(
                                        endpointLabel = label,
                                        providerOrigin = defaultOrigin ?: capabilities.providerId,
                                        sanitizedTarget = sanitizedUrl,
                                        httpCode = http.httpCode ?: 200,
                                        result = ProviderFetchResult.Failure(
                                            MutualFundSyncStatus.PARSE_ERROR,
                                            "Parsed JSON payload contained no valid NAV quote",
                                            http.httpCode,
                                            diagnosticStatus = MutualFundSyncStatus.NAV_NOT_FOUND
                                        )
                                    )
                                }
                            }
                            is ProviderFetchResult.Failure -> {
                                lastCand = EndpointCandidateResult(
                                    endpointLabel = label,
                                    providerOrigin = defaultOrigin ?: capabilities.providerId,
                                    sanitizedTarget = sanitizedUrl,
                                    httpCode = http.httpCode,
                                    result = parsed.copy(httpCode = parsed.httpCode ?: http.httpCode)
                                )
                            }
                        }
                    }
                    is ProviderFetchResult.Failure -> {
                        lastCand = EndpointCandidateResult(
                            endpointLabel = label,
                            providerOrigin = defaultOrigin ?: capabilities.providerId,
                            sanitizedTarget = sanitizedUrl,
                            httpCode = textRes.httpCode ?: http.httpCode,
                            result = textRes
                        )
                    }
                }
            }
            if (lastCand != null) {
                candidates.add(lastCand)
            }
        }

        suspend fun probeCsvEndpoint(
            label: String,
            urlsInFallbackOrder: List<String>,
            defaultOrigin: String?,
            isUnverified: Boolean = false
        ) {
            var lastCand: EndpointCandidateResult? = null
            for (url in urlsInFallbackOrder) {
                val http = executeHttpTextGet(url, treat404AsNotFound = true)
                val sanitizedUrl = DiagnosticSanitizer.sanitizeTargetUrl(url)
                when (val textRes = http.result) {
                    is ProviderFetchResult.Success -> {
                        when (val parsed = MutualFundNavParser.parsePerFundNavCsvStrict(
                            csvText = textRes.value,
                            entry = entry,
                            source = SnapshotSource.COMMUNITY_FEED,
                            providerId = capabilities.providerId,
                            defaultProviderSource = defaultOrigin
                        )) {
                            is ProviderFetchResult.Success -> {
                                val enriched = enrichQuote(parsed.value, defaultOrigin)
                                val origin = enriched.providerSource ?: defaultOrigin ?: capabilities.providerId
                                candidates.add(
                                    EndpointCandidateResult(
                                        endpointLabel = label,
                                        providerOrigin = origin,
                                        sanitizedTarget = sanitizedUrl,
                                        httpCode = http.httpCode ?: 200,
                                        result = ProviderFetchResult.Success(enriched, parsed.fetchedAtMillis),
                                        isUnverified = false
                                    )
                                )
                                return
                            }
                            is ProviderFetchResult.Failure -> {
                                lastCand = EndpointCandidateResult(
                                    endpointLabel = label,
                                    providerOrigin = defaultOrigin ?: capabilities.providerId,
                                    sanitizedTarget = sanitizedUrl,
                                    httpCode = http.httpCode,
                                    result = parsed.copy(httpCode = parsed.httpCode ?: http.httpCode),
                                    isUnverified = isUnverified
                                )
                            }
                        }
                    }
                    is ProviderFetchResult.Failure -> {
                        lastCand = EndpointCandidateResult(
                            endpointLabel = label,
                            providerOrigin = defaultOrigin ?: capabilities.providerId,
                            sanitizedTarget = sanitizedUrl,
                            httpCode = textRes.httpCode ?: http.httpCode,
                            result = textRes,
                            isUnverified = isUnverified
                        )
                    }
                }
            }
            if (lastCand != null) {
                candidates.add(lastCand)
            }
        }

        // Verified Slug endpoints (`/api/funds/{id}.json` + `/csv/nav/{id}.csv`, with legacy `/api/funds/{id}/nav.csv` secondary fallback)
        if (slugId != null) {
            probeJsonEndpoint(
                label = "Reksadana ID API JSON ($slugId)",
                urlsInFallbackOrder = listOf("$primaryHost/api/funds/$slugId.json"),
                defaultOrigin = null
            )
            probeCsvEndpoint(
                label = "Reksadana ID NAV CSV ($slugId)",
                urlsInFallbackOrder = listOf(
                    "$primaryHost/csv/nav/$slugId.csv",
                    "$primaryHost/api/funds/$slugId/nav.csv"
                ),
                defaultOrigin = null
            )
        }

        // Bibit per-fund JSON & NAV CSV (raw GitHub primary, jsDelivr CDN fallback)
        for (bId in bibitIds) {
            probeJsonEndpoint(
                label = "Bibit Fund JSON ($bId)",
                urlsInFallbackOrder = rawRepoBases.map { base -> "$base/data/bibit/funds/$bId.json" },
                defaultOrigin = "bibit"
            )
            probeCsvEndpoint(
                label = "Bibit NAV CSV ($bId)",
                urlsInFallbackOrder = rawRepoBases.map { base -> "$base/data/bibit/nav/$bId.csv" },
                defaultOrigin = "bibit"
            )
        }

        // Bareksa NAV CSV
        for (brId in bareksaIds) {
            probeCsvEndpoint(
                label = "Bareksa NAV CSV ($brId)",
                urlsInFallbackOrder = rawRepoBases.map { base -> "$base/data/bareksa/nav/$brId.csv" },
                defaultOrigin = "bareksa"
            )
        }

        // Kontan NAV CSV
        for (kId in kontanIds) {
            probeCsvEndpoint(
                label = "Kontan NAV CSV ($kId)",
                urlsInFallbackOrder = rawRepoBases.map { base -> "$base/data/kontan/nav/$kId.csv" },
                defaultOrigin = "kontan"
            )
        }

        // Makmur NAV CSV (probed only when fund explicitly maps a makmurId; treated as unverified if unavailable)
        for (mId in makmurIds) {
            probeCsvEndpoint(
                label = "Makmur NAV CSV ($mId)",
                urlsInFallbackOrder = rawRepoBases.map { base -> "$base/data/makmur/nav/$mId.csv" },
                defaultOrigin = "makmur",
                isUnverified = true
            )
        }

        // Fallback to live directory summary quote only when no direct per-fund endpoint yielded a quote
        val hasDirectQuote = candidates.any { it.result is ProviderFetchResult.Success }
        if (!hasDirectQuote && entry.isLiveQuote && entry.latestNav != null && entry.latestNav > 0.0 && entry.valuationDateMillis > 0L) {
            val origin = MutualFundNavParser.normalizeFeedSourceIdentity(
                embeddedSource = entry.providerSource,
                endpointOrigin = null,
                snapshotSource = SnapshotSource.COMMUNITY_FEED,
                adapterProviderId = capabilities.providerId
            ) ?: capabilities.providerId
            candidates.add(
                EndpointCandidateResult(
                    endpointLabel = "Directory Live Summary (${entry.externalId ?: entry.bibitId ?: entry.name})",
                    providerOrigin = origin,
                    sanitizedTarget = DiagnosticSanitizer.sanitizeTargetUrl("$primaryHost/api/funds.json"),
                    httpCode = 200,
                    result = ProviderFetchResult.Success(
                        MutualFundNavQuote(
                            productCode = entry.productCode,
                            isinCode = entry.isinCode,
                            externalId = entry.externalId,
                            productName = entry.name,
                            managerName = entry.manager,
                            nav = entry.latestNav,
                            valuationDateMillis = entry.valuationDateMillis,
                            source = SnapshotSource.COMMUNITY_FEED,
                            bibitId = entry.bibitId,
                            bareksaId = entry.bareksaId,
                            makmurId = entry.makmurId,
                            kontanId = entry.kontanId,
                            ojkCode = entry.ojkCode,
                            fundType = entry.fundType,
                            isSharia = entry.isSharia,
                            providerId = capabilities.providerId,
                            ojkName = entry.ojkName,
                            currency = entry.currency,
                            providerSource = origin
                        )
                    )
                )
            )
        }

        candidates
    }

    override suspend fun fetchFundQuote(
        holding: MutualFundHoldingEntity,
        directoryEntry: MutualFundDirectoryEntry?
    ): ProviderFetchResult<MutualFundNavQuote> = withContext(Dispatchers.IO) {
        val candidates = fetchCandidateQuotes(holding, directoryEntry)
        val successes = candidates.mapNotNull { cand ->
            (cand.result as? ProviderFetchResult.Success)?.value?.let { quote -> cand to quote }
        }
        if (successes.isNotEmpty()) {
            val maxDay = successes.maxOf { (_, q) -> MutualFundNavParser.normalizeDayMillis(q.valuationDateMillis) }
            val onMaxDay = successes.filter { (_, q) -> MutualFundNavParser.normalizeDayMillis(q.valuationDateMillis) == maxDay }
            val topRank = onMaxDay.maxOf { (_, q) -> NavResolutionPolicy.classifyTier(q.source, q.providerSource).rank }
            val topTier = onMaxDay.filter { (_, q) -> NavResolutionPolicy.classifyTier(q.source, q.providerSource).rank == topRank }
            if (!NavResolutionPolicy.areAllValuesConsistent(topTier.map { it.second.nav })) {
                return@withContext ProviderFetchResult.Failure(
                    MutualFundSyncStatus.SOURCE_CONFLICT,
                    "Same-date NAV divergence (>0.05%) across Reksadana ID endpoints"
                )
            }
            val winner = topTier.sortedWith(
                compareBy<Pair<EndpointCandidateResult, MutualFundNavQuote>>(
                    { it.first.providerOrigin },
                    { it.first.endpointLabel },
                    { -it.second.nav }
                )
            ).first()
            return@withContext ProviderFetchResult.Success(winner.second)
        }

        val failures = candidates.mapNotNull { it.result as? ProviderFetchResult.Failure }
        prioritizeLocalFailure(failures) ?: ProviderFetchResult.Failure(
            status = MutualFundSyncStatus.FUND_NOT_FOUND,
            message = "Fund ${holding.fundName} not found in Reksadana ID endpoints",
            diagnosticStatus = MutualFundSyncStatus.NAV_NOT_FOUND
        )
    }

    private fun prioritizeLocalFailure(failures: List<ProviderFetchResult.Failure>): ProviderFetchResult.Failure? {
        if (failures.isEmpty()) return null
        val order = listOf(
            MutualFundSyncStatus.SOURCE_CONFLICT,
            MutualFundSyncStatus.PARSE_ERROR,
            MutualFundSyncStatus.PROVIDER_ERROR,
            MutualFundSyncStatus.NETWORK_ERROR,
            MutualFundSyncStatus.FUND_NOT_FOUND
        )
        for (status in order) {
            failures.firstOrNull { it.status == status }?.let { return it }
        }
        return failures.first()
    }

    private fun executeHttpTextGet(
        url: String,
        treat404AsNotFound: Boolean = false
    ): HttpTextResponse {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "VELORA-Android/2.0.3")
                .build()
            client.newCall(request).execute().use { response ->
                val code = response.code
                when {
                    response.isSuccessful -> {
                        val body = response.body?.string().orEmpty()
                        if (body.isBlank()) {
                            HttpTextResponse(
                                httpCode = code,
                                result = ProviderFetchResult.Failure(
                                    MutualFundSyncStatus.PARSE_ERROR,
                                    "Empty response from ${DiagnosticSanitizer.sanitizeTargetUrl(url)}",
                                    code,
                                    diagnosticStatus = MutualFundSyncStatus.RESPONSE_PARSE_ERROR
                                )
                            )
                        } else {
                            HttpTextResponse(code, ProviderFetchResult.Success(body))
                        }
                    }
                    code == 404 && treat404AsNotFound -> {
                        HttpTextResponse(
                            httpCode = 404,
                            result = ProviderFetchResult.Failure(
                                MutualFundSyncStatus.FUND_NOT_FOUND,
                                "Fund endpoint HTTP 404",
                                404,
                                diagnosticStatus = MutualFundSyncStatus.NAV_NOT_FOUND
                            )
                        )
                    }
                    else -> {
                        HttpTextResponse(
                            httpCode = code,
                            result = ProviderFetchResult.Failure(
                                MutualFundSyncStatus.PROVIDER_ERROR,
                                "Provider HTTP $code",
                                code,
                                diagnosticStatus = MutualFundSyncStatus.HTTP_ERROR
                            )
                        )
                    }
                }
            }
        } catch (e: IOException) {
            HttpTextResponse(
                httpCode = null,
                result = ProviderFetchResult.Failure(
                    MutualFundSyncStatus.NETWORK_ERROR,
                    "Network error: ${DiagnosticSanitizer.sanitizeFreeText(e.message.orEmpty())}"
                )
            )
        } catch (e: Exception) {
            HttpTextResponse(
                httpCode = null,
                result = ProviderFetchResult.Failure(
                    MutualFundSyncStatus.PROVIDER_ERROR,
                    "Unexpected provider error: ${DiagnosticSanitizer.sanitizeFreeText(e.message.orEmpty())}"
                )
            )
        }
    }

    private fun executeTextGet(
        url: String,
        treat404AsNotFound: Boolean = false
    ): ProviderFetchResult<String> = executeHttpTextGet(url, treat404AsNotFound).result
}

class CustomUrlProviderAdapter(
    private val client: OkHttpClient,
    private val endpointUrl: String
) : MutualFundNavProviderAdapter {

    override val capabilities: ProviderCapabilities = ProviderCapabilities(
        providerId = "custom_url",
        displayName = "Custom Feed URL",
        snapshotSource = SnapshotSource.CUSTOM_URL,
        supportsDirectory = true,
        supportsBulkQuotes = true,
        supportsPerFundQuote = false
    )

    private var cachedHttpCode: Int? = null
    private var cachedResult: ProviderFetchResult<Pair<List<MutualFundNavQuote>, List<MutualFundDirectoryEntry>>>? = null

    override fun supportsFund(
        holding: MutualFundHoldingEntity,
        directoryEntry: MutualFundDirectoryEntry?
    ): Boolean = endpointUrl.trim().let { it.startsWith("https://") || it.startsWith("http://") }

    private suspend fun fetchCombined(): ProviderFetchResult<Pair<List<MutualFundNavQuote>, List<MutualFundDirectoryEntry>>> =
        withContext(Dispatchers.IO) {
            cachedResult?.let { return@withContext it }
            val cleanUrl = endpointUrl.trim()
            if (cleanUrl.isEmpty() || (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://"))) {
                return@withContext ProviderFetchResult.Failure(MutualFundSyncStatus.FUND_NOT_SUPPORTED, "Custom URL not configured")
            }
            val result = try {
                val request = Request.Builder()
                    .url(cleanUrl)
                    .header("User-Agent", "VELORA-Android/2.0.3")
                    .build()
                client.newCall(request).execute().use { response ->
                    cachedHttpCode = response.code
                    if (!response.isSuccessful) {
                        ProviderFetchResult.Failure(
                            MutualFundSyncStatus.PROVIDER_ERROR,
                            "Custom URL HTTP ${response.code}",
                            response.code,
                            diagnosticStatus = MutualFundSyncStatus.HTTP_ERROR
                        )
                    } else {
                        val body = response.body?.string().orEmpty().removePrefix("\uFEFF").trim()
                        if (body.isBlank()) {
                            ProviderFetchResult.Failure(
                                MutualFundSyncStatus.PARSE_ERROR,
                                "Custom URL returned empty body",
                                response.code,
                                diagnosticStatus = MutualFundSyncStatus.RESPONSE_PARSE_ERROR
                            )
                        } else if (body.startsWith("{") || body.startsWith("[")) {
                            MutualFundNavParser.parseFeedJsonStrict(body, SnapshotSource.CUSTOM_URL, capabilities.providerId)
                        } else {
                            val lower = body.lowercase(Locale.ROOT)
                            if (lower.startsWith("<!doctype") || lower.startsWith("<html")) {
                                ProviderFetchResult.Failure(
                                    MutualFundSyncStatus.PARSE_ERROR,
                                    "Custom URL returned HTML instead of JSON/CSV",
                                    response.code,
                                    diagnosticStatus = MutualFundSyncStatus.RESPONSE_PARSE_ERROR
                                )
                            } else {
                                val csvQuotes = MutualFundNavParser.parseCsvFeed(body, SnapshotSource.CUSTOM_URL)
                                if (csvQuotes.isEmpty()) {
                                    ProviderFetchResult.Failure(
                                        MutualFundSyncStatus.PARSE_ERROR,
                                        "No valid NAV rows parsed from custom CSV URL",
                                        response.code,
                                        diagnosticStatus = MutualFundSyncStatus.RESPONSE_PARSE_ERROR
                                    )
                                } else {
                                    val dir = csvQuotes.map {
                                        MutualFundDirectoryEntry(
                                            productCode = it.productCode,
                                            isinCode = it.isinCode,
                                            externalId = it.externalId,
                                            name = it.productName.ifBlank { it.productCode ?: it.externalId ?: it.isinCode.orEmpty() },
                                            manager = it.managerName,
                                            latestNav = it.nav,
                                            valuationDateMillis = it.valuationDateMillis,
                                            fundType = it.fundType,
                                            isSharia = it.isSharia,
                                            currency = it.currency,
                                            supportedProviderIds = listOf(capabilities.providerId),
                                            ojkName = it.ojkName,
                                            providerSource = "custom_url"
                                        )
                                    }
                                    ProviderFetchResult.Success(csvQuotes to dir)
                                }
                            }
                        }
                    }
                }
            } catch (e: IOException) {
                ProviderFetchResult.Failure(MutualFundSyncStatus.NETWORK_ERROR, "Network error at custom feed: ${DiagnosticSanitizer.sanitizeFreeText(e.message.orEmpty())}")
            } catch (e: Exception) {
                ProviderFetchResult.Failure(MutualFundSyncStatus.PROVIDER_ERROR, "Custom feed error: ${DiagnosticSanitizer.sanitizeFreeText(e.message.orEmpty())}")
            }
            cachedResult = result
            result
        }

    override suspend fun fetchDirectory(): ProviderFetchResult<List<MutualFundDirectoryEntry>> {
        return when (val combined = fetchCombined()) {
            is ProviderFetchResult.Success -> ProviderFetchResult.Success(combined.value.second, combined.fetchedAtMillis)
            is ProviderFetchResult.Failure -> combined
        }
    }

    override suspend fun fetchBulkQuotes(): ProviderFetchResult<List<MutualFundNavQuote>> {
        return when (val combined = fetchCombined()) {
            is ProviderFetchResult.Success -> ProviderFetchResult.Success(combined.value.first, combined.fetchedAtMillis)
            is ProviderFetchResult.Failure -> combined
        }
    }

    override suspend fun fetchFundQuote(
        holding: MutualFundHoldingEntity,
        directoryEntry: MutualFundDirectoryEntry?
    ): ProviderFetchResult<MutualFundNavQuote> {
        return when (val bulk = fetchBulkQuotes()) {
            is ProviderFetchResult.Failure -> bulk
            is ProviderFetchResult.Success -> {
                val matched = MutualFundMatcher.matchQuoteForHolding(holding, bulk.value)
                if (matched != null) ProviderFetchResult.Success(matched.copy(providerSource = "custom_url"))
                else ProviderFetchResult.Failure(MutualFundSyncStatus.FUND_NOT_FOUND, "Fund not found in custom feed")
            }
        }
    }

    override suspend fun fetchCandidateQuotes(
        holding: MutualFundHoldingEntity,
        directoryEntry: MutualFundDirectoryEntry?
    ): List<EndpointCandidateResult> {
        val single = fetchFundQuote(holding, directoryEntry)
        val sanitized = DiagnosticSanitizer.sanitizeTargetUrl(endpointUrl)
        val http = (single as? ProviderFetchResult.Failure)?.httpCode ?: cachedHttpCode
        return listOf(
            EndpointCandidateResult(
                endpointLabel = "Custom URL Feed",
                providerOrigin = "custom_url",
                sanitizedTarget = sanitized,
                httpCode = http,
                result = single
            )
        )
    }
}

class MutualFundProviderRegistry(
    private val adapters: List<MutualFundNavProviderAdapter>
) {
    suspend fun fetchMergedDirectory(): ProviderFetchResult<List<MutualFundDirectoryEntry>> {
        val merged = linkedMapOf<String, MutualFundDirectoryEntry>()
        var lastFailure: ProviderFetchResult.Failure? = null

        for (adapter in adapters) {
            if (!adapter.capabilities.supportsDirectory) continue
            when (val res = adapter.fetchDirectory()) {
                is ProviderFetchResult.Success -> {
                    res.value.forEach { entry ->
                        val dedupKey = (entry.isinCode ?: entry.externalId ?: entry.productCode ?: entry.name).lowercase(Locale.ROOT)
                        val existing = merged[dedupKey]
                        merged[dedupKey] = if (existing != null) {
                            existing.copy(
                                productCode = existing.productCode ?: entry.productCode,
                                isinCode = existing.isinCode ?: entry.isinCode,
                                externalId = existing.externalId ?: entry.externalId,
                                bibitId = existing.bibitId ?: entry.bibitId,
                                bareksaId = existing.bareksaId ?: entry.bareksaId,
                                makmurId = existing.makmurId ?: entry.makmurId,
                                kontanId = existing.kontanId ?: entry.kontanId,
                                ojkCode = existing.ojkCode ?: entry.ojkCode,
                                ojkName = existing.ojkName ?: entry.ojkName,
                                currency = existing.currency.ifBlank { entry.currency },
                                latestNav = existing.latestNav ?: entry.latestNav,
                                valuationDateMillis = maxOf(existing.valuationDateMillis, entry.valuationDateMillis),
                                supportedProviderIds = (existing.supportedProviderIds + entry.supportedProviderIds).distinct()
                            )
                        } else entry
                    }
                }
                is ProviderFetchResult.Failure -> lastFailure = res
            }
        }

        return if (merged.isNotEmpty()) {
            ProviderFetchResult.Success(merged.values.sortedBy { it.name })
        } else {
            lastFailure ?: ProviderFetchResult.Failure(MutualFundSyncStatus.FUND_NOT_FOUND, "No directory entries retrieved")
        }
    }

    suspend fun fetchBulkQuotesByProvider(): Map<String, ProviderFetchResult<List<MutualFundNavQuote>>> {
        val map = linkedMapOf<String, ProviderFetchResult<List<MutualFundNavQuote>>>()
        for (adapter in adapters) {
            if (adapter.capabilities.supportsBulkQuotes) {
                map[adapter.capabilities.providerId] = adapter.fetchBulkQuotes()
            }
        }
        return map
    }

    suspend fun syncFund(
        holding: MutualFundHoldingEntity,
        directory: List<MutualFundDirectoryEntry>,
        bulkQuotesByProvider: Map<String, ProviderFetchResult<List<MutualFundNavQuote>>> = emptyMap(),
        nowMillis: Long = System.currentTimeMillis(),
        staleThresholdDays: Int = 10
    ): MutualFundSyncOutcome {
        val idValidation = MutualFundMatcher.validateIdentifiers(holding)
        if (!idValidation.isValid) {
            val diag = if (
                holding.isinCode.isNullOrBlank() &&
                holding.externalProviderId.isNullOrBlank() &&
                holding.productCode.isNullOrBlank()
            ) {
                MutualFundSyncStatus.PRODUCT_NOT_MAPPED
            } else {
                MutualFundSyncStatus.PROVIDER_ID_MISSING
            }
            return MutualFundSyncOutcome(
                status = MutualFundSyncStatus.INVALID_MAPPING,
                message = idValidation.reason ?: "Invalid or missing mutual fund mapping",
                diagnosticStatus = diag
            )
        }

        val sanitizedHoldingCode = MutualFundNavParser.sanitizeProductCodeCandidate(
            holding.productCode,
            holding.fundName,
            holding.externalProviderId
        )
        val dirEntry = MutualFundMatcher.matchDirectoryEntryForHolding(holding, directory)
        val effectiveHolding = if (dirEntry != null) {
            holding.copy(
                productCode = sanitizedHoldingCode ?: dirEntry.productCode,
                isinCode = holding.isinCode?.takeIf { it.isNotBlank() } ?: dirEntry.isinCode,
                externalProviderId = holding.externalProviderId?.takeIf { it.isNotBlank() }
                    ?: dirEntry.encodedExternalProviderId()
                    ?: dirEntry.resolvedExternalId(),
                currency = holding.currency.ifBlank { dirEntry.currency },
                ojkName = holding.ojkName ?: dirEntry.ojkName
            )
        } else {
            holding.copy(productCode = sanitizedHoldingCode)
        }

        // Provider coverage verification BEFORE attempting sync
        val supportingAdapters = adapters.filter { adapter ->
            adapter.supportsFund(effectiveHolding, dirEntry) &&
                (dirEntry == null ||
                    dirEntry.supportedProviderIds.isEmpty() ||
                    adapter.capabilities.snapshotSource == SnapshotSource.CUSTOM_URL ||
                    adapter.capabilities.providerId in dirEntry.supportedProviderIds)
        }
        if (supportingAdapters.isEmpty()) {
            val diag = if (effectiveHolding.externalProviderId.isNullOrBlank() &&
                effectiveHolding.isinCode.isNullOrBlank() &&
                dirEntry == null
            ) {
                MutualFundSyncStatus.PROVIDER_ID_MISSING
            } else {
                MutualFundSyncStatus.FUND_NOT_SUPPORTED
            }
            return MutualFundSyncOutcome(
                status = MutualFundSyncStatus.FUND_NOT_SUPPORTED,
                matchedDirectoryEntry = dirEntry,
                message = "No active provider covers ${holding.fundName} (${holding.fundType.name})",
                diagnosticStatus = diag
            )
        }

        data class CollectedCandidate(
            val adapter: MutualFundNavProviderAdapter,
            val endpoint: EndpointCandidateResult
        )

        val collected = mutableListOf<CollectedCandidate>()
        for (adapter in supportingAdapters) {
            val bulkRes = bulkQuotesByProvider[adapter.capabilities.providerId]
            if (bulkRes is ProviderFetchResult.Success) {
                val bulkMatch = MutualFundMatcher.matchQuoteForHolding(effectiveHolding, bulkRes.value)
                if (bulkMatch != null) {
                    val bulkOrigin = NavResolutionPolicy.normalizeProviderSource(bulkMatch.source, bulkMatch.providerSource)
                        ?: adapter.capabilities.providerId
                    collected.add(
                        CollectedCandidate(
                            adapter = adapter,
                            endpoint = EndpointCandidateResult(
                                endpointLabel = "${adapter.capabilities.displayName} Bulk Feed",
                                providerOrigin = bulkOrigin,
                                sanitizedTarget = DiagnosticSanitizer.sanitizeTargetUrl(adapter.capabilities.providerId),
                                httpCode = 200,
                                result = ProviderFetchResult.Success(bulkMatch, bulkRes.fetchedAtMillis)
                            )
                        )
                    )
                } else if (!adapter.capabilities.supportsPerFundQuote) {
                    collected.add(
                        CollectedCandidate(
                            adapter = adapter,
                            endpoint = EndpointCandidateResult(
                                endpointLabel = "${adapter.capabilities.displayName} Bulk Feed",
                                providerOrigin = adapter.capabilities.providerId,
                                sanitizedTarget = DiagnosticSanitizer.sanitizeTargetUrl(adapter.capabilities.providerId),
                                httpCode = null,
                                result = ProviderFetchResult.Failure(
                                    MutualFundSyncStatus.FUND_NOT_FOUND,
                                    "Identifier not found in ${adapter.capabilities.displayName}",
                                    diagnosticStatus = MutualFundSyncStatus.NAV_NOT_FOUND
                                )
                            )
                        )
                    )
                }
            } else if (bulkRes is ProviderFetchResult.Failure && !adapter.capabilities.supportsPerFundQuote) {
                collected.add(
                    CollectedCandidate(
                        adapter = adapter,
                        endpoint = EndpointCandidateResult(
                            endpointLabel = "${adapter.capabilities.displayName} Bulk Feed",
                            providerOrigin = adapter.capabilities.providerId,
                            sanitizedTarget = DiagnosticSanitizer.sanitizeTargetUrl(adapter.capabilities.providerId),
                            httpCode = bulkRes.httpCode,
                            result = bulkRes
                        )
                    )
                )
            }

            if (adapter.capabilities.supportsPerFundQuote) {
                val perFundCandidates = adapter.fetchCandidateQuotes(effectiveHolding, dirEntry)
                perFundCandidates.forEach { endpointCand ->
                    collected.add(CollectedCandidate(adapter, endpointCand))
                }
            }
        }

        data class ValidApplyCandidate(
            val index: Int,
            val adapterProviderId: String,
            val adapterDisplayName: String,
            val endpoint: EndpointCandidateResult,
            val quote: MutualFundNavQuote,
            val decision: NavResolutionDecision.Apply,
            val tier: NavSourceTier,
            val origin: String
        )

        val attemptDiagnostics = MutableList<ProviderAttemptDiagnostic?>(collected.size) { null }
        val applyPool = mutableListOf<ValidApplyCandidate>()
        val rejectedPool = mutableListOf<RejectedCandidate>()

        collected.forEachIndexed { idx, (adapter, endpoint) ->
            when (val res = endpoint.result) {
                is ProviderFetchResult.Failure -> {
                    val diagDecision = when {
                        endpoint.isUnverified -> ProviderAttemptDecision.UNVERIFIED
                        res.status == MutualFundSyncStatus.SOURCE_CONFLICT -> ProviderAttemptDecision.REJECTED_CONFLICT
                        res.status in setOf(MutualFundSyncStatus.PARSE_ERROR, MutualFundSyncStatus.INVALID_MAPPING) ->
                            ProviderAttemptDecision.REJECTED_INVALID
                        else -> ProviderAttemptDecision.UNAVAILABLE
                    }
                    attemptDiagnostics[idx] = ProviderAttemptDiagnostic(
                        endpointLabel = endpoint.endpointLabel,
                        providerOrigin = endpoint.providerOrigin,
                        sanitizedTarget = endpoint.sanitizedTarget,
                        httpCode = res.httpCode ?: endpoint.httpCode,
                        candidateNav = null,
                        candidateValuationDateMillis = null,
                        decision = diagDecision,
                        reason = res.message
                    )
                    rejectedPool.add(
                        RejectedCandidate(
                            status = res.status,
                            diagnosticStatus = res.diagnosticStatus ?: res.status,
                            message = res.message,
                            httpCode = res.httpCode ?: endpoint.httpCode,
                            providerId = adapter.capabilities.providerId,
                            origin = endpoint.providerOrigin,
                            endpointLabel = endpoint.endpointLabel
                        )
                    )
                }

                is ProviderFetchResult.Success -> {
                    val quote = res.value
                    val resolvedOrigin = NavResolutionPolicy.normalizeProviderSource(
                        quote.source,
                        quote.providerSource ?: endpoint.providerOrigin
                    ) ?: endpoint.providerOrigin

                    if (!quote.nav.isFinite() || quote.nav <= 0.0) {
                        val msg = "Retrieved NAV must be > 0"
                        attemptDiagnostics[idx] = ProviderAttemptDiagnostic(
                            endpointLabel = endpoint.endpointLabel,
                            providerOrigin = resolvedOrigin,
                            sanitizedTarget = endpoint.sanitizedTarget,
                            httpCode = endpoint.httpCode,
                            candidateNav = quote.nav.takeIf { it.isFinite() },
                            candidateValuationDateMillis = quote.valuationDateMillis.takeIf { it > 0L },
                            decision = ProviderAttemptDecision.REJECTED_INVALID,
                            reason = msg
                        )
                        rejectedPool.add(
                            RejectedCandidate(
                                status = MutualFundSyncStatus.PARSE_ERROR,
                                diagnosticStatus = MutualFundSyncStatus.INVALID_NAV,
                                message = msg,
                                httpCode = endpoint.httpCode,
                                providerId = adapter.capabilities.providerId,
                                origin = resolvedOrigin,
                                endpointLabel = endpoint.endpointLabel,
                                quote = quote
                            )
                        )
                        return@forEachIndexed
                    }

                    if (!MutualFundMatcher.isSupportingCompatible(holding, quote.productName, quote.managerName)) {
                        val msg = "Identifier matched ${quote.productName} which conflicts with ${holding.fundName}"
                        attemptDiagnostics[idx] = ProviderAttemptDiagnostic(
                            endpointLabel = endpoint.endpointLabel,
                            providerOrigin = resolvedOrigin,
                            sanitizedTarget = endpoint.sanitizedTarget,
                            httpCode = endpoint.httpCode,
                            candidateNav = quote.nav,
                            candidateValuationDateMillis = quote.valuationDateMillis.takeIf { it > 0L },
                            decision = ProviderAttemptDecision.REJECTED_INVALID,
                            reason = msg
                        )
                        rejectedPool.add(
                            RejectedCandidate(
                                status = MutualFundSyncStatus.INVALID_MAPPING,
                                diagnosticStatus = MutualFundSyncStatus.INVALID_MAPPING,
                                message = msg,
                                httpCode = endpoint.httpCode,
                                providerId = adapter.capabilities.providerId,
                                origin = resolvedOrigin,
                                endpointLabel = endpoint.endpointLabel,
                                quote = quote
                            )
                        )
                        return@forEachIndexed
                    }

                    when (val decision = NavResolutionPolicy.resolveForHolding(
                        existingHolding = holding,
                        incomingNav = quote.nav,
                        incomingValuationDateMillis = quote.valuationDateMillis,
                        incomingSource = quote.source,
                        incomingProviderSource = quote.providerSource ?: endpoint.providerOrigin,
                        nowMillis = nowMillis,
                        staleThresholdDays = staleThresholdDays
                    )) {
                        is NavResolutionDecision.Apply -> {
                            val tier = NavResolutionPolicy.classifyTier(quote.source, decision.resolvedProviderSource)
                            applyPool.add(
                                ValidApplyCandidate(
                                    index = idx,
                                    adapterProviderId = adapter.capabilities.providerId,
                                    adapterDisplayName = adapter.capabilities.displayName,
                                    endpoint = endpoint,
                                    quote = quote,
                                    decision = decision,
                                    tier = tier,
                                    origin = decision.resolvedProviderSource ?: resolvedOrigin
                                )
                            )
                        }
                        is NavResolutionDecision.Reject -> {
                            val normalizedDay = MutualFundNavParser.normalizeDayMillis(quote.valuationDateMillis)
                                .takeIf { quote.valuationDateMillis > 0L }
                            val diagDecision = when (decision.status) {
                                MutualFundSyncStatus.STALE_DATA -> ProviderAttemptDecision.REJECTED_STALE
                                MutualFundSyncStatus.SOURCE_CONFLICT -> ProviderAttemptDecision.REJECTED_CONFLICT
                                else -> ProviderAttemptDecision.REJECTED_INVALID
                            }
                            val diagStatus = if (decision.status == MutualFundSyncStatus.PARSE_ERROR) {
                                MutualFundSyncStatus.INVALID_NAV
                            } else {
                                decision.status
                            }
                            attemptDiagnostics[idx] = ProviderAttemptDiagnostic(
                                endpointLabel = endpoint.endpointLabel,
                                providerOrigin = resolvedOrigin,
                                sanitizedTarget = endpoint.sanitizedTarget,
                                httpCode = endpoint.httpCode,
                                candidateNav = quote.nav,
                                candidateValuationDateMillis = normalizedDay,
                                decision = diagDecision,
                                reason = decision.message
                            )
                            rejectedPool.add(
                                RejectedCandidate(
                                    status = decision.status,
                                    diagnosticStatus = diagStatus,
                                    message = decision.message,
                                    httpCode = endpoint.httpCode,
                                    providerId = adapter.capabilities.providerId,
                                    origin = resolvedOrigin,
                                    endpointLabel = endpoint.endpointLabel,
                                    quote = quote
                                )
                            )
                        }
                    }
                }
            }
        }

        if (applyPool.isNotEmpty()) {
            val maxDay = applyPool.maxOf { it.decision.normalizedValuationDayMillis }
            val onMaxDay = applyPool.filter { it.decision.normalizedValuationDayMillis == maxDay }
            val topRank = onMaxDay.maxOf { it.tier.rank }
            val topTier = onMaxDay.filter { it.tier.rank == topRank }

            // Mark non-maxDay candidates and lower-priority tiers on maxDay as SKIPPED_OUTRANKED
            applyPool.forEach { cand ->
                if (cand.decision.normalizedValuationDayMillis < maxDay) {
                    attemptDiagnostics[cand.index] = ProviderAttemptDiagnostic(
                        endpointLabel = cand.endpoint.endpointLabel,
                        providerOrigin = cand.origin,
                        sanitizedTarget = cand.endpoint.sanitizedTarget,
                        httpCode = cand.endpoint.httpCode,
                        candidateNav = cand.quote.nav,
                        candidateValuationDateMillis = cand.decision.normalizedValuationDayMillis,
                        decision = ProviderAttemptDecision.SKIPPED_OUTRANKED,
                        reason = "Newer valuation date selected from verified sources"
                    )
                } else if (cand.tier.rank < topRank) {
                    attemptDiagnostics[cand.index] = ProviderAttemptDiagnostic(
                        endpointLabel = cand.endpoint.endpointLabel,
                        providerOrigin = cand.origin,
                        sanitizedTarget = cand.endpoint.sanitizedTarget,
                        httpCode = cand.endpoint.httpCode,
                        candidateNav = cand.quote.nav,
                        candidateValuationDateMillis = cand.decision.normalizedValuationDayMillis,
                        decision = ProviderAttemptDecision.SKIPPED_OUTRANKED,
                        reason = "Outranked on same date by higher-priority source tier"
                    )
                }
            }

            // Order-independent same-date >0.05% divergence conflict protection across topTier
            if (!NavResolutionPolicy.areAllValuesConsistent(topTier.map { it.quote.nav })) {
                val conflictMsg = "Conflicting same-date NAV observations (>0.05%) across verified sources; stored NAV preserved"
                topTier.forEach { cand ->
                    attemptDiagnostics[cand.index] = ProviderAttemptDiagnostic(
                        endpointLabel = cand.endpoint.endpointLabel,
                        providerOrigin = cand.origin,
                        sanitizedTarget = cand.endpoint.sanitizedTarget,
                        httpCode = cand.endpoint.httpCode,
                        candidateNav = cand.quote.nav,
                        candidateValuationDateMillis = cand.decision.normalizedValuationDayMillis,
                        decision = ProviderAttemptDecision.REJECTED_CONFLICT,
                        reason = conflictMsg
                    )
                }
                return MutualFundSyncOutcome(
                    status = MutualFundSyncStatus.SOURCE_CONFLICT,
                    quote = null,
                    matchedDirectoryEntry = dirEntry,
                    providerId = null,
                    message = conflictMsg,
                    diagnosticStatus = MutualFundSyncStatus.SOURCE_CONFLICT,
                    attempts = attemptDiagnostics.filterNotNull()
                )
            }

            // Deterministic tie-break order independent of adapter/endpoint execution order
            val winner = topTier.sortedWith(
                compareBy<ValidApplyCandidate>(
                    { it.origin },
                    { it.adapterProviderId },
                    { it.endpoint.endpointLabel },
                    { -it.quote.nav }
                )
            ).first()

            topTier.forEach { cand ->
                attemptDiagnostics[cand.index] = ProviderAttemptDiagnostic(
                    endpointLabel = cand.endpoint.endpointLabel,
                    providerOrigin = cand.origin,
                    sanitizedTarget = cand.endpoint.sanitizedTarget,
                    httpCode = cand.endpoint.httpCode,
                    candidateNav = cand.quote.nav,
                    candidateValuationDateMillis = cand.decision.normalizedValuationDayMillis,
                    decision = if (cand.index == winner.index) {
                        ProviderAttemptDecision.APPLIED
                    } else {
                        ProviderAttemptDecision.SKIPPED_OUTRANKED
                    },
                    reason = if (cand.index == winner.index) {
                        winner.decision.message
                    } else {
                        "Consistent with applied source (${winner.origin})"
                    }
                )
            }

            val resolvedQuote = winner.quote.copy(
                valuationDateMillis = winner.decision.normalizedValuationDayMillis,
                providerSource = winner.decision.resolvedProviderSource
            )
            val displayIdentifier = resolvedQuote.productCode ?: resolvedQuote.externalId ?: resolvedQuote.isinCode ?: holding.fundName
            return MutualFundSyncOutcome(
                status = winner.decision.finalStatus,
                quote = resolvedQuote,
                matchedDirectoryEntry = dirEntry,
                providerId = winner.adapterProviderId,
                message = if (winner.decision.finalStatus == MutualFundSyncStatus.DELAYED_NAV) {
                    winner.decision.message
                } else {
                    "Synced via ${winner.adapterDisplayName} ($displayIdentifier)"
                },
                httpCode = winner.endpoint.httpCode,
                attempts = attemptDiagnostics.filterNotNull()
            )
        }

        val chosen = prioritizeRejected(rejectedPool)
        return MutualFundSyncOutcome(
            status = chosen.status,
            quote = chosen.quote,
            matchedDirectoryEntry = dirEntry,
            providerId = chosen.providerId,
            message = chosen.message,
            diagnosticStatus = chosen.diagnosticStatus,
            httpCode = chosen.httpCode,
            attempts = attemptDiagnostics.filterNotNull()
        )
    }

    private data class RejectedCandidate(
        val status: MutualFundSyncStatus,
        val diagnosticStatus: MutualFundSyncStatus,
        val message: String,
        val httpCode: Int?,
        val providerId: String,
        val origin: String,
        val endpointLabel: String,
        val quote: MutualFundNavQuote? = null
    )

    private fun prioritizeRejected(rejected: List<RejectedCandidate>): RejectedCandidate {
        if (rejected.isEmpty()) {
            return RejectedCandidate(
                status = MutualFundSyncStatus.FUND_NOT_FOUND,
                diagnosticStatus = MutualFundSyncStatus.NAV_NOT_FOUND,
                message = "Fund not found across providers",
                httpCode = null,
                providerId = "",
                origin = "",
                endpointLabel = ""
            )
        }
        val priorityOrder = listOf(
            MutualFundSyncStatus.SOURCE_CONFLICT,
            MutualFundSyncStatus.INVALID_MAPPING,
            MutualFundSyncStatus.STALE_DATA,
            MutualFundSyncStatus.PARSE_ERROR,
            MutualFundSyncStatus.PROVIDER_ERROR,
            MutualFundSyncStatus.NETWORK_ERROR,
            MutualFundSyncStatus.FUND_NOT_FOUND,
            MutualFundSyncStatus.FUND_NOT_SUPPORTED
        )
        val diagPriorityOrder = listOf(
            MutualFundSyncStatus.SOURCE_CONFLICT,
            MutualFundSyncStatus.INVALID_MAPPING,
            MutualFundSyncStatus.STALE_DATA,
            MutualFundSyncStatus.INVALID_NAV,
            MutualFundSyncStatus.RESPONSE_PARSE_ERROR,
            MutualFundSyncStatus.PARSE_ERROR,
            MutualFundSyncStatus.HTTP_ERROR,
            MutualFundSyncStatus.PROVIDER_ERROR,
            MutualFundSyncStatus.NETWORK_ERROR,
            MutualFundSyncStatus.NAV_NOT_FOUND,
            MutualFundSyncStatus.FUND_NOT_FOUND,
            MutualFundSyncStatus.FUND_NOT_SUPPORTED
        )
        return rejected.sortedWith(
            compareBy<RejectedCandidate>(
                { priorityOrder.indexOf(it.status).let { idx -> if (idx >= 0) idx else Int.MAX_VALUE } },
                { diagPriorityOrder.indexOf(it.diagnosticStatus).let { idx -> if (idx >= 0) idx else Int.MAX_VALUE } },
                { it.origin },
                { it.endpointLabel }
            )
        ).first()
    }
}

object MutualFundFeedClient {
    val sharedOkHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun createRegistry(
        customFeedUrl: String = "",
        client: OkHttpClient = sharedOkHttpClient,
        extraAdapters: List<MutualFundNavProviderAdapter> = emptyList()
    ): MutualFundProviderRegistry {
        val adapters = buildList {
            if (customFeedUrl.isNotBlank()) {
                add(CustomUrlProviderAdapter(client, customFeedUrl))
            }
            addAll(extraAdapters)
            add(ReksadanaIdProviderAdapter(client))
        }
        return MutualFundProviderRegistry(adapters)
    }

    suspend fun fetchMergedDirectory(
        customFeedUrl: String = "",
        client: OkHttpClient = sharedOkHttpClient
    ): List<MutualFundDirectoryEntry> {
        return when (val res = createRegistry(customFeedUrl, client).fetchMergedDirectory()) {
            is ProviderFetchResult.Success -> res.value
            is ProviderFetchResult.Failure -> emptyList()
        }
    }
}
