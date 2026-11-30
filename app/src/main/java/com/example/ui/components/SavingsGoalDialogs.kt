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
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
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
import com.example.data.model.ContributionCadence
import com.example.data.model.GoalCategory
import com.example.data.model.GoalContributionEntity
import com.example.data.model.GoalContributionType
import com.example.data.model.SavingsGoalEntity
import com.example.domain.FinanceCalculator
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedAccountName
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.v130Copy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraNumericBodyStyle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOrEditGoalDialog(
    existingGoal: SavingsGoalEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: GoalCategory,
        targetAmount: Long,
        initialSavedAmount: Long,
        targetDateMillis: Long?,
        plannedContributionAmount: Long?,
        plannedCadence: ContributionCadence,
        notes: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy = v130Copy(language)
    val locale = remember(language) { localeFor(language) }
    val dateFormat = remember(language) { SimpleDateFormat("dd MMM yyyy", locale) }

    var title by remember { mutableStateOf(existingGoal?.title ?: "") }
    var category by remember { mutableStateOf(existingGoal?.category ?: GoalCategory.EMERGENCY_FUND) }
    var targetStr by remember { mutableStateOf(existingGoal?.targetAmount?.toString() ?: "") }
    var initialSavedStr by remember { mutableStateOf((existingGoal?.currentSavedAmount ?: 0L).toString()) }
    var plannedAmtStr by remember { mutableStateOf(existingGoal?.plannedContributionAmount?.toString() ?: "") }
    var cadence by remember { mutableStateOf(existingGoal?.plannedCadence ?: ContributionCadence.MONTHLY) }
    var hasTargetDate by remember { mutableStateOf(existingGoal?.targetDateMillis != null) }
    var targetDateMillis by remember {
        mutableLongStateOf(existingGoal?.targetDateMillis ?: (System.currentTimeMillis() + 180L * 86_400_000L))
    }
    var notes by remember { mutableStateOf(existingGoal?.notes ?: "") }

    var catExpanded by remember { mutableStateOf(false) }
    var cadenceExpanded by remember { mutableStateOf(false) }

    val openTargetDatePicker = {
        val cal = Calendar.getInstance().apply { timeInMillis = targetDateMillis }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val picked = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, 9, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                targetDateMillis = picked.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val targetVal = targetStr.toLongOrNull() ?: 0L

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = if (existingGoal == null) copy.addGoalTitle else copy.editGoalTitle,
        headerIcon = Icons.Default.Flag,
        confirmText = strings.save,
        confirmEnabled = title.isNotBlank() && targetVal > 0L,
        confirmTag = "save_goal_button",
        onConfirm = {
            val initSaved = initialSavedStr.toLongOrNull() ?: 0L
            val plannedAmt = plannedAmtStr.toLongOrNull()?.takeIf { it > 0L }
            onSave(
                title.trim(),
                category,
                targetVal,
                initSaved,
                if (hasTargetDate) targetDateMillis else null,
                plannedAmt,
                cadence,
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
                value = title,
                onValueChange = { title = it },
                label = { Text(copy.goalTitleLabel) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                modifier = Modifier.fillMaxWidth().testTag("goal_title_input")
            )

            ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = !catExpanded }) {
                OutlinedTextField(
                    value = category.localizedLabel(language),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(copy.goalCategoryLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                    GoalCategory.entries.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.localizedLabel(language)) },
                            onClick = { category = cat; catExpanded = false }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = targetStr,
                onValueChange = { targetStr = it.filter { ch -> ch.isDigit() } },
                label = { Text(copy.goalTargetAmountLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                modifier = Modifier.fillMaxWidth().testTag("goal_target_input")
            )

            if (existingGoal == null) {
                OutlinedTextField(
                    value = initialSavedStr,
                    onValueChange = { initialSavedStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text(copy.goalInitialSavedLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = plannedAmtStr,
                onValueChange = { plannedAmtStr = it.filter { ch -> ch.isDigit() } },
                label = { Text(copy.goalPlannedAmountLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(expanded = cadenceExpanded, onExpandedChange = { cadenceExpanded = !cadenceExpanded }) {
                OutlinedTextField(
                    value = cadence.localizedLabel(language),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(copy.goalPlannedCadenceLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cadenceExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                ExposedDropdownMenu(expanded = cadenceExpanded, onDismissRequest = { cadenceExpanded = false }) {
                    ContributionCadence.entries.forEach { cad ->
                        DropdownMenuItem(
                            text = { Text(cad.localizedLabel(language)) },
                            onClick = { cadence = cad; cadenceExpanded = false }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = copy.goalTargetDateToggle,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Switch(
                    checked = hasTargetDate,
                    onCheckedChange = { hasTargetDate = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = VeloraGold, checkedTrackColor = VeloraGold.copy(alpha = 0.3f))
                )
            }

            if (hasTargetDate) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { openTargetDatePicker() }
                        .testTag("goal_target_date_field")
                ) {
                    OutlinedTextField(
                        value = dateFormat.format(Date(targetDateMillis)),
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        trailingIcon = {
                            Icon(Icons.Default.CalendarMonth, contentDescription = copy.goalTargetDateToggle, tint = VeloraGold)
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
fun GoalContributeDialog(
    goal: SavingsGoalEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (
        amount: Long,
        createRealTransfer: Boolean,
        fromAccountId: Long?,
        toAccountId: Long?,
        notes: String?
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy = v130Copy(language)
    val liquidAccounts = remember(accounts) {
        accounts.filter { !it.isDeleted && it.type != AccountType.LIABILITY }
    }

    var amountStr by remember { mutableStateOf("") }
    var useRealTransfer by remember { mutableStateOf(false) }
    var fromAccount by remember { mutableStateOf(liquidAccounts.firstOrNull()) }
    var toAccount by remember {
        mutableStateOf(
            liquidAccounts.firstOrNull { it.id != liquidAccounts.firstOrNull()?.id }
                ?: liquidAccounts.firstOrNull()
        )
    }
    var notes by remember { mutableStateOf("") }
    var fromExpanded by remember { mutableStateOf(false) }
    var toExpanded by remember { mutableStateOf(false) }

    val amtVal = amountStr.toLongOrNull() ?: 0L
    val accountsValid = !useRealTransfer || (fromAccount != null && toAccount != null && fromAccount!!.id != toAccount!!.id)

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = "${copy.addContributionBtn}: ${goal.title}",
        headerIcon = Icons.Default.AddCard,
        headerTint = EmeraldIncome,
        confirmText = copy.addContributionBtn,
        confirmEnabled = amtVal > 0L && accountsValid,
        confirmTag = "confirm_goal_contribute_button",
        onConfirm = {
            onConfirm(
                amtVal,
                useRealTransfer,
                fromAccount?.id,
                toAccount?.id,
                notes.trim().ifBlank { null }
            )
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
                label = { Text(copy.contributionAmountLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                modifier = Modifier.fillMaxWidth().testTag("goal_contribute_amount_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VeloraFilterPill(
                    label = copy.contributeVirtualMode,
                    selected = !useRealTransfer,
                    onClick = { useRealTransfer = false },
                    modifier = Modifier.weight(1f)
                )
                if (liquidAccounts.size >= 2) {
                    VeloraFilterPill(
                        label = copy.contributeLinkedTransferMode,
                        selected = useRealTransfer,
                        onClick = { useRealTransfer = true },
                        accentColor = ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(
                text = if (useRealTransfer) copy.contributeTransferExplain else copy.contributeVirtualExplain,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (useRealTransfer && liquidAccounts.size >= 2) {
                ExposedDropdownMenuBox(expanded = fromExpanded, onExpandedChange = { fromExpanded = !fromExpanded }) {
                    OutlinedTextField(
                        value = fromAccount?.let { localizedAccountName(it.name, language) } ?: "-",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.sourceAccountLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fromExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                    )
                    ExposedDropdownMenu(expanded = fromExpanded, onDismissRequest = { fromExpanded = false }) {
                        liquidAccounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text(localizedAccountName(acc.name, language)) },
                                onClick = { fromAccount = acc; fromExpanded = false }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(expanded = toExpanded, onExpandedChange = { toExpanded = !toExpanded }) {
                    OutlinedTextField(
                        value = toAccount?.let { localizedAccountName(it.name, language) } ?: "-",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.destinationAccountLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                    )
                    ExposedDropdownMenu(expanded = toExpanded, onDismissRequest = { toExpanded = false }) {
                        liquidAccounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text(localizedAccountName(acc.name, language)) },
                                onClick = { toAccount = acc; toExpanded = false }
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
fun GoalContributionHistoryDialog(
    goal: SavingsGoalEntity,
    contributions: List<GoalContributionEntity>,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy = v130Copy(language)
    val locale = remember(language) { localeFor(language) }
    val dateFormat = remember(language) { SimpleDateFormat("dd MMM yyyy, HH:mm", locale) }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = "${copy.contributionHistoryTitle}: ${goal.title}",
        headerIcon = Icons.Default.History,
        confirmText = strings.close,
        onConfirm = onDismiss,
        dismissText = null,
        onDismissAction = null
    ) {
        if (contributions.isEmpty()) {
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
                contributions.forEach { contrib ->
                    VeloraCard(cornerRadius = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dateFormat.format(Date(contrib.contributedAtMillis)),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val isWithdrawal = contrib.type == GoalContributionType.WITHDRAWAL
                                Text(
                                    text = when (contrib.type) {
                                        GoalContributionType.LINKED_TRANSFER -> copy.contributeLinkedTransferMode
                                        GoalContributionType.WITHDRAWAL -> if (language == com.example.data.model.AppLanguage.ID) "Penarikan Target" else "Goal Withdrawal"
                                        GoalContributionType.VIRTUAL_ALLOCATION -> copy.contributeVirtualMode
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (contrib.type) {
                                        GoalContributionType.LINKED_TRANSFER -> ElectricCyan
                                        GoalContributionType.WITHDRAWAL -> com.example.ui.theme.CrimsonExpense
                                        GoalContributionType.VIRTUAL_ALLOCATION -> EmeraldIncome
                                    }
                                )
                            }
                            val isWithdrawal = contrib.type == GoalContributionType.WITHDRAWAL
                            Text(
                                text = (if (isWithdrawal) "-" else "+") + FinanceCalculator.formatRupiah(contrib.amount),
                                style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                                color = if (isWithdrawal) com.example.ui.theme.CrimsonExpense else EmeraldIncome
                            )
                        }
                    }
                }
            }
        }
    }
}
