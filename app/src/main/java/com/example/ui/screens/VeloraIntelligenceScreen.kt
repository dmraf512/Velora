package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.remote.VeloraGeminiService
import com.example.domain.CalculationBreakdown
import com.example.domain.IntelligenceInsightItem
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraErrorBanner
import com.example.ui.components.VeloraEstimateBadge
import com.example.ui.components.VeloraFilterPill
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraPillScrollRow
import com.example.ui.components.VeloraSectionHeader
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.localizedSeverityLabel
import com.example.ui.localization.v140Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraTierLabelStyle
import com.example.ui.viewmodel.VeloraViewModel

@Composable
fun VeloraIntelligenceScreen(
    viewModel: VeloraViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val insights by viewModel.intelligenceInsights.collectAsState()
    val answer by viewModel.intelligenceAnswer.collectAsState()
    val geminiState by viewModel.geminiStreamState.collectAsState()
    val aiEnabled by viewModel.aiAssistantEnabled.collectAsState()
    val language = LocalAppLanguage.current
    val isInd = language == AppLanguage.ID
    val copy = remember(language) { v140Copy(language) }

    var questionInput by remember { mutableStateOf("") }
    var showBreakdown by remember { mutableStateOf(true) }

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
                .testTag("velora_intelligence_screen"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                VeloraSubScreenTopBar(
                    title = copy.intelligenceTitle,
                    subtitle = copy.intelligenceSub,
                    onBack = onBack,
                    trailing = {
                        VeloraPillBadge(
                            text = if (aiEnabled) copy.intelligenceGeminiBadge else copy.intelligenceOfflineBadge,
                            tint = if (aiEnabled) ElectricCyan else EmeraldIncome,
                            icon = Icons.Default.Shield
                        )
                    }
                )
            }

            // Natural-Language Question Box
            item {
                VeloraHeroCard(accentColor = VeloraGold) {
                    Text(
                        text = if (isInd) "TANYA DATA KEUANGAN ANDA" else "ASK YOUR VERIFIED LEDGER",
                        style = VeloraTierLabelStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = questionInput,
                        onValueChange = { questionInput = it },
                        placeholder = {
                            Text(
                                text = copy.intelligenceAskHint,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VeloraGold,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        trailingIcon = {
                            if (questionInput.isNotEmpty()) {
                                IconButton(
                                    onClick = { questionInput = "" },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("intelligence_question_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    VeloraPillScrollRow {
                        copy.intelligenceQuickPrompts.forEachIndexed { idx, prompt ->
                            VeloraFilterPill(
                                label = prompt,
                                selected = questionInput == prompt,
                                onClick = {
                                    questionInput = prompt
                                    viewModel.askVeloraIntelligence(prompt)
                                },
                                modifier = Modifier.testTag("intelligence_quick_prompt_$idx")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (answer != null) {
                            TextButton(
                                onClick = {
                                    viewModel.clearIntelligenceAnswer()
                                    questionInput = ""
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(if (isInd) "Bersihkan" else "Clear")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Button(
                            onClick = { viewModel.askVeloraIntelligence(questionInput) },
                            enabled = questionInput.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("intelligence_ask_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(copy.intelligenceAskBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Deterministic Verified Answer Card
            answer?.let { currentAnswer ->
                item {
                    VeloraCard(
                        borderColor = EmeraldIncome.copy(alpha = 0.5f),
                        modifier = Modifier.testTag("intelligence_answer_card")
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
                                    text = copy.intelligenceAnswerHeader,
                                    style = VeloraTierLabelStyle,
                                    color = EmeraldIncome
                                )
                                if (currentAnswer.breakdown.isEstimate) {
                                    VeloraEstimateBadge(copy.projectedEstimateBadge)
                                } else {
                                    VeloraPillBadge(
                                        text = currentAnswer.breakdown.dataPeriodLabel,
                                        tint = EmeraldIncome
                                    )
                                }
                            }

                            Text(
                                text = currentAnswer.directAnswer,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showBreakdown = !showBreakdown }
                                    .padding(vertical = 4.dp)
                                    .testTag("intelligence_breakdown_toggle"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Calculate,
                                        contentDescription = null,
                                        tint = VeloraGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = copy.intelligenceCalcBreakdown,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = VeloraGold
                                    )
                                }
                                Icon(
                                    imageVector = if (showBreakdown) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            AnimatedVisibility(visible = showBreakdown) {
                                CalculationBreakdownPanel(breakdown = currentAnswer.breakdown)
                            }
                        }
                    }
                }

                // Optional Gemini AI Companion Output (strictly transparent, opt-in)
                item {
                    VeloraCard(
                        borderColor = if (aiEnabled) ElectricCyan.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                        modifier = Modifier.testTag("intelligence_gemini_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = copy.intelligenceGeminiSectionTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                VeloraPillBadge(text = copy.intelligenceGeminiBadge, tint = ElectricCyan)
                            }

                            if (!aiEnabled) {
                                Text(
                                    text = copy.intelligenceGeminiDisabledHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = copy.intelligenceGeminiPrivacyNotice,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                when (val gState = geminiState) {
                                    is VeloraGeminiService.GeminiStreamState.Loading -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = ElectricCyan
                                            )
                                            Text(
                                                text = copy.intelligenceGeminiLoading,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ElectricCyan
                                            )
                                        }
                                    }
                                    is VeloraGeminiService.GeminiStreamState.Streaming -> {
                                        Text(
                                            text = gState.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    is VeloraGeminiService.GeminiStreamState.Success -> {
                                        Text(
                                            text = gState.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    is VeloraGeminiService.GeminiStreamState.Error -> {
                                        VeloraErrorBanner(
                                            message = "${copy.intelligenceGeminiErrorPrefix} ${gState.message}"
                                        )
                                    }
                                    null -> Unit
                                }
                            }
                        }
                    }
                }
            }

            // Personalized Insights & Anomaly Detection List
            item {
                Spacer(modifier = Modifier.height(4.dp))
                VeloraSectionHeader(
                    eyebrow = if (isInd) "MESIN DETERMINISTIK" else "DETERMINISTIC ENGINE",
                    title = copy.intelligenceInsightsHeader
                )
            }

            if (insights.isEmpty()) {
                item {
                    VeloraEmptyState(
                        icon = Icons.Default.AutoAwesome,
                        title = if (isInd) "Belum Ada Pola Cukup" else "Not Enough Ledger History Yet",
                        description = if (isInd) {
                            "Catat beberapa pemasukan & pengeluaran agar VELORA Intelligence dapat mendeteksi tren kategori."
                        } else {
                            "Record a few income & expense transactions so VELORA Intelligence can surface category trends."
                        }
                    )
                }
            } else {
                items(insights, key = { it.id }) { insight ->
                    InsightEngineCard(insight = insight, language = language)
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun InsightEngineCard(
    insight: IntelligenceInsightItem,
    language: AppLanguage
) {
    val accent = when (insight.severity.uppercase()) {
        "WARNING" -> AmberLiability
        "SUCCESS" -> EmeraldIncome
        else -> VeloraGold
    }
    val severityIcon = when (insight.severity.uppercase()) {
        "WARNING" -> Icons.Default.Warning
        "SUCCESS" -> Icons.Default.AutoAwesome
        else -> Icons.Default.Info
    }
    var expanded by remember(insight.id) { mutableStateOf(false) }

    VeloraCard(
        onClick = { expanded = !expanded },
        borderColor = accent.copy(alpha = 0.36f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                VeloraPillBadge(
                    text = localizedSeverityLabel(insight.severity, language),
                    tint = accent,
                    icon = severityIcon
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = insight.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = insight.headlineMetric,
                style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = insight.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(visible = expanded) {
                CalculationBreakdownPanel(breakdown = insight.breakdown)
            }
        }
    }
}

@Composable
private fun CalculationBreakdownPanel(breakdown: CalculationBreakdown) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = breakdown.formulaLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        breakdown.steps.forEach { step ->
            Text(
                text = "• $step",
                style = VeloraNumericBodyStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = breakdown.dataPeriodLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
