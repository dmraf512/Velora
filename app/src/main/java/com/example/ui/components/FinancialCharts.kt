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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.FinanceCalculator
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraGoldChampagne
import com.example.ui.theme.VeloraNumericSmallStyle
import kotlin.math.roundToInt

data class DonutSlice(
    val label: String,
    val amount: Long,
    val color: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseDonutChart(
    slices: List<DonutSlice>,
    totalAmount: Long,
    modifier: Modifier = Modifier,
    hideBalance: Boolean = false
) {
    val strings = LocalAppStrings.current
    if (slices.isEmpty() || totalAmount <= 0L) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = strings.expenseChartEmpty,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val progress = remember { Animatable(0f) }
    var selectedSliceIdx by remember(slices) { mutableStateOf<Int?>(null) }

    LaunchedEffect(slices) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 720))
    }

    val activeSlice = selectedSliceIdx?.let { slices.getOrNull(it) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(204.dp)
        ) {
            Canvas(modifier = Modifier.size(192.dp)) {
                var startAngle = -90f
                val baseStroke = 30.dp.toPx()
                val radius = (size.minDimension - baseStroke - 8.dp.toPx()) / 2
                val topLeft = Offset((size.width - radius * 2) / 2, (size.height - radius * 2) / 2)
                val arcSize = Size(radius * 2, radius * 2)

                slices.forEachIndexed { idx, slice ->
                    val sweepAngle = ((slice.amount.toFloat() / totalAmount.toFloat()) * 360f) * progress.value
                    val isSelected = selectedSliceIdx == idx
                    val dimmed = selectedSliceIdx != null && !isSelected
                    if (sweepAngle > 0f) {
                        drawArc(
                            color = if (dimmed) slice.color.copy(alpha = 0.35f) else slice.color,
                            startAngle = startAngle,
                            sweepAngle = (sweepAngle - 1.5f).coerceAtLeast(0.5f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(
                                width = if (isSelected) baseStroke + 6.dp.toPx() else baseStroke,
                                cap = StrokeCap.Butt
                            )
                        )
                        startAngle += sweepAngle
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = activeSlice?.label ?: strings.totalLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = activeSlice?.color ?: MaterialTheme.colorScheme.onSurfaceVariant
                )
                val displayAmt = activeSlice?.amount ?: totalAmount
                Text(
                    text = if (hideBalance) "Rp ••••••" else FinanceCalculator.formatRupiah(displayAmt),
                    style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.take(6).forEachIndexed { idx, slice ->
                val pct = ((slice.amount.toDouble() / totalAmount.toDouble()) * 100).toInt()
                val selected = selectedSliceIdx == idx
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) slice.color.copy(alpha = 0.16f) else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (selected) slice.color else Color.Transparent,
                            shape = RoundedCornerShape(50)
                        )
                        .clickable { selectedSliceIdx = if (selected) null else idx }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(slice.color)
                    )
                    Text(
                        text = "${slice.label} ($pct%)",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

data class MonthlyBarData(
    val monthLabel: String,
    val income: Long,
    val expense: Long
)

@Composable
fun IncomeExpenseBarChart(
    data: List<MonthlyBarData>,
    modifier: Modifier = Modifier,
    hideBalance: Boolean = false
) {
    val strings = LocalAppStrings.current
    if (data.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = strings.monthlyBarEmpty,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val maxVal = remember(data) {
        val peak = data.maxOfOrNull { maxOf(it.income, it.expense) } ?: 1L
        if (peak <= 0L) 1L else peak
    }

    var activeIdx by remember(data) { mutableStateOf<Int?>(null) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(data) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(700))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        activeIdx?.let { idx ->
            data.getOrNull(idx)?.let { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(item.monthLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = VeloraGoldChampagne)
                    Text(
                        text = if (hideBalance) "+•••• / -••••" else "+${FinanceCalculator.formatCompact(item.income)}  •  -${FinanceCalculator.formatCompact(item.expense)}",
                        style = VeloraNumericSmallStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            data.forEachIndexed { idx, item ->
                val incomeHeightFraction = ((item.income.toFloat() / maxVal.toFloat()) * progress.value).coerceIn(0.02f, 1f)
                val expenseHeightFraction = ((item.expense.toFloat() / maxVal.toFloat()) * progress.value).coerceIn(0.02f, 1f)
                val isSelected = activeIdx == idx

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { activeIdx = if (isSelected) null else idx }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.height(146.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(if (isSelected) 14.dp else 11.dp)
                                .height((146 * incomeHeightFraction).dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(EmeraldIncome, EmeraldIncome.copy(alpha = 0.55f))
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .width(if (isSelected) 14.dp else 11.dp)
                                .height((146 * expenseHeightFraction).dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(CrimsonExpense, CrimsonExpense.copy(alpha = 0.55f))
                                    )
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = item.monthLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (isSelected) VeloraGoldChampagne else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(EmeraldIncome))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.income, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(CrimsonExpense))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.expense, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

data class NetWorthPoint(
    val label: String,
    val value: Long
)

@Composable
fun NetWorthLineChart(
    points: List<NetWorthPoint>,
    modifier: Modifier = Modifier,
    hideBalance: Boolean = false
) {
    val strings = LocalAppStrings.current
    if (points.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(150.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = strings.netWorthChartEmpty,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val minVal = points.minOf { it.value }
    val maxVal = points.maxOf { it.value }
    val range = if (maxVal == minVal) 1L else (maxVal - minVal)

    var scrubbedIndex by remember(points) { mutableStateOf<Int?>(null) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(points) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(720))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        scrubbedIndex?.let { idx ->
            points.getOrNull(idx)?.let { pt ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(pt.label, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Text(
                        text = if (hideBalance) "Rp ••••••••" else FinanceCalculator.formatRupiah(pt.value),
                        style = VeloraNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = VeloraGoldChampagne
                    )
                }
            }
        }

        val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val stepX = (size.width.toFloat() / (points.size - 1).coerceAtLeast(1)).coerceAtLeast(1f)
                        val idx = (offset.x / stepX).roundToInt().coerceIn(0, points.lastIndex)
                        scrubbedIndex = if (scrubbedIndex == idx) null else idx
                    }
                }
                .pointerInput(points) {
                    detectDragGestures(
                        onDragEnd = { },
                        onDragCancel = { },
                        onDrag = { change, _ ->
                            val stepX = (size.width.toFloat() / (points.size - 1).coerceAtLeast(1)).coerceAtLeast(1f)
                            scrubbedIndex = (change.position.x / stepX).roundToInt().coerceIn(0, points.lastIndex)
                        }
                    )
                }
        ) {
            val width = size.width
            val height = size.height
            val stepX = width / (points.size - 1)

            val linePath = Path()
            val fillPath = Path()

            val coordinates = points.mapIndexed { index, point ->
                val x = index * stepX
                val normalizedY = ((point.value - minVal).toFloat() / range.toFloat()) * progress.value
                val y = height - (normalizedY * (height - 24f)) - 12f
                Offset(x, y)
            }

            linePath.moveTo(coordinates.first().x, coordinates.first().y)
            fillPath.moveTo(coordinates.first().x, height)
            fillPath.lineTo(coordinates.first().x, coordinates.first().y)

            for (i in 1 until coordinates.size) {
                val prev = coordinates[i - 1]
                val curr = coordinates[i]
                val controlX = (prev.x + curr.x) / 2
                linePath.cubicTo(controlX, prev.y, controlX, curr.y, curr.x, curr.y)
                fillPath.cubicTo(controlX, prev.y, controlX, curr.y, curr.x, curr.y)
            }

            fillPath.lineTo(coordinates.last().x, height)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        VeloraGold.copy(alpha = 0.34f),
                        ElectricCyan.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                ),
                style = Fill
            )

            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(listOf(VeloraGold, ElectricCyan)),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            scrubbedIndex?.let { idx ->
                coordinates.getOrNull(idx)?.let { focus ->
                    drawLine(
                        color = gridColor.copy(alpha = 0.85f),
                        start = Offset(focus.x, 0f),
                        end = Offset(focus.x, height),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                }
            }

            coordinates.forEachIndexed { idx, offset ->
                val selected = scrubbedIndex == idx
                drawCircle(
                    color = if (selected) VeloraGoldChampagne else ElectricCyan,
                    radius = if (selected) 6.dp.toPx() else 4.dp.toPx(),
                    center = offset
                )
                drawCircle(color = Color.White, radius = 2.dp.toPx(), center = offset)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            for (p in points) {
                Text(
                    text = p.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp
                )
            }
        }
    }
}
