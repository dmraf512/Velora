package com.example.domain

import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

data class ReconciliationPlan(
    val account: AccountEntity,
    val ledgerBalance: Long,
    val statementBalance: Long,
    val discrepancyAmount: Long,
    val adjustmentTransaction: TransactionEntity?
)

object ReconciliationEngine {

    fun prepareAdjustment(
        account: AccountEntity,
        statementBalance: Long,
        notes: String?,
        nowMillis: Long = System.currentTimeMillis()
    ): ReconciliationPlan {
        val delta = statementBalance - account.currentBalance
        if (delta == 0L) {
            return ReconciliationPlan(account, account.currentBalance, statementBalance, 0L, null)
        }
        val txType = if (delta > 0L) TransactionType.INCOME else TransactionType.EXPENSE
        val tx = TransactionEntity(
            title = "Reconciliation Adjustment (${account.name})",
            amount = abs(delta),
            dateMillis = nowMillis,
            type = txType,
            accountId = account.id,
            notes = notes?.trim()?.ifBlank { null } ?: "Balance audit reconciliation",
            originalCurrency = account.currencyCode,
            originalAmount = abs(delta),
            baseCurrencyAtTx = account.currencyCode,
            fxRateToBaseApplied = 1.0,
            fxRateSourceAtTx = "IDENTITY",
            isReconciliationAdjustment = true,
            reconciliationBatchUuid = UUID.randomUUID().toString()
        )
        return ReconciliationPlan(
            account = account,
            ledgerBalance = account.currentBalance,
            statementBalance = statementBalance,
            discrepancyAmount = delta,
            adjustmentTransaction = tx
        )
    }
}

data class CsvImportRow(
    val dateMillis: Long,
    val title: String,
    val type: TransactionType,
    val amount: Long,
    val categoryName: String,
    val notes: String,
    val isDuplicate: Boolean,
    val rawLine: String
)

data class CsvImportPreview(
    val parsedRows: List<CsvImportRow>,
    val newRowsCount: Int,
    val duplicateRowsCount: Int,
    val skippedMalformedCount: Int
)

object CsvBankImportEngine {

    fun parseCsv(
        csvContent: String,
        existingTransactions: List<TransactionEntity>
    ): CsvImportPreview {
        val lines = csvContent.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return CsvImportPreview(emptyList(), 0, 0, 0)

        val existingFingerprints = existingTransactions.map {
            fingerprint(dayStart(it.dateMillis), it.amount, it.title)
        }.toHashSet()

        val parsed = mutableListOf<CsvImportRow>()
        var malformed = 0

        val startIdx = if (lines.first().contains("date", ignoreCase = true) ||
            lines.first().contains("tanggal", ignoreCase = true)
        ) 1 else 0

        for (i in startIdx until lines.size) {
            val line = lines[i]
            val delimiter = if (line.count { it == ';' } > line.count { it == ',' }) ';' else ','
            val cols = splitCsvLine(line, delimiter)
            if (cols.size < 3) {
                malformed++
                continue
            }

            // Detect canonical VELORA CSV vs general bank CSV (Date,Title/Desc,Type?,...,Amount,Notes?)
            val dateVal = parseFlexibleDate(cols[0])
            if (dateVal == null) {
                malformed++
                continue
            }

            val row: CsvImportRow? = if (cols.size >= 8 && cols[0].all { it.isDigit() }) {
                // VELORA exported CSV: ID,Date,Title,Type,Account,ToAccount,Category,Amount,Notes
                val d = parseFlexibleDate(cols[1]) ?: dateVal
                val title = cols[2].ifBlank { "Imported Transaction" }
                val type = parseTxType(cols[3], 1L)
                val amt = parseDigitsAmount(cols[7])
                val cat = cols.getOrElse(6) { "" }
                val notes = cols.getOrElse(8) { "" }
                if (amt > 0L) CsvImportRow(d, title, type, amt, cat, notes, false, line) else null
            } else {
                val title = cols[1].ifBlank { "Bank Import" }
                val rawAmtCol = cols.getOrElse(3) { cols.getOrElse(2) { "0" } }
                val signedAmt = parseSignedAmount(rawAmtCol)
                val typeHint = cols.getOrElse(2) { "" }
                val absAmt = abs(signedAmt)
                val type = parseTxType(typeHint, signedAmt)
                val cat = cols.getOrElse(4) { "" }
                val notes = cols.getOrElse(5) { "" }
                if (absAmt > 0L) CsvImportRow(dateVal, title, type, absAmt, cat, notes, false, line) else null
            }

            if (row == null) {
                malformed++
            } else {
                val fp = fingerprint(dayStart(row.dateMillis), row.amount, row.title)
                parsed.add(row.copy(isDuplicate = fp in existingFingerprints))
            }
        }

        return CsvImportPreview(
            parsedRows = parsed,
            newRowsCount = parsed.count { !it.isDuplicate },
            duplicateRowsCount = parsed.count { it.isDuplicate },
            skippedMalformedCount = malformed
        )
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    out.add(sb.toString().trim())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        out.add(sb.toString().trim())
        return out
    }

    private fun parseFlexibleDate(raw: String): Long? {
        val clean = raw.replace("\"", "").trim()
        val formats = listOf("dd/MM/yyyy HH:mm", "yyyy-MM-dd HH:mm", "dd/MM/yyyy", "yyyy-MM-dd", "dd-MM-yyyy")
        for (f in formats) {
            val res = runCatching { SimpleDateFormat(f, Locale.US).apply { isLenient = false }.parse(clean)?.time }.getOrNull()
            if (res != null) return res
        }
        return null
    }

    private fun parseTxType(typeStr: String, signedAmount: Long): TransactionType {
        val upper = typeStr.uppercase(Locale.US)
        return when {
            upper.contains("INCOME") || upper.contains("PEMASUKAN") || upper.contains("CREDIT") || upper.contains("CR") -> TransactionType.INCOME
            upper.contains("TRANSFER") -> TransactionType.TRANSFER
            upper.contains("EXPENSE") || upper.contains("PENGELUARAN") || upper.contains("DEBIT") || upper.contains("DB") -> TransactionType.EXPENSE
            signedAmount > 0L && upper.isBlank() -> TransactionType.INCOME
            else -> TransactionType.EXPENSE
        }
    }

    private fun parseDigitsAmount(raw: String): Long =
        raw.replace(Regex("[.,]\\d{2}$"), "").filter { it.isDigit() }.toLongOrNull() ?: 0L

    private fun parseSignedAmount(raw: String): Long {
        val neg = raw.contains("-") || raw.contains("(")
        val valAbs = parseDigitsAmount(raw)
        return if (neg) -valAbs else valAbs
    }

    private fun dayStart(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

    private fun fingerprint(day: String, amount: Long, title: String): String =
        "$day|$amount|${title.trim().lowercase(Locale.US)}"
}

data class BackupPreviewSummary(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val accountsCount: Int,
    val transactionsCount: Int,
    val budgetsCount: Int,
    val billsCount: Int,
    val recurringExecutionsCount: Int,
    val goalsCount: Int,
    val debtProfilesCount: Int,
    val stocksCount: Int,
    val fundsCount: Int,
    val journalCount: Int,
    val fxRatesCount: Int,
    val rulesCount: Int
)
