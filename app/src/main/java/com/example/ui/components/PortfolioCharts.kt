package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.FinanceCalculator
import com.example.domain.InvestmentAllocationData
import com.example.domain.InvestmentPerformanceSeries
import com.example.domain.PerformanceTimeframe
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraGoldChampagne
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericSmallStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun InvestmentAllocationCard(
    allocation: InvestmentAllocationData,
    hideBalance: Boolean
) {
    val strings = LocalAppStrings.current
    VeloraCard(cornerRadius = 20.dp) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.PieChart, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(20.dp))
                Text(
                    text = if (strings.tabOverview == "Overview") "Asset Allocation" else "Alokasi Aset Investasi",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (allocation.totalMarketValue <= 0L) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.allocationEmptyText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Box(
                        modifier = Modifier.size(124.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val stockSweep = (allocation.stockPercentage.toFloat() / 100f) * 360f
                        val fundSweep = 360f - stockSweep
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Canvas(modifier = Modifier.size(120.dp)) {
                            val strokeWidth = 22f
                            val diameter = size.minDimension - strokeWidth
                            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                            val arcSize = Size(diameter, diameter)

                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth)
                            )

                            if (allocation.stockMarketValue > 0L) {
                                drawArc(
                                    color = VeloraGold,
                                    startAngle = -90f,
                                    sweepAngle = stockSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                )
                            }

                            if (allocation.mutualFundMarketValue > 0L) {
                                drawArc(
                                    color = ElectricCyan,
                                    startAngle = -90f + stockSweep,
                                    sweepAngle = fundSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = strings.totalLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "100%",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AllocationLegendRow(
                            color = VeloraGold,
                            label = if (strings.tabOverview == "Overview") "IDX Stocks" else "Saham (IDX)",
                            percentage = allocation.stockPercentage,
                            amountText = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(allocation.stockMarketValue)
                        )
                        AllocationLegendRow(
                            color = ElectricCyan,
                            label = strings.mutualFundsShort,
                            percentage = allocation.mutualFundPercentage,
                            amountText = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(allocation.mutualFundMarketValue)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AllocationLegendRow(
    color: Color,
    label: String,
    percentage: Double,
    amountText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = amountText,
                    style = VeloraNumericSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = String.format(Locale.US, "%.1f%%", percentage),
            style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}

@Composable
fun InvestmentPerformanceCard(
    series: InvestmentPerformanceSeries,
    selectedTimeframe: PerformanceTimeframe,
    onSelectTimeframe: (PerformanceTimeframe) -> Unit,
    hideBalance: Boolean
) {
    val strings = LocalAppStrings.current
    val isPositive = series.changeAmount >= 0L
    val lineColor = if (isPositive) EmeraldIncome else CrimsonExpense
    var scrubbedIdx by remember(series.points) { mutableStateOf<Int?>(null) }
    val drawProgress = remember { Animatable(0f) }

    LaunchedEffect(series.points) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(1f, animationSpec = tween(durationMillis = 650))
    }

    VeloraCard(cornerRadius = 20.dp) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, tint = lineColor, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (strings.tabOverview == "Overview") "Portfolio Performance" else "Performa Portofolio",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (series.points.isNotEmpty()) {
                    Text(
                        text = if (hideBalance) "••••" else "${if (isPositive) "+" else ""}${FinanceCalculator.formatRupiah(series.changeAmount)} (${String.format(Locale.US, "%.2f", series.changePercent)}%)",
                        style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = lineColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (tf in PerformanceTimeframe.values()) {
                    val active = tf == selectedTimeframe
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) VeloraGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                1.dp,
                                if (active) VeloraGold else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectTimeframe(tf) }
                            .padding(vertical = 8.dp)
                            .testTag("perf_timeframe_${tf.label}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tf.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) VeloraGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            scrubbedIdx?.let { idx ->
                series.points.getOrNull(idx)?.let { pt ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(pt.label, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Text(
                            text = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(pt.portfolioValue),
                            style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = VeloraGoldChampagne
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (series.points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.perfEmptyText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .pointerInput(series.points) {
                            detectTapGestures { offset ->
                                val step = ((size.width - 24f) / (series.points.size - 1).coerceAtLeast(1)).coerceAtLeast(1f)
                                val idx = ((offset.x - 12f) / step).roundToInt().coerceIn(0, series.points.lastIndex)
                                scrubbedIdx = if (scrubbedIdx == idx) null else idx
                            }
                        }
                        .pointerInput(series.points) {
                            detectDragGestures(
                                onDragEnd = { },
                                onDragCancel = { },
                                onDrag = { change, _ ->
                                    val step = ((size.width - 24f) / (series.points.size - 1).coerceAtLeast(1)).coerceAtLeast(1f)
                                    scrubbedIdx = ((change.position.x - 12f) / step).roundToInt().coerceIn(0, series.points.lastIndex)
                                }
                            )
                        }
                ) {
                    val paddingH = 12f
                    val paddingV = 14f
                    val plotW = (size.width - paddingH * 2).coerceAtLeast(1f)
                    val plotH = (size.height - paddingV * 2).coerceAtLeast(1f)

                    val values = series.points.map { it.portfolioValue.toFloat() }
                    val minVal = values.minOrNull() ?: 0f
                    val maxVal = values.maxOrNull() ?: 0f
                    val range = (maxVal - minVal).takeIf { it > 0f } ?: (maxVal.takeIf { it > 0f } ?: 1f)

                    for (step in 0..2) {
                        val y = paddingV + plotH * (step / 2f)
                        drawLine(
                            color = gridColor,
                            start = Offset(paddingH, y),
                            end = Offset(size.width - paddingH, y),
                            strokeWidth = 1.5f
                        )
                    }

                    val coords = series.points.mapIndexed { idx, pt ->
                        val x = if (series.points.size == 1) {
                            paddingH + plotW / 2f
                        } else {
                            paddingH + (idx.toFloat() / (series.points.size - 1).toFloat()) * plotW
                        }
                        val normY = (if (maxVal == minVal) 0.5f else (pt.portfolioValue.toFloat() - minVal) / range) * drawProgress.value
                        val y = paddingV + plotH - (normY * plotH)
                        Offset(x, y)
                    }

                    if (coords.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                val prev = coords[i - 1]
                                val curr = coords[i]
                                val cx = (prev.x + curr.x) / 2f
                                cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                            }
                        }

                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(coords.last().x, paddingV + plotH)
                            lineTo(coords.first().x, paddingV + plotH)
                            close()
                        }

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                                startY = paddingV,
                                endY = paddingV + plotH
                            )
                        )

                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    scrubbedIdx?.let { idx ->
                        coords.getOrNull(idx)?.let { focus ->
                            drawLine(
                                color = ElectricCyan.copy(alpha = 0.7f),
                                start = Offset(focus.x, paddingV),
                                end = Offset(focus.x, paddingV + plotH),
                                strokeWidth = 2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )
                        }
                    }

                    coords.forEachIndexed { idx, pt ->
                        val isFocus = scrubbedIdx == idx
                        drawCircle(
                            color = if (isFocus) ElectricCyan else lineColor,
                            radius = if (isFocus) 8f else 5f,
                            center = pt
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = series.points.first().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (series.points.size >= 3) {
                        Text(
                            text = series.points[series.points.size / 2].label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = series.points.last().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (series.hasLimitedHistory) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.perfLimitedHistoryNote,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
