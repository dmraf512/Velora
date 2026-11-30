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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.WhatIfScenarioEntity
import com.example.data.model.WhatIfScenarioType
import com.example.domain.FinanceCalculator
import com.example.domain.LocaleNumberParser
import com.example.domain.WhatIfParameters
import com.example.domain.WhatIfSimulationResult
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraEstimateBadge
import com.example.ui.components.VeloraFilterPill
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraLuxuryDialog
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraPillScrollRow
import com.example.ui.components.VeloraSectionHeader
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.v140Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericSmallStyle
import com.example.ui.theme.VeloraTierLabelStyle
import com.example.ui.viewmodel.VeloraViewModel

@Composable
fun WhatIfSimulatorScreen(
    viewModel: VeloraViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val savedScenarios by viewModel.whatIfScenarios.collectAsState()
    val goals by viewModel.savingsGoals.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val bills by viewModel.bills.collectAsState()
    val billPayments by viewModel.billPayments.collectAsState()
    val allStocks by viewModel.allStocks.collectAsState()
    val allFunds by viewModel.allFunds.collectAsState()
    val buffer by viewModel.cashFlowSafetyBuffer.collectAsState()

    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val isInd = language == AppLanguage.ID
    val copy = remember(language) { v140Copy(language) }

    var selectedType by remember { mutableStateOf(WhatIfScenarioType.PURCHASE) }
    var scenarioName by remember { mutableStateOf(WhatIfScenarioType.PURCHASE.localizedLabel(language)) }
    var primaryAmountText by remember { mutableStateOf("5000000") }
    var monthlyDeltaText by remember { mutableStateOf("500000") }
    var percentText by remember { mutableStateOf("10") }
    var horizonMonthsText by remember { mutableStateOf("6") }
    var selectedGoalId by remember(goals) { mutableStateOf(goals.firstOrNull()?.id) }

    var scenarioASaved by remember { mutableStateOf<WhatIfScenarioEntity?>(null) }
    var scenarioBSaved by remember { mutableStateOf<WhatIfScenarioEntity?>(null) }
    var renameTarget by remember { mutableStateOf<WhatIfScenarioEntity?>(null) }

    val currentParams = remember(
        selectedType,
        primaryAmountText,
        monthlyDeltaText,
        percentText,
        horizonMonthsText,
        selectedGoalId
    ) {
        WhatIfParameters(
            type = selectedType,
            oneTimeAmount = LocaleNumberParser.parseLongAmount(primaryAmountText) ?: 0L,
            monthlyDelta = LocaleNumberParser.parseLongAmount(monthlyDeltaText) ?: 0L,
            percentChange = LocaleNumberParser.parseDoubleAmount(percentText) ?: 0.0,
            horizonMonths = (horizonMonthsText.toIntOrNull() ?: 6).coerceIn(1, 120),
            targetGoalId = selectedGoalId
        )
    }

    val liveDraftResult = remember(
        scenarioName,
        currentParams,
        accounts,
        transactions,
        bills,
        billPayments,
        goals,
        allStocks,
        allFunds,
        buffer,
        isInd
    ) {
        viewModel.simulateWhatIf(
            name = scenarioName.ifBlank { selectedType.localizedLabel(language) },
            params = currentParams
        )
    }

    val scenarioAResult: WhatIfSimulationResult = remember(scenarioASaved, liveDraftResult, accounts, transactions) {
        scenarioASaved?.let { viewModel.simulateSavedWhatIf(it) } ?: liveDraftResult
    }
    val scenarioBResult: WhatIfSimulationResult? = remember(scenarioBSaved, accounts, transactions) {
        scenarioBSaved?.let { viewModel.simulateSavedWhatIf(it) }
    }

    fun mask(amount: Long): String =
        if (hideBalance) "Rp ••••••••" else FinanceCalculator.formatRupiah(amount)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .veloraContentWidth()
                .testTag("what_if_simulator_screen"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                VeloraSubScreenTopBar(
                    title = copy.whatIfTitle,
                    subtitle = copy.whatIfSub,
                    onBack = onBack,
                    trailing = { VeloraEstimateBadge(copy.projectedEstimateBadge) }
                )
            }

            // Interactive Scenario Builder
            item {
                VeloraHeroCard(accentColor = IndigoAccent) {
                    Text(
                        text = copy.whatIfScenarioTypeLabel.uppercase(),
                        style = VeloraTierLabelStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    VeloraPillScrollRow {
                        WhatIfScenarioType.entries.forEach { sType ->
                            VeloraFilterPill(
                                label = sType.localizedLabel(language),
                                selected = selectedType == sType,
                                accentColor = IndigoAccent,
                                onClick = {
                                    selectedType = sType
                                    scenarioName = sType.localizedLabel(language)
                                    if (sType == WhatIfScenarioType.MARKET_SHOCK) {
                                        percentText = "-15"
                                    }
                                },
                                modifier = Modifier.testTag("what_if_type_${sType.name}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = scenarioName,
                        onValueChange = { scenarioName = it },
                        label = { Text(copy.whatIfScenarioNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("what_if_name_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    when (selectedType) {
                        WhatIfScenarioType.PURCHASE,
                        WhatIfScenarioType.DEBT_PAYOFF,
                        WhatIfScenarioType.ALLOCATION_SHIFT -> {
                            OutlinedTextField(
                                value = primaryAmountText,
                                onValueChange = { primaryAmountText = it },
                                label = { Text(copy.whatIfPrimaryAmountLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("what_if_primary_amount_input")
                            )
                        }
                        WhatIfScenarioType.EXPENSE_CUT,
                        WhatIfScenarioType.SAVINGS_BOOST,
                        WhatIfScenarioType.INCOME_SHIFT -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = monthlyDeltaText,
                                    onValueChange = { monthlyDeltaText = it },
                                    label = { Text(copy.whatIfMonthlyDeltaLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("what_if_monthly_delta_input")
                                )
                                OutlinedTextField(
                                    value = horizonMonthsText,
                                    onValueChange = { horizonMonthsText = it.filter(Char::isDigit) },
                                    label = { Text(copy.sandboxHorizonMonthsLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.width(120.dp)
                                )
                            }
                        }
                        WhatIfScenarioType.MARKET_SHOCK -> {
                            OutlinedTextField(
                                value = percentText,
                                onValueChange = { percentText = it },
                                label = { Text(copy.sandboxShockLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("what_if_percent_input")
                            )
                        }
                    }

                    if (goals.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = copy.whatIfGoalSelectLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        VeloraPillScrollRow {
                            goals.forEach { goal ->
                                VeloraFilterPill(
                                    label = goal.title,
                                    selected = selectedGoalId == goal.id,
                                    accentColor = VeloraGold,
                                    onClick = { selectedGoalId = goal.id }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            viewModel.saveWhatIfScenario(
                                name = scenarioName.ifBlank { selectedType.localizedLabel(language) },
                                params = currentParams
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("what_if_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(copy.whatIfSaveScenarioBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Baseline vs Scenario A vs Scenario B Side-by-Side Matrix
            item {
                VeloraCard(
                    borderColor = VeloraGold.copy(alpha = 0.42f),
                    modifier = Modifier.testTag("what_if_comparison_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CompareArrows,
                                    contentDescription = null,
                                    tint = VeloraGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = copy.whatIfCompareTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Header Row
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "",
                                modifier = Modifier.weight(1.1f)
                            )
                            Text(
                                text = copy.whatIfBaselineCol,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = scenarioASaved?.name ?: copy.whatIfScenarioACol,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (scenarioBResult != null) {
                                Text(
                                    text = scenarioBSaved?.name ?: copy.whatIfScenarioBCol,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = IndigoAccent,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        ComparisonMetricRow(
                            label = copy.whatIfMetricNetWorthEnd,
                            baseVal = mask(scenarioAResult.baseline.netWorth),
                            aVal = mask(scenarioAResult.simulated.netWorth),
                            bVal = scenarioBResult?.let { mask(it.simulated.netWorth) }
                        )
                        ComparisonMetricRow(
                            label = copy.whatIfMetricLiquidCash,
                            baseVal = mask(scenarioAResult.baseline.liquidBalance),
                            aVal = mask(scenarioAResult.simulated.liquidBalance),
                            bVal = scenarioBResult?.let { mask(it.simulated.liquidBalance) }
                        )
                        ComparisonMetricRow(
                            label = copy.whatIfMetricMonthlySurplus,
                            baseVal = mask(scenarioAResult.baseline.monthlySurplus),
                            aVal = mask(scenarioAResult.simulated.monthlySurplus),
                            bVal = scenarioBResult?.let { mask(it.simulated.monthlySurplus) }
                        )
                        ComparisonMetricRow(
                            label = copy.whatIfMetricDebtRemaining,
                            baseVal = mask(scenarioAResult.baseline.totalLiabilities),
                            aVal = mask(scenarioAResult.simulated.totalLiabilities),
                            bVal = scenarioBResult?.let { mask(it.simulated.totalLiabilities) }
                        )
                        ComparisonMetricRow(
                            label = copy.whatIfMetricGoalEta,
                            baseVal = scenarioAResult.baseline.estimatedMonthsToTargetGoal?.let { "$it bln" } ?: "--",
                            aVal = scenarioAResult.simulated.estimatedMonthsToTargetGoal?.let { "$it bln" } ?: "--",
                            bVal = scenarioBResult?.let { it.simulated.estimatedMonthsToTargetGoal?.let { m -> "$m bln" } ?: "--" }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        scenarioAResult.summaryPoints.forEach { pt ->
                            Text(
                                text = "• $pt",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (scenarioAResult.isAffordabilitySafe) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    AmberLiability
                                }
                            )
                        }
                    }
                }
            }

            // Saved Scenarios List
            item {
                VeloraSectionHeader(
                    eyebrow = if (isInd) "PERPUSTAKAAN SKENARIO" else "SCENARIO LIBRARY",
                    title = copy.whatIfSavedScenariosTitle
                )
            }

            if (savedScenarios.isEmpty()) {
                item {
                    VeloraEmptyState(
                        icon = Icons.Default.Tune,
                        title = copy.whatIfNoSavedScenarios,
                        description = copy.whatIfSub
                    )
                }
            } else {
                items(savedScenarios, key = { it.id }) { entity ->
                    val sim = viewModel.simulateSavedWhatIf(entity)
                    val isA = scenarioASaved?.id == entity.id
                    val isB = scenarioBSaved?.id == entity.id

                    VeloraCard(
                        borderColor = when {
                            isA -> ElectricCyan
                            isB -> IndigoAccent
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                        },
                        modifier = Modifier.testTag("what_if_saved_card_${entity.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entity.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = entity.scenarioType.localizedLabel(language),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { renameTarget = entity },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (scenarioASaved?.id == entity.id) scenarioASaved = null
                                            if (scenarioBSaved?.id == entity.id) scenarioBSaved = null
                                            viewModel.deleteWhatIfScenario(entity.id)
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = strings.delete,
                                            tint = CrimsonExpense
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VeloraPillBadge(
                                    text = "${if (sim.netWorthDelta >= 0) "+" else ""}${mask(sim.netWorthDelta)}",
                                    tint = if (sim.netWorthDelta >= 0) EmeraldIncome else AmberLiability
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            scenarioASaved = if (isA) null else entity
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(
                                            text = if (isA) "A ✓" else copy.whatIfAssignA,
                                            color = if (isA) ElectricCyan else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scenarioBSaved = if (isB) null else entity
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(
                                            text = if (isB) "B ✓" else copy.whatIfAssignB,
                                            color = if (isB) IndigoAccent else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    renameTarget?.let { target ->
        var newTitle by remember(target.id) { mutableStateOf(target.name) }
        VeloraLuxuryDialog(
            onDismissRequest = { renameTarget = null },
            title = if (isInd) "Ubah Nama Skenario" else "Rename Scenario",
            headerIcon = Icons.Default.Edit,
            confirmText = strings.save,
            onConfirm = {
                if (newTitle.isNotBlank()) {
                    viewModel.renameWhatIfScenario(target.id, newTitle.trim())
                    renameTarget = null
                }
            },
            dismissText = strings.cancel
        ) {
            OutlinedTextField(
                value = newTitle,
                onValueChange = { newTitle = it },
                label = { Text(copy.whatIfScenarioNameLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ComparisonMetricRow(
    label: String,
    baseVal: String,
    aVal: String,
    bVal: String?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1.1f)
        )
        Text(
            text = baseVal,
            style = VeloraNumericSmallStyle,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = aVal,
            style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
            color = ElectricCyan,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (bVal != null) {
            Text(
                text = bVal,
                style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                color = IndigoAccent,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
