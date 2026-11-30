package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundType
import com.example.data.model.StockHoldingEntity
import com.example.data.remote.IdxStockDirectory
import com.example.data.remote.MutualFundDirectoryEntry
import com.example.data.remote.MutualFundNavParser
import com.example.data.remote.PlatformIdentifierCodec
import com.example.data.remote.StockDirectoryEntry
import com.example.domain.FinanceCalculator
import com.example.domain.LocaleNumberParser
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedAccountName
import com.example.ui.localization.localizedCategoryName
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.v140Copy
import com.example.ui.localization.v145Copy
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericSmallStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddIncomeDialog(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, amount: Long, accountId: Long, categoryId: Long?, notes: String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val liquidAccounts = accounts.filter { it.type != AccountType.LIABILITY }
    val incomeCategories = categories.filter { it.group == CategoryGroup.INCOME }

    var title by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var selectedAccount by remember { mutableStateOf(liquidAccounts.firstOrNull()) }
    var selectedCategory by remember { mutableStateOf(incomeCategories.firstOrNull()) }
    var notes by remember { mutableStateOf("") }

    var accountExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }

    val amount = amountStr.toLongOrNull() ?: 0L

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = strings.incomeDialogTitle,
        headerIcon = Icons.Default.ArrowDownward,
        headerTint = EmeraldIncome,
        confirmText = strings.save,
        confirmEnabled = title.isNotBlank() && amount > 0L && selectedAccount != null,
        onConfirm = {
            selectedAccount?.let { acc ->
                if (title.isNotBlank() && amount > 0L) {
                    onConfirm(title.trim(), amount, acc.id, selectedCategory?.id, notes.trim())
                }
            }
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(strings.incomeSourceLabel) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
            )

            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
                label = { Text(strings.amountIdrLabel) },
                placeholder = { Text("0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
            )

            ExposedDropdownMenuBox(
                expanded = accountExpanded,
                onExpandedChange = { accountExpanded = !accountExpanded }
            ) {
                OutlinedTextField(
                    value = selectedAccount?.let { localizedAccountName(it.name, language) } ?: strings.selectDestinationAccount,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.depositToAccountLabel) },
                    leadingIcon = selectedAccount?.let { acc ->
                        { AccountIconBadge(account = acc, size = 24.dp) }
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                ExposedDropdownMenu(
                    expanded = accountExpanded,
                    onDismissRequest = { accountExpanded = false }
                ) {
                    for (acc in liquidAccounts) {
                        DropdownMenuItem(
                            text = { Text("${localizedAccountName(acc.name, language)} (${acc.type.localizedLabel(language)})") },
                            leadingIcon = { AccountIconBadge(account = acc, size = 24.dp) },
                            onClick = {
                                selectedAccount = acc
                                accountExpanded = false
                            }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = !categoryExpanded }
            ) {
                OutlinedTextField(
                    value = selectedCategory?.let { localizedCategoryName(it.name, language) } ?: strings.selectCategory,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.categoryLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    for (cat in incomeCategories) {
                        DropdownMenuItem(
                            text = { Text(localizedCategoryName(cat.name, language)) },
                            onClick = {
                                selectedCategory = cat
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.notesOptional) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseDialog(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, amount: Long, sourceAccountId: Long, categoryId: Long?, notes: String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val expenseCategories = categories.filter { it.group != CategoryGroup.INCOME }

    var title by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var selectedAccount by remember { mutableStateOf(accounts.firstOrNull()) }
    var selectedCategory by remember { mutableStateOf(expenseCategories.firstOrNull()) }
    var notes by remember { mutableStateOf("") }

    var accountExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }

    val amount = amountStr.toLongOrNull() ?: 0L

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = strings.expenseDialogTitle,
        headerIcon = Icons.Default.ArrowUpward,
        headerTint = CrimsonExpense,
        confirmText = strings.save,
        confirmEnabled = title.isNotBlank() && amount > 0L && selectedAccount != null,
        onConfirm = {
            selectedAccount?.let { acc ->
                if (title.isNotBlank() && amount > 0L) {
                    onConfirm(title.trim(), amount, acc.id, selectedCategory?.id, notes.trim())
                }
            }
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(strings.expenseNameLabel) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
            )

            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
                label = { Text(strings.amountIdrLabel) },
                placeholder = { Text("0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
            )

            ExposedDropdownMenuBox(
                expanded = accountExpanded,
                onExpandedChange = { accountExpanded = !accountExpanded }
            ) {
                OutlinedTextField(
                    value = selectedAccount?.let { localizedAccountName(it.name, language) } ?: strings.selectSourceAccount,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.paidUsingLabel) },
                    leadingIcon = selectedAccount?.let { acc ->
                        { AccountIconBadge(account = acc, size = 24.dp) }
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                ExposedDropdownMenu(
                    expanded = accountExpanded,
                    onDismissRequest = { accountExpanded = false }
                ) {
                    for (acc in accounts) {
                        val typeLabel = if (acc.type == AccountType.LIABILITY) {
                            strings.creditCardLiabilityType
                        } else {
                            acc.type.localizedLabel(language)
                        }
                        DropdownMenuItem(
                            text = { Text("${localizedAccountName(acc.name, language)} ($typeLabel)") },
                            leadingIcon = { AccountIconBadge(account = acc, size = 24.dp) },
                            onClick = {
                                selectedAccount = acc
                                accountExpanded = false
                            }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = !categoryExpanded }
            ) {
                OutlinedTextField(
                    value = selectedCategory?.let { localizedCategoryName(it.name, language) } ?: strings.selectCategory,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.categoryLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    for (cat in expenseCategories) {
                        DropdownMenuItem(
                            text = { Text("${localizedCategoryName(cat.name, language)} (${cat.group.localizedLabel(language)})") },
                            onClick = {
                                selectedCategory = cat
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.notesOptional) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferInternalDialog(
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, amount: Long, fromAccountId: Long, toAccountId: Long, notes: String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val liquidAccounts = accounts.filter { it.type != AccountType.LIABILITY }

    var amountStr by remember { mutableStateOf("") }
    var fromAccount by remember { mutableStateOf(liquidAccounts.firstOrNull()) }
    var toAccount by remember { mutableStateOf(liquidAccounts.getOrNull(1) ?: liquidAccounts.firstOrNull()) }
    var notes by remember { mutableStateOf("") }

    var fromExpanded by remember { mutableStateOf(false) }
    var toExpanded by remember { mutableStateOf(false) }

    val isSameAccount = fromAccount?.id == toAccount?.id
    val amount = amountStr.toLongOrNull() ?: 0L

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = strings.transferDialogTitle,
        headerIcon = Icons.Default.SwapHoriz,
        headerTint = ElectricCyan,
        confirmText = strings.transferConfirm,
        confirmEnabled = !isSameAccount && amount > 0L && fromAccount != null && toAccount != null,
        onConfirm = {
            if (!isSameAccount && amount > 0L && fromAccount != null && toAccount != null) {
                onConfirm(strings.transferDefaultTitle, amount, fromAccount!!.id, toAccount!!.id, notes.trim())
            }
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = strings.transferInfoNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
                label = { Text(strings.transferAmountLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
            )

            ExposedDropdownMenuBox(
                expanded = fromExpanded,
                onExpandedChange = { fromExpanded = !fromExpanded }
            ) {
                OutlinedTextField(
                    value = fromAccount?.let { localizedAccountName(it.name, language) } ?: strings.selectSourcePlaceholder,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.fromAccountLabel) },
                    leadingIcon = fromAccount?.let { acc ->
                        { AccountIconBadge(account = acc, size = 24.dp) }
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fromExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                ExposedDropdownMenu(
                    expanded = fromExpanded,
                    onDismissRequest = { fromExpanded = false }
                ) {
                    for (acc in liquidAccounts) {
                        DropdownMenuItem(
                            text = { Text("${localizedAccountName(acc.name, language)} (${FinanceCalculator.formatRupiah(acc.currentBalance)})") },
                            leadingIcon = { AccountIconBadge(account = acc, size = 24.dp) },
                            onClick = {
                                fromAccount = acc
                                fromExpanded = false
                            }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = toExpanded,
                onExpandedChange = { toExpanded = !toExpanded }
            ) {
                OutlinedTextField(
                    value = toAccount?.let { localizedAccountName(it.name, language) } ?: strings.selectDestPlaceholder,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.toAccountLabel) },
                    leadingIcon = toAccount?.let { acc ->
                        { AccountIconBadge(account = acc, size = 24.dp) }
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                ExposedDropdownMenu(
                    expanded = toExpanded,
                    onDismissRequest = { toExpanded = false }
                ) {
                    for (acc in liquidAccounts) {
                        DropdownMenuItem(
                            text = { Text("${localizedAccountName(acc.name, language)} (${FinanceCalculator.formatRupiah(acc.currentBalance)})") },
                            leadingIcon = { AccountIconBadge(account = acc, size = 24.dp) },
                            onClick = {
                                toAccount = acc
                                toExpanded = false
                            }
                        )
                    }
                }
            }

            if (isSameAccount) {
                Text(
                    text = strings.sameAccountError,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.notesOptional) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayDebtDialog(
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, amount: Long, liquidAccountId: Long, liabilityAccountId: Long, notes: String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val liquidAccounts = accounts.filter { it.type != AccountType.LIABILITY }
    val liabilityAccounts = accounts.filter { it.type == AccountType.LIABILITY }

    var amountStr by remember { mutableStateOf("") }
    var liquidAccount by remember { mutableStateOf(liquidAccounts.firstOrNull()) }
    var liabilityAccount by remember { mutableStateOf(liabilityAccounts.firstOrNull()) }
    var notes by remember { mutableStateOf("") }

    var liquidExpanded by remember { mutableStateOf(false) }
    var liabilityExpanded by remember { mutableStateOf(false) }

    val amount = amountStr.toLongOrNull() ?: 0L

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = strings.payDebtDialogTitle,
        headerIcon = Icons.Default.CreditCard,
        headerTint = VeloraGold,
        confirmText = if (liabilityAccounts.isNotEmpty()) strings.payConfirm else null,
        confirmEnabled = amount > 0L && liquidAccount != null && liabilityAccount != null,
        onConfirm = {
            if (amount > 0L && liquidAccount != null && liabilityAccount != null) {
                onConfirm(strings.payDebtDefaultTitle, amount, liquidAccount!!.id, liabilityAccount!!.id, notes.trim())
            }
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        if (liabilityAccounts.isEmpty()) {
            Text(
                text = strings.noLiabilityAccountWarning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.payDebtInfoNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text(strings.paymentAmountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )

                ExposedDropdownMenuBox(
                    expanded = liquidExpanded,
                    onExpandedChange = { liquidExpanded = !liquidExpanded }
                ) {
                    OutlinedTextField(
                        value = liquidAccount?.let { localizedAccountName(it.name, language) } ?: strings.selectBankCashPlaceholder,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.payFromLabel) },
                        leadingIcon = liquidAccount?.let { acc ->
                            { AccountIconBadge(account = acc, size = 24.dp) }
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = liquidExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                    )
                    ExposedDropdownMenu(
                        expanded = liquidExpanded,
                        onDismissRequest = { liquidExpanded = false }
                    ) {
                        for (acc in liquidAccounts) {
                            DropdownMenuItem(
                                text = { Text("${localizedAccountName(acc.name, language)} (${FinanceCalculator.formatRupiah(acc.currentBalance)})") },
                                leadingIcon = { AccountIconBadge(account = acc, size = 24.dp) },
                                onClick = {
                                    liquidAccount = acc
                                    liquidExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = liabilityExpanded,
                    onExpandedChange = { liabilityExpanded = !liabilityExpanded }
                ) {
                    OutlinedTextField(
                        value = liabilityAccount?.let { localizedAccountName(it.name, language) } ?: strings.selectDebtAccountPlaceholder,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.liabilityPaidLabel) },
                        leadingIcon = liabilityAccount?.let { acc ->
                            { AccountIconBadge(account = acc, size = 24.dp) }
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = liabilityExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                    )
                    ExposedDropdownMenu(
                        expanded = liabilityExpanded,
                        onDismissRequest = { liabilityExpanded = false }
                    ) {
                        for (acc in liabilityAccounts) {
                            DropdownMenuItem(
                                text = { Text("${localizedAccountName(acc.name, language)} (${strings.debtAmountPrefix}: ${FinanceCalculator.formatRupiah(acc.currentBalance)})") },
                                leadingIcon = { AccountIconBadge(account = acc, size = 24.dp) },
                                onClick = {
                                    liabilityAccount = acc
                                    liabilityExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesOptional) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyInvestmentDialog(
    accounts: List<AccountEntity>,
    initialTab: Int = 0,
    initialStockTicker: String = "",
    initialStockCompany: String = "",
    initialFundName: String = "",
    initialFundManager: String = "",
    initialFundType: MutualFundType = MutualFundType.EQUITY,
    directoryEntries: List<MutualFundDirectoryEntry> = emptyList(),
    isFetchingDirectory: Boolean = false,
    fundDirectoryUpdatedAtMillis: Long = 0L,
    onFetchDirectory: () -> Unit = {},
    stockDirectoryEntries: List<StockDirectoryEntry> = IdxStockDirectory.curatedIdxBaseline,
    isFetchingStockDirectory: Boolean = false,
    stockDirectoryUpdatedAtMillis: Long = 0L,
    onFetchStockDirectory: () -> Unit = {},
    onSearchRemoteStocks: (String) -> Unit = {},
    onLookupLiveStockPrice: (String, (Long?) -> Unit) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
    onConfirmStock: (
        ticker: String,
        company: String,
        lots: Int,
        price: Long,
        fee: Long,
        sourceAccountId: Long,
        onComplete: (Boolean, String?) -> Unit
    ) -> Unit,
    onConfirmFund: (
        name: String,
        manager: String,
        type: MutualFundType,
        units: Double,
        nav: Double,
        fee: Long,
        sourceAccountId: Long,
        onComplete: (Boolean, String?) -> Unit
    ) -> Unit,
    onConfirmFundWithIds: ((
        name: String,
        manager: String,
        type: MutualFundType,
        units: Double,
        nav: Double,
        fee: Long,
        sourceAccountId: Long,
        productCode: String?,
        isinCode: String?,
        externalProviderId: String?,
        onComplete: (Boolean, String?) -> Unit
    ) -> Unit)? = null,
    onConfirmStockWithExchange: ((
        ticker: String,
        company: String,
        exchange: String,
        lots: Int,
        price: Long,
        fee: Long,
        sourceAccountId: Long,
        onComplete: (Boolean, String?) -> Unit
    ) -> Unit)? = null,
    onConfirmFundFull: ((
        name: String,
        manager: String,
        type: MutualFundType,
        units: Double,
        nav: Double,
        fee: Long,
        sourceAccountId: Long,
        productCode: String?,
        isinCode: String?,
        externalProviderId: String?,
        currency: String,
        ojkName: String?,
        valuationDateMillis: Long?,
        onComplete: (Boolean, String?) -> Unit
    ) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy140 = v140Copy(language)
    val copy145 = v145Copy(language)
    val dateFmt = remember(language) { SimpleDateFormat("dd MMM yyyy", localeFor(language)) }
    val dateTimeFmt = remember(language) { SimpleDateFormat("dd MMM HH:mm", localeFor(language)) }
    val liquidAccounts = accounts.filter { it.type != AccountType.LIABILITY }
    var assetTypeTab by remember { mutableIntStateOf(initialTab) }

    // Stocks state
    var ticker by remember { mutableStateOf(initialStockTicker) }
    var companyName by remember { mutableStateOf(initialStockCompany) }
    var selectedStockExchange by remember { mutableStateOf("IDX") }
    var selectedStockEntry by remember { mutableStateOf<StockDirectoryEntry?>(null) }
    var showStockDirectoryPicker by remember { mutableStateOf(initialStockTicker.isBlank()) }
    var stockDirQuery by remember { mutableStateOf("") }
    var lotsStr by remember { mutableStateOf("") }
    var pricePerShareStr by remember { mutableStateOf("") }
    var hasManualPriceEdit by remember { mutableStateOf(false) }
    var isLookingUpLivePrice by remember { mutableStateOf(false) }
    var stockFeeStr by remember { mutableStateOf("0") }

    // Mutual funds state
    var fundName by remember { mutableStateOf(initialFundName) }
    var fundManager by remember { mutableStateOf(initialFundManager) }
    var fundType by remember { mutableStateOf(initialFundType) }
    var unitsStr by remember { mutableStateOf("") }
    var navStr by remember { mutableStateOf("") }
    var fundFeeStr by remember { mutableStateOf("0") }
    var selectedProductCode by remember { mutableStateOf<String?>(null) }
    var selectedIsinCode by remember { mutableStateOf<String?>(null) }
    var selectedExternalId by remember { mutableStateOf<String?>(null) }
    var selectedCurrency by remember { mutableStateOf("IDR") }
    var selectedOjkName by remember { mutableStateOf<String?>(null) }
    var selectedValuationDateMillis by remember { mutableStateOf<Long?>(null) }
    var selectedDirectoryEntry by remember { mutableStateOf<MutualFundDirectoryEntry?>(null) }
    var showDirectoryPicker by remember { mutableStateOf(false) }
    var dirSearchQuery by remember { mutableStateOf("") }
    var dirTypeFilter by remember { mutableStateOf<MutualFundType?>(null) }

    var selectedAccount by remember { mutableStateOf(liquidAccounts.firstOrNull()) }
    var accountExpanded by remember { mutableStateOf(false) }
    var fundTypeExpanded by remember { mutableStateOf(false) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    LaunchedEffect(liquidAccounts) {
        if (selectedAccount == null || liquidAccounts.none { it.id == selectedAccount?.id }) {
            selectedAccount = liquidAccounts.firstOrNull()
        }
    }

    val matchingStocks = remember(stockDirectoryEntries, stockDirQuery) {
        IdxStockDirectory.searchStocks(stockDirectoryEntries, stockDirQuery, limit = 12)
    }

    LaunchedEffect(stockDirQuery, matchingStocks.size) {
        val cleanQ = stockDirQuery.trim()
        if (cleanQ.length >= 3 && matchingStocks.isEmpty()) {
            onSearchRemoteStocks(cleanQ)
        }
    }

    VeloraLuxuryDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = strings.buyInvestmentDialogTitle,
        headerIcon = Icons.Default.TrendingUp,
        headerTint = VeloraGold,
        confirmText = if (isSubmitting) strings.saving else strings.buyShort,
        confirmEnabled = !isSubmitting,
        confirmTag = "buy_investment_confirm_button",
        onConfirm = {
            val acc = selectedAccount
            if (acc == null) {
                validationError = strings.selectFundingSourceError
            } else if (assetTypeTab == 0) {
                val cleanTicker = ticker.trim().uppercase(Locale.ROOT).removeSuffix(".JK")
                val lots = lotsStr.toIntOrNull()
                val price = LocaleNumberParser.parseLongAmount(pricePerShareStr)
                val fee = stockFeeStr.toLongOrNull() ?: 0L
                when {
                    cleanTicker.isBlank() -> validationError = strings.tickerRequiredError
                    lots == null || lots <= 0 -> validationError = strings.lotsPositiveError
                    price == null || price <= 0L -> validationError = strings.sharePricePositiveError
                    else -> {
                        validationError = null
                        isSubmitting = true
                        val stockCb: (Boolean, String?) -> Unit = { success, errMsg ->
                            isSubmitting = false
                            if (!success) {
                                validationError = errMsg ?: strings.failedBuyStockError
                            }
                        }
                        if (onConfirmStockWithExchange != null) {
                            onConfirmStockWithExchange.invoke(
                                cleanTicker,
                                companyName.trim(),
                                selectedStockExchange.ifBlank { "IDX" },
                                lots,
                                price,
                                fee,
                                acc.id,
                                stockCb
                            )
                        } else {
                            onConfirmStock(cleanTicker, companyName.trim(), lots, price, fee, acc.id, stockCb)
                        }
                    }
                }
            } else {
                val cleanFundName = fundName.trim()
                val units = LocaleNumberParser.parseDoubleAmount(unitsStr)
                val nav = LocaleNumberParser.parseDoubleAmount(navStr)
                val fee = LocaleNumberParser.parseLongAmount(fundFeeStr) ?: 0L
                val safeCode = MutualFundNavParser.sanitizeProductCodeCandidate(
                    raw = selectedProductCode,
                    fundName = cleanFundName,
                    slugId = selectedExternalId
                )
                when {
                    cleanFundName.isBlank() -> validationError = strings.fundNameRequiredError
                    units == null || units <= 0.0 -> validationError = strings.unitsPositiveError
                    nav == null || nav <= 0.0 -> validationError = strings.navPositiveError
                    else -> {
                        validationError = null
                        isSubmitting = true
                        val callback: (Boolean, String?) -> Unit = { success, errMsg ->
                            isSubmitting = false
                            if (!success) {
                                validationError = errMsg ?: strings.failedBuyFundError
                            }
                        }
                        when {
                            onConfirmFundFull != null -> onConfirmFundFull.invoke(
                                cleanFundName,
                                fundManager.trim(),
                                fundType,
                                units,
                                nav,
                                fee,
                                acc.id,
                                safeCode,
                                selectedIsinCode,
                                selectedExternalId,
                                selectedCurrency,
                                selectedOjkName,
                                selectedValuationDateMillis,
                                callback
                            )
                            onConfirmFundWithIds != null -> onConfirmFundWithIds.invoke(
                                cleanFundName,
                                fundManager.trim(),
                                fundType,
                                units,
                                nav,
                                fee,
                                acc.id,
                                safeCode,
                                selectedIsinCode,
                                selectedExternalId,
                                callback
                            )
                            else -> onConfirmFund(cleanFundName, fundManager.trim(), fundType, units, nav, fee, acc.id, callback)
                        }
                    }
                }
            }
        },
        dismissText = strings.cancel,
        onDismissAction = { if (!isSubmitting) onDismiss() },
        footerErrorContent = validationError?.let { err ->
            {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("buy_investment_error_text")
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            VeloraSegmentedBar(
                options = listOf(strings.stocksShort, strings.mutualFundsShort),
                selectedIndex = assetTypeTab,
                onSelect = {
                    if (!isSubmitting) {
                        assetTypeTab = it
                        validationError = null
                    }
                },
                itemTags = listOf("buy_investment_tab_stock", "buy_investment_tab_fund")
            )

            if (assetTypeTab == 0) {
                // Selected IDX stock chip (removable)
                selectedStockEntry?.let { sel ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VeloraGold.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, VeloraGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("buy_stock_selected_chip")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${copy145.stockSelectedChipPrefix}: ${sel.normalizedTicker()} (${sel.exchange})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = VeloraGold
                                )
                                Text(
                                    text = sel.companyName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    selectedStockEntry = null
                                    ticker = ""
                                    companyName = ""
                                    selectedStockExchange = "IDX"
                                    if (!hasManualPriceEdit) {
                                        pricePerShareStr = ""
                                    }
                                    isLookingUpLivePrice = false
                                    showStockDirectoryPicker = true
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("buy_stock_clear_chip")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = copy145.stockClearSelectionDesc,
                                    tint = VeloraGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Toggle / Searchable IDX Directory Panel
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = copy145.stockDirectoryTitle,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = VeloraGold,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { showStockDirectoryPicker = !showStockDirectoryPicker },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("buy_stock_directory_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = VeloraGold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showStockDirectoryPicker) strings.close else strings.searchDescOrBrowse(language),
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloraGold
                        )
                    }
                }

                if (showStockDirectoryPicker) {
                    VeloraCard(
                        cornerRadius = 14.dp,
                        borderColor = VeloraGold.copy(alpha = 0.35f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (stockDirectoryUpdatedAtMillis > 0L) {
                                        "${copy145.stockDirectoryUpdatedPrefix}: ${dateTimeFmt.format(Date(stockDirectoryUpdatedAtMillis))}"
                                    } else {
                                        copy145.stockDirectoryBaselineHint
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = onFetchStockDirectory,
                                    enabled = !isFetchingStockDirectory,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("buy_stock_refresh_directory_button")
                                ) {
                                    if (isFetchingStockDirectory) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = VeloraGold)
                                    } else {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = VeloraGold)
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(copy145.stockRefreshDirectoryBtn, style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                                }
                            }

                            OutlinedTextField(
                                value = stockDirQuery,
                                onValueChange = { stockDirQuery = it },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                trailingIcon = if (stockDirQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { stockDirQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = strings.clearDesc, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                } else null,
                                placeholder = { Text(copy145.stockSearchPlaceholder) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("buy_stock_directory_search_input"),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                            )

                            if (matchingStocks.isEmpty()) {
                                Text(
                                    text = if (isFetchingStockDirectory) copy145.stockDirectoryLoading else copy145.stockDirectoryEmpty,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                matchingStocks.take(6).forEach { entry ->
                                    val cleanTicker = entry.normalizedTicker()
                                    VeloraCard(
                                        cornerRadius = 10.dp,
                                        modifier = Modifier.testTag("buy_stock_entry_$cleanTicker"),
                                        onClick = {
                                            selectedStockEntry = entry
                                            ticker = cleanTicker
                                            companyName = entry.companyName
                                            selectedStockExchange = entry.exchange.ifBlank { "IDX" }
                                            validationError = null
                                            showStockDirectoryPicker = false
                                            if (entry.latestPrice != null && entry.latestPrice > 0L) {
                                                pricePerShareStr = entry.latestPrice.toString()
                                                hasManualPriceEdit = false
                                            } else {
                                                hasManualPriceEdit = false
                                                isLookingUpLivePrice = true
                                                onLookupLiveStockPrice(cleanTicker) { livePrice ->
                                                    isLookingUpLivePrice = false
                                                    if (livePrice != null && livePrice > 0L && !hasManualPriceEdit && selectedStockEntry?.normalizedTicker() == cleanTicker) {
                                                        pricePerShareStr = livePrice.toString()
                                                    }
                                                }
                                            }
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 9.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(VeloraGold.copy(alpha = 0.16f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = cleanTicker.take(4),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = VeloraGold,
                                                        maxLines = 1
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = cleanTicker,
                                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        VeloraPillBadge(
                                                            text = entry.exchange.ifBlank { copy145.exchangeIdxBadge },
                                                            tint = VeloraGold
                                                        )
                                                    }
                                                    Text(
                                                        text = entry.companyName,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (entry.sector.isNotBlank()) {
                                                        Text(
                                                            text = entry.sector,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                            entry.latestPrice?.takeIf { it > 0L }?.let { cachedPrice ->
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        text = FinanceCalculator.formatRupiah(cachedPrice),
                                                        style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                                                        color = VeloraGold
                                                    )
                                                    Text(
                                                        text = copy145.stockCachedPricePrefix,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isLookingUpLivePrice) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = VeloraGold)
                        Text(
                            text = copy145.stockFetchingLivePrice,
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloraGold
                        )
                    }
                }

                OutlinedTextField(
                    value = ticker,
                    onValueChange = {
                        ticker = it.uppercase(Locale.ROOT)
                        validationError = null
                    },
                    label = { Text(strings.tickerHintLabel) },
                    modifier = Modifier.fillMaxWidth().testTag("buy_stock_ticker_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it },
                    label = { Text(strings.companyNameHintLabel) },
                    modifier = Modifier.fillMaxWidth().testTag("buy_stock_company_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                OutlinedTextField(
                    value = lotsStr,
                    onValueChange = {
                        lotsStr = it.filter { ch -> ch.isDigit() }
                        validationError = null
                    },
                    label = { Text(strings.lotsHintLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("buy_stock_lots_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                OutlinedTextField(
                    value = pricePerShareStr,
                    onValueChange = {
                        pricePerShareStr = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                        hasManualPriceEdit = true
                        validationError = null
                    },
                    label = { Text(strings.pricePerShareIdrLabel) },
                    supportingText = if (selectedStockEntry != null && pricePerShareStr.isBlank() && !isLookingUpLivePrice) {
                        { Text(copy145.stockPriceUnavailableHint, style = MaterialTheme.typography.labelSmall) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("buy_stock_price_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                OutlinedTextField(
                    value = stockFeeStr,
                    onValueChange = { stockFeeStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text(strings.brokerFeeLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("buy_stock_fee_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )

                val lots = lotsStr.toIntOrNull() ?: 0
                val price = LocaleNumberParser.parseLongAmount(pricePerShareStr) ?: 0L
                val fee = stockFeeStr.toLongOrNull() ?: 0L
                val totalCost = (lots.toLong() * 100L * price) + fee
                if (totalCost > 0L) {
                    Text(
                        text = "${strings.totalCashRequired}: ${FinanceCalculator.formatRupiah(totalCost)}",
                        style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                        color = VeloraGold
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = fundName,
                        onValueChange = {
                            fundName = it
                            validationError = null
                        },
                        label = { Text(strings.fundNameLabel) },
                        modifier = Modifier.weight(1f).testTag("buy_fund_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                    )
                    Surface(
                        onClick = {
                            showDirectoryPicker = !showDirectoryPicker
                            if (showDirectoryPicker && directoryEntries.isEmpty() && !isFetchingDirectory) {
                                onFetchDirectory()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = ElectricCyan.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("buy_fund_directory_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = copy140.fundSyncPickFromDirectoryBtn,
                                tint = ElectricCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Separated Verified Identification Card whenever directory product or IDs are selected
                if (selectedDirectoryEntry != null ||
                    !selectedProductCode.isNullOrBlank() ||
                    !selectedIsinCode.isNullOrBlank() ||
                    !selectedExternalId.isNullOrBlank()
                ) {
                    VeloraCard(
                        cornerRadius = 12.dp,
                        borderColor = EmeraldIncome.copy(alpha = 0.45f),
                        containerColor = EmeraldIncome.copy(alpha = 0.06f),
                        modifier = Modifier.testTag("buy_fund_selected_summary")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = EmeraldIncome,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = copy145.selectedFundSummaryTitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = EmeraldIncome
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        selectedDirectoryEntry = null
                                        selectedProductCode = null
                                        selectedIsinCode = null
                                        selectedExternalId = null
                                        selectedOjkName = null
                                        selectedCurrency = "IDR"
                                        selectedValuationDateMillis = null
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = copy145.stockClearSelectionDesc,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            SeparatedFieldLine(copy145.officialProductCodeLabel, selectedProductCode ?: copy145.unavailableLabel)
                            SeparatedFieldLine(copy145.isinLabel, selectedIsinCode ?: copy145.unavailableLabel)
                            SeparatedFieldLine(
                                copy145.providerIdLabel,
                                PlatformIdentifierCodec.summaryForDetails(selectedExternalId) ?: copy145.unavailableLabel
                            )
                            selectedOjkName?.let { SeparatedFieldLine(copy145.ojkNameLabel, it) }
                            SeparatedFieldLine(copy145.currencyLabel, selectedCurrency)
                            selectedValuationDateMillis?.takeIf { it > 0L }?.let { valMs ->
                                SeparatedFieldLine(copy145.valuationDateLabel, dateFmt.format(Date(valMs)))
                            }
                        }
                    }
                }

                if (showDirectoryPicker) {
                    VeloraCard(
                        cornerRadius = 12.dp,
                        borderColor = ElectricCyan.copy(alpha = 0.35f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (fundDirectoryUpdatedAtMillis > 0L) {
                                    Text(
                                        text = "${copy145.directoryUpdatedPrefix}: ${dateTimeFmt.format(Date(fundDirectoryUpdatedAtMillis))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                                OutlinedButton(
                                    onClick = onFetchDirectory,
                                    enabled = !isFetchingDirectory,
                                    modifier = Modifier.testTag("buy_fund_refresh_directory_button")
                                ) {
                                    if (isFetchingDirectory) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ElectricCyan)
                                    } else {
                                        Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(14.dp), tint = ElectricCyan)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(copy145.refreshDirectoryBtn, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                }
                            }

                            OutlinedTextField(
                                value = dirSearchQuery,
                                onValueChange = { dirSearchQuery = it },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                placeholder = { Text(copy140.fundSyncSearchDirectoryHint) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("buy_fund_directory_search_input"),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                            )

                            VeloraPillScrollRow {
                                VeloraFilterPill(
                                    label = copy140.fundSyncAllTypesFilter,
                                    selected = dirTypeFilter == null,
                                    onClick = { dirTypeFilter = null },
                                    accentColor = ElectricCyan
                                )
                                for (t in MutualFundType.values()) {
                                    VeloraFilterPill(
                                        label = t.localizedLabel(language),
                                        selected = dirTypeFilter == t,
                                        onClick = { dirTypeFilter = t },
                                        accentColor = ElectricCyan
                                    )
                                }
                            }

                            val matchingDir = remember(directoryEntries, dirSearchQuery, dirTypeFilter) {
                                val q = dirSearchQuery.trim().lowercase(Locale.ROOT)
                                directoryEntries.filter { entry ->
                                    val matchesType = when (dirTypeFilter) {
                                        null -> true
                                        MutualFundType.SHARIA -> entry.isSharia || entry.fundType == MutualFundType.SHARIA
                                        else -> entry.fundType == dirTypeFilter
                                    }
                                    val matchesQuery = q.isEmpty() ||
                                        entry.name.lowercase(Locale.ROOT).contains(q) ||
                                        entry.manager.lowercase(Locale.ROOT).contains(q) ||
                                        (entry.productCode?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                                        (entry.isinCode?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                                        (entry.externalId?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                                        (entry.ojkName?.lowercase(Locale.ROOT)?.contains(q) == true)
                                    matchesType && matchesQuery
                                }.take(8)
                            }

                            if (directoryEntries.isEmpty()) {
                                Text(
                                    text = if (isFetchingDirectory) copy140.fundSyncDirectoryLoading else copy140.fundSyncDirectoryEmpty,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (matchingDir.isEmpty()) {
                                Text(
                                    text = copy140.fundSyncDirectoryEmpty,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                matchingDir.forEachIndexed { idx, entry ->
                                    val cleanCode = MutualFundNavParser.sanitizeProductCodeCandidate(
                                        raw = entry.productCode ?: entry.ojkCode,
                                        fundName = entry.name,
                                        slugId = entry.resolvedExternalId()
                                    )
                                    val cleanExt = entry.resolvedExternalId()
                                    val encodedExt = entry.encodedExternalProviderId() ?: cleanExt
                                    VeloraCard(
                                        cornerRadius = 10.dp,
                                        modifier = Modifier.testTag("buy_fund_dir_item_$idx"),
                                        onClick = {
                                            fundName = entry.name
                                            if (entry.manager.isNotBlank()) fundManager = entry.manager
                                            entry.fundType?.let { fundType = it }
                                            entry.latestNav?.takeIf { it > 0.0 }?.let { navStr = it.toString() }
                                            selectedProductCode = cleanCode
                                            selectedIsinCode = entry.isinCode?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotBlank() }
                                            selectedExternalId = encodedExt
                                            selectedCurrency = entry.currency.ifBlank { "IDR" }
                                            selectedOjkName = entry.ojkName?.takeIf { it.isNotBlank() }
                                            selectedValuationDateMillis = entry.valuationDateMillis.takeIf { it > 0L }
                                            selectedDirectoryEntry = entry
                                            validationError = null
                                            showDirectoryPicker = false
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = entry.name,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = listOfNotNull(
                                                        entry.manager.takeIf { it.isNotBlank() },
                                                        entry.fundType?.localizedLabel(language),
                                                        entry.currency.takeIf { it.isNotBlank() },
                                                        if (entry.isSharia) copy140.fundSyncShariaTag else null
                                                    ).joinToString(" • "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val idLine = listOfNotNull(
                                                    cleanCode?.let { "Kode: $it" },
                                                    entry.isinCode?.takeIf { it.isNotBlank() }?.let { "ISIN: $it" },
                                                    cleanExt?.let { "ID: $it" }
                                                ).joinToString(" • ")
                                                if (idLine.isNotEmpty()) {
                                                    Text(
                                                        text = idLine,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ElectricCyan,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                entry.latestNav?.let { latest ->
                                                    Text(
                                                        text = LocaleNumberParser.formatDecimalRupiah(latest),
                                                        style = VeloraNumericSmallStyle,
                                                        color = VeloraGold
                                                    )
                                                }
                                                if (entry.valuationDateMillis > 0L) {
                                                    Text(
                                                        text = dateFmt.format(Date(entry.valuationDateMillis)),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = fundManager,
                    onValueChange = { fundManager = it },
                    label = { Text(strings.fundManagerLabel) },
                    modifier = Modifier.fillMaxWidth().testTag("buy_fund_manager_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )

                ExposedDropdownMenuBox(
                    expanded = fundTypeExpanded,
                    onExpandedChange = { fundTypeExpanded = !fundTypeExpanded }
                ) {
                    OutlinedTextField(
                        value = fundType.localizedLabel(language),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.fundTypeLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fundTypeExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor().testTag("buy_fund_type_dropdown"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                    )
                    ExposedDropdownMenu(
                        expanded = fundTypeExpanded,
                        onDismissRequest = { fundTypeExpanded = false }
                    ) {
                        for (t in MutualFundType.values()) {
                            DropdownMenuItem(
                                text = { Text(t.localizedLabel(language)) },
                                onClick = {
                                    fundType = t
                                    fundTypeExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = unitsStr,
                    onValueChange = {
                        unitsStr = it
                        validationError = null
                    },
                    label = { Text(strings.unitsInputHintLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("buy_fund_units_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                OutlinedTextField(
                    value = navStr,
                    onValueChange = {
                        navStr = it
                        validationError = null
                    },
                    label = { Text(strings.navInputHintLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("buy_fund_nav_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                OutlinedTextField(
                    value = fundFeeStr,
                    onValueChange = { fundFeeStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text(strings.fundBuyFeeLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("buy_fund_fee_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )

                val parsedUnits = LocaleNumberParser.parseDoubleAmount(unitsStr) ?: 0.0
                val parsedNav = LocaleNumberParser.parseDoubleAmount(navStr) ?: 0.0
                val parsedFee = LocaleNumberParser.parseLongAmount(fundFeeStr) ?: 0L
                if (parsedUnits > 0.0 && parsedNav > 0.0) {
                    val totalCash = (parsedUnits * parsedNav).roundToLong() + parsedFee
                    Text(
                        text = "${strings.totalCashRequired}: ${FinanceCalculator.formatRupiah(totalCash)}",
                        style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                        color = VeloraGold
                    )
                }
            }

            ExposedDropdownMenuBox(
                expanded = accountExpanded,
                onExpandedChange = { accountExpanded = !accountExpanded }
            ) {
                OutlinedTextField(
                    value = selectedAccount?.let { "${localizedAccountName(it.name, language)} (${FinanceCalculator.formatRupiah(it.currentBalance)})" }
                        ?: strings.noCashBankAccountError,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.fundingSourceLabel) },
                    leadingIcon = selectedAccount?.let { acc ->
                        { AccountIconBadge(account = acc, size = 24.dp) }
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                ExposedDropdownMenu(
                    expanded = accountExpanded,
                    onDismissRequest = { accountExpanded = false }
                ) {
                    for (acc in liquidAccounts) {
                        DropdownMenuItem(
                            text = { Text("${localizedAccountName(acc.name, language)} (${FinanceCalculator.formatRupiah(acc.currentBalance)})") },
                            leadingIcon = { AccountIconBadge(account = acc, size = 24.dp) },
                            onClick = {
                                selectedAccount = acc
                                validationError = null
                                accountExpanded = false
                            }
                        )
                    }
                }
            }

        }
    }
}

@Composable
private fun SeparatedFieldLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun com.example.ui.localization.VeloraStrings.searchDescOrBrowse(language: com.example.data.model.AppLanguage): String =
    if (language == com.example.data.model.AppLanguage.ID) "Cari Emiten" else "Browse IDX"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellInvestmentDialog(
    stocks: List<StockHoldingEntity>,
    funds: List<MutualFundHoldingEntity>,
    accounts: List<AccountEntity>,
    initialTab: Int = 0,
    preselectedStockId: Long? = null,
    preselectedFundId: Long? = null,
    onDismiss: () -> Unit,
    onConfirmStockSell: (
        stockId: Long,
        lots: Int,
        price: Long,
        fee: Long,
        destinationAccountId: Long,
        onComplete: (Boolean, String?) -> Unit
    ) -> Unit,
    onConfirmFundSell: (
        fundId: Long,
        units: Double,
        nav: Double,
        fee: Long,
        destinationAccountId: Long,
        onComplete: (Boolean, String?) -> Unit
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val liquidAccounts = accounts.filter { it.type != AccountType.LIABILITY }
    var assetTypeTab by remember { mutableIntStateOf(initialTab) }

    var selectedStock by remember {
        mutableStateOf(
            preselectedStockId?.let { id -> stocks.find { it.id == id } } ?: stocks.firstOrNull()
        )
    }
    var stockLotsToSellStr by remember { mutableStateOf("") }
    var stockPriceStr by remember { mutableStateOf(selectedStock?.currentMarketPrice?.toString() ?: "") }
    var stockSellFeeStr by remember { mutableStateOf("0") }

    var selectedFund by remember {
        mutableStateOf(
            preselectedFundId?.let { id -> funds.find { it.id == id } } ?: funds.firstOrNull()
        )
    }
    var fundUnitsToSellStr by remember { mutableStateOf("") }
    var fundNavStr by remember { mutableStateOf(selectedFund?.currentNav?.toString() ?: "") }
    var fundSellFeeStr by remember { mutableStateOf("0") }

    var selectedDestinationAccount by remember { mutableStateOf(liquidAccounts.firstOrNull()) }

    var stockExpanded by remember { mutableStateOf(false) }
    var fundExpanded by remember { mutableStateOf(false) }
    var accountExpanded by remember { mutableStateOf(false) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    LaunchedEffect(liquidAccounts) {
        if (selectedDestinationAccount == null || liquidAccounts.none { it.id == selectedDestinationAccount?.id }) {
            selectedDestinationAccount = liquidAccounts.firstOrNull()
        }
    }

    LaunchedEffect(stocks) {
        if (selectedStock == null && stocks.isNotEmpty()) {
            selectedStock = preselectedStockId?.let { id -> stocks.find { it.id == id } } ?: stocks.firstOrNull()
            stockPriceStr = selectedStock?.currentMarketPrice?.toString() ?: ""
        }
    }

    LaunchedEffect(funds) {
        if (selectedFund == null && funds.isNotEmpty()) {
            selectedFund = preselectedFundId?.let { id -> funds.find { it.id == id } } ?: funds.firstOrNull()
            fundNavStr = selectedFund?.currentNav?.toString() ?: ""
        }
    }

    VeloraLuxuryDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = strings.sellInvestmentDialogTitle,
        headerIcon = Icons.Default.TrendingDown,
        headerTint = EmeraldIncome,
        confirmText = if (isSubmitting) strings.saving else strings.sellShort,
        confirmEnabled = !isSubmitting,
        confirmTag = "sell_investment_confirm_button",
        onConfirm = {
            val acc = selectedDestinationAccount
            if (acc == null) {
                validationError = strings.selectProceedsAccountError
            } else if (assetTypeTab == 0) {
                val stk = selectedStock
                val lots = stockLotsToSellStr.toIntOrNull()
                val price = LocaleNumberParser.parseLongAmount(stockPriceStr)
                val fee = stockSellFeeStr.toLongOrNull() ?: 0L
                when {
                    stk == null -> validationError = strings.selectStockFirstError
                    lots == null || lots <= 0 -> validationError = strings.lotsSellPositiveError
                    lots > stk.totalLots -> validationError = strings.lotsExceedHoldingError(stk.totalLots)
                    price == null || price <= 0L -> validationError = strings.sellingPricePositiveError
                    else -> {
                        validationError = null
                        isSubmitting = true
                        onConfirmStockSell(stk.id, lots, price, fee, acc.id) { success, errMsg ->
                            isSubmitting = false
                            if (!success) validationError = errMsg ?: strings.failedSellStockError
                        }
                    }
                }
            } else {
                val fnd = selectedFund
                val units = LocaleNumberParser.parseDoubleAmount(fundUnitsToSellStr)
                val nav = LocaleNumberParser.parseDoubleAmount(fundNavStr)
                val fee = fundSellFeeStr.toLongOrNull() ?: 0L
                when {
                    fnd == null -> validationError = strings.selectFundFirstError
                    units == null || units <= 0.0 -> validationError = strings.unitsSellPositiveError
                    units > fnd.totalUnits + 0.0001 -> validationError = strings.unitsExceedHoldingError
                    nav == null || nav <= 0.0 -> validationError = strings.sellingNavPositiveError
                    else -> {
                        validationError = null
                        isSubmitting = true
                        onConfirmFundSell(fnd.id, units, nav, fee, acc.id) { success, errMsg ->
                            isSubmitting = false
                            if (!success) validationError = errMsg ?: strings.failedSellFundError
                        }
                    }
                }
            }
        },
        dismissText = strings.cancel,
        onDismissAction = { if (!isSubmitting) onDismiss() }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            VeloraSegmentedBar(
                options = listOf(strings.stocksShort, strings.mutualFundsShort),
                selectedIndex = assetTypeTab,
                onSelect = {
                    if (!isSubmitting) {
                        assetTypeTab = it
                        validationError = null
                    }
                }
            )

            if (assetTypeTab == 0) {
                if (stocks.isEmpty()) {
                    Text(strings.noStockToSell, style = MaterialTheme.typography.bodySmall)
                } else {
                    ExposedDropdownMenuBox(
                        expanded = stockExpanded,
                        onExpandedChange = { stockExpanded = !stockExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedStock?.ticker ?: strings.selectStockLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.stockLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stockExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                        )
                        ExposedDropdownMenu(
                            expanded = stockExpanded,
                            onDismissRequest = { stockExpanded = false }
                        ) {
                            for (stk in stocks) {
                                DropdownMenuItem(
                                    text = { Text("${stk.ticker} (${stk.totalLots} Lot)") },
                                    onClick = {
                                        selectedStock = stk
                                        stockPriceStr = stk.currentMarketPrice.toString()
                                        validationError = null
                                        stockExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = stockLotsToSellStr,
                        onValueChange = {
                            stockLotsToSellStr = it.filter { ch -> ch.isDigit() }
                            validationError = null
                        },
                        label = { Text(strings.lotsToSellLabel(selectedStock?.totalLots ?: 0)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                    )

                    OutlinedTextField(
                        value = stockPriceStr,
                        onValueChange = {
                            stockPriceStr = it.filter { ch -> ch.isDigit() }
                            validationError = null
                        },
                        label = { Text(strings.sellingPricePerShareLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                    )

                    OutlinedTextField(
                        value = stockSellFeeStr,
                        onValueChange = { stockSellFeeStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.sellingFeeLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                    )

                    selectedStock?.let { stk ->
                        val lots = stockLotsToSellStr.toIntOrNull() ?: 0
                        val price = stockPriceStr.toLongOrNull() ?: 0L
                        val fee = stockSellFeeStr.toLongOrNull() ?: 0L
                        if (lots in 1..stk.totalLots && price > 0L) {
                            val gross = lots.toLong() * 100L * price
                            val net = gross - fee
                            val cost = if (lots == stk.totalLots) stk.totalCostBasis else lots.toLong() * 100L * stk.avgPricePerShare
                            val pl = gross - cost - fee
                            Text(
                                text = "${strings.estimatedCashReceived}: ${FinanceCalculator.formatRupiah(net)}",
                                style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${strings.estimatedRealizedPl}: ${if (pl >= 0) "+" else ""}${FinanceCalculator.formatRupiah(pl)}",
                                style = VeloraNumericBodyStyle.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (pl >= 0) EmeraldIncome else CrimsonExpense
                                )
                            )
                        }
                    }
                }
            } else {
                if (funds.isEmpty()) {
                    Text(strings.noFundToSell, style = MaterialTheme.typography.bodySmall)
                } else {
                    ExposedDropdownMenuBox(
                        expanded = fundExpanded,
                        onExpandedChange = { fundExpanded = !fundExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedFund?.fundName ?: strings.selectFundLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.mutualFundLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fundExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                        )
                        ExposedDropdownMenu(
                            expanded = fundExpanded,
                            onDismissRequest = { fundExpanded = false }
                        ) {
                            for (fnd in funds) {
                                DropdownMenuItem(
                                    text = { Text("${fnd.fundName} (${LocaleNumberParser.formatUnits(fnd.totalUnits)} ${strings.unitSuffix})") },
                                    onClick = {
                                        selectedFund = fnd
                                        fundNavStr = fnd.currentNav.toString()
                                        validationError = null
                                        fundExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = fundUnitsToSellStr,
                        onValueChange = {
                            fundUnitsToSellStr = it
                            validationError = null
                        },
                        label = { Text(strings.unitsToSellLabel(LocaleNumberParser.formatUnits(selectedFund?.totalUnits ?: 0.0))) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                    )

                    OutlinedTextField(
                        value = fundNavStr,
                        onValueChange = {
                            fundNavStr = it
                            validationError = null
                        },
                        label = { Text(strings.sellingNavPerUnitLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                    )

                    OutlinedTextField(
                        value = fundSellFeeStr,
                        onValueChange = { fundSellFeeStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.fundSellFeeLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                    )

                    selectedFund?.let { fnd ->
                        val u = LocaleNumberParser.parseDoubleAmount(fundUnitsToSellStr) ?: 0.0
                        val n = LocaleNumberParser.parseDoubleAmount(fundNavStr) ?: 0.0
                        val fee = fundSellFeeStr.toLongOrNull() ?: 0L
                        if (u > 0.0 && u <= fnd.totalUnits + 0.0001 && n > 0.0) {
                            val gross = (u * n).roundToLong()
                            val net = maxOf(0L, gross - fee)
                            Text(
                                text = "${strings.estimatedCashReceived}: ${FinanceCalculator.formatRupiah(net)}",
                                style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = accountExpanded,
                onExpandedChange = { accountExpanded = !accountExpanded }
            ) {
                OutlinedTextField(
                    value = selectedDestinationAccount?.let { localizedAccountName(it.name, language) } ?: strings.selectTargetCashPlaceholder,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.proceedsToAccountLabel) },
                    leadingIcon = selectedDestinationAccount?.let { acc ->
                        { AccountIconBadge(account = acc, size = 24.dp) }
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                ExposedDropdownMenu(
                    expanded = accountExpanded,
                    onDismissRequest = { accountExpanded = false }
                ) {
                    for (acc in liquidAccounts) {
                        DropdownMenuItem(
                            text = { Text("${localizedAccountName(acc.name, language)} (${acc.type.localizedLabel(language)})") },
                            leadingIcon = { AccountIconBadge(account = acc, size = 24.dp) },
                            onClick = {
                                selectedDestinationAccount = acc
                                validationError = null
                                accountExpanded = false
                            }
                        )
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
