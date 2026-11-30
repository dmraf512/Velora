package com.example.domain

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class ReceiptLineItem(
    val name: String,
    val qty: Int = 1,
    val amount: Long
)

data class ReceiptOcrDraft(
    val merchantRaw: String,
    val merchantNormalized: String,
    val receiptDateMillis: Long,
    val lineItems: List<ReceiptLineItem>,
    val subtotal: Long,
    val taxAmount: Long,
    val serviceCharge: Long,
    val totalAmount: Long,
    val currencyCode: String = "IDR",
    val ocrRawText: String,
    val confidenceScore: Double,
    val hasSubtotalTaxMismatch: Boolean,
    val imageUriString: String? = null
) {
    fun lineItemsToJson(): String {
        val arr = JSONArray()
        lineItems.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("name", item.name)
                    put("qty", item.qty)
                    put("amount", item.amount)
                }
            )
        }
        return arr.toString()
    }
}

object ReceiptOcrParser {

    suspend fun recognizeAndParseUri(
        context: Context,
        imageUri: Uri,
        nowMillis: Long = System.currentTimeMillis()
    ): ReceiptOcrDraft {
        val rawText = recognizeTextFromUri(context, imageUri)
        return parseRawReceiptText(
            rawText = rawText,
            imageUriString = imageUri.toString(),
            fallbackDateMillis = nowMillis
        )
    }

    suspend fun recognizeTextFromUri(context: Context, imageUri: Uri): String {
        val image = InputImage.fromFilePath(context, imageUri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result.text.orEmpty())
                }
                .addOnFailureListener { exc ->
                    if (cont.isActive) cont.resumeWithException(exc)
                }
            cont.invokeOnCancellation {
                runCatching { recognizer.close() }
            }
        }
    }

    fun parseRawReceiptText(
        rawText: String,
        imageUriString: String? = null,
        fallbackDateMillis: Long = System.currentTimeMillis()
    ): ReceiptOcrDraft {
        val lines = rawText
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val merchantRaw = lines
            .firstOrNull { line ->
                line.length >= 3 &&
                    line.any { it.isLetter() } &&
                    !line.contains("STRUK", ignoreCase = true) &&
                    !line.contains("RECEIPT", ignoreCase = true)
            }
            ?: "Unknown Merchant"

        var subtotal = 0L
        var tax = 0L
        var service = 0L
        var total = 0L
        val lineItems = mutableListOf<ReceiptLineItem>()
        var extractedDate: Long? = null

        val dateRegex = Regex("(\\d{2}[/-]\\d{2}[/-]\\d{2,4}|\\d{4}[/-]\\d{2}[/-]\\d{2})")
        val amountTailRegex = Regex("^(.*?)\\s+(?:RP\\.?\\s*)?([0-9][0-9.,]{2,})$", RegexOption.IGNORE_CASE)

        for (line in lines) {
            if (extractedDate == null) {
                dateRegex.find(line)?.value?.let { candidate ->
                    extractedDate = parseDateCandidate(candidate)
                }
            }
            val upper = line.uppercase(Locale.US)
            val amtMatch = amountTailRegex.find(line) ?: continue
            val label = amtMatch.groupValues[1].trim()
            val amtVal = parseIndonesianMoneyToken(amtMatch.groupValues[2]) ?: continue
            if (amtVal <= 0L) continue

            when {
                upper.contains("SUBTOTAL") || upper.contains("SUB TOTAL") -> subtotal = amtVal
                upper.contains("PB1") || upper.contains("PPN") || upper.contains("TAX") || upper.contains("PAJAK") -> tax = amtVal
                upper.contains("SERVICE") || upper.contains("SC ") -> service = amtVal
                upper.contains("GRAND TOTAL") || (upper.contains("TOTAL") && !upper.contains("SUB")) -> total = maxOf(total, amtVal)
                upper.contains("TUNAI") || upper.contains("CASH") || upper.contains("KEMBALI") || upper.contains("CHANGE") || upper.contains("QRIS") -> Unit
                else -> {
                    if (label.length >= 2 && label.any { it.isLetter() }) {
                        lineItems.add(ReceiptLineItem(name = label.take(48), qty = 1, amount = amtVal))
                    }
                }
            }
        }

        if (subtotal == 0L && lineItems.isNotEmpty()) {
            subtotal = lineItems.sumOf { it.amount }
        }
        if (total == 0L) {
            total = (subtotal + tax + service).takeIf { it > 0L } ?: lineItems.sumOf { it.amount }
        }
        if (subtotal == 0L && total > 0L) {
            subtotal = (total - tax - service).coerceAtLeast(0L)
        }

        val expectedTotal = subtotal + tax + service
        val mismatch = subtotal > 0L && total > 0L && kotlin.math.abs(expectedTotal - total) > 500L

        val signalsFound = listOf(
            merchantRaw != "Unknown Merchant",
            total > 0L,
            extractedDate != null,
            lineItems.isNotEmpty()
        ).count { it }
        val confidence = (signalsFound.toDouble() / 4.0).coerceIn(0.15, 0.98)

        return ReceiptOcrDraft(
            merchantRaw = merchantRaw,
            merchantNormalized = TransactionRulesEngine.normalizeMerchantName(merchantRaw, emptyList()),
            receiptDateMillis = extractedDate ?: fallbackDateMillis,
            lineItems = lineItems,
            subtotal = subtotal,
            taxAmount = tax,
            serviceCharge = service,
            totalAmount = total,
            ocrRawText = rawText,
            confidenceScore = confidence,
            hasSubtotalTaxMismatch = mismatch,
            imageUriString = imageUriString
        )
    }

    private fun parseIndonesianMoneyToken(token: String): Long? {
        val cleaned = token.replace(" ", "").trim()
        // If decimal format like 45,000.00 or 45.000,00 -> strip trailing ,00 or .00
        val noDecimals = cleaned.replace(Regex("[.,]\\d{2}$"), "")
        val digits = noDecimals.filter { it.isDigit() }
        return digits.toLongOrNull()
    }

    private fun parseDateCandidate(token: String): Long? {
        val formats = listOf("dd/MM/yyyy", "dd-MM-yyyy", "yyyy-MM-dd", "yyyy/MM/dd", "dd/MM/yy", "dd-MM-yy")
        for (fmt in formats) {
            val parsed = runCatching {
                SimpleDateFormat(fmt, Locale.US).apply { isLenient = false }.parse(token)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }
}
