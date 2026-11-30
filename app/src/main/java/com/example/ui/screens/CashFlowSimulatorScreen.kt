package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CashFlowHorizon
import com.example.domain.CashFlowDayPoint
import com.example.domain.FinanceCalculator
import com.example.domain.ScheduledCashFlowEvent
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraEstimateBadge
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraSectionHeader
import com.example.ui.components.VeloraSegmentedBar
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.v140Copy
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
import com.example.ui.viewmodel.VeloraViewModel
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun CashFlowSimulatorScreen(
    viewModel: VeloraViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val horizon by viewModel.cashFlowHorizon.collectAsState()
    val projection by viewModel.cashFlowProjection.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()
    val language = LocalAppLanguage.current
    val isInd = language == AppLanguage.ID
    val copy = remember(language) { v140Copy(language) }
    val locale = remember(language) { localeFor(language) }
    val dateFormat = remember(language) { SimpleDateFormat("dd MMM yyyy", locale) }

    fun mask(amount: Long): String =
        if (hideBalance) "Rp ••••••••" else FinanceCalculator.formatRupiah(amount)

    val horizons = CashFlowHorizon.entries
    val selectedIdx = horizons.indexOf(horizon).coerceAtLeast(0)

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
                .testTag("cash_flow_simulator_screen"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                VeloraSubScreenTopBar(
                    title = copy.cashFlowTitle,
                    subtitle = copy.cashFlowSub,
                    onBack = onBack,
                    trailing = {
                        VeloraEstimateBadge(copy.projectedEstimateBadge)
                    }
                )
            }

            // Horizon Selector (7D / 30D / 90D / 365D)
            item {
                VeloraSegmentedBar(
                    options = horizons.map { it.localizedLabel(language) },
                    selectedIndex = selectedIdx,
                    onSelect = { idx -> viewModel.setCashFlowHorizon(horizons[idx]) },
                    itemTags = horizons.map { "cash_flow_horizon_${it.days}" }
                )
            }

            // Hero Summary: Ending Balance & Lowest Point
            item {
                val hasNegative = projection.negativeBalanceWarningDateMillis != null
                val hasLowBuffer = projection.lowBalanceWarningDateMillis != null
                val statusAccent = when {
                    hasNegative -> CrimsonExpense
                    hasLowBuffer -> AmberLiability
                    else -> EmeraldIncome
                }

                VeloraHeroCard(accentColor = statusAccent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = copy.cashFlowEndingBalanceLabel.uppercase(),
                            style = VeloraTierLabelStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                        VeloraEstimateBadge(copy.projectedEstimateBadge)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = mask(projection.projectedEndBalance),
                        style = VeloraHeroAmountStyle,
                        color = if (projection.projectedEndBalance >= 0L) MaterialTheme.colorScheme.onSurface else CrimsonExpense
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = copy.cashFlowLowestPointLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = mask(projection.minimumProjectedBalance),
                                style = VeloraNumericMediumStyle,
                                color = if (projection.minimumProjectedBalance >= 0L) ElectricCyan else CrimsonExpense
                            )
                            Text(
                                text = dateFormat.format(Date(projection.minimumBalanceDateMillis)),
                                style = VeloraNumericSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = copy.cashFlowSafeBufferLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = mask(projection.safetyBufferAmount),
                                style = VeloraNumericMediumStyle,
                                color = VeloraGold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    val warnDate = projection.negativeBalanceWarningDateMillis ?: projection.lowBalanceWarningDateMillis
                    VeloraPillBadge(
                        text = if (warnDate != null) {
                            "${copy.cashFlowWarningDateLabel}: ${dateFormat.format(Date(warnDate))}"
                        } else {
                            copy.cashFlowNoWarningStatus
                        },
                        tint = statusAccent,
                        icon = if (warnDate != null) Icons.Default.Warning else null
                    )
                }
            }

            // Trajectory Chart
            item {
                VeloraCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VeloraSectionHeader(
                            title = copy.cashFlowTrajectoryHeader,
                            subtitle = "${horizon.localizedLabel(language)} • ${copy.projectedEstimateBadge}"
                        )
                        CashFlowTrajectoryChart(
                            points = projection.points,
                            safetyBuffer = projection.safetyBufferAmount,
                            hideBalance = hideBalance
                        )
                        Text(
                            text = projection.estimateDisclaimer,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Actual Trailing Daily Baseline Card
            item {
                VeloraCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = copy.cashFlowBaselineTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = copy.cashFlowDailyIncomeRate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = mask(projection.dailyAverageIncomeBaseline),
                                    style = VeloraNumericBodyStyle,
                                    color = EmeraldIncome
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = copy.cashFlowDailyExpenseRate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = mask(projection.dailyAverageExpenseBaseline),
                                    style = VeloraNumericBodyStyle,
                                    color = CrimsonExpense
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        Text(
                            text = copy.cashFlowHonestyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Upcoming Scheduled Bills & Goal Milestones
            item {
                VeloraSectionHeader(
                    eyebrow = if (isInd) "OUTFLOW TERJADWAL" else "SCHEDULED OUTFLOWS",
                    title = copy.cashFlowScheduledItemsHeader,
                    trailing = {
                        VeloraPillBadge(
                            text = "${projection.upcomingEvents.size}",
                            tint = VeloraGold
                        )
                    }
                )
            }

            if (projection.upcomingEvents.isEmpty()) {
                item {
                    VeloraEmptyState(
                        icon = Icons.Default.EventNote,
                        title = copy.cashFlowNoScheduledItems,
                        description = if (isInd) {
                            "Tagihan berulang aktif & rencana setoran target Anda akan tampil di sini."
                        } else {
                            "Active recurring bills & planned goal deposits within this horizon appear here."
                        }
                    )
                }
            } else {
                items(projection.upcomingEvents) { ev ->
                    ScheduledEventRow(
                        event = ev,
                        formattedDate = dateFormat.format(Date(ev.dateMillis)),
                        formattedAmount = mask(ev.amount),
                        isInd = isInd
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun CashFlowTrajectoryChart(
    points: List<CashFlowDayPoint>,
    safetyBuffer: Long,
    hideBalance: Boolean
) {
    if (points.size < 2) return
    val lineColor = ElectricCyan
    val bufferColor = VeloraGold
    val zeroColor = CrimsonExpense
    val outlineColor = MaterialTheme.colorScheme.outline

    val minVal = minOf(points.minOf { it.projectedBalance }, safetyBuffer, 0L).toDouble()
    val maxVal = maxOf(points.maxOf { it.projectedBalance }, safetyBuffer, 1L).toDouble()
    val span = (maxVal - minVal).coerceAtLeast(1.0)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .border(1.dp, outlineColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                fun yFor(value: Long): Float {
                    val ratio = ((value.toDouble() - minVal) / span).toFloat().coerceIn(0f, 1f)
                    return h - (ratio * h)
                }

                // Zero reference line
                val yZero = yFor(0L)
                drawLine(
                    color = zeroColor.copy(alpha = 0.45f),
                    start = Offset(0f, yZero),
                    end = Offset(w, yZero),
                    strokeWidth = 1.5f
                )

                // Safety buffer dashed line
                if (safetyBuffer > 0L) {
                    val yBuf = yFor(safetyBuffer)
                    drawLine(
                        color = bufferColor.copy(alpha = 0.8f),
                        start = Offset(0f, yBuf),
                        end = Offset(w, yBuf),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                }

                val path = Path()
                val fillPath = Path()
                val stepX = w / (points.size - 1).coerceAtLeast(1)

                points.forEachIndexed { idx, pt ->
                    val x = idx * stepX
                    val y = yFor(pt.projectedBalance)
                    if (idx == 0) {
                        path.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        path.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == points.lastIndex) {
                        fillPath.lineTo(x, h)
                        fillPath.close()
                    }
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)
                    )
                )
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().label,
                style = VeloraNumericSmallStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = points[points.size / 2].label,
                style = VeloraNumericSmallStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (hideBalance) points.last().label
                else "${points.last().label} (${FinanceCalculator.formatRupiah(points.last().projectedBalance)})",
                style = VeloraNumericSmallStyle,
                color = lineColor
            )
        }
    }
}

@Composable
private fun ScheduledEventRow(
    event: ScheduledCashFlowEvent,
    formattedDate: String,
    formattedAmount: String,
    isInd: Boolean
) {
    val isBill = event.kind == "BILL"
    val accent = if (isBill) AmberLiability else ElectricCyan
    VeloraCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isBill) Icons.Default.ReceiptLong else Icons.Default.Savings,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$formattedDate • ${
                        if (isBill) (if (isInd) "Tagihan" else "Bill")
                        else (if (isInd) "Rencana Target" else "Goal Deposit")
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "-$formattedAmount",
                style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                color = CrimsonExpense
            )
        }
    }
}
