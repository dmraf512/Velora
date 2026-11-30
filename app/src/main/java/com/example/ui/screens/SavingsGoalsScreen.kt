package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.model.GoalStatus
import com.example.data.model.SavingsGoalEntity
import com.example.domain.FinanceCalculator
import com.example.domain.GoalProjection
import com.example.ui.components.AddOrEditGoalDialog
import com.example.ui.components.GoalContributeDialog
import com.example.ui.components.GoalContributionHistoryDialog
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.components.veloraContentWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.model.AppLanguage
import com.example.ui.components.VeloraLuxuryDialog
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.v130Copy
import com.example.ui.localization.v200Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraHeroAmountStyle
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericSmallStyle
import com.example.ui.viewmodel.VeloraViewModel
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun SavingsGoalsScreen(
    viewModel: VeloraViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val language = LocalAppLanguage.current
    val copy = v130Copy(language)

    val projections by viewModel.goalProjections.collectAsState()
    val totalReserve by viewModel.totalVirtualGoalReserve.collectAsState()
    val contributions by viewModel.goalContributions.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var goalToEdit by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var goalToContribute by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var goalToWithdraw by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var goalForHistory by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    fun mask(amount: Long): String = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(amount)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("savings_goals_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .veloraContentWidth()
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                VeloraSubScreenTopBar(
                    title = copy.savingsGoalsTitle,
                    subtitle = copy.savingsGoalsSub,
                    onBack = onBack,
                    trailing = {
                        IconButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.size(48.dp).testTag("add_goal_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = copy.addGoalTitle,
                                tint = VeloraGold
                            )
                        }
                    }
                )
            }

            item {
                VeloraHeroCard {
                    Text(
                        text = copy.totalVirtualAllocated,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = mask(totalReserve),
                        style = VeloraHeroAmountStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = copy.virtualAllocatedNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (projections.isEmpty()) {
                item {
                    VeloraEmptyState(
                        icon = Icons.Default.Flag,
                        title = copy.noGoalsEmptyTitle,
                        description = copy.noGoalsEmptyDesc,
                        action = {
                            Button(
                                onClick = { showAddDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = VeloraGold)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(copy.addGoalTitle, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    )
                }
            } else {
                items(projections, key = { it.goal.id }) { projection ->
                    GoalProjectionCard(
                        projection = projection,
                        hideBalance = hideBalance,
                        onContribute = { goalToContribute = projection.goal },
                        onWithdraw = { goalToWithdraw = projection.goal },
                        onHistory = { goalForHistory = projection.goal },
                        onEdit = { goalToEdit = projection.goal },
                        onTogglePause = { viewModel.toggleGoalPause(projection.goal) },
                        onMarkCompleted = { viewModel.markGoalCompleted(projection.goal) },
                        onDelete = { viewModel.deleteSavingsGoal(projection.goal.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    if (showAddDialog) {
        AddOrEditGoalDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, cat, target, initSaved, targetDate, plannedAmt, cadence, notes ->
                viewModel.createSavingsGoal(
                    title = title,
                    category = cat,
                    targetAmount = target,
                    initialSavedAmount = initSaved,
                    targetDateMillis = targetDate,
                    plannedContributionAmount = plannedAmt,
                    plannedCadence = cadence,
                    notes = notes
                ) { ok, _ ->
                    if (ok) showAddDialog = false
                }
            }
        )
    }

    goalToEdit?.let { goal ->
        AddOrEditGoalDialog(
            existingGoal = goal,
            onDismiss = { goalToEdit = null },
            onSave = { title, cat, target, _, targetDate, plannedAmt, cadence, notes ->
                viewModel.updateSavingsGoal(
                    goal.copy(
                        title = title,
                        category = cat,
                        targetAmount = target,
                        targetDateMillis = targetDate,
                        plannedContributionAmount = plannedAmt,
                        plannedCadence = cadence,
                        notes = notes
                    )
                ) { ok, _ ->
                    if (ok) goalToEdit = null
                }
            }
        )
    }

    goalToContribute?.let { goal ->
        GoalContributeDialog(
            goal = goal,
            accounts = accounts,
            onDismiss = { goalToContribute = null },
            onConfirm = { amount, realTransfer, fromId, toId, notes ->
                viewModel.addGoalContribution(
                    goalId = goal.id,
                    amount = amount,
                    createRealTransfer = realTransfer,
                    fromAccountId = fromId,
                    toAccountId = toId,
                    notes = notes
                ) { ok, _ ->
                    if (ok) goalToContribute = null
                }
            }
        )
    }

    goalToWithdraw?.let { goal ->
        var amtRaw by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        val amt = amtRaw.toLongOrNull() ?: 0L
        val copy200 = v200Copy(language)
        VeloraLuxuryDialog(
            onDismissRequest = { goalToWithdraw = null },
            title = "${copy200.withdrawGoalAction}: ${goal.title}",
            headerIcon = Icons.Default.Flag,
            headerTint = AmberLiability,
            confirmText = copy200.withdrawGoalAction,
            confirmEnabled = amt in 1L..goal.currentSavedAmount,
            onConfirm = {
                viewModel.v2.withdrawFromGoal(goal.id, amt, note.ifBlank { null })
                goalToWithdraw = null
            },
            dismissText = if (language == AppLanguage.ID) "Batal" else "Cancel",
            onDismissAction = { goalToWithdraw = null }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${if (language == AppLanguage.ID) "Saldo tersedia" else "Available reserve"}: ${mask(goal.currentSavedAmount)}",
                    style = VeloraNumericSmallStyle,
                    color = VeloraGold
                )
                androidx.compose.material3.OutlinedTextField(
                    value = amtRaw,
                    onValueChange = { amtRaw = it.filter(Char::isDigit) },
                    label = { Text(if (language == AppLanguage.ID) "Nominal Penarikan" else "Withdrawal Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (language == AppLanguage.ID) "Catatan (Opsional)" else "Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    goalForHistory?.let { goal ->
        GoalContributionHistoryDialog(
            goal = goal,
            contributions = contributions.filter { it.goalId == goal.id },
            onDismiss = { goalForHistory = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalProjectionCard(
    projection: GoalProjection,
    hideBalance: Boolean,
    onContribute: () -> Unit,
    onWithdraw: () -> Unit = {},
    onHistory: () -> Unit,
    onEdit: () -> Unit,
    onTogglePause: () -> Unit,
    onMarkCompleted: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy = v130Copy(language)
    val locale = remember(language) { localeFor(language) }
    val monthFormat = remember(language) { SimpleDateFormat("MMM yyyy", locale) }

    val goal = projection.goal
    val statusTint = when (goal.status) {
        GoalStatus.ACTIVE -> ElectricCyan
        GoalStatus.PAUSED -> MaterialTheme.colorScheme.onSurfaceVariant
        GoalStatus.COMPLETED -> EmeraldIncome
    }

    fun mask(amount: Long): String = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(amount)

    VeloraCard(modifier = Modifier.testTag("goal_card_${goal.id}")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = goal.category.localizedLabel(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                VeloraPillBadge(
                    text = "${projection.progressPercent}% • ${goal.status.localizedLabel(language)}",
                    tint = statusTint
                )
            }

            LinearProgressIndicator(
                progress = { projection.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (goal.status == GoalStatus.COMPLETED) EmeraldIncome else VeloraGold,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = mask(goal.currentSavedAmount),
                    style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "/ ${mask(goal.targetAmount)}",
                    style = VeloraNumericSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val etaText = if (projection.estimatedCompletionMillis != null) {
                    "${copy.estimatedCompletionPrefix}: ${monthFormat.format(Date(projection.estimatedCompletionMillis))}"
                } else {
                    copy.paceNotEstablished
                }
                Text(
                    text = etaText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (projection.estimatedCompletionMillis != null) EmeraldIncome else MaterialTheme.colorScheme.onSurfaceVariant
                )

                projection.requiredMonthlyContribution?.let { req ->
                    Text(
                        text = "${copy.requiredPerMonthPrefix}: ${mask(req)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (goal.status != GoalStatus.COMPLETED) {
                    Button(
                        onClick = onContribute,
                        colors = ButtonDefaults.buttonColors(containerColor = VeloraGold),
                        modifier = Modifier.testTag("contribute_goal_${goal.id}")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(copy.addContributionBtn, color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                if (goal.currentSavedAmount > 0L) {
                    OutlinedButton(onClick = onWithdraw) {
                        Text(v200Copy(language).withdrawGoalAction, color = AmberLiability)
                    }
                }
                OutlinedButton(onClick = onHistory) {
                    Icon(Icons.Default.History, contentDescription = copy.contributionHistoryTitle, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(copy.contributionHistoryTitle)
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = strings.edit, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onTogglePause, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (goal.status == GoalStatus.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = if (goal.status == GoalStatus.PAUSED) copy.resumeAction else copy.pauseAction,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (goal.status != GoalStatus.COMPLETED) {
                    IconButton(onClick = onMarkCompleted, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.CheckCircle, contentDescription = copy.markCompletedAction, tint = EmeraldIncome)
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
