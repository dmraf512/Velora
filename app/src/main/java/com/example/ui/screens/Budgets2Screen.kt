package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.BudgetPeriodType
import com.example.domain.BudgetEngine2
import com.example.domain.FinanceCalculator
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraLuxuryDialog
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraSegmentedBar
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localizedCategoryName
import com.example.ui.localization.v200Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGoldChampagne
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericSmallStyle
import com.example.ui.viewmodel.VeloraViewModel

@Composable
fun Budgets2Screen(
    viewModel: VeloraViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val copy = remember(language) { v200Copy(language) }

    val evals by viewModel.v2.budgetEvaluations.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Monthly, 1 = Weekly
    var showCreateDialog by remember { mutableStateOf(false) }

    val activePeriodType = if (selectedTab == 0) BudgetPeriodType.MONTHLY else BudgetPeriodType.WEEKLY
    val filteredEvals = remember(evals, activePeriodType) {
        evals.filter { it.budget.periodType == activePeriodType }
    }
    val totalEffective = filteredEvals.sumOf { it.effectiveLimit }
    val totalSpent = filteredEvals.sumOf { it.spentAmount }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("budgets2_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = copy.smartBudgetTitle)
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
                    title = copy.smartBudgetTitle,
                    subtitle = if (activePeriodType == BudgetPeriodType.MONTHLY) BudgetEngine2.currentMonthKey() else BudgetEngine2.currentWeekKey(),
                    onBack = onBack,
                    modifier = Modifier.veloraContentWidth()
                )
            }

            item {
                VeloraSegmentedBar(
                    options = listOf(copy.budgetPeriodMonthly, copy.budgetPeriodWeekly),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    modifier = Modifier.veloraContentWidth()
                )
            }

            item {
                VeloraHeroCard(
                    accentColor = if (totalSpent > totalEffective && totalEffective > 0) CrimsonExpense else ElectricCyan,
                    modifier = Modifier.veloraContentWidth()
                ) {
                    Text(
                        text = if (activePeriodType == BudgetPeriodType.MONTHLY) copy.budgetPeriodMonthly else copy.budgetPeriodWeekly,
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (hideBalance) "Rp ••••••••" else "${FinanceCalculator.formatRupiah(totalSpent)} / ${FinanceCalculator.formatRupiah(totalEffective)}",
                        style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val ratio = if (totalEffective > 0L) (totalSpent.toFloat() / totalEffective.toFloat()).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(
                        progress = { ratio },
                        color = if (totalSpent > totalEffective) CrimsonExpense else VeloraGoldChampagne,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                    )
                }
            }

            if (filteredEvals.isEmpty()) {
                item {
                    VeloraEmptyState(
                        icon = Icons.Default.PieChart,
                        title = copy.smartBudgetTitle,
                        description = if (language == AppLanguage.ID) {
                            "Belum ada anggaran aktif untuk periode ini. Ketuk + untuk menambah."
                        } else {
                            "No active budgets for this period. Tap + to create one."
                        },
                        modifier = Modifier.veloraContentWidth()
                    )
                }
            } else {
                items(filteredEvals, key = { it.budget.id }) { ev ->
                    val thresholdTint = when {
                        ev.highestTriggeredThreshold >= 100 -> CrimsonExpense
                        ev.highestTriggeredThreshold >= 90 -> CrimsonExpense
                        ev.highestTriggeredThreshold >= 75 -> AmberLiability
                        ev.highestTriggeredThreshold >= 50 -> ElectricCyan
                        else -> EmeraldIncome
                    }
                    VeloraCard(modifier = Modifier.veloraContentWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ev.category?.let { localizedCategoryName(it.name, language == AppLanguage.ID) } ?: "Category",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = ev.accountScopeName ?: copy.budgetScopeAll,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (ev.highestTriggeredThreshold >= 50) {
                                        VeloraPillBadge(
                                            text = if (ev.isOverBudget) copy.budgetExceededTag else "${copy.budgetAlertThresholdPrefix} ${ev.highestTriggeredThreshold}%",
                                            tint = thresholdTint,
                                            icon = Icons.Default.WarningAmber
                                        )
                                    }
                                    IconButton(onClick = { viewModel.v2.deleteBudget2(ev.budget.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            val progress = if (ev.effectiveLimit > 0L) (ev.spentAmount.toFloat() / ev.effectiveLimit.toFloat()).coerceIn(0f, 1f) else 0f
                            LinearProgressIndicator(
                                progress = { progress },
                                color = thresholdTint,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (hideBalance) "•••• / ••••" else "${FinanceCalculator.formatRupiah(ev.spentAmount)} / ${FinanceCalculator.formatRupiah(ev.effectiveLimit)}",
                                    style = VeloraNumericSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${ev.utilizationPercent}%",
                                    style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                                    color = thresholdTint
                                )
                            }

                            if (ev.carryoverAmount > 0L) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(EmeraldIncome.copy(alpha = 0.12f))
                                        .border(1.dp, EmeraldIncome.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${copy.budgetRolloverLabel}: +${FinanceCalculator.formatRupiah(ev.carryoverAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldIncome
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateBudget2Dialog(
            defaultPeriodType = activePeriodType,
            categories = categories,
            accounts = accounts.filter { !it.isDeleted && it.type != AccountType.LIABILITY },
            onDismiss = { showCreateDialog = false },
            onSave = { catId, pType, limit, accScope, rollover, carry ->
                val periodKey = if (pType == BudgetPeriodType.MONTHLY) BudgetEngine2.currentMonthKey() else BudgetEngine2.currentWeekKey()
                viewModel.v2.upsertBudget2(catId, pType, periodKey, limit, accScope, rollover, carry)
                showCreateDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateBudget2Dialog(
    defaultPeriodType: BudgetPeriodType,
    categories: List<com.example.data.model.CategoryEntity>,
    accounts: List<com.example.data.model.AccountEntity>,
    onDismiss: () -> Unit,
    onSave: (Long, BudgetPeriodType, Long, Long, Boolean, Long) -> Unit
) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val copy = remember(language) { v200Copy(language) }

    var periodIdx by remember { mutableIntStateOf(if (defaultPeriodType == BudgetPeriodType.MONTHLY) 0 else 1) }
    var selectedCatId by remember(categories) { mutableStateOf(categories.firstOrNull()?.id ?: 0L) }
    var selectedScopeAccId by remember { mutableStateOf(-1L) }
    var limitRaw by remember { mutableStateOf("") }
    var carryRaw by remember { mutableStateOf("") }
    var rolloverEnabled by remember { mutableStateOf(false) }

    var catExp by remember { mutableStateOf(false) }
    var accExp by remember { mutableStateOf(false) }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = copy.smartBudgetTitle,
        headerIcon = Icons.Default.PieChart,
        headerTint = VeloraGoldChampagne,
        confirmText = strings.save,
        confirmEnabled = selectedCatId > 0L && (limitRaw.toLongOrNull() ?: 0L) > 0L,
        onConfirm = {
            onSave(
                selectedCatId,
                if (periodIdx == 0) BudgetPeriodType.MONTHLY else BudgetPeriodType.WEEKLY,
                limitRaw.toLongOrNull() ?: 0L,
                selectedScopeAccId,
                rolloverEnabled,
                if (rolloverEnabled) (carryRaw.toLongOrNull() ?: 0L) else 0L
            )
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VeloraSegmentedBar(
                options = listOf(copy.budgetPeriodMonthly, copy.budgetPeriodWeekly),
                selectedIndex = periodIdx,
                onSelect = { periodIdx = it }
            )

            ExposedDropdownMenuBox(expanded = catExp, onExpandedChange = { catExp = it }) {
                val catName = categories.find { it.id == selectedCatId }?.let { localizedCategoryName(it.name, language == AppLanguage.ID) } ?: "-"
                OutlinedTextField(
                    value = catName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (language == AppLanguage.ID) "Kategori" else "Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExp) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = catExp, onDismissRequest = { catExp = false }) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(localizedCategoryName(cat.name, language == AppLanguage.ID)) },
                            onClick = { selectedCatId = cat.id; catExp = false }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(expanded = accExp, onExpandedChange = { accExp = it }) {
                val scopeName = if (selectedScopeAccId == -1L) copy.budgetScopeAll else (accounts.find { it.id == selectedScopeAccId }?.name ?: copy.budgetScopeAll)
                OutlinedTextField(
                    value = scopeName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(copy.budgetScopeAccount) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accExp) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = accExp, onDismissRequest = { accExp = false }) {
                    DropdownMenuItem(text = { Text(copy.budgetScopeAll) }, onClick = { selectedScopeAccId = -1L; accExp = false })
                    accounts.forEach { acc ->
                        DropdownMenuItem(text = { Text(acc.name) }, onClick = { selectedScopeAccId = acc.id; accExp = false })
                    }
                }
            }

            OutlinedTextField(
                value = limitRaw,
                onValueChange = { limitRaw = it.filter(Char::isDigit) },
                label = { Text(if (language == AppLanguage.ID) "Batas Anggaran (Rp)" else "Budget Limit (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = rolloverEnabled, onCheckedChange = { rolloverEnabled = it })
                Text(copy.budgetRolloverLabel, style = MaterialTheme.typography.bodySmall)
            }

            if (rolloverEnabled) {
                OutlinedTextField(
                    value = carryRaw,
                    onValueChange = { carryRaw = it.filter(Char::isDigit) },
                    label = { Text(if (language == AppLanguage.ID) "Sisa Carryover (Opsional)" else "Carryover Surplus (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
