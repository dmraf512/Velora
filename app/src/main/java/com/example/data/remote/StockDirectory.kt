package com.example.data.remote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.roundToLong

data class StockDirectoryEntry(
    val ticker: String,
    val companyName: String,
    val exchange: String = "IDX",
    val yahooSymbol: String = "${ticker.uppercase(Locale.ROOT).trim()}.JK",
    val sector: String = "",
    val logoUrl: String? = null,
    val latestPrice: Long? = null,
    val priceUpdatedAtMillis: Long = 0L,
    val source: String = "IDX_DIRECTORY"
) {
    fun normalizedTicker(): String =
        ticker.uppercase(Locale.ROOT).trim().removeSuffix(".JK")
}

data class CachedStockDirectory(
    val updatedAtMillis: Long = 0L,
    val entries: List<StockDirectoryEntry> = emptyList()
)

class StockDirectoryCache(private val context: Context) {

    private val cacheFile: File
        get() = File(context.filesDir, "idx_stock_directory_cache.json")

    @Synchronized
    fun load(): CachedStockDirectory {
        val file = cacheFile
        if (!file.exists()) return CachedStockDirectory()
        return try {
            val raw = file.readText()
            if (raw.isBlank()) return CachedStockDirectory()
            val root = JSONObject(raw)
            val updatedAt = root.optLong("updatedAtMillis", 0L)
            val arr = root.optJSONArray("entries") ?: JSONArray()
            val entries = mutableListOf<StockDirectoryEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val ticker = obj.optString("ticker", "").uppercase(Locale.ROOT).trim().removeSuffix(".JK")
                val company = obj.optString("companyName", "").trim()
                if (ticker.isNotEmpty() && company.isNotEmpty()) {
                    val price = obj.optLong("latestPrice", 0L).takeIf { it > 0L }
                    entries.add(
                        StockDirectoryEntry(
                            ticker = ticker,
                            companyName = company,
                            exchange = obj.optString("exchange", "IDX").ifBlank { "IDX" },
                            yahooSymbol = obj.optString("yahooSymbol", "$ticker.JK").ifBlank { "$ticker.JK" },
                            sector = obj.optString("sector", ""),
                            logoUrl = obj.optString("logoUrl", "").takeIf { it.isNotBlank() },
                            latestPrice = price,
                            priceUpdatedAtMillis = if (price != null) obj.optLong("priceUpdatedAtMillis", 0L) else 0L,
                            source = obj.optString("source", "IDX_DIRECTORY")
                        )
                    )
                }
            }
            CachedStockDirectory(updatedAtMillis = updatedAt, entries = entries)
        } catch (e: Exception) {
            VeloraSafeLog.w("StockDirectoryCache", "Failed loading IDX stock directory cache: ${e.message}")
            CachedStockDirectory()
        }
    }

    @Synchronized
    fun save(entries: List<StockDirectoryEntry>, updatedAtMillis: Long = System.currentTimeMillis()) {
        try {
            val root = JSONObject()
            root.put("updatedAtMillis", updatedAtMillis)
            val arr = JSONArray()
            for (entry in entries) {
                val cleanTicker = entry.normalizedTicker()
                if (cleanTicker.isEmpty() || entry.companyName.isBlank()) continue
                val obj = JSONObject()
                obj.put("ticker", cleanTicker)
                obj.put("companyName", entry.companyName.trim())
                obj.put("exchange", entry.exchange.ifBlank { "IDX" })
                obj.put("yahooSymbol", entry.yahooSymbol.ifBlank { "$cleanTicker.JK" })
                if (entry.sector.isNotBlank()) obj.put("sector", entry.sector)
                entry.logoUrl?.takeIf { it.isNotBlank() }?.let { obj.put("logoUrl", it) }
                entry.latestPrice?.takeIf { it > 0L }?.let {
                    obj.put("latestPrice", it)
                    obj.put("priceUpdatedAtMillis", entry.priceUpdatedAtMillis)
                }
                obj.put("source", entry.source)
                arr.put(obj)
            }
            root.put("entries", arr)

            val temp = File(context.filesDir, "idx_stock_directory_cache.json.tmp")
            temp.writeText(root.toString())
            if (cacheFile.exists()) cacheFile.delete()
            temp.renameTo(cacheFile)
        } catch (e: Exception) {
            VeloraSafeLog.w("StockDirectoryCache", "Failed saving IDX stock directory cache: ${e.message}")
        }
    }
}

object IdxStockDirectory {
    private const val TAG = "IdxStockDirectory"

    /**
     * Public open-source IDX listed stock dataset mirrors (CSV/JSON) refreshed on-demand / daily.
     * Note: prices are NEVER fabricated in baseline entries (`latestPrice = null`) and are populated
     * strictly from verified feeds or Yahoo Finance `.JK` chart quotes.
     */
    private val defaultOpenIdxUrls = listOf(
        "https://raw.githubusercontent.com/wildan3105/daftar-saham-idx/main/data/saham.csv",
        "https://raw.githubusercontent.com/r1ff4t/daftar-saham-idx/main/saham.csv",
        "https://cdn.jsdelivr.net/gh/wildan3105/daftar-saham-idx@main/data/saham.csv"
    )

    /**
     * Curated broad multi-sector IDX baseline (Financials, Telco/Tech, Energy/Mining,
     * Consumer/Retail, Healthcare, Industrials, Property, Basic Materials) for instant offline search.
     * Never invents market prices (`latestPrice = null`).
     */
    val curatedIdxBaseline: List<StockDirectoryEntry> = listOf(
        // Banking & Financials
        StockDirectoryEntry("BBCA", "PT Bank Central Asia Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BBRI", "PT Bank Rakyat Indonesia (Persero) Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BMRI", "PT Bank Mandiri (Persero) Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BBNI", "PT Bank Negara Indonesia (Persero) Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BRIS", "PT Bank Syariah Indonesia Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BBTN", "PT Bank Tabungan Negara (Persero) Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BNGA", "PT Bank CIMB Niaga Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("NISP", "PT Bank OCBC NISP Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BDMN", "PT Bank Danamon Indonesia Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BNLI", "PT Bank Permata Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("MEGA", "PT Bank Mega Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BJTM", "PT Bank Pembangunan Daerah Jawa Timur Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BJBR", "PT Bank Pembangunan Daerah Jawa Barat dan Banten Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BTPS", "PT Bank BTPN Syariah Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("ARTO", "PT Bank Jago Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BBYB", "PT Bank Neo Commerce Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BFIN", "PT BFI Finance Indonesia Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("ADMF", "PT Adira Dinamika Multi Finance Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("PNLF", "PT Panin Financial Tbk", sector = "Financials", source = "IDX_BASELINE"),
        StockDirectoryEntry("SRTG", "PT Saratoga Investama Sedaya Tbk", sector = "Financials", source = "IDX_BASELINE"),

        // Telecommunications, Infrastructure & Technology
        StockDirectoryEntry("TLKM", "PT Telkom Indonesia (Persero) Tbk", sector = "Infrastructure", source = "IDX_BASELINE"),
        StockDirectoryEntry("ISAT", "PT Indosat Ooredoo Hutchison Tbk", sector = "Infrastructure", source = "IDX_BASELINE"),
        StockDirectoryEntry("EXCL", "PT XL Axiata Tbk", sector = "Infrastructure", source = "IDX_BASELINE"),
        StockDirectoryEntry("MTEL", "PT Dayamitra Telekomunikasi Tbk", sector = "Infrastructure", source = "IDX_BASELINE"),
        StockDirectoryEntry("TOWR", "PT Sarana Menara Nusantara Tbk", sector = "Infrastructure", source = "IDX_BASELINE"),
        StockDirectoryEntry("TBIG", "PT Tower Bersama Infrastructure Tbk", sector = "Infrastructure", source = "IDX_BASELINE"),
        StockDirectoryEntry("GOTO", "PT GoTo Gojek Tokopedia Tbk", sector = "Technology", source = "IDX_BASELINE"),
        StockDirectoryEntry("BUKA", "PT Bukalapak.com Tbk", sector = "Technology", source = "IDX_BASELINE"),
        StockDirectoryEntry("BELI", "PT Global Digital Niaga Tbk", sector = "Technology", source = "IDX_BASELINE"),
        StockDirectoryEntry("EMTK", "PT Elang Mahkota Teknologi Tbk", sector = "Technology", source = "IDX_BASELINE"),
        StockDirectoryEntry("DCII", "PT DCI Indonesia Tbk", sector = "Technology", source = "IDX_BASELINE"),
        StockDirectoryEntry("WIFI", "PT Solusi Sinergi Digital Tbk", sector = "Technology", source = "IDX_BASELINE"),
        StockDirectoryEntry("MLPT", "PT Multipolar Technology Tbk", sector = "Technology", source = "IDX_BASELINE"),

        // Energy, Coal, Oil & Gas & Heavy Equipment
        StockDirectoryEntry("BUMI", "PT Bumi Resources Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("ADRO", "PT Alamtri Resources Indonesia Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("AADI", "PT Adaro Andalan Indonesia Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("PTBA", "PT Bukit Asam Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("ITMG", "PT Indo Tambangraya Megah Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("INDY", "PT Indika Energy Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("HRUM", "PT Harum Energy Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("BYAN", "PT Bayan Resources Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("UNTR", "PT United Tractors Tbk", sector = "Industrials", source = "IDX_BASELINE"),
        StockDirectoryEntry("PGAS", "PT Perusahaan Gas Negara Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("MEDC", "PT Medco Energi Internasional Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("AKRA", "PT AKR Corporindo Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("ENRG", "PT Energi Mega Persada Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("ELSA", "PT Elnusa Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("RAJA", "PT Rukun Raharja Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("DOID", "PT Delta Dunia Makmur Tbk", sector = "Energy", source = "IDX_BASELINE"),
        StockDirectoryEntry("PGEO", "PT Pertamina Geothermal Energy Tbk", sector = "Infrastructure", source = "IDX_BASELINE"),
        StockDirectoryEntry("BREN", "PT Barito Renewables Energy Tbk", sector = "Infrastructure", source = "IDX_BASELINE"),
        StockDirectoryEntry("CUAN", "PT Petrindo Jaya Kreasi Tbk", sector = "Energy", source = "IDX_BASELINE"),

        // Metals, Mining & Basic Materials
        StockDirectoryEntry("ANTM", "PT Aneka Tambang Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),
        StockDirectoryEntry("INCO", "PT Vale Indonesia Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),
        StockDirectoryEntry("MDKA", "PT Merdeka Copper Gold Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),
        StockDirectoryEntry("MBMA", "PT Merdeka Battery Materials Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),
        StockDirectoryEntry("AMMN", "PT Amman Mineral Internasional Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),
        StockDirectoryEntry("NCKL", "PT Trimegah Bangun Persada Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),
        StockDirectoryEntry("TINS", "PT Timah Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BRMS", "PT Bumi Resources Minerals Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),
        StockDirectoryEntry("BRPT", "PT Barito Pacific Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),
        StockDirectoryEntry("TPIA", "PT Chandra Asri Pacific Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),
        StockDirectoryEntry("INKP", "PT Indah Kiat Pulp & Paper Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),
        StockDirectoryEntry("TKIM", "PT Pabrik Kertas Tjiwi Kimia Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),
        StockDirectoryEntry("SMGR", "PT Semen Indonesia (Persero) Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),
        StockDirectoryEntry("INTP", "PT Indocement Tunggal Prakarsa Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),
        StockDirectoryEntry("ESSA", "PT ESSA Industries Indonesia Tbk", sector = "Basic Materials", source = "IDX_BASELINE"),

        // Industrials, Automotive & Transport
        StockDirectoryEntry("ASII", "PT Astra International Tbk", sector = "Industrials", source = "IDX_BASELINE"),
        StockDirectoryEntry("AUTO", "PT Astra Otoparts Tbk", sector = "Consumer Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("SMSM", "PT Selamat Sempurna Tbk", sector = "Consumer Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("BIRD", "PT Blue Bird Tbk", sector = "Transportation", source = "IDX_BASELINE"),
        StockDirectoryEntry("ASSA", "PT Adi Sarana Armada Tbk", sector = "Transportation", source = "IDX_BASELINE"),
        StockDirectoryEntry("SMDR", "PT Samudera Indonesia Tbk", sector = "Transportation", source = "IDX_BASELINE"),
        StockDirectoryEntry("JSMR", "PT Jasa Marga (Persero) Tbk", sector = "Infrastructure", source = "IDX_BASELINE"),

        // Consumer Goods, Retail & Agriculture
        StockDirectoryEntry("ICBP", "PT Indofood CBP Sukses Makmur Tbk", sector = "Consumer Non-Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("INDF", "PT Indofood Sukses Makmur Tbk", sector = "Consumer Non-Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("UNVR", "PT Unilever Indonesia Tbk", sector = "Consumer Non-Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("MYOR", "PT Mayora Indah Tbk", sector = "Consumer Non-Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("CPIN", "PT Charoen Pokphand Indonesia Tbk", sector = "Consumer Non-Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("JPFA", "PT Japfa Comfeed Indonesia Tbk", sector = "Consumer Non-Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("AMRT", "PT Sumber Alfaria Trijaya Tbk", sector = "Consumer Non-Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("MIDI", "PT Midi Utama Indonesia Tbk", sector = "Consumer Non-Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("MAPI", "PT Mitra Adiperkasa Tbk", sector = "Consumer Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("MAPA", "PT Map Aktif Adiperkasa Tbk", sector = "Consumer Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("ACES", "PT Aspirasi Hidup Indonesia Tbk", sector = "Consumer Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("ERAA", "PT Erajaya Swasembada Tbk", sector = "Consumer Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("GGRM", "PT Gudang Garam Tbk", sector = "Consumer Non-Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("HMSP", "PT H.M. Sampoerna Tbk", sector = "Consumer Non-Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("TAPG", "PT Triputra Agro Persada Tbk", sector = "Consumer Non-Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("AALI", "PT Astra Agro Lestari Tbk", sector = "Consumer Non-Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("LSIP", "PT PP London Sumatra Indonesia Tbk", sector = "Consumer Non-Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("DSNG", "PT Dharma Satya Nusantara Tbk", sector = "Consumer Non-Cyclicals", source = "IDX_BASELINE"),

        // Healthcare, Property & Media
        StockDirectoryEntry("KLBF", "PT Kalbe Farma Tbk", sector = "Healthcare", source = "IDX_BASELINE"),
        StockDirectoryEntry("SIDO", "PT Industri Jamu dan Farmasi Sido Muncul Tbk", sector = "Healthcare", source = "IDX_BASELINE"),
        StockDirectoryEntry("MIKA", "PT Mitra Keluarga Karyasehat Tbk", sector = "Healthcare", source = "IDX_BASELINE"),
        StockDirectoryEntry("HEAL", "PT Medikaloka Hermina Tbk", sector = "Healthcare", source = "IDX_BASELINE"),
        StockDirectoryEntry("SILO", "PT Siloam International Hospitals Tbk", sector = "Healthcare", source = "IDX_BASELINE"),
        StockDirectoryEntry("BSDE", "PT Bumi Serpong Damai Tbk", sector = "Properties", source = "IDX_BASELINE"),
        StockDirectoryEntry("PWON", "PT Pakuwon Jati Tbk", sector = "Properties", source = "IDX_BASELINE"),
        StockDirectoryEntry("CTRA", "PT Ciputra Development Tbk", sector = "Properties", source = "IDX_BASELINE"),
        StockDirectoryEntry("SMRA", "PT Summarecon Agung Tbk", sector = "Properties", source = "IDX_BASELINE"),
        StockDirectoryEntry("PANI", "PT Pantai Indah Kapuk Dua Tbk", sector = "Properties", source = "IDX_BASELINE"),
        StockDirectoryEntry("SCMA", "PT Surya Citra Media Tbk", sector = "Consumer Cyclicals", source = "IDX_BASELINE"),
        StockDirectoryEntry("MNCN", "PT Media Nusantara Citra Tbk", sector = "Consumer Cyclicals", source = "IDX_BASELINE")
    )

    fun searchStocks(
        entries: List<StockDirectoryEntry>,
        query: String,
        limit: Int = 60
    ): List<StockDirectoryEntry> {
        val normalizedList = deduplicate(entries)
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) {
            return normalizedList.take(limit)
        }
        val qUpper = cleanQuery.uppercase(Locale.ROOT).removeSuffix(".JK").trim()
        val qLower = cleanQuery.lowercase(Locale.ROOT)
        val tokens = qLower.split(Regex("\\s+")).filter { it.isNotBlank() }

        return normalizedList.mapNotNull { entry ->
            val tUpper = entry.normalizedTicker()
            val cLower = entry.companyName.lowercase(Locale.ROOT)
            val sLower = entry.sector.lowercase(Locale.ROOT)

            val score = when {
                tUpper == qUpper -> 1000
                tUpper.startsWith(qUpper) && qUpper.isNotEmpty() -> 800 - tUpper.length
                qUpper.length >= 2 && tUpper.contains(qUpper) -> 600 - tUpper.indexOf(qUpper)
                tokens.isNotEmpty() && tokens.all { tok -> cLower.contains(tok) || tUpper.lowercase(Locale.ROOT).contains(tok) || sLower.contains(tok) } -> {
                    when {
                        cLower.startsWith(qLower) -> 520
                        Regex("\\b${Regex.escape(qLower)}").containsMatchIn(cLower) -> 460
                        cLower.contains(qLower) -> 400
                        else -> 320
                    }
                }
                else -> -1
            }
            if (score > 0) entry to score else null
        }
            .sortedWith(compareByDescending<Pair<StockDirectoryEntry, Int>> { it.second }.thenBy { it.first.ticker })
            .map { it.first }
            .take(limit)
    }

    fun deduplicate(entries: List<StockDirectoryEntry>): List<StockDirectoryEntry> {
        val map = linkedMapOf<String, StockDirectoryEntry>()
        for (item in entries) {
            val ticker = item.normalizedTicker()
            if (ticker.length !in 2..10 || item.companyName.isBlank()) continue
            val existing = map[ticker]
            map[ticker] = if (existing != null) {
                val chosenPrice = when {
                    existing.latestPrice == null -> item.latestPrice
                    item.latestPrice == null -> existing.latestPrice
                    item.priceUpdatedAtMillis >= existing.priceUpdatedAtMillis -> item.latestPrice
                    else -> existing.latestPrice
                }
                val chosenUpdated = maxOf(existing.priceUpdatedAtMillis, item.priceUpdatedAtMillis)
                existing.copy(
                    ticker = ticker,
                    companyName = if (item.companyName.length > existing.companyName.length && !item.companyName.equals(ticker, true)) item.companyName else existing.companyName,
                    exchange = existing.exchange.ifBlank { item.exchange.ifBlank { "IDX" } },
                    yahooSymbol = "$ticker.JK",
                    sector = existing.sector.ifBlank { item.sector },
                    logoUrl = existing.logoUrl ?: item.logoUrl,
                    latestPrice = chosenPrice,
                    priceUpdatedAtMillis = if (chosenPrice != null) chosenUpdated else 0L,
                    source = if (item.source != "IDX_BASELINE") item.source else existing.source
                )
            } else {
                item.copy(
                    ticker = ticker,
                    exchange = item.exchange.ifBlank { "IDX" },
                    yahooSymbol = "$ticker.JK"
                )
            }
        }
        return map.values.sortedBy { it.ticker }
    }

    fun parseIdxDirectoryCsv(csvText: String): List<StockDirectoryEntry> {
        val lines = csvText.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        if (lines.size < 2) return emptyList()
        val firstLower = lines.first().lowercase(Locale.ROOT)
        if (firstLower.startsWith("<!doctype") || firstLower.startsWith("<html")) return emptyList()

        val delimiter = if (lines.first().count { it == ';' } >= 1 && !lines.first().contains(',')) ';' else ','
        val headers = splitCsvLine(lines.first(), delimiter).map { it.lowercase(Locale.ROOT).trim() }
        val colIdx = headers.withIndex().associate { (i, h) -> h to i }
        if (!colIdx.keys.any { it in setOf("ticker", "code", "kode", "symbol", "emiten") }) {
            return emptyList()
        }

        val list = mutableListOf<StockDirectoryEntry>()
        for (i in 1 until lines.size) {
            val cols = splitCsvLine(lines[i], delimiter)
            fun col(vararg aliases: String): String? {
                for (a in aliases) {
                    val idx = colIdx[a] ?: continue
                    val value = cols.getOrNull(idx)?.trim().orEmpty()
                    if (value.isNotEmpty() && !value.equals("null", true)) return value
                }
                return null
            }
            val rawTicker = col("ticker", "kode", "code", "symbol", "emiten") ?: continue
            val cleanTicker = rawTicker.uppercase(Locale.ROOT).trim().removeSuffix(".JK")
            if (cleanTicker.length !in 2..10 || cleanTicker.any { !it.isLetterOrDigit() }) continue
            val company = col("company_name", "company", "name", "nama", "perusahaan", "emiten_name") ?: continue
            val sector = col("sector", "sektor", "subsector", "industry").orEmpty()
            val exchange = col("exchange", "bursa")?.uppercase(Locale.ROOT) ?: "IDX"
            val price = col("last_price", "latest_price", "price", "close", "last", "harga")
                ?.replace(",", "")
                ?.toDoubleOrNull()
                ?.takeIf { it > 0.0 }
                ?.roundToLong()

            list.add(
                StockDirectoryEntry(
                    ticker = cleanTicker,
                    companyName = company,
                    exchange = exchange,
                    yahooSymbol = "$cleanTicker.JK",
                    sector = sector,
                    latestPrice = price,
                    priceUpdatedAtMillis = if (price != null) System.currentTimeMillis() else 0L,
                    source = "OPEN_IDX_FEED"
                )
            )
        }
        return deduplicate(list)
    }

    fun parseIdxDirectoryJson(jsonText: String): List<StockDirectoryEntry> {
        val trimmed = jsonText.trim()
        if (!trimmed.startsWith("[") && !trimmed.startsWith("{")) return emptyList()
        return try {
            val array = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val root = JSONObject(trimmed)
                root.optJSONArray("data")
                    ?: root.optJSONArray("stocks")
                    ?: root.optJSONArray("items")
                    ?: root.optJSONArray("results")
                    ?: JSONArray()
            }
            val list = mutableListOf<StockDirectoryEntry>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val rawTicker = obj.optString("ticker").ifBlank {
                    obj.optString("kode").ifBlank {
                        obj.optString("code").ifBlank { obj.optString("symbol") }
                    }
                }.uppercase(Locale.ROOT).trim().removeSuffix(".JK")
                if (rawTicker.length !in 2..10 || rawTicker.any { !it.isLetterOrDigit() }) continue
                val company = obj.optString("companyName").ifBlank {
                    obj.optString("company_name").ifBlank {
                        obj.optString("name").ifBlank { obj.optString("nama") }
                    }
                }.trim()
                if (company.isEmpty()) continue
                val sector = obj.optString("sector").ifBlank { obj.optString("sektor") }.trim()
                val priceRaw = obj.optDouble("latestPrice", obj.optDouble("price", Double.NaN))
                val price = priceRaw.takeIf { !it.isNaN() && it > 0.0 }?.roundToLong()
                list.add(
                    StockDirectoryEntry(
                        ticker = rawTicker,
                        companyName = company,
                        exchange = obj.optString("exchange", "IDX").ifBlank { "IDX" },
                        yahooSymbol = "$rawTicker.JK",
                        sector = sector,
                        logoUrl = obj.optString("logoUrl", "").takeIf { it.isNotBlank() },
                        latestPrice = price,
                        priceUpdatedAtMillis = if (price != null) System.currentTimeMillis() else 0L,
                        source = "OPEN_IDX_FEED"
                    )
                )
            }
            deduplicate(list)
        } catch (e: Exception) {
            VeloraSafeLog.w(TAG, "Failed parsing IDX JSON directory: ${e.message}")
            emptyList()
        }
    }

    fun parseYahooSearchJson(jsonText: String): List<StockDirectoryEntry> {
        val trimmed = jsonText.trim()
        if (!trimmed.startsWith("{")) return emptyList()
        return try {
            val root = JSONObject(trimmed)
            val quotes = root.optJSONArray("quotes") ?: return emptyList()
            val list = mutableListOf<StockDirectoryEntry>()
            for (i in 0 until quotes.length()) {
                val item = quotes.optJSONObject(i) ?: continue
                val symbol = item.optString("symbol", "").uppercase(Locale.ROOT).trim()
                val exch = item.optString("exchange", "").uppercase(Locale.ROOT).trim()
                if (!symbol.endsWith(".JK") && exch != "JKT" && exch != "IDX") continue
                val ticker = symbol.removeSuffix(".JK")
                if (ticker.length !in 2..10 || ticker.any { !it.isLetterOrDigit() }) continue
                val name = item.optString("longname").ifBlank { item.optString("shortname") }.trim()
                if (name.isEmpty()) continue
                val sector = item.optString("sectorDisp").ifBlank { item.optString("sector") }.trim()
                list.add(
                    StockDirectoryEntry(
                        ticker = ticker,
                        companyName = name,
                        exchange = "IDX",
                        yahooSymbol = if (symbol.contains(".")) symbol else "$ticker.JK",
                        sector = sector,
                        latestPrice = null,
                        priceUpdatedAtMillis = 0L,
                        source = "YAHOO_IDX_SEARCH"
                    )
                )
            }
            deduplicate(list)
        } catch (e: Exception) {
            VeloraSafeLog.w(TAG, "Failed parsing Yahoo search response: ${e.message}")
            emptyList()
        }
    }

    suspend fun fetchRemoteIdxDirectory(
        client: OkHttpClient = MutualFundFeedClient.sharedOkHttpClient,
        feedUrls: List<String> = defaultOpenIdxUrls
    ): List<StockDirectoryEntry> = withContext(Dispatchers.IO) {
        val collected = mutableListOf<StockDirectoryEntry>()
        for (url in feedUrls) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "VELORA-Android/1.4.5")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        val parsed = if (body.trim().startsWith("{") || body.trim().startsWith("[")) {
                            parseIdxDirectoryJson(body)
                        } else {
                            parseIdxDirectoryCsv(body)
                        }
                        if (parsed.isNotEmpty()) {
                            collected.addAll(parsed)
                        }
                    }
                }
                if (collected.isNotEmpty()) break
            } catch (e: Exception) {
                VeloraSafeLog.w(TAG, "IDX directory fetch failed for $url: ${e.message}")
            }
        }
        deduplicate(collected)
    }

    suspend fun searchRemoteYahooIdx(
        query: String,
        client: OkHttpClient = MutualFundFeedClient.sharedOkHttpClient
    ): List<StockDirectoryEntry> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = "https://query1.finance.yahoo.com/v1/finance/search?q=$encoded&quotesCount=15&newsCount=0"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Android; VELORA Finance App)")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string().orEmpty()
                parseYahooSearchJson(body)
            }
        } catch (e: Exception) {
            VeloraSafeLog.w(TAG, "Yahoo IDX search failed for $clean: ${e.message}")
            emptyList()
        }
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
}
