package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGoldChampagne
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraTierLabelStyle
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin

/**
 * VELORA 2.0 Motion, Microinteraction, Skeleton Shimmer (#40-#43) & Modern Tile Primitives (#32).
 */
fun Modifier.veloraPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "velora_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

fun Modifier.veloraShimmer(
    enabled: Boolean = true,
    highlightColor: Color = VeloraGoldChampagne.copy(alpha = 0.22f)
): Modifier = composed {
    if (!enabled) return@composed this
    val transition = rememberInfiniteTransition(label = "velora_shimmer")
    val shift by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "velora_shimmer_shift"
    )
    val baseColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val startX = w * shift
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(baseColor.copy(alpha = 0f), highlightColor, baseColor.copy(alpha = 0f)),
                start = Offset(startX - w * 0.4f, 0f),
                end = Offset(startX + w * 0.4f, h)
            )
        )
    }
}

@Composable
fun rememberAnimatedRupiahValue(targetAmount: Long, durationMs: Int = 550): Long {
    val anim = remember { Animatable(targetAmount.toFloat()) }
    LaunchedEffect(targetAmount) {
        anim.animateTo(
            targetValue = targetAmount.toFloat(),
            animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
        )
    }
    return anim.value.roundToLong()
}

@Composable
fun rememberAnimatedPercent(targetPct: Int, durationMs: Int = 550): Int {
    val anim by animateIntAsState(
        targetValue = targetPct,
        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        label = "velora_anim_pct"
    )
    return anim
}

@Composable
fun VeloraStaggeredEntrance(
    visible: Boolean = true,
    index: Int = 0,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(durationMillis = 260, delayMillis = (index.coerceAtMost(6) * 45))
        ) + slideInVertically(
            initialOffsetY = { it / 5 },
            animationSpec = tween(durationMillis = 280, delayMillis = (index.coerceAtMost(6) * 45))
        )
    ) {
        content()
    }
}

@Composable
fun VeloraSkeletonCard(
    modifier: Modifier = Modifier,
    height: Dp = 92.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            .veloraShimmer(enabled = true)
    )
}

@Composable
fun VeloraMetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val tileShape = RoundedCornerShape(18.dp)
    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        interactionSource = interactionSource,
        color = MaterialTheme.colorScheme.surface,
        shape = tileShape,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        modifier = modifier.veloraPressScale(interactionSource)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = label.uppercase(),
                    style = VeloraTierLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun VeloraMilestoneBurst(
    triggerKey: Any?,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey != null) {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing))
        }
    }
    if (progress.value <= 0f || progress.value >= 1f) return
    val particles = remember {
        listOf(
            0f to VeloraGoldChampagne,
            0.55f to ElectricCyan,
            1.1f to EmeraldIncome,
            1.7f to VeloraGoldChampagne,
            2.3f to ElectricCyan,
            2.9f to EmeraldIncome,
            3.5f to VeloraGoldChampagne,
            4.1f to ElectricCyan,
            4.8f to EmeraldIncome,
            5.5f to VeloraGoldChampagne
        )
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val p = progress.value
        val maxR = size.minDimension * 0.45f
        particles.forEachIndexed { idx, (angle, color) ->
            val r = maxR * p * (0.65f + (idx % 3) * 0.15f)
            val x = center.x + cos(angle) * r
            val y = center.y + sin(angle) * r
            drawCircle(
                color = color.copy(alpha = (1f - p).coerceIn(0f, 1f)),
                radius = (4.dp.toPx() * (1f - p * 0.5f)),
                center = Offset(x, y)
            )
        }
    }
}
