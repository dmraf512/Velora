package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TransactionType
import com.example.domain.FinanceCalculator
import com.example.ui.components.AccountIconBadge
import com.example.ui.components.InvestmentAssetBadge
import com.example.ui.components.NetWorthLineChart
import com.example.ui.components.NetWorthPoint
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraEmptyState
import com.example.ui.components.VeloraHeroCard
import com.example.ui.components.VeloraPillBadge
import com.example.ui.components.VeloraSectionHeader
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedAccountName
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.v130Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraHeroAmountStyle
import com.example.ui.theme.VeloraNumericBodyStyle
import com.example.ui.theme.VeloraNumericMediumStyle
import com.example.ui.viewmodel.VeloraViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun NetWorthDashboardScreen(
    viewModel: VeloraViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val breakdown by viewModel.netWorthBreakdown.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val hideBalance by viewModel.hideBalance.collectAsState()

    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy = remember(language) { v130Copy(language) }
    val locale = remember(language) { localeFor(language) }
    val dateFormat = remember(language) { SimpleDateFormat("dd MMM yyyy, HH:mm", locale) }

    fun mask(amount: Long): String = if (hideBalance) "Rp ••••••••" else FinanceCalculator.formatRupiah(amount)

    // Build honest 6-month trend anchored to current authoritative net worth
    val trendPoints = remember(transactions, breakdown.netWorth, locale) {
        val monthFormat = SimpleDateFormat("MMM", locale)
        val cal = Calendar.getInstance()
        val points = mutableListOf<NetWorthPoint>()
        var running = breakdown.netWorth
        val reversed = mutableListOf<NetWorthPoint>()

        for (i in 0..5) {
            cal.time = Date()
            cal.add(Calendar.MONTH, -i)
            val m = cal.get(Calendar.MONTH)
            val y = cal.get(Calendar.YEAR)
            val label = monthFormat.format(cal.time)
            reversed += NetWorthPoint(label = label, value = running)

            val monthTxs = transactions.filter { tx ->
                val c = Calendar.getInstance().apply { timeInMillis = tx.dateMillis }
                c.get(Calendar.MONTH) == m && c.get(Calendar.YEAR) == y
            }
            val inc = monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
            val exp = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
            running -= (inc - exp)
        }
        points.addAll(reversed.reversed())
        points
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp)
            .testTag("net_worth_dashboard_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            VeloraSubScreenTopBar(
                title = copy.netWorthDashboardTitle,
                subtitle = copy.netWorthFormulaCaption,
                onBack = onBack
            )
        }

        // Hero Net Worth Breakdown Card
        item {
            VeloraHeroCard {
                Text(
                    text = strings.totalNetWorth.uppercase(locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = mask(breakdown.netWorth),
                    style = VeloraHeroAmountStyle,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))
                VeloraPillBadge(
                    text = if (breakdown.lastValuationMillis > 0L) {
                        "${copy.lastValuationPrefix}: ${dateFormat.format(Date(breakdown.lastValuationMillis))}"
                    } else {
                        copy.noMarketUpdateYet
                    },
                    tint = ElectricCyan
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = copy.grossAssetsLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = mask(breakdown.totalGrossAssets),
                            style = VeloraNumericMediumStyle,
                            color = EmeraldIncome
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = copy.liabilitiesLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = mask(breakdown.totalLiabilities),
                            style = VeloraNumericMediumStyle,
                            color = if (breakdown.totalLiabilities > 0L) AmberLiability else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Asset Class Allocation Bar & Rows
        item {
            val classes = breakdown.assetClasses
            val totalGross = classes.totalGrossAssets.coerceAtLeast(1L)
            val segments = listOf(
                Triple(copy.cashBanksClass, classes.bankBalance, ElectricCyan),
                Triple(copy.ewalletClass, classes.ewalletBalance, EmeraldIncome),
                Triple(copy.physicalCashClass, classes.cashBalance, IndigoAccent),
                Triple(copy.stocksClass, classes.stockMarketValue, VeloraGold),
                Triple(copy.mutualFundsClass, classes.mutualFundMarketValue, Color(0xFFEC4899))
            )

            VeloraCard {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = copy.assetMixTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Stacked horizontal composition bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (classes.totalGrossAssets > 0L) {
                            segments.filter { it.second > 0L }.forEach { (_, value, color) ->
                                val weight = (value.toFloat() / totalGross.toFloat()).coerceAtLeast(0.02f)
                                Box(
                                    modifier = Modifier
                                        .weight(weight)
                                        .fillMaxHeight()
                                        .background(color)
                                )
                            }
                        }
                    }

                    segments.forEach { (label, value, color) ->
                        val pct = if (classes.totalGrossAssets > 0L) {
                            (value.toDouble() / totalGross.toDouble()) * 100.0
                        } else 0.0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = mask(value),
                                    style = VeloraNumericBodyStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f%%", pct),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = color
                                )
                            }
                        }
                    }
                }
            }
        }

        // Net Worth Trend Chart
        item {
            VeloraCard {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.netWorthGrowth,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    NetWorthLineChart(points = trendPoints)
                }
            }
        }

        // Liquid Accounts Breakdown
        item {
            VeloraSectionHeader(
                title = copy.accountsContributionTitle,
                trailing = {
                    Text(
                        text = mask(breakdown.liquidMoney),
                        style = VeloraNumericBodyStyle,
                        color = EmeraldIncome
                    )
                }
            )
        }

        if (breakdown.liquidAccounts.isEmpty()) {
            item {
                VeloraEmptyState(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = strings.accounts,
                    description = strings.emptyBudgetsHint
                )
            }
        } else {
            items(breakdown.liquidAccounts, key = { "nw_acc_${it.id}" }) { account ->
                VeloraCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            AccountIconBadge(account = account, size = 38.dp)
                            Column {
                                Text(
                                    text = localizedAccountName(account.name, language),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = account.type.localizedLabel(language),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = mask(account.currentBalance),
                            style = VeloraNumericBodyStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Investment Contributions Breakdown
        item {
            VeloraSectionHeader(
                title = copy.investmentsContributionTitle,
                trailing = {
                    Text(
                        text = mask(breakdown.totalInvestmentValue),
                        style = VeloraNumericBodyStyle,
                        color = VeloraGold
                    )
                }
            )
        }

        if (breakdown.activeStocks.isEmpty() && breakdown.activeFunds.isEmpty()) {
            item {
                VeloraEmptyState(
                    icon = Icons.Default.ShowChart,
                    title = strings.investmentPortfolio,
                    description = strings.emptyStocksHint
                )
            }
        } else {
            items(breakdown.activeStocks, key = { "nw_stk_${it.id}" }) { stock ->
                val value = stock.totalLots.toLong() * 100L * stock.currentMarketPrice
                VeloraCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                            InvestmentAssetBadge(
                                logoFileName = stock.logoFileName,
                                fallbackText = stock.ticker.take(2),
                                fallbackIcon = null,
                                accentColor = VeloraGold,
                                contentDescription = stock.ticker,
                                size = 36.dp
                            )
                            Column {
                                Text(stock.ticker, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                Text("${stock.totalLots} Lot • ${copy.stocksClass}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(mask(value), style = VeloraNumericBodyStyle, color = VeloraGold)
                    }
                }
            }

            items(breakdown.activeFunds, key = { "nw_fnd_${it.id}" }) { fund ->
                val value = (fund.totalUnits * fund.currentNav).roundToLong()
                VeloraCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                            InvestmentAssetBadge(
                                logoFileName = fund.logoFileName,
                                fallbackText = null,
                                fallbackIcon = Icons.Default.ShowChart,
                                accentColor = ElectricCyan,
                                contentDescription = fund.fundName,
                                size = 36.dp
                            )
                            Column {
                                Text(fund.fundName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(fund.fundManager, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                        Text(mask(value), style = VeloraNumericBodyStyle, color = ElectricCyan)
                    }
                }
            }
        }

        // Liabilities Breakdown
        if (breakdown.liabilityAccounts.isNotEmpty()) {
            item {
                VeloraSectionHeader(
                    title = copy.liabilitiesBreakdownTitle,
                    trailing = {
                        Text(
                            text = "-${mask(breakdown.totalLiabilities)}",
                            style = VeloraNumericBodyStyle,
                            color = CrimsonExpense
                        )
                    }
                )
            }

            items(breakdown.liabilityAccounts, key = { "nw_liab_${it.id}" }) { acc ->
                VeloraCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AccountIconBadge(account = acc, size = 36.dp)
                            Column {
                                Text(localizedAccountName(acc.name, language), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text(strings.creditCardLiabilityType, style = MaterialTheme.typography.labelSmall, color = AmberLiability)
                            }
                        }
                        Text(mask(acc.currentBalance), style = VeloraNumericBodyStyle, color = AmberLiability)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(36.dp)) }
    }
}
