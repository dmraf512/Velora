package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountEntity
import com.example.data.model.AppLanguage
import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionSplitEntity
import com.example.data.model.TransactionType
import com.example.domain.FinanceCalculator
import com.example.domain.ReportExporter
import com.example.ui.components.CsvImportExportDialog
import com.example.ui.components.ReceiptScannerOcrDialog
import com.example.ui.components.ReconcileAccountDialog
import com.example.ui.components.SplitTransactionDialog
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraFilterPill
import com.example.ui.components.VeloraLuxuryDialog
import com.example.ui.components.VeloraPillScrollRow
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedAccountName
import com.example.ui.localization.localizedCategoryName
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.localizedTransactionTitle
import com.example.ui.localization.v130Copy
import com.example.ui.localization.v200Copy
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraNumericMediumStyle
import com.example.ui.theme.VeloraNumericSmallStyle
import com.example.ui.viewmodel.VeloraViewModel
import java.text.SimpleDateFormat
import java.util.Date

private enum class TransactionFilter {
    ALL, EXPENSE, INCOME, TRANSFER, DEBT_PAYMENT, INVESTMENTS
}

@Composable
fun TransactionsScreen(
    viewModel: VeloraViewModel,
    onOpenSmartInput: () -> Unit = {},
    onOpenSmartRules: () -> Unit = {}
) {
    val transactions by viewModel.transactions.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()
    val allSplits by viewModel.v2.transactionSplits.collectAsState()

    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy = v130Copy(language)
    val copy200 = v200Copy(language)

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(TransactionFilter.ALL) }
    var sortAscending by remember { mutableStateOf(false) }

    var selectedTransactionForDetail by remember { mutableStateOf<TransactionEntity?>(null) }
    var showOcrDialog by remember { mutableStateOf(false) }
    var showSplitDialog by remember { mutableStateOf(false) }
    var showReconcileDialog by remember { mutableStateOf(false) }
    var showCsvDialog by remember { mutableStateOf(false) }

    val filteredTransactions = remember(transactions, searchQuery, selectedFilter, sortAscending, language) {
        transactions.filter { tx ->
            val localizedTitle = localizedTransactionTitle(tx.title, language)
            val matchesQuery = searchQuery.isBlank() ||
                tx.title.contains(searchQuery, ignoreCase = true) ||
                localizedTitle.contains(searchQuery, ignoreCase = true) ||
                (tx.notes ?: "").contains(searchQuery, ignoreCase = true)
            val matchesType = when (selectedFilter) {
                TransactionFilter.ALL -> true
                TransactionFilter.EXPENSE -> tx.type == TransactionType.EXPENSE
                TransactionFilter.INCOME -> tx.type == TransactionType.INCOME
                TransactionFilter.TRANSFER -> tx.type == TransactionType.TRANSFER
                TransactionFilter.DEBT_PAYMENT -> tx.type == TransactionType.DEBT_PAYMENT
                TransactionFilter.INVESTMENTS ->
                    tx.type == TransactionType.INVESTMENT_BUY || tx.type == TransactionType.INVESTMENT_SELL
            }
            matchesQuery && matchesType
        }.sortedWith(if (sortAscending) compareBy { it.dateMillis } else compareByDescending { it.dateMillis })
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.navTransactions,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = onOpenSmartInput,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("open_smart_input_header_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = copy.smartInputQuickPill,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    IconButton(
                        onClick = { sortAscending = !sortAscending },
                        modifier = Modifier.size(48.dp).testTag("sort_transactions_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sort,
                            contentDescription = strings.sortDesc,
                            tint = if (sortAscending) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // VELORA 2.0 Transaction Power Tools Strip (#4, #5, #6, #20, #22)
            VeloraPillScrollRow {
                VeloraFilterPill(
                    label = copy200.scanReceiptTitle,
                    selected = false,
                    onClick = { showOcrDialog = true },
                    leadingIcon = Icons.Default.DocumentScanner,
                    accentColor = VeloraGold,
                    modifier = Modifier.testTag("tx_tool_ocr_scan")
                )
                VeloraFilterPill(
                    label = copy200.splitTransactionTitle,
                    selected = false,
                    onClick = { showSplitDialog = true },
                    leadingIcon = Icons.Default.CallSplit,
                    accentColor = ElectricCyan,
                    modifier = Modifier.testTag("tx_tool_split")
                )
                VeloraFilterPill(
                    label = copy200.smartRulesTitle,
                    selected = false,
                    onClick = onOpenSmartRules,
                    leadingIcon = Icons.Default.AutoFixHigh,
                    accentColor = EmeraldIncome,
                    modifier = Modifier.testTag("tx_tool_rules")
                )
                VeloraFilterPill(
                    label = copy200.reconcileAccountTitle,
                    selected = false,
                    onClick = { showReconcileDialog = true },
                    leadingIcon = Icons.Default.VerifiedUser,
                    accentColor = ElectricCyan,
                    modifier = Modifier.testTag("tx_tool_reconcile")
                )
                VeloraFilterPill(
                    label = copy200.csvBankImportTitle,
                    selected = false,
                    onClick = { showCsvDialog = true },
                    leadingIcon = Icons.Default.TableView,
                    accentColor = VeloraGold,
                    modifier = Modifier.testTag("tx_tool_csv")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchTransactions) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = strings.clearDesc)
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth().testTag("transaction_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            VeloraPillScrollRow {
                VeloraFilterPill(
                    label = strings.all,
                    selected = selectedFilter == TransactionFilter.ALL,
                    onClick = { selectedFilter = TransactionFilter.ALL }
                )
                VeloraFilterPill(
                    label = strings.expense,
                    selected = selectedFilter == TransactionFilter.EXPENSE,
                    onClick = {
                        selectedFilter = if (selectedFilter == TransactionFilter.EXPENSE) TransactionFilter.ALL else TransactionFilter.EXPENSE
                    }
                )
                VeloraFilterPill(
                    label = strings.income,
                    selected = selectedFilter == TransactionFilter.INCOME,
                    onClick = {
                        selectedFilter = if (selectedFilter == TransactionFilter.INCOME) TransactionFilter.ALL else TransactionFilter.INCOME
                    }
                )
                VeloraFilterPill(
                    label = strings.filterTransfer,
                    selected = selectedFilter == TransactionFilter.TRANSFER,
                    onClick = {
                        selectedFilter = if (selectedFilter == TransactionFilter.TRANSFER) TransactionFilter.ALL else TransactionFilter.TRANSFER
                    }
                )
                VeloraFilterPill(
                    label = strings.filterPayDebt,
                    selected = selectedFilter == TransactionFilter.DEBT_PAYMENT,
                    onClick = {
                        selectedFilter = if (selectedFilter == TransactionFilter.DEBT_PAYMENT) TransactionFilter.ALL else TransactionFilter.DEBT_PAYMENT
                    }
                )
                VeloraFilterPill(
                    label = strings.filterInvestments,
                    selected = selectedFilter == TransactionFilter.INVESTMENTS,
                    onClick = {
                        selectedFilter = if (selectedFilter == TransactionFilter.INVESTMENTS) TransactionFilter.ALL else TransactionFilter.INVESTMENTS
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredTransactions.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    VeloraEmptyState(
                        icon = Icons.Default.ReceiptLong,
                        title = strings.noMatchingTransactions,
                        description = copy.smartInputSubtitle
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredTransactions, key = { it.id }) { tx ->
                        TransactionRowItem(
                            transaction = tx,
                            accounts = accounts,
                            hideBalance = hideBalance,
                            onClick = { selectedTransactionForDetail = tx }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(88.dp))
                    }
                }
            }
        }
    }

    selectedTransactionForDetail?.let { tx ->
        val txSplits = remember(allSplits, tx.id) {
            allSplits.filter { it.parentTransactionId == tx.id }
        }
        TransactionDetailDialog(
            transaction = tx,
            accounts = accounts,
            categories = categories,
            splits = txSplits,
            onDismiss = { selectedTransactionForDetail = null },
            onDelete = {
                viewModel.deleteTransaction(tx)
                selectedTransactionForDetail = null
            }
        )
    }

    if (showOcrDialog) {
        ReceiptScannerOcrDialog(
            accounts = accounts,
            categories = categories,
            onDismiss = { showOcrDialog = false },
            onConfirmSave = { draft, accountId, categoryId, finalTitle, finalTotalAmount, finalDateMillis, notes ->
                viewModel.v2.confirmSaveReceiptDraft(
                    draft = draft,
                    accountId = accountId,
                    categoryId = categoryId,
                    finalTitle = finalTitle,
                    finalTotalAmount = finalTotalAmount,
                    finalDateMillis = finalDateMillis,
                    notes = notes
                ) {
                    showOcrDialog = false
                }
            }
        )
    }

    if (showSplitDialog) {
        SplitTransactionDialog(
            accounts = accounts,
            categories = categories,
            onDismiss = { showSplitDialog = false },
            onConfirmSplit = { title, totalAmount, accountId, inputs, byPercentages ->
                viewModel.v2.saveExpenseWithSplits(
                    title = title,
                    totalAmount = totalAmount,
                    dateMillis = System.currentTimeMillis(),
                    accountId = accountId,
                    notes = null,
                    splits = inputs,
                    byPercentages = byPercentages
                ) { ok, _ ->
                    if (ok) showSplitDialog = false
                }
            }
        )
    }

    if (showReconcileDialog) {
        ReconcileAccountDialog(
            accounts = accounts,
            onDismiss = { showReconcileDialog = false },
            onConfirmReconcile = { accountId, actualBalance, note ->
                viewModel.v2.reconcileWithStatement(accountId, actualBalance, note.ifBlank { null })
                showReconcileDialog = false
            }
        )
    }

    if (showCsvDialog) {
        CsvImportExportDialog(
            accounts = accounts,
            onParseCsv = { raw -> viewModel.v2.parseCsvImport(raw) },
            onCommitImport = { rows, accId, skipDup -> viewModel.v2.commitCsvImport(rows, accId, skipDup) },
            onExportCsv = {
                ReportExporter.generateCsv(transactions, accounts, categories, language == AppLanguage.ID)
            },
            onDismiss = { showCsvDialog = false }
        )
    }
}

@Composable
fun TransactionDetailDialog(
    transaction: TransactionEntity,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    splits: List<TransactionSplitEntity> = emptyList(),
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val accountMap = accounts.associateBy { it.id }
    val categoryMap = categories.associateBy { it.id }
    val sourceAccount = accountMap[transaction.accountId]?.let { localizedAccountName(it.name, language) }
        ?: "${strings.accountFallback} #${transaction.accountId}"
    val targetAccount = transaction.toAccountId?.let { id ->
        accountMap[id]?.let { localizedAccountName(it.name, language) }
    }
    val categoryName = transaction.categoryId?.let { id ->
        categoryMap[id]?.let { localizedCategoryName(it.name, language) }
    } ?: "-"
    val dateFormat = remember(language) {
        SimpleDateFormat("EEEE, dd MMMM yyyy HH:mm", localeFor(language))
    }
    val localizedTitle = localizedTransactionTitle(transaction.title, language)

    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        VeloraLuxuryDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = strings.deleteTransactionTitle,
            headerIcon = Icons.Default.Delete,
            headerTint = CrimsonExpense,
            confirmText = strings.delete,
            confirmDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDelete()
            },
            dismissText = strings.cancel,
            onDismissAction = { showDeleteConfirm = false }
        ) {
            Text(
                text = strings.deleteTransactionConfirm(localizedTitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        VeloraLuxuryDialog(
            onDismissRequest = onDismiss,
            title = localizedTitle,
            subtitle = transaction.type.localizedLabel(language),
            headerIcon = Icons.Default.ReceiptLong,
            confirmText = strings.close,
            onConfirm = onDismiss,
            dismissText = strings.delete,
            onDismissAction = { showDeleteConfirm = true }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VeloraCard(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    cornerRadius = 14.dp
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = strings.nominalLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FinanceCalculator.formatCurrency(transaction.amount, transaction.originalCurrency),
                            style = VeloraNumericMediumStyle,
                            color = VeloraGold
                        )
                    }
                }
                DetailKeyValueRow(strings.sourceAccountLabel, sourceAccount)
                if (targetAccount != null) {
                    DetailKeyValueRow(strings.destinationAccountLabel, targetAccount)
                }
                DetailKeyValueRow(strings.categoryLabel, categoryName)
                DetailKeyValueRow(strings.dateLabel, dateFormat.format(Date(transaction.dateMillis)))
                if (!transaction.notes.isNullOrBlank()) {
                    DetailKeyValueRow(strings.notesLabel, transaction.notes)
                }

                if (splits.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    Text(
                        text = if (language == AppLanguage.ID) "Rincian Pecahan (${splits.size})" else "Split Breakdown (${splits.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ElectricCyan
                    )
                    splits.forEach { sp ->
                        val cName = sp.categoryId?.let { cid -> categoryMap[cid]?.name }?.let { localizedCategoryName(it, language) } ?: "-"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(cName, style = MaterialTheme.typography.bodySmall)
                            Text(
                                FinanceCalculator.formatRupiah(sp.amount),
                                style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                                color = VeloraGold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailKeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.58f)
        )
    }
}
