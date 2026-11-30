package com.example.ui.components

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.model.AppLanguage
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AssetType
import com.example.data.model.InvestmentAction
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundType
import com.example.data.model.StockHoldingEntity
import com.example.data.remote.MutualFundDirectoryEntry
import com.example.data.remote.MutualFundMatcher
import com.example.data.remote.MutualFundNavParser
import com.example.data.remote.PlatformIdentifierCodec
import com.example.data.remote.ProviderAttemptDecision
import com.example.data.remote.ProviderAttemptDiagnostic
import com.example.domain.FinanceCalculator
import com.example.domain.InvestmentAccountingEngine
import com.example.domain.LocaleNumberParser
import com.example.domain.SwitchSettlementStatuses
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedAccountName
import com.example.ui.localization.localizedAttemptDecision
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.localizedSyncStatus
import com.example.ui.localization.v140Copy
import com.example.ui.localization.v145Copy
import com.example.ui.localization.veloraSyncDiagnosticsCopy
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

@Composable
fun StockDetailDialog(
    stock: StockHoldingEntity,
    ledgerEntries: List<InvestmentTransactionEntity>,
    accounts: List<AccountEntity>,
    hideBalance: Boolean,
    onDismiss: () -> Unit,
    onUpdatePrice: (Long) -> Unit,
    onBuyMore: () -> Unit,
    onSell: () -> Unit,
    onRecordDividend: (dividendPerShare: Double, eligibleShares: Long, totalOverride: Long?, dateMillis: Long, destAccId: Long, notes: String?, onComplete: (Boolean, String?) -> Unit) -> Unit,
    onEditLedger: (InvestmentTransactionEntity, (Boolean, String?) -> Unit) -> Unit,
    onDeleteLedger: (Long, (Boolean, String?) -> Unit) -> Unit,
    onUploadLogo: (Uri, (Boolean, String?) -> Unit) -> Unit = { _, cb -> cb(false, null) },
    onRemoveLogo: ((Boolean, String?) -> Unit) -> Unit = { cb -> cb(false, null) }
) {
    val strings = LocalAppStrings.current
    BackHandler { onDismiss() }

    var showPriceDialog by remember { mutableStateOf(false) }
    var showDividendDialog by remember { mutableStateOf(false) }
    var showLogoManager by remember { mutableStateOf(false) }
    var isLogoProcessing by remember { mutableStateOf(false) }
    var logoError by remember { mutableStateOf<String?>(null) }
    var ledgerToEdit by remember { mutableStateOf<InvestmentTransactionEntity?>(null) }
    var ledgerToDelete by remember { mutableStateOf<InvestmentTransactionEntity?>(null) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isLogoProcessing = true
            logoError = null
            onUploadLogo(uri) { ok, err ->
                isLogoProcessing = false
                if (ok) {
                    showLogoManager = false
                } else {
                    logoError = err ?: strings.investmentLogoSaveError
                }
            }
        }
    }

    val (unrealizedPl, unrealizedPct) = InvestmentAccountingEngine.calculateStockUnrealizedPL(stock)
    val marketVal = stock.totalLots.toLong() * 100L * stock.currentMarketPrice
    val totalReturn = unrealizedPl + stock.realizedPnlTotal + stock.totalDividendsReceived
    val returnPct = if (stock.totalCostBasis > 0L) (totalReturn.toDouble() / stock.totalCostBasis.toDouble()) * 100.0 else 0.0

    fun mask(v: Long): String = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(v)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = MaterialTheme.colorScheme.onSurface)
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = strings.investmentLogoManageTitle(stock.ticker)
                                ) {
                                    logoError = null
                                    showLogoManager = true
                                }
                                .testTag("stock_detail_logo_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            InvestmentAssetBadge(
                                logoFileName = stock.logoFileName,
                                fallbackText = stock.ticker.take(2),
                                fallbackIcon = null,
                                accentColor = VeloraGold,
                                contentDescription = strings.investmentLogoDesc(stock.ticker),
                                size = 40.dp,
                                imageTestTag = "stock_detail_logo_image"
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(VeloraGold)
                                    .border(1.dp, MaterialTheme.colorScheme.background, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoCamera,
                                    contentDescription = strings.investmentLogoManageTitle(stock.ticker),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stock.ticker,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = VeloraGold
                                )
                                VeloraPillBadge(
                                    text = stock.exchange.ifBlank { "IDX" },
                                    tint = VeloraGold
                                )
                            }
                            Text(
                                text = stock.companyName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    OutlinedButton(onClick = { showPriceDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = VeloraGold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.priceButtonLabel, color = VeloraGold)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        VeloraHeroCard(accentColor = VeloraGold) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    DetailMetric(strings.marketValueLabel, mask(marketVal), VeloraGold)
                                    DetailMetric(strings.cashCapitalLabel, mask(stock.totalCostBasis), MaterialTheme.colorScheme.onSurface, Alignment.End)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    DetailMetric(strings.ownershipLabel, "${stock.totalLots} Lot (${strings.sharesCount(stock.totalLots * 100)})")
                                    DetailMetric(strings.avgBuyShort, FinanceCalculator.formatRupiah(stock.avgPricePerShare), align = Alignment.End)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    DetailMetric(
                                        strings.unrealizedPl,
                                        "${if (unrealizedPl >= 0) "+" else ""}${mask(unrealizedPl)} (${String.format(Locale.US, "%.2f", unrealizedPct)}%)",
                                        if (unrealizedPl >= 0) EmeraldIncome else CrimsonExpense
                                    )
                                    DetailMetric(
                                        strings.dividendsReceived,
                                        mask(stock.totalDividendsReceived),
                                        EmeraldIncome,
                                        Alignment.End
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    DetailMetric(
                                        strings.realizedPl,
                                        "${if (stock.realizedPnlTotal >= 0) "+" else ""}${mask(stock.realizedPnlTotal)}",
                                        if (stock.realizedPnlTotal >= 0) EmeraldIncome else CrimsonExpense
                                    )
                                    DetailMetric(
                                        strings.totalReturn,
                                        "${if (totalReturn >= 0) "+" else ""}${mask(totalReturn)} (${String.format(Locale.US, "%.2f", returnPct)}%)",
                                        if (totalReturn >= 0) EmeraldIncome else CrimsonExpense,
                                        Alignment.End
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onBuyMore,
                                colors = ButtonDefaults.buttonColors(containerColor = VeloraGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.buyShort, color = MaterialTheme.colorScheme.onPrimary)
                            }
                            Button(
                                onClick = onSell,
                                enabled = stock.totalLots > 0,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.TrendingDown, contentDescription = null, modifier = Modifier.size(16.dp), tint = CrimsonExpense)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.sellShort, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Button(
                                onClick = { showDividendDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldIncome),
                                modifier = Modifier.weight(1.3f).testTag("stock_record_dividend_button")
                            ) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.recordDividend, maxLines = 1)
                            }
                        }
                    }

                    item {
                        Text(
                            text = strings.stockHistoryTitle(stock.ticker),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (ledgerEntries.isEmpty()) {
                        item {
                            Text(
                                text = strings.emptyStockHistory,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(ledgerEntries, key = { it.id }) { entry ->
                            EditableLedgerEntryCard(
                                item = entry,
                                hideBalance = hideBalance,
                                onEdit = { ledgerToEdit = entry },
                                onDelete = { ledgerToDelete = entry }
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }

    if (showPriceDialog) {
        var priceStr by remember { mutableStateOf(stock.currentMarketPrice.toString()) }
        VeloraLuxuryDialog(
            onDismissRequest = { showPriceDialog = false },
            title = strings.updatePriceTitle(stock.ticker),
            headerIcon = Icons.Default.Edit,
            confirmText = strings.save,
            onConfirm = {
                val p = priceStr.toLongOrNull() ?: stock.currentMarketPrice
                if (p > 0L) {
                    onUpdatePrice(p)
                    showPriceDialog = false
                }
            },
            dismissText = strings.cancel,
            onDismissAction = { showPriceDialog = false }
        ) {
            OutlinedTextField(
                value = priceStr,
                onValueChange = { priceStr = it.filter { ch -> ch.isDigit() } },
                label = { Text(strings.latestPricePerShareLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
            )
        }
    }

    if (showDividendDialog) {
        StockDividendDialog(
            stock = stock,
            accounts = accounts,
            onDismiss = { showDividendDialog = false },
            onConfirm = { dps, eligibleShares, totalOverride, dateMillis, destAccId, notes, onComplete ->
                onRecordDividend(dps, eligibleShares, totalOverride, dateMillis, destAccId, notes) { ok, err ->
                    onComplete(ok, err)
                    if (ok) showDividendDialog = false
                }
            }
        )
    }

    ledgerToEdit?.let { entry ->
        EditInvestmentTransactionDialog(
            entry = entry,
            onDismiss = { ledgerToEdit = null },
            onConfirm = { updated, onComplete ->
                onEditLedger(updated) { ok, err ->
                    onComplete(ok, err)
                    if (ok) ledgerToEdit = null
                }
            }
        )
    }

    ledgerToDelete?.let { entry ->
        DeleteLedgerConfirmDialog(
            entry = entry,
            onDismiss = { ledgerToDelete = null },
            onConfirm = {
                onDeleteLedger(entry.id) { ok, _ ->
                    if (ok) ledgerToDelete = null
                }
            }
        )
    }

    if (showLogoManager) {
        ManageAssetLogoDialog(
            assetTitle = stock.ticker,
            currentLogoFileName = stock.logoFileName,
            accentColor = VeloraGold,
            fallbackText = stock.ticker.take(2),
            fallbackIcon = null,
            isProcessing = isLogoProcessing,
            errorMessage = logoError,
            onDismiss = { showLogoManager = false },
            onChooseFromGallery = {
                logoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemoveLogo = {
                isLogoProcessing = true
                logoError = null
                onRemoveLogo { ok, err ->
                    isLogoProcessing = false
                    if (ok) {
                        showLogoManager = false
                    } else {
                        logoError = err ?: strings.investmentLogoRemoveError
                    }
                }
            }
        )
    }
}

@Composable
fun MutualFundDetailDialog(
    fund: MutualFundHoldingEntity,
    ledgerEntries: List<InvestmentTransactionEntity>,
    hideBalance: Boolean,
    onDismiss: () -> Unit,
    onUpdateNav: (Double) -> Unit,
    onBuyMore: () -> Unit,
    onSell: () -> Unit,
    onRecordDistribution: (amount: Double, nav: Double, dateMillis: Long, notes: String?, onComplete: (Boolean, String?) -> Unit) -> Unit,
    onEditLedger: (InvestmentTransactionEntity, (Boolean, String?) -> Unit) -> Unit,
    onDeleteLedger: (Long, (Boolean, String?) -> Unit) -> Unit,
    onUploadLogo: (Uri, (Boolean, String?) -> Unit) -> Unit = { _, cb -> cb(false, null) },
    onRemoveLogo: ((Boolean, String?) -> Unit) -> Unit = { cb -> cb(false, null) },
    directoryEntries: List<MutualFundDirectoryEntry> = emptyList(),
    isFetchingDirectory: Boolean = false,
    onFetchDirectory: () -> Unit = {},
    onSaveIdentifiers: (productCode: String?, isinCode: String?, providerId: String?, onComplete: (Boolean) -> Unit) -> Unit = { _, _, _, cb -> cb(true) },
    onConfirmFundMatch: ((MutualFundDirectoryEntry, (Boolean) -> Unit) -> Unit)? = null,
    isSyncing: Boolean = false,
    onSyncFund: (() -> Unit)? = null,
    reservedPendingUnits: Double = 0.0,
    pendingSwitchesForFund: List<PendingSwitchPairUi> = emptyList(),
    onSwitch: () -> Unit = {},
    onConfirmPendingSwitch: ((PendingSwitchPairUi) -> Unit)? = null,
    onCancelPendingSwitch: ((PendingSwitchPairUi) -> Unit)? = null,
    onReverseSettledSwitch: ((switchGroupUuid: String, label: String) -> Unit)? = null,
    syncAttempts: List<ProviderAttemptDiagnostic> = emptyList()
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy140 = v140Copy(language)
    val copy145 = v145Copy(language)
    val copy146 = v146Copy(language)
    val diagCopy = veloraSyncDiagnosticsCopy(language)
    val dateFmt = remember(language) { SimpleDateFormat("dd MMM yyyy", localeFor(language)) }
    val dateTimeFmt = remember(language) { SimpleDateFormat("dd MMM HH:mm", localeFor(language)) }
    BackHandler { onDismiss() }

    val availableUnits = (fund.totalUnits - reservedPendingUnits).coerceAtLeast(0.0)

    var showNavDialog by remember { mutableStateOf(false) }
    var showDividendDialog by remember { mutableStateOf(false) }
    var showLogoManager by remember { mutableStateOf(false) }
    var showMappingDialog by remember { mutableStateOf(false) }
    var showSyncDiagnostics by remember { mutableStateOf(false) }
    var isLogoProcessing by remember { mutableStateOf(false) }
    var logoError by remember { mutableStateOf<String?>(null) }
    var ledgerToEdit by remember { mutableStateOf<InvestmentTransactionEntity?>(null) }
    var ledgerToDelete by remember { mutableStateOf<InvestmentTransactionEntity?>(null) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isLogoProcessing = true
            logoError = null
            onUploadLogo(uri) { ok, err ->
                isLogoProcessing = false
                if (ok) {
                    showLogoManager = false
                } else {
                    logoError = err ?: strings.investmentLogoSaveError
                }
            }
        }
    }

    val (unrealizedPl, unrealizedPct) = InvestmentAccountingEngine.calculateFundUnrealizedPL(fund)
    val marketVal = (fund.totalUnits * fund.currentNav).roundToLong()
    val totalReturn = unrealizedPl + fund.realizedPnlTotal
    val returnPct = if (fund.totalCostBasis > 0L) (totalReturn.toDouble() / fund.totalCostBasis.toDouble()) * 100.0 else 0.0
    val distributionEntries = ledgerEntries.filter { it.actionType == InvestmentAction.DIVIDEND_REINVESTMENT }
    val isPollutedCode = MutualFundMatcher.isPollutedProductCode(fund)
    val hasIdentifiers = MutualFundMatcher.hasValidIdentifiers(fund)
    val cleanCode = if (isPollutedCode) null else fund.productCode?.takeIf { it.isNotBlank() }

    fun mask(v: Long): String = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(v)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = MaterialTheme.colorScheme.onSurface)
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = strings.investmentLogoManageTitle(fund.fundName)
                                ) {
                                    logoError = null
                                    showLogoManager = true
                                }
                                .testTag("fund_detail_logo_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            InvestmentAssetBadge(
                                logoFileName = fund.logoFileName,
                                fallbackText = null,
                                fallbackIcon = Icons.Default.ShowChart,
                                accentColor = ElectricCyan,
                                contentDescription = strings.investmentLogoDesc(fund.fundName),
                                size = 40.dp,
                                imageTestTag = "fund_detail_logo_image"
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(ElectricCyan)
                                    .border(1.dp, MaterialTheme.colorScheme.background, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoCamera,
                                    contentDescription = strings.investmentLogoManageTitle(fund.fundName),
                                    tint = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fund.fundName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan,
                                maxLines = 1
                            )
                            Text(
                                text = "${fund.fundManager} • ${fund.fundType.localizedLabel(language)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    OutlinedButton(onClick = { showNavDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricCyan)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.navButtonLabel, color = ElectricCyan)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp)
                        .testTag("fund_detail_list"),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        VeloraHeroCard(accentColor = ElectricCyan) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    DetailMetric(strings.marketValueLabel, mask(marketVal), VeloraGold)
                                    DetailMetric(strings.cashCapitalLabel, mask(fund.totalCostBasis), MaterialTheme.colorScheme.onSurface, Alignment.End)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    DetailMetric(strings.totalUnitsLabel, "${LocaleNumberParser.formatUnits(fund.totalUnits)} ${strings.unitSuffix}")
                                    DetailMetric(strings.avgBuyNavLabel, String.format(Locale.GERMAN, "Rp%,.2f", fund.avgNav), align = Alignment.End)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    DetailMetric(
                                        strings.latestNavLabel,
                                        String.format(Locale.GERMAN, "Rp%,.2f", fund.currentNav)
                                    )
                                    DetailMetric(
                                        strings.dividendReinvestedUnits,
                                        "+${LocaleNumberParser.formatUnits(fund.totalReinvestedUnits)} ${strings.unitSuffix}",
                                        EmeraldIncome,
                                        Alignment.End
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    DetailMetric(
                                        strings.unrealizedPl,
                                        "${if (unrealizedPl >= 0) "+" else ""}${mask(unrealizedPl)} (${String.format(Locale.US, "%.2f", unrealizedPct)}%)",
                                        if (unrealizedPl >= 0) EmeraldIncome else CrimsonExpense
                                    )
                                    DetailMetric(
                                        strings.realizedPl,
                                        "${if (fund.realizedPnlTotal >= 0) "+" else ""}${mask(fund.realizedPnlTotal)}",
                                        if (fund.realizedPnlTotal >= 0) EmeraldIncome else CrimsonExpense,
                                        Alignment.End
                                    )
                                }
                                DetailMetric(
                                    strings.totalReturnIncReinvest,
                                    "${if (totalReturn >= 0) "+" else ""}${mask(totalReturn)} (${String.format(Locale.US, "%.2f", returnPct)}%)",
                                    if (totalReturn >= 0) EmeraldIncome else CrimsonExpense
                                )
                                if (reservedPendingUnits > 0.0001) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        DetailMetric(
                                            copy146.availableUnitsLabel,
                                            "${LocaleNumberParser.formatUnits(availableUnits)} ${strings.unitSuffix}",
                                            EmeraldIncome
                                        )
                                        DetailMetric(
                                            copy146.reservedUnitsLabel,
                                            "${LocaleNumberParser.formatUnits(reservedPendingUnits)} ${strings.unitSuffix}",
                                            AmberLiability,
                                            Alignment.End
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isPollutedCode) {
                        item {
                            LaunchedEffect(fund.id, directoryEntries.isEmpty()) {
                                if (directoryEntries.isEmpty() && !isFetchingDirectory) {
                                    onFetchDirectory()
                                }
                            }
                            val remediationMatch = remember(fund, directoryEntries) {
                                MutualFundMatcher.findBestRemediationMatch(fund, directoryEntries)?.entry
                            }
                            VeloraCard(
                                cornerRadius = 14.dp,
                                borderColor = AmberLiability.copy(alpha = 0.65f),
                                containerColor = AmberLiability.copy(alpha = 0.1f),
                                modifier = Modifier.testTag("fund_polluted_remediation_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = copy145.pollutedCodeWarningTitle,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = AmberLiability
                                    )
                                    Text(
                                        text = copy145.pollutedCodeWarningDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (remediationMatch != null) {
                                        val candCode = MutualFundNavParser.sanitizeProductCodeCandidate(
                                            raw = remediationMatch.productCode ?: remediationMatch.ojkCode,
                                            fundName = remediationMatch.name,
                                            slugId = remediationMatch.resolvedExternalId()
                                        )
                                        val candExt = remediationMatch.resolvedExternalId()
                                        Text(
                                            text = "${copy145.pollutedCodeSuggestedTitle}: ${remediationMatch.name}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = EmeraldIncome
                                        )
                                        Text(
                                            text = listOf(
                                                "${copy145.officialProductCodeLabel}: ${candCode ?: copy145.unavailableLabel}",
                                                "${copy145.isinLabel}: ${remediationMatch.isinCode ?: copy145.unavailableLabel}",
                                                "${copy145.providerIdLabel}: ${candExt ?: copy145.unavailableLabel}"
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = {
                                                if (onConfirmFundMatch != null) {
                                                    onConfirmFundMatch(remediationMatch) {}
                                                } else {
                                                    onSaveIdentifiers(
                                                        candCode,
                                                        remediationMatch.isinCode,
                                                        remediationMatch.encodedExternalProviderId() ?: candExt
                                                    ) {}
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldIncome),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("fund_remediation_confirm_button")
                                        ) {
                                            Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(copy145.pollutedCodeConfirmBtn)
                                        }
                                    } else {
                                        Text(
                                            text = copy145.pollutedCodeNoMatchHint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // v1.4.5 Separated Mutual Fund Identification & NAV Sync Card
                    item {
                        VeloraCard(
                            borderColor = if (hasIdentifiers && !isPollutedCode) ElectricCyan.copy(alpha = 0.45f) else AmberLiability.copy(alpha = 0.55f)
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
                                    Text(
                                        text = copy140.fundSyncTitle.uppercase(),
                                        style = VeloraTierLabelStyle,
                                        color = if (hasIdentifiers && !isPollutedCode) ElectricCyan else AmberLiability,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val statusUpper = fund.lastSyncStatus.uppercase(Locale.ROOT)
                                    val effectiveStatus = if (!hasIdentifiers && statusUpper in setOf("MANUAL", "UNMAPPED")) {
                                        "INVALID_MAPPING"
                                    } else {
                                        statusUpper
                                    }
                                    val badgeTint = when (effectiveStatus) {
                                        "SUCCESS", "SYNCED" -> EmeraldIncome
                                        "DELAYED_NAV", "SOURCE_CONFLICT", "INVALID_MAPPING", "UNMAPPED", "PRODUCT_NOT_MAPPED", "PROVIDER_ID_MISSING", "FUND_NOT_SUPPORTED", "STALE_DATA", "FEED_UNAVAILABLE" -> AmberLiability
                                        "FUND_NOT_FOUND", "NAV_NOT_FOUND", "NOT_FOUND", "NETWORK_ERROR", "PROVIDER_ERROR", "HTTP_ERROR", "PARSE_ERROR", "RESPONSE_PARSE_ERROR", "INVALID_NAV", "ERROR" -> CrimsonExpense
                                        else -> ElectricCyan
                                    }
                                    VeloraPillBadge(
                                        text = localizedSyncStatus(effectiveStatus, language),
                                        tint = badgeTint
                                    )
                                }

                                FundMetadataRow(copy145.officialProductCodeLabel, cleanCode ?: copy145.unavailableLabel)
                                FundMetadataRow(copy145.isinLabel, fund.isinCode?.takeIf { it.isNotBlank() } ?: copy145.unavailableLabel)
                                FundMetadataRow(
                                    copy145.providerIdLabel,
                                    PlatformIdentifierCodec.summaryForDetails(fund.externalProviderId) ?: copy145.unavailableLabel
                                )
                                FundMetadataRow(copy145.currencyLabel, fund.currency.ifBlank { "IDR" })
                                if (!fund.ojkName.isNullOrBlank()) {
                                    FundMetadataRow(copy145.ojkNameLabel, fund.ojkName)
                                }

                                val valDateText = if (fund.valuationDateMillis > 0L) dateFmt.format(Date(fund.valuationDateMillis)) else "-"
                                val syncedAtText = if (fund.lastUpdatedMillis > 0L) dateTimeFmt.format(Date(fund.lastUpdatedMillis)) else "-"
                                Text(
                                    text = "${copy140.fundSyncValuationDatePrefix}: $valDateText • ${copy140.fundSyncSyncedAtPrefix}: $syncedAtText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val provSuffix = fund.providerSource?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                                Text(
                                    text = "${copy140.fundSyncSourcePrefix}: ${fund.navSource}$provSuffix",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!fund.lastSyncMessage.isNullOrBlank()) {
                                    Text(
                                        text = fund.lastSyncMessage,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (directoryEntries.isEmpty() && !isFetchingDirectory) {
                                                onFetchDirectory()
                                            }
                                            showMappingDialog = true
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("fund_edit_mapping_button")
                                    ) {
                                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricCyan)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = copy140.fundSyncMapAction,
                                            color = ElectricCyan,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (onSyncFund != null) {
                                        OutlinedButton(
                                            onClick = onSyncFund,
                                            enabled = !isSyncing,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("fund_detail_sync_button")
                                        ) {
                                            if (isSyncing) {
                                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ElectricCyan)
                                            } else {
                                                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricCyan)
                                            }
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(copy140.fundSyncSingleFundAction, color = ElectricCyan, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // VELORA 2.0.3 Expandable Provider Sync Diagnostic Breakdown
                    item {
                        VeloraCard(
                            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { showSyncDiagnostics = !showSyncDiagnostics }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                        .testTag("fund_sync_diagnostics_toggle"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = diagCopy.expandableTitle,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = ElectricCyan,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (syncAttempts.isNotEmpty()) {
                                            VeloraPillBadge(
                                                text = "${syncAttempts.size}",
                                                tint = ElectricCyan
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (showSyncDiagnostics) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = diagCopy.expandableTitle,
                                        tint = ElectricCyan
                                    )
                                }

                                AnimatedVisibility(visible = showSyncDiagnostics) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("fund_sync_diagnostics_list"),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (syncAttempts.isEmpty()) {
                                            Text(
                                                text = diagCopy.emptyHint,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            syncAttempts.forEach { attempt ->
                                                val decisionTint = when (attempt.decision) {
                                                    ProviderAttemptDecision.APPLIED -> EmeraldIncome
                                                    ProviderAttemptDecision.SKIPPED_OUTRANKED -> ElectricCyan
                                                    ProviderAttemptDecision.REJECTED_STALE,
                                                    ProviderAttemptDecision.REJECTED_CONFLICT,
                                                    ProviderAttemptDecision.UNVERIFIED -> AmberLiability
                                                    ProviderAttemptDecision.REJECTED_INVALID,
                                                    ProviderAttemptDecision.UNAVAILABLE -> CrimsonExpense
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                                        .border(
                                                            1.dp,
                                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                        .padding(10.dp)
                                                ) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = "${attempt.endpointLabel} (${attempt.providerOrigin})",
                                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                modifier = Modifier.weight(1f),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            VeloraPillBadge(
                                                                text = localizedAttemptDecision(attempt.decision, language),
                                                                tint = decisionTint
                                                            )
                                                        }
                                                        val metrics = buildList {
                                                            attempt.httpCode?.let { add("${diagCopy.httpLabel} $it") }
                                                            attempt.candidateNav?.let {
                                                                add("${diagCopy.navLabel}: Rp${LocaleNumberParser.formatUnits(it)}")
                                                            }
                                                            attempt.candidateValuationDateMillis?.takeIf { it > 0L }?.let { ts ->
                                                                add("${diagCopy.valuationDateLabel}: ${dateFmt.format(Date(ts))}")
                                                            }
                                                        }
                                                        if (metrics.isNotEmpty()) {
                                                            Text(
                                                                text = metrics.joinToString(" • "),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )
                                                        }
                                                        if (attempt.reason.isNotBlank()) {
                                                            Text(
                                                                text = attempt.reason,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                        if (attempt.sanitizedTarget.isNotBlank()) {
                                                            Text(
                                                                text = attempt.sanitizedTarget,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onBuyMore,
                                    colors = ButtonDefaults.buttonColors(containerColor = VeloraGold),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.buyShort, color = MaterialTheme.colorScheme.onPrimary, maxLines = 1)
                                }
                                Button(
                                    onClick = onSell,
                                    enabled = availableUnits > 0.0001,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.TrendingDown, contentDescription = null, modifier = Modifier.size(16.dp), tint = CrimsonExpense)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.sellShort, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onSwitch,
                                    enabled = availableUnits > 0.0001,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldIncome),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("fund_switch_button")
                                ) {
                                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(copy146.switchActionButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = { showDividendDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("fund_record_dividend_button")
                                ) {
                                    Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSecondary)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.recordDividend, color = MaterialTheme.colorScheme.onSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    if (pendingSwitchesForFund.isNotEmpty()) {
                        item {
                            PendingSwitchesSection(
                                pendingSwitches = pendingSwitchesForFund,
                                onConfirmSettlement = { pair -> onConfirmPendingSwitch?.invoke(pair) },
                                onCancelPending = { pair -> onCancelPendingSwitch?.invoke(pair) }
                            )
                        }
                    }

                    item {
                        Text(
                            text = strings.fundDistributionHistoryTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ElectricCyan
                        )
                    }

                    if (distributionEntries.isEmpty()) {
                        item {
                            Text(
                                text = strings.emptyFundDistributionHistory,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(distributionEntries, key = { "div_${it.id}" }) { dist ->
                            EditableLedgerEntryCard(
                                item = dist,
                                hideBalance = hideBalance,
                                onEdit = { ledgerToEdit = dist },
                                onDelete = { ledgerToDelete = dist }
                            )
                        }
                    }

                    item {
                        Text(
                            text = strings.allFundHistoryTitle(fund.fundName),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    items(ledgerEntries, key = { it.id }) { entry ->
                        val matchingPendingPair = entry.switchGroupUuid?.let { gid ->
                            pendingSwitchesForFund.firstOrNull { it.switchGroupUuid == gid }
                        }
                        EditableLedgerEntryCard(
                            item = entry,
                            hideBalance = hideBalance,
                            onEdit = { if (!entry.isSwitchRelated()) ledgerToEdit = entry },
                            onDelete = { if (!entry.isSwitchRelated()) ledgerToDelete = entry },
                            onReverseSwitch = onReverseSettledSwitch?.let { cb ->
                                { tx ->
                                    tx.switchGroupUuid?.let { gid ->
                                        val linkedLabel = tx.linkedAssetName?.takeIf { it.isNotBlank() }?.let { "${tx.tickerOrName} ↔ $it" }
                                            ?: tx.tickerOrName
                                        cb(gid, linkedLabel)
                                    }
                                }
                            },
                            onConfirmPendingSwitch = if (matchingPendingPair != null && onConfirmPendingSwitch != null) {
                                { onConfirmPendingSwitch(matchingPendingPair) }
                            } else null,
                            onCancelPendingSwitch = if (matchingPendingPair != null && onCancelPendingSwitch != null) {
                                { onCancelPendingSwitch(matchingPendingPair) }
                            } else null
                        )
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }

    if (showMappingDialog) {
        ManageFundMappingDialog(
            fund = fund,
            directoryEntries = directoryEntries,
            isFetchingDirectory = isFetchingDirectory,
            onFetchDirectory = onFetchDirectory,
            onDismiss = { showMappingDialog = false },
            onConfirmMatch = onConfirmFundMatch?.let { confirmCb ->
                { entry ->
                    confirmCb(entry) { ok ->
                        if (ok) showMappingDialog = false
                    }
                }
            },
            onSave = { code, isin, extId ->
                onSaveIdentifiers(code, isin, extId) { ok ->
                    if (ok) showMappingDialog = false
                }
            }
        )
    }

    if (showNavDialog) {
        var newNavStr by remember { mutableStateOf(fund.currentNav.toString()) }
        var navError by remember { mutableStateOf<String?>(null) }
        VeloraLuxuryDialog(
            onDismissRequest = { showNavDialog = false },
            title = strings.updateNavTitle(fund.fundName),
            headerIcon = Icons.Default.Edit,
            headerTint = ElectricCyan,
            confirmText = strings.save,
            onConfirm = {
                val parsed = LocaleNumberParser.parseDoubleAmount(newNavStr)
                if (parsed == null || parsed <= 0.0) {
                    navError = strings.invalidNavPositiveError
                } else {
                    onUpdateNav(parsed)
                    showNavDialog = false
                }
            },
            dismissText = strings.cancel,
            onDismissAction = { showNavDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newNavStr,
                    onValueChange = { newNavStr = it; navError = null },
                    label = { Text(strings.latestNavPerUnitLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                )
                if (navError != null) {
                    Text(navError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (showDividendDialog) {
        MutualFundDividendDialog(
            fund = fund,
            onDismiss = { showDividendDialog = false },
            onConfirm = { distAmount, navAtDist, dateMillis, notes, onComplete ->
                onRecordDistribution(distAmount, navAtDist, dateMillis, notes) { ok, err ->
                    onComplete(ok, err)
                    if (ok) showDividendDialog = false
                }
            }
        )
    }

    ledgerToEdit?.let { entry ->
        EditInvestmentTransactionDialog(
            entry = entry,
            onDismiss = { ledgerToEdit = null },
            onConfirm = { updated, onComplete ->
                onEditLedger(updated) { ok, err ->
                    onComplete(ok, err)
                    if (ok) ledgerToEdit = null
                }
            }
        )
    }

    ledgerToDelete?.let { entry ->
        DeleteLedgerConfirmDialog(
            entry = entry,
            onDismiss = { ledgerToDelete = null },
            onConfirm = {
                onDeleteLedger(entry.id) { ok, _ ->
                    if (ok) ledgerToDelete = null
                }
            }
        )
    }

    if (showLogoManager) {
        ManageAssetLogoDialog(
            assetTitle = fund.fundName,
            currentLogoFileName = fund.logoFileName,
            accentColor = ElectricCyan,
            fallbackText = null,
            fallbackIcon = Icons.Default.ShowChart,
            isProcessing = isLogoProcessing,
            errorMessage = logoError,
            onDismiss = { showLogoManager = false },
            onChooseFromGallery = {
                logoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemoveLogo = {
                isLogoProcessing = true
                logoError = null
                onRemoveLogo { ok, err ->
                    isLogoProcessing = false
                    if (ok) {
                        showLogoManager = false
                    } else {
                        logoError = err ?: strings.investmentLogoRemoveError
                    }
                }
            }
        )
    }
}

@Composable
private fun ManageFundMappingDialog(
    fund: MutualFundHoldingEntity,
    directoryEntries: List<MutualFundDirectoryEntry>,
    isFetchingDirectory: Boolean,
    onFetchDirectory: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmMatch: ((MutualFundDirectoryEntry) -> Unit)? = null,
    onSave: (productCode: String?, isinCode: String?, providerId: String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy140 = v140Copy(language)
    val copy145 = v145Copy(language)
    val isIndonesian = language == AppLanguage.ID

    val initialCleanCode = remember(fund) {
        if (MutualFundMatcher.isPollutedProductCode(fund)) "" else fund.productCode.orEmpty()
    }
    val initialDecoded = remember(fund.externalProviderId) {
        PlatformIdentifierCodec.decode(fund.externalProviderId)
    }
    var productCode by remember { mutableStateOf(initialCleanCode) }
    var isinCode by remember { mutableStateOf(fund.isinCode.orEmpty()) }
    var slugId by remember {
        mutableStateOf(
            initialDecoded.slug
                ?: initialDecoded.legacyTokens.firstOrNull()
                ?: ""
        )
    }
    var bibitIds by remember { mutableStateOf(initialDecoded.bibitIds.joinToString(", ")) }
    var bareksaIds by remember { mutableStateOf(initialDecoded.bareksaIds.joinToString(", ")) }
    var kontanIds by remember { mutableStateOf(initialDecoded.kontanIds.joinToString(", ")) }
    var makmurIds by remember { mutableStateOf(initialDecoded.makmurIds.joinToString(", ")) }

    var dirQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<MutualFundType?>(null) }
    var selectedEntryName by remember { mutableStateOf<String?>(null) }
    var selectedEntry by remember { mutableStateOf<MutualFundDirectoryEntry?>(null) }

    val applyCandidate: (MutualFundDirectoryEntry) -> Unit = { entry ->
        productCode = MutualFundNavParser.sanitizeProductCodeCandidate(
            raw = entry.productCode ?: entry.ojkCode,
            fundName = entry.name,
            slugId = entry.resolvedExternalId()
        ).orEmpty()
        isinCode = entry.isinCode.orEmpty()
        slugId = entry.externalId?.trim()?.takeIf {
            it.isNotEmpty() && !PlatformIdentifierCodec.isEncodedV1(it)
        } ?: entry.resolvedExternalId().orEmpty()
        bibitIds = entry.bibitIds().joinToString(", ")
        bareksaIds = entry.bareksaIds().joinToString(", ")
        kontanIds = entry.kontanIds().joinToString(", ")
        makmurIds = entry.makmurIds().joinToString(", ")
        selectedEntryName = entry.name
        selectedEntry = entry
    }

    val suggestedMatches = remember(fund, directoryEntries) {
        if (directoryEntries.isEmpty()) emptyList()
        else MutualFundMatcher.suggestMatchesForUnmappedHolding(fund, directoryEntries, limit = 3)
    }

    val filteredDirectory = remember(directoryEntries, dirQuery, selectedTypeFilter) {
        val q = dirQuery.trim().lowercase(Locale.ROOT)
        directoryEntries.filter { entry ->
            val typeOk = when (selectedTypeFilter) {
                null -> true
                MutualFundType.SHARIA -> entry.isSharia || entry.fundType == MutualFundType.SHARIA
                else -> entry.fundType == selectedTypeFilter
            }
            val queryOk = q.isEmpty() ||
                entry.name.lowercase(Locale.ROOT).contains(q) ||
                entry.manager.lowercase(Locale.ROOT).contains(q) ||
                (entry.productCode?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                (entry.isinCode?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                (entry.externalId?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                (entry.ojkName?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                entry.bibitIds().any { it.lowercase(Locale.ROOT).contains(q) } ||
                entry.bareksaIds().any { it.lowercase(Locale.ROOT).contains(q) } ||
                entry.kontanIds().any { it.lowercase(Locale.ROOT).contains(q) } ||
                entry.makmurIds().any { it.lowercase(Locale.ROOT).contains(q) }
            typeOk && queryOk
        }.take(12)
    }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = copy140.fundSyncTitle,
        subtitle = fund.fundName,
        headerIcon = Icons.Default.CloudSync,
        headerTint = ElectricCyan,
        confirmText = strings.save,
        confirmTag = "fund_mapping_save_button",
        onConfirm = {
            val cleanSlug = slugId.trim().takeIf {
                it.isNotEmpty() && !PlatformIdentifierCodec.isEncodedV1(it)
            }
            val cleanCode = MutualFundNavParser.sanitizeProductCodeCandidate(
                raw = productCode.trim().uppercase(Locale.ROOT).ifBlank { null },
                fundName = selectedEntry?.name ?: fund.fundName,
                slugId = cleanSlug ?: selectedEntry?.resolvedExternalId()
            )
            val cleanIsin = isinCode.trim().uppercase(Locale.ROOT).ifBlank { null }
            val cleanExt = PlatformIdentifierCodec.encode(
                slug = cleanSlug,
                bibit = bibitIds.trim().ifBlank { null },
                kontan = kontanIds.trim().ifBlank { null },
                bareksa = bareksaIds.trim().ifBlank { null },
                makmur = makmurIds.trim().ifBlank { null }
            )
            val chosen = selectedEntry
            val chosenCleanCode = chosen?.let {
                MutualFundNavParser.sanitizeProductCodeCandidate(
                    raw = it.productCode ?: it.ojkCode,
                    fundName = it.name,
                    slugId = it.resolvedExternalId()
                )
            }
            val chosenEncodedExt = chosen?.let {
                it.encodedExternalProviderId() ?: it.resolvedExternalId()
            }
            if (chosen != null &&
                onConfirmMatch != null &&
                cleanCode == chosenCleanCode &&
                cleanIsin == chosen.isinCode?.trim()?.uppercase(Locale.ROOT)?.ifBlank { null } &&
                cleanExt == chosenEncodedExt
            ) {
                onConfirmMatch(chosen)
            } else {
                onSave(cleanCode, cleanIsin, cleanExt)
            }
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = copy140.fundSyncPickFromDirectoryBtn,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ElectricCyan,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onFetchDirectory,
                    enabled = !isFetchingDirectory
                ) {
                    if (isFetchingDirectory) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(14.dp), tint = ElectricCyan)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(copy140.fundSyncLoadDirectoryBtn, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                }
            }

            if (selectedEntryName != null) {
                VeloraPillBadge(
                    text = "${copy140.fundSyncSelectedBadge}: $selectedEntryName",
                    tint = EmeraldIncome
                )
            }

            if (directoryEntries.isEmpty()) {
                Text(
                    text = if (isFetchingDirectory) copy140.fundSyncDirectoryLoading else copy140.fundSyncDirectoryEmpty,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                OutlinedTextField(
                    value = dirQuery,
                    onValueChange = { dirQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text(copy140.fundSyncSearchDirectoryHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("fund_directory_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                )

                VeloraPillScrollRow {
                    VeloraFilterPill(
                        label = copy140.fundSyncAllTypesFilter,
                        selected = selectedTypeFilter == null,
                        onClick = { selectedTypeFilter = null },
                        accentColor = ElectricCyan
                    )
                    for (t in MutualFundType.values()) {
                        VeloraFilterPill(
                            label = t.localizedLabel(language),
                            selected = selectedTypeFilter == t,
                            onClick = { selectedTypeFilter = t },
                            accentColor = ElectricCyan
                        )
                    }
                }

                if (dirQuery.isBlank() && selectedTypeFilter == null && suggestedMatches.isNotEmpty()) {
                    Text(
                        text = copy140.fundSyncSuggestedMatchTitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = VeloraGold
                    )
                    suggestedMatches.forEach { suggestion ->
                        val entry = suggestion.entry
                        DirectoryCandidateCard(
                            entry = entry,
                            isShariaLabel = copy140.fundSyncShariaTag,
                            onClick = { applyCandidate(entry) }
                        )
                    }
                } else {
                    filteredDirectory.forEach { entry ->
                        DirectoryCandidateCard(
                            entry = entry,
                            isShariaLabel = copy140.fundSyncShariaTag,
                            onClick = { applyCandidate(entry) }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            Text(
                text = copy140.fundSyncAdvancedIdsLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = productCode,
                onValueChange = { productCode = it.uppercase(Locale.ROOT) },
                label = { Text(copy140.fundSyncCodeLabel) },
                supportingText = {
                    Text(copy145.codeNotSuppliedHelper, style = MaterialTheme.typography.labelSmall)
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("fund_product_code_input"),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
            )
            OutlinedTextField(
                value = isinCode,
                onValueChange = { isinCode = it.uppercase(Locale.ROOT) },
                label = { Text(copy140.fundSyncIsinLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("fund_isin_code_input"),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
            )
            OutlinedTextField(
                value = slugId,
                onValueChange = { slugId = it },
                label = {
                    Text(
                        if (isIndonesian) "Slug Produk Direktori (Opsional)"
                        else "Directory Product Slug (Optional)"
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("fund_slug_id_input"),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = bibitIds,
                    onValueChange = { bibitIds = it },
                    label = { Text("Bibit ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("fund_bibit_id_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                )
                OutlinedTextField(
                    value = bareksaIds,
                    onValueChange = { bareksaIds = it },
                    label = { Text("Bareksa ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("fund_bareksa_id_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = kontanIds,
                    onValueChange = { kontanIds = it },
                    label = { Text("Kontan ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("fund_kontan_id_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                )
                OutlinedTextField(
                    value = makmurIds,
                    onValueChange = { makmurIds = it },
                    label = { Text("Makmur ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("fund_makmur_id_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                )
            }
        }
    }
}

@Composable
private fun FundMetadataRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DirectoryCandidateCard(
    entry: MutualFundDirectoryEntry,
    isShariaLabel: String,
    onClick: () -> Unit
) {
    val language = LocalAppLanguage.current
    val cleanCode = MutualFundNavParser.sanitizeProductCodeCandidate(
        raw = entry.productCode ?: entry.ojkCode,
        fundName = entry.name,
        slugId = entry.resolvedExternalId()
    )
    val platformSummary = buildList {
        if (entry.bibitIds().isNotEmpty()) add("Bibit")
        if (entry.bareksaIds().isNotEmpty()) add("Bareksa")
        if (entry.kontanIds().isNotEmpty()) add("Kontan")
        if (entry.makmurIds().isNotEmpty()) add("Makmur")
    }.takeIf { it.isNotEmpty() }?.joinToString(" • ")

    VeloraCard(
        cornerRadius = 12.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        entry.manager.takeIf { it.isNotBlank() },
                        entry.fundType?.localizedLabel(language),
                        entry.currency.takeIf { it.isNotBlank() },
                        if (entry.isSharia) isShariaLabel else null,
                        cleanCode,
                        platformSummary
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            entry.latestNav?.let { nav ->
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = LocaleNumberParser.formatDecimalRupiah(nav),
                    style = VeloraNumericSmallStyle,
                    color = VeloraGold
                )
            }
        }
    }
}

@Composable
fun MutualFundDividendDialog(
    fund: MutualFundHoldingEntity,
    onDismiss: () -> Unit,
    onConfirm: (
        distributionAmount: Double,
        navAtDistribution: Double,
        dateMillis: Long,
        notes: String?,
        onComplete: (Boolean, String?) -> Unit
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val context = LocalContext.current
    var amountStr by remember { mutableStateOf("") }
    var navStr by remember { mutableStateOf(if (fund.currentNav > 0.0) fund.currentNav.toString() else "") }
    var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val dateFormatter = remember(language) { SimpleDateFormat("dd MMM yyyy", localeFor(language)) }
    val parsedAmount = LocaleNumberParser.parseDoubleAmount(amountStr) ?: 0.0
    val parsedNav = LocaleNumberParser.parseDoubleAmount(navStr) ?: 0.0
    val previewUnits = if (parsedAmount > 0.0 && parsedNav > 0.0) parsedAmount / parsedNav else 0.0

    VeloraLuxuryDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = strings.fundDividendDialogTitle,
        headerIcon = Icons.Default.Payments,
        headerTint = ElectricCyan,
        confirmText = if (isSubmitting) strings.saving else strings.saveDividend,
        confirmEnabled = !isSubmitting,
        confirmTag = "fund_dividend_confirm_button",
        onConfirm = {
            val amt = LocaleNumberParser.parseDoubleAmount(amountStr)
            val nav = LocaleNumberParser.parseDoubleAmount(navStr)
            when {
                amt == null || amt <= 0.0 -> validationError = strings.dividendAmountPositiveError
                nav == null || nav <= 0.0 -> validationError = strings.distributionNavPositiveError
                else -> {
                    validationError = null
                    isSubmitting = true
                    onConfirm(amt, nav, selectedDateMillis, notes.trim().ifBlank { null }) { ok, err ->
                        isSubmitting = false
                        if (!ok) validationError = err ?: strings.failedRecordDistributionError
                    }
                }
            }
        },
        dismissText = strings.cancel,
        onDismissAction = { if (!isSubmitting) onDismiss() }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ElectricCyan.copy(alpha = 0.12f))
                    .padding(10.dp)
            ) {
                Text(
                    text = strings.fundDividendInfoBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricCyan
                )
            }

            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it; validationError = null },
                label = { Text(strings.fundDividendAmountLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag("fund_dividend_amount_input"),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
            )

            OutlinedTextField(
                value = navStr,
                onValueChange = { navStr = it; validationError = null },
                label = { Text(strings.fundDividendNavLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag("fund_dividend_nav_input"),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
            )

            OutlinedButton(
                onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
                    DatePickerDialog(
                        context,
                        { _, y, m, d ->
                            val picked = Calendar.getInstance().apply { set(y, m, d, 12, 0, 0) }
                            selectedDateMillis = picked.timeInMillis
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                },
                modifier = Modifier.fillMaxWidth().testTag("fund_dividend_date_button")
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp), tint = ElectricCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.distributionDateLabel(dateFormatter.format(Date(selectedDateMillis))))
            }

            if (previewUnits > 0.0) {
                Text(
                    text = strings.estimatedAdditionalUnits(LocaleNumberParser.formatUnits(previewUnits)),
                    style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldIncome,
                    modifier = Modifier.testTag("fund_dividend_preview_units")
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.notesOptional) },
                modifier = Modifier.fillMaxWidth().testTag("fund_dividend_notes_input"),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockDividendDialog(
    stock: StockHoldingEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (
        dividendPerShare: Double,
        eligibleShares: Long,
        totalOverride: Long?,
        dateMillis: Long,
        destinationAccountId: Long,
        notes: String?,
        onComplete: (Boolean, String?) -> Unit
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val context = LocalContext.current
    val liquidAccounts = accounts.filter { it.type != AccountType.LIABILITY }
    var dpsStr by remember { mutableStateOf("") }
    var sharesStr by remember { mutableStateOf((stock.totalLots.toLong() * 100L).coerceAtLeast(0L).toString()) }
    var totalOverrideStr by remember { mutableStateOf("") }
    var selectedAccount by remember { mutableStateOf(liquidAccounts.firstOrNull()) }
    var accountExpanded by remember { mutableStateOf(false) }
    var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val dateFormatter = remember(language) { SimpleDateFormat("dd MMM yyyy", localeFor(language)) }

    LaunchedEffect(liquidAccounts) {
        if (selectedAccount == null) selectedAccount = liquidAccounts.firstOrNull()
    }

    VeloraLuxuryDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = strings.stockDividendDialogTitle(stock.ticker),
        headerIcon = Icons.Default.Payments,
        headerTint = EmeraldIncome,
        confirmText = if (isSubmitting) strings.saving else strings.saveDividend,
        confirmEnabled = !isSubmitting,
        onConfirm = {
            val acc = selectedAccount
            val dps = LocaleNumberParser.parseDoubleAmount(dpsStr) ?: 0.0
            val shares = sharesStr.toLongOrNull() ?: 0L
            val override = totalOverrideStr.toLongOrNull()
            when {
                acc == null -> validationError = strings.selectDividendAccountError
                shares <= 0L -> validationError = strings.eligibleSharesPositiveError
                dps <= 0.0 && (override == null || override <= 0L) -> validationError = strings.enterDividendPerShareOrTotalError
                else -> {
                    validationError = null
                    isSubmitting = true
                    onConfirm(dps, shares, override, selectedDateMillis, acc.id, notes.trim().ifBlank { null }) { ok, err ->
                        isSubmitting = false
                        if (!ok) validationError = err ?: strings.failedRecordStockDividendError
                    }
                }
            }
        },
        dismissText = strings.cancel,
        onDismissAction = { if (!isSubmitting) onDismiss() }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = dpsStr,
                onValueChange = { dpsStr = it; validationError = null },
                label = { Text(strings.dividendPerShareLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldIncome)
            )

            OutlinedTextField(
                value = sharesStr,
                onValueChange = { sharesStr = it.filter { ch -> ch.isDigit() }; validationError = null },
                label = { Text(strings.eligibleSharesLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldIncome)
            )

            OutlinedTextField(
                value = totalOverrideStr,
                onValueChange = { totalOverrideStr = it.filter { ch -> ch.isDigit() }; validationError = null },
                label = { Text(strings.totalDividendOverrideLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldIncome)
            )

            ExposedDropdownMenuBox(
                expanded = accountExpanded,
                onExpandedChange = { accountExpanded = !accountExpanded }
            ) {
                OutlinedTextField(
                    value = selectedAccount?.let { localizedAccountName(it.name, language) } ?: strings.selectReceivingAccount,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.intoCashBankAccount) },
                    leadingIcon = selectedAccount?.let { acc ->
                        { AccountIconBadge(account = acc, size = 24.dp) }
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldIncome)
                )
                ExposedDropdownMenu(
                    expanded = accountExpanded,
                    onDismissRequest = { accountExpanded = false }
                ) {
                    for (acc in liquidAccounts) {
                        DropdownMenuItem(
                            text = { Text("${localizedAccountName(acc.name, language)} (${FinanceCalculator.formatRupiah(acc.currentBalance)})") },
                            leadingIcon = { AccountIconBadge(account = acc, size = 24.dp) },
                            onClick = { selectedAccount = acc; accountExpanded = false }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
                    DatePickerDialog(
                        context,
                        { _, y, m, d ->
                            val picked = Calendar.getInstance().apply { set(y, m, d, 12, 0, 0) }
                            selectedDateMillis = picked.timeInMillis
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.paymentDateLabel(dateFormatter.format(Date(selectedDateMillis))))
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.notesOptional) },
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun EditableLedgerEntryCard(
    item: InvestmentTransactionEntity,
    hideBalance: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onReverseSwitch: ((InvestmentTransactionEntity) -> Unit)? = null,
    onConfirmPendingSwitch: ((InvestmentTransactionEntity) -> Unit)? = null,
    onCancelPendingSwitch: ((InvestmentTransactionEntity) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy146 = v146Copy(language)
    val dateFormat = remember(language) { SimpleDateFormat("dd MMM yyyy, HH:mm", localeFor(language)) }
    val badgeColor = when (item.actionType) {
        InvestmentAction.BUY -> VeloraGold
        InvestmentAction.SELL -> EmeraldIncome
        InvestmentAction.DIVIDEND_CASH -> EmeraldIncome
        InvestmentAction.DIVIDEND_REINVESTMENT -> ElectricCyan
        InvestmentAction.SWITCH_OUT -> AmberLiability
        InvestmentAction.SWITCH_IN -> ElectricCyan
        InvestmentAction.SWITCH_REVERSAL -> CrimsonExpense
    }
    val isSwitch = item.isSwitchRelated()
    val statusUpper = item.settlementStatus.uppercase(Locale.ROOT)
    val statusLabelAndTint: Pair<String, androidx.compose.ui.graphics.Color>? = if (isSwitch) {
        when (statusUpper) {
            SwitchSettlementStatuses.PENDING -> copy146.statusPendingBadge to AmberLiability
            SwitchSettlementStatuses.SETTLED -> copy146.statusSettledBadge to EmeraldIncome
            SwitchSettlementStatuses.CANCELLED -> copy146.statusCancelledBadge to MaterialTheme.colorScheme.onSurfaceVariant
            SwitchSettlementStatuses.REVERSED -> copy146.statusReversedBadge to CrimsonExpense
            SwitchSettlementStatuses.REVERSAL -> copy146.statusReversalBadge to CrimsonExpense
            else -> statusUpper to ElectricCyan
        }
    } else null

    VeloraCard(cornerRadius = 16.dp) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    VeloraPillBadge(
                        text = item.actionType.localizedLabel(language),
                        tint = badgeColor
                    )
                    if (statusLabelAndTint != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        VeloraPillBadge(
                            text = statusLabelAndTint.first,
                            tint = statusLabelAndTint.second
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.tickerOrName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isSwitch) {
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = strings.editTxDesc, tint = VeloraGold, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = strings.deleteTxDesc, tint = CrimsonExpense, modifier = Modifier.size(18.dp))
                        }
                    }
                } else if (statusUpper == SwitchSettlementStatuses.PENDING) {
                    Row {
                        if (onConfirmPendingSwitch != null) {
                            IconButton(
                                onClick = { onConfirmPendingSwitch(item) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = copy146.confirmSettlementBtn, tint = EmeraldIncome, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (onCancelPendingSwitch != null) {
                            IconButton(
                                onClick = { onCancelPendingSwitch(item) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = copy146.cancelSwitchBtn, tint = CrimsonExpense, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                } else if (statusUpper == SwitchSettlementStatuses.SETTLED &&
                    item.actionType in setOf(InvestmentAction.SWITCH_OUT, InvestmentAction.SWITCH_IN) &&
                    onReverseSwitch != null
                ) {
                    IconButton(
                        onClick = { onReverseSwitch(item) },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("ledger_reverse_switch_${item.switchGroupUuid ?: item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = copy146.reverseSwitchBtn,
                            tint = AmberLiability,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = dateFormat.format(Date(item.dateMillis)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isSwitch && !item.linkedAssetName.isNullOrBlank()) {
                val prefix = if (item.actionType == InvestmentAction.SWITCH_OUT) copy146.linkedDestPrefix else copy146.linkedSourcePrefix
                Text(
                    text = "$prefix ${item.linkedAssetName}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ElectricCyan,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            val qtyDisplay = when {
                item.actionType == InvestmentAction.DIVIDEND_CASH -> strings.sharesCount(item.eligibleShares.toInt())
                item.assetType == AssetType.STOCK -> "${item.unitsOrLots.roundToLong()} Lot"
                else -> "${LocaleNumberParser.formatUnits(item.unitsOrLots)} ${strings.unitSuffix}"
            }

            val priceDisplay = if (item.assetType == AssetType.MUTUAL_FUND) {
                LocaleNumberParser.formatDecimalRupiah(item.effectivePricePerUnit())
            } else {
                FinanceCalculator.formatRupiah(item.pricePerUnit)
            }

            val grossDisplay = if (hideBalance) {
                "Rp ••••••"
            } else if (item.actionType == InvestmentAction.DIVIDEND_REINVESTMENT) {
                LocaleNumberParser.formatDecimalRupiah(item.effectiveGrossAmount())
            } else {
                FinanceCalculator.formatRupiah(item.grossAmount)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$qtyDisplay @ $priceDisplay",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = grossDisplay,
                    style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (item.feeAmount > 0L) {
                Text(
                    text = "${strings.feePrefix}: ${FinanceCalculator.formatRupiah(item.feeAmount)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (item.realizedProfitLoss != null) {
                val isProfit = item.realizedProfitLoss >= 0L
                Text(
                    text = "${strings.realizedPl}: ${if (isProfit) "+" else ""}${FinanceCalculator.formatRupiah(item.realizedProfitLoss)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isProfit) EmeraldIncome else CrimsonExpense,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (isSwitch) {
                Text(
                    text = copy146.singleLegProtectedHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (!item.notes.isNullOrBlank()) {
                Text(
                    text = item.notes,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
fun EditInvestmentTransactionDialog(
    entry: InvestmentTransactionEntity,
    onDismiss: () -> Unit,
    onConfirm: (InvestmentTransactionEntity, (Boolean, String?) -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    var qtyStr by remember {
        mutableStateOf(
            if (entry.assetType == AssetType.STOCK) entry.unitsOrLots.roundToLong().toString()
            else String.format(Locale.US, "%.4f", entry.unitsOrLots)
        )
    }
    var priceStr by remember {
        mutableStateOf(
            if (entry.assetType == AssetType.MUTUAL_FUND) entry.effectivePricePerUnit().toString()
            else entry.pricePerUnit.toString()
        )
    }
    var grossStr by remember { mutableStateOf(entry.effectiveGrossAmount().toString()) }
    var feeStr by remember { mutableStateOf(entry.feeAmount.toString()) }
    var notes by remember { mutableStateOf(entry.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    VeloraLuxuryDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = strings.editInvestmentTxTitle(entry.tickerOrName),
        headerIcon = Icons.Default.Edit,
        confirmText = strings.save,
        confirmEnabled = !isSubmitting,
        onConfirm = {
            val fee = feeStr.toLongOrNull() ?: 0L
            val edited = when {
                entry.actionType == InvestmentAction.DIVIDEND_REINVESTMENT -> {
                    val gross = LocaleNumberParser.parseDoubleAmount(grossStr)
                    val nav = LocaleNumberParser.parseDoubleAmount(priceStr)
                    if (gross == null || gross <= 0.0 || nav == null || nav <= 0.0) {
                        validationError = strings.invalidAmountAndNavError
                        null
                    } else {
                        val newUnits = gross / nav
                        entry.copy(
                            unitsOrLots = newUnits,
                            pricePerUnit = nav.roundToLong(),
                            grossAmount = gross.roundToLong(),
                            pricePerUnitDecimal = nav,
                            grossAmountDecimal = gross,
                            notes = notes.trim().ifBlank { null }
                        )
                    }
                }
                entry.assetType == AssetType.STOCK -> {
                    val lots = qtyStr.toIntOrNull()
                    val price = LocaleNumberParser.parseLongAmount(priceStr)
                    if (lots == null || lots <= 0 || price == null || price <= 0L) {
                        validationError = strings.invalidLotsAndPriceError
                        null
                    } else {
                        val gross = lots.toLong() * 100L * price
                        entry.copy(
                            unitsOrLots = lots.toDouble(),
                            pricePerUnit = price,
                            grossAmount = gross,
                            feeAmount = fee,
                            pricePerUnitDecimal = price.toDouble(),
                            grossAmountDecimal = gross.toDouble(),
                            notes = notes.trim().ifBlank { null }
                        )
                    }
                }
                else -> {
                    val units = LocaleNumberParser.parseDoubleAmount(qtyStr)
                    val nav = LocaleNumberParser.parseDoubleAmount(priceStr)
                    if (units == null || units <= 0.0 || nav == null || nav <= 0.0) {
                        validationError = strings.invalidUnitsAndNavError
                        null
                    } else {
                        val gross = (units * nav).roundToLong()
                        entry.copy(
                            unitsOrLots = units,
                            pricePerUnit = nav.roundToLong(),
                            grossAmount = gross,
                            feeAmount = fee,
                            pricePerUnitDecimal = nav,
                            grossAmountDecimal = units * nav,
                            notes = notes.trim().ifBlank { null }
                        )
                    }
                }
            }

            if (edited != null) {
                isSubmitting = true
                onConfirm(edited) { ok, err ->
                    isSubmitting = false
                    if (!ok) validationError = err ?: strings.failedUpdateTxError
                }
            }
        },
        dismissText = strings.cancel,
        onDismissAction = { if (!isSubmitting) onDismiss() }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (entry.actionType == InvestmentAction.DIVIDEND_REINVESTMENT) {
                OutlinedTextField(
                    value = grossStr,
                    onValueChange = { grossStr = it; validationError = null },
                    label = { Text(strings.distributionAmountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceStr,
                    onValueChange = { priceStr = it; validationError = null },
                    label = { Text(strings.navPerUnitIdrLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedTextField(
                    value = qtyStr,
                    onValueChange = { qtyStr = it; validationError = null },
                    label = { Text(if (entry.assetType == AssetType.STOCK) strings.lotsCountLabel else strings.unitsCountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceStr,
                    onValueChange = { priceStr = it; validationError = null },
                    label = { Text(if (entry.assetType == AssetType.STOCK) strings.pricePerShareIdrLabel else strings.navPerUnitIdrLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = feeStr,
                    onValueChange = { feeStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text(strings.transactionFeeIdrLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.notesSimpleLabel) },
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun DeleteLedgerConfirmDialog(
    entry: InvestmentTransactionEntity,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = strings.deleteInvestmentTxTitle,
        headerIcon = Icons.Default.Delete,
        headerTint = CrimsonExpense,
        confirmText = strings.delete,
        confirmDestructive = true,
        onConfirm = onConfirm,
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Text(
            text = strings.deleteInvestmentTxConfirm(entry.tickerOrName, entry.actionType.localizedLabel(language)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DetailMetric(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    align: Alignment.Horizontal = Alignment.Start
) {
    Column(horizontalAlignment = align) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
            color = valueColor
        )
    }
}
