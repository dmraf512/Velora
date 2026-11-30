package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.FinanceCalculator
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedCategoryName
import com.example.ui.localization.v130Copy
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericMediumStyle
import com.example.ui.theme.VeloraNumericSmallStyle
import com.example.ui.viewmodel.VeloraViewModel
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun WeeklyRecapScreen(
    viewModel: VeloraViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val recap by viewModel.weeklyRecap.collectAsState()
    val weekOffset by viewModel.weeklyRecapOffset.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()

    val language = LocalAppLanguage.current
    val copy = remember(language) { v130Copy(language) }
    val locale = remember(language) { localeFor(language) }
    val shortRangeFmt = remember(language) { SimpleDateFormat("dd MMM", locale) }
    val yearFmt = remember(language) { SimpleDateFormat("yyyy", locale) }

    fun mask(amount: Long): String = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(amount)

    val weekHeading = when (weekOffset) {
        0 -> copy.thisWeekLabel
        -1 -> copy.lastWeekLabel
        else -> "${shortRangeFmt.format(Date(recap.weekStartMillis))} – ${shortRangeFmt.format(Date(recap.weekEndMillis))}"
    }
    val dateRangeSub = "${shortRangeFmt.format(Date(recap.weekStartMillis))} – ${shortRangeFmt.format(Date(recap.weekEndMillis))} ${yearFmt.format(Date(recap.weekEndMillis))}"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp)
            .testTag("weekly_recap_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            VeloraSubScreenTopBar(
                title = copy.weeklyRecapTitle,
                subtitle = copy.weeklyRecapSub,
                onBack = onBack
            )
        }

        // Strict Monday - Sunday Selector
        item {
            VeloraCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { viewModel.setWeeklyRecapOffset(weekOffset - 1) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("weekly_prev_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = copy.lastWeekLabel)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = weekHeading,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = dateRangeSub,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { viewModel.setWeeklyRecapOffset(weekOffset + 1) },
                        enabled = weekOffset < 0,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("weekly_next_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = copy.thisWeekLabel,
                            tint = if (weekOffset < 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }

        if (recap.isEmpty) {
            item {
                VeloraEmptyState(
                    icon = Icons.Default.CalendarViewWeek,
                    title = copy.weeklyEmptyStateTitle,
                    description = copy.weeklyEmptyStateDesc,
                    accentColor = ElectricCyan
                )
            }
        } else {
            // Cash Flow Summary Hero
            item {
                VeloraHeroCard {
                    Text(
                        text = copy.weeklySurplusLabel.uppercase(locale),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${if (recap.netCashFlow >= 0) "+" else ""}${mask(recap.netCashFlow)}",
                        style = VeloraNumericMediumStyle.copy(fontSize = 24.sp),
                        color = if (recap.netCashFlow >= 0) EmeraldIncome else CrimsonExpense
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(copy.weeklyIncomeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(mask(recap.weeklyIncome), style = VeloraNumericBodyStyle, color = EmeraldIncome)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(copy.weeklyExpenseLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(mask(recap.weeklyExpense), style = VeloraNumericBodyStyle, color = CrimsonExpense)
                        }
                    }
                }
            }

            // Top Category Spotlight
            recap.largestCategory?.let { top ->
                item {
                    VeloraCard(borderColor = VeloraGold.copy(alpha = 0.4f)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = copy.topCategorySpotlight,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = localizedCategoryName(top.rawCategoryName, language),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = mask(top.totalAmount),
                                    style = VeloraNumericBodyStyle,
                                    color = VeloraGold
                                )
                                VeloraPillBadge(
                                    text = "${top.percentageOfExpense}%",
                                    tint = VeloraGold
                                )
                            }
                        }
                    }
                }
            }

            // Mon-Sun Daily Expense Trend Bar Chart
            item {
                val maxDay = (recap.dailyTrend.maxOfOrNull { it.expenseAmount } ?: 1L).coerceAtLeast(1L)
                VeloraCard {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = copy.dailySpendingTrend,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            recap.dailyTrend.forEach { day ->
                                val fraction = if (day.expenseAmount == 0L) 0.04f
                                else (day.expenseAmount.toFloat() / maxDay.toFloat()).coerceIn(0.08f, 1f)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(100.dp)
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height((100 * fraction).dp)
                                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                                .background(if (day.expenseAmount > 0L) VeloraGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = day.dayLabel,
                                        style = VeloraNumericSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Category Distribution Breakdown
            if (recap.categoryBreakdown.isNotEmpty()) {
                item {
                    VeloraCard {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = copy.categoryDistributionTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            recap.categoryBreakdown.forEach { item ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = localizedCategoryName(item.rawCategoryName, language),
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            text = "${mask(item.totalAmount)} (${item.percentageOfExpense}%)",
                                            style = VeloraNumericSmallStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (item.percentageOfExpense / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = ElectricCyan,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Week-over-Week Comparison & Notable Changes
            item {
                VeloraCard {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = copy.vsPriorWeekTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        if (!recap.hasPriorWeekData) {
                            Text(
                                text = copy.noPriorWeekComparison,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(copy.weeklyIncomeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    val incDelta = recap.incomeDeltaPct?.let { "${if (it >= 0) "+" else ""}$it%" } ?: "-"
                                    Text("${mask(recap.previousWeekIncome)} ($incDelta)", style = VeloraNumericBodyStyle, color = EmeraldIncome)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(copy.weeklyExpenseLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    val expDelta = recap.expenseDeltaPct?.let { "${if (it >= 0) "+" else ""}$it%" } ?: "-"
                                    Text("${mask(recap.previousWeekExpense)} ($expDelta)", style = VeloraNumericBodyStyle, color = CrimsonExpense)
                                }
                            }
                        }

                        if (recap.notableChanges.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = copy.notableChangesTitle,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = VeloraGold
                            )
                            recap.notableChanges.forEach { note ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                    Icon(Icons.Default.TrendingUp, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(16.dp))
                                    Text(text = note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(36.dp)) }
    }
}
