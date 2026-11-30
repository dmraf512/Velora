package com.example.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.BudgetPeriodType
import com.example.domain.BudgetEngine2
import com.example.domain.CalendarItemType
import com.example.domain.FinanceCalculator
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.v200Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.VeloraGoldChampagne
import com.example.ui.theme.VeloraNumericSmallStyle
import com.example.ui.viewmodel.VeloraViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun FinancialCalendarScreen(
    viewModel: VeloraViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val language = LocalAppLanguage.current
    val copy = remember(language) { v200Copy(language) }
    val isId = language == AppLanguage.ID

    val calendarMonth by viewModel.v2.financialCalendarMonth.collectAsState()
    val monthKey by viewModel.v2.selectedReportMonthKey.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()

    var selectedDay by remember(monthKey) { mutableIntStateOf(Calendar.getInstance().get(Calendar.DAY_OF_MONTH)) }

    fun shiftMonth(delta: Int) {
        val (start, _) = BudgetEngine2.periodBounds(BudgetPeriodType.MONTHLY, monthKey)
        val cal = Calendar.getInstance().apply {
            timeInMillis = start
            add(Calendar.MONTH, delta)
        }
        viewModel.v2.setSelectedReportMonthKey(SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time))
    }

    val activeDayObj = calendarMonth.days.find { it.dayOfMonth == selectedDay }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                VeloraSubScreenTopBar(
                    title = copy.financialCalendarTitle,
                    subtitle = calendarMonth.monthKey,
                    onBack = onBack,
                    modifier = Modifier.veloraContentWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .veloraContentWidth()
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { shiftMonth(-1) }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Prev")
                    }
                    Text(calendarMonth.monthKey, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = VeloraGoldChampagne)
                    IconButton(onClick = { shiftMonth(1) }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next")
                    }
                }
            }

            // Month 7-column Grid
            item {
                VeloraCard(modifier = Modifier.veloraContentWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val weeks = calendarMonth.days.chunked(7)
                        weeks.forEach { weekDays ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                weekDays.forEach { day ->
                                    val isSelected = day.dayOfMonth == selectedDay
                                    val hasEvents = day.events.isNotEmpty()
                                    val hasDue = day.events.any { it.type == CalendarItemType.RECURRING_BILL || it.type == CalendarItemType.DEBT_DUE }
                                    val hasCorp = day.events.any { it.type == CalendarItemType.CORPORATE_ACTION }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) VeloraGoldChampagne.copy(alpha = 0.22f)
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) VeloraGoldChampagne else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedDay = day.dayOfMonth }
                                            .padding(4.dp)
                                    ) {
                                        Text(
                                            text = day.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) VeloraGoldChampagne else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.align(Alignment.TopCenter)
                                        )
                                        if (hasEvents) {
                                            Row(
                                                modifier = Modifier.align(Alignment.BottomCenter),
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                if (day.totalIncome > 0L) Box(Modifier.size(5.dp).clip(CircleShape).background(EmeraldIncome))
                                                if (day.totalExpense > 0L) Box(Modifier.size(5.dp).clip(CircleShape).background(CrimsonExpense))
                                                if (hasDue) Box(Modifier.size(5.dp).clip(CircleShape).background(AmberLiability))
                                                if (hasCorp) Box(Modifier.size(5.dp).clip(CircleShape).background(ElectricCyan))
                                            }
                                        }
                                    }
                                }
                                repeat(7 - weekDays.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.veloraContentWidth().fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isId) "Agenda Tanggal $selectedDay" else "Schedule for Day $selectedDay",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    activeDayObj?.let { d ->
                        if (d.totalIncome > 0L || d.totalExpense > 0L) {
                            Text(
                                text = if (hideBalance) "••••" else "+${FinanceCalculator.formatCompact(d.totalIncome)} / -${FinanceCalculator.formatCompact(d.totalExpense)}",
                                style = VeloraNumericSmallStyle,
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }

            val dayEvents = activeDayObj?.events.orEmpty()
            if (dayEvents.isEmpty()) {
                item {
                    VeloraEmptyState(
                        icon = Icons.Default.CalendarMonth,
                        title = if (isId) "Tidak ada agenda" else "No scheduled events",
                        description = if (isId) "Pilih tanggal bertitik warna untuk melihat detail transaksi, tagihan, cicilan, atau dividen." else "Select a marked day to inspect transactions, bills, debt dues, or dividends.",
                        modifier = Modifier.veloraContentWidth()
                    )
                }
            } else {
                items(dayEvents) { ev ->
                    val badgeColor = when (ev.type) {
                        CalendarItemType.TRANSACTION_SUMMARY -> if (ev.isInflow) EmeraldIncome else CrimsonExpense
                        CalendarItemType.RECURRING_BILL -> AmberLiability
                        CalendarItemType.DEBT_DUE -> CrimsonExpense
                        CalendarItemType.CORPORATE_ACTION -> ElectricCyan
                        CalendarItemType.GOAL_TARGET -> VeloraGoldChampagne
                        CalendarItemType.PENDING_SWITCH_SETTLEMENT -> IndigoAccent
                    }
                    VeloraCard(modifier = Modifier.veloraContentWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                VeloraPillBadge(text = ev.type.name.replace('_', ' '), tint = badgeColor)
                                Text(ev.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            }
                            ev.amount?.let { amt ->
                                Text(
                                    text = if (hideBalance) "••••" else FinanceCalculator.formatRupiah(amt),
                                    style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                                    color = badgeColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
