package com.example.data.remote

import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundSyncStatus
import com.example.data.model.MutualFundType
import com.example.data.model.SnapshotSource
import com.example.domain.LocaleNumberParser
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class MutualFundNavQuote(
    val productCode: String? = null,
    val isinCode: String? = null,
    val externalId: String? = null,
    val productName: String = "",
    val managerName: String = "",
    val nav: Double,
    val valuationDateMillis: Long,
    val source: SnapshotSource,
    val bibitId: String? = null,
    val bareksaId: String? = null,
    val makmurId: String? = null,
    val kontanId: String? = null,
    val ojkCode: String? = null,
    val fundType: MutualFundType? = null,
    val isSharia: Boolean = false,
    val providerId: String = source.name,
    val ojkName: String? = null,
    val currency: String = "IDR",
    val providerSource: String? = null
) {
    fun allExternalIdsLower(): Set<String> = buildSet {
        MutualFundNavParser.splitPlatformIds(externalId).forEach { add(it.lowercase(Locale.ROOT)) }
        MutualFundNavParser.splitPlatformIds(bibitId).forEach { add(it.lowercase(Locale.ROOT)) }
        MutualFundNavParser.splitPlatformIds(bareksaId).forEach { add(it.lowercase(Locale.ROOT)) }
        MutualFundNavParser.splitPlatformIds(makmurId).forEach { add(it.lowercase(Locale.ROOT)) }
        MutualFundNavParser.splitPlatformIds(kontanId).forEach { add(it.lowercase(Locale.ROOT)) }
    }
}

data class MutualFundDirectoryEntry(
    val productCode: String? = null,
    val isinCode: String? = null,
    val externalId: String? = null,
    val name: String,
    val manager: String,
    val latestNav: Double? = null,
    val valuationDateMillis: Long = 0L,
    val bibitId: String? = null,
    val bareksaId: String? = null,
    val makmurId: String? = null,
    val kontanId: String? = null,
    val ojkCode: String? = null,
    val otherNames: List<String> = emptyList(),
    val fundType: MutualFundType? = null,
    val isSharia: Boolean = false,
    val currency: String = "IDR",
    val supportedProviderIds: List<String> = emptyList(),
    val ojkName: String? = null,
    val providerSource: String? = null,
    val isLiveQuote: Boolean = false
) {
    fun bibitIds(): List<String> = MutualFundNavParser.splitPlatformIds(bibitId)
    fun bareksaIds(): List<String> = MutualFundNavParser.splitPlatformIds(bareksaId)
    fun makmurIds(): List<String> = MutualFundNavParser.splitPlatformIds(makmurId)
    fun kontanIds(): List<String> = MutualFundNavParser.splitPlatformIds(kontanId)

    fun allExternalIdsLower(): Set<String> = buildSet {
        MutualFundNavParser.splitPlatformIds(externalId).forEach { add(it.lowercase(Locale.ROOT)) }
        bibitIds().forEach { add(it.lowercase(Locale.ROOT)) }
        bareksaIds().forEach { add(it.lowercase(Locale.ROOT)) }
        makmurIds().forEach { add(it.lowercase(Locale.ROOT)) }
        kontanIds().forEach { add(it.lowercase(Locale.ROOT)) }
    }

    fun resolvedExternalId(): String? =
        externalId?.trim()?.takeIf { it.isNotEmpty() }
            ?: bibitIds().firstOrNull()
            ?: kontanIds().firstOrNull()
            ?: bareksaIds().firstOrNull()
            ?: makmurIds().firstOrNull()

    fun encodedExternalProviderId(): String? = PlatformIdentifierCodec.encode(
        slug = externalId,
        bibit = bibitId,
        kontan = kontanId,
        bareksa = bareksaId,
        makmur = makmurId
    )

    fun allNamesCombined(): String = buildList {
        add(name)
        if (!ojkName.isNullOrBlank() && !ojkName.equals(name, ignoreCase = true)) {
            add(ojkName)
        }
        addAll(otherNames)
    }.joinToString(" ")

    fun primaryCodeForDisplay(): String =
        productCode?.takeIf { it.isNotBlank() }
            ?: ojkCode?.takeIf { it.isNotBlank() }
            ?: PlatformIdentifierCodec.displayPrimaryId(resolvedExternalId())
            ?: isinCode.orEmpty()
}

data class ProviderCapabilities(
    val providerId: String,
    val displayName: String,
    val snapshotSource: SnapshotSource,
    val supportsDirectory: Boolean = true,
    val supportsBulkQuotes: Boolean = false,
    val supportsPerFundQuote: Boolean = true,
    val supportedTypes: Set<MutualFundType> = MutualFundType.values().toSet(),
    val supportedCurrencies: Set<String> = setOf("IDR", "USD"),
    val supportsShariaFunds: Boolean = true
)

sealed class ProviderFetchResult<out T> {
    data class Success<T>(val value: T, val fetchedAtMillis: Long = System.currentTimeMillis()) : ProviderFetchResult<T>()
    data class Failure(
        val status: MutualFundSyncStatus,
        val message: String,
        val httpCode: Int? = null,
        val diagnosticStatus: MutualFundSyncStatus? = null
    ) : ProviderFetchResult<Nothing>()
}

object MutualFundNavParser {
    private const val TAG = "MutualFundNavParser"
    private val jakartaTz: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")
    private val compactCodeRegex = Regex("^[A-Za-z0-9._-]{2,24}$")

    fun splitPlatformIds(raw: String?): List<String> {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty() || clean.equals("null", ignoreCase = true)) return emptyList()
        if (PlatformIdentifierCodec.isEncodedV1(clean)) {
            return PlatformIdentifierCodec.decode(clean).allTokens()
        }
        return clean.split(Regex("[\\s,;]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            .distinct()
    }

    /**
     * Validates that a string is a genuine compact product/OJK code and NEVER a full product name
     * or descriptive URL slug masquerading as a code.
     */
    fun sanitizeProductCodeCandidate(
        raw: String?,
        fundName: String? = null,
        slugId: String? = null
    ): String? {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty() || clean.equals("null", ignoreCase = true) || clean == "-" || clean.equals("N/A", ignoreCase = true)) {
            return null
        }
        if (clean.any { it.isWhitespace() || it == ',' || it == ';' }) return null
        if (!compactCodeRegex.matches(clean)) return null

        val slugClean = slugId?.trim().orEmpty()
        if (slugClean.isNotEmpty() && clean.equals(slugClean, ignoreCase = true) && clean.contains('-')) {
            // Slugs like "sucorinvest-money-market-fund" must stay externalId, not productCode
            if (clean.count { it == '-' } >= 2 || clean.length > 16) return null
        }

        val nameNorm = fundName?.replace(Regex("[^A-Za-z0-9]"), "")?.lowercase(Locale.ROOT).orEmpty()
        val codeNorm = clean.replace(Regex("[^A-Za-z0-9]"), "").lowercase(Locale.ROOT)
        if (nameNorm.isNotEmpty() && codeNorm == nameNorm && (fundName?.contains(' ') == true || clean.length > 14)) {
            return null
        }
        return clean.uppercase(Locale.ROOT)
    }

    fun normalizeDayMillis(millis: Long): Long {
        val cal = Calendar.getInstance(jakartaTz).apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun parseValuationDateMillis(raw: String?, fallbackMillis: Long = System.currentTimeMillis()): Long {
        return parseValuationDateMillisOrNull(raw) ?: normalizeDayMillis(fallbackMillis)
    }

    private val dateOnlyIsoRegex = Regex("^\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}$")
    private val dateOnlyDmyRegex = Regex("^\\d{1,2}[-/]\\d{1,2}[-/]\\d{4}$")
    private val isoTimestampWithOffsetRegex = Regex(
        "^(\\d{4}-\\d{2}-\\d{2}[T ]\\d{2}:\\d{2}:\\d{2})(?:\\.\\d+)?(Z|[+-]\\d{2}:?\\d{2}|[+-]\\d{2})$",
        RegexOption.IGNORE_CASE
    )
    private val isoTimestampNoOffsetRegex = Regex(
        "^(\\d{4}-\\d{2}-\\d{2}[T ]\\d{2}:\\d{2}:\\d{2})(?:\\.\\d+)?$"
    )

    fun parseValuationDateMillisOrNull(raw: String?): Long? {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty()) return null

        clean.toLongOrNull()?.let { numeric ->
            val millis = if (numeric in 1_000_000_000L..9_999_999_999L) numeric * 1000L else numeric
            if (millis > 1_000_000_000_000L) return normalizeDayMillis(millis)
        }

        // 1. Date-only strings: interpret directly in Asia/Jakarta without UTC shift
        if (dateOnlyIsoRegex.matches(clean) || dateOnlyDmyRegex.matches(clean)) {
            val dateFormats = listOf("yyyy-MM-dd", "yyyy/MM/dd", "dd-MM-yyyy", "dd/MM/yyyy")
            for (pattern in dateFormats) {
                try {
                    val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                        isLenient = false
                        timeZone = jakartaTz
                    }
                    val parsed = sdf.parse(clean)
                    if (parsed != null) return normalizeDayMillis(parsed.time)
                } catch (_: Exception) {
                }
            }
        }

        // 2. ISO-8601 timestamps carrying explicit timezone offset (Z, +00:00, +07:00, etc.)
        isoTimestampWithOffsetRegex.matchEntire(clean)?.let { match ->
            val core = match.groupValues[1].replace(' ', 'T')
            val rawZone = match.groupValues[2].uppercase(Locale.ROOT)
            val normalizedZone = when {
                rawZone == "Z" -> "+0000"
                rawZone.contains(":") -> rawZone.replace(":", "")
                rawZone.length == 3 -> "${rawZone}00"
                else -> rawZone
            }
            try {
                val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).apply {
                    isLenient = false
                }
                val parsed = sdf.parse("$core$normalizedZone")
                if (parsed != null) return normalizeDayMillis(parsed.time)
            } catch (_: Exception) {
            }
        }

        // 3. Naive timestamps without offset: interpret in Asia/Jakarta
        isoTimestampNoOffsetRegex.matchEntire(clean)?.let { match ->
            val core = match.groupValues[1].replace(' ', 'T')
            try {
                val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                    isLenient = false
                    timeZone = jakartaTz
                }
                val parsed = sdf.parse(core)
                if (parsed != null) return normalizeDayMillis(parsed.time)
            } catch (_: Exception) {
            }
        }

        return null
    }

    fun parseFeedJson(
        jsonBody: String,
        source: SnapshotSource,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<List<MutualFundNavQuote>, List<MutualFundDirectoryEntry>> {
        return when (val strict = parseFeedJsonStrict(jsonBody, source, source.name, nowMillis)) {
            is ProviderFetchResult.Success -> strict.value
            is ProviderFetchResult.Failure -> emptyList<MutualFundNavQuote>() to emptyList()
        }
    }

    fun parseFeedJsonStrict(
        jsonBody: String,
        source: SnapshotSource,
        providerId: String = source.name,
        nowMillis: Long = System.currentTimeMillis(),
        defaultProviderSource: String? = null
    ): ProviderFetchResult<Pair<List<MutualFundNavQuote>, List<MutualFundDirectoryEntry>>> {
        val trimmed = jsonBody.removePrefix("\uFEFF").trim()
        if (trimmed.isEmpty()) {
            return ProviderFetchResult.Failure(
                MutualFundSyncStatus.PARSE_ERROR,
                "Empty JSON response",
                diagnosticStatus = MutualFundSyncStatus.RESPONSE_PARSE_ERROR
            )
        }
        if (!trimmed.startsWith("[") && !trimmed.startsWith("{")) {
            return ProviderFetchResult.Failure(
                MutualFundSyncStatus.PARSE_ERROR,
                "Response is not valid JSON",
                diagnosticStatus = MutualFundSyncStatus.RESPONSE_PARSE_ERROR
            )
        }

        return try {
            val quotes = mutableListOf<MutualFundNavQuote>()
            val directory = mutableListOf<MutualFundDirectoryEntry>()
            if (trimmed.startsWith("[")) {
                val array = JSONArray(trimmed)
                parseJsonArray(array, source, providerId, nowMillis, quotes, directory, defaultProviderSource)
            } else {
                val obj = JSONObject(trimmed)
                val historySubArray = obj.optJSONObject("history")?.let { histObj ->
                    histObj.optJSONArray("nav") ?: histObj.optJSONArray("navs")
                }
                val nestedArray = obj.optJSONArray("products")
                    ?: obj.optJSONArray("data")
                    ?: obj.optJSONArray("items")
                    ?: obj.optJSONArray("funds")
                    ?: historySubArray
                    ?: obj.optJSONArray("navs")
                    ?: obj.optJSONArray("nav")
                    ?: obj.optJSONArray("history")
                if (nestedArray != null) {
                    val isSingleFundHistory = obj.has("id") || obj.has("name") || obj.has("symbol") ||
                        obj.has("productCode") || obj.has("isin")
                    val firstHistItem = nestedArray.optJSONObject(0)
                    val looksLikeNavHistory = firstHistItem != null &&
                        (firstHistItem.has("nav") || firstHistItem.has("value") || firstHistItem.has("nab") || firstHistItem.has("price")) &&
                        !firstHistItem.has("name")
                    if (isSingleFundHistory && nestedArray.length() > 0 && looksLikeNavHistory) {
                        val historyRes = extractSingleFundWithHistory(
                            root = obj,
                            historyArr = nestedArray,
                            source = source,
                            providerId = providerId,
                            nowMillis = nowMillis,
                            defaultProviderSource = defaultProviderSource
                        )
                        if (historyRes is ProviderFetchResult.Failure) {
                            return historyRes
                        }
                        if (historyRes is ProviderFetchResult.Success) {
                            historyRes.value?.let { (q, d) ->
                                if (q != null) quotes.add(q)
                                directory.add(d)
                            }
                        }
                    } else {
                        parseJsonArray(nestedArray, source, providerId, nowMillis, quotes, directory, defaultProviderSource)
                    }
                } else if (obj.has("name") || obj.has("nav") || obj.has("latestNav") || obj.has("productCode") || obj.has("isin")) {
                    val navObj = obj.optJSONObject("nav")
                    val latestObj = obj.optJSONObject("latest")
                    val lastNavObj = obj.optJSONObject("last_nav")
                    val explicitNumericNav = readAnyFiniteDoubleAlias(obj, "nav", "nab", "latestNav", "last_nav", "price", "value", "currentNav")
                        ?: navObj?.let { readAnyFiniteDoubleAlias(it, "value", "nav", "nab", "price") }
                        ?: latestObj?.let { readAnyFiniteDoubleAlias(it, "nav", "nab", "value", "price") }
                        ?: lastNavObj?.let { readAnyFiniteDoubleAlias(it, "nav", "nab", "value", "price") }
                    if (explicitNumericNav != null && explicitNumericNav <= 0.0) {
                        return ProviderFetchResult.Failure(
                            MutualFundSyncStatus.PARSE_ERROR,
                            "Invalid non-positive NAV ($explicitNumericNav) in JSON response",
                            diagnosticStatus = MutualFundSyncStatus.INVALID_NAV
                        )
                    }
                    extractJsonEntry(obj, "", source, providerId, nowMillis, defaultProviderSource)?.let { (q, d) ->
                        if (q != null) quotes.add(q)
                        directory.add(d)
                    }
                } else {
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val item = obj.optJSONObject(key) ?: continue
                        extractJsonEntry(item, key, source, providerId, nowMillis, defaultProviderSource)?.let { (q, d) ->
                            if (q != null) quotes.add(q)
                            directory.add(d)
                        }
                    }
                }
            }
            ProviderFetchResult.Success(quotes to directory, nowMillis)
        } catch (e: Exception) {
            VeloraSafeLog.w(TAG, "Failed parsing JSON NAV feed: ${e.message}")
            ProviderFetchResult.Failure(
                MutualFundSyncStatus.PARSE_ERROR,
                "Malformed JSON payload: ${e.message}",
                diagnosticStatus = MutualFundSyncStatus.RESPONSE_PARSE_ERROR
            )
        }
    }

    private fun extractSingleFundWithHistory(
        root: JSONObject,
        historyArr: JSONArray,
        source: SnapshotSource,
        providerId: String,
        nowMillis: Long,
        defaultProviderSource: String? = null
    ): ProviderFetchResult<Pair<MutualFundNavQuote?, MutualFundDirectoryEntry>?> {
        data class HistoryRow(val dateDay: Long, val nav: Double, val rawSource: String?, val tier: NavSourceTier)
        val rows = mutableListOf<HistoryRow>()
        for (i in 0 until historyArr.length()) {
            val row = historyArr.optJSONObject(i) ?: continue
            val navVal = readDoubleAlias(row, "nav", "nab", "price", "value") ?: continue
            if (!navVal.isFinite() || navVal <= 0.0) continue
            val dateVal = parseValuationDateMillisOrNull(
                firstNonBlank(
                    row.optString("date"),
                    row.optString("nav_date"),
                    row.optString("navDate"),
                    row.optString("valuationDate"),
                    row.optString("valuation_date")
                )
            ) ?: continue
            val rawLabel = firstNonBlank(row.optString("source"), root.optString("source"))
            val rowSource = normalizeFeedSourceIdentity(
                embeddedSource = rawLabel,
                endpointOrigin = defaultProviderSource,
                snapshotSource = source,
                adapterProviderId = providerId
            )
            val tier = NavResolutionPolicy.classifyTier(source, rowSource)
            rows.add(HistoryRow(dateVal, navVal, rowSource, tier))
        }
        val maxDate = rows.maxOfOrNull { it.dateDay } ?: 0L
        val cloned = JSONObject(root.toString())
        if (maxDate > 0L) {
            val onMaxDate = rows.filter { it.dateDay == maxDate }
            val topRank = onMaxDate.maxOf { it.tier.rank }
            val topRows = onMaxDate.filter { it.tier.rank == topRank }
            if (!NavResolutionPolicy.areAllValuesConsistent(topRows.map { it.nav })) {
                return ProviderFetchResult.Failure(
                    MutualFundSyncStatus.SOURCE_CONFLICT,
                    "Conflicting NAV values (>0.05%) on same date inside fund history"
                )
            }
            val chosen = topRows.sortedBy { it.rawSource.orEmpty() }.first()
            cloned.put("nav", chosen.nav)
            cloned.put("valuationDate", maxDate.toString())
            chosen.rawSource?.let { cloned.put("source", it) }
        }
        return ProviderFetchResult.Success(extractJsonEntry(cloned, "", source, providerId, nowMillis, defaultProviderSource), nowMillis)
    }

    private fun parseJsonArray(
        array: JSONArray,
        source: SnapshotSource,
        providerId: String,
        nowMillis: Long,
        quotes: MutableList<MutualFundNavQuote>,
        directory: MutableList<MutualFundDirectoryEntry>,
        defaultProviderSource: String? = null
    ) {
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            extractJsonEntry(item, "", source, providerId, nowMillis, defaultProviderSource)?.let { (q, d) ->
                if (q != null) quotes.add(q)
                directory.add(d)
            }
        }
    }

    private fun extractJsonEntry(
        obj: JSONObject,
        fallbackKey: String,
        source: SnapshotSource,
        providerId: String,
        nowMillis: Long,
        defaultProviderSource: String? = null
    ): Pair<MutualFundNavQuote?, MutualFundDirectoryEntry>? {
        val isin = firstNonBlank(
            obj.optString("isinCode"),
            obj.optString("isin_code"),
            obj.optString("isin")
        )?.uppercase(Locale.ROOT)

        val externalId = firstNonBlank(
            obj.optString("externalId"),
            obj.optString("externalProviderId"),
            obj.optString("current_id"),
            obj.optString("slug"),
            obj.optString("id"),
            fallbackKey
        )
        val sourcesObj = obj.optJSONObject("sources")
        val bibitId = readPlatformFieldWithSources(obj, sourcesObj, "bibit", "bibitId", "symbol")
        val bareksaId = readPlatformFieldWithSources(obj, sourcesObj, "bareksa", "bareksaId")
        val makmurId = readPlatformFieldWithSources(obj, sourcesObj, "makmur", "makmurId")
        val kontanId = readPlatformFieldWithSources(obj, sourcesObj, "kontan", "kontanId", "kontan_id")

        val tentativeName = firstNonBlank(
            obj.optString("productName"),
            obj.optString("fundName"),
            obj.optString("name"),
            obj.optString("title")
        )

        val ojkObj = obj.optJSONObject("ojk")
        val ojkObjName = ojkObj?.let {
            firstNonBlank(it.optString("name"), it.optString("ojkName"), it.optString("ojk_name"))
        }
        val ojkObjCode = ojkObj?.let {
            firstNonBlank(it.optString("code"), it.optString("ojkCode"), it.optString("ojk_code"))
        }
        val rawOjkString = if (ojkObj != null) {
            null
        } else {
            obj.optString("ojk").trim().takeIf {
                it.isNotEmpty() && !it.equals("null", ignoreCase = true) && !it.startsWith("{")
            }
        }
        val rawOjk = firstNonBlank(ojkObjCode, rawOjkString, obj.optString("ojkCode"), obj.optString("ojk_code"))
        val ojkCode = sanitizeProductCodeCandidate(rawOjk, tentativeName, externalId)
        val ojkName = firstNonBlank(
            ojkObjName,
            obj.optString("ojkName"),
            obj.optString("ojk_name"),
            if (rawOjkString != null && ojkCode == null) rawOjkString else null
        )

        val rawExplicitCode = firstNonBlank(
            obj.optString("productCode"),
            obj.optString("product_code"),
            obj.optString("code")
        )
        val productCode = sanitizeProductCodeCandidate(rawExplicitCode, tentativeName, externalId)
            ?: ojkCode
            ?: sanitizeProductCodeCandidate(fallbackKey.takeIf { rawExplicitCode == null && it.isNotBlank() }, tentativeName, externalId)

        val name = tentativeName ?: ojkName ?: productCode ?: externalId ?: isin ?: return null
        if (productCode == null && isin == null && externalId == null && bibitId == null && bareksaId == null && makmurId == null && kontanId == null) {
            return null
        }

        val manager = firstNonBlank(
            obj.optString("manager"),
            obj.optString("fundManager"),
            obj.optString("investmentManager"),
            obj.optString("mi"),
            ""
        ).orEmpty()

        val otherNamesArr = obj.optJSONArray("other_names")
        val otherNames = if (otherNamesArr != null) {
            buildList {
                for (idx in 0 until otherNamesArr.length()) {
                    val v = otherNamesArr.optString(idx, "").trim()
                    if (v.isNotEmpty() && !v.equals("null", ignoreCase = true)) add(v)
                }
            }
        } else {
            obj.optString("other_names", "")
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        }

        val rawType = firstNonBlank(obj.optString("type"), obj.optString("fundType"), obj.optString("category"))
        val isSharia = obj.optBoolean("sharia", false) ||
            obj.optBoolean("isSharia", false) ||
            obj.optString("sharia", "").equals("true", true) ||
            obj.optString("sharia", "") == "1" ||
            name.contains("syariah", true) ||
            name.contains("sharia", true)
        val fundType = MutualFundMatcher.inferFundType(rawType, isSharia, name)
        val currency = firstNonBlank(obj.optString("currency"), "IDR")?.uppercase(Locale.ROOT) ?: "IDR"

        val navObj = obj.optJSONObject("nav")
        val latestObj = obj.optJSONObject("latest")
        val lastNavObj = obj.optJSONObject("last_nav")

        val navRaw = readDoubleAlias(obj, "nav", "nab", "latestNav", "last_nav", "price", "value", "currentNav")
            ?: navObj?.let { readDoubleAlias(it, "value", "nav", "nab", "price") }
            ?: latestObj?.let { readDoubleAlias(it, "nav", "nab", "value", "price") }
            ?: lastNavObj?.let { readDoubleAlias(it, "nav", "nab", "value", "price") }

        val dateStr = firstNonBlank(
            obj.optString("valuationDate"),
            obj.optString("valuation_date"),
            obj.optString("last_nav_date"),
            obj.optString("nav_date"),
            obj.optString("navDate"),
            obj.optString("date"),
            obj.optString("updatedAt"),
            navObj?.optString("date"),
            navObj?.optString("nav_date"),
            navObj?.optString("navDate"),
            latestObj?.optString("date"),
            latestObj?.optString("nav_date"),
            latestObj?.optString("navDate"),
            lastNavObj?.optString("date"),
            lastNavObj?.optString("nav_date"),
            lastNavObj?.optString("navDate")
        )
        // Strict: never forge today's date when date is missing or invalid
        val parsedValuationDay = parseValuationDateMillisOrNull(dateStr) ?: 0L
        val resolvedProvSource = normalizeFeedSourceIdentity(
            embeddedSource = firstNonBlank(
                obj.optString("source"),
                navObj?.optString("source"),
                latestObj?.optString("source"),
                lastNavObj?.optString("source")
            ),
            endpointOrigin = defaultProviderSource,
            snapshotSource = source,
            adapterProviderId = providerId
        )

        val validQuoteNav = navRaw?.takeIf { it.isFinite() && it > 0.0 }
        val validQuoteDate = parsedValuationDay.takeIf { it > 0L }

        val dirEntry = MutualFundDirectoryEntry(
            productCode = productCode,
            isinCode = isin,
            externalId = externalId ?: bibitId ?: bareksaId ?: makmurId ?: kontanId,
            name = name,
            manager = manager,
            latestNav = if (validQuoteNav != null && validQuoteDate != null) validQuoteNav else null,
            valuationDateMillis = if (validQuoteNav != null && validQuoteDate != null) validQuoteDate else 0L,
            bibitId = bibitId,
            bareksaId = bareksaId,
            makmurId = makmurId,
            kontanId = kontanId,
            ojkCode = ojkCode,
            otherNames = otherNames,
            fundType = fundType,
            isSharia = isSharia,
            currency = currency,
            supportedProviderIds = listOf(providerId),
            ojkName = ojkName,
            providerSource = resolvedProvSource,
            isLiveQuote = true
        )
        val quote = if (validQuoteNav != null && validQuoteDate != null) {
            MutualFundNavQuote(
                productCode = productCode,
                isinCode = isin,
                externalId = dirEntry.externalId,
                productName = name,
                managerName = manager,
                nav = validQuoteNav,
                valuationDateMillis = validQuoteDate,
                source = source,
                bibitId = bibitId,
                bareksaId = bareksaId,
                makmurId = makmurId,
                kontanId = kontanId,
                ojkCode = ojkCode,
                fundType = fundType,
                isSharia = isSharia,
                providerId = providerId,
                ojkName = ojkName,
                currency = currency,
                providerSource = resolvedProvSource
            )
        } else null
        return quote to dirEntry
    }

    /**
     * Parses `risan/reksadana-id` master `data/funds.csv`, `data/bibit/funds.csv`, `data/kontan/funds.csv`,
     * or any header-based CSV directory while keeping Product Name, OJK Name, Product Code, ISIN, and
     * external provider IDs strictly separated.
     */
    fun parseDirectoryCsvStrict(
        csvText: String,
        source: SnapshotSource = SnapshotSource.COMMUNITY_FEED,
        providerId: String = "reksadana_id",
        nowMillis: Long = System.currentTimeMillis(),
        defaultProviderSource: String? = null
    ): ProviderFetchResult<Pair<List<MutualFundNavQuote>, List<MutualFundDirectoryEntry>>> {
        val lines = csvText.removePrefix("\uFEFF")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
        if (lines.isEmpty()) {
            return ProviderFetchResult.Failure(
                MutualFundSyncStatus.PARSE_ERROR,
                "Empty CSV feed",
                diagnosticStatus = MutualFundSyncStatus.RESPONSE_PARSE_ERROR
            )
        }
        val firstLower = lines.first().lowercase(Locale.ROOT)
        if (firstLower.startsWith("<!doctype") || firstLower.startsWith("<html") || firstLower.startsWith("<head")) {
            return ProviderFetchResult.Failure(
                MutualFundSyncStatus.PARSE_ERROR,
                "Unexpected HTML instead of CSV",
                diagnosticStatus = MutualFundSyncStatus.RESPONSE_PARSE_ERROR
            )
        }
        val delimiter = detectCsvDelimiter(lines.first())
        val headers = splitCsvLine(lines.first(), delimiter).map {
            it.removePrefix("\uFEFF").lowercase(Locale.ROOT).trim()
        }
        val colIdx = headers.withIndex().associate { (i, h) -> h to i }

        val hasRecognizedHeader = colIdx.keys.any {
            it in setOf(
                "id", "current_id", "name", "fund_name", "productcode", "product_code",
                "isin", "ojk", "symbol", "bibit_symbol", "kontan_id",
                "last_nav", "last_nav_date", "nav_date", "navdate"
            )
        }
        if (!hasRecognizedHeader) {
            return ProviderFetchResult.Failure(
                MutualFundSyncStatus.PARSE_ERROR,
                "Unrecognized CSV directory headers",
                diagnosticStatus = MutualFundSyncStatus.RESPONSE_PARSE_ERROR
            )
        }

        val entries = mutableListOf<MutualFundDirectoryEntry>()
        val quotes = mutableListOf<MutualFundNavQuote>()
        for (lineIdx in 1 until lines.size) {
            val cols = splitCsvLine(lines[lineIdx], delimiter)
            if (cols.isEmpty()) continue
            fun col(vararg aliases: String): String? {
                for (a in aliases) {
                    val idx = colIdx[a] ?: continue
                    val value = cols.getOrNull(idx)?.trim().orEmpty()
                    if (value.isNotEmpty() && !value.equals("null", ignoreCase = true)) return value
                }
                return null
            }

            val idVal = col("current_id", "id", "slug", "external_id", "externalid")
            val bibit = col("bibit", "bibit_id", "symbol", "bibit_symbol")
            val bareksa = col("bareksa", "bareksa_id")
            val makmur = col("makmur", "makmur_id")
            val kontan = col("kontan", "kontan_id")

            val name = col("name", "fund_name", "fundname", "product_name", "productname") ?: continue
            val rawOjk = col("ojk", "ojk_code", "ojkcode")
            val ojkCode = sanitizeProductCodeCandidate(rawOjk, name, idVal)
            val ojkName = col("ojk_name", "ojkname") ?: rawOjk?.takeIf { ojkCode == null }

            val isin = col("isin", "isin_code", "isincode")?.uppercase(Locale.ROOT)
                ?.takeIf { MutualFundMatcher.isValidIsinFormat(it) }
            val explicitCode = col("product_code", "productcode", "code")
                ?.let { sanitizeProductCodeCandidate(it, name, idVal) }

            val productCode = explicitCode ?: ojkCode
            val resolvedExtId = idVal
                ?: splitPlatformIds(bibit).firstOrNull()
                ?: splitPlatformIds(kontan).firstOrNull()
                ?: splitPlatformIds(bareksa).firstOrNull()
                ?: splitPlatformIds(makmur).firstOrNull()

            if (productCode == null && isin == null && resolvedExtId == null) {
                continue
            }

            val manager = col("manager", "investment_manager", "fund_manager", "mi").orEmpty()
            val otherNamesRaw = col("other_names", "aliases").orEmpty()
            val otherNames = otherNamesRaw.split("|").map { it.trim() }.filter { it.isNotEmpty() }

            val shariaCol = col("sharia", "is_sharia", "syariah").orEmpty().lowercase(Locale.ROOT)
            val isSharia = shariaCol in setOf("true", "1", "yes", "ya", "syariah", "sharia") ||
                name.contains("syariah", true) || name.contains("sharia", true)
            val fundType = MutualFundMatcher.inferFundType(col("type", "fund_type", "category"), isSharia, name)
            val currency = col("currency")?.uppercase(Locale.ROOT) ?: "IDR"

            val navVal = col("nav", "nab", "latest_nav", "last_nav", "price")
                ?.let { LocaleNumberParser.parseDoubleAmount(it) }
                ?.takeIf { it.isFinite() && it > 0.0 }
            val dateMillis = parseValuationDateMillisOrNull(
                col("valuation_date", "valuationdate", "last_nav_date", "nav_date", "navdate", "date")
            ) ?: 0L
            val rowProvSource = col("source", "provider")
                ?: defaultProviderSource
                ?: defaultOriginForAdapter(source, providerId)

            val hasValidQuote = navVal != null && navVal > 0.0 && dateMillis > 0L

            entries.add(
                MutualFundDirectoryEntry(
                    productCode = productCode,
                    isinCode = isin,
                    externalId = resolvedExtId,
                    name = name,
                    manager = manager,
                    latestNav = if (hasValidQuote) navVal else null,
                    valuationDateMillis = if (hasValidQuote) dateMillis else 0L,
                    bibitId = bibit,
                    bareksaId = bareksa,
                    makmurId = makmur,
                    kontanId = kontan,
                    ojkCode = ojkCode,
                    otherNames = otherNames,
                    fundType = fundType,
                    isSharia = isSharia,
                    currency = currency,
                    supportedProviderIds = listOf(providerId),
                    ojkName = ojkName,
                    providerSource = rowProvSource,
                    isLiveQuote = true
                )
            )

            if (hasValidQuote && navVal != null) {
                quotes.add(
                    MutualFundNavQuote(
                        productCode = productCode,
                        isinCode = isin,
                        externalId = resolvedExtId,
                        productName = name,
                        managerName = manager,
                        nav = navVal,
                        valuationDateMillis = dateMillis,
                        source = source,
                        bibitId = bibit,
                        bareksaId = bareksa,
                        makmurId = makmur,
                        kontanId = kontan,
                        ojkCode = ojkCode,
                        fundType = fundType,
                        isSharia = isSharia,
                        providerId = providerId,
                        ojkName = ojkName,
                        currency = currency,
                        providerSource = rowProvSource
                    )
                )
            }
        }
        return ProviderFetchResult.Success(quotes to entries, nowMillis)
    }

    /**
     * Parses a per-fund historical NAV CSV (e.g., documented `date,nav,source` or `date,nav`)
     * enforcing 6-tier intra-CSV same-date ranking and >0.05% divergence conflict rejection.
     */
    fun parsePerFundNavCsvStrict(
        csvText: String,
        entry: MutualFundDirectoryEntry,
        source: SnapshotSource = SnapshotSource.COMMUNITY_FEED,
        providerId: String = "reksadana_id",
        nowMillis: Long = System.currentTimeMillis(),
        defaultProviderSource: String? = null
    ): ProviderFetchResult<MutualFundNavQuote> {
        val lines = csvText.removePrefix("\uFEFF")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
        if (lines.isEmpty()) {
            return ProviderFetchResult.Failure(
                MutualFundSyncStatus.PARSE_ERROR,
                "Empty per-fund NAV CSV",
                diagnosticStatus = MutualFundSyncStatus.RESPONSE_PARSE_ERROR
            )
        }
        val firstLower = lines.first().lowercase(Locale.ROOT)
        if (firstLower.startsWith("<!doctype") || firstLower.startsWith("<html")) {
            return ProviderFetchResult.Failure(
                MutualFundSyncStatus.PARSE_ERROR,
                "HTML returned instead of NAV CSV",
                diagnosticStatus = MutualFundSyncStatus.RESPONSE_PARSE_ERROR
            )
        }
        val delimiter = detectCsvDelimiter(lines.first())
        val firstCols = splitCsvLine(lines.first(), delimiter).map {
            it.removePrefix("\uFEFF").lowercase(Locale.ROOT).trim()
        }
        val dateIdx = firstCols.indexOfFirst { it in setOf("date", "nav_date", "navdate", "valuation_date", "valuationdate", "timestamp") }.let { if (it >= 0) it else 0 }
        val navIdx = firstCols.indexOfFirst { it in setOf("nav", "nab", "price", "value") }.let { if (it >= 0) it else 1 }
        val hasHeader = firstCols.any { it in setOf("date", "nav_date", "navdate", "valuation_date", "nav", "nab", "price", "value", "source", "nav_adjusted") }
        val explicitSourceIdx = firstCols.indexOfFirst { it in setOf("source", "provider", "origin") }
        val sourceIdx = when {
            hasHeader -> explicitSourceIdx // -1 if CSV header is e.g. date,nav,nav_adjusted (never misread numeric col 2 as source)
            else -> 2
        }
        val startIndex = if (hasHeader) 1 else 0

        data class ParsedNavRow(
            val dateVal: Long,
            val navVal: Double,
            val rowSource: String?,
            val tier: NavSourceTier
        )

        val validRows = mutableListOf<ParsedNavRow>()
        var sawMalformedRow = false
        for (i in startIndex until lines.size) {
            val cols = splitCsvLine(lines[i], delimiter)
            if (cols.size < 2) continue
            val rawDate = cols.getOrNull(dateIdx)
            val dateVal = parseValuationDateMillisOrNull(rawDate)
            val rawNavStr = cols.getOrNull(navIdx).orEmpty()
            val navVal = LocaleNumberParser.parseDoubleAmount(rawNavStr)
            if (dateVal == null || navVal == null || !navVal.isFinite() || navVal <= 0.0) {
                sawMalformedRow = true
                continue
            }
            val (_, validationErr) = NavResolutionPolicy.validateQuoteBasics(navVal, dateVal, nowMillis)
            if (validationErr != null) {
                // Reject if the CSV tries to inject an out-of-range/future NAV date
                return ProviderFetchResult.Failure(
                    MutualFundSyncStatus.PARSE_ERROR,
                    validationErr,
                    diagnosticStatus = MutualFundSyncStatus.INVALID_NAV
                )
            }
            val rawCsvSource = if (sourceIdx >= 0) {
                cols.getOrNull(sourceIdx)
                    ?.trim()
                    ?.takeIf { candidate ->
                        candidate.isNotEmpty() &&
                            !candidate.equals("null", ignoreCase = true) &&
                            candidate.toDoubleOrNull() == null &&
                            LocaleNumberParser.parseDoubleAmount(candidate) == null
                    }
            } else null

            val parsedSource = normalizeFeedSourceIdentity(
                embeddedSource = rawCsvSource,
                endpointOrigin = defaultProviderSource,
                snapshotSource = source,
                adapterProviderId = providerId
            )
            val tier = NavResolutionPolicy.classifyTier(source, parsedSource)
            validRows.add(ParsedNavRow(dateVal, navVal, parsedSource, tier))
        }

        if (validRows.isEmpty()) {
            val msg = if (sawMalformedRow) "Invalid NAV or valuation date in CSV" else "No valid NAV rows found in CSV"
            val diag = if (sawMalformedRow) MutualFundSyncStatus.INVALID_NAV else MutualFundSyncStatus.RESPONSE_PARSE_ERROR
            return ProviderFetchResult.Failure(MutualFundSyncStatus.PARSE_ERROR, msg, diagnosticStatus = diag)
        }

        val maxDate = validRows.maxOf { it.dateVal }
        val rowsOnMaxDate = validRows.filter { it.dateVal == maxDate }
        val highestRank = rowsOnMaxDate.maxOf { it.tier.rank }
        val topTierRows = rowsOnMaxDate.filter { it.tier.rank == highestRank }

        // Order-independent same-date >0.05% divergence conflict check
        if (!NavResolutionPolicy.areAllValuesConsistent(topTierRows.map { it.navVal })) {
            return ProviderFetchResult.Failure(
                MutualFundSyncStatus.SOURCE_CONFLICT,
                "Conflicting same-date NAV observations (>0.05%) in CSV response"
            )
        }
        val winning = topTierRows.sortedBy { it.rowSource.orEmpty() }.first()

        return ProviderFetchResult.Success(
            MutualFundNavQuote(
                productCode = entry.productCode,
                isinCode = entry.isinCode,
                externalId = entry.externalId,
                productName = entry.name,
                managerName = entry.manager,
                nav = winning.navVal,
                valuationDateMillis = winning.dateVal,
                source = source,
                bibitId = entry.bibitId,
                bareksaId = entry.bareksaId,
                makmurId = entry.makmurId,
                kontanId = entry.kontanId,
                ojkCode = entry.ojkCode,
                fundType = entry.fundType,
                isSharia = entry.isSharia,
                providerId = providerId,
                ojkName = entry.ojkName,
                currency = entry.currency,
                providerSource = winning.rowSource
            ),
            nowMillis
        )
    }

    /**
     * Parses CSV lines in standard `productCode,valuationDate,nav[,productName]` format
     * OR header-mapped bulk CSV formats (`isin`, `external_id`, `product_code`, `nav`, `date`, ...).
     */
    fun parseCsvFeed(
        csvText: String,
        source: SnapshotSource = SnapshotSource.CSV_IMPORT,
        nowMillis: Long = System.currentTimeMillis()
    ): List<MutualFundNavQuote> {
        val lines = csvText.removePrefix("\uFEFF")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
        if (lines.isEmpty()) return emptyList()

        val firstDelimiter = detectCsvDelimiter(lines.first())
        val firstCols = splitCsvLine(lines.first(), firstDelimiter)
        val firstLower = firstCols.map { it.removePrefix("\uFEFF").lowercase(Locale.ROOT) }
        val isNamedHeader = firstLower.any {
            it in setOf(
                "isin", "external_id", "externalid", "ojk", "manager", "investment_manager",
                "other_names", "launch_date", "type", "sharia", "symbol", "bibit_symbol", "kontan_id"
            )
        } && firstLower.any { it in setOf("nav", "nab", "latest_nav", "last_nav", "price") }

        if (isNamedHeader) {
            return when (val parsed = parseDirectoryCsvStrict(csvText, source, source.name, nowMillis)) {
                is ProviderFetchResult.Success -> parsed.value.first
                is ProviderFetchResult.Failure -> emptyList()
            }
        }

        val result = mutableListOf<MutualFundNavQuote>()
        for (line in lines) {
            val delimiter = detectCsvDelimiter(line)
            val cols = splitCsvLine(line, delimiter)
            if (cols.size < 3) continue
            val firstUpper = cols[0].uppercase(Locale.ROOT)
            if (firstUpper in setOf("PRODUCTCODE", "PRODUCT_CODE", "CODE", "ISIN", "FUND_CODE", "EXTERNAL_ID")) {
                continue
            }
            val codeOrIsin = firstUpper.takeIf { it.isNotEmpty() } ?: continue
            val dateVal = parseValuationDateMillisOrNull(cols[1]) ?: continue
            val navVal = LocaleNumberParser.parseDoubleAmount(cols[2])
            val productName = cols.getOrElse(3) { "" }
            if (navVal != null && navVal.isFinite() && navVal > 0.0) {
                val isIsin = MutualFundMatcher.isValidIsinFormat(codeOrIsin)
                val cleanProdCode = if (isIsin) null else sanitizeProductCodeCandidate(codeOrIsin, productName, null)
                result.add(
                    MutualFundNavQuote(
                        productCode = cleanProdCode,
                        isinCode = if (isIsin) codeOrIsin else null,
                        externalId = codeOrIsin,
                        productName = productName,
                        managerName = cols.getOrElse(4) { "" },
                        nav = navVal,
                        valuationDateMillis = dateVal,
                        source = source
                    )
                )
            }
        }
        return result
    }

    private fun readPlatformFieldWithSources(
        obj: JSONObject,
        sourcesObj: JSONObject?,
        vararg keys: String
    ): String? {
        return readPlatformField(obj, *keys)
            ?: sourcesObj?.let { readPlatformField(it, *keys) }
    }

    private fun readPlatformField(obj: JSONObject, vararg keys: String): String? {
        for (k in keys) {
            if (!obj.has(k) || obj.isNull(k)) continue
            val arr = obj.optJSONArray(k)
            if (arr != null) {
                val joined = buildList {
                    for (idx in 0 until arr.length()) {
                        val v = arr.optString(idx, "").trim()
                        if (v.isNotEmpty() && !v.equals("null", ignoreCase = true)) add(v)
                    }
                }.joinToString(" ")
                if (joined.isNotEmpty()) return joined
            } else {
                val s = obj.optString(k, "").trim()
                if (s.isNotEmpty() && !s.equals("null", ignoreCase = true)) return s
            }
        }
        return null
    }

    /**
     * Normalizes provider/source identity so verified endpoint origins control transport provenance
     * while preventing unverified or numeric CSV columns (such as `nav_adjusted` or `"manual"`)
     * from altering priority tiers.
     */
    fun normalizeFeedSourceIdentity(
        embeddedSource: String?,
        endpointOrigin: String?,
        snapshotSource: SnapshotSource,
        adapterProviderId: String
    ): String? {
        if (snapshotSource == SnapshotSource.CUSTOM_URL) return "custom_url"
        val cleanEndpoint = NavResolutionPolicy.sanitizeCanonicalOriginToken(endpointOrigin)
        val cleanEmbedded = NavResolutionPolicy.sanitizeCanonicalOriginToken(embeddedSource)
        return when {
            // Preserve lower-precision bareksa-monthly classification when explicitly declared
            cleanEmbedded == "bareksa-monthly" -> "bareksa-monthly"
            cleanEndpoint != null -> cleanEndpoint
            cleanEmbedded != null -> cleanEmbedded
            else -> defaultOriginForAdapter(snapshotSource, adapterProviderId)
        }
    }

    private fun defaultOriginForAdapter(source: SnapshotSource, providerId: String): String? {
        return when (source) {
            SnapshotSource.COMMUNITY_FEED ->
                NavResolutionPolicy.sanitizeCanonicalOriginToken(providerId) ?: "reksadana_id"
            SnapshotSource.CUSTOM_URL -> "custom_url"
            else -> null
        }
    }

    private fun readAnyFiniteDoubleAlias(obj: JSONObject, vararg keys: String): Double? {
        for (k in keys) {
            if (!obj.has(k) || obj.isNull(k)) continue
            val raw = obj.opt(k)
            if (raw is JSONObject || raw is JSONArray) continue
            val d = obj.optDouble(k, Double.NaN)
            if (d.isFinite()) return d
            val s = obj.optString(k, "").trim()
            val parsed = LocaleNumberParser.parseDoubleAmount(s)
            if (parsed != null && parsed.isFinite()) return parsed
        }
        return null
    }

    private fun readDoubleAlias(obj: JSONObject, vararg keys: String): Double? {
        for (k in keys) {
            if (obj.has(k) && !obj.isNull(k)) {
                val d = obj.optDouble(k, Double.NaN)
                if (d.isFinite() && d > 0.0) return d
                val s = obj.optString(k, "")
                val parsed = LocaleNumberParser.parseDoubleAmount(s)
                if (parsed != null && parsed.isFinite() && parsed > 0.0) return parsed
            }
        }
        return null
    }

    private fun firstNonBlank(vararg values: String?): String? {
        for (v in values) {
            val clean = v?.trim().orEmpty()
            if (clean.isNotEmpty() && !clean.equals("null", ignoreCase = true)) return clean
        }
        return null
    }

    private fun detectCsvDelimiter(line: String): Char {
        var semicolons = 0
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                !inQuotes && ch == ';' -> semicolons++
            }
        }
        return if (semicolons >= 2) ';' else ','
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val cols = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    cols.add(current.toString().trim())
                    current.setLength(0)
                }
                else -> current.append(ch)
            }
            i++
        }
        cols.add(current.toString().trim())
        return cols
    }

    fun matchQuoteForHolding(
        holding: MutualFundHoldingEntity,
        quotes: List<MutualFundNavQuote>
    ): MutualFundNavQuote? = MutualFundMatcher.matchQuoteForHolding(holding, quotes)

    fun hasValidIdentifiers(holding: MutualFundHoldingEntity): Boolean =
        MutualFundMatcher.hasValidIdentifiers(holding)
}
