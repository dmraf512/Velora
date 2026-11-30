package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.example.data.model.AssetType
import com.example.domain.ConcentrationRiskLevel
import com.example.domain.FinanceCalculator
import com.example.domain.LocaleNumberParser
import com.example.domain.PortfolioAnalyticsEngine
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraEstimateBadge
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraSectionHeader
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.v140Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraHeroAmountStyle
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericMediumStyle
import com.example.ui.theme.VeloraNumericSmallStyle
import com.example.ui.theme.VeloraTierLabelStyle
import com.example.ui.viewmodel.VeloraViewModel
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun InvestmentIntelligenceScreen(
    viewModel: VeloraViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val adv by viewModel.advancedInvestmentIntelligence.collectAsState()
    val stocks by viewModel.allStocks.collectAsState()
    val funds by viewModel.allFunds.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()

    val language = LocalAppLanguage.current
    val isInd = language == AppLanguage.ID
    val copy = remember(language) { v140Copy(language) }

    var shockText by remember { mutableStateOf("0") }
    var extraMonthlyText by remember { mutableStateOf("1000000") }
    var annualReturnText by remember { mutableStateOf("8") }
    var monthsText by remember { mutableStateOf("12") }

    val sandboxResult = remember(
        stocks,
        funds,
        shockText,
        extraMonthlyText,
        annualReturnText,
        monthsText
    ) {
        val shock = LocaleNumberParser.parseDoubleAmount(shockText) ?: 0.0
        val extra = LocaleNumberParser.parseLongAmount(extraMonthlyText) ?: 0L
        val ret = LocaleNumberParser.parseDoubleAmount(annualReturnText) ?: 8.0
        val mos = (monthsText.toIntOrNull() ?: 12).coerceIn(1, 120)
        PortfolioAnalyticsEngine.simulateInvestmentSandbox(
            stocks = stocks,
            funds = funds,
            stockShockPct = shock,
            fundShockPct = shock * 0.5,
            extraMonthlyContribution = extra,
            assumedAnnualReturnPct = ret,
            months = mos
        )
    }

    fun mask(amount: Long): String =
        if (hideBalance) "Rp ••••••••" else FinanceCalculator.formatRupiah(amount)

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
                .testTag("investment_intelligence_screen"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                VeloraSubScreenTopBar(
                    title = copy.investmentIntelTitle,
                    subtitle = copy.investmentIntelSub,
                    onBack = onBack,
                    trailing = {
                        VeloraPillBadge(
                            text = adv.concentrationLevel.localizedLabel(language),
                            tint = when (adv.concentrationLevel) {
                                ConcentrationRiskLevel.HIGH -> CrimsonExpense
                                ConcentrationRiskLevel.MODERATE -> AmberLiability
                                ConcentrationRiskLevel.LOW -> EmeraldIncome
                                ConcentrationRiskLevel.NONE -> VeloraGold
                            }
                        )
                    }
                )
            }

            // XIRR & Portfolio Valuation Hero
            item {
                val xirrVal = adv.xirrPercent
                VeloraHeroCard(accentColor = VeloraGold) {
                    Text(
                        text = copy.xirrLabel.uppercase(),
                        style = VeloraTierLabelStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = xirrVal?.let {
                            "${if (it >= 0.0) "+" else ""}${String.format(Locale.US, "%.2f", it)}% p.a."
                        } ?: copy.xirrInsufficientLabel,
                        style = if (xirrVal != null) VeloraHeroAmountStyle else MaterialTheme.typography.titleLarge,
                        color = when {
                            xirrVal == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            xirrVal >= 0.0 -> EmeraldIncome
                            else -> CrimsonExpense
                        }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = if (isInd) "Nilai Pasar Total" else "Total Market Value",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = mask(adv.totalCurrentMarketValue),
                                style = VeloraNumericMediumStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isInd) "Modal Terinvestasi" else "Cost Basis",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = mask(adv.totalInvestedCapital),
                                style = VeloraNumericMediumStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Return Composition Breakdown
            item {
                VeloraCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VeloraSectionHeader(
                            title = copy.returnBreakdownHeader,
                            trailing = {
                                VeloraPillBadge(
                                    text = "${if (adv.totalCombinedReturn >= 0) "+" else ""}${mask(adv.totalCombinedReturn)}",
                                    tint = if (adv.totalCombinedReturn >= 0) EmeraldIncome else CrimsonExpense
                                )
                            }
                        )
                        ReturnMetricRow(
                            label = if (isInd) "P/L Belum Terealisasi" else "Unrealized P/L",
                            value = mask(adv.unrealizedPnl),
                            color = if (adv.unrealizedPnl >= 0) EmeraldIncome else CrimsonExpense
                        )
                        ReturnMetricRow(
                            label = if (isInd) "P/L Terealisasi" else "Realized P/L",
                            value = mask(adv.realizedPnl),
                            color = if (adv.realizedPnl >= 0) EmeraldIncome else CrimsonExpense
                        )
                        ReturnMetricRow(
                            label = copy.cashDividendsLabel,
                            value = mask(adv.cashDividendsTotal),
                            color = VeloraGold
                        )
                        ReturnMetricRow(
                            label = copy.reinvestedDividendsLabel,
                            value = mask(adv.reinvestedDistributionsTotal.roundToLong()),
                            color = ElectricCyan
                        )
                    }
                }
            }

            // Asset Class Mix & Concentration Risk (HHI)
            item {
                val sliceColors = listOf(VeloraGold, ElectricCyan, EmeraldIncome, IndigoAccent, AmberLiability)
                VeloraCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VeloraSectionHeader(
                            title = copy.assetMixHeader,
                            subtitle = "${copy.concentrationRiskHeader}: ${copy.hhiScoreLabel} ${String.format(Locale.US, "%.2f", adv.concentrationHhi)}"
                        )

                        if (adv.allocationByAssetClass.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                adv.allocationByAssetClass.forEachIndexed { idx, slice ->
                                    val w = (slice.percentage / 100.0).toFloat().coerceAtLeast(0.02f)
                                    Box(
                                        modifier = Modifier
                                            .weight(w)
                                            .fillMaxHeight()
                                            .background(sliceColors[idx % sliceColors.size])
                                    )
                                }
                            }

                            adv.allocationByAssetClass.forEachIndexed { idx, slice ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isInd) slice.labelId else slice.labelEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = sliceColors[idx % sliceColors.size]
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", slice.percentage)}% • ${mask(slice.valueRupiah)}",
                                        style = VeloraNumericSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = adv.concentrationLevel.localizedLabel(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (adv.topHoldingName.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            Text(
                                text = if (isInd) {
                                    "Kepemilikan terbesar: ${adv.topHoldingName} (${String.format(Locale.US, "%.1f", adv.topHoldingWeightPct)}%)"
                                } else {
                                    "Top holding weight: ${adv.topHoldingName} (${String.format(Locale.US, "%.1f", adv.topHoldingWeightPct)}%)"
                                },
                                style = VeloraNumericSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Snapshot-Gated Volatility & Max Drawdown
            item {
                VeloraCard(
                    borderColor = ElectricCyan.copy(alpha = 0.36f),
                    modifier = Modifier.testTag("invest_intel_risk_card")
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
                                text = if (isInd) "Metrik Risiko Historis" else "Historical Risk Metrics",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            VeloraPillBadge(
                                text = "${adv.snapshotDaysCount}d",
                                tint = ElectricCyan,
                                icon = Icons.Default.Shield
                            )
                        }

                        if (adv.volatilityAnnualizedPct != null && adv.maxDrawdownPct != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = copy.volatilityLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.2f", adv.volatilityAnnualizedPct)}%",
                                        style = VeloraNumericMediumStyle,
                                        color = ElectricCyan
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = copy.maxDrawdownLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "-${String.format(Locale.US, "%.2f", adv.maxDrawdownPct)}%",
                                        style = VeloraNumericMediumStyle,
                                        color = CrimsonExpense
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = copy.snapshotGatedHint(adv.snapshotDaysCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Interactive Investment Sandbox
            item {
                VeloraCard(borderColor = IndigoAccent.copy(alpha = 0.42f)) {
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
                                text = copy.sandboxHeader,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            VeloraEstimateBadge(copy.projectedEstimateBadge)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = shockText,
                                onValueChange = { shockText = it },
                                label = { Text(copy.sandboxShockLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = extraMonthlyText,
                                onValueChange = { extraMonthlyText = it },
                                label = { Text(copy.sandboxMonthlyAddLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = annualReturnText,
                                onValueChange = { annualReturnText = it },
                                label = { Text(if (isInd) "Asumsi Return (%/thn)" else "Assumed Return (%/yr)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = monthsText,
                                onValueChange = { monthsText = it.filter(Char::isDigit) },
                                label = { Text(copy.sandboxHorizonMonthsLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = copy.sandboxProjectedValue,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = mask(sandboxResult.projectedFutureValue),
                                style = VeloraNumericMediumStyle,
                                color = IndigoAccent
                            )
                        }
                    }
                }
            }

            // Per-Asset Performance Rows
            item {
                VeloraSectionHeader(
                    eyebrow = if (isInd) "PERFORMA PER ASET" else "HOLDING ANALYTICS",
                    title = copy.perAssetPerformanceHeader
                )
            }

            if (adv.assetRows.isEmpty()) {
                item {
                    VeloraEmptyState(
                        icon = Icons.Default.ShowChart,
                        title = if (isInd) "Belum Ada Kepemilikan Aktif" else "No Active Holdings",
                        description = if (isInd) {
                            "Catat pembelian saham atau reksa dana untuk melihat XIRR & bobot portofolio per aset."
                        } else {
                            "Record a stock or mutual fund purchase to analyze per-asset XIRR & portfolio weight."
                        }
                    )
                }
            } else {
                items(adv.assetRows, key = { "${it.assetType.name}_${it.key}" }) { row ->
                    VeloraCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = row.key,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${if (row.assetType == AssetType.STOCK) "IDX" else "RD"} • ${String.format(Locale.US, "%.1f", row.weightPercent)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = mask(row.marketValue),
                                    style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = row.xirrPercent?.let {
                                        "XIRR ${String.format(Locale.US, "%.1f", it)}%"
                                    } ?: copy.xirrInsufficientLabel,
                                    style = VeloraNumericSmallStyle,
                                    color = when {
                                        row.xirrPercent == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                        row.xirrPercent >= 0.0 -> EmeraldIncome
                                        else -> CrimsonExpense
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ReturnMetricRow(
    label: String,
    value: String,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = VeloraNumericBodyStyle.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}
