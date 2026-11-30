package com.example.domain

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedAccountName
import com.example.ui.localization.localizedCategoryName
import com.example.ui.localization.localizedTransactionTitle
import com.example.ui.localization.localizedLabel
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date

object ReportExporter {

    /**
     * Generates CSV format for transactions.
     */
    fun generateCsv(
        transactions: List<TransactionEntity>,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        isIndonesian: Boolean = true
    ): String {
        val accountMap = accounts.associateBy { it.id }
        val categoryMap = categories.associateBy { it.id }
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", localeFor(isIndonesian))
        val lang = if (isIndonesian) com.example.data.model.AppLanguage.ID else com.example.data.model.AppLanguage.EN

        val sb = StringBuilder()
        if (isIndonesian) {
            sb.append("ID,Tanggal,Judul,Tipe,Akun,Akun Tujuan,Kategori,Nominal (Rp),Catatan\n")
        } else {
            sb.append("ID,Date,Title,Type,Account,Destination Account,Category,Amount (Rp),Notes\n")
        }

        for (tx in transactions) {
            val dateStr = dateFormat.format(Date(tx.dateMillis))
            val fallbackPrefix = if (isIndonesian) "Akun" else "Account"
            val accountName = accountMap[tx.accountId]?.name?.let { localizedAccountName(it, lang) }
                ?: "$fallbackPrefix #${tx.accountId}"
            val toAccountName = tx.toAccountId?.let { id ->
                accountMap[id]?.name?.let { localizedAccountName(it, lang) } ?: "$fallbackPrefix #$id"
            } ?: ""
            val categoryName = tx.categoryId?.let { id ->
                categoryMap[id]?.name?.let { localizedCategoryName(it, isIndonesian) } ?: ""
            } ?: ""
            val escapedTitle = localizedTransactionTitle(tx.title, lang).replace("\"", "\"\"")
            val escapedNotes = (tx.notes ?: "").replace("\"", "\"\"")
            val typeLabel = tx.type.localizedLabel(isIndonesian)

            sb.append("\"${tx.id}\",")
            sb.append("\"$dateStr\",")
            sb.append("\"$escapedTitle\",")
            sb.append("\"$typeLabel\",")
            sb.append("\"$accountName\",")
            sb.append("\"$toAccountName\",")
            sb.append("\"$categoryName\",")
            sb.append("${tx.amount},")
            sb.append("\"$escapedNotes\"\n")
        }

        return sb.toString()
    }

    /**
     * Generates an Excel-compatible spreadsheet table.
     */
    fun generateExcelXml(
        transactions: List<TransactionEntity>,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        periodTitle: String,
        isIndonesian: Boolean = true
    ): String {
        val accountMap = accounts.associateBy { it.id }
        val categoryMap = categories.associateBy { it.id }
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", localeFor(isIndonesian))
        val lang = if (isIndonesian) com.example.data.model.AppLanguage.ID else com.example.data.model.AppLanguage.EN

        val totalIncome = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val netCashFlow = totalIncome - totalExpense

        val sb = StringBuilder()
        sb.append("<html><head><meta charset='UTF-8'></head><body>")
        if (isIndonesian) {
            sb.append("<h2>VELORA - Laporan Keuangan ($periodTitle)</h2>")
            sb.append("<table border='1' cellpadding='5' cellspacing='0'>")
            sb.append("<tr style='background-color:#D4AF37; color:#FFFFFF;'>")
            sb.append("<th>Total Pemasukan</th><th>Total Pengeluaran</th><th>Surplus Kas</th>")
            sb.append("</tr>")
        } else {
            sb.append("<h2>VELORA - Financial Report ($periodTitle)</h2>")
            sb.append("<table border='1' cellpadding='5' cellspacing='0'>")
            sb.append("<tr style='background-color:#D4AF37; color:#FFFFFF;'>")
            sb.append("<th>Total Income</th><th>Total Expense</th><th>Net Surplus</th>")
            sb.append("</tr>")
        }
        sb.append("<tr>")
        sb.append("<td>${FinanceCalculator.formatRupiah(totalIncome)}</td>")
        sb.append("<td>${FinanceCalculator.formatRupiah(totalExpense)}</td>")
        sb.append("<td>${FinanceCalculator.formatRupiah(netCashFlow)}</td>")
        sb.append("</tr>")
        sb.append("</table><br/>")

        sb.append("<table border='1' cellpadding='5' cellspacing='0'>")
        sb.append("<tr style='background-color:#1E293B; color:#FFFFFF;'>")
        if (isIndonesian) {
            sb.append("<th>No</th><th>Tanggal</th><th>Keterangan</th><th>Tipe</th><th>Akun</th><th>Kategori</th><th>Nominal (Rp)</th>")
        } else {
            sb.append("<th>No</th><th>Date</th><th>Description</th><th>Type</th><th>Account</th><th>Category</th><th>Amount (Rp)</th>")
        }
        sb.append("</tr>")

        transactions.forEachIndexed { index, tx ->
            val dateStr = dateFormat.format(Date(tx.dateMillis))
            val fallbackAcc = if (isIndonesian) "Akun" else "Account"
            val accountName = accountMap[tx.accountId]?.name?.let { localizedAccountName(it, lang) } ?: fallbackAcc
            val categoryName = tx.categoryId?.let { id ->
                categoryMap[id]?.name?.let { localizedCategoryName(it, isIndonesian) } ?: "-"
            } ?: "-"
            val color = when (tx.type) {
                TransactionType.INCOME -> "#10B981"
                TransactionType.EXPENSE -> "#EF4444"
                TransactionType.TRANSFER, TransactionType.DEBT_PAYMENT -> "#06B6D4"
                else -> "#64748B"
            }

            sb.append("<tr>")
            sb.append("<td>${index + 1}</td>")
            sb.append("<td>$dateStr</td>")
            sb.append("<td>${localizedTransactionTitle(tx.title, lang)}</td>")
            sb.append("<td style='color:$color;'><b>${tx.type.localizedLabel(isIndonesian)}</b></td>")
            sb.append("<td>$accountName</td>")
            sb.append("<td>$categoryName</td>")
            sb.append("<td>${FinanceCalculator.formatRupiah(tx.amount)}</td>")
            sb.append("</tr>")
        }

        sb.append("</table></body></html>")
        return sb.toString()
    }

    /**
     * Generates a native Android PDF summary document.
     */
    fun generatePdf(
        outputStream: OutputStream,
        transactions: List<TransactionEntity>,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        periodTitle: String,
        isIndonesian: Boolean = true
    ) {
        val dateOnlyFormat = SimpleDateFormat("dd/MM/yyyy", localeFor(isIndonesian))
        val lang = if (isIndonesian) com.example.data.model.AppLanguage.ID else com.example.data.model.AppLanguage.EN

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Header Background
        paint.color = Color.parseColor("#0B0F14")
        canvas.drawRect(0f, 0f, 595f, 100f, paint)

        // Logo / Title
        paint.color = Color.parseColor("#D4AF37")
        paint.textSize = 24f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("VELORA", 36f, 48f, paint)

        paint.color = Color.WHITE
        paint.textSize = 12f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText(
            if (isIndonesian) "Laporan Kekayaan & Keuangan Pribadi Eksklusif" else "Exclusive Personal Wealth & Financial Report",
            36f,
            68f,
            paint
        )
        canvas.drawText(
            if (isIndonesian) "Periode: $periodTitle" else "Period: $periodTitle",
            36f,
            86f,
            paint
        )

        val totalIncome = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val netFlow = totalIncome - totalExpense

        // Summary Card
        paint.color = Color.parseColor("#F1F5F9")
        canvas.drawRoundRect(36f, 115f, 559f, 175f, 8f, 8f, paint)

        paint.color = Color.DKGRAY
        paint.textSize = 10f
        canvas.drawText(if (isIndonesian) "TOTAL PEMASUKAN" else "TOTAL INCOME", 56f, 135f, paint)
        canvas.drawText(if (isIndonesian) "TOTAL PENGELUARAN" else "TOTAL EXPENSE", 230f, 135f, paint)
        canvas.drawText(if (isIndonesian) "SURPLUS KAS" else "NET SURPLUS", 410f, 135f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 14f

        paint.color = Color.parseColor("#10B981")
        canvas.drawText(FinanceCalculator.formatRupiah(totalIncome), 56f, 158f, paint)

        paint.color = Color.parseColor("#EF4444")
        canvas.drawText(FinanceCalculator.formatRupiah(totalExpense), 230f, 158f, paint)

        paint.color = if (netFlow >= 0) Color.parseColor("#10B981") else Color.parseColor("#EF4444")
        canvas.drawText(FinanceCalculator.formatRupiah(netFlow), 410f, 158f, paint)

        // Transactions Table Header
        paint.color = Color.parseColor("#1E293B")
        canvas.drawRect(36f, 195f, 559f, 218f, paint)

        paint.color = Color.WHITE
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(if (isIndonesian) "TANGGAL" else "DATE", 44f, 210f, paint)
        canvas.drawText(if (isIndonesian) "KETERANGAN" else "DESCRIPTION", 110f, 210f, paint)
        canvas.drawText(if (isIndonesian) "TIPE" else "TYPE", 270f, 210f, paint)
        canvas.drawText(if (isIndonesian) "KATEGORI" else "CATEGORY", 350f, 210f, paint)
        canvas.drawText(if (isIndonesian) "NOMINAL" else "AMOUNT", 460f, 210f, paint)

        val categoryMap = categories.associateBy { it.id }
        var y = 236f
        val maxRows = 24
        val displayTx = transactions.take(maxRows)

        paint.typeface = Typeface.DEFAULT
        paint.textSize = 9f

        for (tx in displayTx) {
            val dateStr = dateOnlyFormat.format(Date(tx.dateMillis))
            val catName = tx.categoryId?.let { id ->
                categoryMap[id]?.name?.let { localizedCategoryName(it, isIndonesian) } ?: "-"
            } ?: "-"
            val txTitle = localizedTransactionTitle(tx.title, lang)
            val desc = if (txTitle.length > 28) txTitle.take(26) + "..." else txTitle

            paint.color = Color.DKGRAY
            canvas.drawText(dateStr, 44f, y, paint)
            canvas.drawText(desc, 110f, y, paint)

            paint.color = when (tx.type) {
                TransactionType.INCOME -> Color.parseColor("#10B981")
                TransactionType.EXPENSE -> Color.parseColor("#EF4444")
                TransactionType.TRANSFER, TransactionType.DEBT_PAYMENT -> Color.parseColor("#0891B2")
                else -> Color.GRAY
            }
            canvas.drawText(tx.type.localizedLabel(isIndonesian).take(12), 270f, y, paint)

            paint.color = Color.DKGRAY
            canvas.drawText(catName.take(16), 350f, y, paint)

            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            canvas.drawText(FinanceCalculator.formatRupiah(tx.amount), 460f, y, paint)
            paint.typeface = Typeface.DEFAULT

            // Divider
            paint.color = Color.parseColor("#E2E8F0")
            canvas.drawLine(36f, y + 6f, 559f, y + 6f, paint)

            y += 22f
        }

        // Footer
        paint.color = Color.GRAY
        paint.textSize = 8f
        canvas.drawText(
            if (isIndonesian) "Dibuat oleh VELORA - Buku Keuangan 100% Offline" else "Generated by VELORA - 100% Offline Financial Ledger",
            36f,
            810f,
            paint
        )
        canvas.drawText(if (isIndonesian) "Halaman 1 dari 1" else "Page 1 of 1", 500f, 810f, paint)

        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }
}
