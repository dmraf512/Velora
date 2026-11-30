package com.example.data.remote

import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundSyncStatus
import com.example.data.model.SnapshotSource
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * Versioned, backward-compatible multi-platform identifier codec stored in
 * `mutual_fund_holdings.externalProviderId` without breaking single-slug or legacy IDs.
 *
 * Format when sub-platform IDs are stored:
 *   `v1|slug=<slug>|bibit=<id1,id2>|kontan=<id>|bareksa=<id>|makmur=<id>`
 * Format when only a bare primary slug/ID is stored:
 *   `<slug>` (preserved verbatim for 100% legacy compatibility)
 */
object PlatformIdentifierCodec {
    private const val PREFIX = "v1|"

    data class DecodedIdentifiers(
        val slug: String? = null,
        val bibitIds: List<String> = emptyList(),
        val kontanIds: List<String> = emptyList(),
        val bareksaIds: List<String> = emptyList(),
        val makmurIds: List<String> = emptyList(),
        val legacyTokens: List<String> = emptyList()
    ) {
        fun allTokens(): List<String> = buildList {
            slug?.let { add(it) }
            addAll(bibitIds)
            addAll(kontanIds)
            addAll(bareksaIds)
            addAll(makmurIds)
            addAll(legacyTokens)
        }.map { it.trim() }.filter { it.isNotEmpty() }.distinct()

        fun primaryForDisplay(): String? =
            slug?.takeIf { it.isNotBlank() }
                ?: bibitIds.firstOrNull()
                ?: kontanIds.firstOrNull()
                ?: bareksaIds.firstOrNull()
                ?: makmurIds.firstOrNull()
                ?: legacyTokens.firstOrNull()
    }

    fun isEncodedV1(raw: String?): Boolean = raw?.trim()?.startsWith(PREFIX) == true

    fun encode(
        slug: String?,
        bibit: String? = null,
        kontan: String? = null,
        bareksa: String? = null,
        makmur: String? = null
    ): String? {
        val cleanSlug = slug?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        val bibitList = splitPlainList(bibit)
        val kontanList = splitPlainList(kontan)
        val bareksaList = splitPlainList(bareksa)
        val makmurList = splitPlainList(makmur)

        if (bibitList.isEmpty() && kontanList.isEmpty() && bareksaList.isEmpty() && makmurList.isEmpty()) {
            return cleanSlug
        }
        val parts = mutableListOf<String>()
        if (cleanSlug != null) parts.add("slug=$cleanSlug")
        if (bibitList.isNotEmpty()) parts.add("bibit=${bibitList.joinToString(",")}")
        if (kontanList.isNotEmpty()) parts.add("kontan=${kontanList.joinToString(",")}")
        if (bareksaList.isNotEmpty()) parts.add("bareksa=${bareksaList.joinToString(",")}")
        if (makmurList.isNotEmpty()) parts.add("makmur=${makmurList.joinToString(",")}")
        if (parts.isEmpty()) return null
        return PREFIX + parts.joinToString("|")
    }

    fun decode(raw: String?): DecodedIdentifiers {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty() || clean.equals("null", ignoreCase = true)) {
            return DecodedIdentifiers()
        }
        if (clean.startsWith(PREFIX)) {
            var slug: String? = null
            val bibit = mutableListOf<String>()
            val kontan = mutableListOf<String>()
            val bareksa = mutableListOf<String>()
            val makmur = mutableListOf<String>()
            val extra = mutableListOf<String>()
            clean.removePrefix(PREFIX)
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { segment ->
                    val eqIdx = segment.indexOf('=')
                    if (eqIdx <= 0) {
                        extra.addAll(splitPlainList(segment))
                    } else {
                        val key = segment.substring(0, eqIdx).trim().lowercase(Locale.ROOT)
                        val value = segment.substring(eqIdx + 1).trim()
                        val values = splitPlainList(value)
                        when (key) {
                            "slug", "id" -> slug = values.firstOrNull()
                            "bibit" -> bibit.addAll(values)
                            "kontan" -> kontan.addAll(values)
                            "bareksa" -> bareksa.addAll(values)
                            "makmur" -> makmur.addAll(values)
                            else -> extra.addAll(values)
                        }
                    }
                }
            return DecodedIdentifiers(
                slug = slug,
                bibitIds = bibit.distinct(),
                kontanIds = kontan.distinct(),
                bareksaIds = bareksa.distinct(),
                makmurIds = makmur.distinct(),
                legacyTokens = extra.distinct()
            )
        }

        val tokens = splitPlainList(clean)
        val inferredSlug = if (tokens.size == 1) tokens.first() else null
        return DecodedIdentifiers(
            slug = inferredSlug,
            legacyTokens = tokens
        )
    }

    fun displayPrimaryId(raw: String?): String? = decode(raw).primaryForDisplay()

    fun summaryForDetails(raw: String?): String? {
        val decoded = decode(raw)
        if (!isEncodedV1(raw)) return raw?.trim()?.takeIf { it.isNotEmpty() }
        val extras = buildList {
            if (decoded.bibitIds.isNotEmpty()) add("Bibit: ${decoded.bibitIds.joinToString(",")}")
            if (decoded.kontanIds.isNotEmpty()) add("Kontan: ${decoded.kontanIds.joinToString(",")}")
            if (decoded.bareksaIds.isNotEmpty()) add("Bareksa: ${decoded.bareksaIds.joinToString(",")}")
            if (decoded.makmurIds.isNotEmpty()) add("Makmur: ${decoded.makmurIds.joinToString(",")}")
        }
        val base = decoded.slug
        return when {
            base != null && extras.isNotEmpty() -> "$base (${extras.joinToString(" • ")})"
            base != null -> base
            extras.isNotEmpty() -> extras.joinToString(" • ")
            else -> null
        }
    }

    private fun splitPlainList(raw: String?): List<String> {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty() || clean.equals("null", ignoreCase = true)) return emptyList()
        return clean.split(Regex("[\\s,;]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            .distinct()
    }
}

enum class NavSourceTier(val rank: Int) {
    UNKNOWN_LEGACY_PROVIDER(0),
    TRANSACTION(1),
    BAREKSA_MONTHLY(2),
    DAILY_PROVIDER(3),
    CUSTOM_URL(4),
    CSV_IMPORT(5),
    MANUAL(6)
}

sealed class NavResolutionDecision {
    data class Apply(
        val finalStatus: MutualFundSyncStatus,
        val normalizedValuationDayMillis: Long,
        val resolvedProviderSource: String?,
        val message: String
    ) : NavResolutionDecision()

    data class Reject(
        val status: MutualFundSyncStatus,
        val message: String
    ) : NavResolutionDecision()
}

/**
 * Deterministic 6-tier same-date priority, quote safety validation,
 * >0.05% divergence conflict policy, and legacy migration provenance rules.
 */
object NavResolutionPolicy {
    const val SAME_DATE_TOLERANCE_RATIO = 0.0005 // 0.05%
    const val ONE_DAY_MS = 86_400_000L

    private val jakartaTz: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")

    val minValidValuationDayMillis: Long by lazy {
        Calendar.getInstance(jakartaTz).apply {
            set(1990, Calendar.JANUARY, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private val allowedCommunityProviderTokens = setOf(
        "bibit", "bareksa", "bareksa-monthly", "bareksa_monthly",
        "kontan", "makmur", "ksei", "ojk", "reksadana_id", "risanb",
        "infovesta", "pasardana"
    )

    fun sanitizeCanonicalOriginToken(raw: String?): String? {
        val norm = raw?.trim()?.lowercase(Locale.ROOT)?.takeIf {
            it.isNotEmpty() && !it.equals("null", ignoreCase = true)
        } ?: return null
        if (norm.toDoubleOrNull() != null) return null
        return when {
            norm == "bareksa-monthly" || norm == "bareksa_monthly" -> "bareksa-monthly"
            norm in allowedCommunityProviderTokens -> norm
            else -> null
        }
    }

    fun normalizeProviderSource(source: SnapshotSource, rawProviderSource: String?): String? {
        val clean = rawProviderSource?.trim()?.lowercase(Locale.ROOT)?.takeIf {
            it.isNotEmpty() && !it.equals("null", ignoreCase = true) && it.toDoubleOrNull() == null
        }
        return when (source) {
            SnapshotSource.MANUAL, SnapshotSource.CSV_IMPORT, SnapshotSource.TRANSACTION, SnapshotSource.YAHOO_FINANCE -> clean
            SnapshotSource.CUSTOM_URL -> "custom_url"
            SnapshotSource.COMMUNITY_FEED -> sanitizeCanonicalOriginToken(clean)
        }
    }

    fun classifyTier(source: SnapshotSource, providerSource: String?): NavSourceTier {
        val norm = providerSource?.trim()?.lowercase(Locale.ROOT)?.takeIf {
            it.isNotEmpty() && !it.equals("null", ignoreCase = true)
        }
        return when (source) {
            SnapshotSource.MANUAL -> NavSourceTier.MANUAL
            SnapshotSource.CSV_IMPORT -> NavSourceTier.CSV_IMPORT
            SnapshotSource.CUSTOM_URL -> NavSourceTier.CUSTOM_URL
            SnapshotSource.TRANSACTION -> NavSourceTier.TRANSACTION
            SnapshotSource.YAHOO_FINANCE -> NavSourceTier.DAILY_PROVIDER
            SnapshotSource.COMMUNITY_FEED -> when {
                norm == null -> NavSourceTier.UNKNOWN_LEGACY_PROVIDER
                norm == "bareksa-monthly" || norm == "bareksa_monthly" ->
                    NavSourceTier.BAREKSA_MONTHLY
                norm in allowedCommunityProviderTokens -> NavSourceTier.DAILY_PROVIDER
                else -> NavSourceTier.UNKNOWN_LEGACY_PROVIDER
            }
        }
    }

    fun areValuesConsistent(navA: Double, navB: Double): Boolean {
        if (!navA.isFinite() || !navB.isFinite() || navA <= 0.0 || navB <= 0.0) return false
        val denom = maxOf(navA, navB)
        return abs(navA - navB) / denom <= SAME_DATE_TOLERANCE_RATIO
    }

    fun areAllValuesConsistent(values: List<Double>): Boolean {
        val valid = values.filter { it.isFinite() && it > 0.0 }
        if (valid.size <= 1) return valid.size == values.size
        val minVal = valid.min()
        val maxVal = valid.max()
        return areValuesConsistent(minVal, maxVal)
    }

    fun validateQuoteBasics(
        nav: Double,
        valuationDateMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Long, String?> {
        if (!nav.isFinite() || nav <= 0.0) {
            return 0L to "NAV value must be finite and greater than 0"
        }
        if (valuationDateMillis <= 0L) {
            return 0L to "Missing or invalid valuation date"
        }
        val normalizedDay = MutualFundNavParser.normalizeDayMillis(valuationDateMillis)
        val todayDay = MutualFundNavParser.normalizeDayMillis(nowMillis)
        if (normalizedDay < minValidValuationDayMillis) {
            return 0L to "Valuation date is earlier than 1990-01-01"
        }
        if (normalizedDay > todayDay + ONE_DAY_MS) {
            return 0L to "Valuation date is in the future beyond allowed tolerance"
        }
        return normalizedDay to null
    }

    fun resolveForHolding(
        existingHolding: MutualFundHoldingEntity,
        incomingNav: Double,
        incomingValuationDateMillis: Long,
        incomingSource: SnapshotSource,
        incomingProviderSource: String?,
        nowMillis: Long = System.currentTimeMillis(),
        staleThresholdDays: Int = 10
    ): NavResolutionDecision {
        val (incomingDay, validationErr) = validateQuoteBasics(
            nav = incomingNav,
            valuationDateMillis = incomingValuationDateMillis,
            nowMillis = nowMillis
        )
        if (validationErr != null) {
            return NavResolutionDecision.Reject(MutualFundSyncStatus.PARSE_ERROR, validationErr)
        }

        val todayDay = MutualFundNavParser.normalizeDayMillis(nowMillis)
        val maxNormalAgeMs = staleThresholdDays.coerceAtLeast(1).toLong() * ONE_DAY_MS
        val isDelayedFeed = incomingSource in setOf(SnapshotSource.COMMUNITY_FEED, SnapshotSource.CUSTOM_URL) &&
            (todayDay - incomingDay) > maxNormalAgeMs

        val storedSource = runCatching {
            SnapshotSource.valueOf(existingHolding.navSource.uppercase(Locale.ROOT))
        }.getOrDefault(SnapshotSource.TRANSACTION)

        val storedDay = if (existingHolding.valuationDateMillis > 0L) {
            MutualFundNavParser.normalizeDayMillis(existingHolding.valuationDateMillis)
        } else 0L

        val storedTier = classifyTier(storedSource, existingHolding.providerSource)
        val resolvedIncomingProv = normalizeProviderSource(incomingSource, incomingProviderSource)
        val incomingTier = classifyTier(incomingSource, resolvedIncomingProv)

        if (storedDay > 0L && incomingDay < storedDay) {
            // Allow T-1 published quote only when superseding an initial TRANSACTION buy estimate within threshold
            val isInitialTxSettlement = storedSource == SnapshotSource.TRANSACTION &&
                incomingTier != NavSourceTier.MANUAL &&
                !isDelayedFeed &&
                (storedDay - incomingDay) <= maxNormalAgeMs
            if (!isInitialTxSettlement) {
                return NavResolutionDecision.Reject(
                    status = MutualFundSyncStatus.STALE_DATA,
                    message = "Incoming NAV date is older than stored valuation date; stored NAV retained"
                )
            }
            return NavResolutionDecision.Apply(
                finalStatus = MutualFundSyncStatus.SUCCESS,
                normalizedValuationDayMillis = incomingDay,
                resolvedProviderSource = resolvedIncomingProv,
                message = "Applied latest published settlement NAV"
            )
        }

        if (storedDay == 0L || incomingDay > storedDay) {
            val status = if (isDelayedFeed) MutualFundSyncStatus.DELAYED_NAV else MutualFundSyncStatus.SUCCESS
            val msg = if (isDelayedFeed) {
                "Applied newer NAV with valuation date older than $staleThresholdDays days"
            } else {
                "NAV updated to newer valuation date"
            }
            return NavResolutionDecision.Apply(
                finalStatus = status,
                normalizedValuationDayMillis = incomingDay,
                resolvedProviderSource = resolvedIncomingProv,
                message = msg
            )
        }

        // Same valuation date (incomingDay == storedDay): enforce 6-tier source priority & conflict policy
        if (incomingTier == NavSourceTier.MANUAL) {
            return NavResolutionDecision.Apply(
                finalStatus = MutualFundSyncStatus.SUCCESS,
                normalizedValuationDayMillis = incomingDay,
                resolvedProviderSource = resolvedIncomingProv,
                message = "Manual NAV override applied"
            )
        }

        if (storedTier == NavSourceTier.UNKNOWN_LEGACY_PROVIDER) {
            return NavResolutionDecision.Reject(
                status = MutualFundSyncStatus.SOURCE_CONFLICT,
                message = "Same-date NAV has unverified legacy provenance; existing NAV preserved"
            )
        }

        if (incomingTier.rank > storedTier.rank) {
            val status = if (isDelayedFeed) MutualFundSyncStatus.DELAYED_NAV else MutualFundSyncStatus.SUCCESS
            return NavResolutionDecision.Apply(
                finalStatus = status,
                normalizedValuationDayMillis = incomingDay,
                resolvedProviderSource = resolvedIncomingProv,
                message = "Upgraded same-date NAV from ${existingHolding.providerSource ?: storedSource.name} to ${resolvedIncomingProv ?: incomingSource.name}"
            )
        }

        if (incomingTier.rank < storedTier.rank) {
            return NavResolutionDecision.Reject(
                status = MutualFundSyncStatus.SOURCE_CONFLICT,
                message = "Existing same-date ${existingHolding.providerSource ?: storedSource.name} NAV takes precedence over ${resolvedIncomingProv ?: incomingSource.name}"
            )
        }

        // Equal tier on same date (e.g., bibit vs kontan, or bibit vs bibit, or bareksa-monthly vs bareksa-monthly)
        if (!areValuesConsistent(existingHolding.currentNav, incomingNav)) {
            return NavResolutionDecision.Reject(
                status = MutualFundSyncStatus.SOURCE_CONFLICT,
                message = "Same-date NAV conflict (>0.05% divergence); existing NAV and provenance preserved"
            )
        }

        val status = if (isDelayedFeed) MutualFundSyncStatus.DELAYED_NAV else MutualFundSyncStatus.SUCCESS
        return NavResolutionDecision.Apply(
            finalStatus = status,
            normalizedValuationDayMillis = incomingDay,
            resolvedProviderSource = existingHolding.providerSource ?: resolvedIncomingProv,
            message = "Same-date NAV verified consistent within 0.05%"
        )
    }
}
