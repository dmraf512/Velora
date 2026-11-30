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
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.domain.DebtAndPayoffEngine
import com.example.domain.DebtOverviewItem
import com.example.domain.FinanceCalculator
import com.example.domain.PayoffStrategy
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraLuxuryDialog
import com.example.ui.components.VeloraMetricTile
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraSegmentedBar
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.components.veloraContentWidth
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
import com.example.ui.viewmodel.VeloraViewModel

@Composable
fun DebtPayoffScreen(
    viewModel: VeloraViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val copy = remember(language) { v200Copy(language) }

    val debtSummary by viewModel.v2.debtSummary.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()

    var tabIdx by remember { mutableIntStateOf(0) } // 0 = Tracker, 1 = Payoff Planner
    var strategyIdx by remember { mutableIntStateOf(0) } // 0 = Snowball, 1 = Avalanche
    var extraMonthlyRaw by remember { mutableStateOf("500000") }
    var showAddDebt by remember { mutableStateOf(false) }
    var activePayItem by remember { mutableStateOf<DebtOverviewItem?>(null) }

    val liquidAccounts = remember(accounts) {
        accounts.filter { !it.isDeleted && it.type != AccountType.LIABILITY }
    }

    val extraMonthly = extraMonthlyRaw.toLongOrNull() ?: 0L
    val snowball = remember(debtSummary.items, extraMonthly) {
        DebtAndPayoffEngine.simulatePayoff(PayoffStrategy.SNOWBALL, debtSummary.items, extraMonthly)
    }
    val avalanche = remember(debtSummary.items, extraMonthly) {
        DebtAndPayoffEngine.simulatePayoff(PayoffStrategy.AVALANCHE, debtSummary.items, extraMonthly)
    }
    val chosenComparison = if (strategyIdx == 0) snowball else avalanche

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (tabIdx == 0) {
                FloatingActionButton(
                    onClick = { showAddDebt = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("debt_add_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = copy.addDebtAccount)
                }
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
                    title = if (tabIdx == 0) copy.debtPayLaterTitle else copy.debtPayoffPlannerTitle,
                    subtitle = copy.debtNoDoubleCountNote,
                    onBack = onBack,
                    modifier = Modifier.veloraContentWidth()
                )
            }

            item {
                VeloraSegmentedBar(
                    options = listOf(copy.debtPayLaterTitle, copy.debtPayoffPlannerTitle),
                    selectedIndex = tabIdx,
                    onSelect = { tabIdx = it },
                    modifier = Modifier.veloraContentWidth()
                )
            }

            item {
                VeloraHeroCard(
                    accentColor = if (debtSummary.overdueCount > 0) CrimsonExpense else AmberLiability,
                    modifier = Modifier.veloraContentWidth()
                ) {
                    Text(copy.debtOutstandingPrincipal, style = MaterialTheme.typography.labelMedium, color = AmberLiability)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (hideBalance) "Rp ••••••••" else FinanceCalculator.formatRupiah(debtSummary.totalOutstandingBalance),
                        style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VeloraMetricTile(
                            label = copy.debtOriginalPrincipal,
                            value = if (hideBalance) "••••" else FinanceCalculator.formatCompact(debtSummary.totalOriginalPrincipal),
                            icon = Icons.Default.CreditCard,
                            accentColor = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                        VeloraMetricTile(
                            label = copy.debtInterestFees,
                            value = if (hideBalance) "••••" else FinanceCalculator.formatCompact(debtSummary.totalInterestAndFees),
                            icon = Icons.Default.Payments,
                            accentColor = AmberLiability,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (tabIdx == 0) {
                if (debtSummary.items.isEmpty()) {
                    item {
                        VeloraEmptyState(
                            icon = Icons.Default.CreditCard,
                            title = copy.debtPayLaterTitle,
                            description = copy.addDebtAccount,
                            modifier = Modifier.veloraContentWidth()
                        )
                    }
                } else {
                    items(debtSummary.items, key = { it.profile.id }) { item ->
                        val statusColor = when (item.effectiveStatus) {
                            DebtStatus.OVERDUE -> CrimsonExpense
                            DebtStatus.PAID_OFF -> EmeraldIncome
                            DebtStatus.ACTIVE -> AmberLiability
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
                                            text = item.account?.name ?: item.profile.lenderName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "${item.profile.debtKind.name} • APR ${item.profile.interestRateApr}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    VeloraPillBadge(
                                        text = if (item.effectiveStatus == DebtStatus.OVERDUE) copy.debtOverdueBadge else item.effectiveStatus.name,
                                        tint = statusColor
                                    )
                                }

                                val denom = maxOf(item.profile.originalPrincipal, item.remainingBalance, 1L).toFloat()
                                val repaidFrac = ((denom - item.remainingBalance) / denom).coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { repaidFrac },
                                    color = EmeraldIncome,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                                )

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = "${copy.debtOutstandingPrincipal}: " + if (hideBalance) "••••" else FinanceCalculator.formatRupiah(item.remainingBalance),
                                        style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "${copy.debtRemainingInstallments}: ${item.remainingInstallments}/${item.totalInstallments}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan
                                    )
                                }

                                if (item.profile.id > 0L && item.remainingBalance > 0L && liquidAccounts.isNotEmpty()) {
                                    Button(
                                        onClick = { activePayItem = item },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(copy.debtRecordPayment)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    VeloraCard(modifier = Modifier.veloraContentWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            VeloraSegmentedBar(
                                options = listOf(copy.debtSnowballMethod, copy.debtAvalancheMethod),
                                selectedIndex = strategyIdx,
                                onSelect = { strategyIdx = it }
                            )
                            OutlinedTextField(
                                value = extraMonthlyRaw,
                                onValueChange = { extraMonthlyRaw = it.filter(Char::isDigit) },
                                label = { Text(if (language == AppLanguage.ID) "Ekstra Cicilan Bulanan (Rp)" else "Extra Monthly Payment (Rp)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (language == AppLanguage.ID) "Perkiraan Lunas" else "Debt-Free In", style = MaterialTheme.typography.bodySmall)
                                Text("${chosenComparison.monthsToDebtFree} mo", style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold), color = ElectricCyan)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (language == AppLanguage.ID) "Total Bunga Dibayar" else "Projected Interest", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = if (hideBalance) "••••" else FinanceCalculator.formatRupiah(chosenComparison.totalInterestPaid),
                                    style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                                    color = AmberLiability
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (language == AppLanguage.ID) "Hemat Bunga vs Minimum" else "Interest Saved vs Min", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = if (hideBalance) "••••" else FinanceCalculator.formatRupiah(chosenComparison.interestSavedVsMinimumOnly),
                                    style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldIncome
                                )
                            }
                            if (chosenComparison.orderOfPayoffNames.isNotEmpty()) {
                                Text(
                                    text = (if (language == AppLanguage.ID) "Urutan Prioritas: " else "Priority Order: ") + chosenComparison.orderOfPayoffNames.joinToString(" → "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloraGoldChampagne
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDebt) {
        AddDebtProfileDialog(
            onDismiss = { showAddDebt = false },
            onSave = { name, kind, principal, apr, fees, count, minPay ->
                viewModel.v2.createDebtProfile(
                    lenderName = name,
                    debtKind = kind,
                    originalPrincipal = principal,
                    apr = apr,
                    totalFees = fees,
                    installmentsCount = count,
                    minPayment = minPay,
                    firstDueDateMillis = System.currentTimeMillis() + 30L * 86_400_000L,
                    notes = null
                )
                showAddDebt = false
            }
        )
    }

    activePayItem?.let { item ->
        RecordDebtPaymentDialog(
            item = item,
            liquidAccounts = liquidAccounts,
            onDismiss = { activePayItem = null },
            onConfirm = { accId, principalPaid, interestPaid, feePaid ->
                viewModel.v2.recordDebtPayment(item.profile.id, accId, principalPaid, interestPaid, feePaid, null)
                activePayItem = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDebtProfileDialog(
    onDismiss: () -> Unit,
    onSave: (String, DebtKind, Long, Double, Long, Int, Long) -> Unit
) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val copy = remember(language) { v200Copy(language) }

    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(DebtKind.PAYLATER) }
    var kindExp by remember { mutableStateOf(false) }
    var principalRaw by remember { mutableStateOf("") }
    var aprRaw by remember { mutableStateOf("18.0") }
    var feesRaw by remember { mutableStateOf("0") }
    var countRaw by remember { mutableStateOf("6") }
    var minPayRaw by remember { mutableStateOf("") }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = copy.addDebtAccount,
        headerIcon = Icons.Default.CreditCard,
        headerTint = AmberLiability,
        confirmText = strings.save,
        confirmEnabled = name.isNotBlank() && (principalRaw.toLongOrNull() ?: 0L) > 0L,
        onConfirm = {
            val principal = principalRaw.toLongOrNull() ?: 0L
            val count = (countRaw.toIntOrNull() ?: 1).coerceAtLeast(1)
            val minPay = minPayRaw.toLongOrNull() ?: (principal / count).coerceAtLeast(50_000L)
            onSave(name.trim(), kind, principal, aprRaw.toDoubleOrNull() ?: 0.0, feesRaw.toLongOrNull() ?: 0L, count, minPay)
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (language == AppLanguage.ID) "Nama Pemberi Pinjaman" else "Lender / Card Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            ExposedDropdownMenuBox(expanded = kindExp, onExpandedChange = { kindExp = it }) {
                OutlinedTextField(
                    value = kind.name,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = kindExp) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = kindExp, onDismissRequest = { kindExp = false }) {
                    DebtKind.entries.forEach { dk ->
                        DropdownMenuItem(text = { Text(dk.name) }, onClick = { kind = dk; kindExp = false })
                    }
                }
            }
            OutlinedTextField(value = principalRaw, onValueChange = { principalRaw = it.filter(Char::isDigit) }, label = { Text(copy.debtOriginalPrincipal) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = aprRaw, onValueChange = { aprRaw = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("APR %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = countRaw, onValueChange = { countRaw = it.filter(Char::isDigit) }, label = { Text("Tenor") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = minPayRaw, onValueChange = { minPayRaw = it.filter(Char::isDigit) }, label = { Text(if (language == AppLanguage.ID) "Cicilan Minimum / bln" else "Monthly Min Payment") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordDebtPaymentDialog(
    item: DebtOverviewItem,
    liquidAccounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (Long, Long, Long, Long) -> Unit
) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val copy = remember(language) { v200Copy(language) }

    var accId by remember(liquidAccounts) { mutableStateOf(liquidAccounts.firstOrNull()?.id ?: 0L) }
    var accExp by remember { mutableStateOf(false) }
    var principalRaw by remember { mutableStateOf(item.profile.minimumPayment.coerceAtMost(item.remainingBalance).toString()) }
    var interestRaw by remember { mutableStateOf("0") }
    var feeRaw by remember { mutableStateOf("0") }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = copy.debtRecordPayment,
        subtitle = item.account?.name ?: item.profile.lenderName,
        headerIcon = Icons.Default.Payments,
        headerTint = EmeraldIncome,
        confirmText = strings.save,
        confirmEnabled = accId > 0L && (principalRaw.toLongOrNull() ?: 0L) > 0L,
        onConfirm = {
            onConfirm(accId, principalRaw.toLongOrNull() ?: 0L, interestRaw.toLongOrNull() ?: 0L, feeRaw.toLongOrNull() ?: 0L)
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExposedDropdownMenuBox(expanded = accExp, onExpandedChange = { accExp = it }) {
                OutlinedTextField(
                    value = liquidAccounts.find { it.id == accId }?.name ?: "-",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (language == AppLanguage.ID) "Bayar dari Rekening" else "Pay From Account") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accExp) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = accExp, onDismissRequest = { accExp = false }) {
                    liquidAccounts.forEach { acc ->
                        DropdownMenuItem(text = { Text(acc.name) }, onClick = { accId = acc.id; accExp = false })
                    }
                }
            }
            OutlinedTextField(value = principalRaw, onValueChange = { principalRaw = it.filter(Char::isDigit) }, label = { Text(copy.debtOriginalPrincipal) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = interestRaw, onValueChange = { interestRaw = it.filter(Char::isDigit) }, label = { Text(if (language == AppLanguage.ID) "Bunga" else "Interest") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = feeRaw, onValueChange = { feeRaw = it.filter(Char::isDigit) }, label = { Text(if (language == AppLanguage.ID) "Biaya" else "Fee") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            }
        }
    }
}
