package com.example.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.BillCategory
import com.example.data.model.BillEntity
import com.example.data.model.BillPaymentEntity
import com.example.data.model.BillRecurrence
import com.example.domain.FinanceCalculator
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedAccountName
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.v130Copy
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraNumericBodyStyle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOrEditBillDialog(
    existingBill: BillEntity? = null,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: BillCategory,
        amount: Long,
        dueDateMillis: Long,
        recurrence: BillRecurrence,
        customIntervalDays: Int,
        linkedAccountId: Long?,
        reminderDaysBefore: Int,
        notes: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy = v130Copy(language)
    val locale = remember(language) { localeFor(language) }
    val dateFormat = remember(language) { SimpleDateFormat("dd MMM yyyy", locale) }

    val liquidAccounts = remember(accounts) {
        accounts.filter { !it.isDeleted && it.type != AccountType.LIABILITY }
    }

    var name by remember { mutableStateOf(existingBill?.name ?: "") }
    var category by remember { mutableStateOf(existingBill?.category ?: BillCategory.SUBSCRIPTION) }
    var amountStr by remember { mutableStateOf(existingBill?.amount?.toString() ?: "") }
    var dueDateMillis by remember { mutableLongStateOf(existingBill?.dueDateMillis ?: System.currentTimeMillis()) }
    var recurrence by remember { mutableStateOf(existingBill?.recurrence ?: BillRecurrence.MONTHLY) }
    var customDaysStr by remember { mutableStateOf((existingBill?.customIntervalDays ?: 30).toString()) }
    var reminderDaysStr by remember { mutableStateOf((existingBill?.reminderDaysBefore ?: 3).toString()) }
    var selectedAccount by remember {
        mutableStateOf(
            liquidAccounts.firstOrNull { it.id == existingBill?.linkedAccountId }
                ?: liquidAccounts.firstOrNull()
        )
    }
    var notes by remember { mutableStateOf(existingBill?.notes ?: "") }

    var catExpanded by remember { mutableStateOf(false) }
    var recExpanded by remember { mutableStateOf(false) }
    var accExpanded by remember { mutableStateOf(false) }

    val openDueDatePicker = {
        val cal = Calendar.getInstance().apply { timeInMillis = dueDateMillis }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val picked = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, 9, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                dueDateMillis = picked.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val amountVal = amountStr.toLongOrNull() ?: 0L

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = if (existingBill == null) copy.addBillTitle else copy.editBillTitle,
        headerIcon = Icons.Default.ReceiptLong,
        confirmText = strings.save,
        confirmEnabled = name.isNotBlank() && amountVal > 0L,
        confirmTag = "save_bill_button",
        onConfirm = {
            val customDays = (customDaysStr.toIntOrNull() ?: 30).coerceAtLeast(1)
            val remDays = (reminderDaysStr.toIntOrNull() ?: 3).coerceIn(0, 60)
            onSave(
                name.trim(),
                category,
                amountVal,
                dueDateMillis,
                recurrence,
                customDays,
                selectedAccount?.id,
                remDays,
                notes.trim().ifBlank { null }
            )
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(copy.billNameLabel) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                modifier = Modifier.fillMaxWidth().testTag("bill_name_input")
            )

            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
                label = { Text(copy.billAmountLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                modifier = Modifier.fillMaxWidth().testTag("bill_amount_input")
            )

            ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = !catExpanded }) {
                OutlinedTextField(
                    value = category.localizedLabel(language),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(copy.billCategoryLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                    BillCategory.entries.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.localizedLabel(language)) },
                            onClick = { category = cat; catExpanded = false }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(expanded = recExpanded, onExpandedChange = { recExpanded = !recExpanded }) {
                OutlinedTextField(
                    value = recurrence.localizedLabel(language),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(copy.billRecurrenceLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = recExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                ExposedDropdownMenu(expanded = recExpanded, onDismissRequest = { recExpanded = false }) {
                    BillRecurrence.entries.forEach { rec ->
                        DropdownMenuItem(
                            text = { Text(rec.localizedLabel(language)) },
                            onClick = { recurrence = rec; recExpanded = false }
                        )
                    }
                }
            }

            if (recurrence == BillRecurrence.CUSTOM_DAYS) {
                OutlinedTextField(
                    value = customDaysStr,
                    onValueChange = { customDaysStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text(copy.billCustomDaysLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { openDueDatePicker() }
                    .testTag("bill_due_date_field")
            ) {
                OutlinedTextField(
                    value = dateFormat.format(Date(dueDateMillis)),
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text(copy.billDueDateLabel) },
                    trailingIcon = {
                        Icon(Icons.Default.CalendarMonth, contentDescription = copy.billDueDateLabel, tint = VeloraGold)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTrailingIconColor = VeloraGold,
                        disabledContainerColor = Color.Transparent
                    )
                )
            }

            OutlinedTextField(
                value = reminderDaysStr,
                onValueChange = { reminderDaysStr = it.filter { ch -> ch.isDigit() } },
                label = { Text(copy.billReminderDaysLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                modifier = Modifier.fillMaxWidth()
            )

            if (liquidAccounts.isNotEmpty()) {
                ExposedDropdownMenuBox(expanded = accExpanded, onExpandedChange = { accExpanded = !accExpanded }) {
                    OutlinedTextField(
                        value = selectedAccount?.let { localizedAccountName(it.name, language) } ?: "-",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(copy.billAccountLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                    )
                    ExposedDropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) {
                        liquidAccounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text(localizedAccountName(acc.name, language)) },
                                onClick = { selectedAccount = acc; accExpanded = false }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.notesLabel) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarkBillPaidDialog(
    bill: BillEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (paidAmount: Long, accountId: Long?, alsoRecordTransaction: Boolean, notes: String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy = v130Copy(language)
    val liquidAccounts = remember(accounts) {
        accounts.filter { !it.isDeleted && it.type != AccountType.LIABILITY }
    }

    var amountStr by remember { mutableStateOf(bill.amount.toString()) }
    var alsoRecordTx by remember { mutableStateOf(liquidAccounts.isNotEmpty()) }
    var selectedAccount by remember {
        mutableStateOf(
            liquidAccounts.firstOrNull { it.id == bill.linkedAccountId }
                ?: liquidAccounts.firstOrNull()
        )
    }
    var notes by remember { mutableStateOf("") }
    var accExpanded by remember { mutableStateOf(false) }

    val paidVal = amountStr.toLongOrNull() ?: 0L

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = "${copy.markPaidBtn}: ${bill.name}",
        headerIcon = Icons.Default.CheckCircle,
        headerTint = EmeraldIncome,
        confirmText = copy.markPaidBtn,
        confirmEnabled = paidVal > 0L && (!alsoRecordTx || selectedAccount != null),
        confirmTag = "confirm_mark_paid_button",
        onConfirm = {
            onConfirm(
                paidVal,
                selectedAccount?.id,
                alsoRecordTx && selectedAccount != null,
                notes.trim().ifBlank { null }
            )
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
                label = { Text(copy.billAmountLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                modifier = Modifier.fillMaxWidth().testTag("mark_paid_amount_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = copy.alsoRecordExpenseToggle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Switch(
                    checked = alsoRecordTx,
                    onCheckedChange = { alsoRecordTx = it },
                    enabled = liquidAccounts.isNotEmpty(),
                    colors = SwitchDefaults.colors(checkedThumbColor = VeloraGold, checkedTrackColor = VeloraGold.copy(alpha = 0.3f))
                )
            }

            if (alsoRecordTx && liquidAccounts.isNotEmpty()) {
                ExposedDropdownMenuBox(expanded = accExpanded, onExpandedChange = { accExpanded = !accExpanded }) {
                    OutlinedTextField(
                        value = selectedAccount?.let { localizedAccountName(it.name, language) } ?: "-",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(copy.billAccountLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                    )
                    ExposedDropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) {
                        liquidAccounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text(localizedAccountName(acc.name, language)) },
                                onClick = { selectedAccount = acc; accExpanded = false }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.notesLabel) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun BillPaymentHistoryDialog(
    bill: BillEntity,
    payments: List<BillPaymentEntity>,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy = v130Copy(language)
    val locale = remember(language) { localeFor(language) }
    val dateFormat = remember(language) { SimpleDateFormat("dd MMM yyyy, HH:mm", locale) }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = "${copy.paymentHistoryTitle}: ${bill.name}",
        headerIcon = Icons.Default.History,
        confirmText = strings.close,
        onConfirm = onDismiss,
        dismissText = null,
        onDismissAction = null
    ) {
        if (payments.isEmpty()) {
            Text(
                text = strings.noTransactionsYet,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                payments.forEach { pmt ->
                    VeloraCard(cornerRadius = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dateFormat.format(Date(pmt.paidAtMillis)),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!pmt.notes.isNullOrBlank()) {
                                    Text(
                                        text = pmt.notes,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = FinanceCalculator.formatRupiah(pmt.paidAmount),
                                style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                                color = VeloraGold
                            )
                        }
                    }
                }
            }
        }
    }
}
