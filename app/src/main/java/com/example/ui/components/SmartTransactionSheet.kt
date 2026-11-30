package com.example.ui.components

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.domain.FinanceCalculator
import com.example.domain.ParsedTransactionDraft
import com.example.domain.SmartTransactionParser
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedAccountName
import com.example.ui.localization.localizedCategoryName
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.v130Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraNumericBodyStyle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmartTransactionSheet(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    existingTransactions: List<TransactionEntity>,
    onDismiss: () -> Unit,
    onConfirmSave: (ParsedTransactionDraft, (Boolean, String?) -> Unit) -> Unit
) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val copy = remember(language) { v130Copy(language) }
    val context = LocalContext.current
    val locale = remember(language) { localeFor(language) }
    val dateFormat = remember(language) { SimpleDateFormat("dd MMM yyyy, HH:mm", locale) }

    BackHandler { onDismiss() }

    var rawInput by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedPair = remember(rawInput, accounts, categories, existingTransactions, language) {
        if (rawInput.isBlank()) {
            null
        } else {
            val draft = SmartTransactionParser.parse(
                rawInput = rawInput,
                accounts = accounts,
                categories = categories,
                isIndonesian = (language == com.example.data.model.AppLanguage.ID)
            )
            val dup = SmartTransactionParser.findPotentialDuplicate(draft, existingTransactions)
            draft to dup
        }
    }

    // Editable overrides synchronized whenever parser draft changes
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editedTitle by remember { mutableStateOf("") }
    var editedAmountStr by remember { mutableStateOf("") }
    var sourceAccId by remember { mutableStateOf<Long?>(null) }
    var destAccId by remember { mutableStateOf<Long?>(null) }
    var categoryId by remember { mutableStateOf<Long?>(null) }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(parsedPair?.first) {
        val draft = parsedPair?.first
        if (draft != null) {
            selectedType = draft.type
            editedTitle = draft.title
            editedAmountStr = draft.amount?.toString() ?: ""
            sourceAccId = draft.sourceAccountId
            destAccId = draft.destinationAccountId
            categoryId = draft.categoryId
            dateMillis = draft.dateMillis
            errorMsg = null
        }
    }

    val activeAccounts = remember(accounts) { accounts.filter { !it.isDeleted } }
    val liquidAccounts = remember(activeAccounts) { activeAccounts.filter { it.type != AccountType.LIABILITY } }
    val liabilityAccounts = remember(activeAccounts) { activeAccounts.filter { it.type == AccountType.LIABILITY } }
    val filteredCategories = remember(categories, selectedType) {
        if (selectedType == TransactionType.INCOME) {
            categories.filter { it.group == CategoryGroup.INCOME }
        } else {
            categories.filter { it.group != CategoryGroup.INCOME }
        }
    }

    val currentAmount = editedAmountStr.toLongOrNull()
    val effectiveSourceAccount = activeAccounts.find { it.id == sourceAccId }
    val effectiveDestAccount = activeAccounts.find { it.id == destAccId }
    val effectiveCategory = filteredCategories.find { it.id == categoryId } ?: filteredCategories.firstOrNull()

    val effectiveDraft = remember(
        rawInput,
        selectedType,
        editedTitle,
        currentAmount,
        effectiveSourceAccount,
        effectiveDestAccount,
        effectiveCategory,
        dateMillis
    ) {
        val srcId = effectiveSourceAccount?.id
        val dstId = effectiveDestAccount?.id
        val needsDest = selectedType == TransactionType.TRANSFER || selectedType == TransactionType.DEBT_PAYMENT
        ParsedTransactionDraft(
            rawInput = rawInput,
            type = selectedType,
            amount = currentAmount,
            title = editedTitle.ifBlank { strings.expense },
            sourceAccountId = srcId,
            destinationAccountId = dstId,
            categoryId = if (needsDest) null else effectiveCategory?.id,
            dateMillis = dateMillis,
            notes = null,
            confidence = parsedPair?.first?.confidence ?: 0f,
            missingAmount = currentAmount == null || currentAmount <= 0L,
            missingSourceAccount = srcId == null,
            missingDestinationAccount = needsDest && (dstId == null || dstId == srcId),
            missingCategory = !needsDest && effectiveCategory == null
        )
    }

    val liveDuplicate = remember(effectiveDraft, existingTransactions) {
        if (rawInput.isBlank()) null
        else SmartTransactionParser.findPotentialDuplicate(effectiveDraft, existingTransactions)
    }

    var sourceExpanded by remember { mutableStateOf(false) }
    var destExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f))
                .padding(horizontal = 12.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .veloraContentWidth()
                    .border(1.dp, VeloraGold.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                    .testTag("smart_input_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(VeloraGold.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = VeloraGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = copy.smartInputTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = copy.smartInputSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { if (!isSaving) onDismiss() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = strings.close)
                        }
                    }

                    // Natural Language TextField
                    OutlinedTextField(
                        value = rawInput,
                        onValueChange = { rawInput = it; errorMsg = null },
                        placeholder = { Text(copy.smartInputHint) },
                        trailingIcon = {
                            if (rawInput.isNotEmpty()) {
                                IconButton(onClick = { rawInput = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = strings.clearDesc)
                                }
                            }
                        },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VeloraGold,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_input_field")
                    )

                    // Quick Examples
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = copy.smartInputExamplesLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            copy.smartInputExamples.forEachIndexed { idx, example ->
                                VeloraFilterPill(
                                    label = example,
                                    selected = rawInput == example,
                                    onClick = { rawInput = example },
                                    modifier = Modifier.testTag("smart_example_$idx")
                                )
                            }
                        }
                    }

                    // Parsed Editable Preview
                    if (rawInput.isNotBlank()) {
                        VeloraCard(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            borderColor = VeloraGold.copy(alpha = 0.35f)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = copy.smartInputParsedPreview,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val confPct = ((parsedPair?.first?.confidence ?: 0f) * 100).toInt()
                                    VeloraPillBadge(
                                        text = copy.smartInputConfidence(confPct),
                                        tint = if (confPct >= 80) EmeraldIncome else AmberLiability
                                    )
                                }

                                // Ambiguity notice if any required fields couldn't be inferred
                                if (!effectiveDraft.isReadyToSave) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(AmberLiability.copy(alpha = 0.14f))
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = AmberLiability, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = copy.smartInputAmbiguityTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberLiability
                                        )
                                    }
                                }

                                // Type Chips
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        TransactionType.EXPENSE,
                                        TransactionType.INCOME,
                                        TransactionType.TRANSFER,
                                        TransactionType.DEBT_PAYMENT
                                    ).forEach { txType ->
                                        VeloraFilterPill(
                                            label = txType.localizedLabel(language),
                                            selected = selectedType == txType,
                                            onClick = { selectedType = txType }
                                        )
                                    }
                                }

                                // Editable Title & Amount
                                OutlinedTextField(
                                    value = editedTitle,
                                    onValueChange = { editedTitle = it },
                                    label = { Text(strings.expenseNameLabel) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("smart_input_title_field")
                                )

                                OutlinedTextField(
                                    value = editedAmountStr,
                                    onValueChange = { editedAmountStr = it.filter { ch -> ch.isDigit() } },
                                    label = { Text(strings.amountIdrLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    supportingText = currentAmount?.let {
                                        { Text(FinanceCalculator.formatRupiah(it), style = VeloraNumericBodyStyle, color = VeloraGold) }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("smart_input_amount_field")
                                )

                                // Source Account Picker
                                val sourceCandidates = when (selectedType) {
                                    TransactionType.INCOME, TransactionType.TRANSFER, TransactionType.DEBT_PAYMENT -> liquidAccounts
                                    else -> activeAccounts
                                }
                                ExposedDropdownMenuBox(
                                    expanded = sourceExpanded,
                                    onExpandedChange = { sourceExpanded = !sourceExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = effectiveSourceAccount?.let { localizedAccountName(it.name, language) }
                                            ?: strings.selectSourceAccount,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = {
                                            Text(
                                                if (selectedType == TransactionType.INCOME) strings.depositToAccountLabel
                                                else strings.sourceAccountLabel
                                            )
                                        },
                                        leadingIcon = effectiveSourceAccount?.let { acc ->
                                            { AccountIconBadge(account = acc, size = 24.dp) }
                                        },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sourceExpanded) },
                                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                                    )
                                    ExposedDropdownMenu(
                                        expanded = sourceExpanded,
                                        onDismissRequest = { sourceExpanded = false }
                                    ) {
                                        for (acc in sourceCandidates) {
                                            DropdownMenuItem(
                                                text = { Text("${localizedAccountName(acc.name, language)} (${FinanceCalculator.formatRupiah(acc.currentBalance)})") },
                                                leadingIcon = { AccountIconBadge(account = acc, size = 22.dp) },
                                                onClick = {
                                                    sourceAccId = acc.id
                                                    sourceExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                // Destination Account Picker for TRANSFER / DEBT_PAYMENT
                                if (selectedType == TransactionType.TRANSFER || selectedType == TransactionType.DEBT_PAYMENT) {
                                    val destCandidates = if (selectedType == TransactionType.DEBT_PAYMENT) liabilityAccounts else liquidAccounts
                                    ExposedDropdownMenuBox(
                                        expanded = destExpanded,
                                        onExpandedChange = { destExpanded = !destExpanded }
                                    ) {
                                        OutlinedTextField(
                                            value = effectiveDestAccount?.let { localizedAccountName(it.name, language) }
                                                ?: strings.selectDestPlaceholder,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text(strings.destinationAccountLabel) },
                                            leadingIcon = effectiveDestAccount?.let { acc ->
                                                { AccountIconBadge(account = acc, size = 24.dp) }
                                            },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = destExpanded) },
                                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                                        )
                                        ExposedDropdownMenu(
                                            expanded = destExpanded,
                                            onDismissRequest = { destExpanded = false }
                                        ) {
                                            for (acc in destCandidates) {
                                                DropdownMenuItem(
                                                    text = { Text(localizedAccountName(acc.name, language)) },
                                                    leadingIcon = { AccountIconBadge(account = acc, size = 22.dp) },
                                                    onClick = {
                                                        destAccId = acc.id
                                                        destExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // Category Picker
                                    ExposedDropdownMenuBox(
                                        expanded = categoryExpanded,
                                        onExpandedChange = { categoryExpanded = !categoryExpanded }
                                    ) {
                                        OutlinedTextField(
                                            value = effectiveCategory?.let { localizedCategoryName(it.name, language) }
                                                ?: strings.selectCategory,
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
                                            for (cat in filteredCategories) {
                                                DropdownMenuItem(
                                                    text = { Text(localizedCategoryName(cat.name, language)) },
                                                    onClick = {
                                                        categoryId = cat.id
                                                        categoryExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Date Picker Pill
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                                            DatePickerDialog(
                                                context,
                                                { _, y, m, d ->
                                                    val updated = Calendar.getInstance().apply {
                                                        timeInMillis = dateMillis
                                                        set(y, m, d)
                                                    }
                                                    dateMillis = updated.timeInMillis
                                                },
                                                cal.get(Calendar.YEAR),
                                                cal.get(Calendar.MONTH),
                                                cal.get(Calendar.DAY_OF_MONTH)
                                            ).show()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "${strings.dateLabel}: ${dateFormat.format(Date(dateMillis))}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                // Potential Duplicate Warning
                                if (liveDuplicate != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(AmberLiability.copy(alpha = 0.16f))
                                            .border(1.dp, AmberLiability.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                            .padding(10.dp)
                                            .testTag("smart_input_duplicate_banner"),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = AmberLiability, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = copy.smartInputDuplicateWarning,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            isSaving = true
                            onConfirmSave(effectiveDraft) { ok, err ->
                                isSaving = false
                                if (ok) {
                                    onDismiss()
                                } else {
                                    errorMsg = err
                                }
                            }
                        },
                        enabled = !isSaving && rawInput.isNotBlank() && effectiveDraft.isReadyToSave,
                        colors = ButtonDefaults.buttonColors(containerColor = VeloraGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("smart_input_save_button")
                    ) {
                        Text(
                            text = copy.smartInputConfirmSave,
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
