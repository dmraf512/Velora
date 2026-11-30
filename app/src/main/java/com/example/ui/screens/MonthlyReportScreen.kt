package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.AppLanguage
import com.example.domain.BudgetEngine2
import com.example.domain.FinanceCalculator
import com.example.domain.MonthlyReportEngine
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraMetricTile
import com.example.ui.components.VeloraSectionHeader
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.v200Copy
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGoldChampagne
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericSmallStyle
import com.example.ui.viewmodel.VeloraViewModel
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun MonthlyReportScreen(
    viewModel: VeloraViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val copy = remember(language) { v200Copy(language) }
    val isId = language == AppLanguage.ID

    val report by viewModel.v2.monthlyReport.collectAsState()
    val monthKey by viewModel.v2.selectedReportMonthKey.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()

    fun shiftMonth(delta: Int) {
        val (start, _) = BudgetEngine2.periodBounds(com.example.data.model.BudgetPeriodType.MONTHLY, monthKey)
        val cal = Calendar.getInstance().apply {
            timeInMillis = start
            add(Calendar.MONTH, delta)
        }
        viewModel.v2.setSelectedReportMonthKey(SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time))
    }

    fun shareFile(file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, copy.monthlyReportTitle))
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                VeloraSubScreenTopBar(
                    title = copy.monthlyReportTitle,
                    subtitle = monthKey,
                    onBack = onBack,
                    modifier = Modifier.veloraContentWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .veloraContentWidth()
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { shiftMonth(-1) }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month")
                    }
                    Text(
                        text = monthKey,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = VeloraGoldChampagne
                    )
                    IconButton(onClick = { shiftMonth(1) }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next month")
                    }
                }
            }

            // 1-4: Income, Expense, Surplus/Deficit, Saving Rate
            item {
                VeloraHeroCard(
                    accentColor = if (report.surplusOrDeficit >= 0) EmeraldIncome else CrimsonExpense,
                    modifier = Modifier.veloraContentWidth()
                ) {
                    Text(
                        text = if (isId) "Surplus / Defisit Bulanan" else "Monthly Surplus / Deficit",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (hideBalance) "Rp ••••••••" else FinanceCalculator.formatRupiah(report.surplusOrDeficit),
                        style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                        color = if (report.surplusOrDeficit >= 0) EmeraldIncome else CrimsonExpense
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VeloraMetricTile(
                            label = if (isId) "Pemasukan" else "Income",
                            value = if (hideBalance) "••••" else FinanceCalculator.formatCompact(report.totalIncome),
                            icon = Icons.Default.TrendingUp,
                            accentColor = EmeraldIncome,
                            modifier = Modifier.weight(1f)
                        )
                        VeloraMetricTile(
                            label = if (isId) "Pengeluaran" else "Expenses",
                            value = if (hideBalance) "••••" else FinanceCalculator.formatCompact(report.totalExpense),
                            icon = Icons.Default.TrendingUp,
                            accentColor = CrimsonExpense,
                            modifier = Modifier.weight(1f)
                        )
                        VeloraMetricTile(
                            label = if (isId) "Saving Rate" else "Saving Rate",
                            value = "${report.savingRatePercent}%",
                            icon = Icons.Default.Savings,
                            accentColor = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 5 & 6: Net Worth Change + MoM Comparisons
            item {
                VeloraCard(modifier = Modifier.veloraContentWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VeloraSectionHeader(
                            title = if (isId) "Kekayaan Bersih & Perbandingan MoM" else "Net Worth & Month-over-Month"
                        )
                        ReportRow(
                            label = if (isId) "Kekayaan Bersih Saat Ini" else "Current Net Worth",
                            value = if (hideBalance) "Rp ••••••••" else FinanceCalculator.formatRupiah(report.currentNetWorth)
                        )
                        ReportRow(
                            label = if (isId) "Perubahan Kekayaan Bulan Ini" else "Monthly Net Worth Delta",
                            value = if (hideBalance) "••••" else (if (report.netWorthChangeApprox >= 0) "+" else "") + FinanceCalculator.formatRupiah(report.netWorthChangeApprox),
                            valueColor = if (report.netWorthChangeApprox >= 0) EmeraldIncome else CrimsonExpense
                        )
                        ReportRow(
                            label = if (isId) "Perbandingan Pemasukan MoM" else "Income vs Prior Month",
                            value = report.incomeMomDeltaPercent?.let { String.format(Locale.US, "%+.1f%%", it) } ?: "N/A"
                        )
                        ReportRow(
                            label = if (isId) "Perbandingan Pengeluaran MoM" else "Expense vs Prior Month",
                            value = report.expenseMomDeltaPercent?.let { String.format(Locale.US, "%+.1f%%", it) } ?: "N/A"
                        )
                    }
                }
            }

            // 7: Largest Spending Categories
            item {
                VeloraCard(modifier = Modifier.veloraContentWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        VeloraSectionHeader(
                            title = if (isId) "Kategori Pengeluaran Terbesar" else "Largest Spending Categories"
                        )
                        if (report.largestSpendingCategories.isEmpty()) {
                            Text(
                                text = if (isId) "Belum ada pengeluaran tercatat di bulan ini." else "No expenses recorded for this month.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            report.largestSpendingCategories.forEach { cat ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(if (isId) cat.categoryNameId else cat.categoryNameEn, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                        Text(
                                            text = if (hideBalance) "•••• (${cat.sharePercent.toInt()}%)" else "${FinanceCalculator.formatRupiah(cat.amount)} (${cat.sharePercent.toInt()}%)",
                                            style = VeloraNumericSmallStyle,
                                            color = VeloraGoldChampagne
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (cat.sharePercent.toFloat() / 100f).coerceIn(0f, 1f) },
                                        color = ElectricCyan,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 8: Investment Performance Summary
            item {
                VeloraCard(modifier = Modifier.veloraContentWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VeloraSectionHeader(
                            title = if (isId) "Ringkasan Performa Investasi" else "Investment Performance Summary",
                            trailing = { Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, tint = VeloraGoldChampagne) }
                        )
                        ReportRow(
                            label = if (isId) "Nilai Pasar Portofolio" else "Portfolio Market Value",
                            value = if (hideBalance) "••••" else FinanceCalculator.formatRupiah(report.portfolioMarketValue)
                        )
                        ReportRow(
                            label = if (isId) "Unrealized P&L" else "Unrealized P&L",
                            value = if (hideBalance) "••••" else FinanceCalculator.formatRupiah(report.portfolioUnrealizedPnl),
                            valueColor = if (report.portfolioUnrealizedPnl >= 0) EmeraldIncome else CrimsonExpense
                        )
                        ReportRow(
                            label = if (isId) "Realisasi & Dividen Bulan Ini" else "Monthly Realized & Dividends",
                            value = if (hideBalance) "••••" else FinanceCalculator.formatRupiah(report.monthlyRealizedPnlAndDividends),
                            valueColor = EmeraldIncome
                        )
                    }
                }
            }

            // PDF & CSV Exports
            item {
                Row(
                    modifier = Modifier.veloraContentWidth().fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            runCatching {
                                val outDir = File(context.cacheDir, "reports").apply { mkdirs() }
                                val pdfFile = File(outDir, "VELORA_Report_$monthKey.pdf")
                                FileOutputStream(pdfFile).use { fos ->
                                    MonthlyReportEngine.generateMonthlyPdf(fos, report, isId)
                                }
                                shareFile(pdfFile, "application/pdf")
                            }.onFailure { viewModel.showToast(it.message ?: "PDF export error") }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("monthly_report_pdf_btn")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Text(" ${copy.monthlyReportExportPdf}")
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val outDir = File(context.cacheDir, "reports").apply { mkdirs() }
                                val csvFile = File(outDir, "VELORA_Report_$monthKey.csv")
                                csvFile.writeText(MonthlyReportEngine.generateMonthlyCsv(report, isId))
                                shareFile(csvFile, "text/csv")
                            }.onFailure { viewModel.showToast(it.message ?: "CSV export error") }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("monthly_report_csv_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Text(" ${copy.monthlyReportExportCsv}")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold), color = valueColor)
    }
}
