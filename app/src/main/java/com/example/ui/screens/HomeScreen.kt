package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.repository.DashboardWidgetDefaults
import com.example.domain.FinanceCalculator
import com.example.domain.HealthGrade
import com.example.domain.SafeToSpendBreakdown
import com.example.ui.components.AccountIconBadge
import com.example.ui.components.MultiCurrencyFxDialog
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraFilterPill
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraLuxuryDialog
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraPillScrollRow
import com.example.ui.components.VeloraSectionHeader
import com.example.ui.components.VeloraStaggeredEntrance
import com.example.ui.components.rememberAnimatedRupiahValue
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedAccountName
import com.example.ui.localization.localizedCategoryName
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.localizedTransactionTitle
import com.example.ui.localization.v130Copy
import com.example.ui.localization.v140Copy
import com.example.ui.localization.v200Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraHeroAmountStyle
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericMediumStyle
import com.example.ui.theme.VeloraNumericSmallStyle
import com.example.ui.theme.VeloraTierLabelStyle
import com.example.ui.theme.VeloraWordmarkStyle
import com.example.ui.viewmodel.VeloraViewModel
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun HomeScreen(
    viewModel: VeloraViewModel,
    onNavigateToTransactions: () -> Unit,
    onNavigateToInvestments: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onOpenNetWorth: () -> Unit = {},
    onOpenWeeklyRecap: () -> Unit = {},
    onOpenHealthScore: () -> Unit = {},
    onOpenBills: () -> Unit = {},
    onOpenSavingsGoals: () -> Unit = {},
    onOpenWealthHub: () -> Unit = {},
    onOpenIntelligence: () -> Unit = {},
    onOpenCashFlow: () -> Unit = {},
    onOpenWhatIf: () -> Unit = {},
    onOpenBudgets2: () -> Unit = {},
    onOpenDebtPayoff: () -> Unit = {},
    onOpenMonthlyReport: () -> Unit = {},
    onOpenFinancialCalendar: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenScanReceipt: () -> Unit = {},
    onOpenSplitTx: () -> Unit = {},
    onOpenReconcile: () -> Unit = {}
) {
    val summary by viewModel.dashboardSummary.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()
    val isPinConfigured by viewModel.isPinConfigured.collectAsState()
    val billSummary by viewModel.billSummary.collectAsState()
    val healthReport by viewModel.healthReport.collectAsState()
    val weeklyRecap by viewModel.weeklyRecap.collectAsState()
    val goalProjections by viewModel.goalProjections.collectAsState()
    val totalGoalReserve by viewModel.totalVirtualGoalReserve.collectAsState()
    val cashFlowProjection by viewModel.cashFlowProjection.collectAsState()

    val safeToSpend by viewModel.v2.safeToSpend.collectAsState()
    val baseCurrency by viewModel.v2.baseDisplayCurrency.collectAsState()
    val fxSummary by viewModel.v2.consolidatedCurrencySummary.collectAsState()
    val fxRates by viewModel.v2.fxRates.collectAsState()
    val budgetEvaluations by viewModel.v2.budgetEvaluations.collectAsState()
    val dashboardOrder by viewModel.v2.dashboardWidgetOrder.collectAsState()
    val debtSummary by viewModel.v2.debtSummary.collectAsState()

    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy = v130Copy(language)
    val copy140 = v140Copy(language)
    val copy200 = v200Copy(language)
    val locale = remember(language) { localeFor(language) }

    var showSafeToSpendBreakdown by remember { mutableStateOf(false) }
    var showCustomizeDashboard by remember { mutableStateOf(false) }
    var showFxDialog by remember { mutableStateOf(false) }

    val animatedNetWorth = rememberAnimatedRupiahValue(summary.netWorth)
    val animatedSafeToSpend = rememberAnimatedRupiahValue(safeToSpend.safeToSpendAmount)

    fun mask(amount: Long): String {
        return if (hideBalance) "Rp ••••••••" else FinanceCalculator.formatRupiah(amount)
    }

    val visibleWidgets = remember(dashboardOrder) {
        dashboardOrder.filter { it.second }.map { it.first }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .veloraContentWidth()
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .testTag("home_lazy_list"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Private-Banking Brand Header + Privacy + Auto Lock + Customize + Settings
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_velora_mark),
                            contentDescription = strings.veloraLogoDesc,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("home_velora_logo")
                        )
                        Column {
                            Text(
                                text = "VELORA",
                                style = VeloraWordmarkStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { viewModel.toggleHideBalance() },
                            modifier = Modifier.size(44.dp).testTag("toggle_privacy_button")
                        ) {
                            Icon(
                                imageVector = if (hideBalance) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (hideBalance) strings.showBalance else strings.hideBalance,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (isPinConfigured) {
                            IconButton(
                                onClick = { viewModel.lockApp() },
                                modifier = Modifier.size(44.dp).testTag("lock_app_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = strings.lockAppDesc,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        IconButton(
                            onClick = { showCustomizeDashboard = true },
                            modifier = Modifier.size(44.dp).testTag("home_customize_dashboard_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = copy200.customizeDashboard,
                                tint = ElectricCyan
                            )
                        }

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.size(44.dp).testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = strings.navSettings,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Quick Action Pill Row (OCR Scan, Split Tx, Reconcile, Report, Calendar)
            item {
                VeloraPillScrollRow {
                    VeloraFilterPill(
                        label = copy200.scanReceiptTitle,
                        selected = true,
                        onClick = onOpenScanReceipt,
                        leadingIcon = Icons.Default.DocumentScanner,
                        modifier = Modifier.testTag("home_quick_ocr_scan")
                    )
                    VeloraFilterPill(
                        label = copy200.splitTransactionTitle,
                        selected = false,
                        onClick = onOpenSplitTx,
                        leadingIcon = Icons.Default.CallSplit,
                        accentColor = ElectricCyan,
                        modifier = Modifier.testTag("home_quick_split")
                    )
                    VeloraFilterPill(
                        label = copy200.monthlyReportTitle,
                        selected = false,
                        onClick = onOpenMonthlyReport,
                        leadingIcon = Icons.Default.Summarize,
                        accentColor = VeloraGold,
                        modifier = Modifier.testTag("home_quick_report")
                    )
                    VeloraFilterPill(
                        label = copy200.financialCalendarTitle,
                        selected = false,
                        onClick = onOpenFinancialCalendar,
                        leadingIcon = Icons.Default.CalendarMonth,
                        accentColor = EmeraldIncome,
                        modifier = Modifier.testTag("home_quick_calendar")
                    )
                    VeloraFilterPill(
                        label = copy200.reconcileAccountTitle,
                        selected = false,
                        onClick = onOpenReconcile,
                        leadingIcon = Icons.Default.VerifiedUser,
                        accentColor = ElectricCyan,
                        modifier = Modifier.testTag("home_quick_reconcile")
                    )
                }
            }

            visibleWidgets.forEachIndexed { idx, widgetId ->
                when (widgetId) {
                    DashboardWidgetDefaults.WIDGET_NET_WORTH -> {
                        item(key = widgetId) {
                            VeloraStaggeredEntrance(index = idx) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VeloraHeroCard(
                                        onClick = onOpenNetWorth,
                                        modifier = Modifier.testTag("home_net_worth_hero")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = strings.totalNetWorth.uppercase(locale),
                                                style = VeloraTierLabelStyle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                VeloraPillBadge(
                                                    text = baseCurrency,
                                                    tint = ElectricCyan,
                                                    icon = Icons.Default.CurrencyExchange,
                                                    modifier = Modifier.clickable { showFxDialog = true }
                                                )
                                                VeloraPillBadge(
                                                    text = copy.netWorthDashboardTitle,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    icon = Icons.AutoMirrored.Filled.ArrowForward
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        val heroAmountText = if (hideBalance) {
                                            "$baseCurrency ••••••••"
                                        } else if (baseCurrency != "IDR" && !fxSummary.hasIncompleteConversion) {
                                            FinanceCalculator.formatCurrency(fxSummary.convertedNetWorth, baseCurrency)
                                        } else {
                                            FinanceCalculator.formatRupiah(animatedNetWorth)
                                        }

                                        Text(
                                            text = heroAmountText,
                                            style = VeloraHeroAmountStyle,
                                            color = MaterialTheme.colorScheme.primary
                                        )

                                        Spacer(modifier = Modifier.height(4.dp))

                                        Text(
                                            text = copy.netWorthFormulaCaption,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                                        Spacer(modifier = Modifier.height(12.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    text = strings.availableMoney,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = mask(summary.liquidMoney),
                                                    style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                                                    color = EmeraldIncome
                                                )
                                            }

                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = strings.totalLiabilities,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = mask(summary.totalLiabilities),
                                                    style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                                                    color = if (summary.totalLiabilities > 0) AmberLiability else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    if (fxSummary.hasIncompleteConversion) {
                                        VeloraCard(
                                            onClick = { showFxDialog = true },
                                            borderColor = AmberLiability.copy(alpha = 0.5f),
                                            containerColor = AmberLiability.copy(alpha = 0.08f)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AmberLiability, modifier = Modifier.size(18.dp))
                                                    Column {
                                                        Text(
                                                            text = copy200.missingFxBannerTitle,
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = AmberLiability
                                                        )
                                                        Text(
                                                            text = fxSummary.missingPairs.joinToString(", ") { "${it.first}->${it.second}" },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = copy200.missingFxConfigure,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = ElectricCyan
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    DashboardWidgetDefaults.WIDGET_SAFE_TO_SPEND -> {
                        item(key = widgetId) {
                            VeloraStaggeredEntrance(index = idx) {
                                VeloraCard(
                                    onClick = { showSafeToSpendBreakdown = true },
                                    borderColor = ElectricCyan.copy(alpha = 0.42f),
                                    modifier = Modifier.testTag("home_safe_to_spend_card")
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
                                            Column {
                                                Text(
                                                    text = copy200.safeToSpendTitle.uppercase(locale),
                                                    style = VeloraTierLabelStyle,
                                                    color = ElectricCyan
                                                )
                                                Text(
                                                    text = mask(animatedSafeToSpend),
                                                    style = VeloraNumericMediumStyle.copy(fontWeight = FontWeight.Bold, fontSize = 22.sp),
                                                    color = if (safeToSpend.safeToSpendAmount >= 0L) MaterialTheme.colorScheme.onSurface else CrimsonExpense
                                                )
                                            }
                                            VeloraPillBadge(
                                                text = if (hideBalance) "•••/d" else "${FinanceCalculator.formatRupiah(safeToSpend.dailyAllowanceThisMonth)}/d (${safeToSpend.daysRemainingInMonth}d)",
                                                tint = ElectricCyan
                                            )
                                        }
                                        Text(
                                            text = copy200.safeToSpendFormula,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DashboardWidgetDefaults.WIDGET_ACCOUNTS -> {
                        item(key = widgetId) {
                            VeloraStaggeredEntrance(index = idx) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    VeloraSectionHeader(title = strings.accounts)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        items(accounts, key = { it.id }) { account ->
                                            AccountCardItem(account = account, hideBalance = hideBalance)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    DashboardWidgetDefaults.WIDGET_CASH_FLOW_MINI -> {
                        item(key = widgetId) {
                            VeloraStaggeredEntrance(index = idx) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    // Wealth Hub Launchpad
                                    VeloraCard(
                                        onClick = onOpenWealthHub,
                                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.testTag("wealth_hub_entry_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(38.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.36f), CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.AutoAwesome,
                                                            contentDescription = copy140.wealthHubTitle,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                    Column {
                                                        Text(
                                                            text = copy140.wealthHubTitle,
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(
                                                            text = copy140.wealthHubSubtitle,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                VeloraPillBadge(
                                                    text = copy140.wealthHubBadge,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }

                                            VeloraPillScrollRow {
                                                VeloraFilterPill(
                                                    label = copy140.intelligenceTitle,
                                                    selected = true,
                                                    onClick = onOpenIntelligence,
                                                    leadingIcon = Icons.Default.AutoAwesome,
                                                    modifier = Modifier.testTag("home_quick_intelligence")
                                                )
                                                VeloraFilterPill(
                                                    label = "${copy140.cashFlowTitle} (${if (hideBalance) "•••" else FinanceCalculator.formatRupiah(cashFlowProjection.projectedEndBalance)})",
                                                    selected = false,
                                                    onClick = onOpenCashFlow,
                                                    leadingIcon = Icons.Default.Timeline,
                                                    accentColor = ElectricCyan,
                                                    modifier = Modifier.testTag("home_quick_cash_flow")
                                                )
                                                VeloraFilterPill(
                                                    label = copy140.whatIfTitle,
                                                    selected = false,
                                                    onClick = onOpenWhatIf,
                                                    leadingIcon = Icons.Default.Science,
                                                    accentColor = EmeraldIncome,
                                                    modifier = Modifier.testTag("home_quick_what_if")
                                                )
                                            }
                                        }
                                    }

                                    // Monthly Financial Cash Flow + Investment Portfolio Summary
                                    VeloraCard(onClick = onOpenMonthlyReport) {
                                        Column(modifier = Modifier.padding(18.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = strings.monthlyCashFlow,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                VeloraPillBadge(
                                                    text = "${strings.savingsRateLabel}: ${summary.savingsRate}%",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column {
                                                    Text(strings.income, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text(mask(summary.monthlyIncome), style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold), color = EmeraldIncome)
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(strings.expense, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text(mask(summary.monthlyExpense), style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold), color = CrimsonExpense)
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "${strings.surplusLabel}: ${mask(summary.monthlySurplus)}",
                                                style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (summary.monthlySurplus >= 0) EmeraldIncome else CrimsonExpense
                                            )
                                        }
                                    }

                                    VeloraCard(onClick = onNavigateToInvestments) {
                                        Column(modifier = Modifier.padding(18.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Icon(Icons.Default.ShowChart, contentDescription = strings.investmentsDesc, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                                                    Text(strings.investmentPortfolio, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                                }
                                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = strings.goDesc, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                            }
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Column {
                                                    Text(strings.totalInvestmentValue, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text(mask(summary.totalInvestmentValue), style = VeloraNumericMediumStyle.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(strings.profitLossLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    val isProfit = summary.totalInvestmentUnrealizedPL >= 0
                                                    Text(
                                                        text = "${if (isProfit) "+" else ""}${mask(summary.totalInvestmentUnrealizedPL)}",
                                                        style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isProfit) EmeraldIncome else CrimsonExpense
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    DashboardWidgetDefaults.WIDGET_BUDGET_PULSE -> {
                        item(key = widgetId) {
                            VeloraStaggeredEntrance(index = idx) {
                                VeloraCard(
                                    onClick = onOpenBudgets2,
                                    borderColor = VeloraGold.copy(alpha = 0.35f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Icon(Icons.Default.PieChart, contentDescription = null, tint = VeloraGold)
                                                Text(copy200.smartBudgetTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            }
                                            VeloraPillBadge(text = "${budgetEvaluations.size} Active", tint = VeloraGold)
                                        }
                                        if (budgetEvaluations.isEmpty()) {
                                            Text(
                                                text = if (language == AppLanguage.ID) "Ketuk untuk mengatur anggaran bulanan/mingguan & rollover." else "Tap to configure monthly/weekly smart budgets & rollover.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            budgetEvaluations.take(3).forEach { ev ->
                                                val barTint = when {
                                                    ev.isOverBudget -> CrimsonExpense
                                                    ev.utilizationPercent >= 75 -> AmberLiability
                                                    else -> EmeraldIncome
                                                }
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        Text(
                                                            text = ev.category?.name?.let { localizedCategoryName(it, language) } ?: ev.budget.periodKey,
                                                            style = MaterialTheme.typography.labelMedium
                                                        )
                                                        Text(
                                                            text = "${ev.utilizationPercent}%",
                                                            style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                                                            color = barTint
                                                        )
                                                    }
                                                    LinearProgressIndicator(
                                                        progress = { (ev.utilizationPercent / 100f).coerceIn(0f, 1f) },
                                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                                                        color = barTint,
                                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    DashboardWidgetDefaults.WIDGET_UPCOMING_BILLS -> {
                        item(key = widgetId) {
                            VeloraStaggeredEntrance(index = idx) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    VeloraSectionHeader(
                                        eyebrow = "PRIVATE BANKING SUITE",
                                        title = copy.wealthPulseTitle
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val healthScoreText = healthReport.overallScore?.let { "$it/100" }
                                            ?: healthReport.grade.localizedLabel(language)
                                        val healthTint = when (healthReport.grade) {
                                            HealthGrade.EXCELLENT -> EmeraldIncome
                                            HealthGrade.GOOD -> ElectricCyan
                                            HealthGrade.FAIR -> AmberLiability
                                            HealthGrade.NEEDS_ATTENTION -> CrimsonExpense
                                            HealthGrade.INSUFFICIENT_DATA -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        WealthPulseTile(
                                            title = copy.healthScoreTitle,
                                            value = healthScoreText,
                                            icon = Icons.Default.HealthAndSafety,
                                            accentColor = healthTint,
                                            testTag = "pulse_health_score",
                                            onClick = onOpenHealthScore,
                                            modifier = Modifier.weight(1f)
                                        )

                                        val billsAlertCount = billSummary.overdueCount + billSummary.dueSoonCount
                                        val billsTint = when {
                                            billSummary.overdueCount > 0 -> CrimsonExpense
                                            billSummary.dueSoonCount > 0 -> AmberLiability
                                            else -> ElectricCyan
                                        }
                                        val billsValue = if (billsAlertCount > 0) {
                                            "$billsAlertCount ${if (billSummary.overdueCount > 0) copy.overdueFilter else copy.dueSoonFilter}"
                                        } else {
                                            mask(billSummary.totalMonthlyRecurringEstimate)
                                        }
                                        WealthPulseTile(
                                            title = copy.billsTrackerTitle,
                                            value = billsValue,
                                            icon = Icons.Default.NotificationsActive,
                                            accentColor = billsTint,
                                            testTag = "pulse_bills",
                                            onClick = onOpenBills,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        WealthPulseTile(
                                            title = copy.weeklyRecapTitle,
                                            value = "${if (weeklyRecap.netCashFlow >= 0) "+" else ""}${mask(weeklyRecap.netCashFlow)}",
                                            icon = Icons.Default.CalendarViewWeek,
                                            accentColor = if (weeklyRecap.netCashFlow >= 0) EmeraldIncome else CrimsonExpense,
                                            testTag = "pulse_weekly_recap",
                                            onClick = onOpenWeeklyRecap,
                                            modifier = Modifier.weight(1f)
                                        )
                                        WealthPulseTile(
                                            title = copy200.debtPayLaterTitle,
                                            value = if (debtSummary.totalOutstandingBalance > 0L) mask(debtSummary.totalOutstandingBalance) else "Rp 0",
                                            icon = Icons.Default.CreditCard,
                                            accentColor = AmberLiability,
                                            testTag = "pulse_debt_payoff",
                                            onClick = onOpenDebtPayoff,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    VeloraCard(
                                        onClick = onOpenNetWorth,
                                        modifier = Modifier.testTag("pulse_net_worth")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(CircleShape)
                                                        .background(VeloraGold.copy(alpha = 0.14f))
                                                        .border(1.dp, VeloraGold.copy(alpha = 0.35f), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(18.dp))
                                                }
                                                Column {
                                                    Text(copy.netWorthDashboardTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                    Text(copy.netWorthDashboardSub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = copy.netWorthDashboardTitle, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    DashboardWidgetDefaults.WIDGET_GOALS_PROGRESS -> {
                        item(key = widgetId) {
                            VeloraStaggeredEntrance(index = idx) {
                                WealthPulseTile(
                                    title = copy.savingsGoalsTitle,
                                    value = if (goalProjections.isEmpty()) copy.addGoalTitle else mask(totalGoalReserve),
                                    icon = Icons.Default.Flag,
                                    accentColor = VeloraGold,
                                    testTag = "pulse_savings_goals",
                                    onClick = onOpenSavingsGoals,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    DashboardWidgetDefaults.WIDGET_RECENT_TX -> {
                        item(key = widgetId) {
                            VeloraSectionHeader(
                                title = strings.recentTransactions,
                                trailing = {
                                    TextButton(onClick = onNavigateToTransactions) {
                                        Text(strings.seeAll, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            )
                        }
                        if (transactions.isEmpty()) {
                            item {
                                VeloraEmptyState(
                                    icon = Icons.Default.ReceiptLong,
                                    title = strings.noTransactionsYet,
                                    description = copy.smartInputSubtitle
                                )
                            }
                        } else {
                            items(transactions.take(5), key = { it.id }) { tx ->
                                TransactionRowItem(
                                    transaction = tx,
                                    accounts = accounts,
                                    hideBalance = hideBalance,
                                    onClick = { onTransactionClick(tx) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(88.dp)) }
        }
    }

    if (showSafeToSpendBreakdown) {
        SafeToSpendBreakdownDialog(
            breakdown = safeToSpend,
            hideBalance = hideBalance,
            onDismiss = { showSafeToSpendBreakdown = false }
        )
    }

    if (showCustomizeDashboard) {
        CustomizeDashboardDialog(
            order = dashboardOrder,
            onSaveOrder = { newOrder ->
                viewModel.v2.saveDashboardWidgetOrder(newOrder)
                showCustomizeDashboard = false
            },
            onDismiss = { showCustomizeDashboard = false }
        )
    }

    if (showFxDialog) {
        MultiCurrencyFxDialog(
            baseCurrency = baseCurrency,
            fxRates = fxRates,
            onChangeBaseCurrency = { viewModel.v2.setBaseDisplayCurrency(it) },
            onSaveManualRate = { src, dst, r -> viewModel.v2.upsertFxRate(src, dst, r) },
            onDeleteRate = { viewModel.v2.deleteFxRate(it.id) },
            onDismiss = { showFxDialog = false }
        )
    }
}

@Composable
private fun SafeToSpendBreakdownDialog(
    breakdown: SafeToSpendBreakdown,
    hideBalance: Boolean,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val copy200 = remember(language) { v200Copy(language) }
    fun fmt(v: Long): String = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(v)

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = copy200.safeToSpendTitle,
        subtitle = copy200.safeToSpendFormula,
        headerIcon = Icons.Default.AccountBalance,
        headerTint = ElectricCyan,
        confirmText = if (language == AppLanguage.ID) "Tutup" else "Close",
        onConfirm = onDismiss,
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BreakdownRow(copy200.liquidCashLabel, fmt(breakdown.totalLiquidCash), EmeraldIncome)
            BreakdownRow("- ${copy200.reservedGoalsLabel}", fmt(breakdown.activeGoalReserves), AmberLiability)
            BreakdownRow("- ${copy200.upcomingBillsLabel} & ${copy200.upcomingDebtLabel}", fmt(breakdown.unpaidBillsAndInstallmentsDueSoon), AmberLiability)
            BreakdownRow("- ${copy200.activeBudgetSlackLabel}", fmt(breakdown.remainingBudgetCommitments), AmberLiability)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            BreakdownRow(copy200.safeToSpendTitle, fmt(breakdown.safeToSpendAmount), ElectricCyan)
            if (breakdown.budgetDeduplicationNote.isNotBlank()) {
                Text(
                    text = breakdown.budgetDeduplicationNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BreakdownRow(label: String, value: String, tint: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold), color = tint)
    }
}

@Composable
private fun CustomizeDashboardDialog(
    order: List<Pair<String, Boolean>>,
    onSaveOrder: (List<Pair<String, Boolean>>) -> Unit,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val copy200 = remember(language) { v200Copy(language) }
    var draft by remember(order) { mutableStateOf(order) }

    fun labelForKey(key: String): String = when (key) {
        DashboardWidgetDefaults.WIDGET_NET_WORTH -> if (language == AppLanguage.ID) "Kekayaan Bersih" else "Total Net Worth"
        DashboardWidgetDefaults.WIDGET_SAFE_TO_SPEND -> copy200.safeToSpendTitle
        DashboardWidgetDefaults.WIDGET_ACCOUNTS -> if (language == AppLanguage.ID) "Daftar Rekening" else "Accounts Strip"
        DashboardWidgetDefaults.WIDGET_CASH_FLOW_MINI -> if (language == AppLanguage.ID) "Arus Kas & Wealth Hub" else "Cash Flow & Wealth Hub"
        DashboardWidgetDefaults.WIDGET_BUDGET_PULSE -> copy200.smartBudgetTitle
        DashboardWidgetDefaults.WIDGET_UPCOMING_BILLS -> if (language == AppLanguage.ID) "Wealth Pulse & Tagihan" else "Wealth Pulse & Bills"
        DashboardWidgetDefaults.WIDGET_GOALS_PROGRESS -> if (language == AppLanguage.ID) "Target Tabungan" else "Savings Goals"
        DashboardWidgetDefaults.WIDGET_RECENT_TX -> if (language == AppLanguage.ID) "Transaksi Terbaru" else "Recent Transactions"
        else -> key
    }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = copy200.customizeDashboard,
        subtitle = copy200.customizeDashboardSub,
        headerIcon = Icons.Default.Tune,
        headerTint = ElectricCyan,
        confirmText = if (language == AppLanguage.ID) "Simpan Tata Letak" else "Save Layout",
        onConfirm = { onSaveOrder(draft) },
        dismissText = if (language == AppLanguage.ID) "Batal" else "Cancel",
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            draft.forEachIndexed { idx, (key, enabled) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = labelForKey(key),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (idx > 0) {
                                    val mutable = draft.toMutableList()
                                    val tmp = mutable[idx - 1]
                                    mutable[idx - 1] = mutable[idx]
                                    mutable[idx] = tmp
                                    draft = mutable
                                }
                            },
                            enabled = idx > 0,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                if (idx < draft.lastIndex) {
                                    val mutable = draft.toMutableList()
                                    val tmp = mutable[idx + 1]
                                    mutable[idx + 1] = mutable[idx]
                                    mutable[idx] = tmp
                                    draft = mutable
                                }
                            },
                            enabled = idx < draft.lastIndex,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = { checked ->
                                val mutable = draft.toMutableList()
                                mutable[idx] = key to checked
                                draft = mutable
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = VeloraGold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WealthPulseTile(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    VeloraCard(
        onClick = onClick,
        borderColor = accentColor.copy(alpha = 0.35f),
        modifier = modifier.testTag(testTag)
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
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(1.dp, accentColor.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = value,
                style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AccountCardItem(
    account: AccountEntity,
    hideBalance: Boolean
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current

    VeloraCard(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        cornerRadius = 18.dp,
        modifier = Modifier.width(174.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccountIconBadge(account = account, size = 38.dp)

                Text(
                    text = localizedAccountName(account.name, language),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (account.type == AccountType.LIABILITY) strings.debtLabel else strings.balanceLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatCurrency(account.currentBalance, account.currencyCode),
                style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                color = if (account.type == AccountType.LIABILITY) AmberLiability else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TransactionRowItem(
    transaction: TransactionEntity,
    accounts: List<AccountEntity>,
    hideBalance: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val accountMap = accounts.associateBy { it.id }
    val sourceAccount = accountMap[transaction.accountId]?.let { localizedAccountName(it.name, language) }
        ?: strings.accountFallback
    val targetAccount = transaction.toAccountId?.let { id ->
        accountMap[id]?.let { localizedAccountName(it.name, language) }
    }
    val dateFormat = remember(language) { SimpleDateFormat("dd MMM, HH:mm", localeFor(language)) }

    val (badgeColor, icon, prefix) = when (transaction.type) {
        TransactionType.INCOME -> Triple(EmeraldIncome, Icons.Default.ArrowDownward, "+")
        TransactionType.EXPENSE -> Triple(CrimsonExpense, Icons.Default.ArrowUpward, "-")
        TransactionType.TRANSFER -> Triple(ElectricCyan, Icons.Default.SwapHoriz, "")
        TransactionType.DEBT_PAYMENT -> Triple(AmberLiability, Icons.Default.CreditCard, "")
        TransactionType.INVESTMENT_BUY -> Triple(VeloraGold, Icons.Default.ShowChart, "-")
        TransactionType.INVESTMENT_SELL -> Triple(EmeraldIncome, Icons.Default.ShowChart, "+")
    }

    VeloraCard(
        cornerRadius = 16.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.14f))
                        .border(1.dp, badgeColor.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(19.dp))
                }

                Column {
                    Text(
                        text = localizedTransactionTitle(transaction.title, language),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val extraFlags = buildList {
                        if (transaction.splitBillId != null) add("SPLIT")
                        if (transaction.isReconciliationAdjustment) add("RECON")
                        if (transaction.ruleAppliedId != null) add("RULE")
                    }
                    Text(
                        text = buildString {
                            append(if (targetAccount != null) "$sourceAccount ➔ $targetAccount" else sourceAccount)
                            if (extraFlags.isNotEmpty()) append(" • ${extraFlags.joinToString("/")}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (hideBalance) "Rp ••••••" else "$prefix${FinanceCalculator.formatCurrency(transaction.amount, transaction.originalCurrency)}",
                    style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                    color = badgeColor
                )
                Text(
                    text = dateFormat.format(Date(transaction.dateMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
