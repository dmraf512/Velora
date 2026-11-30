package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.TransactionType
import com.example.domain.FinanceCalculator
import com.example.domain.HealthGrade
import com.example.domain.InsightCard
import com.example.domain.InsightType
import com.example.domain.SpendingInsightsReport
import com.example.ui.components.DonutSlice
import com.example.ui.components.ExpenseDonutChart
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.MonthlyBarData
import com.example.ui.components.NetWorthLineChart
import com.example.ui.components.NetWorthPoint
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraFilterPill
import com.example.ui.components.VeloraLuxuryDialog
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraPillScrollRow
import com.example.ui.components.VeloraSectionHeader
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedCategoryName
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.v130Copy
import com.example.ui.localization.v140Copy
import com.example.ui.localization.v200Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericSmallStyle
import com.example.ui.viewmodel.VeloraViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    viewModel: VeloraViewModel,
    onOpenWeeklyRecap: () -> Unit = {},
    onOpenHealthScore: () -> Unit = {},
    onOpenWealthHub: () -> Unit = {},
    onOpenIntelligence: () -> Unit = {},
    onOpenCashFlow: () -> Unit = {},
    onOpenWhatIf: () -> Unit = {},
    onOpenMonthlyReport: () -> Unit = {},
    onOpenFinancialCalendar: () -> Unit = {},
    onOpenBudgets2: () -> Unit = {}
) {
    val transactions by viewModel.transactions.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val insights by viewModel.insights.collectAsState()
    val weeklyRecap by viewModel.weeklyRecap.collectAsState()
    val healthReport by viewModel.healthReport.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()
    val spendingInsights by viewModel.v2.spendingInsights.collectAsState()

    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy = v130Copy(language)
    val copy140 = v140Copy(language)
    val copy200 = v200Copy(language)
    val locale = remember(language) { localeFor(language) }

    var showSetBudgetDialog by remember { mutableStateOf(false) }

    val cal = Calendar.getInstance()
    val curMonth = cal.get(Calendar.MONTH)
    val curYear = cal.get(Calendar.YEAR)
    val curMonthKey = "%04d-%02d".format(curYear, curMonth + 1)

    val currentMonthExpenses = remember(transactions) {
        val c = Calendar.getInstance()
        transactions.filter { tx ->
            c.timeInMillis = tx.dateMillis
            c.get(Calendar.MONTH) == curMonth && c.get(Calendar.YEAR) == curYear && tx.type == TransactionType.EXPENSE
        }
    }

    val totalCurrentMonthExpense = remember(currentMonthExpenses) {
        currentMonthExpenses.sumOf { it.amount }
    }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val donutSlices = remember(currentMonthExpenses, categoryMap, language) {
        val palette = listOf(
            Color(0xFFD4AF37), Color(0xFFEF4444), Color(0xFF0EA5E9),
            Color(0xFF10B981), Color(0xFF818CF8), Color(0xFFEC4899),
            Color(0xFFF59E0B), Color(0xFF14B8A6), Color(0xFF9CA3AF)
        )
        val grouped = currentMonthExpenses.groupBy { it.categoryId }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .toList()
            .sortedByDescending { it.second }

        grouped.mapIndexed { index, pair ->
            val rawName = categoryMap[pair.first]?.name ?: "Lainnya"
            val catName = localizedCategoryName(rawName, language)
            val color = palette[index % palette.size]
            DonutSlice(label = catName, amount = pair.second, color = color)
        }
    }

    val monthlyBarData = remember(transactions, locale) {
        val result = mutableListOf<MonthlyBarData>()
        val monthFormat = SimpleDateFormat("MMM", locale)
        val c = Calendar.getInstance()

        for (i in 5 downTo 0) {
            c.time = Date()
            c.add(Calendar.MONTH, -i)
            val m = c.get(Calendar.MONTH)
            val y = c.get(Calendar.YEAR)
            val label = monthFormat.format(c.time)

            val monthTxs = transactions.filter { tx ->
                val txCal = Calendar.getInstance().apply { timeInMillis = tx.dateMillis }
                txCal.get(Calendar.MONTH) == m && txCal.get(Calendar.YEAR) == y
            }

            val inc = monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
            val exp = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
            result.add(MonthlyBarData(monthLabel = label, income = inc, expense = exp))
        }
        result
    }

    val netWorthPoints = remember(transactions, locale) {
        val points = mutableListOf<NetWorthPoint>()
        val monthFormat = SimpleDateFormat("MMM", locale)
        val c = Calendar.getInstance()
        var runningCash = 0L

        for (i in 5 downTo 0) {
            c.time = Date()
            c.add(Calendar.MONTH, -i)
            val m = c.get(Calendar.MONTH)
            val y = c.get(Calendar.YEAR)
            val label = monthFormat.format(c.time)

            val monthTxs = transactions.filter { tx ->
                val txCal = Calendar.getInstance().apply { timeInMillis = tx.dateMillis }
                txCal.get(Calendar.MONTH) == m && txCal.get(Calendar.YEAR) == y
            }

            val inc = monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
            val exp = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
            runningCash += (inc - exp)
            points.add(NetWorthPoint(label = label, value = maxOf(0L, runningCash)))
        }
        points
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
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = strings.navAnalytics,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // VELORA 2.0 Reports & Calendar Strip (#15, #16, #18, #1)
            item {
                VeloraPillScrollRow {
                    VeloraFilterPill(
                        label = copy200.monthlyReportTitle,
                        selected = true,
                        onClick = onOpenMonthlyReport,
                        leadingIcon = Icons.Default.Summarize,
                        accentColor = VeloraGold,
                        modifier = Modifier.testTag("analytics_monthly_report_pill")
                    )
                    VeloraFilterPill(
                        label = copy200.financialCalendarTitle,
                        selected = false,
                        onClick = onOpenFinancialCalendar,
                        leadingIcon = Icons.Default.CalendarMonth,
                        accentColor = ElectricCyan,
                        modifier = Modifier.testTag("analytics_calendar_pill")
                    )
                    VeloraFilterPill(
                        label = copy200.smartBudgetTitle,
                        selected = false,
                        onClick = onOpenBudgets2,
                        leadingIcon = Icons.Default.PieChart,
                        accentColor = EmeraldIncome,
                        modifier = Modifier.testTag("analytics_budgets2_pill")
                    )
                }
            }

            // Unified Wealth Hub Shortcut Strip
            item {
                VeloraCard(
                    onClick = onOpenWealthHub,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.36f),
                    modifier = Modifier.testTag("analytics_wealth_hub_card")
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
                            Column(modifier = Modifier.weight(1f)) {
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
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = copy140.wealthHubOpenBtn,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        VeloraPillScrollRow {
                            VeloraFilterPill(
                                label = copy140.intelligenceTitle,
                                selected = true,
                                onClick = onOpenIntelligence,
                                leadingIcon = Icons.Default.AutoAwesome,
                                modifier = Modifier.testTag("analytics_intelligence_card")
                            )
                            VeloraFilterPill(
                                label = copy140.cashFlowTitle,
                                selected = false,
                                onClick = onOpenCashFlow,
                                leadingIcon = Icons.Default.Timeline,
                                accentColor = ElectricCyan,
                                modifier = Modifier.testTag("analytics_cash_flow_card")
                            )
                            VeloraFilterPill(
                                label = copy140.whatIfTitle,
                                selected = false,
                                onClick = onOpenWhatIf,
                                leadingIcon = Icons.Default.Science,
                                accentColor = EmeraldIncome,
                                modifier = Modifier.testTag("analytics_what_if_card")
                            )
                        }
                    }
                }
            }

            // #17 Spending Insights 2.0 Card (MoM, 3-month avg + sparse history notice, Movers, Merchants, Needs/Wants, Anomalies)
            item {
                SpendingInsights2Card(
                    report = spendingInsights,
                    hideBalance = hideBalance,
                    language = language
                )
            }

            // Deep-Dive Wealth Analytics Shortcuts (Weekly Recap + Health Score)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VeloraCard(
                        onClick = onOpenWeeklyRecap,
                        borderColor = ElectricCyan.copy(alpha = 0.35f),
                        modifier = Modifier.weight(1f).testTag("analytics_weekly_recap_card")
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
                                Icon(Icons.Default.CalendarViewWeek, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = copy.weeklyRecapTitle, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = copy.weeklyRecapTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (hideBalance) "Rp ••••••" else "${if (weeklyRecap.netCashFlow >= 0) "+" else ""}${FinanceCalculator.formatRupiah(weeklyRecap.netCashFlow)}",
                                style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                                color = if (weeklyRecap.netCashFlow >= 0) EmeraldIncome else CrimsonExpense
                            )
                        }
                    }

                    val healthTint = when (healthReport.grade) {
                        HealthGrade.EXCELLENT -> EmeraldIncome
                        HealthGrade.GOOD -> ElectricCyan
                        HealthGrade.FAIR -> AmberLiability
                        HealthGrade.NEEDS_ATTENTION -> CrimsonExpense
                        HealthGrade.INSUFFICIENT_DATA -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    VeloraCard(
                        onClick = onOpenHealthScore,
                        borderColor = healthTint.copy(alpha = 0.35f),
                        modifier = Modifier.weight(1f).testTag("analytics_health_score_card")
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
                                Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = healthTint, modifier = Modifier.size(20.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = copy.healthScoreTitle, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = copy.healthScoreTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            VeloraPillBadge(
                                text = healthReport.overallScore?.let { "$it/100 • ${healthReport.grade.localizedLabel(language)}" }
                                    ?: healthReport.grade.localizedLabel(language),
                                tint = healthTint
                            )
                        }
                    }
                }
            }

            // Section A: Expense Breakdown Donut Chart
            item {
                VeloraCard {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = strings.expenseBreakdown,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        ExpenseDonutChart(slices = donutSlices, totalAmount = totalCurrentMonthExpense, hideBalance = hideBalance)
                    }
                }
            }

            // Section B: Monthly Income vs Expense Bar Chart
            item {
                VeloraCard {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = strings.incomeVsExpense,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        IncomeExpenseBarChart(data = monthlyBarData, hideBalance = hideBalance)
                    }
                }
            }

            // Section C: Net Worth Growth Curve
            item {
                VeloraCard {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = strings.netWorthGrowth,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        NetWorthLineChart(points = netWorthPoints, hideBalance = hideBalance)
                    }
                }
            }

            // Section D: Monthly Budget Management
            item {
                VeloraSectionHeader(
                    title = strings.budgetsTitle,
                    trailing = {
                        TextButton(onClick = { showSetBudgetDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.setBudget, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                )
            }

            val activeBudgets = budgets.filter { it.monthYear == curMonthKey }
            if (activeBudgets.isEmpty()) {
                item {
                    VeloraEmptyState(
                        icon = Icons.Default.PieChart,
                        title = strings.budgetsTitle,
                        description = strings.emptyBudgetsHint
                    )
                }
            } else {
                items(activeBudgets, key = { it.id }) { budget ->
                    val spent = currentMonthExpenses.filter { it.categoryId == budget.categoryId }.sumOf { it.amount }
                    val rawCatName = categoryMap[budget.categoryId]?.name
                    val catName = if (rawCatName != null) localizedCategoryName(rawCatName, language) else strings.categoryLabel
                    BudgetProgressCard(
                        categoryName = catName,
                        spentAmount = spent,
                        limitAmount = budget.limitAmount
                    )
                }
            }

            // Section E: Financial Insights
            if (insights.isNotEmpty()) {
                item {
                    VeloraSectionHeader(title = strings.financialInsights)
                }

                items(insights) { insight ->
                    InsightCardItem(insight = insight)
                }
            }

            item { Spacer(modifier = Modifier.height(88.dp)) }
        }
    }

    if (showSetBudgetDialog) {
        SetBudgetDialog(
            categories = categories.filter { it.group != CategoryGroup.INCOME },
            currentMonthKey = curMonthKey,
            onDismiss = { showSetBudgetDialog = false },
            onConfirm = { catId, limit ->
                viewModel.setBudget(catId, curMonthKey, limit)
                showSetBudgetDialog = false
            }
        )
    }
}

@Composable
private fun SpendingInsights2Card(
    report: SpendingInsightsReport,
    hideBalance: Boolean,
    language: AppLanguage
) {
    val copy200 = remember(language) { v200Copy(language) }
    fun mask(v: Long): String = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(v)

    VeloraCard(
        borderColor = ElectricCyan.copy(alpha = 0.36f),
        modifier = Modifier.testTag("spending_insights_2_card")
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
                Text(
                    text = copy200.spendingInsightsTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                report.momChangePercent?.let { pct ->
                    val isUp = pct > 0
                    VeloraPillBadge(
                        text = "${if (isUp) "+" else ""}${String.format(Locale.US, "%.1f", pct)}% MoM",
                        tint = if (isUp) CrimsonExpense else EmeraldIncome
                    )
                }
            }

            if (report.hasSparseHistory) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AmberLiability.copy(alpha = 0.12f))
                        .border(1.dp, AmberLiability.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = copy200.sparseHistoryNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberLiability
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(
                        text = if (language == AppLanguage.ID) "Bulan Ini" else "This Month",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(mask(report.currentMonthExpense), style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (language == AppLanguage.ID) "Rata-rata (${report.distinctHistoryMonths} bln)" else "Avg (${report.distinctHistoryMonths} mo)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(mask(report.trailingThreeMonthAverage), style = VeloraNumericBodyStyle, color = ElectricCyan)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // Needs vs Wants
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(copy200.needsVsWantsLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                Text(
                    text = "${mask(report.needsTotal)} / ${mask(report.wantsTotal)}",
                    style = VeloraNumericSmallStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (report.categoryIncreases.isNotEmpty()) {
                val top = report.categoryIncreases.first()
                Text(
                    text = "▲ ${localizedCategoryName(top.categoryName, language)}: +${mask(top.deltaAmount)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonExpense
                )
            }

            if (report.topMerchants.isNotEmpty()) {
                Text(
                    text = "${if (language == AppLanguage.ID) "Merchant Teratas" else "Top Merchant"}: ${report.topMerchants.first().merchantName} (${mask(report.topMerchants.first().totalAmount)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
            }

            if (report.anomalies.isNotEmpty()) {
                val anomaly = report.anomalies.first()
                Text(
                    text = "⚠ ${anomaly.transaction.title} (${String.format(Locale.US, "%.1f", anomaly.multipleOfBaseline)}x baseline)",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberLiability
                )
            }
        }
    }
}

@Composable
fun BudgetProgressCard(
    categoryName: String,
    spentAmount: Long,
    limitAmount: Long
) {
    val strings = LocalAppStrings.current
    val progress = if (limitAmount > 0L) (spentAmount.toFloat() / limitAmount.toFloat()).coerceIn(0f, 1f) else 0f
    val percentage = if (limitAmount > 0L) ((spentAmount.toDouble() / limitAmount.toDouble()) * 100).toInt() else 0
    val isExceeded = spentAmount > limitAmount
    val isWarning = percentage >= 75 && !isExceeded

    val progressColor = when {
        isExceeded -> CrimsonExpense
        isWarning -> AmberLiability
        else -> EmeraldIncome
    }

    VeloraCard(cornerRadius = 16.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = categoryName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$percentage%",
                    style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                    color = progressColor
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = progressColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${strings.spentLabel}: ${FinanceCalculator.formatRupiah(spentAmount)}",
                    style = VeloraNumericSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${strings.limitLabel}: ${FinanceCalculator.formatRupiah(limitAmount)}",
                    style = VeloraNumericSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isExceeded) {
                Text(
                    text = strings.budgetExceededMsg(FinanceCalculator.formatRupiah(spentAmount - limitAmount)),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CrimsonExpense,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
fun InsightCardItem(insight: InsightCard) {
    val (icon, tint) = when (insight.type) {
        InsightType.INFO -> Pair(Icons.Default.Info, ElectricCyan)
        InsightType.WARNING -> Pair(Icons.Default.Warning, AmberLiability)
        InsightType.SUCCESS -> Pair(Icons.Default.Savings, EmeraldIncome)
        InsightType.INVESTMENT -> Pair(Icons.Default.TrendingUp, VeloraGold)
    }

    VeloraCard(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        borderColor = tint.copy(alpha = 0.3f),
        cornerRadius = 16.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = insight.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = insight.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetBudgetDialog(
    categories: List<CategoryEntity>,
    currentMonthKey: String,
    onDismiss: () -> Unit,
    onConfirm: (categoryId: Long, limitAmount: Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    var selectedCategory by remember { mutableStateOf(categories.firstOrNull()) }
    var limitStr by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = strings.setMonthlyBudgetTitle,
        subtitle = strings.setMonthlyBudgetDesc(currentMonthKey),
        headerIcon = Icons.Default.PieChart,
        confirmText = strings.save,
        confirmEnabled = selectedCategory != null && (limitStr.toLongOrNull() ?: 0L) > 0L,
        onConfirm = {
            val limit = limitStr.toLongOrNull() ?: 0L
            selectedCategory?.let {
                if (limit > 0L) {
                    onConfirm(it.id, limit)
                }
            }
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = selectedCategory?.let { localizedCategoryName(it.name, language) }
                        ?: strings.selectCategory,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    for (cat in categories) {
                        DropdownMenuItem(
                            text = { Text(localizedCategoryName(cat.name, language)) },
                            onClick = {
                                selectedCategory = cat
                                expanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = limitStr,
                onValueChange = { limitStr = it.filter { ch -> ch.isDigit() } },
                label = { Text(strings.budgetLimitInputLabel) },
                placeholder = { Text(strings.budgetLimitPlaceholder) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
            )
        }
    }
}
