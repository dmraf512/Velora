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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.model.AccountEntity
import com.example.data.model.AppLanguage
import com.example.data.model.CategoryEntity
import com.example.domain.CsvImportPreview
import com.example.domain.CsvImportRow
import com.example.domain.FinanceCalculator
import com.example.domain.SplitAllocationInput
import com.example.domain.SplitTransactionEngine
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.v200Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGoldChampagne
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericSmallStyle

data class EditableSplitRow(
    val id: Int,
    var categoryId: Long?,
    var rawValue: String,
    var note: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitTransactionDialog(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirmSplit: (
        title: String,
        totalAmount: Long,
        accountId: Long,
        inputs: List<SplitAllocationInput>,
        byPercentages: Boolean
    ) -> Unit
) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val copy = remember(language) { v200Copy(language) }

    var title by remember { mutableStateOf("") }
    var totalAmountRaw by remember { mutableStateOf("") }
    var splitMode by remember { mutableIntStateOf(0) } // 0 = Amount, 1 = Percent
    var selectedAccountId by remember(accounts) {
        mutableStateOf(accounts.firstOrNull { !it.isDeleted }?.id ?: 0L)
    }
    var accExpanded by remember { mutableStateOf(false) }

    val rows = remember {
        mutableStateListOf(
            EditableSplitRow(1, categories.getOrNull(0)?.id, "", ""),
            EditableSplitRow(2, categories.getOrNull(1)?.id ?: categories.firstOrNull()?.id, "", "")
        )
    }
    var nextRowId by remember { mutableIntStateOf(3) }

    val parentTotal = totalAmountRaw.toLongOrNull() ?: 0L
    val inputs = remember(rows.toList(), splitMode) {
        rows.map { r ->
            if (splitMode == 0) {
                SplitAllocationInput(
                    categoryId = r.categoryId,
                    amount = r.rawValue.toLongOrNull() ?: 0L,
                    notes = r.note.ifBlank { null }
                )
            } else {
                SplitAllocationInput(
                    categoryId = r.categoryId,
                    percentage = r.rawValue.toDoubleOrNull() ?: 0.0,
                    notes = r.note.ifBlank { null }
                )
            }
        }
    }

    val validation = remember(parentTotal, inputs, splitMode) {
        if (splitMode == 0) {
            SplitTransactionEngine.buildSplitsByAmounts(0L, parentTotal, inputs)
        } else {
            SplitTransactionEngine.buildSplitsByPercentages(0L, parentTotal, inputs)
        }
    }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = copy.splitTransactionTitle,
        subtitle = copy.splitExactMatchError,
        headerIcon = Icons.Default.CallSplit,
        headerTint = VeloraGoldChampagne,
        confirmText = strings.save,
        confirmEnabled = title.isNotBlank() && selectedAccountId > 0L && rows.size >= 2 && validation.isValid,
        confirmTag = "split_save_button",
        onConfirm = {
            onConfirmSplit(title.trim(), parentTotal, selectedAccountId, inputs, splitMode == 1)
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(if (language == AppLanguage.ID) "Judul Transaksi Induk" else "Parent Transaction Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("split_title_input")
            )

            OutlinedTextField(
                value = totalAmountRaw,
                onValueChange = { totalAmountRaw = it.filter(Char::isDigit) },
                label = { Text(if (language == AppLanguage.ID) "Total Nominal Induk" else "Parent Total Amount") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("split_total_input")
            )

            ExposedDropdownMenuBox(expanded = accExpanded, onExpandedChange = { accExpanded = it }) {
                val accName = accounts.find { it.id == selectedAccountId }?.name ?: "-"
                OutlinedTextField(
                    value = accName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (language == AppLanguage.ID) "Rekening" else "Account") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accExpanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) {
                    accounts.filter { !it.isDeleted }.forEach { acc ->
                        DropdownMenuItem(
                            text = { Text(acc.name) },
                            onClick = { selectedAccountId = acc.id; accExpanded = false }
                        )
                    }
                }
            }

            VeloraSegmentedBar(
                options = listOf(copy.splitByAmount, copy.splitByPercent),
                selectedIndex = splitMode,
                onSelect = { splitMode = it }
            )

            rows.forEachIndexed { idx, row ->
                var catExp by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = catExp,
                        onExpandedChange = { catExp = it },
                        modifier = Modifier.weight(1.1f)
                    ) {
                        val cName = categories.find { it.id == row.categoryId }?.name ?: "-"
                        OutlinedTextField(
                            value = cName,
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExp) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = catExp, onDismissRequest = { catExp = false }) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = {
                                        rows[idx] = row.copy(categoryId = cat.id)
                                        catExp = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = row.rawValue,
                        onValueChange = { input ->
                            val clean = if (splitMode == 0) input.filter(Char::isDigit) else input.filter { it.isDigit() || it == '.' }
                            rows[idx] = row.copy(rawValue = clean)
                        },
                        label = { Text(if (splitMode == 0) "Rp" else "%") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )

                    if (rows.size > 2) {
                        IconButton(onClick = { rows.removeAt(idx) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = CrimsonExpense)
                        }
                    }
                }
            }

            TextButton(
                onClick = {
                    rows.add(EditableSplitRow(nextRowId++, categories.firstOrNull()?.id, "", ""))
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(" ${copy.splitAddLine}")
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background((if (validation.isValid) EmeraldIncome else AmberLiability).copy(alpha = 0.14f))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(copy.splitRemainingLabel, style = MaterialTheme.typography.labelSmall)
                Text(
                    text = FinanceCalculator.formatRupiah(validation.remainingDelta),
                    style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                    color = if (validation.isValid) EmeraldIncome else CrimsonExpense
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReconcileAccountDialog(
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirmReconcile: (accountId: Long, actualBalance: Long, note: String) -> Unit
) {
    val language = LocalAppLanguage.current
    val copy = remember(language) { v200Copy(language) }
    val activeAccounts = remember(accounts) { accounts.filter { !it.isDeleted } }
    var selectedAccountId by remember(activeAccounts) { mutableStateOf(activeAccounts.firstOrNull()?.id ?: 0L) }
    var statementRaw by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    val selectedAcc = activeAccounts.find { it.id == selectedAccountId }
    val parsedStatement = statementRaw.toLongOrNull()
    val delta = if (selectedAcc != null && parsedStatement != null) parsedStatement - selectedAcc.currentBalance else 0L

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = copy.reconcileAccountTitle,
        subtitle = copy.reconcileIsolatedNote,
        headerIcon = Icons.Default.AccountBalance,
        headerTint = ElectricCyan,
        confirmText = if (language == AppLanguage.ID) "Simpan Rekonsiliasi" else "Post Reconciliation",
        confirmEnabled = selectedAcc != null && parsedStatement != null,
        confirmTag = "reconcile_confirm_button",
        onConfirm = {
            if (selectedAcc != null && parsedStatement != null) {
                onConfirmReconcile(selectedAcc.id, parsedStatement, note.trim())
            }
        },
        dismissText = if (language == AppLanguage.ID) "Batal" else "Cancel",
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(
                    value = selectedAcc?.let { "${it.name} (${FinanceCalculator.formatCurrency(it.currentBalance, it.currencyCode)})" } ?: "-",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (language == AppLanguage.ID) "Pilih Rekening" else "Select Account") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    activeAccounts.forEach { acc ->
                        DropdownMenuItem(
                            text = { Text("${acc.name} — ${FinanceCalculator.formatCurrency(acc.currentBalance, acc.currencyCode)}") },
                            onClick = { selectedAccountId = acc.id; expanded = false }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = statementRaw,
                onValueChange = { statementRaw = it.filter { ch -> ch.isDigit() || ch == '-' } },
                label = { Text(copy.reconcileStatementBalance) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("reconcile_statement_input")
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(if (language == AppLanguage.ID) "Catatan (Opsional)" else "Note (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (selectedAcc != null && parsedStatement != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ElectricCyan.copy(alpha = 0.12f))
                        .border(1.dp, ElectricCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(copy.reconcileDeltaLabel, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = (if (delta >= 0) "+" else "") + FinanceCalculator.formatCurrency(delta, selectedAcc.currencyCode),
                        style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                        color = if (delta >= 0) EmeraldIncome else CrimsonExpense
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CsvImportExportDialog(
    accounts: List<AccountEntity>,
    onParseCsv: (String) -> CsvImportPreview,
    onCommitImport: (List<CsvImportRow>, Long, Boolean) -> Unit,
    onExportCsv: () -> String,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val copy = remember(language) { v200Copy(language) }
    val activeAccounts = remember(accounts) { accounts.filter { !it.isDeleted } }

    var csvInput by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<CsvImportPreview?>(null) }
    var skipDuplicates by remember { mutableStateOf(true) }
    var selectedAccountId by remember(activeAccounts) { mutableStateOf(activeAccounts.firstOrNull()?.id ?: 0L) }
    var accExp by remember { mutableStateOf(false) }
    var exportedCsv by remember { mutableStateOf<String?>(null) }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = copy.csvBankImportTitle,
        subtitle = "date,title,type,amount,category,notes",
        headerIcon = Icons.Default.TableView,
        headerTint = VeloraGoldChampagne,
        confirmText = if (preview != null && preview!!.parsedRows.isNotEmpty()) {
            if (language == AppLanguage.ID) "Impor ${preview!!.newRowsCount} Baris" else "Import ${preview!!.newRowsCount} Rows"
        } else null,
        confirmEnabled = preview != null && selectedAccountId > 0L,
        onConfirm = {
            preview?.let { p ->
                onCommitImport(p.parsedRows, selectedAccountId, skipDuplicates)
                onDismiss()
            }
        },
        dismissText = if (language == AppLanguage.ID) "Tutup" else "Close",
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExposedDropdownMenuBox(expanded = accExp, onExpandedChange = { accExp = it }) {
                OutlinedTextField(
                    value = activeAccounts.find { it.id == selectedAccountId }?.name ?: "-",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (language == AppLanguage.ID) "Rekening Tujuan" else "Target Account") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accExp) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = accExp, onDismissRequest = { accExp = false }) {
                    activeAccounts.forEach { acc ->
                        DropdownMenuItem(text = { Text(acc.name) }, onClick = { selectedAccountId = acc.id; accExp = false })
                    }
                }
            }

            OutlinedTextField(
                value = csvInput,
                onValueChange = { csvInput = it },
                label = { Text(if (language == AppLanguage.ID) "Tempel konten CSV bank" else "Paste bank CSV rows") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth().testTag("csv_import_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { preview = onParseCsv(csvInput) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (language == AppLanguage.ID) "Pratinjau CSV" else "Preview CSV")
                }
                OutlinedButton(
                    onClick = { exportedCsv = onExportCsv() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(copy.csvExportAllTitle, maxLines = 1)
                }
            }

            preview?.let { p ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = skipDuplicates, onCheckedChange = { skipDuplicates = it })
                    Text(
                        text = if (language == AppLanguage.ID) {
                            "Lewati duplikat (${p.duplicateRowsCount} duplikat, ${p.newRowsCount} baru, ${p.skippedMalformedCount} dilewati)"
                        } else {
                            "Skip duplicates (${p.duplicateRowsCount} duplicate, ${p.newRowsCount} new, ${p.skippedMalformedCount} malformed)"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            exportedCsv?.let { out ->
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = out.take(2000),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("CSV Export Preview") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
