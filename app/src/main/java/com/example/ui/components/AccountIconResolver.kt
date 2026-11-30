package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGold

data class AccountBrandVisual(
    val brandKey: String,
    @DrawableRes val drawableRes: Int?,
    val icon: ImageVector,
    val accentColor: Color,
    val brandLabel: String,
    val isOfficialBrandLockup: Boolean = false
)

data class AccountQuickPreset(
    val name: String,
    val type: AccountType,
    val colorHex: String
)

object AccountIconResolver {

    val quickAddPresets = listOf(
        AccountQuickPreset("ShopeePay", AccountType.EWALLET, "#E8451E"),
        AccountQuickPreset("SeaBank", AccountType.BANK, "#EA5F00"),
        AccountQuickPreset("BCA", AccountType.BANK, "#0060AF"),
        AccountQuickPreset("GoPay", AccountType.EWALLET, "#00AED6"),
        AccountQuickPreset("DANA", AccountType.EWALLET, "#008CEB"),
        AccountQuickPreset("Cash", AccountType.CASH, "#10B981"),
        AccountQuickPreset("Kartu Kredit", AccountType.LIABILITY, "#F59E0B")
    )

    fun resolve(accountName: String, accountType: AccountType): AccountBrandVisual {
        val lower = accountName.lowercase().trim()
        return when {
            lower.contains("shopeepay") || lower.contains("shopee") -> AccountBrandVisual(
                brandKey = "shopeepay",
                drawableRes = R.drawable.ic_brand_shopeepay,
                icon = Icons.Rounded.AccountBalanceWallet,
                accentColor = Color(0xFFE8451E),
                brandLabel = "ShopeePay Logo",
                isOfficialBrandLockup = true
            )
            lower.contains("seabank") || lower.contains("sea bank") -> AccountBrandVisual(
                brandKey = "seabank",
                drawableRes = R.drawable.ic_brand_seabank,
                icon = Icons.Rounded.AccountBalance,
                accentColor = Color(0xFFEA5F00),
                brandLabel = "SeaBank Logo",
                isOfficialBrandLockup = true
            )
            lower.contains("bca") -> AccountBrandVisual(
                brandKey = "bca",
                drawableRes = R.drawable.ic_brand_bca,
                icon = Icons.Rounded.AccountBalance,
                accentColor = Color(0xFF0060AF),
                brandLabel = "BCA Logo",
                isOfficialBrandLockup = true
            )
            lower.contains("gopay") || lower.contains("go-pay") -> AccountBrandVisual(
                brandKey = "gopay",
                drawableRes = R.drawable.ic_brand_gopay,
                icon = Icons.Rounded.AccountBalanceWallet,
                accentColor = Color(0xFF00AED6),
                brandLabel = "GoPay Logo",
                isOfficialBrandLockup = true
            )
            lower.contains("dana") -> AccountBrandVisual(
                brandKey = "dana",
                drawableRes = R.drawable.ic_brand_dana,
                icon = Icons.Rounded.AccountBalanceWallet,
                accentColor = Color(0xFF008CEB),
                brandLabel = "DANA Logo",
                isOfficialBrandLockup = true
            )
            accountType == AccountType.CASH || lower.contains("cash") || lower.contains("tunai") -> AccountBrandVisual(
                brandKey = "cash",
                drawableRes = R.drawable.ic_brand_cash,
                icon = Icons.Rounded.Payments,
                accentColor = EmeraldIncome,
                brandLabel = "Cash Wallet Illustration"
            )
            accountType == AccountType.LIABILITY ||
                lower.contains("paylater") ||
                lower.contains("kredit") ||
                lower.contains("credit") ||
                lower.contains("card") -> AccountBrandVisual(
                brandKey = "liability",
                drawableRes = R.drawable.ic_brand_credit_card,
                icon = Icons.Rounded.CreditCard,
                accentColor = AmberLiability,
                brandLabel = "Credit Card Illustration"
            )
            accountType == AccountType.BANK -> AccountBrandVisual(
                brandKey = "custom_bank",
                drawableRes = null,
                icon = Icons.Rounded.AccountBalance,
                accentColor = ElectricCyan,
                brandLabel = "Bank Account Icon"
            )
            else -> AccountBrandVisual(
                brandKey = "custom_ewallet",
                drawableRes = null,
                icon = Icons.Rounded.AccountBalanceWallet,
                accentColor = VeloraGold,
                brandLabel = "E-Wallet Account Icon"
            )
        }
    }
}

@Composable
fun AccountIconBadge(
    account: AccountEntity,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    AccountIconBadge(
        accountName = account.name,
        accountType = account.type,
        size = size,
        modifier = modifier
    )
}

@Composable
fun AccountIconBadge(
    accountName: String,
    accountType: AccountType,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val visual = AccountIconResolver.resolve(accountName, accountType)
    if (visual.isOfficialBrandLockup && visual.drawableRes != null) {
        val badgeShape = RoundedCornerShape(size * 0.26f)
        val horizontalPad = (size * 0.16f).coerceAtLeast(3.dp)
        val verticalPad = (size * 0.14f).coerceAtLeast(2.dp)
        Box(
            modifier = modifier
                .width(size * 1.45f)
                .height(size)
                .clip(badgeShape)
                .background(Color(0xFFF8FAFC))
                .border(1.dp, Color(0xFFDCE3EC), badgeShape)
                .padding(horizontal = horizontalPad, vertical = verticalPad)
                .testTag("account_icon_${visual.brandKey}"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = visual.drawableRes),
                contentDescription = visual.brandLabel,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        val badgeShape = RoundedCornerShape(size * 0.28f)
        Box(
            modifier = modifier
                .size(size)
                .clip(badgeShape)
                .background(visual.accentColor.copy(alpha = 0.14f))
                .border(1.dp, visual.accentColor.copy(alpha = 0.45f), badgeShape)
                .testTag("account_icon_${visual.brandKey}"),
            contentAlignment = Alignment.Center
        ) {
            if (visual.drawableRes != null) {
                Image(
                    painter = painterResource(id = visual.drawableRes),
                    contentDescription = visual.brandLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = visual.icon,
                    contentDescription = visual.brandLabel,
                    tint = visual.accentColor,
                    modifier = Modifier.size(size * 0.56f)
                )
            }
        }
    }
}
