package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundSyncStatus
import com.example.data.model.SnapshotSource
import com.example.data.repository.VeloraRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong

data class MarketSyncSummary(
    val status: String, // "SYNCED", "PARTIAL", "OFFLINE", "NO_ASSETS", "ERROR"
    val updatedStocksCount: Int,
    val totalStocksCount: Int,
    val updatedFundsCount: Int = 0,
    val totalFundsCount: Int = 0,
    val unmappedFundsCount: Int = 0,
    val message: String,
    val timestampMillis: Long,
    val fundStatuses: Map<Long, MutualFundSyncStatus> = emptyMap(),
    val fundDiagnosticStatuses: Map<Long, MutualFundSyncStatus> = emptyMap()
)

object MarketSyncService {

    const val DIRECTORY_REFRESH_INTERVAL_MS: Long = 24L * 60L * 60L * 1000L

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    fun isDirectoryStale(updatedAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return updatedAtMillis <= 0L || (nowMillis - updatedAtMillis) >= DIRECTORY_REFRESH_INTERVAL_MS
    }

    suspend fun loadOrRefreshStockDirectory(
        context: Context,
        forceRefresh: Boolean = false,
        clientOverride: OkHttpClient = client,
        nowMillis: Long = System.currentTimeMillis()
    ): CachedStockDirectory {
        val cache = StockDirectoryCache(context)
        val cached = cache.load()
        val baselineMerged = IdxStockDirectory.deduplicate(cached.entries + IdxStockDirectory.curatedIdxBaseline)
        val shouldRefresh = forceRefresh || cached.entries.isEmpty() || isDirectoryStale(cached.updatedAtMillis, nowMillis)
        if (!shouldRefresh || !isNetworkAvailable(context)) {
            if (cached.entries.isEmpty() && baselineMerged.isNotEmpty()) {
                cache.save(baselineMerged, cached.updatedAtMillis)
            }
            return CachedStockDirectory(
                updatedAtMillis = cached.updatedAtMillis,
                entries = baselineMerged
            )
        }
        val remoteEntries = IdxStockDirectory.fetchRemoteIdxDirectory(clientOverride)
        val finalEntries = IdxStockDirectory.deduplicate(remoteEntries + baselineMerged)
        val finalTimestamp = if (remoteEntries.isNotEmpty() || forceRefresh) nowMillis else cached.updatedAtMillis
        cache.save(finalEntries, finalTimestamp)
        return CachedStockDirectory(
            updatedAtMillis = finalTimestamp,
            entries = finalEntries
        )
    }

    suspend fun loadOrRefreshFundDirectory(
        context: Context,
        customFundFeedUrl: String = "",
        forceRefresh: Boolean = false,
        clientOverride: OkHttpClient = MutualFundFeedClient.sharedOkHttpClient,
        nowMillis: Long = System.currentTimeMillis()
    ): CachedMutualFundDirectory {
        val cache = MutualFundDirectoryCache(context)
        val cached = cache.load()
        val shouldRefresh = forceRefresh || cached.entries.isEmpty() || isDirectoryStale(cached.updatedAtMillis, nowMillis)
        if (!shouldRefresh || !isNetworkAvailable(context)) {
            return cached
        }
        val registry = MutualFundFeedClient.createRegistry(customFundFeedUrl, clientOverride)
        return when (val fetched = registry.fetchMergedDirectory()) {
            is ProviderFetchResult.Success -> {
                cache.save(fetched.value, nowMillis)
                CachedMutualFundDirectory(updatedAtMillis = nowMillis, entries = fetched.value)
            }
            is ProviderFetchResult.Failure -> cached
        }
    }

    fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    fun parseYahooFinancePrice(jsonBody: String): Double? {
        return try {
            val root = JSONObject(jsonBody)
            val chart = root.optJSONObject("chart") ?: return null
            val resultArr = chart.optJSONArray("result") ?: return null
            if (resultArr.length() == 0) return null
            val firstResult = resultArr.getJSONObject(0)
            val meta = firstResult.optJSONObject("meta")
            val regularPrice = meta?.optDouble("regularMarketPrice", Double.NaN)
            if (regularPrice != null && !regularPrice.isNaN() && regularPrice > 0.0) {
                return regularPrice
            }
            val indicators = firstResult.optJSONObject("indicators")
            val quotes = indicators?.optJSONArray("quote")
            if (quotes != null && quotes.length() > 0) {
                val closes = quotes.getJSONObject(0).optJSONArray("close")
                if (closes != null) {
                    for (i in closes.length() - 1 downTo 0) {
                        if (!closes.isNull(i)) {
                            val closeVal = closes.optDouble(i, Double.NaN)
                            if (!closeVal.isNaN() && closeVal > 0.0) return closeVal
                        }
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    fun toYahooIdxSymbol(ticker: String): String {
        val clean = ticker.uppercase().trim()
        return if (clean.contains(".")) clean else "$clean.JK"
    }

    suspend fun fetchYahooStockPrice(ticker: String): Double? = withContext(Dispatchers.IO) {
        val symbol = toYahooIdxSymbol(ticker)
        val url = "https://query1.finance.yahoo.com/v8/finance/chart/$symbol?range=5d&interval=1d"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android; VELORA Finance App)")
            .build()
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    VeloraSafeLog.w("MarketSyncService", "Yahoo Finance HTTP ${response.code} for $symbol")
                    return@withContext null
                }
                val body = response.body?.string() ?: return@withContext null
                parseYahooFinancePrice(body)
            }
        } catch (e: Exception) {
            VeloraSafeLog.e("MarketSyncService", "Failed fetching quote for $symbol", e)
            null
        }
    }

    suspend fun syncPortfolioPrices(
        context: Context,
        repository: VeloraRepository,
        isIndonesian: Boolean = true,
        customFundFeedUrl: String = "",
        mutualFundHttpClient: OkHttpClient = MutualFundFeedClient.sharedOkHttpClient,
        providersOverride: List<MutualFundNavProviderAdapter>? = null,
        nowMillis: Long = System.currentTimeMillis(),
        staleThresholdDays: Int = 10,
        skipNetworkCheckForTest: Boolean = false
    ): MarketSyncSummary {
        val stocks = repository.getAllStocksSync().filter { it.totalLots > 0 }
        val funds = repository.getAllFundsSync().filter { it.totalUnits > 0.00001 }

        if (stocks.isEmpty() && funds.isEmpty()) {
            return MarketSyncSummary(
                status = "NO_ASSETS",
                updatedStocksCount = 0,
                totalStocksCount = 0,
                updatedFundsCount = 0,
                totalFundsCount = 0,
                message = if (isIndonesian) {
                    "Belum ada aset investasi aktif untuk disinkronkan."
                } else {
                    "No active investment assets to sync."
                },
                timestampMillis = nowMillis
            )
        }

        val diagnosticsStore = MutualFundSyncDiagnosticsStore(context)
        val networkOk = skipNetworkCheckForTest || isNetworkAvailable(context)
        if (!networkOk) {
            val statusMap = mutableMapOf<Long, MutualFundSyncStatus>()
            funds.forEach { fund ->
                val st = if (MutualFundMatcher.hasValidIdentifiers(fund)) {
                    MutualFundSyncStatus.NETWORK_ERROR
                } else {
                    MutualFundSyncStatus.INVALID_MAPPING
                }
                statusMap[fund.id] = st
                repository.markMutualFundSyncStatus(
                    fundId = fund.id,
                    status = st.name,
                    message = localizedOutcomeMessage(st, fund, isIndonesian),
                    navSource = fund.navSource
                )
                diagnosticsStore.recordForFund(
                    fundId = fund.id,
                    attempts = listOf(
                        ProviderAttemptDiagnostic(
                            endpointLabel = "Connectivity",
                            providerOrigin = "device",
                            sanitizedTarget = "network://connectivity",
                            httpCode = null,
                            decision = ProviderAttemptDecision.UNAVAILABLE,
                            reason = if (st == MutualFundSyncStatus.INVALID_MAPPING) {
                                "Missing or invalid fund identifiers"
                            } else {
                                "Device offline or network unavailable"
                            }
                        )
                    ),
                    nowMillis = nowMillis
                )
            }
            return MarketSyncSummary(
                status = "OFFLINE",
                updatedStocksCount = 0,
                totalStocksCount = stocks.size,
                updatedFundsCount = 0,
                totalFundsCount = funds.size,
                unmappedFundsCount = funds.count { !MutualFundMatcher.hasValidIdentifiers(it) },
                message = if (isIndonesian) {
                    "Offline: menampilkan harga saham & NAB terakhir yang tersimpan."
                } else {
                    "Offline: showing latest stored stock prices and mutual fund NAVs."
                },
                timestampMillis = nowMillis,
                fundStatuses = statusMap
            )
        }

        var updatedStocks = 0
        for (stock in stocks) {
            val fetchedPrice = fetchYahooStockPrice(stock.ticker)
            if (fetchedPrice != null && fetchedPrice > 0.0) {
                val roundedPrice = fetchedPrice.roundToLong()
                if (roundedPrice > 0L) {
                    repository.updateStockMarketPrice(
                        stockId = stock.id,
                        newPrice = roundedPrice,
                        source = SnapshotSource.YAHOO_FINANCE,
                        timestampMillis = nowMillis,
                        isIndonesian = isIndonesian
                    )
                    updatedStocks++
                }
            }
        }

        val registry = if (providersOverride != null) {
            MutualFundProviderRegistry(providersOverride)
        } else {
            MutualFundFeedClient.createRegistry(customFundFeedUrl, mutualFundHttpClient)
        }

        val fundStatuses = mutableMapOf<Long, MutualFundSyncStatus>()
        val fundDiagnostics = mutableMapOf<Long, MutualFundSyncStatus>()
        var updatedFunds = 0
        var invalidMappingFunds = 0

        if (funds.isNotEmpty()) {
            val dirCache = MutualFundDirectoryCache(context)
            val cachedDir = dirCache.load().entries
            val dirFetch = registry.fetchMergedDirectory()
            val directory = when (dirFetch) {
                is ProviderFetchResult.Success -> {
                    dirCache.save(dirFetch.value, nowMillis)
                    dirFetch.value
                }
                is ProviderFetchResult.Failure -> cachedDir
            }

            val bulkQuotesByProvider = registry.fetchBulkQuotesByProvider()

            for (fund in funds) {
                val matchedEntry = MutualFundMatcher.matchDirectoryEntryForHolding(fund, directory)
                val holdingToSync = enrichHoldingIdentifiersIfVerified(fund, matchedEntry, repository)

                val outcome = registry.syncFund(
                    holding = holdingToSync,
                    directory = directory,
                    bulkQuotesByProvider = bulkQuotesByProvider,
                    nowMillis = nowMillis,
                    staleThresholdDays = staleThresholdDays
                )
                fundStatuses[fund.id] = outcome.status
                fundDiagnostics[fund.id] = outcome.diagnosticStatus
                diagnosticsStore.recordForFund(fund.id, outcome.attempts, nowMillis)

                if (outcome.status in setOf(MutualFundSyncStatus.SUCCESS, MutualFundSyncStatus.DELAYED_NAV) &&
                    outcome.quote != null &&
                    outcome.quote.nav.isFinite() &&
                    outcome.quote.nav > 0.0
                ) {
                    val codeHint = outcome.quote.productCode
                        ?: PlatformIdentifierCodec.displayPrimaryId(outcome.quote.externalId)
                        ?: outcome.quote.isinCode
                    repository.updateFundMarketNav(
                        fundId = fund.id,
                        newNav = outcome.quote.nav,
                        source = outcome.quote.source,
                        timestampMillis = nowMillis,
                        valuationDateMillis = outcome.quote.valuationDateMillis,
                        syncStatus = outcome.status.name,
                        syncMessage = localizedOutcomeMessage(
                            outcome.status,
                            holdingToSync,
                            isIndonesian,
                            codeHint,
                            outcome.diagnosticStatus,
                            outcome.httpCode
                        ),
                        isIndonesian = isIndonesian,
                        currency = outcome.matchedDirectoryEntry?.currency ?: outcome.quote.currency,
                        ojkName = outcome.matchedDirectoryEntry?.ojkName ?: outcome.quote.ojkName,
                        providerSource = outcome.quote.providerSource
                    )
                    updatedFunds++
                } else {
                    if (outcome.status == MutualFundSyncStatus.INVALID_MAPPING) {
                        invalidMappingFunds++
                    }
                    // Retain last known currentNav and valuationDateMillis on all failure statuses
                    repository.markMutualFundSyncStatus(
                        fundId = fund.id,
                        status = outcome.status.name,
                        message = localizedOutcomeMessage(
                            outcome.status,
                            holdingToSync,
                            isIndonesian,
                            diagnosticStatus = outcome.diagnosticStatus,
                            httpCode = outcome.httpCode
                        ),
                        navSource = holdingToSync.navSource
                    )
                }
            }
        }

        val totalAssets = stocks.size + funds.size
        val totalUpdated = updatedStocks + updatedFunds
        val status = when {
            totalUpdated == totalAssets -> "SYNCED"
            totalUpdated > 0 -> "PARTIAL"
            else -> if (invalidMappingFunds == funds.size && stocks.isEmpty()) "PARTIAL" else "ERROR"
        }

        val message = if (isIndonesian) {
            buildString {
                if (stocks.isNotEmpty()) append("$updatedStocks/${stocks.size} saham IDX diperbarui")
                if (stocks.isNotEmpty() && funds.isNotEmpty()) append(" • ")
                if (funds.isNotEmpty()) {
                    append("$updatedFunds/${funds.size} NAB reksa dana tersinkron")
                    if (invalidMappingFunds > 0) append(" ($invalidMappingFunds perlu pemetaan)")
                }
            }
        } else {
            buildString {
                if (stocks.isNotEmpty()) append("$updatedStocks/${stocks.size} IDX stock(s) updated")
                if (stocks.isNotEmpty() && funds.isNotEmpty()) append(" • ")
                if (funds.isNotEmpty()) {
                    append("$updatedFunds/${funds.size} mutual fund NAV(s) synced")
                    if (invalidMappingFunds > 0) append(" ($invalidMappingFunds need mapping)")
                }
            }
        }

        return MarketSyncSummary(
            status = status,
            updatedStocksCount = updatedStocks,
            totalStocksCount = stocks.size,
            updatedFundsCount = updatedFunds,
            totalFundsCount = funds.size,
            unmappedFundsCount = invalidMappingFunds,
            message = message.ifBlank {
                if (isIndonesian) "Harga tersimpan tetap dipertahankan." else "Stored prices preserved."
            },
            timestampMillis = nowMillis,
            fundStatuses = fundStatuses,
            fundDiagnosticStatuses = fundDiagnostics
        )
    }

    suspend fun syncSingleMutualFund(
        context: Context,
        repository: VeloraRepository,
        fundId: Long,
        isIndonesian: Boolean = true,
        customFundFeedUrl: String = "",
        mutualFundHttpClient: OkHttpClient = MutualFundFeedClient.sharedOkHttpClient,
        providersOverride: List<MutualFundNavProviderAdapter>? = null,
        nowMillis: Long = System.currentTimeMillis(),
        staleThresholdDays: Int = 10,
        skipNetworkCheckForTest: Boolean = false
    ): MutualFundSyncOutcome {
        val fund = repository.getAllFundsSync().firstOrNull { it.id == fundId }
            ?: return MutualFundSyncOutcome(
                status = MutualFundSyncStatus.FUND_NOT_FOUND,
                message = if (isIndonesian) "Reksa dana tidak ditemukan" else "Mutual fund not found"
            )

        val diagnosticsStore = MutualFundSyncDiagnosticsStore(context)
        if (!skipNetworkCheckForTest && !isNetworkAvailable(context)) {
            val status = if (MutualFundMatcher.hasValidIdentifiers(fund)) {
                MutualFundSyncStatus.NETWORK_ERROR
            } else {
                MutualFundSyncStatus.INVALID_MAPPING
            }
            val msg = localizedOutcomeMessage(status, fund, isIndonesian)
            repository.markMutualFundSyncStatus(fund.id, status.name, msg, fund.navSource)
            val offlineAttempt = listOf(
                ProviderAttemptDiagnostic(
                    endpointLabel = "Connectivity",
                    providerOrigin = "device",
                    sanitizedTarget = "network://connectivity",
                    httpCode = null,
                    decision = ProviderAttemptDecision.UNAVAILABLE,
                    reason = if (status == MutualFundSyncStatus.INVALID_MAPPING) {
                        "Missing or invalid fund identifiers"
                    } else {
                        "Device offline or network unavailable"
                    }
                )
            )
            diagnosticsStore.recordForFund(fund.id, offlineAttempt, nowMillis)
            return MutualFundSyncOutcome(status = status, message = msg, attempts = offlineAttempt)
        }

        val registry = if (providersOverride != null) {
            MutualFundProviderRegistry(providersOverride)
        } else {
            MutualFundFeedClient.createRegistry(customFundFeedUrl, mutualFundHttpClient)
        }

        val dirCache = MutualFundDirectoryCache(context)
        val cachedDir = dirCache.load().entries
        val dirFetch = registry.fetchMergedDirectory()
        val directory = when (dirFetch) {
            is ProviderFetchResult.Success -> {
                dirCache.save(dirFetch.value, nowMillis)
                dirFetch.value
            }
            is ProviderFetchResult.Failure -> cachedDir
        }

        val matchedEntry = MutualFundMatcher.matchDirectoryEntryForHolding(fund, directory)
        val holdingToSync = enrichHoldingIdentifiersIfVerified(fund, matchedEntry, repository)
        val bulkQuotesByProvider = registry.fetchBulkQuotesByProvider()

        val outcome = registry.syncFund(
            holding = holdingToSync,
            directory = directory,
            bulkQuotesByProvider = bulkQuotesByProvider,
            nowMillis = nowMillis,
            staleThresholdDays = staleThresholdDays
        )
        diagnosticsStore.recordForFund(fund.id, outcome.attempts, nowMillis)

        val codeHint = outcome.quote?.productCode
            ?: PlatformIdentifierCodec.displayPrimaryId(outcome.quote?.externalId)
            ?: outcome.quote?.isinCode
        val localizedMsg = localizedOutcomeMessage(
            outcome.status,
            holdingToSync,
            isIndonesian,
            codeHint,
            outcome.diagnosticStatus,
            outcome.httpCode
        )
        if (outcome.status in setOf(MutualFundSyncStatus.SUCCESS, MutualFundSyncStatus.DELAYED_NAV) &&
            outcome.quote != null &&
            outcome.quote.nav.isFinite() &&
            outcome.quote.nav > 0.0
        ) {
            repository.updateFundMarketNav(
                fundId = fund.id,
                newNav = outcome.quote.nav,
                source = outcome.quote.source,
                timestampMillis = nowMillis,
                valuationDateMillis = outcome.quote.valuationDateMillis,
                syncStatus = outcome.status.name,
                syncMessage = localizedMsg,
                isIndonesian = isIndonesian,
                currency = outcome.matchedDirectoryEntry?.currency ?: outcome.quote.currency,
                ojkName = outcome.matchedDirectoryEntry?.ojkName ?: outcome.quote.ojkName,
                providerSource = outcome.quote.providerSource
            )
        } else {
            repository.markMutualFundSyncStatus(fund.id, outcome.status.name, localizedMsg, holdingToSync.navSource)
        }
        return outcome.copy(message = localizedMsg)
    }

    private suspend fun enrichHoldingIdentifiersIfVerified(
        holding: MutualFundHoldingEntity,
        matchedEntry: MutualFundDirectoryEntry?,
        repository: VeloraRepository
    ): MutualFundHoldingEntity {
        if (matchedEntry == null) return holding
        val existingValidCode = MutualFundNavParser.sanitizeProductCodeCandidate(
            holding.productCode,
            holding.fundName,
            holding.externalProviderId
        )
        val isLegacyPolluted = MutualFundMatcher.isPollutedProductCode(holding)
        // Preserve user's polluted productCode untouched until user confirms in UI, unless null/blank
        val newCode = if (isLegacyPolluted) {
            holding.productCode
        } else {
            existingValidCode ?: matchedEntry.productCode?.takeIf { it.isNotBlank() }
        }
        val newIsin = holding.isinCode?.takeIf { it.isNotBlank() } ?: matchedEntry.isinCode?.takeIf { it.isNotBlank() }
        val encodedOrResolvedExt = matchedEntry.encodedExternalProviderId() ?: matchedEntry.resolvedExternalId()
        val newExt = if (holding.externalProviderId.isNullOrBlank()) {
            encodedOrResolvedExt
        } else if (!PlatformIdentifierCodec.isEncodedV1(holding.externalProviderId) &&
            encodedOrResolvedExt != null &&
            PlatformIdentifierCodec.isEncodedV1(encodedOrResolvedExt) &&
            PlatformIdentifierCodec.decode(holding.externalProviderId).slug == matchedEntry.externalId
        ) {
            encodedOrResolvedExt
        } else {
            holding.externalProviderId
        }
        val newOjkName = holding.ojkName ?: matchedEntry.ojkName
        val newCurrency = holding.currency.ifBlank { matchedEntry.currency }
        if ((!isLegacyPolluted && newCode != holding.productCode) ||
            newIsin != holding.isinCode ||
            newExt != holding.externalProviderId ||
            newOjkName != holding.ojkName ||
            newCurrency != holding.currency
        ) {
            repository.updateMutualFundIdentifiers(
                fundId = holding.id,
                productCode = newCode,
                isinCode = newIsin,
                externalProviderId = newExt,
                ojkName = newOjkName,
                currency = newCurrency
            )
            return holding.copy(
                productCode = newCode,
                isinCode = newIsin,
                externalProviderId = newExt,
                ojkName = newOjkName,
                currency = newCurrency
            )
        }
        return holding
    }

    fun localizedOutcomeMessage(
        status: MutualFundSyncStatus,
        holding: MutualFundHoldingEntity,
        isIndonesian: Boolean,
        codeHint: String? = null,
        diagnosticStatus: MutualFundSyncStatus? = null,
        httpCode: Int? = null
    ): String {
        val idHint = codeHint
            ?: holding.productCode
            ?: holding.isinCode
            ?: PlatformIdentifierCodec.displayPrimaryId(holding.externalProviderId)
            ?: holding.fundName
        val effective = diagnosticStatus ?: status
        val httpSuffix = httpCode?.let { " (HTTP $it)" }.orEmpty()
        return if (isIndonesian) {
            when (effective) {
                MutualFundSyncStatus.SUCCESS -> "NAB tersinkronisasi ($idHint)"
                MutualFundSyncStatus.DELAYED_NAV -> "NAB terbaru diterapkan ($idHint) • tanggal NAB tertunda > 10 hari"
                MutualFundSyncStatus.SOURCE_CONFLICT -> "Konflik sumber/perbedaan NAB pada tanggal sama; NAB tersimpan dipertahankan"
                MutualFundSyncStatus.NAV_NOT_FOUND,
                MutualFundSyncStatus.FUND_NOT_FOUND -> "NAB $idHint tidak ditemukan di endpoint provider$httpSuffix; NAB terakhir dipertahankan"
                MutualFundSyncStatus.FUND_NOT_SUPPORTED -> "Jenis produk/provider belum didukung; NAB terakhir dipertahankan"
                MutualFundSyncStatus.PRODUCT_NOT_MAPPED -> "Produk belum dipetakan — pilih produk dari direktori"
                MutualFundSyncStatus.PROVIDER_ID_MISSING -> "ID provider eksternal belum lengkap — periksa pemetaan direktori"
                MutualFundSyncStatus.INVALID_MAPPING -> "Pemetaan produk belum lengkap/tidak valid — pilih produk dari direktori"
                MutualFundSyncStatus.NETWORK_ERROR -> "Gangguan jaringan/offline; NAB terakhir dipertahankan"
                MutualFundSyncStatus.HTTP_ERROR,
                MutualFundSyncStatus.PROVIDER_ERROR -> "Server provider mengalami galat$httpSuffix; NAB terakhir dipertahankan"
                MutualFundSyncStatus.INVALID_NAV -> "Nilai atau tanggal NAB dari provider tidak valid; NAB terakhir dipertahankan"
                MutualFundSyncStatus.RESPONSE_PARSE_ERROR,
                MutualFundSyncStatus.PARSE_ERROR -> "Format respons NAB provider tidak dapat dibaca; NAB terakhir dipertahankan"
                MutualFundSyncStatus.STALE_DATA -> "Data NAB provider lebih lama/kedaluwarsa; NAB tersimpan dipertahankan"
            }
        } else {
            when (effective) {
                MutualFundSyncStatus.SUCCESS -> "NAV synced ($idHint)"
                MutualFundSyncStatus.DELAYED_NAV -> "Newer NAV applied ($idHint) • delayed valuation date (>10d)"
                MutualFundSyncStatus.SOURCE_CONFLICT -> "Same-date NAV source conflict/divergence; stored NAV preserved"
                MutualFundSyncStatus.NAV_NOT_FOUND,
                MutualFundSyncStatus.FUND_NOT_FOUND -> "NAV for $idHint not found in provider endpoint$httpSuffix; retaining stored NAV"
                MutualFundSyncStatus.FUND_NOT_SUPPORTED -> "Fund type or market not supported by provider; retaining stored NAV"
                MutualFundSyncStatus.PRODUCT_NOT_MAPPED -> "Product not mapped yet — select a verified fund from directory"
                MutualFundSyncStatus.PROVIDER_ID_MISSING -> "External provider ID missing or invalid — confirm directory mapping"
                MutualFundSyncStatus.INVALID_MAPPING -> "Missing or invalid fund mapping — pick product from directory"
                MutualFundSyncStatus.NETWORK_ERROR -> "Network error or offline; retaining stored NAV"
                MutualFundSyncStatus.HTTP_ERROR,
                MutualFundSyncStatus.PROVIDER_ERROR -> "Provider server returned an error$httpSuffix; retaining stored NAV"
                MutualFundSyncStatus.INVALID_NAV -> "Invalid NAV value or valuation date returned; retaining stored NAV"
                MutualFundSyncStatus.RESPONSE_PARSE_ERROR,
                MutualFundSyncStatus.PARSE_ERROR -> "Malformed NAV response from provider; retaining stored NAV"
                MutualFundSyncStatus.STALE_DATA -> "Provider NAV date is stale; retaining stored NAV"
            }
        }
    }

    suspend fun importFundNavCsv(
        csvContent: String,
        repository: VeloraRepository,
        isIndonesian: Boolean = true,
        nowMillis: Long = System.currentTimeMillis()
    ): MarketSyncSummary {
        val quotes = MutualFundNavParser.parseCsvFeed(csvContent, SnapshotSource.CSV_IMPORT, nowMillis)
        val funds = repository.getAllFundsSync()
        if (quotes.isEmpty()) {
            return MarketSyncSummary(
                status = MutualFundSyncStatus.PARSE_ERROR.name,
                updatedStocksCount = 0,
                totalStocksCount = 0,
                updatedFundsCount = 0,
                totalFundsCount = funds.size,
                message = if (isIndonesian) {
                    "Format CSV tidak valid. Gunakan: productCode,YYYY-MM-DD,nav"
                } else {
                    "Invalid CSV format. Use: productCode,YYYY-MM-DD,nav"
                },
                timestampMillis = nowMillis
            )
        }

        var updated = 0
        for (fund in funds) {
            val matching = quotes
                .filter { q ->
                    MutualFundMatcher.matchQuoteForHolding(fund, listOf(q)) != null ||
                        fund.fundName.equals(q.productCode, ignoreCase = true)
                }
                .sortedBy { it.valuationDateMillis }
            if (matching.isNotEmpty()) {
                var currentHoldingState = fund
                var fundUpdated = false
                for (q in matching) {
                    val decision = NavResolutionPolicy.resolveForHolding(
                        existingHolding = currentHoldingState,
                        incomingNav = q.nav,
                        incomingValuationDateMillis = q.valuationDateMillis,
                        incomingSource = SnapshotSource.CSV_IMPORT,
                        incomingProviderSource = q.providerSource,
                        nowMillis = nowMillis
                    )
                    if (decision is NavResolutionDecision.Apply) {
                        repository.updateFundMarketNav(
                            fundId = fund.id,
                            newNav = q.nav,
                            source = SnapshotSource.CSV_IMPORT,
                            timestampMillis = nowMillis,
                            valuationDateMillis = decision.normalizedValuationDayMillis,
                            syncStatus = decision.finalStatus.name,
                            syncMessage = "CSV Import (${q.productCode ?: fund.fundName})",
                            isIndonesian = isIndonesian,
                            providerSource = decision.resolvedProviderSource
                        )
                        currentHoldingState = currentHoldingState.copy(
                            currentNav = q.nav,
                            valuationDateMillis = decision.normalizedValuationDayMillis,
                            navSource = SnapshotSource.CSV_IMPORT.name,
                            providerSource = decision.resolvedProviderSource
                        )
                        fundUpdated = true
                    }
                }
                if (fundUpdated) updated++
            }
        }

        return MarketSyncSummary(
            status = if (updated > 0) "SYNCED" else "PARTIAL",
            updatedStocksCount = 0,
            totalStocksCount = 0,
            updatedFundsCount = updated,
            totalFundsCount = funds.size,
            message = if (isIndonesian) {
                "CSV diproses: ${quotes.size} baris NAB, $updated reksa dana diperbarui."
            } else {
                "CSV processed: ${quotes.size} NAV rows, $updated mutual fund(s) updated."
            },
            timestampMillis = nowMillis
        )
    }
}
