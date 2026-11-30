package com.example.ui.components

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundType
import com.example.data.remote.MutualFundDirectoryEntry
import com.example.domain.FinanceCalculator
import com.example.domain.LocaleNumberParser
import com.example.domain.MutualFundSwitchEngine
import com.example.domain.SwitchReversalEligibility
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.v146Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericSmallStyle
import com.example.ui.theme.VeloraTierLabelStyle
import com.example.ui.viewmodel.PendingSwitchPairUi
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

data class DestinationSwitchCandidate(
    val key: String,
    val name: String,
    val manager: String,
    val fundType: MutualFundType,
    val existingHolding: MutualFundHoldingEntity? = null,
    val directoryEntry: MutualFundDirectoryEntry? = null,
    val suggestedNav: Double? = null,
    val valuationDateMillis: Long = 0L,
    val productCodeOrId: String? = null
)

@Composable
fun PendingSwitchesSection(
    pendingSwitches: List<PendingSwitchPairUi>,
    onConfirmSettlement: (PendingSwitchPairUi) -> Unit,
    onCancelPending: (PendingSwitchPairUi) -> Unit
) {
    if (pendingSwitches.isEmpty()) return
    val language = LocalAppLanguage.current
    val copy146 = v146Copy(language)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = copy146.pendingSwitchesHeader,
            style = VeloraTierLabelStyle,
            color = AmberLiability
        )
        pendingSwitches.forEach { pair ->
            PendingSwitchCard(
                pair = pair,
                onConfirmSettlement = { onConfirmSettlement(pair) },
                onCancelPending = { onCancelPending(pair) }
            )
        }
    }
}

@Composable
fun PendingSwitchCard(
    pair: PendingSwitchPairUi,
    onConfirmSettlement: () -> Unit,
    onCancelPending: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy146 = v146Copy(language)
    val dateFmt = remember(language) { SimpleDateFormat("dd MMM yyyy", localeFor(language)) }

    val outLeg = pair.switchOutLeg
    val inLeg = pair.switchInLeg

    VeloraCard(
        cornerRadius = 16.dp,
        borderColor = AmberLiability.copy(alpha = 0.6f),
        containerColor = AmberLiability.copy(alpha = 0.08f),
        modifier = Modifier.testTag("pending_switch_card_${pair.switchGroupUuid}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = copy146.switchActionButton,
                        tint = AmberLiability,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = dateFmt.format(Date(outLeg.dateMillis)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                VeloraPillBadge(text = copy146.statusPendingBadge, tint = AmberLiability)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = outLeg.tickerOrName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = inLeg.tickerOrName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = ElectricCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "${LocaleNumberParser.formatUnits(outLeg.unitsOrLots)} ${strings.unitSuffix} " +
                    "(${FinanceCalculator.formatRupiah(outLeg.grossAmount)}) → " +
                    "~${LocaleNumberParser.formatUnits(inLeg.unitsOrLots)} ${strings.unitSuffix}",
                style = VeloraNumericSmallStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onConfirmSettlement,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldIncome),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pending_switch_confirm_${pair.switchGroupUuid}")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(copy146.confirmSettlementBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onCancelPending,
                    modifier = Modifier.testTag("pending_switch_cancel_${pair.switchGroupUuid}")
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = CrimsonExpense)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(copy146.cancelSwitchBtn, color = CrimsonExpense, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun MutualFundSwitchingSheet(
    sourceFund: MutualFundHoldingEntity,
    availableUnits: Double,
    reservedPendingUnits: Double,
    allFunds: List<MutualFundHoldingEntity>,
    directoryEntries: List<MutualFundDirectoryEntry>,
    isFetchingDirectory: Boolean,
    onFetchDirectory: () -> Unit,
    onDismiss: () -> Unit,
    onSubmitPendingSwitch: (
        destFundName: String,
        destFundManager: String,
        destFundType: MutualFundType,
        unitsToSwitch: Double,
        estimatedSourceNav: Double,
        estimatedDestNav: Double,
        estimatedFee: Long,
        sourceValDateMillis: Long,
        destValDateMillis: Long,
        notes: String?,
        destDirectoryEntry: MutualFundDirectoryEntry?,
        onComplete: (Boolean, String?) -> Unit
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy146 = v146Copy(language)
    var showSummaryStep by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    BackHandler(enabled = !isSubmitting) {
        if (showSummaryStep) {
            showSummaryStep = false
        } else {
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        if (directoryEntries.isEmpty() && !isFetchingDirectory) {
            onFetchDirectory()
        }
    }

    var sameManagerOnly by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCandidate by remember { mutableStateOf<DestinationSwitchCandidate?>(null) }

    var inputByUnits by remember { mutableStateOf(true) }
    var unitsStr by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var estSourceNavStr by remember {
        mutableStateOf(if (sourceFund.currentNav > 0.0) sourceFund.currentNav.toString() else "")
    }
    var estDestNavStr by remember { mutableStateOf("") }
    var feeStr by remember { mutableStateOf("0") }
    var notesStr by remember { mutableStateOf("") }

    val mergedCandidates = remember(allFunds, directoryEntries, sourceFund) {
        val list = mutableListOf<DestinationSwitchCandidate>()
        val seenNames = mutableSetOf<String>()

        for (holding in allFunds) {
            if (holding.id == sourceFund.id || holding.fundName.equals(sourceFund.fundName, ignoreCase = true)) continue
            val norm = holding.fundName.trim().lowercase(Locale.ROOT)
            if (seenNames.add(norm)) {
                val matchingDir = directoryEntries.firstOrNull {
                    it.name.equals(holding.fundName, ignoreCase = true) ||
                        (!holding.isinCode.isNullOrBlank() && it.isinCode.equals(holding.isinCode, ignoreCase = true))
                }
                list.add(
                    DestinationSwitchCandidate(
                        key = "holding_${holding.id}",
                        name = holding.fundName,
                        manager = holding.fundManager,
                        fundType = holding.fundType,
                        existingHolding = holding,
                        directoryEntry = matchingDir,
                        suggestedNav = holding.currentNav.takeIf { it > 0.0 } ?: matchingDir?.latestNav?.takeIf { it > 0.0 },
                        valuationDateMillis = holding.valuationDateMillis.takeIf { it > 0L }
                            ?: matchingDir?.valuationDateMillis ?: 0L,
                        productCodeOrId = holding.productCode?.takeIf { it.isNotBlank() }
                            ?: holding.isinCode ?: holding.externalProviderId
                    )
                )
            }
        }

        for (dir in directoryEntries) {
            val cleanName = dir.name.trim()
            val norm = cleanName.lowercase(Locale.ROOT)
            if (cleanName.isBlank() || cleanName.equals(sourceFund.fundName, ignoreCase = true)) continue
            if (seenNames.add(norm)) {
                list.add(
                    DestinationSwitchCandidate(
                        key = "dir_${dir.resolvedExternalId() ?: norm}",
                        name = cleanName,
                        manager = dir.manager.ifBlank { "-" },
                        fundType = dir.fundType ?: MutualFundType.MONEY_MARKET,
                        existingHolding = null,
                        directoryEntry = dir,
                        suggestedNav = dir.latestNav?.takeIf { it > 0.0 },
                        valuationDateMillis = dir.valuationDateMillis,
                        productCodeOrId = dir.primaryCodeForDisplay().takeIf { it.isNotBlank() }
                    )
                )
            }
        }
        list
    }

    val filteredCandidates = remember(mergedCandidates, sameManagerOnly, searchQuery, sourceFund.fundManager) {
        val srcMgr = sourceFund.fundManager.trim().lowercase(Locale.ROOT)
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        mergedCandidates.filter { cand ->
            val mgrOk = if (!sameManagerOnly || srcMgr.isBlank()) {
                true
            } else {
                val cm = cand.manager.trim().lowercase(Locale.ROOT)
                cm == srcMgr || cm.contains(srcMgr) || srcMgr.contains(cm)
            }
            val queryOk = q.isEmpty() ||
                cand.name.lowercase(Locale.ROOT).contains(q) ||
                cand.manager.lowercase(Locale.ROOT).contains(q) ||
                (cand.productCodeOrId?.lowercase(Locale.ROOT)?.contains(q) == true)
            mgrOk && queryOk
        }.take(25)
    }

    val parsedSrcNav = LocaleNumberParser.parseDoubleAmount(estSourceNavStr) ?: 0.0
    val parsedDestNav = LocaleNumberParser.parseDoubleAmount(estDestNavStr) ?: 0.0
    val parsedFee = feeStr.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val computedUnits = remember(inputByUnits, unitsStr, amountStr, parsedSrcNav, availableUnits) {
        if (inputByUnits) {
            LocaleNumberParser.parseDoubleAmount(unitsStr) ?: 0.0
        } else {
            val nom = LocaleNumberParser.parseDoubleAmount(amountStr) ?: 0.0
            if (nom > 0.0 && parsedSrcNav > 0.0) minOf(availableUnits, nom / parsedSrcNav) else 0.0
        }
    }

    val livePreview = remember(sourceFund, availableUnits, computedUnits, parsedSrcNav, parsedDestNav, parsedFee) {
        if (computedUnits > 0.0 &&
            computedUnits <= availableUnits + 0.0001 &&
            parsedSrcNav > 0.0 &&
            parsedDestNav > 0.0 &&
            parsedFee >= 0L
        ) {
            runCatching {
                MutualFundSwitchEngine.calculateSwitchPreview(
                    sourceFund = sourceFund,
                    availableUnits = availableUnits,
                    unitsToSwitch = computedUnits,
                    estimatedSourceNav = parsedSrcNav,
                    estimatedDestNav = parsedDestNav,
                    estimatedFee = parsedFee
                )
            }.getOrNull()
        } else null
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (showSummaryStep && !isSubmitting) {
                                showSummaryStep = false
                            } else if (!isSubmitting) {
                                onDismiss()
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showSummaryStep) copy146.summaryStepTitle else copy146.switchSheetTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = ElectricCyan
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("switch_sheet_footer")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.navigationBars
                                .union(WindowInsets.ime)
                                .union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                        )
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!showSummaryStep) {
                            OutlinedButton(
                                onClick = onDismiss,
                                enabled = !isSubmitting,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("switch_cancel_button")
                            ) {
                                Text(strings.cancel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = {
                                    when {
                                        selectedCandidate == null -> validationError = copy146.destinationStepTitle
                                        parsedSrcNav <= 0.0 -> validationError = strings.invalidNavPositiveError
                                        parsedDestNav <= 0.0 -> validationError = copy146.navMissingWarning
                                        computedUnits <= 0.0 -> validationError = strings.unitsSellPositiveError
                                        computedUnits > availableUnits + 0.0001 -> validationError = copy146.exceedsAvailableError
                                        livePreview == null -> validationError = copy146.feeExceedsRedemptionError
                                        parsedFee > livePreview.estimatedGrossRedemption -> validationError = copy146.feeExceedsRedemptionError
                                        else -> {
                                            validationError = null
                                            showSummaryStep = true
                                        }
                                    }
                                },
                                enabled = selectedCandidate != null && !isSubmitting,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan),
                                modifier = Modifier
                                    .weight(1.6f)
                                    .heightIn(min = 48.dp)
                                    .testTag("switch_review_summary_button")
                            ) {
                                Text(
                                    text = copy146.summaryStepTitle,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { showSummaryStep = false },
                                enabled = !isSubmitting,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("switch_back_step_button")
                            ) {
                                Text(strings.back, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = {
                                    val dest = selectedCandidate ?: return@Button
                                    val prev = livePreview ?: return@Button
                                    isSubmitting = true
                                    validationError = null
                                    onSubmitPendingSwitch(
                                        dest.name,
                                        dest.manager,
                                        dest.fundType,
                                        prev.sourceUnitsToRedeem,
                                        prev.estimatedSourceNav,
                                        prev.estimatedDestinationNav,
                                        prev.estimatedFee,
                                        sourceFund.valuationDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                                        dest.valuationDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                                        notesStr.trim().ifBlank { null },
                                        dest.directoryEntry
                                    ) { ok, err ->
                                        isSubmitting = false
                                        if (ok) onDismiss() else validationError = err
                                    }
                                },
                                enabled = !isSubmitting && selectedCandidate != null && livePreview != null,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldIncome),
                                modifier = Modifier
                                    .weight(1.6f)
                                    .heightIn(min = 48.dp)
                                    .testTag("switch_submit_pending_button")
                            ) {
                                Text(
                                    text = if (isSubmitting) strings.saving else copy146.confirmSubmitPendingBtn,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 20.dp)
                .testTag("switch_sheet_list"),
            contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
                    // Source holding anchor card
                    item {
                        VeloraCard(
                            borderColor = VeloraGold.copy(alpha = 0.45f),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = copy146.switchSourceLabel.uppercase(Locale.ROOT),
                                    style = VeloraTierLabelStyle,
                                    color = VeloraGold
                                )
                                Text(
                                    text = sourceFund.fundName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${sourceFund.fundManager} • ${sourceFund.fundType.localizedLabel(language)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(copy146.availableUnitsLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "${LocaleNumberParser.formatUnits(availableUnits)} ${strings.unitSuffix}",
                                            style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                                            color = EmeraldIncome
                                        )
                                    }
                                    if (reservedPendingUnits > 0.0001) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(copy146.reservedUnitsLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = "${LocaleNumberParser.formatUnits(reservedPendingUnits)} ${strings.unitSuffix}",
                                                style = VeloraNumericSmallStyle,
                                                color = AmberLiability
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!showSummaryStep) {
                        // STEP 1: DESTINATION SELECTION
                        item {
                            Text(
                                text = copy146.destinationStepTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan
                            )
                        }

                        item {
                            VeloraPillScrollRow {
                                VeloraFilterPill(
                                    label = copy146.filterSameManager,
                                    selected = sameManagerOnly,
                                    onClick = { sameManagerOnly = true },
                                    accentColor = ElectricCyan,
                                    modifier = Modifier.testTag("switch_filter_same_manager")
                                )
                                VeloraFilterPill(
                                    label = copy146.filterAllDirectory,
                                    selected = !sameManagerOnly,
                                    onClick = { sameManagerOnly = false },
                                    accentColor = ElectricCyan,
                                    modifier = Modifier.testTag("switch_filter_all_directory")
                                )
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                placeholder = { Text(copy146.searchDestinationHint) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("switch_dest_search_input"),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                            )
                        }

                        if (filteredCandidates.isEmpty()) {
                            item {
                                VeloraCard {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (sameManagerOnly) copy146.sameManagerEmptyHint else copy146.directoryEmptyHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (sameManagerOnly) {
                                            OutlinedButton(onClick = { sameManagerOnly = false }) {
                                                Text(copy146.filterAllDirectory, color = ElectricCyan)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    filteredCandidates.forEachIndexed { idx, candidate ->
                                        val isSelected = selectedCandidate?.key == candidate.key
                                        VeloraCard(
                                            cornerRadius = 12.dp,
                                            borderColor = if (isSelected) ElectricCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                            containerColor = if (isSelected) ElectricCyan.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.testTag("switch_dest_candidate_$idx"),
                                            onClick = {
                                                selectedCandidate = candidate
                                                validationError = null
                                                estDestNavStr = candidate.suggestedNav?.toString() ?: ""
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Text(
                                                        text = candidate.name,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = listOfNotNull(
                                                            candidate.manager,
                                                            candidate.fundType.localizedLabel(language),
                                                            candidate.productCodeOrId
                                                        ).joinToString(" • "),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        if (candidate.existingHolding != null && candidate.existingHolding.totalUnits > 0.0001) {
                                                            VeloraPillBadge(text = copy146.inPortfolioBadge, tint = VeloraGold)
                                                        }
                                                        VeloraPillBadge(
                                                            text = if (candidate.suggestedNav != null) {
                                                                LocaleNumberParser.formatDecimalRupiah(candidate.suggestedNav)
                                                            } else {
                                                                copy146.navManualRequiredBadge
                                                            },
                                                            tint = if (candidate.suggestedNav != null) EmeraldIncome else AmberLiability
                                                        )
                                                    }
                                                }
                                                if (isSelected) {
                                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ElectricCyan)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 2: AMOUNT / UNITS & ESTIMATED NAVs
                        selectedCandidate?.let { dest ->
                            item {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            }

                            item {
                                VeloraPillScrollRow {
                                    VeloraFilterPill(
                                        label = copy146.modeUnitsLabel,
                                        selected = inputByUnits,
                                        onClick = { inputByUnits = true; validationError = null },
                                        accentColor = ElectricCyan,
                                        modifier = Modifier.testTag("switch_mode_units")
                                    )
                                    VeloraFilterPill(
                                        label = copy146.modeAmountLabel,
                                        selected = !inputByUnits,
                                        onClick = { inputByUnits = false; validationError = null },
                                        accentColor = ElectricCyan,
                                        modifier = Modifier.testTag("switch_mode_amount")
                                    )
                                }
                            }

                            item {
                                VeloraPillScrollRow {
                                    listOf(25, 50, 75, 100).forEach { pct ->
                                        VeloraFilterPill(
                                            label = "$pct%",
                                            selected = false,
                                            onClick = {
                                                val fraction = pct / 100.0
                                                val u = if (pct == 100) availableUnits else availableUnits * fraction
                                                if (inputByUnits) {
                                                    unitsStr = String.format(Locale.US, "%.4f", u)
                                                } else if (parsedSrcNav > 0.0) {
                                                    amountStr = (u * parsedSrcNav).roundToLong().toString()
                                                } else {
                                                    inputByUnits = true
                                                    unitsStr = String.format(Locale.US, "%.4f", u)
                                                }
                                                validationError = null
                                            },
                                            accentColor = VeloraGold,
                                            modifier = Modifier.testTag("switch_pct_$pct")
                                        )
                                    }
                                }
                            }

                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (inputByUnits) {
                                        OutlinedTextField(
                                            value = unitsStr,
                                            onValueChange = { unitsStr = it; validationError = null },
                                            label = { Text(copy146.unitsToSwitchLabel) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.fillMaxWidth().testTag("switch_units_input"),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                                        )
                                    } else {
                                        OutlinedTextField(
                                            value = amountStr,
                                            onValueChange = { amountStr = it; validationError = null },
                                            label = { Text(copy146.nominalToSwitchLabel) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.fillMaxWidth().testTag("switch_amount_input"),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                                        )
                                    }

                                    OutlinedTextField(
                                        value = estSourceNavStr,
                                        onValueChange = { estSourceNavStr = it; validationError = null },
                                        label = { Text(copy146.estimatedSourceNavLabel) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.fillMaxWidth().testTag("switch_source_nav_input"),
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                                    )

                                    if (dest.suggestedNav == null) {
                                        Text(
                                            text = copy146.navMissingWarning,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberLiability
                                        )
                                    }
                                    OutlinedTextField(
                                        value = estDestNavStr,
                                        onValueChange = { estDestNavStr = it; validationError = null },
                                        label = { Text(copy146.estimatedDestNavLabel) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.fillMaxWidth().testTag("switch_dest_nav_input"),
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                                    )

                                    OutlinedTextField(
                                        value = feeStr,
                                        onValueChange = { feeStr = it.filter { ch -> ch.isDigit() }; validationError = null },
                                        label = { Text(copy146.switchingFeeLabel) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth().testTag("switch_fee_input"),
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                                    )

                                    OutlinedTextField(
                                        value = notesStr,
                                        onValueChange = { notesStr = it },
                                        label = { Text(strings.notesOptional) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            if (livePreview != null) {
                                item {
                                    SwitchPreviewSummaryCard(
                                        preview = livePreview,
                                        destName = dest.name,
                                        unitSuffix = strings.unitSuffix
                                    )
                                }
                            }
                        }
                    } else if (selectedCandidate != null && livePreview != null) {
                        // STEP 2: COMPLETE CONFIRMATION SUMMARY
                        val dest = selectedCandidate!!
                        item {
                            VeloraCard(borderColor = ElectricCyan.copy(alpha = 0.5f)) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${sourceFund.fundName} → ${dest.name}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ElectricCyan
                                    )
                                    Text(
                                        text = "${dest.manager} • ${dest.fundType.localizedLabel(language)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                    SummaryKVRow(
                                        label = copy146.unitsToSwitchLabel,
                                        value = "${LocaleNumberParser.formatUnits(livePreview.sourceUnitsToRedeem)} ${strings.unitSuffix}"
                                    )
                                    SummaryKVRow(
                                        label = copy146.estRedemptionValueLabel,
                                        value = FinanceCalculator.formatRupiah(livePreview.estimatedGrossRedemption)
                                    )
                                    SummaryKVRow(
                                        label = copy146.switchingFeeLabel,
                                        value = FinanceCalculator.formatRupiah(livePreview.estimatedFee)
                                    )
                                    SummaryKVRow(
                                        label = copy146.estNetSwitchedLabel,
                                        value = FinanceCalculator.formatRupiah(livePreview.estimatedNetProceeds)
                                    )
                                    SummaryKVRow(
                                        label = copy146.estAcquiredUnitsLabel,
                                        value = "~${LocaleNumberParser.formatUnits(livePreview.estimatedDestinationUnits)} ${strings.unitSuffix}",
                                        valueColor = ElectricCyan
                                    )
                                    SummaryKVRow(
                                        label = copy146.estRealizedPnlLabel,
                                        value = "${if (livePreview.estimatedSourceRealizedPnl >= 0) "+" else ""}${FinanceCalculator.formatRupiah(livePreview.estimatedSourceRealizedPnl)}",
                                        valueColor = if (livePreview.estimatedSourceRealizedPnl >= 0) EmeraldIncome else CrimsonExpense
                                    )
                                }
                            }
                        }

                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AmberLiability.copy(alpha = 0.12f))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = copy146.estimateDisclaimer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberLiability
                                )
                            }
                        }
                    }

                    if (validationError != null) {
                        item {
                            Text(
                                text = validationError!!,
                                color = CrimsonExpense,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
    }
}

@Composable
private fun SwitchPreviewSummaryCard(
    preview: com.example.domain.MutualFundSwitchPreview,
    destName: String,
    unitSuffix: String
) {
    val language = LocalAppLanguage.current
    val copy146 = v146Copy(language)

    VeloraCard(
        borderColor = ElectricCyan.copy(alpha = 0.45f),
        containerColor = ElectricCyan.copy(alpha = 0.08f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = copy146.estimatePreviewTitle,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = ElectricCyan
                )
                if (preview.isFullSwitch) {
                    VeloraPillBadge(text = copy146.fullSwitchBadge, tint = VeloraGold)
                }
            }
            SummaryKVRow(
                label = copy146.estRedemptionValueLabel,
                value = FinanceCalculator.formatRupiah(preview.estimatedGrossRedemption)
            )
            SummaryKVRow(
                label = copy146.estNetSwitchedLabel,
                value = FinanceCalculator.formatRupiah(preview.estimatedNetProceeds)
            )
            SummaryKVRow(
                label = "${copy146.estAcquiredUnitsLabel} ($destName)",
                value = "~${LocaleNumberParser.formatUnits(preview.estimatedDestinationUnits)} $unitSuffix",
                valueColor = ElectricCyan
            )
            SummaryKVRow(
                label = copy146.estRealizedPnlLabel,
                value = "${if (preview.estimatedSourceRealizedPnl >= 0) "+" else ""}${FinanceCalculator.formatRupiah(preview.estimatedSourceRealizedPnl)}",
                valueColor = if (preview.estimatedSourceRealizedPnl >= 0) EmeraldIncome else CrimsonExpense
            )
            Text(
                text = copy146.estimateDisclaimer,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ConfirmSwitchSettlementDialog(
    pair: PendingSwitchPairUi,
    sourceFund: MutualFundHoldingEntity?,
    destFund: MutualFundHoldingEntity?,
    onDismiss: () -> Unit,
    onConfirm: (
        confirmedSourceNav: Double,
        confirmedFee: Long,
        confirmedDestNav: Double,
        confirmedDestUnitsOverride: Double?,
        settlementMillis: Long,
        sourceValDateMillis: Long,
        destValDateMillis: Long,
        notes: String?,
        onComplete: (Boolean, String?) -> Unit
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy146 = v146Copy(language)
    val context = LocalContext.current
    val dateFmt = remember(language) { SimpleDateFormat("dd MMM yyyy", localeFor(language)) }

    val initialSrcNav = sourceFund?.currentNav?.takeIf { it > 0.0 }
        ?: pair.switchOutLeg.effectivePricePerUnit()
    val initialDstNav = destFund?.currentNav?.takeIf { it > 0.0 }
        ?: pair.switchInLeg.effectivePricePerUnit()

    var srcNavStr by remember { mutableStateOf(initialSrcNav.toString()) }
    var dstNavStr by remember { mutableStateOf(initialDstNav.toString()) }
    var feeStr by remember { mutableStateOf(pair.switchOutLeg.feeAmount.toString()) }
    var unitsOverrideStr by remember { mutableStateOf("") }
    var settlementDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var srcValDateMillis by remember {
        mutableLongStateOf(sourceFund?.valuationDateMillis?.takeIf { it > 0L } ?: System.currentTimeMillis())
    }
    var dstValDateMillis by remember {
        mutableLongStateOf(destFund?.valuationDateMillis?.takeIf { it > 0L } ?: System.currentTimeMillis())
    }
    var notesStr by remember { mutableStateOf(pair.switchOutLeg.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val parsedSrcNav = LocaleNumberParser.parseDoubleAmount(srcNavStr) ?: 0.0
    val parsedDstNav = LocaleNumberParser.parseDoubleAmount(dstNavStr) ?: 0.0
    val parsedFee = feeStr.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val parsedUnitsOverride = unitsOverrideStr.trim().takeIf { it.isNotEmpty() }?.let {
        LocaleNumberParser.parseDoubleAmount(it)
    }
    val finalGross = (pair.switchOutLeg.unitsOrLots * parsedSrcNav).roundToLong()
    val finalNet = maxOf(0L, finalGross - parsedFee)
    val finalDestUnits = parsedUnitsOverride ?: if (parsedDstNav > 0.0) finalNet.toDouble() / parsedDstNav else 0.0

    fun pickDate(current: Long, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = current }
        DatePickerDialog(
            context,
            { _, y, m, d ->
                val picked = Calendar.getInstance().apply { set(y, m, d, 12, 0, 0) }
                onPicked(picked.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    VeloraLuxuryDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = copy146.confirmSettlementTitle,
        subtitle = "${pair.switchOutLeg.tickerOrName} → ${pair.switchInLeg.tickerOrName}",
        headerIcon = Icons.Default.CheckCircle,
        headerTint = EmeraldIncome,
        confirmText = if (isSubmitting) strings.saving else copy146.confirmSettleActionBtn,
        confirmEnabled = !isSubmitting,
        confirmTag = "settle_confirm_button",
        onConfirm = {
            when {
                parsedSrcNav <= 0.0 || parsedDstNav <= 0.0 -> errorMsg = strings.invalidNavPositiveError
                parsedFee > finalGross -> errorMsg = copy146.feeExceedsRedemptionError
                unitsOverrideStr.isNotBlank() && (parsedUnitsOverride == null || parsedUnitsOverride <= 0.0) ->
                    errorMsg = strings.unitsPositiveError
                else -> {
                    isSubmitting = true
                    errorMsg = null
                    onConfirm(
                        parsedSrcNav,
                        parsedFee,
                        parsedDstNav,
                        parsedUnitsOverride,
                        settlementDateMillis,
                        srcValDateMillis,
                        dstValDateMillis,
                        notesStr.trim().ifBlank { null }
                    ) { ok, err ->
                        isSubmitting = false
                        if (ok) onDismiss() else errorMsg = err
                    }
                }
            }
        },
        dismissText = strings.cancel,
        onDismissAction = { if (!isSubmitting) onDismiss() }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = srcNavStr,
                onValueChange = { srcNavStr = it; errorMsg = null },
                label = { Text(copy146.confirmedSourceNavLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag("settle_source_nav_input")
            )
            OutlinedTextField(
                value = dstNavStr,
                onValueChange = { dstNavStr = it; errorMsg = null },
                label = { Text(copy146.confirmedDestNavLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag("settle_dest_nav_input")
            )
            OutlinedTextField(
                value = feeStr,
                onValueChange = { feeStr = it.filter { ch -> ch.isDigit() }; errorMsg = null },
                label = { Text(copy146.confirmedFeeLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().testTag("settle_fee_input")
            )
            OutlinedTextField(
                value = unitsOverrideStr,
                onValueChange = { unitsOverrideStr = it; errorMsg = null },
                label = { Text(copy146.confirmedDestUnitsOverrideLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag("settle_dest_units_override_input")
            )

            OutlinedButton(
                onClick = { pickDate(srcValDateMillis) { srcValDateMillis = it } },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricCyan)
                Spacer(modifier = Modifier.width(6.dp))
                Text("${copy146.sourceValuationDateBtn}: ${dateFmt.format(Date(srcValDateMillis))}")
            }
            OutlinedButton(
                onClick = { pickDate(dstValDateMillis) { dstValDateMillis = it } },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricCyan)
                Spacer(modifier = Modifier.width(6.dp))
                Text("${copy146.destValuationDateBtn}: ${dateFmt.format(Date(dstValDateMillis))}")
            }
            OutlinedButton(
                onClick = { pickDate(settlementDateMillis) { settlementDateMillis = it } },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmeraldIncome)
                Spacer(modifier = Modifier.width(6.dp))
                Text("${copy146.settlementDateBtn}: ${dateFmt.format(Date(settlementDateMillis))}")
            }

            if (parsedSrcNav > 0.0 && parsedDstNav > 0.0) {
                VeloraCard(cornerRadius = 12.dp, containerColor = EmeraldIncome.copy(alpha = 0.08f)) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = copy146.estimatedVsConfirmedTitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldIncome
                        )
                        SummaryKVRow(
                            label = copy146.estRedemptionValueLabel,
                            value = "${FinanceCalculator.formatRupiah(pair.switchOutLeg.grossAmount)} → ${FinanceCalculator.formatRupiah(finalGross)}"
                        )
                        SummaryKVRow(
                            label = copy146.estAcquiredUnitsLabel,
                            value = "${LocaleNumberParser.formatUnits(pair.switchInLeg.estimatedUnitsOrLots ?: pair.switchInLeg.unitsOrLots)} → ${LocaleNumberParser.formatUnits(finalDestUnits)} ${strings.unitSuffix}"
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notesStr,
                onValueChange = { notesStr = it },
                label = { Text(strings.notesOptional) },
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = CrimsonExpense, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun CancelPendingSwitchDialog(
    pair: PendingSwitchPairUi,
    onDismiss: () -> Unit,
    onConfirmCancel: (onComplete: (Boolean, String?) -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy146 = v146Copy(language)
    var isSubmitting by remember { mutableStateOf(false) }

    VeloraLuxuryDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = copy146.cancelPendingTitle,
        subtitle = "${pair.switchOutLeg.tickerOrName} → ${pair.switchInLeg.tickerOrName}",
        headerIcon = Icons.Default.Close,
        headerTint = CrimsonExpense,
        confirmText = if (isSubmitting) strings.saving else copy146.cancelPendingConfirmBtn,
        confirmDestructive = true,
        confirmEnabled = !isSubmitting,
        confirmTag = "cancel_pending_confirm_button",
        onConfirm = {
            isSubmitting = true
            onConfirmCancel { ok, _ ->
                isSubmitting = false
                if (ok) onDismiss()
            }
        },
        dismissText = strings.back,
        onDismissAction = { if (!isSubmitting) onDismiss() }
    ) {
        Text(
            text = copy146.cancelPendingMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun SwitchReversalDialog(
    switchGroupUuid: String,
    sourceOrDestLabel: String,
    onCheckEligibility: (String, (SwitchReversalEligibility) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onConfirmReverse: (onComplete: (Boolean, String?) -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy146 = v146Copy(language)
    val isIndonesian = language == AppLanguage.ID

    var eligibility by remember(switchGroupUuid) { mutableStateOf<SwitchReversalEligibility?>(null) }
    var isReversing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(switchGroupUuid) {
        onCheckEligibility(switchGroupUuid) { result ->
            eligibility = result
        }
    }

    val isAllowed = eligibility is SwitchReversalEligibility.Allowed

    VeloraLuxuryDialog(
        onDismissRequest = { if (!isReversing) onDismiss() },
        title = copy146.reverseSwitchTitle,
        subtitle = sourceOrDestLabel,
        headerIcon = Icons.Default.History,
        headerTint = if (eligibility is SwitchReversalEligibility.Blocked) CrimsonExpense else AmberLiability,
        confirmText = if (isReversing) strings.saving else copy146.reverseSwitchConfirmBtn,
        confirmEnabled = isAllowed && !isReversing,
        confirmDestructive = true,
        confirmTag = "switch_reversal_confirm_button",
        onConfirm = {
            if (isAllowed) {
                isReversing = true
                errorMsg = null
                onConfirmReverse { ok, err ->
                    isReversing = false
                    if (ok) onDismiss() else errorMsg = err
                }
            }
        },
        dismissText = strings.close,
        onDismissAction = { if (!isReversing) onDismiss() }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (val current = eligibility) {
                null -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ElectricCyan)
                        Text(copy146.checkingDependenciesMsg, style = MaterialTheme.typography.bodySmall)
                    }
                }
                is SwitchReversalEligibility.Blocked -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CrimsonExpense.copy(alpha = 0.12f))
                            .border(1.dp, CrimsonExpense.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                            .testTag("switch_reversal_blocked_banner"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = CrimsonExpense, modifier = Modifier.size(18.dp))
                            Text(
                                text = copy146.reverseSwitchBlockedTitle,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = CrimsonExpense
                            )
                        }
                        Text(
                            text = if (isIndonesian) current.messageId else current.messageEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                is SwitchReversalEligibility.Allowed -> {
                    Text(
                        text = copy146.reverseSwitchAllowedDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    VeloraCard(cornerRadius = 12.dp, containerColor = AmberLiability.copy(alpha = 0.08f)) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SummaryKVRow(
                                label = current.switchOutLeg.tickerOrName,
                                value = "-${LocaleNumberParser.formatUnits(current.switchOutLeg.unitsOrLots)} ${strings.unitSuffix}"
                            )
                            SummaryKVRow(
                                label = current.switchInLeg.tickerOrName,
                                value = "+${LocaleNumberParser.formatUnits(current.switchInLeg.unitsOrLots)} ${strings.unitSuffix}"
                            )
                        }
                    }
                }
            }
            if (errorMsg != null) {
                Text(errorMsg!!, color = CrimsonExpense, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun SummaryKVRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
            color = valueColor
        )
    }
}
