package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.AssetType
import com.example.data.model.InvestmentAction
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.StockHoldingEntity
import com.example.data.remote.MutualFundMatcher
import com.example.data.remote.PlatformIdentifierCodec
import com.example.domain.FinanceCalculator
import com.example.domain.InvestmentAccountingEngine
import com.example.domain.LocaleNumberParser
import com.example.domain.MutualFundPortfolioSummary
import com.example.domain.PerformanceTimeframe
import com.example.domain.PortfolioAnalyticsEngine
import com.example.domain.PortfolioReportExporter
import com.example.domain.StockPortfolioSummary
import com.example.domain.SwitchSettlementStatuses
import com.example.ui.components.BuyInvestmentDialog
import com.example.ui.components.CancelPendingSwitchDialog
import com.example.ui.components.ConfirmSwitchSettlementDialog
import com.example.ui.components.DeleteLedgerConfirmDialog
import com.example.ui.components.EditInvestmentTransactionDialog
import com.example.ui.components.EditableLedgerEntryCard
import com.example.ui.components.InvestmentAllocationCard
import com.example.ui.components.InvestmentAssetBadge
import com.example.ui.components.InvestmentPerformanceCard
import com.example.ui.components.MutualFundDetailDialog
import com.example.ui.components.MutualFundSwitchingSheet
import com.example.ui.components.PendingSwitchesSection
import com.example.ui.components.SellInvestmentDialog
import com.example.ui.components.StockDetailDialog
import com.example.ui.components.SwitchReversalDialog
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraFilterPill
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraLuxuryDialog
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraPillScrollRow
import com.example.ui.components.VeloraSegmentedBar
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.localizedSyncStatus
import com.example.ui.localization.v140Copy
import com.example.ui.localization.v145Copy
import com.example.ui.localization.v146Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraHeroAmountStyle
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericMediumStyle
import com.example.ui.theme.VeloraNumericSmallStyle
import com.example.ui.viewmodel.PendingSwitchPairUi
import com.example.ui.viewmodel.VeloraViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import com.example.data.model.CorporateActionEntity
import com.example.data.model.CorporateActionType
import com.example.data.model.InvestmentJournalEntryEntity
import com.example.domain.DividendCalendarSummary
import com.example.domain.InvestmentIntelEngines2
import com.example.domain.InvestmentJournalSummary
import com.example.domain.PortfolioAllocationReport
import com.example.ui.components.VeloraSectionHeader
import com.example.ui.localization.v200Copy
import kotlin.math.roundToLong

@Composable
fun InvestmentsScreen(
    viewModel: VeloraViewModel,
    onOpenInvestmentIntelligence: () -> Unit = {},
    isMutualFundSwitchActive: Boolean = false,
    onOpenMutualFundSwitch: ((MutualFundHoldingEntity) -> Unit)? = null
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy140 = v140Copy(language)
    val isIndonesian = language == AppLanguage.ID
    val locale = remember(language) { localeFor(language) }

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Overview, 1: Stocks, 2: Funds, 3: Ledger
    var selectedTimeframe by remember { mutableStateOf(PerformanceTimeframe.ALL) }
    var ledgerFilter by remember { mutableIntStateOf(0) } // 0: All, 1: Stock, 2: Fund, 3: Dividends

    val stocks by viewModel.stocks.collectAsState()
    val allStocks by viewModel.allStocks.collectAsState()
    val funds by viewModel.funds.collectAsState()
    val allFunds by viewModel.allFunds.collectAsState()
    val ledger by viewModel.ledger.collectAsState()
    val snapshots by viewModel.snapshots.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()
    val stockSummary by viewModel.stockSummary.collectAsState()
    val fundSummary by viewModel.fundSummary.collectAsState()
    val allocationData by viewModel.allocationData.collectAsState()
    val advancedIntel by viewModel.advancedInvestmentIntelligence.collectAsState()
    val marketSyncEnabled by viewModel.marketSyncEnabled.collectAsState()
    val lastSyncMillis by viewModel.lastMarketSyncMillis.collectAsState()
    val lastSyncStatus by viewModel.lastMarketSyncStatus.collectAsState()
    val lastFundSyncMillis by viewModel.lastFundSyncMillis.collectAsState()
    val lastFundSyncMessage by viewModel.lastFundSyncMessage.collectAsState()
    val isSyncing by viewModel.isSyncingMarket.collectAsState()
    val fundSyncDiagnostics by viewModel.fundSyncDiagnostics.collectAsState()
    val directoryEntries by viewModel.fundDirectoryEntries.collectAsState()
    val fundDirectoryUpdatedAtMillis by viewModel.fundDirectoryUpdatedAtMillis.collectAsState()
    val isFetchingDirectory by viewModel.isFetchingFundDirectory.collectAsState()
    val stockDirectoryEntries by viewModel.stockDirectoryEntries.collectAsState()
    val stockDirectoryUpdatedAtMillis by viewModel.stockDirectoryUpdatedAtMillis.collectAsState()
    val isFetchingStockDirectory by viewModel.isFetchingStockDirectory.collectAsState()
    val pendingSwitches by viewModel.pendingSwitches.collectAsState()
    val pendingReservedByFund by viewModel.pendingReservedUnitsByFundId.collectAsState()

    // VELORA 2.0 (#11-#14) State
    val copy200 = remember(language) { v200Copy(language) }
    val availableBrokerTags by viewModel.v2.availableBrokerTags.collectAsState()
    val selectedBrokerTag by viewModel.v2.selectedBrokerTag.collectAsState()
    val allocationReport by viewModel.v2.allocationReport.collectAsState()
    val targetAllocations by viewModel.v2.targetAllocations.collectAsState()
    val dividendCalendar by viewModel.v2.dividendCalendar.collectAsState()
    val journalSummary by viewModel.v2.journalSummary.collectAsState()

    val (filteredStocksByBroker, filteredFundsByBroker, filteredLedgerByBroker) = remember(
        selectedBrokerTag, stocks, funds, ledger
    ) {
        InvestmentIntelEngines2.filterByBrokerTag(selectedBrokerTag, stocks, funds, ledger)
    }
    val activeStockSummary = remember(selectedBrokerTag, filteredStocksByBroker, stockSummary) {
        if (selectedBrokerTag.isNullOrBlank()) stockSummary
        else InvestmentAccountingEngine.summarizeStockPortfolio(filteredStocksByBroker)
    }
    val activeFundSummary = remember(selectedBrokerTag, filteredFundsByBroker, fundSummary) {
        if (selectedBrokerTag.isNullOrBlank()) fundSummary
        else InvestmentAccountingEngine.summarizeMutualFundPortfolio(filteredFundsByBroker)
    }
    val activeAllocationData = remember(selectedBrokerTag, filteredStocksByBroker, filteredFundsByBroker, allocationData) {
        if (selectedBrokerTag.isNullOrBlank()) allocationData
        else PortfolioAnalyticsEngine.calculateAllocation(filteredStocksByBroker, filteredFundsByBroker)
    }
    val activeAllocationReport = remember(selectedBrokerTag, filteredStocksByBroker, filteredFundsByBroker, allocationReport, targetAllocations) {
        if (selectedBrokerTag.isNullOrBlank()) allocationReport
        else InvestmentIntelEngines2.analyzeAllocationAndRebalance(
            filteredStocksByBroker,
            filteredFundsByBroker,
            targetAllocations
        )
    }

    var showTargetAllocationDialog by remember { mutableStateOf(false) }
    var showAddCorporateActionDialog by remember { mutableStateOf(false) }
    var showAddJournalDialog by remember { mutableStateOf(false) }

    // Quick Edit / Detail States
    var stockToUpdatePrice by remember { mutableStateOf<StockHoldingEntity?>(null) }
    var fundToUpdateNav by remember { mutableStateOf<MutualFundHoldingEntity?>(null) }
    var selectedStockIdForDetail by remember { mutableStateOf<Long?>(null) }
    var selectedFundIdForDetail by remember { mutableStateOf<Long?>(null) }
    var ledgerToEdit by remember { mutableStateOf<InvestmentTransactionEntity?>(null) }
    var ledgerToDelete by remember { mutableStateOf<InvestmentTransactionEntity?>(null) }

    // Shortcut Buy/Sell/Switch dialogs opened from inside detail views & pending queue
    var buyShortcutStock by remember { mutableStateOf<StockHoldingEntity?>(null) }
    var buyShortcutFund by remember { mutableStateOf<MutualFundHoldingEntity?>(null) }
    var sellShortcutStock by remember { mutableStateOf<StockHoldingEntity?>(null) }
    var sellShortcutFund by remember { mutableStateOf<MutualFundHoldingEntity?>(null) }
    var switchShortcutFund by remember { mutableStateOf<MutualFundHoldingEntity?>(null) }
    var pendingSwitchToSettle by remember { mutableStateOf<PendingSwitchPairUi?>(null) }
    var pendingSwitchToCancel by remember { mutableStateOf<PendingSwitchPairUi?>(null) }
    var switchGroupToReverse by remember { mutableStateOf<Pair<String, String>?>(null) }

    // SAF CSV Mutual Fund NAV Import Launcher
    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                if (text.isNotBlank()) {
                    viewModel.importMutualFundNavCsv(text)
                }
            } catch (e: Exception) {
                viewModel.showToast(strings.fileReadErrorToast(e.message ?: "-"))
            }
        }
    }

    // SAF Portfolio Export Launcher
    var pendingExportFormat by remember { mutableStateOf<String?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null && pendingExportFormat != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    when (pendingExportFormat) {
                        "STOCK_PDF" -> PortfolioReportExporter.generateStockPdf(os, allStocks, ledger, isIndonesian = isIndonesian)
                        "STOCK_XLSX" -> PortfolioReportExporter.generateStockXlsx(os, allStocks, ledger, isIndonesian = isIndonesian)
                        "STOCK_CSV" -> os.write(PortfolioReportExporter.generateStockCsv(allStocks, ledger, isIndonesian = isIndonesian).toByteArray())
                        "FUND_PDF" -> PortfolioReportExporter.generateMutualFundPdf(os, allFunds, ledger, isIndonesian = isIndonesian)
                        "FUND_XLSX" -> PortfolioReportExporter.generateMutualFundXlsx(os, allFunds, ledger, isIndonesian = isIndonesian)
                        "FUND_CSV" -> os.write(PortfolioReportExporter.generateMutualFundCsv(allFunds, ledger, isIndonesian = isIndonesian).toByteArray())
                    }
                    os.flush()
                }
                viewModel.showToast(strings.exportSuccessToast)
            } catch (e: Exception) {
                viewModel.showToast(strings.exportErrorToast(e.message ?: "-"))
            } finally {
                pendingExportFormat = null
            }
        }
    }

    val performanceSeries = remember(selectedTimeframe, filteredStocksByBroker, filteredFundsByBroker, filteredLedgerByBroker, snapshots) {
        PortfolioAnalyticsEngine.buildPerformanceSeries(
            timeframe = selectedTimeframe,
            stocks = filteredStocksByBroker,
            funds = filteredFundsByBroker,
            ledger = filteredLedgerByBroker,
            snapshots = snapshots
        )
    }

    fun mask(amount: Long): String = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(amount)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .veloraContentWidth()
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.investmentPortfolio,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                IconButton(
                    onClick = { viewModel.syncMarketPricesNow() },
                    enabled = !isSyncing,
                    modifier = Modifier.size(48.dp).testTag("investments_sync_button")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            Icons.Default.Sync,
                            contentDescription = strings.syncPricesDesc,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            VeloraSegmentedBar(
                options = listOf(strings.tabOverview, strings.tabStocks, strings.tabFunds, strings.tabLedger),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                itemTags = listOf("invest_tab_overview", "invest_tab_stocks", "invest_tab_funds", "invest_tab_ledger")
            )

            if (availableBrokerTags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                VeloraPillScrollRow {
                    VeloraFilterPill(
                        label = "${copy200.brokerTagFilterLabel}: ${strings.filterAll}",
                        selected = selectedBrokerTag == null,
                        onClick = { viewModel.v2.setSelectedBrokerTag(null) },
                        modifier = Modifier.testTag("broker_filter_all")
                    )
                    availableBrokerTags.forEach { tag ->
                        VeloraFilterPill(
                            label = tag,
                            selected = selectedBrokerTag == tag,
                            onClick = { viewModel.v2.setSelectedBrokerTag(if (selectedBrokerTag == tag) null else tag) },
                            accentColor = ElectricCyan,
                            modifier = Modifier.testTag("broker_filter_$tag")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (selectedTab) {
                0 -> {
                    // OVERVIEW TAB
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            CombinedPortfolioHeroCard(
                                stockSummary = activeStockSummary,
                                fundSummary = activeFundSummary,
                                hideBalance = hideBalance,
                                marketSyncEnabled = marketSyncEnabled,
                                lastSyncMillis = lastSyncMillis,
                                lastSyncStatus = lastSyncStatus
                            )
                        }

                        // v1.4.0 Investment Intelligence Entry Banner
                        item {
                            VeloraCard(
                                onClick = onOpenInvestmentIntelligence,
                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.36f),
                                modifier = Modifier.testTag("investments_intel_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = copy140.investmentIntelTitle,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = copy140.investmentIntelTitle,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            val xirrSummary = advancedIntel.xirrPercent?.let {
                                                "XIRR: ${String.format(Locale.US, "%+.2f", it)}% • ${advancedIntel.concentrationLevel.localizedLabel(language)}"
                                            } ?: "${copy140.xirrInsufficientLabel} • ${advancedIntel.concentrationLevel.localizedLabel(language)}"
                                            Text(
                                                text = xirrSummary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = copy140.wealthHubOpenBtn,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        item {
                            InvestmentAllocationCard(
                                allocation = activeAllocationData,
                                hideBalance = hideBalance
                            )
                        }

                        // #12 Target Allocation & Rebalancing Card
                        item {
                            TargetRebalanceCard(
                                report = activeAllocationReport,
                                hideBalance = hideBalance,
                                isIndonesian = isIndonesian,
                                onEditTarget = { showTargetAllocationDialog = true }
                            )
                        }

                        item {
                            InvestmentPerformanceCard(
                                series = performanceSeries,
                                selectedTimeframe = selectedTimeframe,
                                onSelectTimeframe = { selectedTimeframe = it },
                                hideBalance = hideBalance
                            )
                        }

                        // #13 Dividend & Corporate Action Calendar
                        item {
                            CorporateActionCalendarCard(
                                calendar = dividendCalendar,
                                hideBalance = hideBalance,
                                isIndonesian = isIndonesian,
                                locale = locale,
                                onAddAction = { showAddCorporateActionDialog = true },
                                onDeleteAction = { id -> viewModel.v2.deleteCorporateAction(id) }
                            )
                        }

                        // #14 Investment Journal
                        item {
                            InvestmentJournalCard(
                                journal = journalSummary,
                                isIndonesian = isIndonesian,
                                locale = locale,
                                onAddEntry = { showAddJournalDialog = true },
                                onDeleteEntry = { id -> viewModel.v2.deleteJournalEntry(id) }
                            )
                        }

                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }

                1 -> {
                    // STOCKS TAB
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            StockSummaryDashboardCard(summary = activeStockSummary, hideBalance = hideBalance)
                        }

                        item {
                            PortfolioExportStrip(
                                title = strings.exportStockPortfolio,
                                accentColor = VeloraGold,
                                onPdf = {
                                    pendingExportFormat = "STOCK_PDF"
                                    exportLauncher.launch("VELORA_StockPortfolio_${System.currentTimeMillis()}.pdf")
                                },
                                onXlsx = {
                                    pendingExportFormat = "STOCK_XLSX"
                                    exportLauncher.launch("VELORA_StockPortfolio_${System.currentTimeMillis()}.xlsx")
                                },
                                onCsv = {
                                    pendingExportFormat = "STOCK_CSV"
                                    exportLauncher.launch("VELORA_StockPortfolio_${System.currentTimeMillis()}.csv")
                                }
                            )
                        }

                        if (filteredStocksByBroker.isEmpty()) {
                            item {
                                VeloraEmptyState(
                                    icon = Icons.Default.ShowChart,
                                    title = strings.stocksShort,
                                    description = strings.emptyStocksHint
                                )
                            }
                        } else {
                            items(filteredStocksByBroker, key = { it.id }) { stock ->
                                StockHoldingCard(
                                    stock = stock,
                                    hideBalance = hideBalance,
                                    onCardClick = { selectedStockIdForDetail = stock.id },
                                    onUpdatePriceClick = { stockToUpdatePrice = stock }
                                )
                            }
                        }
                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }

                2 -> {
                    // MUTUAL FUNDS TAB
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            MutualFundSummaryDashboardCard(
                                summary = activeFundSummary,
                                hideBalance = hideBalance,
                                lastFundSyncMillis = lastFundSyncMillis,
                                lastFundSyncMessage = lastFundSyncMessage,
                                locale = locale
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.syncMarketPricesNow() },
                                    enabled = !isSyncing,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("funds_sync_now_button")
                                ) {
                                    if (isSyncing) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ElectricCyan)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Sync,
                                            contentDescription = null,
                                            tint = ElectricCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = copy140.fundSyncSingleFundAction,
                                        color = ElectricCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = { importCsvLauncher.launch(arrayOf("text/*", "application/*")) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("funds_import_csv_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.UploadFile,
                                        contentDescription = null,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = copy140.fundSyncImportCsvBtn,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        item {
                            PortfolioExportStrip(
                                title = strings.exportFundPortfolio,
                                accentColor = ElectricCyan,
                                onPdf = {
                                    pendingExportFormat = "FUND_PDF"
                                    exportLauncher.launch("VELORA_MutualFundPortfolio_${System.currentTimeMillis()}.pdf")
                                },
                                onXlsx = {
                                    pendingExportFormat = "FUND_XLSX"
                                    exportLauncher.launch("VELORA_MutualFundPortfolio_${System.currentTimeMillis()}.xlsx")
                                },
                                onCsv = {
                                    pendingExportFormat = "FUND_CSV"
                                    exportLauncher.launch("VELORA_MutualFundPortfolio_${System.currentTimeMillis()}.csv")
                                }
                            )
                        }

                        if (pendingSwitches.isNotEmpty()) {
                            item {
                                PendingSwitchesSection(
                                    pendingSwitches = pendingSwitches,
                                    onConfirmSettlement = { pair -> pendingSwitchToSettle = pair },
                                    onCancelPending = { pair -> pendingSwitchToCancel = pair }
                                )
                            }
                        }

                        if (filteredFundsByBroker.isEmpty()) {
                            item {
                                VeloraEmptyState(
                                    icon = Icons.Default.ShowChart,
                                    title = strings.mutualFundsShort,
                                    description = strings.emptyFundsHint,
                                    accentColor = ElectricCyan
                                )
                            }
                        } else {
                            items(filteredFundsByBroker, key = { it.id }) { fund ->
                                MutualFundHoldingCard(
                                    fund = fund,
                                    hideBalance = hideBalance,
                                    onCardClick = { selectedFundIdForDetail = fund.id },
                                    onUpdateNavClick = { fundToUpdateNav = fund }
                                )
                            }
                        }
                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }

                3 -> {
                    // LEDGER TAB
                    val filteredLedger = remember(filteredLedgerByBroker, ledgerFilter) {
                        when (ledgerFilter) {
                            1 -> filteredLedgerByBroker.filter { it.assetType == AssetType.STOCK }
                            2 -> filteredLedgerByBroker.filter { it.assetType == AssetType.MUTUAL_FUND }
                            3 -> filteredLedgerByBroker.filter {
                                it.actionType == InvestmentAction.DIVIDEND_CASH ||
                                    it.actionType == InvestmentAction.DIVIDEND_REINVESTMENT
                            }
                            else -> filteredLedgerByBroker
                        }
                    }

                    VeloraPillScrollRow {
                        VeloraFilterPill(
                            label = strings.filterAll,
                            selected = ledgerFilter == 0,
                            onClick = { ledgerFilter = 0 }
                        )
                        VeloraFilterPill(
                            label = strings.stocksShort,
                            selected = ledgerFilter == 1,
                            onClick = { ledgerFilter = 1 }
                        )
                        VeloraFilterPill(
                            label = strings.mutualFundsShort,
                            selected = ledgerFilter == 2,
                            onClick = { ledgerFilter = 2 }
                        )
                        VeloraFilterPill(
                            label = strings.filterDividends,
                            selected = ledgerFilter == 3,
                            onClick = { ledgerFilter = 3 }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (filteredLedger.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            VeloraEmptyState(
                                icon = Icons.Default.ShowChart,
                                title = strings.tabLedger,
                                description = strings.emptyLedgerHint
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredLedger, key = { it.id }) { item ->
                                val matchingPendingPair = item.switchGroupUuid?.let { gid ->
                                    pendingSwitches.firstOrNull { it.switchGroupUuid == gid }
                                }
                                EditableLedgerEntryCard(
                                    item = item,
                                    hideBalance = hideBalance,
                                    onEdit = { if (!item.isSwitchRelated()) ledgerToEdit = item },
                                    onDelete = { if (!item.isSwitchRelated()) ledgerToDelete = item },
                                    onReverseSwitch = { tx ->
                                        tx.switchGroupUuid?.let { gid ->
                                            val label = tx.linkedAssetName?.takeIf { it.isNotBlank() }?.let { "${tx.tickerOrName} ↔ $it" }
                                                ?: tx.tickerOrName
                                            switchGroupToReverse = gid to label
                                        }
                                    },
                                    onConfirmPendingSwitch = matchingPendingPair?.let { pair -> { pendingSwitchToSettle = pair } },
                                    onCancelPendingSwitch = matchingPendingPair?.let { pair -> { pendingSwitchToCancel = pair } }
                                )
                            }
                            item { Spacer(modifier = Modifier.height(80.dp)) }
                        }
                    }
                }
            }
        }
    }

    // Detail Dialog: Stock
    selectedStockIdForDetail?.let { stockId ->
        val stock = allStocks.find { it.id == stockId }
        if (stock != null) {
            val stockLedger = ledger.filter { it.assetType == AssetType.STOCK && it.assetId == stockId }
            StockDetailDialog(
                stock = stock,
                ledgerEntries = stockLedger,
                accounts = accounts,
                hideBalance = hideBalance,
                onDismiss = { selectedStockIdForDetail = null },
                onUpdatePrice = { newPrice -> viewModel.updateStockMarketPrice(stock.id, newPrice) },
                onBuyMore = { buyShortcutStock = stock },
                onSell = { sellShortcutStock = stock },
                onRecordDividend = { dps, shares, totalOverride, dateMillis, destAccId, notes, onComplete ->
                    viewModel.recordStockDividend(
                        stockId = stock.id,
                        dividendPerShare = dps,
                        eligibleShares = shares,
                        totalDividendOverride = totalOverride,
                        dateMillis = dateMillis,
                        destinationAccountId = destAccId,
                        notes = notes,
                        onResult = onComplete
                    )
                },
                onEditLedger = { updated, onComplete -> viewModel.editInvestmentTransaction(updated, onComplete) },
                onDeleteLedger = { ledgerId, onComplete -> viewModel.deleteInvestmentTransaction(ledgerId, onComplete) },
                onUploadLogo = { uri, onComplete -> viewModel.uploadStockLogo(stock.id, uri, onComplete) },
                onRemoveLogo = { onComplete -> viewModel.removeStockLogo(stock.id, onComplete) }
            )
        }
    }

    // Detail Dialog: Mutual Fund (with Product/ISIN Mapper, Directory Search & Dividend Reinvestment)
    if (!isMutualFundSwitchActive && switchShortcutFund == null) {
        selectedFundIdForDetail?.let { fundId ->
            val fund = allFunds.find { it.id == fundId }
            if (fund != null) {
                val fundLedger = ledger.filter { it.assetType == AssetType.MUTUAL_FUND && it.assetId == fundId }
                val reservedForFund = pendingReservedByFund[fundId] ?: 0.0
                val pendingForFund = pendingSwitches.filter {
                    it.switchOutLeg.assetId == fundId || it.switchInLeg.assetId == fundId
                }
                MutualFundDetailDialog(
                    fund = fund,
                    ledgerEntries = fundLedger,
                    hideBalance = hideBalance,
                    directoryEntries = directoryEntries,
                    isFetchingDirectory = isFetchingDirectory,
                    onFetchDirectory = { viewModel.fetchMutualFundDirectory() },
                    onSaveIdentifiers = { prodCode, isin, providerId, onComplete ->
                        viewModel.updateMutualFundIdentifiers(
                            fundId = fund.id,
                            productCode = prodCode,
                            isinCode = isin,
                            externalProviderId = providerId,
                            onComplete = onComplete
                        )
                    },
                    onConfirmFundMatch = { matchedEntry, onComplete ->
                        viewModel.confirmMutualFundDirectoryMatch(fund.id, matchedEntry, onComplete)
                    },
                    isSyncing = isSyncing,
                    onSyncFund = { viewModel.syncSingleMutualFund(fund.id) },
                    reservedPendingUnits = reservedForFund,
                    pendingSwitchesForFund = pendingForFund,
                    onSwitch = {
                        if (onOpenMutualFundSwitch != null) {
                            onOpenMutualFundSwitch(fund)
                        } else {
                            switchShortcutFund = fund
                        }
                    },
                    onConfirmPendingSwitch = { pair -> pendingSwitchToSettle = pair },
                    onCancelPendingSwitch = { pair -> pendingSwitchToCancel = pair },
                    onReverseSettledSwitch = { gid, label -> switchGroupToReverse = gid to label },
                    onDismiss = { selectedFundIdForDetail = null },
                    onUpdateNav = { newNav -> viewModel.updateFundMarketNav(fund.id, newNav) },
                    onBuyMore = { buyShortcutFund = fund },
                    onSell = { sellShortcutFund = fund },
                    onRecordDistribution = { distAmount, navAtDist, dateMillis, notes, onComplete ->
                        viewModel.recordMutualFundDistribution(
                            fundId = fund.id,
                            distributionAmount = distAmount,
                            navAtDistribution = navAtDist,
                            dateMillis = dateMillis,
                            notes = notes,
                            onResult = onComplete
                        )
                    },
                    onEditLedger = { updated, onComplete -> viewModel.editInvestmentTransaction(updated, onComplete) },
                    onDeleteLedger = { ledgerId, onComplete -> viewModel.deleteInvestmentTransaction(ledgerId, onComplete) },
                    onUploadLogo = { uri, onComplete -> viewModel.uploadMutualFundLogo(fund.id, uri, onComplete) },
                    onRemoveLogo = { onComplete -> viewModel.removeMutualFundLogo(fund.id, onComplete) },
                    syncAttempts = fundSyncDiagnostics[fund.id].orEmpty()
                )
            }
        }
    }

    // Luxury Dialog for Updating Stock Price
    stockToUpdatePrice?.let { stock ->
        var newPriceStr by remember { mutableStateOf(stock.currentMarketPrice.toString()) }
        VeloraLuxuryDialog(
            onDismissRequest = { stockToUpdatePrice = null },
            title = strings.updatePriceTitle(stock.ticker),
            headerIcon = Icons.Default.Edit,
            confirmText = strings.save,
            onConfirm = {
                val newPrice = newPriceStr.toLongOrNull() ?: stock.currentMarketPrice
                if (newPrice > 0L) {
                    viewModel.updateStockMarketPrice(stock.id, newPrice)
                    stockToUpdatePrice = null
                }
            },
            dismissText = strings.cancel,
            onDismissAction = { stockToUpdatePrice = null }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.enterLatestSharePrice, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = newPriceStr,
                    onValueChange = { newPriceStr = it.filter { ch -> ch.isDigit() } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text(strings.latestPriceInputLabel) },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    // Luxury Dialog for Updating Mutual Fund NAV
    fundToUpdateNav?.let { fund ->
        var newNavStr by remember { mutableStateOf(fund.currentNav.toString()) }
        VeloraLuxuryDialog(
            onDismissRequest = { fundToUpdateNav = null },
            title = strings.updateNavTitle(fund.fundName),
            headerIcon = Icons.Default.Edit,
            headerTint = ElectricCyan,
            confirmText = strings.save,
            onConfirm = {
                val newNav = LocaleNumberParser.parseDoubleAmount(newNavStr) ?: fund.currentNav
                if (newNav > 0.0) {
                    viewModel.updateFundMarketNav(fund.id, newNav)
                    fundToUpdateNav = null
                }
            },
            dismissText = strings.cancel,
            onDismissAction = { fundToUpdateNav = null }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.enterLatestNav, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = newNavStr,
                    onValueChange = { newNavStr = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    label = { Text(strings.navPerUnitLabel) },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    // Shortcut Buy/Sell from Detail Dialogs
    buyShortcutStock?.let { stk ->
        BuyInvestmentDialog(
            accounts = accounts,
            initialTab = 0,
            initialStockTicker = stk.ticker,
            initialStockCompany = stk.companyName,
            stockDirectoryEntries = stockDirectoryEntries,
            isFetchingStockDirectory = isFetchingStockDirectory,
            stockDirectoryUpdatedAtMillis = stockDirectoryUpdatedAtMillis,
            onFetchStockDirectory = { viewModel.fetchStockDirectory() },
            onSearchRemoteStocks = { q -> viewModel.searchRemoteIdxStocks(q) },
            onLookupLiveStockPrice = { t, cb -> viewModel.lookupLiveStockPrice(t, cb) },
            onDismiss = { buyShortcutStock = null },
            onConfirmStock = { ticker, company, lots, price, fee, accId, onComplete ->
                viewModel.buyStock(ticker, company, lots, price, fee, System.currentTimeMillis(), accId, null) { ok, err ->
                    onComplete(ok, err)
                    if (ok) buyShortcutStock = null
                }
            },
            onConfirmStockWithExchange = { ticker, company, exch, lots, price, fee, accId, onComplete ->
                viewModel.buyStock(ticker, company, lots, price, fee, System.currentTimeMillis(), accId, null, exchange = exch) { ok, err ->
                    onComplete(ok, err)
                    if (ok) buyShortcutStock = null
                }
            },
            onConfirmFund = { name, manager, type, units, nav, fee, accId, onComplete ->
                viewModel.buyMutualFund(name, manager, type, units, nav, fee, System.currentTimeMillis(), accId, null) { ok, err ->
                    onComplete(ok, err)
                    if (ok) buyShortcutStock = null
                }
            }
        )
    }

    buyShortcutFund?.let { fnd ->
        BuyInvestmentDialog(
            accounts = accounts,
            initialTab = 1,
            initialFundName = fnd.fundName,
            initialFundManager = fnd.fundManager,
            initialFundType = fnd.fundType,
            directoryEntries = directoryEntries,
            isFetchingDirectory = isFetchingDirectory,
            fundDirectoryUpdatedAtMillis = fundDirectoryUpdatedAtMillis,
            onFetchDirectory = { viewModel.fetchMutualFundDirectory() },
            stockDirectoryEntries = stockDirectoryEntries,
            isFetchingStockDirectory = isFetchingStockDirectory,
            stockDirectoryUpdatedAtMillis = stockDirectoryUpdatedAtMillis,
            onFetchStockDirectory = { viewModel.fetchStockDirectory() },
            onSearchRemoteStocks = { q -> viewModel.searchRemoteIdxStocks(q) },
            onLookupLiveStockPrice = { t, cb -> viewModel.lookupLiveStockPrice(t, cb) },
            onDismiss = { buyShortcutFund = null },
            onConfirmStock = { ticker, company, lots, price, fee, accId, onComplete ->
                viewModel.buyStock(ticker, company, lots, price, fee, System.currentTimeMillis(), accId, null) { ok, err ->
                    onComplete(ok, err)
                    if (ok) buyShortcutFund = null
                }
            },
            onConfirmFund = { name, manager, type, units, nav, fee, accId, onComplete ->
                viewModel.buyMutualFund(name, manager, type, units, nav, fee, System.currentTimeMillis(), accId, null) { ok, err ->
                    onComplete(ok, err)
                    if (ok) buyShortcutFund = null
                }
            },
            onConfirmFundFull = { name, manager, type, units, nav, fee, accId, prodCode, isin, extId, curr, ojkName, valDateMs, onComplete ->
                viewModel.buyMutualFund(
                    fundName = name,
                    manager = manager,
                    type = type,
                    units = units,
                    nav = nav,
                    fee = fee,
                    dateMillis = System.currentTimeMillis(),
                    sourceAccountId = accId,
                    notes = null,
                    productCode = prodCode,
                    isinCode = isin,
                    externalProviderId = extId,
                    currency = curr,
                    ojkName = ojkName,
                    valuationDateMillis = valDateMs
                ) { ok, err ->
                    onComplete(ok, err)
                    if (ok) buyShortcutFund = null
                }
            }
        )
    }

    sellShortcutStock?.let { stk ->
        SellInvestmentDialog(
            stocks = stocks,
            funds = funds,
            accounts = accounts,
            initialTab = 0,
            preselectedStockId = stk.id,
            onDismiss = { sellShortcutStock = null },
            onConfirmStockSell = { sId, lots, price, fee, destAccId, onComplete ->
                viewModel.sellStock(sId, lots, price, fee, System.currentTimeMillis(), destAccId, null) { ok, err ->
                    onComplete(ok, err)
                    if (ok) sellShortcutStock = null
                }
            },
            onConfirmFundSell = { fId, units, nav, fee, destAccId, onComplete ->
                viewModel.sellMutualFund(fId, units, nav, fee, System.currentTimeMillis(), destAccId, null) { ok, err ->
                    onComplete(ok, err)
                    if (ok) sellShortcutStock = null
                }
            }
        )
    }

    sellShortcutFund?.let { fnd ->
        SellInvestmentDialog(
            stocks = stocks,
            funds = funds,
            accounts = accounts,
            initialTab = 1,
            preselectedFundId = fnd.id,
            onDismiss = { sellShortcutFund = null },
            onConfirmStockSell = { sId, lots, price, fee, destAccId, onComplete ->
                viewModel.sellStock(sId, lots, price, fee, System.currentTimeMillis(), destAccId, null) { ok, err ->
                    onComplete(ok, err)
                    if (ok) sellShortcutFund = null
                }
            },
            onConfirmFundSell = { fId, units, nav, fee, destAccId, onComplete ->
                viewModel.sellMutualFund(fId, units, nav, fee, System.currentTimeMillis(), destAccId, null) { ok, err ->
                    onComplete(ok, err)
                    if (ok) sellShortcutFund = null
                }
            }
        )
    }

    // Ledger Tab Edit & Delete Dialogs
    ledgerToEdit?.let { entry ->
        EditInvestmentTransactionDialog(
            entry = entry,
            onDismiss = { ledgerToEdit = null },
            onConfirm = { updated, onComplete ->
                viewModel.editInvestmentTransaction(updated) { ok, err ->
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
                viewModel.deleteInvestmentTransaction(entry.id) { ok, _ ->
                    if (ok) ledgerToDelete = null
                }
            }
        )
    }

    // Mutual Fund Switching Sheet & Lifecycle Dialogs (v1.4.6)
    switchShortcutFund?.let { srcFund ->
        val reservedUnits = pendingReservedByFund[srcFund.id] ?: 0.0
        val availableUnits = (srcFund.totalUnits - reservedUnits).coerceAtLeast(0.0)
        MutualFundSwitchingSheet(
            sourceFund = srcFund,
            availableUnits = availableUnits,
            reservedPendingUnits = reservedUnits,
            allFunds = allFunds,
            directoryEntries = directoryEntries,
            isFetchingDirectory = isFetchingDirectory,
            onFetchDirectory = { viewModel.fetchMutualFundDirectory() },
            onDismiss = { switchShortcutFund = null },
            onSubmitPendingSwitch = { destName, destManager, destType, unitsToSwitch, estSrcNav, estDstNav, estFee, srcValMs, dstValMs, notes, dirEntry, onComplete ->
                viewModel.submitPendingMutualFundSwitch(
                    sourceFundId = srcFund.id,
                    destFundName = destName,
                    destFundManager = destManager,
                    destFundType = destType,
                    unitsToSwitch = unitsToSwitch,
                    estimatedSourceNav = estSrcNav,
                    estimatedDestNav = estDstNav,
                    estimatedFee = estFee,
                    sourceValuationDateMillis = srcValMs,
                    destValuationDateMillis = dstValMs,
                    notes = notes,
                    destDirectoryEntry = dirEntry
                ) { ok, err ->
                    onComplete(ok, err)
                    if (ok) switchShortcutFund = null
                }
            }
        )
    }

    pendingSwitchToSettle?.let { pair ->
        val srcFund = allFunds.find { it.id == pair.switchOutLeg.assetId }
        val dstFund = allFunds.find { it.id == pair.switchInLeg.assetId }
        ConfirmSwitchSettlementDialog(
            pair = pair,
            sourceFund = srcFund,
            destFund = dstFund,
            onDismiss = { pendingSwitchToSettle = null },
            onConfirm = { srcNav, fee, dstNav, unitsOverride, settledMs, srcValMs, dstValMs, notes, onComplete ->
                viewModel.confirmPendingMutualFundSwitch(
                    switchGroupUuid = pair.switchGroupUuid,
                    confirmedSourceNav = srcNav,
                    confirmedFee = fee,
                    confirmedDestNav = dstNav,
                    confirmedDestUnitsOverride = unitsOverride,
                    settlementTimestampMillis = settledMs,
                    sourceValuationDateMillis = srcValMs,
                    destValuationDateMillis = dstValMs,
                    notes = notes
                ) { ok, err ->
                    onComplete(ok, err)
                    if (ok) pendingSwitchToSettle = null
                }
            }
        )
    }

    pendingSwitchToCancel?.let { pair ->
        CancelPendingSwitchDialog(
            pair = pair,
            onDismiss = { pendingSwitchToCancel = null },
            onConfirmCancel = { onComplete ->
                viewModel.cancelPendingMutualFundSwitch(pair.switchGroupUuid) { ok, err ->
                    onComplete(ok, err)
                    if (ok) pendingSwitchToCancel = null
                }
            }
        )
    }

    switchGroupToReverse?.let { (gid, label) ->
        SwitchReversalDialog(
            switchGroupUuid = gid,
            sourceOrDestLabel = label,
            onCheckEligibility = { uuid, cb ->
                viewModel.checkSwitchReversalEligibility(uuid, cb)
            },
            onDismiss = { switchGroupToReverse = null },
            onConfirmReverse = { onComplete ->
                viewModel.reverseSettledMutualFundSwitch(gid) { ok, err ->
                    onComplete(ok, err)
                    if (ok) switchGroupToReverse = null
                }
            }
        )
    }

    if (showTargetAllocationDialog) {
        TargetAllocationEditDialog(
            isIndonesian = isIndonesian,
            onDismiss = { showTargetAllocationDialog = false },
            onSave = { classKey, targetPct ->
                viewModel.v2.saveTargetAllocation(classKey, targetPct)
                showTargetAllocationDialog = false
            }
        )
    }

    if (showAddCorporateActionDialog) {
        AddCorporateActionDialog(
            isIndonesian = isIndonesian,
            onDismiss = { showAddCorporateActionDialog = false },
            onSave = { entity ->
                viewModel.v2.upsertCorporateAction(entity)
                showAddCorporateActionDialog = false
            }
        )
    }

    if (showAddJournalDialog) {
        AddInvestmentJournalDialog(
            isIndonesian = isIndonesian,
            onDismiss = { showAddJournalDialog = false },
            onSave = { entry ->
                viewModel.v2.upsertJournalEntry(entry)
                showAddJournalDialog = false
            }
        )
    }
}

@Composable
private fun TargetRebalanceCard(
    report: PortfolioAllocationReport,
    hideBalance: Boolean,
    isIndonesian: Boolean,
    onEditTarget: () -> Unit
) {
    val language = LocalAppLanguage.current
    val copy200 = remember(language) { v200Copy(language) }
    fun mask(v: Long): String = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(v)

    VeloraCard(borderColor = VeloraGold.copy(alpha = 0.36f), modifier = Modifier.testTag("target_rebalance_card")) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VeloraSectionHeader(
                title = copy200.targetAllocationTitle,
                trailing = {
                    OutlinedButton(onClick = onEditTarget, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.PieChart, contentDescription = null, modifier = Modifier.size(16.dp), tint = VeloraGold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isIndonesian) "Atur Target" else "Set Target", color = VeloraGold)
                    }
                }
            )
            if (report.items.isEmpty()) {
                Text(
                    text = if (isIndonesian) "Tambahkan target persentase kelas aset untuk menghitung aksi rebalancing." else "Set asset class target percentages to compute rebalancing suggestions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                report.items.forEach { item ->
                    val label = if (isIndonesian) item.labelId else item.labelEn
                    val actionText = when {
                        item.suggestedDeltaRupiah > 10_000L -> "${copy200.rebalanceActionBuy} ${mask(item.suggestedDeltaRupiah)}"
                        item.suggestedDeltaRupiah < -10_000L -> "${copy200.rebalanceActionTrim} ${mask(-item.suggestedDeltaRupiah)}"
                        else -> copy200.rebalanceOnTarget
                    }
                    val actionColor = when {
                        item.suggestedDeltaRupiah > 10_000L -> EmeraldIncome
                        item.suggestedDeltaRupiah < -10_000L -> AmberLiability
                        else -> ElectricCyan
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                text = "${String.format(Locale.US, "%.1f", item.actualPercent)}% / Target ${String.format(Locale.US, "%.1f", item.targetPercent)}%",
                                style = VeloraNumericSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(actionText, style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold), color = actionColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun CorporateActionCalendarCard(
    calendar: DividendCalendarSummary,
    hideBalance: Boolean,
    isIndonesian: Boolean,
    locale: Locale,
    onAddAction: () -> Unit,
    onDeleteAction: (Long) -> Unit
) {
    val language = LocalAppLanguage.current
    val copy200 = remember(language) { v200Copy(language) }
    val df = remember(locale) { SimpleDateFormat("dd MMM yyyy", locale) }
    fun mask(v: Long): String = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(v)

    VeloraCard(borderColor = ElectricCyan.copy(alpha = 0.36f), modifier = Modifier.testTag("corporate_action_calendar_card")) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VeloraSectionHeader(
                title = copy200.corporateActionCalendarTitle,
                trailing = {
                    OutlinedButton(onClick = onAddAction, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricCyan)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(copy200.addCorporateAction, color = ElectricCyan)
                    }
                }
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "${if (isIndonesian) "Estimasi Dividen Mendatang" else "Est. Upcoming Dividends"}: ${mask(calendar.estimatedUpcomingCashDividends)}",
                    style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldIncome
                )
            }
            if (calendar.upcomingActions.isEmpty()) {
                Text(
                    text = if (isIndonesian) "Belum ada aksi korporasi terjadwal (dividen, cum-date, ex-date, stock split)." else "No scheduled corporate actions yet (dividends, cum/ex dates, splits).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                calendar.upcomingActions.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.action.assetKey} • ${item.action.title}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = "${item.milestoneKind}: ${df.format(Date(item.nextMilestoneDateMillis))}" +
                                    (item.estimatedGrossCashPayout?.let { " • Est ${mask(it)}" } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                        IconButton(onClick = { onDeleteAction(item.action.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = CrimsonExpense)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InvestmentJournalCard(
    journal: InvestmentJournalSummary,
    isIndonesian: Boolean,
    locale: Locale,
    onAddEntry: () -> Unit,
    onDeleteEntry: (Long) -> Unit
) {
    val language = LocalAppLanguage.current
    val copy200 = remember(language) { v200Copy(language) }
    val df = remember(locale) { SimpleDateFormat("dd MMM yy", locale) }

    VeloraCard(borderColor = VeloraGold.copy(alpha = 0.36f), modifier = Modifier.testTag("investment_journal_card")) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VeloraSectionHeader(
                title = copy200.investmentJournalTitle,
                trailing = {
                    OutlinedButton(onClick = onAddEntry, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.Book, contentDescription = null, modifier = Modifier.size(16.dp), tint = VeloraGold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(copy200.addJournalEntry, color = VeloraGold)
                    }
                }
            )
            if (journal.entries.isEmpty()) {
                Text(
                    text = if (isIndonesian) "Catat tesis investasi, skor keyakinan & rencana keluar agar keputusan tetap disiplin." else "Log your investment thesis, conviction score & exit plan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "${journal.totalEntries} ${if (isIndonesian) "catatan" else "entries"} • Avg conviction ${String.format(Locale.US, "%.1f", journal.averageConviction)}/5",
                    style = MaterialTheme.typography.labelSmall,
                    color = VeloraGold
                )
                journal.entries.take(5).forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${entry.assetKey} • ★${entry.convictionScore}/5 • ${entry.emotionTag}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = VeloraGold)
                            Text(entry.thesis, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (entry.exitPlan.isNotBlank()) {
                                Text("Exit: ${entry.exitPlan} • ${df.format(Date(entry.createdAtMillis))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onDeleteEntry(entry.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = CrimsonExpense)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TargetAllocationEditDialog(
    isIndonesian: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Double) -> Unit
) {
    val classes = listOf("STOCK", "EQUITY_FUND", "INDEX_FUND", "SHARIA_FUND", "BALANCED_FUND", "FIXED_INCOME_FUND", "MONEY_MARKET_FUND")
    var selectedClass by remember { mutableStateOf(classes.first()) }
    var pctRaw by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = if (isIndonesian) "Target Alokasi Aset" else "Set Asset Class Target",
        headerIcon = Icons.Default.PieChart,
        confirmText = if (isIndonesian) "Simpan" else "Save",
        confirmEnabled = (pctRaw.toDoubleOrNull() ?: 0.0) in 0.0..100.0 && pctRaw.isNotBlank(),
        onConfirm = { onSave(selectedClass, pctRaw.toDoubleOrNull() ?: 0.0) },
        dismissText = if (isIndonesian) "Batal" else "Cancel",
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(
                    value = selectedClass,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    classes.forEach { c ->
                        DropdownMenuItem(text = { Text(c) }, onClick = { selectedClass = c; expanded = false })
                    }
                }
            }
            OutlinedTextField(
                value = pctRaw,
                onValueChange = { pctRaw = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Target % (0-100)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCorporateActionDialog(
    isIndonesian: Boolean,
    onDismiss: () -> Unit,
    onSave: (CorporateActionEntity) -> Unit
) {
    var assetKey by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var valueRaw by remember { mutableStateOf("") }
    var daysUntil by remember { mutableStateOf("7") }
    var actionType by remember { mutableStateOf(CorporateActionType.CASH_DIVIDEND) }
    var typeExp by remember { mutableStateOf(false) }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = if (isIndonesian) "Catat Aksi Korporasi" else "Add Corporate Action",
        headerIcon = Icons.Default.CalendarMonth,
        headerTint = ElectricCyan,
        confirmText = if (isIndonesian) "Simpan" else "Save",
        confirmEnabled = assetKey.isNotBlank() && title.isNotBlank(),
        onConfirm = {
            val d = (daysUntil.toIntOrNull() ?: 7).coerceAtLeast(0)
            val payMs = System.currentTimeMillis() + d * 86_400_000L
            onSave(
                CorporateActionEntity(
                    assetType = AssetType.STOCK,
                    assetKey = assetKey.trim().uppercase(Locale.US),
                    actionType = actionType,
                    title = title.trim(),
                    cumDateMillis = payMs - 3 * 86_400_000L,
                    exDateMillis = payMs - 2 * 86_400_000L,
                    paymentDateMillis = payMs,
                    valueOrRatio = valueRaw.toDoubleOrNull() ?: 0.0
                )
            )
        },
        dismissText = if (isIndonesian) "Batal" else "Cancel",
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = assetKey,
                onValueChange = { assetKey = it },
                label = { Text("Ticker / Kode Aset (e.g. BBCA)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(if (isIndonesian) "Judul Aksi" else "Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            ExposedDropdownMenuBox(expanded = typeExp, onExpandedChange = { typeExp = it }) {
                OutlinedTextField(
                    value = actionType.name,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExp) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = typeExp, onDismissRequest = { typeExp = false }) {
                    CorporateActionType.entries.forEach { t ->
                        DropdownMenuItem(text = { Text(t.name) }, onClick = { actionType = t; typeExp = false })
                    }
                }
            }
            OutlinedTextField(
                value = valueRaw,
                onValueChange = { valueRaw = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text(if (isIndonesian) "Dividen/Nilai per Unit (Rp)" else "Value / Ratio per Unit") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = daysUntil,
                onValueChange = { daysUntil = it.filter(Char::isDigit) },
                label = { Text(if (isIndonesian) "Hari menuju tanggal bayar" else "Days until payment date") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AddInvestmentJournalDialog(
    isIndonesian: Boolean,
    onDismiss: () -> Unit,
    onSave: (InvestmentJournalEntryEntity) -> Unit
) {
    var assetKey by remember { mutableStateOf("") }
    var thesis by remember { mutableStateOf("") }
    var convictionRaw by remember { mutableStateOf("4") }
    var emotion by remember { mutableStateOf("DISCIPLINED") }
    var exitPlan by remember { mutableStateOf("") }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = if (isIndonesian) "Tulis Jurnal Investasi" else "New Investment Journal Entry",
        headerIcon = Icons.Default.Book,
        confirmText = if (isIndonesian) "Simpan" else "Save",
        confirmEnabled = assetKey.isNotBlank() && thesis.isNotBlank(),
        onConfirm = {
            onSave(
                InvestmentJournalEntryEntity(
                    assetType = AssetType.STOCK,
                    assetKey = assetKey.trim().uppercase(Locale.US),
                    thesis = thesis.trim(),
                    convictionScore = (convictionRaw.toIntOrNull() ?: 3).coerceIn(1, 5),
                    emotionTag = emotion.trim().ifBlank { "DISCIPLINED" },
                    exitPlan = exitPlan.trim()
                )
            )
        },
        dismissText = if (isIndonesian) "Batal" else "Cancel",
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = assetKey,
                onValueChange = { assetKey = it },
                label = { Text("Asset Ticker / Fund") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = thesis,
                onValueChange = { thesis = it },
                label = { Text(if (isIndonesian) "Tesis & Alasan Beli/Jual" else "Investment Thesis") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = convictionRaw,
                onValueChange = { convictionRaw = it.filter(Char::isDigit) },
                label = { Text("Conviction Score (1-5)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = emotion,
                onValueChange = { emotion = it },
                label = { Text(if (isIndonesian) "Kondisi Emosi (e.g. DISCIPLINED)" else "Emotion Tag") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = exitPlan,
                onValueChange = { exitPlan = it },
                label = { Text(if (isIndonesian) "Rencana Exit / Target Harga" else "Exit Plan") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CombinedPortfolioHeroCard(
    stockSummary: StockPortfolioSummary,
    fundSummary: MutualFundPortfolioSummary,
    hideBalance: Boolean,
    marketSyncEnabled: Boolean,
    lastSyncMillis: Long,
    lastSyncStatus: String
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val locale = remember(language) { localeFor(language) }
    val totalMarket = stockSummary.currentMarketValue + fundSummary.currentMarketValue
    val totalInvested = stockSummary.totalInvestedCapital + fundSummary.totalInvestedCapital
    val totalUnrealized = stockSummary.unrealizedPnl + fundSummary.unrealizedPnl
    val totalRealized = stockSummary.realizedPnl + fundSummary.realizedPnl
    val totalReturn = stockSummary.totalPnl + fundSummary.totalPnl
    val returnPct = if (totalInvested > 0L) (totalReturn.toDouble() / totalInvested.toDouble()) * 100.0 else 0.0
    val isProfit = totalReturn >= 0L

    fun mask(v: Long): String = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(v)

    VeloraHeroCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.totalPortfolioHeader,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val syncLabel = if (marketSyncEnabled) {
                if (lastSyncMillis > 0L) {
                    "${localizedSyncStatus(lastSyncStatus, language)} • ${SimpleDateFormat("dd/MM HH:mm", locale).format(Date(lastSyncMillis))}"
                } else {
                    strings.syncActive
                }
            } else {
                strings.manualMode
            }
            Text(
                text = syncLabel,
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = mask(totalMarket),
            style = VeloraHeroAmountStyle,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(strings.cashInvestedCapital, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = mask(totalInvested),
                    style = VeloraNumericBodyStyle
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(strings.totalReturn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "${if (isProfit) "+" else ""}${mask(totalReturn)} (${String.format(Locale.US, "%.2f", returnPct)}%)",
                    style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                    color = if (isProfit) EmeraldIncome else CrimsonExpense
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(strings.unrealizedPl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "${if (totalUnrealized >= 0) "+" else ""}${mask(totalUnrealized)}",
                    style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                    color = if (totalUnrealized >= 0) EmeraldIncome else CrimsonExpense
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(strings.realizedAndStockDividends, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val realizedAndDiv = totalRealized + stockSummary.totalDividendsReceived
                Text(
                    text = "${if (realizedAndDiv >= 0) "+" else ""}${mask(realizedAndDiv)}",
                    style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                    color = if (realizedAndDiv >= 0) EmeraldIncome else CrimsonExpense
                )
            }
        }
    }
}

@Composable
private fun StockSummaryDashboardCard(
    summary: StockPortfolioSummary,
    hideBalance: Boolean
) {
    val strings = LocalAppStrings.current
    fun mask(v: Long): String = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(v)

    VeloraCard(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        borderColor = VeloraGold.copy(alpha = 0.35f)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = strings.stockPortfolioSummary,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(strings.investedCapital, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(mask(summary.totalInvestedCapital), style = VeloraNumericBodyStyle)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.currentMarketValue, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(mask(summary.currentMarketValue), style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(strings.unrealizedPl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${if (summary.unrealizedPnl >= 0) "+" else ""}${mask(summary.unrealizedPnl)} (${String.format(Locale.US, "%.2f", summary.unrealizedPnlPercent)}%)",
                        style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = if (summary.unrealizedPnl >= 0) EmeraldIncome else CrimsonExpense
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.stockDividends, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(mask(summary.totalDividendsReceived), style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold), color = EmeraldIncome)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(strings.realizedPl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${if (summary.realizedPnl >= 0) "+" else ""}${mask(summary.realizedPnl)}",
                        style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = if (summary.realizedPnl >= 0) EmeraldIncome else CrimsonExpense
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.totalPl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${if (summary.totalPnl >= 0) "+" else ""}${mask(summary.totalPnl)} (${String.format(Locale.US, "%.2f", summary.totalPnlPercent)}%)",
                        style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = if (summary.totalPnl >= 0) EmeraldIncome else CrimsonExpense
                    )
                }
            }
        }
    }
}

@Composable
private fun MutualFundSummaryDashboardCard(
    summary: MutualFundPortfolioSummary,
    hideBalance: Boolean,
    lastFundSyncMillis: Long,
    lastFundSyncMessage: String,
    locale: Locale
) {
    val strings = LocalAppStrings.current
    fun mask(v: Long): String = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(v)

    VeloraCard(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        borderColor = ElectricCyan.copy(alpha = 0.35f)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.mutualFundPortfolioSummary,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ElectricCyan,
                    modifier = Modifier.weight(1f)
                )
                if (lastFundSyncMillis > 0L) {
                    Text(
                        text = SimpleDateFormat("dd/MM HH:mm", locale).format(Date(lastFundSyncMillis)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (lastFundSyncMessage.isNotBlank()) {
                Text(
                    text = lastFundSyncMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(strings.cashInvestedCapital, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(mask(summary.totalInvestedCapital), style = VeloraNumericBodyStyle)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.currentMarketValue, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(mask(summary.currentMarketValue), style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(strings.totalUnitsOwned, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${LocaleNumberParser.formatUnits(summary.totalUnitsOwned)} ${strings.unitSuffix}", style = VeloraNumericSmallStyle)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.reinvestedDistributions, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (hideBalance) "Rp ••••••" else LocaleNumberParser.formatDecimalRupiah(summary.totalDistributionsReinvested),
                        style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = ElectricCyan
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(strings.unrealizedPl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${if (summary.unrealizedPnl >= 0) "+" else ""}${mask(summary.unrealizedPnl)} (${String.format(Locale.US, "%.2f", summary.unrealizedPnlPercent)}%)",
                        style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = if (summary.unrealizedPnl >= 0) EmeraldIncome else CrimsonExpense
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.totalReturn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${if (summary.totalPnl >= 0) "+" else ""}${mask(summary.totalPnl)} (${String.format(Locale.US, "%.2f", summary.totalPnlPercent)}%)",
                        style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = if (summary.totalPnl >= 0) EmeraldIncome else CrimsonExpense
                    )
                }
            }
        }
    }
}

@Composable
private fun PortfolioExportStrip(
    title: String,
    accentColor: Color,
    onPdf: () -> Unit,
    onXlsx: () -> Unit,
    onCsv: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = accentColor
        )
        VeloraPillScrollRow {
            VeloraFilterPill(
                label = "PDF",
                selected = false,
                onClick = onPdf,
                leadingIcon = Icons.Default.Download,
                accentColor = accentColor
            )
            VeloraFilterPill(
                label = "Excel (.xlsx)",
                selected = false,
                onClick = onXlsx,
                leadingIcon = Icons.Default.Download,
                accentColor = accentColor
            )
            VeloraFilterPill(
                label = "CSV",
                selected = false,
                onClick = onCsv,
                leadingIcon = Icons.Default.Download,
                accentColor = accentColor
            )
        }
    }
}

@Composable
fun StockHoldingCard(
    stock: StockHoldingEntity,
    hideBalance: Boolean,
    onCardClick: () -> Unit = {},
    onUpdatePriceClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val (unrealizedPL, pct) = InvestmentAccountingEngine.calculateStockUnrealizedPL(stock)
    val marketValue = stock.totalLots.toLong() * 100L * stock.currentMarketPrice
    val isProfit = unrealizedPL >= 0

    VeloraCard(
        onClick = onCardClick,
        cornerRadius = 18.dp,
        modifier = Modifier.testTag("stock_card_${stock.ticker}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    InvestmentAssetBadge(
                        logoFileName = stock.logoFileName,
                        fallbackText = stock.ticker.take(2),
                        fallbackIcon = null,
                        accentColor = VeloraGold,
                        contentDescription = strings.investmentLogoDesc(stock.ticker),
                        size = 40.dp,
                        imageTestTag = "stock_card_logo_${stock.ticker}"
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stock.ticker,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stock.companyName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onUpdatePriceClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = strings.edit, tint = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(strings.totalLotsLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${stock.totalLots} Lot (${strings.sharesCount(stock.totalLots * 100)})",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.marketValueLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(marketValue),
                        style = VeloraNumericBodyStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(strings.avgBuyLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = FinanceCalculator.formatRupiah(stock.avgPricePerShare),
                        style = VeloraNumericSmallStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.latestPriceLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = FinanceCalculator.formatRupiah(stock.currentMarketPrice),
                        style = VeloraNumericSmallStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (stock.totalDividendsReceived > 0L) {
                Text(
                    text = "${strings.cashDividendPrefix}: ${if (hideBalance) "Rp •••" else FinanceCalculator.formatRupiah(stock.totalDividendsReceived)}",
                    style = VeloraNumericSmallStyle,
                    color = EmeraldIncome,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isProfit) EmeraldIncome.copy(alpha = 0.1f) else CrimsonExpense.copy(alpha = 0.1f))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.tapForDetail,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isProfit) EmeraldIncome else CrimsonExpense
                )
                Text(
                    text = "${if (isProfit) "+" else ""}${FinanceCalculator.formatRupiah(unrealizedPL)} (${String.format(Locale.US, "%.2f", pct)}%)",
                    style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                    color = if (isProfit) EmeraldIncome else CrimsonExpense
                )
            }
        }
    }
}

@Composable
fun MutualFundHoldingCard(
    fund: MutualFundHoldingEntity,
    hideBalance: Boolean,
    onCardClick: () -> Unit = {},
    onUpdateNavClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy140 = v140Copy(language)
    val copy145 = v145Copy(language)
    val locale = remember(language) { localeFor(language) }
    val (unrealizedPL, pct) = InvestmentAccountingEngine.calculateFundUnrealizedPL(fund)
    val marketValue = (fund.totalUnits * fund.currentNav).roundToLong()
    val isProfit = unrealizedPL >= 0

    val isPollutedCode = MutualFundMatcher.isPollutedProductCode(fund)
    val hasIdentifiers = MutualFundMatcher.hasValidIdentifiers(fund)
    val effectiveStatus = when (val upper = fund.lastSyncStatus.uppercase(Locale.ROOT)) {
        "MANUAL", "UNMAPPED" -> if (!hasIdentifiers) "INVALID_MAPPING" else upper
        else -> upper
    }
    val syncBadgeTint = when (effectiveStatus) {
        "SUCCESS", "SYNCED" -> EmeraldIncome
        "DELAYED_NAV", "SOURCE_CONFLICT", "INVALID_MAPPING", "UNMAPPED", "PRODUCT_NOT_MAPPED", "PROVIDER_ID_MISSING", "FUND_NOT_SUPPORTED", "STALE_DATA", "FEED_UNAVAILABLE" -> AmberLiability
        "FUND_NOT_FOUND", "NAV_NOT_FOUND", "NOT_FOUND", "NETWORK_ERROR", "PROVIDER_ERROR", "HTTP_ERROR", "PARSE_ERROR", "RESPONSE_PARSE_ERROR", "INVALID_NAV", "ERROR" -> CrimsonExpense
        else -> if (hasIdentifiers) ElectricCyan else AmberLiability
    }
    val syncStatusLabel = localizedSyncStatus(effectiveStatus, language)

    VeloraCard(
        onClick = onCardClick,
        cornerRadius = 18.dp,
        modifier = Modifier.testTag("fund_card_${fund.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    InvestmentAssetBadge(
                        logoFileName = fund.logoFileName,
                        fallbackText = null,
                        fallbackIcon = Icons.Default.ShowChart,
                        accentColor = ElectricCyan,
                        contentDescription = strings.investmentLogoDesc(fund.fundName),
                        size = 40.dp,
                        imageTestTag = "fund_card_logo_${fund.id}"
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = fund.fundName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${fund.fundManager} • ${fund.fundType.localizedLabel(language)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onUpdateNavClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = strings.edit, tint = ElectricCyan)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val safeDisplayCode = if (isPollutedCode) null else fund.productCode?.takeIf { it.isNotBlank() }
                val primaryExt = PlatformIdentifierCodec.displayPrimaryId(fund.externalProviderId)
                VeloraPillBadge(
                    text = listOfNotNull(
                        if (isPollutedCode) copy145.pollutedCodeCardBadge else syncStatusLabel,
                        safeDisplayCode ?: fund.isinCode?.takeIf { it.isNotBlank() } ?: primaryExt
                    ).joinToString(" • "),
                    tint = if (isPollutedCode) AmberLiability else syncBadgeTint
                )
                val navDateText = if (fund.valuationDateMillis > 0L) {
                    SimpleDateFormat("dd MMM yy", locale).format(Date(fund.valuationDateMillis))
                } else {
                    runCatching {
                        com.example.data.model.SnapshotSource.valueOf(fund.navSource)
                    }.getOrDefault(com.example.data.model.SnapshotSource.MANUAL).localizedLabel(language)
                }
                Text(
                    text = "${copy140.fundSyncValuationDatePrefix}: $navDateText",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (fund.lastUpdatedMillis > 0L) {
                val syncedText = SimpleDateFormat("dd MMM HH:mm", locale).format(Date(fund.lastUpdatedMillis))
                val provText = fund.providerSource?.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                Text(
                    text = "${copy140.fundSyncSyncedAtPrefix}: $syncedText$provText",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (isPollutedCode) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = copy145.pollutedCodeWarningDesc,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberLiability
                )
            } else if (!hasIdentifiers) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = copy140.fundSyncUnmappedHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberLiability
                )
            } else if (!fund.lastSyncMessage.isNullOrBlank() && effectiveStatus != "SUCCESS" && effectiveStatus != "SYNCED") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = fund.lastSyncMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = syncBadgeTint,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(strings.totalUnitsLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${LocaleNumberParser.formatUnits(fund.totalUnits)} ${strings.unitSuffix}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.marketValueLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(marketValue),
                        style = VeloraNumericBodyStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(strings.avgBuyNavLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = String.format(Locale.GERMAN, "Rp%,.2f", fund.avgNav),
                        style = VeloraNumericSmallStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.latestNavLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = String.format(Locale.GERMAN, "Rp%,.2f", fund.currentNav),
                        style = VeloraNumericSmallStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (fund.totalDistributionsReinvested > 0.0) {
                Text(
                    text = "${strings.dividendReinvestPrefix}: +${LocaleNumberParser.formatUnits(fund.totalReinvestedUnits)} ${strings.unitSuffix} (${LocaleNumberParser.formatDecimalRupiah(fund.totalDistributionsReinvested)})",
                    style = VeloraNumericSmallStyle,
                    color = ElectricCyan,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isProfit) EmeraldIncome.copy(alpha = 0.1f) else CrimsonExpense.copy(alpha = 0.1f))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.tapForDividend,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isProfit) EmeraldIncome else CrimsonExpense
                )
                Text(
                    text = "${if (isProfit) "+" else ""}${FinanceCalculator.formatRupiah(unrealizedPL)} (${String.format(Locale.US, "%.2f", pct)}%)",
                    style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                    color = if (isProfit) EmeraldIncome else CrimsonExpense
                )
            }
        }
    }
}
