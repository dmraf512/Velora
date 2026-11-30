package com.example.domain

import java.util.Locale
import kotlin.math.roundToLong

object LocaleNumberParser {

    /**
     * Parses Indonesian or US formatted decimal strings cleanly.
     * Supports:
     * - "0,2545" -> 0.2545
     * - "1997,73" -> 1997.73
     * - "1.997,73" -> 1997.73
     * - "1,997.73" -> 1997.73
     * - "0.2545" -> 0.2545
     * - "Rp 508,36" -> 508.36
     */
    fun parseDoubleAmount(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw
            .replace("Rp", "", ignoreCase = true)
            .replace("IDR", "", ignoreCase = true)
            .replace("\\s+".toRegex(), "")
            .trim()
        if (cleaned.isEmpty()) return null

        val lastComma = cleaned.lastIndexOf(',')
        val lastDot = cleaned.lastIndexOf('.')

        val normalized = when {
            lastComma >= 0 && lastDot >= 0 -> {
                if (lastComma > lastDot) {
                    // Format like 1.997,73 -> comma is decimal
                    cleaned.replace(".", "").replace(',', '.')
                } else {
                    // Format like 1,997.73 -> dot is decimal
                    cleaned.replace(",", "")
                }
            }
            lastComma >= 0 -> {
                val commaCount = cleaned.count { it == ',' }
                if (commaCount > 1) {
                    // Grouping separators like 1,000,000
                    cleaned.replace(",", "")
                } else {
                    // Single comma decimal like 0,2545 or 1997,73
                    cleaned.replace(',', '.')
                }
            }
            lastDot >= 0 -> {
                val dotCount = cleaned.count { it == '.' }
                if (dotCount > 1) {
                    // Grouping separators like 1.000.000
                    cleaned.replace(".", "")
                } else {
                    cleaned
                }
            }
            else -> cleaned
        }

        val value = normalized.toDoubleOrNull() ?: return null
        if (value.isNaN() || value.isInfinite()) return null
        return value
    }

    /**
     * Parses integer Rupiah amounts from formatted strings ("1.500.000", "508.36" -> rounded).
     */
    fun parseLongAmount(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw
            .replace("Rp", "", ignoreCase = true)
            .replace("IDR", "", ignoreCase = true)
            .replace("\\s+".toRegex(), "")
            .trim()
        if (trimmed.isEmpty()) return null
        // Pure digits or dot-grouped integers like "1.500.000"
        if (!trimmed.contains(',') && trimmed.count { it == '.' } >= 1) {
            val parts = trimmed.split('.')
            if (parts.all { it.isNotEmpty() } && parts.drop(1).all { it.length == 3 }) {
                return parts.joinToString("").toLongOrNull()
            }
        }
        return parseDoubleAmount(trimmed)?.roundToLong()
    }

    fun formatUnits(units: Double): String =
        String.format(Locale.US, "%.4f", units)

    fun formatDecimalRupiah(amount: Double): String {
        val isNeg = amount < 0.0
        val absVal = kotlin.math.abs(amount)
        val formatted = String.format(Locale.GERMAN, "%,.2f", absVal)
        return if (isNeg) "-Rp$formatted" else "Rp$formatted"
    }
}
