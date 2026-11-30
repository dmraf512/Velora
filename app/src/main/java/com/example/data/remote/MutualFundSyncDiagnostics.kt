package com.example.data.remote

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.util.Locale

enum class ProviderAttemptDecision {
    APPLIED,
    SKIPPED_OUTRANKED,
    REJECTED_STALE,
    REJECTED_CONFLICT,
    REJECTED_INVALID,
    UNAVAILABLE,
    UNVERIFIED
}

data class ProviderAttemptDiagnostic(
    val endpointLabel: String,
    val providerOrigin: String,
    val sanitizedTarget: String,
    val httpCode: Int? = null,
    val candidateNav: Double? = null,
    val candidateValuationDateMillis: Long? = null,
    val decision: ProviderAttemptDecision,
    val reason: String
)

object DiagnosticSanitizer {
    private val secretParamRegex = Regex("([?&])(api_?key|key|token|auth|secret|password|sig)=[^&\\s]*", RegexOption.IGNORE_CASE)
    private val bearerRegex = Regex("Bearer\\s+[A-Za-z0-9._~+/=-]+", RegexOption.IGNORE_CASE)

    fun sanitizeTargetUrl(rawUrl: String): String {
        val clean = rawUrl.trim()
        if (clean.isEmpty()) return ""
        return runCatching {
            val uri = URI(clean)
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            val host = uri.host
            val path = uri.rawPath.orEmpty()
            if (!scheme.isNullOrBlank() && !host.isNullOrBlank()) {
                val portSuffix = if (uri.port > 0) ":${uri.port}" else ""
                "$scheme://$host$portSuffix$path"
            } else {
                clean.substringBefore('?').substringBefore('#')
            }
        }.getOrElse {
            clean.substringBefore('?').substringBefore('#')
        }.let { sanitizeFreeText(it) }
    }

    fun sanitizeFreeText(rawText: String): String {
        return rawText
            .replace(secretParamRegex, "$1$2=REDACTED")
            .replace(bearerRegex, "Bearer REDACTED")
            .take(240)
    }
}

/**
 * Bounded, sanitized per-fund diagnostic snapshot cache stored outside Room v9 so troubleshooting
 * provider attempts never touches database schemas, never stores API keys or query secrets,
 * and caps local retention strictly.
 */
class MutualFundSyncDiagnosticsStore(private val context: Context) {

    companion object {
        const val MAX_CACHED_FUNDS = 25
        const val MAX_ATTEMPTS_PER_FUND = 15
        const val RETENTION_MS = 7L * 24L * 60L * 60L * 1000L
        private const val FILE_NAME = "velora_fund_sync_diagnostics.json"
    }

    private data class StoredRecord(
        val fundId: Long,
        val updatedAtMillis: Long,
        val attempts: List<ProviderAttemptDiagnostic>
    )

    private val storageFile: File
        get() = File(context.filesDir, FILE_NAME)

    @Synchronized
    fun loadAll(nowMillis: Long = System.currentTimeMillis()): Map<Long, List<ProviderAttemptDiagnostic>> {
        val records = loadRecordsInternal(nowMillis)
        return records.associate { it.fundId to it.attempts }
    }

    @Synchronized
    fun recordForFund(
        fundId: Long,
        attempts: List<ProviderAttemptDiagnostic>,
        nowMillis: Long = System.currentTimeMillis()
    ): Map<Long, List<ProviderAttemptDiagnostic>> {
        if (fundId <= 0L) return loadAll(nowMillis)
        val sanitizedAttempts = attempts
            .take(MAX_ATTEMPTS_PER_FUND)
            .map { attempt ->
                attempt.copy(
                    sanitizedTarget = DiagnosticSanitizer.sanitizeTargetUrl(attempt.sanitizedTarget),
                    reason = DiagnosticSanitizer.sanitizeFreeText(attempt.reason)
                )
            }
        val existing = loadRecordsInternal(nowMillis)
            .filterNot { it.fundId == fundId }
            .toMutableList()
        existing.add(
            StoredRecord(
                fundId = fundId,
                updatedAtMillis = nowMillis,
                attempts = sanitizedAttempts
            )
        )
        val bounded = existing
            .sortedByDescending { it.updatedAtMillis }
            .take(MAX_CACHED_FUNDS)
        saveRecordsInternal(bounded)
        return bounded.associate { it.fundId to it.attempts }
    }

    @Synchronized
    fun removeFund(fundId: Long, nowMillis: Long = System.currentTimeMillis()): Map<Long, List<ProviderAttemptDiagnostic>> {
        val remaining = loadRecordsInternal(nowMillis).filterNot { it.fundId == fundId }
        saveRecordsInternal(remaining)
        return remaining.associate { it.fundId to it.attempts }
    }

    private fun loadRecordsInternal(nowMillis: Long): List<StoredRecord> {
        val file = storageFile
        if (!file.exists()) return emptyList()
        return runCatching {
            val raw = file.readText()
            if (raw.isBlank()) return emptyList()
            val root = JSONObject(raw)
            val arr = root.optJSONArray("records") ?: return emptyList()
            val list = mutableListOf<StoredRecord>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val fundId = obj.optLong("fundId", 0L)
                val updatedAt = obj.optLong("updatedAtMillis", 0L)
                if (fundId <= 0L || updatedAt <= 0L) continue
                if (nowMillis - updatedAt > RETENTION_MS) continue
                val attemptsArr = obj.optJSONArray("attempts") ?: JSONArray()
                val attempts = mutableListOf<ProviderAttemptDiagnostic>()
                for (j in 0 until minOf(attemptsArr.length(), MAX_ATTEMPTS_PER_FUND)) {
                    val aObj = attemptsArr.optJSONObject(j) ?: continue
                    val decision = runCatching {
                        ProviderAttemptDecision.valueOf(aObj.optString("decision", "UNAVAILABLE"))
                    }.getOrDefault(ProviderAttemptDecision.UNAVAILABLE)
                    val nav = aObj.optDouble("candidateNav", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
                    val valDate = aObj.optLong("candidateValuationDateMillis", 0L).takeIf { it > 0L }
                    val http = if (aObj.has("httpCode") && !aObj.isNull("httpCode")) {
                        aObj.optInt("httpCode", 0).takeIf { it > 0 }
                    } else null
                    attempts.add(
                        ProviderAttemptDiagnostic(
                            endpointLabel = aObj.optString("endpointLabel", "Provider"),
                            providerOrigin = aObj.optString("providerOrigin", "reksadana_id"),
                            sanitizedTarget = DiagnosticSanitizer.sanitizeTargetUrl(aObj.optString("sanitizedTarget", "")),
                            httpCode = http,
                            candidateNav = nav,
                            candidateValuationDateMillis = valDate,
                            decision = decision,
                            reason = DiagnosticSanitizer.sanitizeFreeText(aObj.optString("reason", ""))
                        )
                    )
                }
                list.add(StoredRecord(fundId, updatedAt, attempts))
            }
            list.sortedByDescending { it.updatedAtMillis }.take(MAX_CACHED_FUNDS)
        }.getOrElse {
            VeloraSafeLog.w("SyncDiagnosticsStore", "Failed loading diagnostics cache: ${it.message}")
            emptyList()
        }
    }

    private fun saveRecordsInternal(records: List<StoredRecord>) {
        runCatching {
            val root = JSONObject()
            val arr = JSONArray()
            for (rec in records.take(MAX_CACHED_FUNDS)) {
                val obj = JSONObject()
                obj.put("fundId", rec.fundId)
                obj.put("updatedAtMillis", rec.updatedAtMillis)
                val attemptsArr = JSONArray()
                for (attempt in rec.attempts.take(MAX_ATTEMPTS_PER_FUND)) {
                    val aObj = JSONObject()
                    aObj.put("endpointLabel", attempt.endpointLabel)
                    aObj.put("providerOrigin", attempt.providerOrigin)
                    aObj.put("sanitizedTarget", DiagnosticSanitizer.sanitizeTargetUrl(attempt.sanitizedTarget))
                    attempt.httpCode?.let { aObj.put("httpCode", it) }
                    attempt.candidateNav?.let { aObj.put("candidateNav", it) }
                    attempt.candidateValuationDateMillis?.let { aObj.put("candidateValuationDateMillis", it) }
                    aObj.put("decision", attempt.decision.name)
                    aObj.put("reason", DiagnosticSanitizer.sanitizeFreeText(attempt.reason))
                    attemptsArr.put(aObj)
                }
                obj.put("attempts", attemptsArr)
                arr.put(obj)
            }
            root.put("records", arr)

            val temp = File(context.filesDir, "$FILE_NAME.tmp")
            temp.writeText(root.toString())
            if (storageFile.exists()) storageFile.delete()
            temp.renameTo(storageFile)
        }.onFailure {
            VeloraSafeLog.w("SyncDiagnosticsStore", "Failed saving diagnostics cache: ${it.message}")
        }
    }
}
