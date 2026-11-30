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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.domain.FinanceCalculator
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraFilterPill
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraPillScrollRow
import com.example.ui.components.VeloraSectionHeader
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.v130Copy
import com.example.ui.localization.v140Copy
import com.example.ui.localization.v200Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraGoldChampagne
import com.example.ui.theme.VeloraHeroAmountStyle
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericSmallStyle
import com.example.ui.theme.VeloraTierLabelStyle
import com.example.ui.viewmodel.VeloraViewModel
import java.util.Locale

@Composable
fun WealthHubScreen(
    viewModel: VeloraViewModel,
    isTopLevelTab: Boolean = false,
    onBack: () -> Unit,
    onOpenIntelligence: () -> Unit,
    onOpenCashFlow: () -> Unit,
    onOpenWhatIf: () -> Unit,
    onOpenInvestmentIntel: () -> Unit,
    onOpenNetWorth: () -> Unit,
    onOpenHealthScore: () -> Unit,
    onOpenWeeklyRecap: () -> Unit,
    onOpenBudgets2: () -> Unit = {},
    onOpenBills: () -> Unit = {},
    onOpenSmartRules: () -> Unit = {},
    onOpenSavingsGoals: () -> Unit = {},
    onOpenDebtPayoff: () -> Unit = {},
    onOpenMonthlyReport: () -> Unit = {},
    onOpenFinancialCalendar: () -> Unit = {}
) {
    if (!isTopLevelTab) {
        BackHandler { onBack() }
    }

    val summary by viewModel.dashboardSummary.collectAsState()
    val contextSnapshot by viewModel.wealthContextSnapshot.collectAsState()
    val cashFlowProjection by viewModel.cashFlowProjection.collectAsState()
    val advIntel by viewModel.advancedInvestmentIntelligence.collectAsState()
    val healthReport by viewModel.healthReport.collectAsState()
    val whatIfScenarios by viewModel.whatIfScenarios.collectAsState()
    val aiEnabled by viewModel.aiAssistantEnabled.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()

    val efStatus by viewModel.v2.emergencyFundStatus.collectAsState()
    val efTargetMonths by viewModel.v2.emergencyFundMonths.collectAsState()
    val debtSummary by viewModel.v2.debtSummary.collectAsState()
    val budgetEvals by viewModel.v2.budgetEvaluations.collectAsState()
    val rules by viewModel.v2.transactionRules.collectAsState()

    val language = LocalAppLanguage.current
    val isInd = language == AppLanguage.ID
    val copy140 = remember(language) { v140Copy(language) }
    val copy130 = remember(language) { v130Copy(language) }
    val copy200 = remember(language) { v200Copy(language) }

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
                .testTag("wealth_hub_screen"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                if (isTopLevelTab) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = copy200.navWealthHub.uppercase(),
                                style = VeloraTierLabelStyle,
                                color = ElectricCyan
                            )
                            Text(
                                text = copy140.wealthHubTitle,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        VeloraPillBadge(
                            text = "2.0 SUITE",
                            tint = VeloraGoldChampagne,
                            icon = Icons.Default.AutoAwesome
                        )
                    }
                } else {
                    VeloraSubScreenTopBar(
                        title = copy140.wealthHubTitle,
                        subtitle = copy140.wealthHubSubtitle,
                        onBack = onBack,
                        trailing = {
                            VeloraPillBadge(
                                text = copy140.wealthHubBadge,
                                tint = VeloraGold,
                                icon = Icons.Default.AutoAwesome
                            )
                        }
                    )
                }
            }

            // Executive Wealth Brief Hero
            item {
                VeloraHeroCard(accentColor = VeloraGoldChampagne) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isInd) "RINGKASAN EKSEKUTIF" else "EXECUTIVE WEALTH BRIEF",
                            style = VeloraTierLabelStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                        VeloraPillBadge(
                            text = if (aiEnabled) copy140.intelligenceGeminiBadge else copy140.intelligenceOfflineBadge,
                            tint = if (aiEnabled) ElectricCyan else EmeraldIncome
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = mask(summary.netWorth),
                        style = VeloraHeroAmountStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isInd) {
                            "Likuid ${mask(summary.liquidMoney)} • Investasi ${mask(summary.totalInvestmentValue)} • Rasio Tabung ${summary.savingsRate}%"
                        } else {
                            "Liquid ${mask(summary.liquidMoney)} • Investments ${mask(summary.totalInvestmentValue)} • Savings ${summary.savingsRate}%"
                        },
                        style = VeloraNumericBodyStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (contextSnapshot.unusualSpikeCategory != null && contextSnapshot.unusualSpikeRatio != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (isInd) {
                                "Radar Anomali: pengeluaran ${contextSnapshot.unusualSpikeCategory} naik ${String.format(Locale.US, "%.1f", contextSnapshot.unusualSpikeRatio)}x rata-rata 3 bulan."
                            } else {
                                "Anomaly Radar: ${contextSnapshot.unusualSpikeCategory} spend is ${String.format(Locale.US, "%.1f", contextSnapshot.unusualSpikeRatio)}x your 3-month average."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = CrimsonExpense
                        )
                    }
                }
            }

            // #8 Emergency Fund Tracker Card
            item {
                VeloraCard(
                    borderColor = EmeraldIncome.copy(alpha = 0.36f),
                    modifier = Modifier.testTag("wealth_hub_emergency_fund_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = EmeraldIncome, modifier = Modifier.size(20.dp))
                                Text(copy200.emergencyFundTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            VeloraPillBadge(
                                text = String.format(Locale.US, "%.1f / %d mo", efStatus.fundedCoverageMonths, efTargetMonths),
                                tint = if (efStatus.fundedCoverageMonths >= efTargetMonths) EmeraldIncome else AmberLiability
                            )
                        }

                        LinearProgressIndicator(
                            progress = { (efStatus.progressPercent / 100f).coerceIn(0f, 1f) },
                            color = EmeraldIncome,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "${copy200.emergencyFundBurnBasis}: ${mask(efStatus.estimatedMonthlyEssentialBurn)}/mo",
                                style = VeloraNumericSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${efStatus.progressPercent}%",
                                style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldIncome
                            )
                        }

                        VeloraPillScrollRow {
                            listOf(3, 6, 9, 12).forEach { m ->
                                VeloraFilterPill(
                                    label = "${m}M Target",
                                    selected = efTargetMonths == m,
                                    onClick = { viewModel.v2.setEmergencyFundMonths(m) },
                                    accentColor = EmeraldIncome
                                )
                            }
                        }
                    }
                }
            }

            // Planning & Money Automation Suite (#1, #3, #4, #7, #9/#10, #15, #18)
            item {
                VeloraSectionHeader(
                    eyebrow = if (isInd) "PERENCANAAN & OTOMATISASI" else "PLANNING & AUTOMATION",
                    title = if (isInd) "Anggaran, Tagihan, Utang & Laporan" else "Budgets, Recurring, Debt & Reports"
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WealthCompactTile(
                        modifier = Modifier.weight(1f).testTag("wealth_hub_budgets2_card"),
                        icon = Icons.Default.PieChart,
                        accent = VeloraGoldChampagne,
                        title = copy200.smartBudgetTitle,
                        value = "${budgetEvals.size} ${if (isInd) "aktif" else "active"}",
                        onClick = onOpenBudgets2
                    )
                    WealthCompactTile(
                        modifier = Modifier.weight(1f).testTag("wealth_hub_bills_card"),
                        icon = Icons.Default.EventRepeat,
                        accent = ElectricCyan,
                        title = copy130.billsTrackerTitle,
                        value = if (isInd) "Berulang 2.0" else "Recurring 2.0",
                        onClick = onOpenBills
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WealthCompactTile(
                        modifier = Modifier.weight(1f).testTag("wealth_hub_debt_card"),
                        icon = Icons.Default.CreditCard,
                        accent = AmberLiability,
                        title = copy200.debtPayLaterTitle,
                        value = mask(debtSummary.totalOutstandingBalance),
                        onClick = onOpenDebtPayoff
                    )
                    WealthCompactTile(
                        modifier = Modifier.weight(1f).testTag("wealth_hub_goals_card"),
                        icon = Icons.Default.Flag,
                        accent = EmeraldIncome,
                        title = copy130.savingsGoalsTitle,
                        value = if (isInd) "Target & Tarik" else "Goals & Plan",
                        onClick = onOpenSavingsGoals
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WealthCompactTile(
                        modifier = Modifier.weight(1f).testTag("wealth_hub_rules_card"),
                        icon = Icons.Default.AutoFixHigh,
                        accent = IndigoAccent,
                        title = copy200.smartRulesTitle,
                        value = "${rules.count { it.isEnabled }} ${if (isInd) "aturan" else "rules"}",
                        onClick = onOpenSmartRules
                    )
                    WealthCompactTile(
                        modifier = Modifier.weight(1f).testTag("wealth_hub_calendar_card"),
                        icon = Icons.Default.CalendarMonth,
                        accent = ElectricCyan,
                        title = copy200.financialCalendarTitle,
                        value = if (isInd) "Agenda 360°" else "360° Agenda",
                        onClick = onOpenFinancialCalendar
                    )
                }
            }

            item {
                WealthHubModuleCard(
                    icon = Icons.Default.Summarize,
                    accentColor = VeloraGoldChampagne,
                    title = copy200.monthlyReportTitle,
                    subtitle = if (isInd) "Laporan lengkap 8 bagian + ekspor PDF & CSV" else "Complete 8-section statement + PDF & CSV export",
                    metricPill = "${copy200.monthlyReportExportPdf} • ${copy200.monthlyReportExportCsv}",
                    testTag = "wealth_hub_monthly_report_card",
                    onClick = onOpenMonthlyReport
                )
            }

            // Core Intelligence Suite
            item {
                VeloraSectionHeader(
                    eyebrow = if (isInd) "KONSOL KECERDASAN" else "INTELLIGENCE SUITE",
                    title = if (isInd) "Analisis, Proyeksi & Simulasi" else "Advisory, Forecast & Simulations"
                )
            }

            item {
                WealthHubModuleCard(
                    icon = Icons.Default.AutoAwesome,
                    accentColor = VeloraGold,
                    title = copy140.intelligenceTitle,
                    subtitle = copy140.intelligenceSub,
                    metricPill = if (contextSnapshot.topCategoryName != null) {
                        "${contextSnapshot.topCategoryName}: ${mask(contextSnapshot.topCategoryAmount)}"
                    } else {
                        copy140.intelligenceOfflineBadge
                    },
                    testTag = "wealth_hub_intelligence_card",
                    onClick = onOpenIntelligence
                )
            }

            item {
                val minBal = cashFlowProjection.minimumProjectedBalance
                WealthHubModuleCard(
                    icon = Icons.Default.Timeline,
                    accentColor = ElectricCyan,
                    title = copy140.cashFlowTitle,
                    subtitle = copy140.cashFlowSub,
                    metricPill = "${copy140.projectedEstimateBadge} • Min ${mask(minBal)}",
                    testTag = "wealth_hub_cash_flow_card",
                    onClick = onOpenCashFlow
                )
            }

            item {
                WealthHubModuleCard(
                    icon = Icons.Default.Tune,
                    accentColor = IndigoAccent,
                    title = copy140.whatIfTitle,
                    subtitle = copy140.whatIfSub,
                    metricPill = if (isInd) "${whatIfScenarios.size} skenario tersimpan" else "${whatIfScenarios.size} saved scenario(s)",
                    testTag = "wealth_hub_what_if_card",
                    onClick = onOpenWhatIf
                )
            }

            item {
                val xirrBadge = advIntel.xirrPercent?.let {
                    "XIRR ${String.format(Locale.US, "%.1f", it)}% • ${advIntel.concentrationLevel.localizedLabel(language)}"
                } ?: "${copy140.xirrInsufficientLabel} • ${advIntel.concentrationLevel.localizedLabel(language)}"
                WealthHubModuleCard(
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    accentColor = EmeraldIncome,
                    title = copy140.investmentIntelTitle,
                    subtitle = copy140.investmentIntelSub,
                    metricPill = xirrBadge,
                    testTag = "wealth_hub_invest_intel_card",
                    onClick = onOpenInvestmentIntel
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WealthCompactTile(
                        modifier = Modifier.weight(1f).testTag("wealth_hub_net_worth_card"),
                        icon = Icons.Default.AccountBalanceWallet,
                        accent = VeloraGold,
                        title = copy130.netWorthDashboardTitle,
                        value = mask(summary.netWorth),
                        onClick = onOpenNetWorth
                    )
                    WealthCompactTile(
                        modifier = Modifier.weight(1f).testTag("wealth_hub_health_card"),
                        icon = Icons.Default.HealthAndSafety,
                        accent = EmeraldIncome,
                        title = copy130.healthScoreTitle,
                        value = healthReport.overallScore?.let { "$it / 100" } ?: "--",
                        onClick = onOpenHealthScore
                    )
                }
            }

            item {
                WealthHubModuleCard(
                    icon = Icons.Default.CalendarMonth,
                    accentColor = VeloraGold,
                    title = copy130.weeklyRecapTitle,
                    subtitle = copy130.weeklyRecapSub,
                    metricPill = if (isInd) "Senin – Minggu" else "Mon – Sun Cash Flow",
                    testTag = "wealth_hub_weekly_recap_card",
                    onClick = onOpenWeeklyRecap
                )
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun WealthHubModuleCard(
    icon: ImageVector,
    accentColor: Color,
    title: String,
    subtitle: String,
    metricPill: String,
    testTag: String,
    onClick: () -> Unit
) {
    VeloraCard(
        onClick = onClick,
        borderColor = accentColor.copy(alpha = 0.34f),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.36f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                VeloraPillBadge(text = metricPill, tint = accentColor)
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun WealthCompactTile(
    icon: ImageVector,
    accent: Color,
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    VeloraCard(
        onClick = onClick,
        borderColor = accent.copy(alpha = 0.32f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
