package com.example.ui.screens

import android.animation.ValueAnimator
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.CardSurfaceDark
import com.example.ui.theme.CardSurfaceLight
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDeep
import com.example.ui.theme.LocalVeloraDarkTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PlatinumBg
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.theme.VeloraDisplayFontFamily
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraGoldChampagne
import com.example.ui.theme.VeloraGoldDark
import com.example.ui.theme.VeloraGoldLight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val VeloraLuxOutEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

@Composable
fun IntroScreen(
    onFinished: () -> Unit,
    reducedMotionOverride: Boolean? = null
) {
    val strings = LocalAppStrings.current
    val isDarkTheme = LocalVeloraDarkTheme.current
    val context = LocalContext.current
    val currentOnFinished by rememberUpdatedState(onFinished)

    val reduceMotion = remember(context, reducedMotionOverride) {
        reducedMotionOverride ?: runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f || !ValueAnimator.areAnimatorsEnabled()
        }.getOrDefault(false)
    }

    var hasCompleted by remember { mutableStateOf(false) }
    val completeOnce: () -> Unit = {
        if (!hasCompleted) {
            hasCompleted = true
            currentOnFinished()
        }
    }

    // Theme-aware luxury fintech palette tokens
    val bgColors = if (isDarkTheme) {
        listOf(Color(0xFF111827), ObsidianBg)
    } else {
        listOf(PlatinumBg, CardSurfaceLight)
    }
    val primaryGold = if (isDarkTheme) VeloraGoldChampagne else VeloraGoldDark
    val secondaryGold = if (isDarkTheme) VeloraGoldLight else VeloraGold
    val accentCyan = if (isDarkTheme) ElectricCyan else ElectricCyanDeep
    val wordmarkColor = if (isDarkTheme) VeloraGoldChampagne else TextPrimaryLight
    val taglineColor = if (isDarkTheme) TextSecondaryDark else TextSecondaryLight
    val skipContainerColor = if (isDarkTheme) {
        CardSurfaceDark.copy(alpha = 0.72f)
    } else {
        CleanWhite.copy(alpha = 0.88f)
    }
    val skipBorderColor = if (isDarkTheme) {
        VeloraGoldChampagne.copy(alpha = 0.38f)
    } else {
        CardBorderLight
    }
    val skipTextColor = if (isDarkTheme) ElectricCyan else ElectricCyanDeep

    // Frame-0 visible posture or immediate settled reduced-motion posture
    val orbitalProgress = remember(reduceMotion) { Animatable(if (reduceMotion) 1f else 0.12f) }
    val ringSettleAlpha = remember(reduceMotion) { Animatable(if (reduceMotion) 1f else 0.50f) }
    val logoScale = remember(reduceMotion) { Animatable(if (reduceMotion) 1f else 0.96f) }
    val auraAlpha = remember(reduceMotion) { Animatable(if (reduceMotion) 1f else 0.40f) }
    val textAlpha = remember(reduceMotion) { Animatable(if (reduceMotion) 1f else 0f) }
    val textSlideY = remember(reduceMotion) { Animatable(if (reduceMotion) 0f else 10f) }
    val sheenProgress = remember(reduceMotion) { Animatable(if (reduceMotion) 1.45f else -0.35f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            delay(480)
            completeOnce()
            return@LaunchedEffect
        }

        launch {
            orbitalProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 700, easing = VeloraLuxOutEasing)
            )
        }
        launch {
            ringSettleAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 600, easing = VeloraLuxOutEasing)
            )
        }
        launch {
            auraAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(160)
            launch {
                textAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 340, easing = VeloraLuxOutEasing)
                )
            }
            launch {
                textSlideY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 360, easing = VeloraLuxOutEasing)
                )
            }
        }
        launch {
            delay(360)
            sheenProgress.animateTo(
                targetValue = 1.45f,
                animationSpec = tween(durationMillis = 660, easing = LinearEasing)
            )
        }
        delay(1500)
        completeOnce()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = bgColors,
                    radius = 1280f
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("velora_intro_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 28.dp)
        ) {
            Box(
                modifier = Modifier.size(108.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .requiredSize(240.dp)
                        .testTag("velora_intro_ribbon_canvas")
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val sweepRatio = orbitalProgress.value
                    val settle = ringSettleAlpha.value

                    // Theme-calibrated radial aura halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                secondaryGold.copy(alpha = (if (isDarkTheme) 0.24f else 0.18f) * auraAlpha.value),
                                accentCyan.copy(alpha = (if (isDarkTheme) 0.12f else 0.08f) * auraAlpha.value),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = size.minDimension * 0.42f
                        ),
                        radius = size.minDimension * 0.42f,
                        center = Offset(cx, cy)
                    )

                    // Inner metallic gold precision orbital arc converging around the 108.dp aperture
                    val goldRadius = 46.dp.toPx() * logoScale.value
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                primaryGold.copy(alpha = 0.35f * settle),
                                primaryGold.copy(alpha = 0.92f * settle),
                                secondaryGold.copy(alpha = 0.95f * settle),
                                primaryGold.copy(alpha = 0.45f * settle)
                            ),
                            center = Offset(cx, cy)
                        ),
                        startAngle = -90f + (1f - sweepRatio) * 140f,
                        sweepAngle = 360f * sweepRatio,
                        useCenter = false,
                        topLeft = Offset(cx - goldRadius, cy - goldRadius),
                        size = Size(goldRadius * 2f, goldRadius * 2f),
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Outer horizon cyan counter-arc
                    val cyanRadius = 54.dp.toPx() * logoScale.value
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                accentCyan.copy(alpha = 0.16f * settle),
                                accentCyan.copy(alpha = 0.82f * settle),
                                accentCyan.copy(alpha = 0.55f * settle),
                                accentCyan.copy(alpha = 0.20f * settle)
                            ),
                            center = Offset(cx, cy)
                        ),
                        startAngle = 90f - (1f - sweepRatio) * 160f,
                        sweepAngle = -(320f * sweepRatio),
                        useCenter = false,
                        topLeft = Offset(cx - cyanRadius, cy - cyanRadius),
                        size = Size(cyanRadius * 2f, cyanRadius * 2f),
                        style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .scale(logoScale.value),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_velora_mark),
                        contentDescription = strings.veloraLogoDesc,
                        modifier = Modifier
                            .size(60.dp)
                            .testTag("velora_intro_logo")
                    )

                    if (!reduceMotion) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val xCenter = size.width * sheenProgress.value
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        secondaryGold.copy(alpha = if (isDarkTheme) 0.28f else 0.22f),
                                        accentCyan.copy(alpha = 0.12f),
                                        Color.Transparent
                                    ),
                                    start = Offset(xCenter - 36f, 0f),
                                    end = Offset(xCenter + 36f, size.height)
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset { IntOffset(0, textSlideY.value.roundToInt()) }
                    .alpha(textAlpha.value)
            ) {
                Text(
                    text = "VELORA",
                    fontFamily = VeloraDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    letterSpacing = 7.sp,
                    color = wordmarkColor,
                    modifier = Modifier.testTag("velora_intro_wordmark")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = strings.tagline,
                    color = taglineColor,
                    fontSize = 13.sp,
                    letterSpacing = 0.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("velora_intro_tagline")
                )
            }
        }

        OutlinedButton(
            onClick = completeOnce,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = skipContainerColor,
                contentColor = skipTextColor
            ),
            border = BorderStroke(1.dp, skipBorderColor),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .testTag("intro_skip_button")
        ) {
            Text(
                text = strings.skipForNow,
                color = skipTextColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp
            )
        }
    }
}
