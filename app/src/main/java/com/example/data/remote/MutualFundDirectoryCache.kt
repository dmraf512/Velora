package com.example.data.remote

import android.content.Context
import com.example.data.model.MutualFundType
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class CachedMutualFundDirectory(
    val updatedAtMillis: Long = 0L,
    val entries: List<MutualFundDirectoryEntry> = emptyList()
)

/**
 * Persistent local JSON cache for the Mutual Fund Directory.
 * Preserves verified identifiers, OJK registration names, currency, and latest NAVs offline.
 */
class MutualFundDirectoryCache(private val context: Context) {

    private val cacheFile: File
        get() = File(context.filesDir, "mutual_fund_directory_cache.json")

    @Synchronized
    fun load(): CachedMutualFundDirectory {
        val file = cacheFile
        if (!file.exists()) return CachedMutualFundDirectory()
        return try {
            val raw = file.readText()
            if (raw.isBlank()) return CachedMutualFundDirectory()
            val root = JSONObject(raw)
            val updatedAt = root.optLong("updatedAtMillis", 0L)
            val arr = root.optJSONArray("entries") ?: JSONArray()
            val entries = mutableListOf<MutualFundDirectoryEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val fundType = obj.optString("fundType", "").takeIf { it.isNotBlank() }?.let { rawType ->
                    runCatching { MutualFundType.valueOf(rawType) }.getOrNull()
                }
                val providerIds = mutableListOf<String>()
                val pArr = obj.optJSONArray("supportedProviderIds")
                if (pArr != null) {
                    for (j in 0 until pArr.length()) {
                        val pid = pArr.optString(j).trim()
                        if (pid.isNotEmpty()) providerIds.add(pid)
                    }
                }
                val otherNames = mutableListOf<String>()
                val oArr = obj.optJSONArray("otherNames")
                if (oArr != null) {
                    for (j in 0 until oArr.length()) {
                        val alias = oArr.optString(j).trim()
                        if (alias.isNotEmpty()) otherNames.add(alias)
                    }
                }
                val name = obj.optString("name", "").trim()
                val externalId = obj.optString("externalId", "").trim().takeIf { it.isNotBlank() }
                val rawCode = obj.optString("productCode", "").trim().takeIf { it.isNotBlank() }
                val productCode = MutualFundNavParser.sanitizeProductCodeCandidate(rawCode, name, externalId)
                val isinCode = obj.optString("isinCode", "").trim().takeIf { it.isNotBlank() }
                val rawOjkCode = obj.optString("ojkCode", "").trim().takeIf { it.isNotBlank() }
                val ojkCode = MutualFundNavParser.sanitizeProductCodeCandidate(rawOjkCode, name, externalId)
                val ojkName = obj.optString("ojkName", "").trim().takeIf { it.isNotBlank() }
                    ?: rawOjkCode?.takeIf { ojkCode == null }

                if (name.isNotBlank() || productCode != null || externalId != null || isinCode != null) {
                    entries.add(
                        MutualFundDirectoryEntry(
                            productCode = productCode,
                            isinCode = isinCode,
                            externalId = externalId,
                            bibitId = obj.optString("bibitId", "").trim().takeIf { it.isNotBlank() },
                            bareksaId = obj.optString("bareksaId", "").trim().takeIf { it.isNotBlank() },
                            makmurId = obj.optString("makmurId", "").trim().takeIf { it.isNotBlank() },
                            kontanId = obj.optString("kontanId", "").trim().takeIf { it.isNotBlank() },
                            ojkCode = ojkCode,
                            name = name.ifBlank { externalId ?: isinCode ?: productCode.orEmpty() },
                            otherNames = otherNames,
                            manager = obj.optString("manager", ""),
                            fundType = fundType,
                            isSharia = obj.optBoolean("isSharia", false),
                            currency = obj.optString("currency", "IDR").ifBlank { "IDR" },
                            latestNav = obj.optDouble("latestNav", Double.NaN).takeIf { !it.isNaN() && it > 0.0 },
                            valuationDateMillis = obj.optLong("valuationDateMillis", 0L),
                            supportedProviderIds = providerIds,
                            ojkName = ojkName,
                            providerSource = obj.optString("providerSource", "").trim().takeIf { it.isNotBlank() },
                            isLiveQuote = false
                        )
                    )
                }
            }
            CachedMutualFundDirectory(updatedAtMillis = updatedAt, entries = entries)
        } catch (e: Exception) {
            VeloraSafeLog.w("MutualFundDirCache", "Failed loading fund directory cache: ${e.message}")
            CachedMutualFundDirectory()
        }
    }

    @Synchronized
    fun save(entries: List<MutualFundDirectoryEntry>, updatedAtMillis: Long = System.currentTimeMillis()) {
        try {
            val root = JSONObject()
            root.put("updatedAtMillis", updatedAtMillis)
            val arr = JSONArray()
            for (entry in entries) {
                val obj = JSONObject()
                entry.productCode?.takeIf { it.isNotBlank() }?.let { obj.put("productCode", it) }
                entry.isinCode?.let { obj.put("isinCode", it) }
                entry.externalId?.let { obj.put("externalId", it) }
                entry.bibitId?.let { obj.put("bibitId", it) }
                entry.bareksaId?.let { obj.put("bareksaId", it) }
                entry.makmurId?.let { obj.put("makmurId", it) }
                entry.kontanId?.let { obj.put("kontanId", it) }
                entry.ojkCode?.let { obj.put("ojkCode", it) }
                entry.ojkName?.let { obj.put("ojkName", it) }
                entry.providerSource?.let { obj.put("providerSource", it) }
                obj.put("name", entry.name)
                if (entry.otherNames.isNotEmpty()) obj.put("otherNames", JSONArray(entry.otherNames))
                obj.put("manager", entry.manager)
                entry.fundType?.let { obj.put("fundType", it.name) }
                obj.put("isSharia", entry.isSharia)
                obj.put("currency", entry.currency)
                entry.latestNav?.let { obj.put("latestNav", it) }
                obj.put("valuationDateMillis", entry.valuationDateMillis)
                if (entry.supportedProviderIds.isNotEmpty()) {
                    obj.put("supportedProviderIds", JSONArray(entry.supportedProviderIds))
                }
                arr.put(obj)
            }
            root.put("entries", arr)

            val temp = File(context.filesDir, "mutual_fund_directory_cache.json.tmp")
            temp.writeText(root.toString())
            if (cacheFile.exists()) cacheFile.delete()
            temp.renameTo(cacheFile)
        } catch (e: Exception) {
            VeloraSafeLog.w("MutualFundDirCache", "Failed saving fund directory cache: ${e.message}")
        }
    }
}
