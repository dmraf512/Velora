package com.example.domain

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.AssetType
import com.example.data.model.InvestmentAction
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.StockHoldingEntity
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedLabel
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToLong

object PortfolioReportExporter {

    // =========================================================================
    // STOCK PORTFOLIO EXPORTS (PDF, XLSX, CSV)
    // =========================================================================

    fun generateStockCsv(
        stocks: List<StockHoldingEntity>,
        ledger: List<InvestmentTransactionEntity>,
        generatedAtMillis: Long = System.currentTimeMillis(),
        isIndonesian: Boolean = true
    ): String {
        val summary = InvestmentAccountingEngine.summarizeStockPortfolio(stocks)
        val stockLedger = ledger.filter { it.assetType == AssetType.STOCK }
        val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", localeFor(isIndonesian))

        val sb = StringBuilder()
        if (isIndonesian) {
            sb.append("VELORA Laporan Portofolio Saham\n")
            sb.append("Tanggal Dibuat,\"${dateTimeFormat.format(Date(generatedAtMillis))}\"\n")
            sb.append("Mata Uang,IDR\n")
            sb.append("Total Modal Diinvestasikan,${summary.totalInvestedCapital}\n")
            sb.append("Nilai Pasar Saat Ini,${summary.currentMarketValue}\n")
            sb.append("Unrealized P&L,${summary.unrealizedPnl}\n")
            sb.append("Realized P&L,${summary.realizedPnl}\n")
            sb.append("Total Dividen Diterima,${summary.totalDividendsReceived}\n")
            sb.append("Total P&L,${summary.totalPnl}\n\n")

            sb.append("KEPEMILIKAN SAHAM\n")
            sb.append("Ticker,Perusahaan,Lot,Lembar,Harga Beli Rata-Rata (IDR),Harga Terkini (IDR),Modal Pokok (IDR),Nilai Pasar (IDR),Unrealized P&L (IDR),Unrealized P&L (%),Realized P&L (IDR),Dividen Diterima (IDR)\n")
        } else {
            sb.append("VELORA Stock Portfolio Report\n")
            sb.append("Generated Date,\"${dateTimeFormat.format(Date(generatedAtMillis))}\"\n")
            sb.append("Currency,IDR\n")
            sb.append("Total Invested Capital,${summary.totalInvestedCapital}\n")
            sb.append("Current Market Value,${summary.currentMarketValue}\n")
            sb.append("Unrealized P&L,${summary.unrealizedPnl}\n")
            sb.append("Realized P&L,${summary.realizedPnl}\n")
            sb.append("Total Dividends Received,${summary.totalDividendsReceived}\n")
            sb.append("Total P&L,${summary.totalPnl}\n\n")

            sb.append("HOLDINGS\n")
            sb.append("Ticker,Company,Lots,Shares,Avg Buy Price (IDR),Current Price (IDR),Cost Basis (IDR),Market Value (IDR),Unrealized P&L (IDR),Unrealized P&L (%),Realized P&L (IDR),Dividends Received (IDR)\n")
        }
        for (s in stocks.filter { it.totalLots > 0 }) {
            val shares = s.totalLots.toLong() * 100L
            val mv = shares * s.currentMarketPrice
            val (upl, upct) = InvestmentAccountingEngine.calculateStockUnrealizedPL(s)
            sb.append("\"${escCsv(s.ticker)}\",\"${escCsv(s.companyName)}\",${s.totalLots},$shares,${s.avgPricePerShare},${s.currentMarketPrice},${s.totalCostBasis},$mv,$upl,${String.format(Locale.US, "%.2f", upct)},${s.realizedPnlTotal},${s.totalDividendsReceived}\n")
        }

        if (isIndonesian) {
            sb.append("\nBUKU TRANSAKSI & DIVIDEN SAHAM\n")
            sb.append("Tanggal,Ticker,Aksi,Lot,Harga/Dividen per Lembar (IDR),Nominal Bruto (IDR),Biaya (IDR),Realized P&L (IDR),Catatan\n")
        } else {
            sb.append("\nSTOCK TRANSACTION & DIVIDEND LEDGER\n")
            sb.append("Date,Ticker,Action,Lots,Price/Div per Share (IDR),Gross Amount (IDR),Fee (IDR),Realized P&L (IDR),Notes\n")
        }
        for (tx in stockLedger) {
            sb.append("\"${dateTimeFormat.format(Date(tx.dateMillis))}\",\"${escCsv(tx.tickerOrName)}\",\"${tx.actionType.localizedLabel(isIndonesian)}\",${tx.unitsOrLots},${tx.effectivePricePerUnit()},${tx.grossAmount},${tx.feeAmount},${tx.realizedProfitLoss ?: 0},\"${escCsv(tx.notes ?: "")}\"\n")
        }
        return sb.toString()
    }

    fun generateStockPdf(
        outputStream: OutputStream,
        stocks: List<StockHoldingEntity>,
        ledger: List<InvestmentTransactionEntity>,
        generatedAtMillis: Long = System.currentTimeMillis(),
        isIndonesian: Boolean = true
    ) {
        val summary = InvestmentAccountingEngine.summarizeStockPortfolio(stocks)
        val activeStocks = stocks.filter { it.totalLots > 0 }
        val stockLedger = ledger.filter { it.assetType == AssetType.STOCK }
        val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", localeFor(isIndonesian))
        val dateOnlyFormat = SimpleDateFormat("dd/MM/yyyy", localeFor(isIndonesian))

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Header
        paint.color = Color.parseColor("#0B0F14")
        canvas.drawRect(0f, 0f, 595f, 96f, paint)
        paint.color = Color.parseColor("#D4AF37")
        paint.textSize = 22f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(
            if (isIndonesian) "VELORA — Laporan Portofolio Saham" else "VELORA — Stock Portfolio Report",
            32f,
            44f,
            paint
        )

        paint.color = Color.WHITE
        paint.textSize = 10f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText(
            if (isIndonesian) {
                "Dibuat: ${dateTimeFormat.format(Date(generatedAtMillis))}   |   Mata Uang: IDR (Rp)"
            } else {
                "Generated: ${dateTimeFormat.format(Date(generatedAtMillis))}   |   Currency: IDR (Rp)"
            },
            32f,
            68f,
            paint
        )

        // Summary Box
        paint.color = Color.parseColor("#F1F5F9")
        canvas.drawRoundRect(32f, 110f, 563f, 206f, 8f, 8f, paint)

        paint.color = Color.DKGRAY
        paint.textSize = 9f
        canvas.drawText(if (isIndonesian) "TOTAL MODAL" else "TOTAL INVESTED", 48f, 130f, paint)
        canvas.drawText(if (isIndonesian) "NILAI PASAR" else "MARKET VALUE", 215f, 130f, paint)
        canvas.drawText(if (isIndonesian) "DIVIDEN DITERIMA" else "DIVIDENDS RECEIVED", 390f, 130f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 12f
        paint.color = Color.parseColor("#0F172A")
        canvas.drawText(FinanceCalculator.formatRupiah(summary.totalInvestedCapital), 48f, 148f, paint)
        canvas.drawText(FinanceCalculator.formatRupiah(summary.currentMarketValue), 215f, 148f, paint)
        paint.color = Color.parseColor("#10B981")
        canvas.drawText(FinanceCalculator.formatRupiah(summary.totalDividendsReceived), 390f, 148f, paint)

        paint.typeface = Typeface.DEFAULT
        paint.textSize = 9f
        paint.color = Color.DKGRAY
        canvas.drawText("UNREALIZED P&L", 48f, 172f, paint)
        canvas.drawText("REALIZED P&L", 215f, 172f, paint)
        canvas.drawText("TOTAL P&L", 390f, 172f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 11f
        paint.color = if (summary.unrealizedPnl >= 0) Color.parseColor("#10B981") else Color.parseColor("#EF4444")
        canvas.drawText("${FinanceCalculator.formatRupiah(summary.unrealizedPnl)} (${String.format(Locale.US, "%.2f", summary.unrealizedPnlPercent)}%)", 48f, 190f, paint)
        paint.color = if (summary.realizedPnl >= 0) Color.parseColor("#10B981") else Color.parseColor("#EF4444")
        canvas.drawText(FinanceCalculator.formatRupiah(summary.realizedPnl), 215f, 190f, paint)
        paint.color = if (summary.totalPnl >= 0) Color.parseColor("#10B981") else Color.parseColor("#EF4444")
        canvas.drawText("${FinanceCalculator.formatRupiah(summary.totalPnl)} (${String.format(Locale.US, "%.2f", summary.totalPnlPercent)}%)", 390f, 190f, paint)

        // Holdings Table
        var y = 228f
        paint.color = Color.parseColor("#1E293B")
        canvas.drawRect(32f, y, 563f, y + 20f, paint)
        paint.color = Color.WHITE
        paint.textSize = 8.5f
        canvas.drawText("TICKER", 40f, y + 13f, paint)
        canvas.drawText(if (isIndonesian) "LOT" else "LOTS", 110f, y + 13f, paint)
        canvas.drawText("AVG", 165f, y + 13f, paint)
        canvas.drawText(if (isIndonesian) "HARGA" else "PRICE", 240f, y + 13f, paint)
        canvas.drawText(if (isIndonesian) "NILAI PASAR" else "MARKET VAL", 320f, y + 13f, paint)
        canvas.drawText("UNREALIZED P&L", 440f, y + 13f, paint)
        y += 34f

        paint.typeface = Typeface.DEFAULT
        paint.textSize = 8.5f
        for (s in activeStocks.take(12)) {
            val mv = s.totalLots.toLong() * 100L * s.currentMarketPrice
            val (upl, upct) = InvestmentAccountingEngine.calculateStockUnrealizedPL(s)
            paint.color = Color.BLACK
            canvas.drawText(s.ticker, 40f, y, paint)
            canvas.drawText("${s.totalLots}", 110f, y, paint)
            canvas.drawText(FinanceCalculator.formatRupiah(s.avgPricePerShare), 165f, y, paint)
            canvas.drawText(FinanceCalculator.formatRupiah(s.currentMarketPrice), 240f, y, paint)
            canvas.drawText(FinanceCalculator.formatRupiah(mv), 320f, y, paint)
            paint.color = if (upl >= 0) Color.parseColor("#10B981") else Color.parseColor("#EF4444")
            canvas.drawText("${FinanceCalculator.formatRupiah(upl)} (${String.format(Locale.US, "%.1f", upct)}%)", 440f, y, paint)
            paint.color = Color.parseColor("#E2E8F0")
            canvas.drawLine(32f, y + 5f, 563f, y + 5f, paint)
            y += 19f
        }

        // Ledger section
        y += 14f
        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(
            if (isIndonesian) "Riwayat Transaksi & Dividen Saham" else "Recent Stock Transactions & Dividends",
            32f,
            y,
            paint
        )
        y += 10f

        paint.color = Color.parseColor("#334155")
        canvas.drawRect(32f, y, 563f, y + 18f, paint)
        paint.color = Color.WHITE
        paint.textSize = 8f
        canvas.drawText(if (isIndonesian) "TANGGAL" else "DATE", 40f, y + 12f, paint)
        canvas.drawText("TICKER", 110f, y + 12f, paint)
        canvas.drawText(if (isIndonesian) "AKSI" else "ACTION", 175f, y + 12f, paint)
        canvas.drawText(if (isIndonesian) "JML / LEMBAR" else "QTY / SHARES", 265f, y + 12f, paint)
        canvas.drawText(if (isIndonesian) "BRUTO (IDR)" else "GROSS (IDR)", 365f, y + 12f, paint)
        canvas.drawText(if (isIndonesian) "BIAYA / P&L" else "FEE / P&L", 465f, y + 12f, paint)
        y += 30f

        paint.typeface = Typeface.DEFAULT
        paint.textSize = 8f
        for (tx in stockLedger.take(15)) {
            if (y > 790f) break
            paint.color = Color.DKGRAY
            canvas.drawText(dateOnlyFormat.format(Date(tx.dateMillis)), 40f, y, paint)
            canvas.drawText(tx.tickerOrName.take(10), 110f, y, paint)
            canvas.drawText(tx.actionType.localizedLabel(isIndonesian).take(14), 175f, y, paint)
            val qtyText = if (tx.actionType == InvestmentAction.DIVIDEND_CASH) {
                "${tx.eligibleShares} ${if (isIndonesian) "lbr" else "sh"}"
            } else {
                "${tx.unitsOrLots.roundToLong()} lot"
            }
            canvas.drawText(qtyText, 265f, y, paint)
            canvas.drawText(FinanceCalculator.formatRupiah(tx.grossAmount), 365f, y, paint)
            val extra = tx.realizedProfitLoss?.let { "P&L ${FinanceCalculator.formatRupiah(it)}" }
                ?: "${if (isIndonesian) "Biaya" else "Fee"} ${FinanceCalculator.formatRupiah(tx.feeAmount)}"
            canvas.drawText(extra, 465f, y, paint)
            y += 17f
        }

        paint.color = Color.GRAY
        paint.textSize = 8f
        canvas.drawText(
            if (isIndonesian) "VELORA Laporan Portofolio Saham Offline-First" else "VELORA Offline-First Stock Portfolio Report",
            32f,
            818f,
            paint
        )

        doc.finishPage(page)
        doc.writeTo(outputStream)
        doc.close()
    }

    fun generateStockXlsx(
        outputStream: OutputStream,
        stocks: List<StockHoldingEntity>,
        ledger: List<InvestmentTransactionEntity>,
        generatedAtMillis: Long = System.currentTimeMillis(),
        isIndonesian: Boolean = true
    ) {
        val summary = InvestmentAccountingEngine.summarizeStockPortfolio(stocks)
        val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", localeFor(isIndonesian))
        val summaryRows = if (isIndonesian) {
            listOf(
                listOf("VELORA Laporan Portofolio Saham", ""),
                listOf("Tanggal Dibuat", dateTimeFormat.format(Date(generatedAtMillis))),
                listOf("Mata Uang", "IDR"),
                listOf("Total Modal Diinvestasikan", summary.totalInvestedCapital.toString()),
                listOf("Nilai Pasar Saat Ini", summary.currentMarketValue.toString()),
                listOf("Unrealized P&L", summary.unrealizedPnl.toString()),
                listOf("Unrealized P&L (%)", String.format(Locale.US, "%.2f", summary.unrealizedPnlPercent)),
                listOf("Realized P&L", summary.realizedPnl.toString()),
                listOf("Total Dividen Diterima", summary.totalDividendsReceived.toString()),
                listOf("Total P&L", summary.totalPnl.toString())
            )
        } else {
            listOf(
                listOf("VELORA Stock Portfolio Report", ""),
                listOf("Generated Date", dateTimeFormat.format(Date(generatedAtMillis))),
                listOf("Currency", "IDR"),
                listOf("Total Invested Capital", summary.totalInvestedCapital.toString()),
                listOf("Current Market Value", summary.currentMarketValue.toString()),
                listOf("Unrealized P&L", summary.unrealizedPnl.toString()),
                listOf("Unrealized P&L (%)", String.format(Locale.US, "%.2f", summary.unrealizedPnlPercent)),
                listOf("Realized P&L", summary.realizedPnl.toString()),
                listOf("Total Dividends Received", summary.totalDividendsReceived.toString()),
                listOf("Total P&L", summary.totalPnl.toString())
            )
        }
        val holdingsRows = mutableListOf(
            if (isIndonesian) {
                listOf("Ticker", "Perusahaan", "Lot", "Lembar", "Harga Beli Avg", "Harga Terkini", "Modal Pokok", "Nilai Pasar", "Unrealized P&L", "Realized P&L", "Dividen")
            } else {
                listOf("Ticker", "Company", "Lots", "Shares", "Avg Buy Price", "Current Price", "Cost Basis", "Market Value", "Unrealized P&L", "Realized P&L", "Dividends")
            }
        )
        for (s in stocks.filter { it.totalLots > 0 }) {
            val shares = s.totalLots.toLong() * 100L
            val mv = shares * s.currentMarketPrice
            val (upl, _) = InvestmentAccountingEngine.calculateStockUnrealizedPL(s)
            holdingsRows.add(
                listOf(
                    s.ticker, s.companyName, s.totalLots.toString(), shares.toString(),
                    s.avgPricePerShare.toString(), s.currentMarketPrice.toString(),
                    s.totalCostBasis.toString(), mv.toString(), upl.toString(),
                    s.realizedPnlTotal.toString(), s.totalDividendsReceived.toString()
                )
            )
        }
        val ledgerRows = mutableListOf(
            if (isIndonesian) {
                listOf("Tanggal", "Ticker", "Aksi", "Lot/Unit", "Harga/Div per Lembar", "Nominal Bruto", "Biaya", "Realized P&L", "Catatan")
            } else {
                listOf("Date", "Ticker", "Action", "Lots/Units", "Price/Div Per Share", "Gross Amount", "Fee", "Realized P&L", "Notes")
            }
        )
        for (tx in ledger.filter { it.assetType == AssetType.STOCK }) {
            ledgerRows.add(
                listOf(
                    dateTimeFormat.format(Date(tx.dateMillis)),
                    tx.tickerOrName,
                    tx.actionType.localizedLabel(isIndonesian),
                    tx.unitsOrLots.toString(),
                    tx.effectivePricePerUnit().toString(),
                    tx.grossAmount.toString(),
                    tx.feeAmount.toString(),
                    (tx.realizedProfitLoss ?: 0L).toString(),
                    tx.notes ?: ""
                )
            )
        }

        writeXlsxWorkbook(
            outputStream = outputStream,
            sheets = listOf(
                (if (isIndonesian) "Ringkasan" else "Summary") to summaryRows,
                (if (isIndonesian) "Kepemilikan" else "Holdings") to holdingsRows,
                (if (isIndonesian) "Transaksi" else "Transactions") to ledgerRows
            )
        )
    }

    // =========================================================================
    // MUTUAL FUND PORTFOLIO EXPORTS (PDF, XLSX, CSV)
    // =========================================================================

    fun generateMutualFundCsv(
        funds: List<MutualFundHoldingEntity>,
        ledger: List<InvestmentTransactionEntity>,
        generatedAtMillis: Long = System.currentTimeMillis(),
        isIndonesian: Boolean = true
    ): String {
        val summary = InvestmentAccountingEngine.summarizeMutualFundPortfolio(funds)
        val fundLedger = ledger.filter { it.assetType == AssetType.MUTUAL_FUND }
        val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", localeFor(isIndonesian))

        val sb = StringBuilder()
        if (isIndonesian) {
            sb.append("VELORA Laporan Portofolio Reksa Dana\n")
            sb.append("Tanggal Dibuat,\"${dateTimeFormat.format(Date(generatedAtMillis))}\"\n")
            sb.append("Mata Uang,IDR\n")
            sb.append("Total Modal Tunai Diinvestasikan,${summary.totalInvestedCapital}\n")
            sb.append("Nilai Pasar Saat Ini,${summary.currentMarketValue}\n")
            sb.append("Total Unit Dimiliki,${String.format(Locale.US, "%.4f", summary.totalUnitsOwned)}\n")
            sb.append("Unrealized P&L,${summary.unrealizedPnl}\n")
            sb.append("Realized P&L,${summary.realizedPnl}\n")
            sb.append("Distribusi Reinvestasi,${String.format(Locale.US, "%.2f", summary.totalDistributionsReinvested)}\n")
            sb.append("Total P&L,${summary.totalPnl}\n\n")

            sb.append("KEPEMILIKAN REKSA DANA\n")
            sb.append("Nama Reksa Dana,Manajer Investasi,Kategori,Total Unit,Avg NAB (IDR),NAB Terkini (IDR),Modal Tunai (IDR),Nilai Pasar (IDR),Unrealized P&L (IDR),Unrealized P&L (%),Distribusi Reinvestasi (IDR)\n")
        } else {
            sb.append("VELORA Mutual Fund Portfolio Report\n")
            sb.append("Generated Date,\"${dateTimeFormat.format(Date(generatedAtMillis))}\"\n")
            sb.append("Currency,IDR\n")
            sb.append("Total Cash Invested Capital,${summary.totalInvestedCapital}\n")
            sb.append("Current Market Value,${summary.currentMarketValue}\n")
            sb.append("Total Units Owned,${String.format(Locale.US, "%.4f", summary.totalUnitsOwned)}\n")
            sb.append("Unrealized P&L,${summary.unrealizedPnl}\n")
            sb.append("Realized P&L,${summary.realizedPnl}\n")
            sb.append("Reinvested Distributions,${String.format(Locale.US, "%.2f", summary.totalDistributionsReinvested)}\n")
            sb.append("Total P&L,${summary.totalPnl}\n\n")

            sb.append("HOLDINGS\n")
            sb.append("Fund Name,Manager,Category,Total Units,Avg NAV (IDR),Current NAV (IDR),Cash Cost Basis (IDR),Market Value (IDR),Unrealized P&L (IDR),Unrealized P&L (%),Reinvested Distributions (IDR)\n")
        }
        for (f in funds.filter { it.totalUnits > 0.00001 }) {
            val mv = (f.totalUnits * f.currentNav).roundToLong()
            val (upl, upct) = InvestmentAccountingEngine.calculateFundUnrealizedPL(f)
            sb.append("\"${escCsv(f.fundName)}\",\"${escCsv(f.fundManager)}\",\"${f.fundType.localizedLabel(isIndonesian)}\",${String.format(Locale.US, "%.4f", f.totalUnits)},${String.format(Locale.US, "%.2f", f.avgNav)},${String.format(Locale.US, "%.2f", f.currentNav)},${f.totalCostBasis},$mv,$upl,${String.format(Locale.US, "%.2f", upct)},${String.format(Locale.US, "%.2f", f.totalDistributionsReinvested)}\n")
        }

        if (isIndonesian) {
            sb.append("\nBUKU TRANSAKSI & DISTRIBUSI REKSA DANA\n")
            sb.append("Tanggal,Nama Reksa Dana,Aksi,Unit,NAB per Unit (IDR),Nominal Bruto (IDR),Biaya (IDR),Realized P&L (IDR),Catatan\n")
        } else {
            sb.append("\nMUTUAL FUND TRANSACTION & DISTRIBUTION LEDGER\n")
            sb.append("Date,Fund Name,Action,Units,NAV per Unit (IDR),Gross Amount (IDR),Fee (IDR),Realized P&L (IDR),Notes\n")
        }
        for (tx in fundLedger) {
            val actionWithStatus = if (tx.settlementStatus != SwitchSettlementStatuses.SETTLED) {
                "${tx.actionType.localizedLabel(isIndonesian)} (${tx.settlementStatus})"
            } else {
                tx.actionType.localizedLabel(isIndonesian)
            }
            sb.append("\"${dateTimeFormat.format(Date(tx.dateMillis))}\",\"${escCsv(tx.tickerOrName)}\",\"$actionWithStatus\",${String.format(Locale.US, "%.4f", tx.unitsOrLots)},${String.format(Locale.US, "%.2f", tx.effectivePricePerUnit())},${String.format(Locale.US, "%.2f", tx.effectiveGrossAmount())},${tx.feeAmount},${tx.realizedProfitLoss ?: 0},\"${escCsv(tx.notes ?: "")}\"\n")
        }
        return sb.toString()
    }

    fun generateMutualFundPdf(
        outputStream: OutputStream,
        funds: List<MutualFundHoldingEntity>,
        ledger: List<InvestmentTransactionEntity>,
        generatedAtMillis: Long = System.currentTimeMillis(),
        isIndonesian: Boolean = true
    ) {
        val summary = InvestmentAccountingEngine.summarizeMutualFundPortfolio(funds)
        val activeFunds = funds.filter { it.totalUnits > 0.00001 }
        val fundLedger = ledger.filter { it.assetType == AssetType.MUTUAL_FUND }
        val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", localeFor(isIndonesian))
        val dateOnlyFormat = SimpleDateFormat("dd/MM/yyyy", localeFor(isIndonesian))

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = Color.parseColor("#0B0F14")
        canvas.drawRect(0f, 0f, 595f, 96f, paint)
        paint.color = Color.parseColor("#06B6D4")
        paint.textSize = 21f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(
            if (isIndonesian) "VELORA — Laporan Portofolio Reksa Dana" else "VELORA — Mutual Fund Portfolio Report",
            32f,
            44f,
            paint
        )

        paint.color = Color.WHITE
        paint.textSize = 10f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText(
            if (isIndonesian) {
                "Dibuat: ${dateTimeFormat.format(Date(generatedAtMillis))}   |   Mata Uang: IDR (Rp)"
            } else {
                "Generated: ${dateTimeFormat.format(Date(generatedAtMillis))}   |   Currency: IDR (Rp)"
            },
            32f,
            68f,
            paint
        )

        // Summary Box
        paint.color = Color.parseColor("#F1F5F9")
        canvas.drawRoundRect(32f, 110f, 563f, 206f, 8f, 8f, paint)

        paint.color = Color.DKGRAY
        paint.textSize = 9f
        canvas.drawText(if (isIndonesian) "MODAL TUNAI" else "CASH INVESTED", 48f, 130f, paint)
        canvas.drawText(if (isIndonesian) "NILAI PASAR" else "MARKET VALUE", 215f, 130f, paint)
        canvas.drawText(if (isIndonesian) "TOTAL UNIT" else "TOTAL UNITS", 390f, 130f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 12f
        paint.color = Color.parseColor("#0F172A")
        canvas.drawText(FinanceCalculator.formatRupiah(summary.totalInvestedCapital), 48f, 148f, paint)
        canvas.drawText(FinanceCalculator.formatRupiah(summary.currentMarketValue), 215f, 148f, paint)
        canvas.drawText(LocaleNumberParser.formatUnits(summary.totalUnitsOwned), 390f, 148f, paint)

        paint.typeface = Typeface.DEFAULT
        paint.textSize = 9f
        paint.color = Color.DKGRAY
        canvas.drawText("UNREALIZED P&L", 48f, 172f, paint)
        canvas.drawText("REALIZED P&L", 215f, 172f, paint)
        canvas.drawText(if (isIndonesian) "REINVESTASI DIV." else "REINVESTED DIST.", 390f, 172f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 11f
        paint.color = if (summary.unrealizedPnl >= 0) Color.parseColor("#10B981") else Color.parseColor("#EF4444")
        canvas.drawText("${FinanceCalculator.formatRupiah(summary.unrealizedPnl)} (${String.format(Locale.US, "%.2f", summary.unrealizedPnlPercent)}%)", 48f, 190f, paint)
        paint.color = if (summary.realizedPnl >= 0) Color.parseColor("#10B981") else Color.parseColor("#EF4444")
        canvas.drawText(FinanceCalculator.formatRupiah(summary.realizedPnl), 215f, 190f, paint)
        paint.color = Color.parseColor("#0891B2")
        canvas.drawText(LocaleNumberParser.formatDecimalRupiah(summary.totalDistributionsReinvested), 390f, 190f, paint)

        var y = 228f
        paint.color = Color.parseColor("#1E293B")
        canvas.drawRect(32f, y, 563f, y + 20f, paint)
        paint.color = Color.WHITE
        paint.textSize = 8.5f
        canvas.drawText(if (isIndonesian) "NAMA REKSA DANA" else "FUND NAME", 40f, y + 13f, paint)
        canvas.drawText(if (isIndonesian) "UNIT" else "UNITS", 185f, y + 13f, paint)
        canvas.drawText(if (isIndonesian) "AVG NAB" else "AVG NAV", 260f, y + 13f, paint)
        canvas.drawText(if (isIndonesian) "NAB KINI" else "CUR NAV", 335f, y + 13f, paint)
        canvas.drawText(if (isIndonesian) "NILAI" else "VALUE", 410f, y + 13f, paint)
        canvas.drawText("P&L", 490f, y + 13f, paint)
        y += 34f

        paint.typeface = Typeface.DEFAULT
        paint.textSize = 8.5f
        for (f in activeFunds.take(12)) {
            val mv = (f.totalUnits * f.currentNav).roundToLong()
            val (upl, _) = InvestmentAccountingEngine.calculateFundUnrealizedPL(f)
            paint.color = Color.BLACK
            canvas.drawText(f.fundName.take(22), 40f, y, paint)
            canvas.drawText(LocaleNumberParser.formatUnits(f.totalUnits), 185f, y, paint)
            canvas.drawText(String.format(Locale.GERMAN, "%,.2f", f.avgNav), 260f, y, paint)
            canvas.drawText(String.format(Locale.GERMAN, "%,.2f", f.currentNav), 335f, y, paint)
            canvas.drawText(FinanceCalculator.formatRupiah(mv), 410f, y, paint)
            paint.color = if (upl >= 0) Color.parseColor("#10B981") else Color.parseColor("#EF4444")
            canvas.drawText(FinanceCalculator.formatRupiah(upl), 490f, y, paint)
            paint.color = Color.parseColor("#E2E8F0")
            canvas.drawLine(32f, y + 5f, 563f, y + 5f, paint)
            y += 19f
        }

        y += 14f
        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(
            if (isIndonesian) "Transaksi & Distribusi Reinvestasi Dividen" else "Transactions & Reinvested Distributions",
            32f,
            y,
            paint
        )
        y += 10f

        paint.color = Color.parseColor("#334155")
        canvas.drawRect(32f, y, 563f, y + 18f, paint)
        paint.color = Color.WHITE
        paint.textSize = 8f
        canvas.drawText(if (isIndonesian) "TANGGAL" else "DATE", 40f, y + 12f, paint)
        canvas.drawText(if (isIndonesian) "REKSA DANA" else "FUND", 105f, y + 12f, paint)
        canvas.drawText(if (isIndonesian) "AKSI" else "ACTION", 215f, y + 12f, paint)
        canvas.drawText(if (isIndonesian) "UNIT" else "UNITS", 325f, y + 12f, paint)
        canvas.drawText(if (isIndonesian) "NAB" else "NAV", 400f, y + 12f, paint)
        canvas.drawText(if (isIndonesian) "NOMINAL" else "AMOUNT", 475f, y + 12f, paint)
        y += 30f

        paint.typeface = Typeface.DEFAULT
        paint.textSize = 8f
        for (tx in fundLedger.take(15)) {
            if (y > 790f) break
            val actionWithStatus = if (tx.settlementStatus != SwitchSettlementStatuses.SETTLED) {
                "${tx.actionType.localizedLabel(isIndonesian)} (${tx.settlementStatus})"
            } else {
                tx.actionType.localizedLabel(isIndonesian)
            }
            paint.color = Color.DKGRAY
            canvas.drawText(dateOnlyFormat.format(Date(tx.dateMillis)), 40f, y, paint)
            canvas.drawText(tx.tickerOrName.take(18), 105f, y, paint)
            canvas.drawText(actionWithStatus.take(18), 215f, y, paint)
            canvas.drawText(LocaleNumberParser.formatUnits(tx.unitsOrLots), 325f, y, paint)
            canvas.drawText(String.format(Locale.GERMAN, "%,.2f", tx.effectivePricePerUnit()), 400f, y, paint)
            canvas.drawText(LocaleNumberParser.formatDecimalRupiah(tx.effectiveGrossAmount()), 475f, y, paint)
            y += 17f
        }

        paint.color = Color.GRAY
        paint.textSize = 8f
        canvas.drawText(
            if (isIndonesian) "VELORA Laporan Portofolio Reksa Dana Offline-First" else "VELORA Offline-First Mutual Fund Portfolio Report",
            32f,
            818f,
            paint
        )

        doc.finishPage(page)
        doc.writeTo(outputStream)
        doc.close()
    }

    fun generateMutualFundXlsx(
        outputStream: OutputStream,
        funds: List<MutualFundHoldingEntity>,
        ledger: List<InvestmentTransactionEntity>,
        generatedAtMillis: Long = System.currentTimeMillis(),
        isIndonesian: Boolean = true
    ) {
        val summary = InvestmentAccountingEngine.summarizeMutualFundPortfolio(funds)
        val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", localeFor(isIndonesian))
        val summaryRows = if (isIndonesian) {
            listOf(
                listOf("VELORA Laporan Portofolio Reksa Dana", ""),
                listOf("Tanggal Dibuat", dateTimeFormat.format(Date(generatedAtMillis))),
                listOf("Mata Uang", "IDR"),
                listOf("Total Modal Tunai Diinvestasikan", summary.totalInvestedCapital.toString()),
                listOf("Nilai Pasar Saat Ini", summary.currentMarketValue.toString()),
                listOf("Total Unit Dimiliki", LocaleNumberParser.formatUnits(summary.totalUnitsOwned)),
                listOf("Unrealized P&L", summary.unrealizedPnl.toString()),
                listOf("Unrealized P&L (%)", String.format(Locale.US, "%.2f", summary.unrealizedPnlPercent)),
                listOf("Realized P&L", summary.realizedPnl.toString()),
                listOf("Total Distribusi Reinvestasi", String.format(Locale.US, "%.2f", summary.totalDistributionsReinvested)),
                listOf("Total P&L", summary.totalPnl.toString())
            )
        } else {
            listOf(
                listOf("VELORA Mutual Fund Portfolio Report", ""),
                listOf("Generated Date", dateTimeFormat.format(Date(generatedAtMillis))),
                listOf("Currency", "IDR"),
                listOf("Total Cash Invested Capital", summary.totalInvestedCapital.toString()),
                listOf("Current Market Value", summary.currentMarketValue.toString()),
                listOf("Total Units Owned", LocaleNumberParser.formatUnits(summary.totalUnitsOwned)),
                listOf("Unrealized P&L", summary.unrealizedPnl.toString()),
                listOf("Unrealized P&L (%)", String.format(Locale.US, "%.2f", summary.unrealizedPnlPercent)),
                listOf("Realized P&L", summary.realizedPnl.toString()),
                listOf("Total Reinvested Distributions", String.format(Locale.US, "%.2f", summary.totalDistributionsReinvested)),
                listOf("Total P&L", summary.totalPnl.toString())
            )
        }
        val holdingsRows = mutableListOf(
            if (isIndonesian) {
                listOf("Nama Reksa Dana", "Manajer Investasi", "Kategori", "Total Unit", "Avg NAB", "NAB Terkini", "Modal Tunai", "Nilai Pasar", "Unrealized P&L", "Realized P&L", "Distribusi Reinvestasi")
            } else {
                listOf("Fund Name", "Manager", "Category", "Total Units", "Avg NAV", "Current NAV", "Cost Basis", "Market Value", "Unrealized P&L", "Realized P&L", "Reinvested Distributions")
            }
        )
        for (f in funds.filter { it.totalUnits > 0.00001 }) {
            val mv = (f.totalUnits * f.currentNav).roundToLong()
            val (upl, _) = InvestmentAccountingEngine.calculateFundUnrealizedPL(f)
            holdingsRows.add(
                listOf(
                    f.fundName, f.fundManager, f.fundType.localizedLabel(isIndonesian),
                    LocaleNumberParser.formatUnits(f.totalUnits),
                    String.format(Locale.US, "%.2f", f.avgNav),
                    String.format(Locale.US, "%.2f", f.currentNav),
                    f.totalCostBasis.toString(), mv.toString(), upl.toString(),
                    f.realizedPnlTotal.toString(),
                    String.format(Locale.US, "%.2f", f.totalDistributionsReinvested)
                )
            )
        }
        val ledgerRows = mutableListOf(
            if (isIndonesian) {
                listOf("Tanggal", "Nama Reksa Dana", "Aksi", "Unit", "NAB per Unit", "Nominal Bruto", "Biaya", "Realized P&L", "Catatan")
            } else {
                listOf("Date", "Fund Name", "Action", "Units", "NAV per Unit", "Gross Amount", "Fee", "Realized P&L", "Notes")
            }
        )
        for (tx in ledger.filter { it.assetType == AssetType.MUTUAL_FUND }) {
            val actionWithStatus = if (tx.settlementStatus != SwitchSettlementStatuses.SETTLED) {
                "${tx.actionType.localizedLabel(isIndonesian)} (${tx.settlementStatus})"
            } else {
                tx.actionType.localizedLabel(isIndonesian)
            }
            ledgerRows.add(
                listOf(
                    dateTimeFormat.format(Date(tx.dateMillis)),
                    tx.tickerOrName,
                    actionWithStatus,
                    LocaleNumberParser.formatUnits(tx.unitsOrLots),
                    String.format(Locale.US, "%.2f", tx.effectivePricePerUnit()),
                    String.format(Locale.US, "%.2f", tx.effectiveGrossAmount()),
                    tx.feeAmount.toString(),
                    (tx.realizedProfitLoss ?: 0L).toString(),
                    tx.notes ?: ""
                )
            )
        }

        writeXlsxWorkbook(
            outputStream = outputStream,
            sheets = listOf(
                (if (isIndonesian) "Ringkasan" else "Summary") to summaryRows,
                (if (isIndonesian) "Kepemilikan" else "Holdings") to holdingsRows,
                (if (isIndonesian) "Distribusi & Tx" else "Distributions & Tx") to ledgerRows
            )
        )
    }

    // =========================================================================
    // MINIMAL GENUINE OPENXML (.xlsx) GENERATOR
    // =========================================================================

    private fun writeXlsxWorkbook(
        outputStream: OutputStream,
        sheets: List<Pair<String, List<List<String>>>>
    ) {
        ZipOutputStream(outputStream).use { zip ->
            val sheetOverrides = sheets.indices.joinToString("") { idx ->
                "<Override PartName=\"/xl/worksheets/sheet${idx + 1}.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
            }
            writeZipEntry(
                zip,
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  $sheetOverrides
</Types>"""
            )

            writeZipEntry(
                zip,
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )

            val sheetElements = sheets.mapIndexed { idx, (name, _) ->
                "<sheet name=\"${escXml(name.take(31))}\" sheetId=\"${idx + 1}\" r:id=\"rId${idx + 1}\"/>"
            }.joinToString("")
            writeZipEntry(
                zip,
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>$sheetElements</sheets>
</workbook>"""
            )

            val relElements = sheets.indices.joinToString("") { idx ->
                "<Relationship Id=\"rId${idx + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet${idx + 1}.xml\"/>"
            }
            writeZipEntry(
                zip,
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  $relElements
</Relationships>"""
            )

            sheets.forEachIndexed { idx, (_, rows) ->
                writeZipEntry(zip, "xl/worksheets/sheet${idx + 1}.xml", buildWorksheetXml(rows))
            }
        }
    }

    private fun buildWorksheetXml(rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rowNum = rIdx + 1
            sb.append("<row r=\"$rowNum\">")
            row.forEachIndexed { cIdx, cellVal ->
                val ref = "${colName(cIdx)}$rowNum"
                val num = cellVal.toDoubleOrNull()
                if (num != null && !num.isNaN() && !num.isInfinite() && !cellVal.startsWith("0") || cellVal == "0") {
                    sb.append("<c r=\"$ref\"><v>$cellVal</v></c>")
                } else {
                    sb.append("<c r=\"$ref\" t=\"inlineStr\"><is><t>${escXml(cellVal)}</t></is></c>")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun colName(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun writeZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun escCsv(s: String): String = s.replace("\"", "\"\"")

    private fun escXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
