package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AccountEntity
import java.util.Locale
import com.example.data.model.BillEntity
import com.example.data.model.RecurringExecutionEntity
import com.example.data.model.RecurringExecutionStatus
import com.example.domain.BillTrackerEngine
import com.example.domain.BillUrgency
import com.example.domain.FinanceCalculator
import com.example.ui.components.AddOrEditBillDialog
import com.example.ui.components.BillPaymentHistoryDialog
import com.example.ui.components.MarkBillPaidDialog
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraFilterPill
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraLuxuryDialog
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraPillScrollRow
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedAccountName
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.v130Copy
import com.example.ui.localization.v200Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraGoldChampagne
import com.example.ui.theme.VeloraHeroAmountStyle
import com.example.ui.theme.VeloraNumericMediumStyle
import com.example.ui.viewmodel.VeloraViewModel
import java.text.SimpleDateFormat
import java.util.Date

private enum class BillFilter {
    ALL, OVERDUE, DUE_SOON, PAUSED, COMPLETED
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillsTrackerScreen(
    viewModel: VeloraViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy = v130Copy(language)
    val copy200 = remember(language) { v200Copy(language) }

    val bills by viewModel.bills.collectAsState()
    val billPayments by viewModel.billPayments.collectAsState()
    val recurringExecutions by viewModel.v2.recurringExecutions.collectAsState()
    val billSummary by viewModel.billSummary.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()

    var selectedFilter by remember { mutableStateOf(BillFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }
    var billPendingEditChoice by remember { mutableStateOf<BillEntity?>(null) }
    var billToEdit by remember { mutableStateOf<BillEntity?>(null) }
    var editNextOnlyMode by remember { mutableStateOf(false) }
    var billToPay by remember { mutableStateOf<BillEntity?>(null) }
    var billForHistory by remember { mutableStateOf<BillEntity?>(null) }

    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val filteredBills = remember(bills, selectedFilter) {
        when (selectedFilter) {
            BillFilter.ALL -> bills
            BillFilter.OVERDUE -> bills.filter { BillTrackerEngine.classifyBill(it) == BillUrgency.OVERDUE }
            BillFilter.DUE_SOON -> bills.filter { BillTrackerEngine.classifyBill(it) == BillUrgency.DUE_SOON }
            BillFilter.PAUSED -> bills.filter { BillTrackerEngine.classifyBill(it) == BillUrgency.PAUSED }
            BillFilter.COMPLETED -> bills.filter { BillTrackerEngine.classifyBill(it) == BillUrgency.COMPLETED }
        }
    }

    fun mask(amount: Long): String = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(amount)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("bills_tracker_screen"),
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
                    title = copy.billsTrackerTitle,
                    subtitle = copy.billsTrackerSub,
                    onBack = onBack,
                    trailing = {
                        IconButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.size(48.dp).testTag("add_bill_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = copy.addBillTitle,
                                tint = VeloraGold
                            )
                        }
                    }
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                item {
                    VeloraCard(borderColor = AmberLiability.copy(alpha = 0.5f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.NotificationsOff, contentDescription = null, tint = AmberLiability)
                            Text(
                                text = copy.notificationDeniedBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text(copy.enableNotificationsBtn, color = VeloraGold)
                            }
                        }
                    }
                }
            }

            item {
                VeloraHeroCard {
                    Text(
                        text = copy.monthlyCommitmentEstimate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = mask(billSummary.totalMonthlyRecurringEstimate),
                        style = VeloraHeroAmountStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VeloraPillBadge(
                            text = "${copy.overdueFilter}: ${billSummary.overdueCount}",
                            tint = if (billSummary.overdueCount > 0) CrimsonExpense else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        VeloraPillBadge(
                            text = "${copy.dueSoonFilter}: ${billSummary.dueSoonCount}",
                            tint = if (billSummary.dueSoonCount > 0) AmberLiability else ElectricCyan
                        )
                        VeloraPillBadge(
                            text = "${copy.activeFilter}: ${billSummary.activeCount}",
                            tint = EmeraldIncome
                        )
                    }
                }
            }

            item {
                VeloraPillScrollRow {
                    VeloraFilterPill(label = strings.all, selected = selectedFilter == BillFilter.ALL, onClick = { selectedFilter = BillFilter.ALL })
                    VeloraFilterPill(label = copy.overdueFilter, selected = selectedFilter == BillFilter.OVERDUE, onClick = { selectedFilter = BillFilter.OVERDUE }, accentColor = CrimsonExpense)
                    VeloraFilterPill(label = copy.dueSoonFilter, selected = selectedFilter == BillFilter.DUE_SOON, onClick = { selectedFilter = BillFilter.DUE_SOON }, accentColor = AmberLiability)
                    VeloraFilterPill(label = copy.pausedFilter, selected = selectedFilter == BillFilter.PAUSED, onClick = { selectedFilter = BillFilter.PAUSED })
                    VeloraFilterPill(label = copy.completedFilter, selected = selectedFilter == BillFilter.COMPLETED, onClick = { selectedFilter = BillFilter.COMPLETED }, accentColor = EmeraldIncome)
                }
            }

            if (filteredBills.isEmpty()) {
                item {
                    VeloraEmptyState(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = copy.noBillsEmptyTitle,
                        description = copy.noBillsEmptyDesc,
                        action = {
                            Button(
                                onClick = { showAddDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = VeloraGold)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(copy.addBillTitle, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    )
                }
            } else {
                items(filteredBills, key = { it.id }) { bill ->
                    val latestExec = recurringExecutions.firstOrNull { it.billId == bill.id }
                    BillItemCard(
                        bill = bill,
                        latestExecution = latestExec,
                        accounts = accounts,
                        hideBalance = hideBalance,
                        onMarkPaid = { billToPay = bill },
                        onPostNow = { viewModel.v2.executeRecurringNow(bill.id) },
                        onSkipCycle = { viewModel.v2.skipRecurringCycle(bill.id) },
                        onEdit = { billPendingEditChoice = bill },
                        onTogglePause = { viewModel.toggleBillPause(bill) },
                        onMarkCompleted = { viewModel.markBillCompleted(bill) },
                        onDelete = { viewModel.deleteBill(bill.id) },
                        onViewHistory = { billForHistory = bill }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    if (showAddDialog) {
        AddOrEditBillDialog(
            accounts = accounts,
            onDismiss = { showAddDialog = false },
            onSave = { name, cat, amt, dueMillis, rec, customDays, accId, remDays, notes ->
                viewModel.createBill(
                    name = name,
                    category = cat,
                    amount = amt,
                    dueDateMillis = dueMillis,
                    recurrence = rec,
                    customIntervalDays = customDays,
                    linkedAccountId = accId,
                    reminderDaysBefore = remDays,
                    notes = notes
                ) { ok, _ ->
                    if (ok) showAddDialog = false
                }
            }
        )
    }

    // Recurring 2.0 Edit Scope Prompt (#3)
    billPendingEditChoice?.let { chosenBill ->
        VeloraLuxuryDialog(
            onDismissRequest = { billPendingEditChoice = null },
            title = copy200.recurringEditChoiceTitle,
            subtitle = copy200.recurringEditHistorySafeNote,
            headerIcon = Icons.Default.Edit,
            headerTint = VeloraGoldChampagne,
            dismissText = strings.cancel,
            onDismissAction = { billPendingEditChoice = null }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        editNextOnlyMode = true
                        billToEdit = chosenBill
                        billPendingEditChoice = null
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("recurring_edit_next_only_btn")
                ) {
                    Text(copy200.recurringEditNextOnly)
                }
                OutlinedButton(
                    onClick = {
                        editNextOnlyMode = false
                        billToEdit = chosenBill
                        billPendingEditChoice = null
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("recurring_edit_future_all_btn")
                ) {
                    Text(copy200.recurringEditFutureAll)
                }
            }
        }
    }

    billToEdit?.let { bill ->
        AddOrEditBillDialog(
            existingBill = bill,
            accounts = accounts,
            onDismiss = { billToEdit = null },
            onSave = { name, cat, amt, dueMillis, rec, customDays, accId, remDays, notes ->
                if (editNextOnlyMode) {
                    viewModel.v2.saveNextOccurrenceOverride(
                        billId = bill.id,
                        overrideTitle = name,
                        overrideAmount = amt,
                        overrideAccountId = accId,
                        overrideToAccountId = bill.toAccountId,
                        overrideCategoryId = bill.categoryId,
                        overrideDueDateMillis = dueMillis
                    )
                    billToEdit = null
                } else {
                    viewModel.v2.saveFutureTemplateEdit(
                        billId = bill.id,
                        newName = name,
                        newAmount = amt,
                        newDueDateMillis = dueMillis,
                        newRecurrence = rec,
                        newCustomDays = customDays,
                        newScheduleType = bill.scheduleType,
                        newCategoryId = bill.categoryId,
                        newAccountId = accId,
                        newToAccountId = bill.toAccountId,
                        newAutoPostEnabled = bill.autoPostEnabled,
                        newReminderDays = remDays,
                        newNotes = notes
                    )
                    billToEdit = null
                }
            }
        )
    }

    billToPay?.let { bill ->
        MarkBillPaidDialog(
            bill = bill,
            accounts = accounts,
            onDismiss = { billToPay = null },
            onConfirm = { paidAmt, accId, recordTx, notes ->
                viewModel.markBillPaid(
                    billId = bill.id,
                    paidAmount = paidAmt,
                    accountId = accId,
                    alsoRecordTransaction = recordTx,
                    notes = notes
                ) { ok, _ ->
                    if (ok) billToPay = null
                }
            }
        )
    }

    billForHistory?.let { bill ->
        val billExecs = recurringExecutions.filter { it.billId == bill.id }
        if (billExecs.isNotEmpty()) {
            RecurringExecutionHistoryDialog(
                bill = bill,
                executions = billExecs,
                onRetry = { viewModel.v2.executeRecurringNow(bill.id) },
                onDismiss = { billForHistory = null }
            )
        } else {
            BillPaymentHistoryDialog(
                bill = bill,
                payments = billPayments.filter { it.billId == bill.id },
                onDismiss = { billForHistory = null }
            )
        }
    }
}

@Composable
private fun RecurringExecutionHistoryDialog(
    bill: BillEntity,
    executions: List<RecurringExecutionEntity>,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val copy200 = remember(language) { v200Copy(language) }
    val fmt = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()) }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = bill.name,
        subtitle = if (language == com.example.data.model.AppLanguage.ID) "Riwayat Eksekusi Jadwal Berulang" else "Recurring Execution History",
        headerIcon = Icons.Default.History,
        headerTint = ElectricCyan,
        dismissText = if (language == com.example.data.model.AppLanguage.ID) "Tutup" else "Close",
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            executions.take(20).forEach { exec ->
                val tint = when (exec.executionStatus) {
                    RecurringExecutionStatus.SUCCESS -> EmeraldIncome
                    RecurringExecutionStatus.FAILED -> CrimsonExpense
                    RecurringExecutionStatus.SKIPPED -> AmberLiability
                    RecurringExecutionStatus.PENDING -> ElectricCyan
                }
                val label = when (exec.executionStatus) {
                    RecurringExecutionStatus.SUCCESS -> copy200.recurringStatusSuccess
                    RecurringExecutionStatus.FAILED -> copy200.recurringStatusFailed
                    RecurringExecutionStatus.SKIPPED -> copy200.recurringStatusSkipped
                    RecurringExecutionStatus.PENDING -> copy200.recurringStatusPending
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        VeloraPillBadge(text = label, tint = tint)
                        Text(fmt.format(Date(exec.attemptedAtMillis)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    exec.failureReason?.let { reason ->
                        Text(reason, style = MaterialTheme.typography.bodySmall, color = CrimsonExpense)
                        OutlinedButton(onClick = onRetry) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(copy200.recurringRetrySafe)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BillItemCard(
    bill: BillEntity,
    latestExecution: RecurringExecutionEntity?,
    accounts: List<AccountEntity>,
    hideBalance: Boolean,
    onMarkPaid: () -> Unit,
    onPostNow: () -> Unit,
    onSkipCycle: () -> Unit,
    onEdit: () -> Unit,
    onTogglePause: () -> Unit,
    onMarkCompleted: () -> Unit,
    onDelete: () -> Unit,
    onViewHistory: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy = v130Copy(language)
    val copy200 = remember(language) { v200Copy(language) }
    val locale = remember(language) { localeFor(language) }
    val dateFormat = remember(language) { SimpleDateFormat("dd MMM yyyy", locale) }

    val urgency = BillTrackerEngine.classifyBill(bill)
    val days = BillTrackerEngine.daysUntilDue(bill.dueDateMillis)
    val urgencyTint = when (urgency) {
        BillUrgency.OVERDUE -> CrimsonExpense
        BillUrgency.DUE_SOON -> AmberLiability
        BillUrgency.UPCOMING -> ElectricCyan
        BillUrgency.PAUSED -> MaterialTheme.colorScheme.onSurfaceVariant
        BillUrgency.COMPLETED -> EmeraldIncome
    }
    val dueBadgeText = when (urgency) {
        BillUrgency.OVERDUE -> copy.dueOverdueLabel((-days).coerceAtLeast(1))
        BillUrgency.DUE_SOON, BillUrgency.UPCOMING -> {
            if (days == 0) copy.dueTodayLabel else copy.dueInDaysLabel(days.coerceAtLeast(1))
        }
        BillUrgency.PAUSED -> bill.status.localizedLabel(language)
        BillUrgency.COMPLETED -> bill.status.localizedLabel(language)
    }
    val accountName = accounts.firstOrNull { it.id == bill.linkedAccountId }
        ?.let { localizedAccountName(it.name, language) }

    VeloraCard(
        borderColor = if (urgency == BillUrgency.OVERDUE) CrimsonExpense.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
        modifier = Modifier.testTag("bill_card_${bill.id}")
    ) {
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
                        text = bill.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = buildString {
                            append(bill.category.localizedLabel(language))
                            append(" • ")
                            append(bill.recurrence.localizedLabel(language))
                            if (!accountName.isNullOrBlank()) {
                                append(" • ")
                                append(accountName)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    VeloraPillBadge(text = dueBadgeText, tint = urgencyTint)
                    latestExecution?.let { exec ->
                        val exTint = when (exec.executionStatus) {
                            RecurringExecutionStatus.SUCCESS -> EmeraldIncome
                            RecurringExecutionStatus.FAILED -> CrimsonExpense
                            RecurringExecutionStatus.SKIPPED -> AmberLiability
                            RecurringExecutionStatus.PENDING -> ElectricCyan
                        }
                        VeloraPillBadge(text = exec.executionStatus.name, tint = exTint)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(bill.amount),
                    style = VeloraNumericMediumStyle.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${copy.billDueDateLabel}: ${dateFormat.format(Date(bill.dueDateMillis))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (urgency != BillUrgency.COMPLETED) {
                    Button(
                        onClick = onMarkPaid,
                        colors = ButtonDefaults.buttonColors(containerColor = VeloraGold),
                        modifier = Modifier.testTag("mark_paid_bill_${bill.id}")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(copy.markPaidBtn, color = MaterialTheme.colorScheme.onPrimary)
                    }
                    if (bill.linkedAccountId != null) {
                        OutlinedButton(onClick = onPostNow) {
                            Text(copy200.recurringConfirmPost)
                        }
                    }
                    OutlinedButton(onClick = onSkipCycle) {
                        Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(copy200.recurringSkipCycle)
                    }
                }
                OutlinedButton(onClick = onViewHistory) {
                    Icon(Icons.Default.History, contentDescription = copy.paymentHistoryTitle, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(copy.paymentHistoryTitle)
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = strings.edit, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onTogglePause, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (urgency == BillUrgency.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = if (urgency == BillUrgency.PAUSED) copy.resumeAction else copy.pauseAction,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (urgency != BillUrgency.COMPLETED) {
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
