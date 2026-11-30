package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.HealthGrade
import com.example.domain.HealthIndicatorBreakdown
import com.example.domain.IndicatorStatus
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraSectionHeader
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.v130Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraHeroAmountStyle
import com.example.ui.theme.VeloraNumericMediumStyle
import com.example.ui.viewmodel.VeloraViewModel

@Composable
fun FinancialHealthScreen(
    viewModel: VeloraViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val report by viewModel.healthReport.collectAsState()
    val language = LocalAppLanguage.current
    val copy = v130Copy(language)

    val gradeTint = when (report.grade) {
        HealthGrade.EXCELLENT -> EmeraldIncome
        HealthGrade.GOOD -> ElectricCyan
        HealthGrade.FAIR -> AmberLiability
        HealthGrade.NEEDS_ATTENTION -> CrimsonExpense
        HealthGrade.INSUFFICIENT_DATA -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("financial_health_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .veloraContentWidth()
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                VeloraSubScreenTopBar(
                    title = copy.healthScoreTitle,
                    subtitle = copy.healthScoreSub,
                    onBack = onBack
                )
            }

            // Radial Score Hero Card
            item {
                VeloraHeroCard(accentColor = gradeTint) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        HealthScoreRing(
                            score = report.overallScore,
                            accentColor = gradeTint,
                            label = copy.healthScoreGaugeLabel
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VeloraPillBadge(
                                text = report.grade.localizedLabel(language),
                                tint = gradeTint,
                                icon = Icons.Default.HealthAndSafety
                            )

                            Text(
                                text = if (report.overallScore != null) {
                                    "${report.overallScore}/100"
                                } else {
                                    copy.scoreNotReadyLabel
                                },
                                style = VeloraHeroAmountStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = copy.activeWeightsCaption(report.activeWeightTotal),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 5 Weighted Pillar Cards
            item {
                VeloraSectionHeader(title = copy.healthScoreTitle)
            }

            items(report.indicators, key = { it.id }) { indicator ->
                HealthIndicatorCard(
                    indicator = indicator,
                    actualBadge = copy.pillarActualBadge,
                    notApplicableBadge = copy.pillarNotApplicableBadge,
                    weightCaption = copy.weightLabel(indicator.nominalWeightPct, indicator.effectiveWeightPct)
                )
            }

            // Priority Recommendations
            if (report.actionRecommendations.isNotEmpty()) {
                item {
                    VeloraCard {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = VeloraGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = copy.recommendedNextStepsTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            report.actionRecommendations.forEachIndexed { index, step ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(VeloraGold.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = step,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Disclaimer Footer
            if (report.disclaimer.isNotBlank()) {
                item {
                    VeloraCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = report.disclaimer,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun HealthScoreRing(
    score: Int?,
    accentColor: Color,
    label: String
) {
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    val sweepFraction = ((score ?: 0) / 100f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier.size(112.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 10.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (score != null && score > 0) {
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * sweepFraction,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = score?.toString() ?: "—",
                style = VeloraNumericMediumStyle.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HealthIndicatorCard(
    indicator: HealthIndicatorBreakdown,
    actualBadge: String,
    notApplicableBadge: String,
    weightCaption: String
) {
    val isApplicable = indicator.status == IndicatorStatus.ACTUAL_DATA && indicator.score != null
    val scoreVal = indicator.score ?: 0
    val indicatorColor = when {
        !isApplicable -> MaterialTheme.colorScheme.onSurfaceVariant
        scoreVal >= 80 -> EmeraldIncome
        scoreVal >= 60 -> ElectricCyan
        scoreVal >= 45 -> AmberLiability
        else -> CrimsonExpense
    }

    VeloraCard(modifier = Modifier.testTag("health_pillar_${indicator.id}")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = indicator.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = weightCaption,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                VeloraPillBadge(
                    text = if (isApplicable) "$scoreVal/100 • $actualBadge" else notApplicableBadge,
                    tint = indicatorColor
                )
            }

            if (isApplicable) {
                LinearProgressIndicator(
                    progress = { (scoreVal / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = indicatorColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            Text(
                text = indicator.metricSummary,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = indicator.formulaExplanation,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
