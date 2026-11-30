package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.FxRateEntity
import com.example.data.model.SecurityEventEntity
import com.example.domain.BackupPreviewSummary
import com.example.domain.FxCurrencyEngine
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.v200Copy
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGoldChampagne
import com.example.ui.theme.VeloraNumericSmallStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiCurrencyFxDialog(
    baseCurrency: String,
    fxRates: List<FxRateEntity>,
    onChangeBaseCurrency: (String) -> Unit,
    onSaveManualRate: (source: String, target: String, rate: Double) -> Unit,
    onDeleteRate: (FxRateEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val copy = remember(language) { v200Copy(language) }

    var baseExpanded by remember { mutableStateOf(false) }
    var srcCurrency by remember { mutableStateOf("USD") }
    var srcExpanded by remember { mutableStateOf(false) }
    var rateRaw by remember { mutableStateOf("") }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = copy.multiCurrencyTitle,
        subtitle = copy.unconvertedNativeLabel,
        headerIcon = Icons.Default.CurrencyExchange,
        headerTint = VeloraGoldChampagne,
        dismissText = if (language == AppLanguage.ID) "Selesai" else "Done",
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExposedDropdownMenuBox(expanded = baseExpanded, onExpandedChange = { baseExpanded = it }) {
                OutlinedTextField(
                    value = baseCurrency,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(copy.baseCurrencyLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = baseExpanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = baseExpanded, onDismissRequest = { baseExpanded = false }) {
                    FxCurrencyEngine.SUPPORTED_CURRENCIES.forEach { cur ->
                        DropdownMenuItem(
                            text = { Text(cur) },
                            onClick = { onChangeBaseCurrency(cur); baseExpanded = false }
                        )
                    }
                }
            }

            Text(
                text = copy.addManualFxPair,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = ElectricCyan
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExposedDropdownMenuBox(
                    expanded = srcExpanded,
                    onExpandedChange = { srcExpanded = it },
                    modifier = Modifier.weight(0.9f)
                ) {
                    OutlinedTextField(
                        value = srcCurrency,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Pair -> $baseCurrency") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = srcExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = srcExpanded, onDismissRequest = { srcExpanded = false }) {
                        FxCurrencyEngine.SUPPORTED_CURRENCIES.filter { it != baseCurrency }.forEach { cur ->
                            DropdownMenuItem(
                                text = { Text(cur) },
                                onClick = { srcCurrency = cur; srcExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = rateRaw,
                    onValueChange = { input -> rateRaw = input.filter { it.isDigit() || it == '.' } },
                    label = { Text("1 $srcCurrency = ? $baseCurrency") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1.1f).testTag("fx_rate_input")
                )
            }

            OutlinedButton(
                onClick = {
                    val parsed = rateRaw.toDoubleOrNull() ?: 0.0
                    if (parsed > 0.0 && srcCurrency != baseCurrency) {
                        onSaveManualRate(srcCurrency, baseCurrency, parsed)
                        rateRaw = ""
                    }
                },
                enabled = (rateRaw.toDoubleOrNull() ?: 0.0) > 0.0 && srcCurrency != baseCurrency,
                modifier = Modifier.fillMaxWidth().testTag("fx_save_rate_button")
            ) {
                Text(copy.addManualFxPair)
            }

            if (fxRates.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    fxRates.forEach { rate ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "1 ${rate.sourceCurrency} = ${rate.rate} ${rate.targetCurrency}",
                                    style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = rate.rateSource.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                            }
                            IconButton(onClick = { onDeleteRate(rate) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = CrimsonExpense)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BackupPreviewConfirmDialog(
    summary: BackupPreviewSummary,
    onConfirmRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val copy = remember(language) { v200Copy(language) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()) }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = copy.backupPreviewTitle,
        subtitle = "Format v${summary.schemaVersion} • ${dateFmt.format(Date(summary.exportedAtMillis))}",
        headerIcon = Icons.Default.Backup,
        headerTint = VeloraGoldChampagne,
        confirmText = copy.backupPreviewConfirm,
        confirmTag = "backup_preview_confirm_button",
        onConfirm = onConfirmRestore,
        dismissText = if (language == AppLanguage.ID) "Batal" else "Cancel",
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PreviewMetricLine(if (language == AppLanguage.ID) "Rekening" else "Accounts", summary.accountsCount.toString())
            PreviewMetricLine(if (language == AppLanguage.ID) "Transaksi" else "Transactions", summary.transactionsCount.toString())
            PreviewMetricLine(if (language == AppLanguage.ID) "Anggaran & Riwayat" else "Budgets & Runs", "${summary.budgetsCount} / ${summary.recurringExecutionsCount}")
            PreviewMetricLine(if (language == AppLanguage.ID) "Tagihan & Jadwal" else "Recurring & Bills", summary.billsCount.toString())
            PreviewMetricLine(if (language == AppLanguage.ID) "Target Tabungan" else "Savings Goals", summary.goalsCount.toString())
            PreviewMetricLine(if (language == AppLanguage.ID) "Utang & PayLater" else "Debt Profiles", summary.debtProfilesCount.toString())
            PreviewMetricLine(if (language == AppLanguage.ID) "Investasi (Saham + RD)" else "Investments", "${summary.stocksCount + summary.fundsCount}")
            PreviewMetricLine(if (language == AppLanguage.ID) "Kurs FX & Aturan" else "FX Rates & Rules", "${summary.fxRatesCount} FX / ${summary.rulesCount} Rules")
        }
    }
}

@Composable
private fun PreviewMetricLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold), color = VeloraGoldChampagne)
    }
}

@Composable
fun SecurityActivityLogDialog(
    logs: List<SecurityEventEntity>,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val copy = remember(language) { v200Copy(language) }
    val fmt = remember { SimpleDateFormat("dd MMM HH:mm:ss", Locale.getDefault()) }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = copy.securityActivityLogTitle,
        headerIcon = Icons.Default.Security,
        headerTint = ElectricCyan,
        dismissText = if (language == AppLanguage.ID) "Tutup" else "Close",
        onDismissAction = onDismiss
    ) {
        if (logs.isEmpty()) {
            Text(
                text = if (language == AppLanguage.ID) "Belum ada aktivitas keamanan tercatat." else "No security events logged yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                logs.take(30).forEach { log ->
                    val statusTint = if (log.isSuccess) EmeraldIncome else CrimsonExpense
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .border(1.dp, statusTint.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = log.eventType.name,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = statusTint
                            )
                            Text(
                                text = log.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = fmt.format(Date(log.timestampMillis)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
