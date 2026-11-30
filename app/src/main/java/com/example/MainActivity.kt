package com.example

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.SecurityEventType
import com.example.data.model.TransactionEntity
import com.example.security.SecurityManager
import com.example.security.configureAppCheck
import com.example.ui.components.AddExpenseDialog
import com.example.ui.components.AddIncomeDialog
import com.example.ui.components.BuyInvestmentDialog
import com.example.ui.components.MutualFundSwitchingSheet
import com.example.ui.components.PayDebtDialog
import com.example.ui.components.ReceiptScannerOcrDialog
import com.example.ui.components.ReconcileAccountDialog
import com.example.ui.components.SellInvestmentDialog
import com.example.ui.components.SmartTransactionSheet
import com.example.ui.components.SplitTransactionDialog
import com.example.ui.components.TransferInternalDialog
import com.example.ui.components.VeloraLuxuryDialog
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.v130Copy
import com.example.ui.localization.v200Copy
import com.example.ui.localization.veloraStringsFor
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BillsTrackerScreen
import com.example.ui.screens.Budgets2Screen
import com.example.ui.screens.CashFlowSimulatorScreen
import com.example.ui.screens.DebtPayoffScreen
import com.example.ui.screens.FinancialCalendarScreen
import com.example.ui.screens.FinancialHealthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IntroScreen
import com.example.ui.screens.InvestmentIntelligenceScreen
import com.example.ui.screens.InvestmentsScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.MonthlyReportScreen
import com.example.ui.screens.NetWorthDashboardScreen
import com.example.ui.screens.SavingsGoalsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartRulesScreen
import com.example.ui.screens.TransactionDetailDialog
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.VeloraIntelligenceScreen
import com.example.ui.screens.WealthHubScreen
import com.example.ui.screens.WeeklyRecapScreen
import com.example.ui.screens.WhatIfSimulatorScreen
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ThemeStartupMirror
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraTheme
import com.example.ui.viewmodel.VeloraViewModel
import java.util.Locale

private enum class VeloraSubScreen {
    NONE,
    NET_WORTH,
    WEEKLY_RECAP,
    HEALTH_SCORE,
    BILLS,
    SAVINGS_GOALS,
    WEALTH_HUB,
    VELORA_INTELLIGENCE,
    CASH_FLOW_SIMULATOR,
    WHAT_IF_SIMULATOR,
    INVESTMENT_INTELLIGENCE,
    BUDGETS_2,
    SMART_RULES,
    DEBT_PAYOFF,
    MONTHLY_REPORT,
    FINANCIAL_CALENDAR,
    SETTINGS
}

class MainActivity : FragmentActivity() {
    private val viewModel: VeloraViewModel by viewModels()
    private val pendingShortcutAction = mutableStateOf<String?>(null)

    private fun applyVeloraEdgeToEdge(theme: AppTheme) {
        val barStyle = if (theme == AppTheme.DARK) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val startupTheme = ThemeStartupMirror.getSavedTheme(this)
        ThemeStartupMirror.applyFrameworkNightMode(this, startupTheme)
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { !viewModel.isStartupStateReady.value }
        splashScreen.setOnExitAnimationListener { splashViewProvider ->
            splashViewProvider.view.animate()
                .alpha(0f)
                .setDuration(140L)
                .withEndAction { splashViewProvider.remove() }
                .start()
        }
        super.onCreate(savedInstanceState)
        // Mandatory App Check initialization BEFORE any Firebase / Gemini AI usage
        configureAppCheck(this, intent)
        window.setBackgroundDrawable(ColorDrawable(ThemeStartupMirror.backgroundColorInt(startupTheme)))
        applyVeloraEdgeToEdge(startupTheme)
        pendingShortcutAction.value = intent?.getStringExtra("velora_shortcut_action")

        setContent {
            val theme by viewModel.theme.collectAsState()
            val language by viewModel.language.collectAsState()
            val hasPlayedIntro by viewModel.hasPlayedIntro.collectAsState()
            val isAppLocked by viewModel.isAppLocked.collectAsState()
            val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()
            val isPinConfigured by viewModel.isPinConfigured.collectAsState()
            val isBiometricEnabled by viewModel.v2.isBiometricEnabled.collectAsState()
            val toastMessage by viewModel.toastMessage.collectAsState()
            val shortcutAction by pendingShortcutAction

            val strings = remember(language) { veloraStringsFor(language) }
            val copy200 = remember(language) { v200Copy(language) }
            val biometricHardwareAvailable = remember { SecurityManager.isBiometricHardwareAvailable(this@MainActivity) }

            LaunchedEffect(theme) {
                window.setBackgroundDrawable(ColorDrawable(ThemeStartupMirror.backgroundColorInt(theme)))
                applyVeloraEdgeToEdge(theme)
            }

            LaunchedEffect(language) {
                val locale = if (language == AppLanguage.ID) Locale("in", "ID") else Locale("en", "US")
                Locale.setDefault(locale)
                val config = Configuration(resources.configuration)
                config.setLocale(locale)
                @Suppress("DEPRECATION")
                resources.updateConfiguration(config, resources.displayMetrics)
            }

            LaunchedEffect(toastMessage) {
                toastMessage?.let { msg ->
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    viewModel.clearToast()
                }
            }

            CompositionLocalProvider(
                LocalAppStrings provides strings,
                LocalAppLanguage provides language
            ) {
                VeloraTheme(darkTheme = (theme == AppTheme.DARK)) {
                    val destinationKey = when {
                        !hasPlayedIntro -> "intro"
                        !onboardingCompleted && !isPinConfigured -> "onboarding_pin"
                        isAppLocked -> "locked"
                        else -> "main"
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        AnimatedContent(
                            targetState = destinationKey,
                            transitionSpec = {
                                when {
                                    initialState == "intro" -> {
                                        (fadeIn(animationSpec = tween(320, easing = FastOutSlowInEasing)) +
                                            scaleIn(
                                                initialScale = 0.985f,
                                                animationSpec = tween(320, easing = FastOutSlowInEasing)
                                            )) togetherWith fadeOut(
                                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    targetState == "intro" -> {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    }
                                    else -> {
                                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                                    }
                                }
                            },
                            label = "velora_root_route"
                        ) { stage ->
                        when (stage) {
                            "intro" -> {
                                IntroScreen(
                                    onFinished = { viewModel.markIntroCompleted() }
                                )
                            }

                            "onboarding_pin" -> {
                                var firstEnteredPin by remember { mutableStateOf<String?>(null) }
                                var errorMsg by remember { mutableStateOf<String?>(null) }

                                LockScreen(
                                    isSetupMode = true,
                                    onPinEntered = { entered ->
                                        if (firstEnteredPin == null) {
                                            firstEnteredPin = entered
                                            errorMsg = null
                                        } else {
                                            if (entered == firstEnteredPin) {
                                                viewModel.setupPin(entered)
                                            } else {
                                                firstEnteredPin = null
                                                errorMsg = strings.pinMismatch
                                            }
                                        }
                                    },
                                    onSkip = { viewModel.skipOnboardingPin() },
                                    errorMessage = errorMsg
                                )
                            }

                            "locked" -> {
                                var errorMsg by remember { mutableStateOf<String?>(null) }
                                val canUseBiometrics = isBiometricEnabled && biometricHardwareAvailable

                                val triggerBiometrics: () -> Unit = {
                                    SecurityManager.launchBiometricPrompt(
                                        activity = this@MainActivity,
                                        title = "VELORA",
                                        subtitle = copy200.biometricUnlockTitle,
                                        negativeButtonText = strings.cancel,
                                        onSuccess = { viewModel.unlockWithBiometrics() },
                                        onFailureOrError = { msg ->
                                            viewModel.v2.logSecurityEvent(
                                                SecurityEventType.BIOMETRIC_UNLOCK_FAIL,
                                                msg,
                                                false
                                            )
                                            errorMsg = msg
                                        }
                                    )
                                }

                                LaunchedEffect(canUseBiometrics) {
                                    if (canUseBiometrics) {
                                        triggerBiometrics()
                                    }
                                }

                                LockScreen(
                                    isSetupMode = false,
                                    onPinEntered = { enteredPin ->
                                        viewModel.unlockApp(enteredPin) { success ->
                                            errorMsg = if (!success) strings.pinIncorrect else null
                                        }
                                    },
                                    onBiometricClick = if (canUseBiometrics) triggerBiometrics else null,
                                    errorMessage = errorMsg
                                )
                            }

                            else -> {
                                MainAppContent(
                                    viewModel = viewModel,
                                    shortcutAction = shortcutAction,
                                    onConsumeShortcut = { pendingShortcutAction.value = null }
                                )
                            }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingShortcutAction.value = intent.getStringExtra("velora_shortcut_action")
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            viewModel.onAppBackgrounded()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppContent(
    viewModel: VeloraViewModel,
    shortcutAction: String? = null,
    onConsumeShortcut: () -> Unit = {}
) {
    var selectedScreen by remember { mutableIntStateOf(0) }
    val subScreenBackStack = remember { mutableStateListOf<VeloraSubScreen>() }
    val activeSubScreen = subScreenBackStack.lastOrNull() ?: VeloraSubScreen.NONE
    var showActionSheet by remember { mutableStateOf(false) }

    fun pushSubScreen(target: VeloraSubScreen) {
        if (target == VeloraSubScreen.NONE) {
            subScreenBackStack.clear()
        } else if (subScreenBackStack.lastOrNull() != target) {
            subScreenBackStack.add(target)
        }
    }

    fun popSubScreen() {
        if (subScreenBackStack.isNotEmpty()) {
            subScreenBackStack.removeAt(subScreenBackStack.lastIndex)
        }
    }

    // Dialog / Sheet state controllers
    var showSmartInputSheet by remember { mutableStateOf(false) }
    var showAddIncomeDialog by remember { mutableStateOf(false) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var showPayDebtDialog by remember { mutableStateOf(false) }
    var showBuyInvestmentDialog by remember { mutableStateOf(false) }
    var showSellInvestmentDialog by remember { mutableStateOf(false) }
    var showOcrScannerDialog by remember { mutableStateOf(false) }
    var showSplitTxDialog by remember { mutableStateOf(false) }
    var showReconcileDialog by remember { mutableStateOf(false) }
    var showSetupPinModal by remember { mutableStateOf(false) }
    var homeSelectedTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var activeSwitchSourceFundId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(shortcutAction) {
        when (shortcutAction) {
            "quick_expense" -> {
                subScreenBackStack.clear()
                selectedScreen = 0
                showAddExpenseDialog = true
                onConsumeShortcut()
            }
            "scan_receipt" -> {
                subScreenBackStack.clear()
                selectedScreen = 1
                showOcrScannerDialog = true
                onConsumeShortcut()
            }
            "net_worth" -> {
                pushSubScreen(VeloraSubScreen.NET_WORTH)
                onConsumeShortcut()
            }
        }
    }

    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val stocks by viewModel.stocks.collectAsState()
    val funds by viewModel.funds.collectAsState()
    val allFunds by viewModel.allFunds.collectAsState()
    val pendingReservedByFund by viewModel.pendingReservedUnitsByFundId.collectAsState()
    val fundDirectoryEntries by viewModel.fundDirectoryEntries.collectAsState()
    val fundDirectoryUpdatedAtMillis by viewModel.fundDirectoryUpdatedAtMillis.collectAsState()
    val isFetchingFundDirectory by viewModel.isFetchingFundDirectory.collectAsState()
    val stockDirectoryEntries by viewModel.stockDirectoryEntries.collectAsState()
    val stockDirectoryUpdatedAtMillis by viewModel.stockDirectoryUpdatedAtMillis.collectAsState()
    val isFetchingStockDirectory by viewModel.isFetchingStockDirectory.collectAsState()
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val copy = remember(language) { v130Copy(language) }
    val copy200 = remember(language) { v200Copy(language) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    BackHandler(enabled = activeSubScreen != VeloraSubScreen.NONE || selectedScreen != 0) {
        if (activeSubScreen != VeloraSubScreen.NONE) {
            popSubScreen()
        } else {
            selectedScreen = 0
        }
    }

    // VELORA 2.0 (#31): 5 primary top-level tabs with Wealth Hub as central tab #2
    val navItems = remember(copy200) {
        listOf(
            Triple(0, copy200.navHome, Icons.Default.AccountBalanceWallet),
            Triple(1, copy200.navTransactions, Icons.Default.ReceiptLong),
            Triple(2, copy200.navWealthHub, Icons.Default.AutoAwesome),
            Triple(3, copy200.navInvestments, Icons.Default.ShowChart),
            Triple(4, copy200.navAnalytics, Icons.Default.PieChart)
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp && activeSubScreen == VeloraSubScreen.NONE

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (!useNavigationRail && activeSubScreen == VeloraSubScreen.NONE) {
                        Column(
                            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .testTag("main_bottom_navigation")
                            ) {
                                for ((index, label, icon) in navItems) {
                                    val isSelected = selectedScreen == index
                                    NavigationBarItem(
                                        selected = isSelected,
                                        onClick = {
                                            subScreenBackStack.clear()
                                            selectedScreen = index
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = label,
                                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        ),
                                        modifier = Modifier.testTag("nav_tab_$index")
                                    )
                                }
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (activeSubScreen == VeloraSubScreen.NONE && selectedScreen in listOf(0, 1, 3)) {
                        FloatingActionButton(
                            onClick = { showActionSheet = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = CircleShape,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                            modifier = Modifier
                                .border(1.dp, VeloraGold.copy(alpha = 0.4f), CircleShape)
                                .testTag("main_speed_dial_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = strings.addTransactionDesc,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        Row(modifier = Modifier.fillMaxHeight()) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .testTag("main_navigation_rail")
                            ) {
                                Spacer(modifier = Modifier.height(16.dp))
                                for ((index, label, icon) in navItems) {
                                    val isSelected = selectedScreen == index && activeSubScreen == VeloraSubScreen.NONE
                                    NavigationRailItem(
                                        selected = isSelected,
                                        onClick = {
                                            subScreenBackStack.clear()
                                            selectedScreen = index
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = label,
                                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        ),
                                        modifier = Modifier.testTag("rail_tab_$index")
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                NavigationRailItem(
                                    selected = activeSubScreen == VeloraSubScreen.SETTINGS,
                                    onClick = { pushSubScreen(VeloraSubScreen.SETTINGS) },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = strings.navSettings
                                        )
                                    },
                                    label = { Text(copy200.navSettings, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    ),
                                    modifier = Modifier.testTag("rail_settings_item")
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        val contentStateKey = if (activeSubScreen != VeloraSubScreen.NONE) {
                            100 + activeSubScreen.ordinal
                        } else {
                            selectedScreen
                        }

                        AnimatedContent(
                            targetState = contentStateKey,
                            transitionSpec = {
                                val forward = targetState >= initialState
                                val enterSlide = slideInHorizontally(animationSpec = tween(220)) { w ->
                                    if (forward) w / 10 else -w / 10
                                } + fadeIn(animationSpec = tween(200))
                                val exitSlide = slideOutHorizontally(animationSpec = tween(180)) { w ->
                                    if (forward) -w / 14 else w / 14
                                } + fadeOut(animationSpec = tween(160))
                                enterSlide togetherWith exitSlide
                            },
                            label = "velora_screen_transition"
                        ) { routeKey ->
                            if (routeKey >= 100) {
                                when (VeloraSubScreen.entries[routeKey - 100]) {
                                    VeloraSubScreen.NET_WORTH -> NetWorthDashboardScreen(
                                        viewModel = viewModel,
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.WEEKLY_RECAP -> WeeklyRecapScreen(
                                        viewModel = viewModel,
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.HEALTH_SCORE -> FinancialHealthScreen(
                                        viewModel = viewModel,
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.BILLS -> BillsTrackerScreen(
                                        viewModel = viewModel,
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.SAVINGS_GOALS -> SavingsGoalsScreen(
                                        viewModel = viewModel,
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.WEALTH_HUB -> WealthHubScreen(
                                        viewModel = viewModel,
                                        isTopLevelTab = false,
                                        onBack = { popSubScreen() },
                                        onOpenIntelligence = { pushSubScreen(VeloraSubScreen.VELORA_INTELLIGENCE) },
                                        onOpenCashFlow = { pushSubScreen(VeloraSubScreen.CASH_FLOW_SIMULATOR) },
                                        onOpenWhatIf = { pushSubScreen(VeloraSubScreen.WHAT_IF_SIMULATOR) },
                                        onOpenInvestmentIntel = { pushSubScreen(VeloraSubScreen.INVESTMENT_INTELLIGENCE) },
                                        onOpenNetWorth = { pushSubScreen(VeloraSubScreen.NET_WORTH) },
                                        onOpenHealthScore = { pushSubScreen(VeloraSubScreen.HEALTH_SCORE) },
                                        onOpenWeeklyRecap = { pushSubScreen(VeloraSubScreen.WEEKLY_RECAP) },
                                        onOpenBudgets2 = { pushSubScreen(VeloraSubScreen.BUDGETS_2) },
                                        onOpenBills = { pushSubScreen(VeloraSubScreen.BILLS) },
                                        onOpenSmartRules = { pushSubScreen(VeloraSubScreen.SMART_RULES) },
                                        onOpenSavingsGoals = { pushSubScreen(VeloraSubScreen.SAVINGS_GOALS) },
                                        onOpenDebtPayoff = { pushSubScreen(VeloraSubScreen.DEBT_PAYOFF) },
                                        onOpenMonthlyReport = { pushSubScreen(VeloraSubScreen.MONTHLY_REPORT) },
                                        onOpenFinancialCalendar = { pushSubScreen(VeloraSubScreen.FINANCIAL_CALENDAR) }
                                    )
                                    VeloraSubScreen.VELORA_INTELLIGENCE -> VeloraIntelligenceScreen(
                                        viewModel = viewModel,
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.CASH_FLOW_SIMULATOR -> CashFlowSimulatorScreen(
                                        viewModel = viewModel,
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.WHAT_IF_SIMULATOR -> WhatIfSimulatorScreen(
                                        viewModel = viewModel,
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.INVESTMENT_INTELLIGENCE -> InvestmentIntelligenceScreen(
                                        viewModel = viewModel,
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.BUDGETS_2 -> Budgets2Screen(
                                        viewModel = viewModel,
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.SMART_RULES -> SmartRulesScreen(
                                        viewModel = viewModel,
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.DEBT_PAYOFF -> DebtPayoffScreen(
                                        viewModel = viewModel,
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.MONTHLY_REPORT -> MonthlyReportScreen(
                                        viewModel = viewModel,
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.FINANCIAL_CALENDAR -> FinancialCalendarScreen(
                                        viewModel = viewModel,
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.SETTINGS -> SettingsScreen(
                                        viewModel = viewModel,
                                        onSetupPinClick = { showSetupPinModal = true },
                                        onBack = { popSubScreen() }
                                    )
                                    VeloraSubScreen.NONE -> Unit
                                }
                            } else {
                                when (routeKey) {
                                    0 -> HomeScreen(
                                        viewModel = viewModel,
                                        onNavigateToTransactions = { selectedScreen = 1 },
                                        onNavigateToInvestments = { selectedScreen = 3 },
                                        onTransactionClick = { tx -> homeSelectedTransaction = tx },
                                        onOpenNetWorth = { pushSubScreen(VeloraSubScreen.NET_WORTH) },
                                        onOpenWeeklyRecap = { pushSubScreen(VeloraSubScreen.WEEKLY_RECAP) },
                                        onOpenHealthScore = { pushSubScreen(VeloraSubScreen.HEALTH_SCORE) },
                                        onOpenBills = { pushSubScreen(VeloraSubScreen.BILLS) },
                                        onOpenSavingsGoals = { pushSubScreen(VeloraSubScreen.SAVINGS_GOALS) },
                                        onOpenWealthHub = { selectedScreen = 2 },
                                        onOpenIntelligence = { pushSubScreen(VeloraSubScreen.VELORA_INTELLIGENCE) },
                                        onOpenCashFlow = { pushSubScreen(VeloraSubScreen.CASH_FLOW_SIMULATOR) },
                                        onOpenWhatIf = { pushSubScreen(VeloraSubScreen.WHAT_IF_SIMULATOR) },
                                        onOpenBudgets2 = { pushSubScreen(VeloraSubScreen.BUDGETS_2) },
                                        onOpenDebtPayoff = { pushSubScreen(VeloraSubScreen.DEBT_PAYOFF) },
                                        onOpenMonthlyReport = { pushSubScreen(VeloraSubScreen.MONTHLY_REPORT) },
                                        onOpenFinancialCalendar = { pushSubScreen(VeloraSubScreen.FINANCIAL_CALENDAR) },
                                        onOpenSettings = { pushSubScreen(VeloraSubScreen.SETTINGS) },
                                        onOpenScanReceipt = { showOcrScannerDialog = true },
                                        onOpenSplitTx = { showSplitTxDialog = true },
                                        onOpenReconcile = { showReconcileDialog = true }
                                    )
                                    1 -> TransactionsScreen(
                                        viewModel = viewModel,
                                        onOpenSmartInput = { showSmartInputSheet = true },
                                        onOpenSmartRules = { pushSubScreen(VeloraSubScreen.SMART_RULES) }
                                    )
                                    2 -> WealthHubScreen(
                                        viewModel = viewModel,
                                        isTopLevelTab = true,
                                        onBack = { selectedScreen = 0 },
                                        onOpenIntelligence = { pushSubScreen(VeloraSubScreen.VELORA_INTELLIGENCE) },
                                        onOpenCashFlow = { pushSubScreen(VeloraSubScreen.CASH_FLOW_SIMULATOR) },
                                        onOpenWhatIf = { pushSubScreen(VeloraSubScreen.WHAT_IF_SIMULATOR) },
                                        onOpenInvestmentIntel = { pushSubScreen(VeloraSubScreen.INVESTMENT_INTELLIGENCE) },
                                        onOpenNetWorth = { pushSubScreen(VeloraSubScreen.NET_WORTH) },
                                        onOpenHealthScore = { pushSubScreen(VeloraSubScreen.HEALTH_SCORE) },
                                        onOpenWeeklyRecap = { pushSubScreen(VeloraSubScreen.WEEKLY_RECAP) },
                                        onOpenBudgets2 = { pushSubScreen(VeloraSubScreen.BUDGETS_2) },
                                        onOpenBills = { pushSubScreen(VeloraSubScreen.BILLS) },
                                        onOpenSmartRules = { pushSubScreen(VeloraSubScreen.SMART_RULES) },
                                        onOpenSavingsGoals = { pushSubScreen(VeloraSubScreen.SAVINGS_GOALS) },
                                        onOpenDebtPayoff = { pushSubScreen(VeloraSubScreen.DEBT_PAYOFF) },
                                        onOpenMonthlyReport = { pushSubScreen(VeloraSubScreen.MONTHLY_REPORT) },
                                        onOpenFinancialCalendar = { pushSubScreen(VeloraSubScreen.FINANCIAL_CALENDAR) }
                                    )
                                    3 -> InvestmentsScreen(
                                        viewModel = viewModel,
                                        onOpenInvestmentIntelligence = {
                                            pushSubScreen(VeloraSubScreen.INVESTMENT_INTELLIGENCE)
                                        },
                                        isMutualFundSwitchActive = (activeSwitchSourceFundId != null),
                                        onOpenMutualFundSwitch = { srcFund ->
                                            activeSwitchSourceFundId = srcFund.id
                                        }
                                    )
                                    4 -> AnalyticsScreen(
                                        viewModel = viewModel,
                                        onOpenWeeklyRecap = { pushSubScreen(VeloraSubScreen.WEEKLY_RECAP) },
                                        onOpenHealthScore = { pushSubScreen(VeloraSubScreen.HEALTH_SCORE) },
                                        onOpenWealthHub = { selectedScreen = 2 },
                                        onOpenIntelligence = { pushSubScreen(VeloraSubScreen.VELORA_INTELLIGENCE) },
                                        onOpenCashFlow = { pushSubScreen(VeloraSubScreen.CASH_FLOW_SIMULATOR) },
                                        onOpenWhatIf = { pushSubScreen(VeloraSubScreen.WHAT_IF_SIMULATOR) },
                                        onOpenMonthlyReport = { pushSubScreen(VeloraSubScreen.MONTHLY_REPORT) },
                                        onOpenFinancialCalendar = { pushSubScreen(VeloraSubScreen.FINANCIAL_CALENDAR) },
                                        onOpenBudgets2 = { pushSubScreen(VeloraSubScreen.BUDGETS_2) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-screen Mutual Fund Switching screen hosted directly inside MainActivity's edge-to-edge Window
        activeSwitchSourceFundId?.let { srcId ->
            val srcFund = allFunds.find { it.id == srcId }
            if (srcFund != null) {
                val reservedUnits = pendingReservedByFund[srcFund.id] ?: 0.0
                val availableUnits = (srcFund.totalUnits - reservedUnits).coerceAtLeast(0.0)
                MutualFundSwitchingSheet(
                    sourceFund = srcFund,
                    availableUnits = availableUnits,
                    reservedPendingUnits = reservedUnits,
                    allFunds = allFunds,
                    directoryEntries = fundDirectoryEntries,
                    isFetchingDirectory = isFetchingFundDirectory,
                    onFetchDirectory = { viewModel.fetchMutualFundDirectory() },
                    onDismiss = { activeSwitchSourceFundId = null },
                    onSubmitPendingSwitch = { destName, destManager, destType, unitsToSwitch, estSrcNav, estDstNav, estFee, srcValMs, dstValMs, notes, dirEntry, onComplete ->
                        viewModel.submitPendingMutualFundSwitch(
                            sourceFundId = srcFund.id,
                            destFundName = destName,
                            destFundManager = destManager,
                            destFundType = destType,
                            unitsToSwitch = unitsToSwitch,
                            estimatedSourceNav = estSrcNav,
                            estimatedDestNav = estDstNav,
                            estimatedFee = estFee,
                            sourceValuationDateMillis = srcValMs,
                            destValuationDateMillis = dstValMs,
                            notes = notes,
                            destDirectoryEntry = dirEntry
                        ) { ok, err ->
                            onComplete(ok, err)
                            if (ok) activeSwitchSourceFundId = null
                        }
                    }
                )
            }
        }
    }

    // Speed Dial Action Bottom Sheet — Smart Input, OCR Receipt Scan, Split & Quick Actions
    if (showActionSheet) {
        ModalBottomSheet(
            onDismissRequest = { showActionSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.financialActionsTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                ActionSheetItem(
                    icon = Icons.Default.AutoAwesome,
                    iconBg = VeloraGold,
                    title = copy.smartInputTitle,
                    subtitle = copy.smartInputSubtitle,
                    testTag = "speed_dial_smart_input",
                    onClick = {
                        showActionSheet = false
                        showSmartInputSheet = true
                    }
                )

                ActionSheetItem(
                    icon = Icons.Default.DocumentScanner,
                    iconBg = ElectricCyan,
                    title = copy200.scanReceiptTitle,
                    subtitle = copy200.ocrDraftWarning,
                    testTag = "speed_dial_ocr_scan",
                    onClick = {
                        showActionSheet = false
                        showOcrScannerDialog = true
                    }
                )

                ActionSheetItem(
                    icon = Icons.Default.CallSplit,
                    iconBg = VeloraGold,
                    title = copy200.splitTransactionTitle,
                    subtitle = copy200.splitExactMatchError,
                    testTag = "speed_dial_split_tx",
                    onClick = {
                        showActionSheet = false
                        showSplitTxDialog = true
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                ActionSheetItem(
                    icon = Icons.Default.SouthWest,
                    iconBg = EmeraldIncome,
                    title = strings.actionAddIncome,
                    subtitle = strings.actionAddIncomeSub,
                    onClick = {
                        showActionSheet = false
                        showAddIncomeDialog = true
                    }
                )

                ActionSheetItem(
                    icon = Icons.Default.NorthEast,
                    iconBg = CrimsonExpense,
                    title = strings.actionAddExpense,
                    subtitle = strings.actionAddExpenseSub,
                    onClick = {
                        showActionSheet = false
                        showAddExpenseDialog = true
                    }
                )

                ActionSheetItem(
                    icon = Icons.Default.SwapHoriz,
                    iconBg = ElectricCyan,
                    title = strings.actionTransfer,
                    subtitle = strings.actionTransferSub,
                    onClick = {
                        showActionSheet = false
                        showTransferDialog = true
                    }
                )

                ActionSheetItem(
                    icon = Icons.Default.CreditCard,
                    iconBg = AmberLiability,
                    title = strings.actionPayDebt,
                    subtitle = strings.actionPayDebtSub,
                    onClick = {
                        showActionSheet = false
                        showPayDebtDialog = true
                    }
                )

                ActionSheetItem(
                    icon = Icons.Default.AccountBalance,
                    iconBg = ElectricCyan,
                    title = copy200.reconcileAccountTitle,
                    subtitle = copy200.reconcileIsolatedNote,
                    testTag = "speed_dial_reconcile",
                    onClick = {
                        showActionSheet = false
                        showReconcileDialog = true
                    }
                )

                ActionSheetItem(
                    icon = Icons.Default.ShowChart,
                    iconBg = VeloraGold,
                    title = strings.actionBuyInvestment,
                    subtitle = strings.actionBuyInvestmentSub,
                    onClick = {
                        showActionSheet = false
                        showBuyInvestmentDialog = true
                    }
                )

                ActionSheetItem(
                    icon = Icons.Default.ShowChart,
                    iconBg = EmeraldIncome,
                    title = strings.actionSellInvestment,
                    subtitle = strings.actionSellInvestmentSub,
                    onClick = {
                        showActionSheet = false
                        showSellInvestmentDialog = true
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // VELORA 2.0 Global Dialogs
    if (showOcrScannerDialog) {
        ReceiptScannerOcrDialog(
            accounts = accounts,
            categories = categories,
            onDismiss = { showOcrScannerDialog = false },
            onConfirmSave = { draft, accId, catId, title, total, dateMs, notes ->
                viewModel.v2.confirmSaveReceiptDraft(
                    draft = draft,
                    accountId = accId,
                    categoryId = catId,
                    finalTitle = title,
                    finalTotalAmount = total,
                    finalDateMillis = dateMs,
                    notes = notes
                ) {
                    showOcrScannerDialog = false
                }
            }
        )
    }

    if (showSplitTxDialog) {
        SplitTransactionDialog(
            accounts = accounts,
            categories = categories,
            onDismiss = { showSplitTxDialog = false },
            onConfirmSplit = { title, total, accId, inputs, byPercentages ->
                viewModel.v2.saveExpenseWithSplits(
                    title = title,
                    totalAmount = total,
                    dateMillis = System.currentTimeMillis(),
                    accountId = accId,
                    notes = null,
                    splits = inputs,
                    byPercentages = byPercentages
                ) { ok, _ ->
                    if (ok) showSplitTxDialog = false
                }
            }
        )
    }

    if (showReconcileDialog) {
        ReconcileAccountDialog(
            accounts = accounts,
            onDismiss = { showReconcileDialog = false },
            onConfirmReconcile = { accId, actual, note ->
                viewModel.v2.reconcileWithStatement(accId, actual, note.ifBlank { null })
                showReconcileDialog = false
            }
        )
    }

    // Smart Natural-Language Transaction Sheet
    if (showSmartInputSheet) {
        SmartTransactionSheet(
            accounts = accounts,
            categories = categories,
            existingTransactions = transactions,
            onDismiss = { showSmartInputSheet = false },
            onConfirmSave = { draft, onComplete ->
                viewModel.saveParsedTransaction(draft) { success, err ->
                    onComplete(success, err)
                    if (success) showSmartInputSheet = false
                }
            }
        )
    }

    // Home Recent Transaction Detail Dialog
    homeSelectedTransaction?.let { tx ->
        TransactionDetailDialog(
            transaction = tx,
            accounts = accounts,
            categories = categories,
            onDismiss = { homeSelectedTransaction = null },
            onDelete = {
                viewModel.deleteTransaction(tx)
                homeSelectedTransaction = null
            }
        )
    }

    if (showAddIncomeDialog) {
        AddIncomeDialog(
            accounts = accounts,
            categories = categories,
            onDismiss = { showAddIncomeDialog = false },
            onConfirm = { title, amount, accId, catId, notes ->
                viewModel.addIncome(title, amount, System.currentTimeMillis(), accId, catId, notes)
                showAddIncomeDialog = false
            }
        )
    }

    if (showAddExpenseDialog) {
        AddExpenseDialog(
            accounts = accounts,
            categories = categories,
            onDismiss = { showAddExpenseDialog = false },
            onConfirm = { title, amount, accId, catId, notes ->
                viewModel.addExpense(title, amount, System.currentTimeMillis(), accId, catId, notes)
                showAddExpenseDialog = false
            }
        )
    }

    if (showTransferDialog) {
        TransferInternalDialog(
            accounts = accounts,
            onDismiss = { showTransferDialog = false },
            onConfirm = { title, amount, fromId, toId, notes ->
                viewModel.addTransfer(title, amount, System.currentTimeMillis(), fromId, toId, notes)
                showTransferDialog = false
            }
        )
    }

    if (showPayDebtDialog) {
        PayDebtDialog(
            accounts = accounts,
            onDismiss = { showPayDebtDialog = false },
            onConfirm = { title, amount, liquidId, liabilityId, notes ->
                viewModel.payDebt(title, amount, System.currentTimeMillis(), liquidId, liabilityId, notes)
                showPayDebtDialog = false
            }
        )
    }

    if (showBuyInvestmentDialog) {
        BuyInvestmentDialog(
            accounts = accounts,
            directoryEntries = fundDirectoryEntries,
            isFetchingDirectory = isFetchingFundDirectory,
            fundDirectoryUpdatedAtMillis = fundDirectoryUpdatedAtMillis,
            onFetchDirectory = { viewModel.fetchMutualFundDirectory() },
            stockDirectoryEntries = stockDirectoryEntries,
            isFetchingStockDirectory = isFetchingStockDirectory,
            stockDirectoryUpdatedAtMillis = stockDirectoryUpdatedAtMillis,
            onFetchStockDirectory = { viewModel.fetchStockDirectory() },
            onSearchRemoteStocks = { q -> viewModel.searchRemoteIdxStocks(q) },
            onLookupLiveStockPrice = { t, cb -> viewModel.lookupLiveStockPrice(t, cb) },
            onDismiss = { showBuyInvestmentDialog = false },
            onConfirmStock = { ticker, company, lots, price, fee, accId, onComplete ->
                viewModel.buyStock(ticker, company, lots, price, fee, System.currentTimeMillis(), accId, null) { success, err ->
                    onComplete(success, err)
                    if (success) showBuyInvestmentDialog = false
                }
            },
            onConfirmStockWithExchange = { ticker, company, exch, lots, price, fee, accId, onComplete ->
                viewModel.buyStock(ticker, company, lots, price, fee, System.currentTimeMillis(), accId, null, exchange = exch) { success, err ->
                    onComplete(success, err)
                    if (success) showBuyInvestmentDialog = false
                }
            },
            onConfirmFund = { name, manager, type, units, nav, fee, accId, onComplete ->
                viewModel.buyMutualFund(name, manager, type, units, nav, fee, System.currentTimeMillis(), accId, null) { success, err ->
                    onComplete(success, err)
                    if (success) showBuyInvestmentDialog = false
                }
            },
            onConfirmFundFull = { name, manager, type, units, nav, fee, accId, prodCode, isin, extId, curr, ojkName, valDateMs, onComplete ->
                viewModel.buyMutualFund(
                    fundName = name,
                    manager = manager,
                    type = type,
                    units = units,
                    nav = nav,
                    fee = fee,
                    dateMillis = System.currentTimeMillis(),
                    sourceAccountId = accId,
                    notes = null,
                    productCode = prodCode,
                    isinCode = isin,
                    externalProviderId = extId,
                    currency = curr,
                    ojkName = ojkName,
                    valuationDateMillis = valDateMs
                ) { success, err ->
                    onComplete(success, err)
                    if (success) showBuyInvestmentDialog = false
                }
            }
        )
    }

    if (showSellInvestmentDialog) {
        SellInvestmentDialog(
            stocks = stocks,
            funds = funds,
            accounts = accounts,
            onDismiss = { showSellInvestmentDialog = false },
            onConfirmStockSell = { stockId, lots, price, fee, destAccId, onComplete ->
                viewModel.sellStock(stockId, lots, price, fee, System.currentTimeMillis(), destAccId, null) { success, err ->
                    onComplete(success, err)
                    if (success) showSellInvestmentDialog = false
                }
            },
            onConfirmFundSell = { fundId, units, nav, fee, destAccId, onComplete ->
                viewModel.sellMutualFund(fundId, units, nav, fee, System.currentTimeMillis(), destAccId, null) { success, err ->
                    onComplete(success, err)
                    if (success) showSellInvestmentDialog = false
                }
            }
        )
    }

    if (showSetupPinModal) {
        var firstPin by remember { mutableStateOf<String?>(null) }
        var pinError by remember { mutableStateOf<String?>(null) }

        VeloraLuxuryDialog(
            onDismissRequest = { showSetupPinModal = false },
            title = if (firstPin == null) strings.createNewPinTitle else strings.confirmPinTitle,
            headerIcon = Icons.Default.Lock,
            dismissText = strings.cancel,
            onDismissAction = { showSetupPinModal = false }
        ) {
            LockScreen(
                isSetupMode = true,
                onPinEntered = { entered ->
                    if (firstPin == null) {
                        firstPin = entered
                        pinError = null
                    } else {
                        if (entered == firstPin) {
                            viewModel.setupPin(entered)
                            showSetupPinModal = false
                        } else {
                            firstPin = null
                            pinError = strings.pinMismatch
                        }
                    }
                },
                errorMessage = pinError
            )
        }
    }
}

@Composable
fun ActionSheetItem(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(iconBg.copy(alpha = 0.14f))
                    .border(1.dp, iconBg.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconBg, modifier = Modifier.size(21.dp))
            }

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
