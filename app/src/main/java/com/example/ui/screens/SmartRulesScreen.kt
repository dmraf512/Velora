package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.RuleExecutionStatus
import com.example.data.model.TransactionRuleEntity
import com.example.domain.RuleActions
import com.example.domain.RuleConditions
import com.example.domain.RuleDryRunMatch
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraLuxuryDialog
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraSegmentedBar
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.v200Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGoldChampagne
import com.example.ui.viewmodel.VeloraViewModel

@Composable
fun SmartRulesScreen(
    viewModel: VeloraViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val copy = remember(language) { v200Copy(language) }

    val rules by viewModel.v2.transactionRules.collectAsState()
    val logs by viewModel.v2.ruleExecutionLogs.collectAsState()
    val categories by viewModel.categories.collectAsState()

    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Rules, 1 = Logs
    var showCreateDialog by remember { mutableStateOf(false) }
    var dryRunResults by remember { mutableStateOf<Pair<String, List<RuleDryRunMatch>>?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("smart_rules_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = copy.addRuleLabel)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                VeloraSubScreenTopBar(
                    title = copy.smartRulesTitle,
                    subtitle = copy.smartRulesSub,
                    onBack = onBack,
                    modifier = Modifier.veloraContentWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.veloraContentWidth().fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VeloraSegmentedBar(
                        options = listOf(copy.smartRulesTitle, copy.ruleExecutionLogLabel),
                        selectedIndex = tabIndex,
                        onSelect = { tabIndex = it },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { viewModel.v2.applyRulesRetroactively() },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                    }
                }
            }

            if (tabIndex == 0) {
                if (rules.isEmpty()) {
                    item {
                        VeloraEmptyState(
                            icon = Icons.Default.AutoFixHigh,
                            title = copy.smartRulesTitle,
                            description = copy.smartRulesSub,
                            modifier = Modifier.veloraContentWidth()
                        )
                    }
                } else {
                    items(rules, key = { it.id }) { rule ->
                        VeloraCard(modifier = Modifier.veloraContentWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rule.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        VeloraPillBadge(
                                            text = "${copy.rulePriorityLabel} #${rule.priority}",
                                            tint = ElectricCyan
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = rule.isEnabled,
                                            onCheckedChange = { enabled ->
                                                viewModel.v2.upsertTransactionRule(rule.copy(isEnabled = enabled))
                                            }
                                        )
                                        IconButton(onClick = { viewModel.v2.deleteTransactionRule(rule.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val matches = viewModel.v2.dryRunRulePreview(rule)
                                        dryRunResults = rule.name to matches
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(copy.ruleDryRunLabel)
                                }
                            }
                        }
                    }
                }
            } else {
                items(logs.take(50), key = { it.id }) { log ->
                    val tint = when (log.status) {
                        RuleExecutionStatus.APPLIED -> EmeraldIncome
                        RuleExecutionStatus.SKIPPED_CONFLICT -> AmberLiability
                        RuleExecutionStatus.PREVIEW -> ElectricCyan
                    }
                    VeloraCard(modifier = Modifier.veloraContentWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(log.ruleNameSnapshot, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                VeloraPillBadge(
                                    text = if (log.status == RuleExecutionStatus.SKIPPED_CONFLICT) copy.ruleConflictSkipped else log.status.name,
                                    tint = tint
                                )
                            }
                            log.conflictNote?.let { note ->
                                Text(note, style = MaterialTheme.typography.bodySmall, color = AmberLiability)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateRuleDialog(
            categories = categories,
            nextPriority = (rules.maxOfOrNull { it.priority } ?: 0) + 10,
            onDismiss = { showCreateDialog = false },
            onSave = { rule ->
                viewModel.v2.upsertTransactionRule(rule)
                showCreateDialog = false
            }
        )
    }

    dryRunResults?.let { (ruleName, matches) ->
        VeloraLuxuryDialog(
            onDismissRequest = { dryRunResults = null },
            title = "${copy.ruleDryRunLabel}: $ruleName",
            subtitle = "${matches.size} ${if (language == AppLanguage.ID) "kecocokan ditemukan" else "matching transactions"}",
            headerIcon = Icons.Default.AutoFixHigh,
            headerTint = ElectricCyan,
            dismissText = strings.back,
            onDismissAction = { dryRunResults = null }
        ) {
            if (matches.isEmpty()) {
                Text(
                    text = if (language == AppLanguage.ID) "Tidak ada transaksi yang cocok." else "No matching transactions found.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    matches.take(15).forEach { match ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(10.dp)
                        ) {
                            Text(match.transaction.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                match.matchedRuleNames.joinToString(", "),
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateRuleDialog(
    categories: List<com.example.data.model.CategoryEntity>,
    nextPriority: Int,
    onDismiss: () -> Unit,
    onSave: (TransactionRuleEntity) -> Unit
) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val copy = remember(language) { v200Copy(language) }

    var name by remember { mutableStateOf("") }
    var keyword by remember { mutableStateOf("") }
    var minAmtRaw by remember { mutableStateOf("") }
    var appendNote by remember { mutableStateOf("") }
    var priorityRaw by remember { mutableStateOf(nextPriority.toString()) }
    var selectedCatId by remember(categories) { mutableStateOf(categories.firstOrNull()?.id) }
    var catExp by remember { mutableStateOf(false) }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = copy.addRuleLabel,
        headerIcon = Icons.Default.AutoFixHigh,
        headerTint = VeloraGoldChampagne,
        confirmText = strings.save,
        confirmEnabled = name.isNotBlank() && keyword.isNotBlank(),
        onConfirm = {
            val condJson = RuleConditions(
                titleContains = keyword.trim(),
                minAmount = minAmtRaw.toLongOrNull()
            ).toJson()
            val actJson = RuleActions(
                assignCategoryId = selectedCatId,
                appendNote = appendNote.trim().ifBlank { null }
            ).toJson()
            onSave(
                TransactionRuleEntity(
                    name = name.trim(),
                    priority = priorityRaw.toIntOrNull() ?: nextPriority,
                    isEnabled = true,
                    conditionsJson = condJson,
                    actionsJson = actJson
                )
            )
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(if (language == AppLanguage.ID) "Nama Aturan" else "Rule Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = keyword,
                onValueChange = { keyword = it },
                label = { Text(copy.ruleConditionKeyword) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = minAmtRaw,
                onValueChange = { minAmtRaw = it.filter(Char::isDigit) },
                label = { Text("${copy.ruleConditionMinAmount} (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            ExposedDropdownMenuBox(expanded = catExp, onExpandedChange = { catExp = it }) {
                val cName = categories.find { it.id == selectedCatId }?.name ?: "-"
                OutlinedTextField(
                    value = cName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(copy.ruleActionCategory) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExp) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = catExp, onDismissRequest = { catExp = false }) {
                    categories.forEach { cat ->
                        DropdownMenuItem(text = { Text(cat.name) }, onClick = { selectedCatId = cat.id; catExp = false })
                    }
                }
            }
            OutlinedTextField(
                value = appendNote,
                onValueChange = { appendNote = it },
                label = { Text(copy.ruleActionAppendNote) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = priorityRaw,
                onValueChange = { priorityRaw = it.filter(Char::isDigit) },
                label = { Text(copy.rulePriorityLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
