package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.BillReminderScheduler
import com.example.data.local.InvestmentLogoStorage
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.BillCategory
import com.example.data.model.BillEntity
import com.example.data.model.BillPaymentEntity
import com.example.data.model.BillRecurrence
import com.example.data.model.BillStatus
import com.example.data.model.BudgetEntity
import com.example.data.model.CashFlowHorizon
import com.example.data.model.CategoryEntity
import com.example.data.model.ContributionCadence
import com.example.data.model.GoalCategory
import com.example.data.model.GoalContributionEntity
import com.example.data.model.GoalStatus
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.MarketPriceSnapshotEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundType
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.WhatIfScenarioEntity
import com.example.data.model.WhatIfScenarioType
import com.example.data.remote.IdxStockDirectory
import com.example.data.remote.MarketSyncScheduler
import com.example.data.remote.MarketSyncService
import com.example.data.remote.MutualFundDirectoryCache
import com.example.data.remote.MutualFundDirectoryEntry
import com.example.data.remote.MutualFundFeedClient
import com.example.data.remote.MutualFundSyncDiagnosticsStore
import com.example.data.remote.ProviderAttemptDiagnostic
import com.example.data.remote.StockDirectoryCache
import com.example.data.remote.StockDirectoryEntry
import com.example.data.remote.VeloraGeminiService
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.VeloraRepository
import com.example.ui.theme.ThemeStartupMirror
import kotlin.math.roundToLong
import com.example.domain.AdvancedInvestmentIntelligence
import com.example.domain.BillSummary
import com.example.domain.BillTrackerEngine
import com.example.domain.CashFlowProjectionResult
import com.example.domain.CashFlowSimulatorEngine
import com.example.domain.FinanceCalculator
import com.example.domain.FinancialHealthEngine
import com.example.domain.FinancialHealthReport
import com.example.domain.FinancialInsightsEngine
import com.example.domain.GoalProjection
import com.example.domain.HealthGrade
import com.example.domain.InsightCard
import com.example.domain.IntelligenceAnswer
import com.example.domain.IntelligenceInsightItem
import com.example.domain.InvestmentAccountingEngine
import com.example.domain.InvestmentAllocationData
import com.example.domain.MutualFundPortfolioSummary
import com.example.domain.MutualFundSwitchEngine
import com.example.domain.ParsedTransactionDraft
import com.example.domain.PortfolioAnalyticsEngine
import com.example.domain.SavingsGoalEngine
import com.example.domain.SmartTransactionParser
import com.example.domain.StockPortfolioSummary
import com.example.domain.SwitchReversalEligibility
import com.example.domain.SwitchSettlementStatuses
import com.example.domain.VeloraIntelligenceEngine
import com.example.domain.WealthContextSnapshot
import com.example.domain.WeeklyRecapEngine
import com.example.domain.WeeklyRecapSummary
import com.example.domain.WhatIfParameters
import com.example.domain.WhatIfSimulationResult
import com.example.domain.WhatIfSimulatorEngine
import com.example.security.BackupCryptoEngine
import com.example.security.SecurityManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class DashboardSummary(
    val netWorth: Long = 0L,
    val liquidMoney: Long = 0L,
    val totalLiabilities: Long = 0L,
    val stockMarketValue: Long = 0L,
    val mutualFundMarketValue: Long = 0L,
    val totalInvestmentValue: Long = 0L,
    val totalInvestmentUnrealizedPL: Long = 0L,
    val monthlyIncome: Long = 0L,
    val monthlyExpense: Long = 0L,
    val monthlySurplus: Long = 0L,
    val savingsRate: Int = 0
)

data class PendingSwitchPairUi(
    val switchGroupUuid: String,
    val switchOutLeg: InvestmentTransactionEntity,
    val switchInLeg: InvestmentTransactionEntity
)

class VeloraViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    val logoStorage = InvestmentLogoStorage(application)
    val repository = VeloraRepository(db, logoStorage)
    val preferences = PreferencesRepository(application)

    val accounts: StateFlow<List<AccountEntity>> = repository.activeAccounts.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val transactions: StateFlow<List<TransactionEntity>> = repository.allTransactions.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val ledger: StateFlow<List<InvestmentTransactionEntity>> = repository.allLedger.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val stocks: StateFlow<List<StockHoldingEntity>> = repository.activeStocks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val allStocks: StateFlow<List<StockHoldingEntity>> = repository.allStocks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val funds: StateFlow<List<MutualFundHoldingEntity>> = repository.activeFunds.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val allFunds: StateFlow<List<MutualFundHoldingEntity>> = repository.allFunds.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val snapshots: StateFlow<List<MarketPriceSnapshotEntity>> = repository.allSnapshots.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val bills: StateFlow<List<BillEntity>> = repository.allBills.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val billPayments: StateFlow<List<BillPaymentEntity>> = repository.allBillPayments.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val savingsGoals: StateFlow<List<SavingsGoalEntity>> = repository.allSavingsGoals.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val goalContributions: StateFlow<List<GoalContributionEntity>> = repository.allGoalContributions.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val stockSummary: StateFlow<StockPortfolioSummary> = allStocks.map { list ->
        InvestmentAccountingEngine.summarizeStockPortfolio(list)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StockPortfolioSummary())

    val fundSummary: StateFlow<MutualFundPortfolioSummary> = allFunds.map { list ->
        InvestmentAccountingEngine.summarizeMutualFundPortfolio(list)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MutualFundPortfolioSummary())

    val pendingSwitches: StateFlow<List<PendingSwitchPairUi>> = ledger.map { entries ->
        entries
            .filter {
                it.assetType == com.example.data.model.AssetType.MUTUAL_FUND &&
                    it.settlementStatus == SwitchSettlementStatuses.PENDING &&
                    !it.switchGroupUuid.isNullOrBlank()
            }
            .groupBy { it.switchGroupUuid!! }
            .mapNotNull { (groupId, groupEntries) ->
                val outLeg = groupEntries.firstOrNull {
                    it.actionType == com.example.data.model.InvestmentAction.SWITCH_OUT
                }
                val inLeg = groupEntries.firstOrNull {
                    it.actionType == com.example.data.model.InvestmentAction.SWITCH_IN
                }
                if (outLeg != null && inLeg != null) {
                    PendingSwitchPairUi(groupId, outLeg, inLeg)
                } else null
            }
            .sortedByDescending { it.switchOutLeg.dateMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingReservedUnitsByFundId: StateFlow<Map<Long, Double>> = ledger.map { entries ->
        entries
            .filter {
                it.assetType == com.example.data.model.AssetType.MUTUAL_FUND &&
                    it.actionType == com.example.data.model.InvestmentAction.SWITCH_OUT &&
                    it.settlementStatus == SwitchSettlementStatuses.PENDING
            }
            .groupBy { it.assetId }
            .mapValues { (_, list) -> MutualFundSwitchEngine.calculatePendingReservedOutUnits(list) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val allocationData: StateFlow<InvestmentAllocationData> = combine(stocks, funds) { stks, fnds ->
        PortfolioAnalyticsEngine.calculateAllocation(stks, fnds)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), InvestmentAllocationData())

    val categories: StateFlow<List<CategoryEntity>> = repository.allCategories.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val budgets: StateFlow<List<BudgetEntity>> = repository.allBudgets.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _theme = MutableStateFlow(ThemeStartupMirror.getSavedTheme(application))
    val theme: StateFlow<AppTheme> = _theme.asStateFlow()

    val language: StateFlow<AppLanguage> = preferences.languageFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.ID
    )

    val hideBalance: StateFlow<Boolean> = preferences.hideBalanceFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), false
    )

    val onboardingCompleted: StateFlow<Boolean> = preferences.onboardingCompletedFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), false
    )

    val marketSyncEnabled: StateFlow<Boolean> = preferences.marketSyncEnabledFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), true
    )

    val billRemindersEnabled: StateFlow<Boolean> = preferences.billRemindersEnabledFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), true
    )

    val lastMarketSyncMillis: StateFlow<Long> = preferences.lastMarketSyncMillisFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0L
    )

    val lastMarketSyncStatus: StateFlow<String> = preferences.lastMarketSyncStatusFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "MANUAL"
    )

    val lastMarketSyncMessage: StateFlow<String> = preferences.lastMarketSyncMessageFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ""
    )

    val aiAssistantEnabled: StateFlow<Boolean> = preferences.aiAssistantEnabledFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), false
    )

    val customNavFeedUrl: StateFlow<String> = preferences.customNavFeedUrlFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ""
    )

    val cashFlowSafetyBuffer: StateFlow<Long> = preferences.cashFlowSafetyBufferFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0L
    )

    val lastFundSyncMillis: StateFlow<Long> = preferences.lastFundSyncMillisFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0L
    )

    val lastFundSyncStatus: StateFlow<String> = preferences.lastFundSyncStatusFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "MANUAL"
    )

    val lastFundSyncMessage: StateFlow<String> = preferences.lastFundSyncMessageFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ""
    )

    val whatIfScenarios: StateFlow<List<WhatIfScenarioEntity>> = repository.allWhatIfScenarios.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val syncQueue = com.example.data.remote.MarketSyncQueueCoordinator(
        scope = viewModelScope,
        runSingleSync = { fundId, showToastOnResult ->
            executeSingleMutualFundSync(fundId, showToastOnResult)
        },
        runFullSync = { showToastOnResult ->
            executeFullPortfolioSync(showToastOnResult)
        }
    )

    val isSyncingMarket: StateFlow<Boolean> = syncQueue.isSyncing

    private val _fundSyncDiagnostics = MutableStateFlow<Map<Long, List<ProviderAttemptDiagnostic>>>(emptyMap())
    val fundSyncDiagnostics: StateFlow<Map<Long, List<ProviderAttemptDiagnostic>>> = _fundSyncDiagnostics.asStateFlow()

    // Cold-launch animated intro state (in-memory per process start; never persisted)
    private val _hasPlayedIntro = MutableStateFlow(false)
    val hasPlayedIntro: StateFlow<Boolean> = _hasPlayedIntro.asStateFlow()

    // Startup readiness gate so system SplashScreen waits until initial preferences & PIN state settle
    private val _isStartupStateReady = MutableStateFlow(false)
    val isStartupStateReady: StateFlow<Boolean> = _isStartupStateReady.asStateFlow()

    // Security Lock State
    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _isPinConfigured = MutableStateFlow(false)
    val isPinConfigured: StateFlow<Boolean> = _isPinConfigured.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _weeklyRecapOffset = MutableStateFlow(0)
    val weeklyRecapOffset: StateFlow<Int> = _weeklyRecapOffset.asStateFlow()

    private val _cashFlowHorizon = MutableStateFlow(CashFlowHorizon.DAYS_30)
    val cashFlowHorizon: StateFlow<CashFlowHorizon> = _cashFlowHorizon.asStateFlow()

    private val _intelligenceAnswer = MutableStateFlow<IntelligenceAnswer?>(null)
    val intelligenceAnswer: StateFlow<IntelligenceAnswer?> = _intelligenceAnswer.asStateFlow()

    private val _geminiStreamState = MutableStateFlow<VeloraGeminiService.GeminiStreamState?>(null)
    val geminiStreamState: StateFlow<VeloraGeminiService.GeminiStreamState?> = _geminiStreamState.asStateFlow()

    private val _fundDirectoryEntries = MutableStateFlow<List<MutualFundDirectoryEntry>>(emptyList())
    val fundDirectoryEntries: StateFlow<List<MutualFundDirectoryEntry>> = _fundDirectoryEntries.asStateFlow()

    private val _fundDirectoryUpdatedAtMillis = MutableStateFlow(0L)
    val fundDirectoryUpdatedAtMillis: StateFlow<Long> = _fundDirectoryUpdatedAtMillis.asStateFlow()

    private val _isFetchingFundDirectory = MutableStateFlow(false)
    val isFetchingFundDirectory: StateFlow<Boolean> = _isFetchingFundDirectory.asStateFlow()

    private val _stockDirectoryEntries = MutableStateFlow(IdxStockDirectory.curatedIdxBaseline)
    val stockDirectoryEntries: StateFlow<List<StockDirectoryEntry>> = _stockDirectoryEntries.asStateFlow()

    private val _stockDirectoryUpdatedAtMillis = MutableStateFlow(0L)
    val stockDirectoryUpdatedAtMillis: StateFlow<Long> = _stockDirectoryUpdatedAtMillis.asStateFlow()

    private val _isFetchingStockDirectory = MutableStateFlow(false)
    val isFetchingStockDirectory: StateFlow<Boolean> = _isFetchingStockDirectory.asStateFlow()

    private var geminiJob: Job? = null

    val v2: VeloraV2Controller by lazy {
        VeloraV2Controller(
            app = getApplication(),
            scope = viewModelScope,
            repository = repository,
            preferences = preferences,
            language = language,
            accounts = accounts,
            transactions = transactions,
            stocks = stocks,
            allStocks = allStocks,
            funds = funds,
            allFunds = allFunds,
            ledger = ledger,
            snapshots = snapshots,
            categories = categories,
            budgets = budgets,
            bills = bills,
            savingsGoals = savingsGoals,
            showToast = ::showToast
        )
    }

    fun markIntroCompleted() {
        _hasPlayedIntro.value = true
    }

    private fun isId(): Boolean = language.value == AppLanguage.ID

    init {
        viewModelScope.launch {
            var marketSyncOn = true
            try {
                checkInitialPinState()
                val dsTheme = runCatching { preferences.themeFlow.first() }.getOrNull()
                if (dsTheme != null) {
                    _theme.value = dsTheme
                    ThemeStartupMirror.saveTheme(getApplication(), dsTheme)
                    ThemeStartupMirror.applyFrameworkNightMode(getApplication(), dsTheme)
                }
                runCatching { preferences.languageFlow.first() }
                runCatching { preferences.onboardingCompletedFlow.first() }
                marketSyncOn = runCatching { preferences.marketSyncEnabledFlow.first() }.getOrDefault(true)
            } finally {
                _isStartupStateReady.value = true
            }

            if (marketSyncOn) {
                runCatching { MarketSyncScheduler.enablePeriodicSync(getApplication()) }
            }

            _fundSyncDiagnostics.value = runCatching {
                MutualFundSyncDiagnosticsStore(getApplication()).loadAll()
            }.getOrDefault(emptyMap())

            repository.initializeDefaultDataIfEmpty()
            repository.reconcileInvestmentLogos()

            val cachedDir = MutualFundDirectoryCache(getApplication()).load()
            if (cachedDir.entries.isNotEmpty()) {
                _fundDirectoryEntries.value = cachedDir.entries
                _fundDirectoryUpdatedAtMillis.value = cachedDir.updatedAtMillis
            }

            val cachedStocks = StockDirectoryCache(getApplication()).load()
            val mergedBaseline = IdxStockDirectory.deduplicate(cachedStocks.entries + IdxStockDirectory.curatedIdxBaseline)
            _stockDirectoryEntries.value = mergedBaseline
            _stockDirectoryUpdatedAtMillis.value = cachedStocks.updatedAtMillis

            if (MarketSyncService.isDirectoryStale(cachedStocks.updatedAtMillis)) {
                fetchStockDirectory(forceRefresh = false)
            }
            if (MarketSyncService.isDirectoryStale(cachedDir.updatedAtMillis)) {
                fetchMutualFundDirectory(forceRefresh = false)
            }

            val remindersOn = runCatching { preferences.billRemindersEnabledFlow.first() }.getOrDefault(true)
            if (remindersOn) {
                runCatching { BillReminderScheduler.scheduleDailyReminder(getApplication()) }
            }

            if (marketSyncOn && MarketSyncService.isNetworkAvailable(getApplication())) {
                val lastMarketMs = runCatching { preferences.lastMarketSyncMillisFlow.first() }.getOrDefault(0L)
                val lastFundMs = runCatching { preferences.lastFundSyncMillisFlow.first() }.getOrDefault(0L)
                val hasActiveStocks = runCatching { repository.getAllStocksSync().any { it.totalLots > 0 } }.getOrDefault(false)
                val hasMappedFunds = runCatching {
                    repository.getAllFundsSync().any {
                        it.totalUnits > 0.00001 && com.example.data.remote.MutualFundMatcher.hasValidIdentifiers(it)
                    }
                }.getOrDefault(false)
                val now = System.currentTimeMillis()
                val staleWindowMs = 6L * 60L * 60L * 1000L
                if ((hasActiveStocks && (now - lastMarketMs) >= staleWindowMs) ||
                    (hasMappedFunds && (now - lastFundMs) >= staleWindowMs)
                ) {
                    syncQueue.enqueueFullSync(showToast = false)
                }
            }
        }
    }

    private suspend fun checkInitialPinState() {
        val pinEnabled = SecurityManager.isPinEnabled(getApplication())
        _isPinConfigured.value = pinEnabled
        if (pinEnabled) {
            _isAppLocked.value = true
        }
    }

    val dashboardSummary: StateFlow<DashboardSummary> = combine(
        accounts, transactions, stocks, funds
    ) { accs, txs, stks, fnds ->
        val liquid = FinanceCalculator.calculateLiquidMoney(accs)
        val liabilities = FinanceCalculator.calculateTotalLiabilities(accs)
        val stockVal = FinanceCalculator.calculateStockMarketValue(stks)
        val fundVal = FinanceCalculator.calculateMutualFundMarketValue(fnds)
        val totalInvest = stockVal + fundVal
        val netWorth = FinanceCalculator.calculateTotalNetWorth(liquid, stockVal, fundVal, liabilities)

        val totalStockCost = stks.sumOf { it.totalCostBasis }
        val totalFundCost = fnds.sumOf { it.totalCostBasis }
        val unrealizedPL = totalInvest - (totalStockCost + totalFundCost)

        val cal = Calendar.getInstance()
        val curMonth = cal.get(Calendar.MONTH)
        val curYear = cal.get(Calendar.YEAR)

        val curMonthTx = txs.filter {
            cal.timeInMillis = it.dateMillis
            cal.get(Calendar.MONTH) == curMonth && cal.get(Calendar.YEAR) == curYear
        }

        val monthlyIncome = curMonthTx.filter { it.type == com.example.data.model.TransactionType.INCOME }.sumOf { it.amount }
        val monthlyExpense = curMonthTx.filter { it.type == com.example.data.model.TransactionType.EXPENSE }.sumOf { it.amount }
        val monthlySurplus = monthlyIncome - monthlyExpense
        val savingsRate = FinanceCalculator.calculateSavingsRate(monthlyIncome, monthlyExpense)

        DashboardSummary(
            netWorth = netWorth,
            liquidMoney = liquid,
            totalLiabilities = liabilities,
            stockMarketValue = stockVal,
            mutualFundMarketValue = fundVal,
            totalInvestmentValue = totalInvest,
            totalInvestmentUnrealizedPL = unrealizedPL,
            monthlyIncome = monthlyIncome,
            monthlyExpense = monthlyExpense,
            monthlySurplus = monthlySurplus,
            savingsRate = savingsRate
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    val netWorthBreakdown: StateFlow<FinanceCalculator.NetWorthBreakdown> = combine(
        accounts, allStocks, allFunds
    ) { accs, stks, fnds ->
        FinanceCalculator.calculateNetWorthBreakdown(accs, stks, fnds)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        FinanceCalculator.calculateNetWorthBreakdown(emptyList(), emptyList(), emptyList())
    )

    val billSummary: StateFlow<BillSummary> = bills.map { list ->
        BillTrackerEngine.summarize(list)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BillSummary())

    val healthReport: StateFlow<FinancialHealthReport> = combine(
        combine(accounts, transactions, budgets) { accs, txs, bdgs -> Triple(accs, txs, bdgs) },
        combine(bills, billPayments, language) { bls, pmts, lang -> Triple(bls, pmts, lang) }
    ) { (accs, txs, bdgs), (bls, pmts, lang) ->
        FinancialHealthEngine.evaluate(
            accounts = accs,
            transactions = txs,
            budgets = bdgs,
            bills = bls,
            billPayments = pmts,
            isIndonesian = (lang == AppLanguage.ID)
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        FinancialHealthReport(
            overallScore = null,
            grade = HealthGrade.INSUFFICIENT_DATA,
            indicators = emptyList(),
            activeWeightTotal = 0,
            actionRecommendations = emptyList(),
            disclaimer = ""
        )
    )

    val weeklyRecap: StateFlow<WeeklyRecapSummary> = combine(
        transactions, categories, _weeklyRecapOffset, language
    ) { txs, cats, offset, lang ->
        WeeklyRecapEngine.calculate(
            transactions = txs,
            categories = cats,
            weekOffset = offset,
            isIndonesian = (lang == AppLanguage.ID)
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        WeeklyRecapEngine.calculate(emptyList(), emptyList(), 0, isIndonesian = true)
    )

    val goalProjections: StateFlow<List<GoalProjection>> = combine(
        savingsGoals, goalContributions
    ) { goals, contribs ->
        goals.map { SavingsGoalEngine.project(it, contribs) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalVirtualGoalReserve: StateFlow<Long> = savingsGoals.map { list ->
        SavingsGoalEngine.calculateTotalVirtualSaved(list)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val insights: StateFlow<List<InsightCard>> = combine(
        transactions, categories, budgets, stocks, language
    ) { txs, cats, bdgs, stks, lang ->
        FinancialInsightsEngine.generateInsights(txs, cats, bdgs, stks, isIndonesian = (lang == AppLanguage.ID))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val advancedInvestmentIntelligence: StateFlow<AdvancedInvestmentIntelligence> = combine(
        allStocks, allFunds, ledger, snapshots
    ) { stks, fnds, ldg, snaps ->
        PortfolioAnalyticsEngine.analyzeAdvancedPortfolio(stks, fnds, ldg, snaps)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdvancedInvestmentIntelligence())

    val cashFlowProjection: StateFlow<CashFlowProjectionResult> = combine(
        combine(_cashFlowHorizon, accounts, transactions) { h, a, t -> Triple(h, a, t) },
        combine(bills, billPayments, savingsGoals) { b, bp, g -> Triple(b, bp, g) },
        combine(cashFlowSafetyBuffer, language) { buf, lang -> buf to lang }
    ) { (horizon, accs, txs), (bls, pmts, goals), (buffer, lang) ->
        CashFlowSimulatorEngine.project(
            horizon = horizon,
            accounts = accs,
            transactions = txs,
            bills = bls,
            billPayments = pmts,
            goals = goals,
            safetyBufferAmount = buffer,
            isIndonesian = (lang == AppLanguage.ID)
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        CashFlowSimulatorEngine.project(
            horizon = CashFlowHorizon.DAYS_30,
            accounts = emptyList(),
            transactions = emptyList(),
            bills = emptyList(),
            billPayments = emptyList(),
            goals = emptyList(),
            isIndonesian = true
        )
    )

    val wealthContextSnapshot: StateFlow<WealthContextSnapshot> = combine(
        combine(accounts, transactions, categories, budgets) { a, t, c, b -> listOf(a, t, c, b) },
        combine(bills, billPayments, savingsGoals) { bl, bp, g -> Triple(bl, bp, g) },
        combine(allStocks, allFunds, ledger, snapshots) { s, f, l, sn -> listOf(s, f, l, sn) },
        combine(cashFlowSafetyBuffer, language) { buf, lang -> buf to lang }
    ) { part1, part2, part3, part4 ->
        @Suppress("UNCHECKED_CAST")
        VeloraIntelligenceEngine.buildWealthContext(
            accounts = part1[0] as List<AccountEntity>,
            transactions = part1[1] as List<TransactionEntity>,
            categories = part1[2] as List<CategoryEntity>,
            budgets = part1[3] as List<BudgetEntity>,
            bills = part2.first,
            billPayments = part2.second,
            goals = part2.third,
            stocks = part3[0] as List<StockHoldingEntity>,
            funds = part3[1] as List<MutualFundHoldingEntity>,
            ledger = part3[2] as List<InvestmentTransactionEntity>,
            snapshots = part3[3] as List<MarketPriceSnapshotEntity>,
            safetyBufferAmount = part4.first,
            isIndonesian = (part4.second == AppLanguage.ID)
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        VeloraIntelligenceEngine.buildWealthContext(
            emptyList(), emptyList(), emptyList(), emptyList(),
            emptyList(), emptyList(), emptyList(), emptyList(),
            emptyList(), emptyList(), emptyList()
        )
    )

    val intelligenceInsights: StateFlow<List<IntelligenceInsightItem>> = combine(
        wealthContextSnapshot, language
    ) { ctx, lang ->
        VeloraIntelligenceEngine.generatePersonalizedInsights(ctx, isIndonesian = (lang == AppLanguage.ID))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun unlockApp(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val verified = SecurityManager.verifyPin(getApplication(), pin)
            if (verified) {
                _isAppLocked.value = false
                v2.logSecurityEvent(com.example.data.model.SecurityEventType.PIN_UNLOCK_SUCCESS, "Unlocked with PIN", true)
            } else {
                v2.logSecurityEvent(com.example.data.model.SecurityEventType.PIN_UNLOCK_FAIL, "Incorrect PIN attempt", false)
            }
            onResult(verified)
        }
    }

    fun unlockWithBiometrics() {
        _isAppLocked.value = false
        v2.logSecurityEvent(com.example.data.model.SecurityEventType.BIOMETRIC_UNLOCK_SUCCESS, "Unlocked with biometrics", true)
    }

    fun lockApp() {
        if (_isPinConfigured.value) {
            _isAppLocked.value = true
        }
    }

    fun onAppBackgrounded() {
        viewModelScope.launch {
            SecurityManager.markBackgroundedAt(getApplication(), System.currentTimeMillis())
        }
    }

    fun onAppForegrounded() {
        viewModelScope.launch {
            if (SecurityManager.shouldAutoLockOnForeground(getApplication())) {
                _isAppLocked.value = true
                v2.logSecurityEvent(com.example.data.model.SecurityEventType.AUTO_LOCK_TRIGGERED, "App auto-locked after background timeout", true)
            }
        }
    }

    fun setupPin(pin: String) {
        viewModelScope.launch {
            SecurityManager.setPin(getApplication(), pin)
            _isPinConfigured.value = true
            _isAppLocked.value = false
            preferences.setOnboardingCompleted(true)
            v2.logSecurityEvent(com.example.data.model.SecurityEventType.PIN_SETUP, "Security PIN configured", true)
            showToast(if (isId()) "PIN berhasil diatur" else "PIN configured successfully")
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            SecurityManager.disablePin(getApplication())
            _isPinConfigured.value = false
            _isAppLocked.value = false
            v2.logSecurityEvent(com.example.data.model.SecurityEventType.PIN_DISABLED, "Security PIN disabled", true)
            showToast(if (isId()) "PIN dinonaktifkan" else "PIN disabled")
        }
    }

    fun skipOnboardingPin() {
        viewModelScope.launch {
            preferences.setOnboardingCompleted(true)
            _isAppLocked.value = false
        }
    }

    fun toggleHideBalance() {
        viewModelScope.launch {
            val next = !hideBalance.value
            preferences.toggleHideBalance(next)
            v2.logSecurityEvent(com.example.data.model.SecurityEventType.PRIVACY_TOGGLED, if (next) "Privacy mask ON" else "Privacy mask OFF", true)
            com.example.widget.VeloraNetWorthWidgetProvider.refreshAllWidgets(getApplication())
        }
    }

    fun setTheme(newTheme: AppTheme) {
        _theme.value = newTheme
        ThemeStartupMirror.saveTheme(getApplication(), newTheme)
        ThemeStartupMirror.applyFrameworkNightMode(getApplication(), newTheme)
        viewModelScope.launch { preferences.setTheme(newTheme) }
    }

    fun setLanguage(newLanguage: AppLanguage) {
        viewModelScope.launch { preferences.setLanguage(newLanguage) }
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    // CRUD Actions
    fun addIncome(title: String, amount: Long, dateMillis: Long, destinationAccountId: Long, categoryId: Long?, notes: String?) {
        viewModelScope.launch {
            repository.recordIncome(title, amount, dateMillis, destinationAccountId, categoryId, notes)
            showToast(if (isId()) "Pemasukan berhasil dicatat" else "Income recorded")
        }
    }

    fun addExpense(title: String, amount: Long, dateMillis: Long, sourceAccountId: Long, categoryId: Long?, notes: String?) {
        viewModelScope.launch {
            repository.recordExpense(title, amount, dateMillis, sourceAccountId, categoryId, notes)
            showToast(if (isId()) "Pengeluaran berhasil dicatat" else "Expense recorded")
        }
    }

    fun addTransfer(title: String, amount: Long, dateMillis: Long, fromAccountId: Long, toAccountId: Long, notes: String?) {
        viewModelScope.launch {
            try {
                repository.recordInternalTransfer(title, amount, dateMillis, fromAccountId, toAccountId, notes, isIndonesian = isId())
                showToast(if (isId()) "Transfer internal berhasil" else "Internal transfer completed")
            } catch (e: Exception) {
                showToast(e.message ?: if (isId()) "Transfer gagal" else "Transfer failed")
            }
        }
    }

    fun payDebt(title: String, amount: Long, dateMillis: Long, liquidAccountId: Long, liabilityAccountId: Long, notes: String?) {
        viewModelScope.launch {
            try {
                repository.recordDebtPayment(title, amount, dateMillis, liquidAccountId, liabilityAccountId, notes, isIndonesian = isId())
                showToast(if (isId()) "Pembayaran hutang berhasil" else "Debt payment recorded")
            } catch (e: Exception) {
                showToast(e.message ?: if (isId()) "Pembayaran gagal" else "Payment failed")
            }
        }
    }

    fun buyStock(
        ticker: String,
        companyName: String,
        lots: Int,
        pricePerShare: Long,
        fee: Long,
        dateMillis: Long,
        sourceAccountId: Long,
        notes: String?,
        exchange: String = "IDX",
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.recordStockBuy(
                    ticker = ticker,
                    companyName = companyName,
                    lotsToBuy = lots,
                    pricePerShare = pricePerShare,
                    fee = fee,
                    dateMillis = dateMillis,
                    sourceAccountId = sourceAccountId,
                    notes = notes,
                    isIndonesian = isId(),
                    exchange = exchange
                )
                showToast(if (isId()) "Pembelian saham berhasil dicatat" else "Stock purchase recorded")
                onResult(true, null)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "buyStock failed for $ticker", e)
                val errMsg = e.message ?: if (isId()) "Pembelian saham gagal" else "Failed to record stock purchase"
                showToast(errMsg)
                onResult(false, errMsg)
            }
        }
    }

    fun sellStock(
        stockId: Long,
        lots: Int,
        pricePerShare: Long,
        fee: Long,
        dateMillis: Long,
        destinationAccountId: Long,
        notes: String?,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.recordStockSell(stockId, lots, pricePerShare, fee, dateMillis, destinationAccountId, notes, isIndonesian = isId())
                showToast(if (isId()) "Penjualan saham berhasil dicatat" else "Stock sale recorded")
                onResult(true, null)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "sellStock failed for stockId=$stockId", e)
                val errMsg = e.message ?: if (isId()) "Penjualan saham gagal" else "Failed to record stock sale"
                showToast(errMsg)
                onResult(false, errMsg)
            }
        }
    }

    fun buyMutualFund(
        fundName: String,
        manager: String,
        type: MutualFundType,
        units: Double,
        nav: Double,
        fee: Long,
        dateMillis: Long,
        sourceAccountId: Long,
        notes: String?,
        productCode: String? = null,
        isinCode: String? = null,
        externalProviderId: String? = null,
        currency: String = "IDR",
        ojkName: String? = null,
        valuationDateMillis: Long? = null,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                val fundId = repository.recordMutualFundBuy(
                    fundName = fundName,
                    fundManager = manager,
                    fundType = type,
                    unitsToBuy = units,
                    navPerUnit = nav,
                    fee = fee,
                    dateMillis = dateMillis,
                    sourceAccountId = sourceAccountId,
                    notes = notes,
                    isIndonesian = isId(),
                    productCode = productCode,
                    isinCode = isinCode,
                    externalProviderId = externalProviderId,
                    currency = currency,
                    ojkName = ojkName,
                    valuationDateMillis = valuationDateMillis
                )
                showToast(if (isId()) "Pembelian reksa dana berhasil dicatat" else "Mutual fund purchase recorded")
                onResult(true, null)
                val hasSyncIdentifiers = !productCode.isNullOrBlank() ||
                    !isinCode.isNullOrBlank() ||
                    !externalProviderId.isNullOrBlank()
                if (fundId > 0L && hasSyncIdentifiers) {
                    syncSingleMutualFund(fundId, showToastOnResult = false)
                }
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "buyMutualFund failed for $fundName", e)
                val errMsg = e.message ?: if (isId()) "Pembelian reksa dana gagal" else "Failed to record mutual fund purchase"
                showToast(errMsg)
                onResult(false, errMsg)
            }
        }
    }

    fun sellMutualFund(
        fundId: Long,
        units: Double,
        sellingNav: Double,
        fee: Long,
        dateMillis: Long,
        destinationAccountId: Long,
        notes: String?,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.recordMutualFundSell(fundId, units, sellingNav, fee, dateMillis, destinationAccountId, notes, isIndonesian = isId())
                showToast(if (isId()) "Penjualan reksa dana berhasil dicatat" else "Mutual fund sale recorded")
                onResult(true, null)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "sellMutualFund failed for fundId=$fundId", e)
                val errMsg = e.message ?: if (isId()) "Penjualan reksa dana gagal" else "Failed to record mutual fund sale"
                showToast(errMsg)
                onResult(false, errMsg)
            }
        }
    }

    fun recordStockDividend(
        stockId: Long,
        dividendPerShare: Double,
        eligibleShares: Long,
        totalDividendOverride: Long?,
        dateMillis: Long,
        destinationAccountId: Long,
        notes: String?,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.recordStockDividend(
                    stockId = stockId,
                    dividendPerShare = dividendPerShare,
                    eligibleShares = eligibleShares,
                    totalDividendOverride = totalDividendOverride,
                    dateMillis = dateMillis,
                    destinationAccountId = destinationAccountId,
                    notes = notes,
                    isIndonesian = isId()
                )
                showToast(if (isId()) "Dividen kas saham berhasil dicatat" else "Stock cash dividend recorded")
                onResult(true, null)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "recordStockDividend failed for stockId=$stockId", e)
                val errMsg = e.message ?: if (isId()) "Gagal mencatat dividen saham" else "Failed to record stock dividend"
                showToast(errMsg)
                onResult(false, errMsg)
            }
        }
    }

    fun recordMutualFundDistribution(
        fundId: Long,
        distributionAmount: Double,
        navAtDistribution: Double,
        dateMillis: Long,
        notes: String?,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.recordMutualFundDistribution(
                    fundId = fundId,
                    distributionAmount = distributionAmount,
                    navAtDistribution = navAtDistribution,
                    dateMillis = dateMillis,
                    notes = notes,
                    isIndonesian = isId()
                )
                showToast(if (isId()) "Dividen reksa dana berhasil direinvestasikan" else "Mutual fund dividend reinvested")
                onResult(true, null)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "recordMutualFundDistribution failed for fundId=$fundId", e)
                val errMsg = e.message ?: if (isId()) "Gagal mencatat distribusi dividen" else "Failed to record dividend distribution"
                showToast(errMsg)
                onResult(false, errMsg)
            }
        }
    }

    fun editInvestmentTransaction(
        edited: InvestmentTransactionEntity,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.editInvestmentTransaction(edited, isIndonesian = isId())
                showToast(if (isId()) "Riwayat transaksi investasi diperbarui" else "Investment ledger entry updated")
                onResult(true, null)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "editInvestmentTransaction failed id=${edited.id}", e)
                val errMsg = e.message ?: if (isId()) "Gagal memperbarui transaksi investasi" else "Failed to update investment transaction"
                showToast(errMsg)
                onResult(false, errMsg)
            }
        }
    }

    fun deleteInvestmentTransaction(
        ledgerId: Long,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.deleteInvestmentTransaction(ledgerId)
                showToast(if (isId()) "Transaksi investasi berhasil dihapus" else "Investment transaction deleted")
                onResult(true, null)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "deleteInvestmentTransaction failed id=$ledgerId", e)
                val errMsg = e.message ?: if (isId()) "Gagal menghapus transaksi investasi" else "Failed to delete investment transaction"
                showToast(errMsg)
                onResult(false, errMsg)
            }
        }
    }

    fun submitPendingMutualFundSwitch(
        sourceFundId: Long,
        destFundName: String,
        destFundManager: String,
        destFundType: MutualFundType,
        unitsToSwitch: Double,
        estimatedSourceNav: Double,
        estimatedDestNav: Double,
        estimatedFee: Long = 0L,
        sourceValuationDateMillis: Long = System.currentTimeMillis(),
        destValuationDateMillis: Long = System.currentTimeMillis(),
        notes: String? = null,
        destDirectoryEntry: MutualFundDirectoryEntry? = null,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                val uuid = repository.submitPendingMutualFundSwitch(
                    sourceFundId = sourceFundId,
                    destFundName = destFundName,
                    destFundManager = destFundManager,
                    destFundType = destFundType,
                    unitsToSwitch = unitsToSwitch,
                    estimatedSourceNav = estimatedSourceNav,
                    estimatedDestNav = estimatedDestNav,
                    estimatedFee = estimatedFee,
                    sourceValuationDateMillis = sourceValuationDateMillis,
                    destValuationDateMillis = destValuationDateMillis,
                    notes = notes,
                    destDirectoryEntry = destDirectoryEntry,
                    isIndonesian = isId()
                )
                showToast(
                    if (isId()) "Pengajuan switching disimpan (PENDING)"
                    else "Mutual fund switch submitted (PENDING)"
                )
                onResult(true, uuid)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "submitPendingMutualFundSwitch failed", e)
                val msg = e.message ?: if (isId()) "Gagal mengajukan switching" else "Failed to submit mutual fund switch"
                showToast(msg)
                onResult(false, msg)
            }
        }
    }

    fun confirmPendingMutualFundSwitch(
        switchGroupUuid: String,
        confirmedSourceNav: Double,
        confirmedFee: Long,
        confirmedDestNav: Double,
        confirmedDestUnitsOverride: Double? = null,
        settlementTimestampMillis: Long = System.currentTimeMillis(),
        sourceValuationDateMillis: Long = settlementTimestampMillis,
        destValuationDateMillis: Long = settlementTimestampMillis,
        notes: String? = null,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.confirmPendingMutualFundSwitch(
                    switchGroupUuid = switchGroupUuid,
                    confirmedSourceNav = confirmedSourceNav,
                    confirmedFee = confirmedFee,
                    confirmedDestNav = confirmedDestNav,
                    confirmedDestUnitsOverride = confirmedDestUnitsOverride,
                    settlementTimestampMillis = settlementTimestampMillis,
                    sourceValuationDateMillis = sourceValuationDateMillis,
                    destValuationDateMillis = destValuationDateMillis,
                    notes = notes,
                    isIndonesian = isId()
                )
                showToast(
                    if (isId()) "Switching berhasil dikonfirmasi (SETTLED)"
                    else "Mutual fund switch settled successfully"
                )
                onResult(true, null)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "confirmPendingMutualFundSwitch failed", e)
                val msg = e.message ?: if (isId()) "Gagal mengonfirmasi penyelesaian switching" else "Failed to confirm switch settlement"
                showToast(msg)
                onResult(false, msg)
            }
        }
    }

    fun cancelPendingMutualFundSwitch(
        switchGroupUuid: String,
        reasonNote: String? = null,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.cancelPendingMutualFundSwitch(
                    switchGroupUuid = switchGroupUuid,
                    reasonNote = reasonNote,
                    isIndonesian = isId()
                )
                showToast(
                    if (isId()) "Switching tertunda dibatalkan (riwayat audit dipertahankan)"
                    else "Pending switch cancelled (audit history retained)"
                )
                onResult(true, null)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "cancelPendingMutualFundSwitch failed", e)
                val msg = e.message ?: if (isId()) "Gagal membatalkan switching" else "Failed to cancel pending switch"
                showToast(msg)
                onResult(false, msg)
            }
        }
    }

    fun checkSwitchReversalEligibility(
        switchGroupUuid: String,
        onResult: (SwitchReversalEligibility) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = repository.checkSwitchReversalEligibility(switchGroupUuid)
                onResult(res)
            } catch (e: Exception) {
                onResult(
                    SwitchReversalEligibility.Blocked(
                        reason = com.example.domain.SwitchReversalBlockReason.SWITCH_NOT_FOUND,
                        messageId = e.message ?: "Gagal memeriksa ketergantungan pembalikan.",
                        messageEn = e.message ?: "Failed to check reversal dependencies."
                    )
                )
            }
        }
    }

    fun reverseSettledMutualFundSwitch(
        switchGroupUuid: String,
        reasonNote: String? = null,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.reverseSettledMutualFundSwitch(
                    switchGroupUuid = switchGroupUuid,
                    reasonNote = reasonNote,
                    isIndonesian = isId()
                )
                showToast(
                    if (isId()) "Switching berhasil dibalikkan secara berpasangan"
                    else "Settled switch reversed cleanly"
                )
                onResult(true, null)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "reverseSettledMutualFundSwitch failed", e)
                val msg = e.message ?: if (isId()) "Gagal membalikkan switching" else "Failed to reverse settled switch"
                showToast(msg)
                onResult(false, msg)
            }
        }
    }

    fun updateStockMarketPrice(stockId: Long, newPrice: Long) {
        viewModelScope.launch {
            try {
                repository.updateStockMarketPrice(stockId, newPrice, isIndonesian = isId())
                showToast(if (isId()) "Harga pasar saham diperbarui" else "Stock market price updated")
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "updateStockMarketPrice failed", e)
                showToast(e.message ?: if (isId()) "Gagal memperbarui harga saham" else "Failed to update stock price")
            }
        }
    }

    fun updateFundMarketNav(fundId: Long, newNav: Double) {
        viewModelScope.launch {
            try {
                repository.updateFundMarketNav(fundId, newNav, isIndonesian = isId())
                showToast(if (isId()) "NAB reksa dana diperbarui" else "Mutual fund NAV updated")
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "updateFundMarketNav failed", e)
                showToast(e.message ?: if (isId()) "Gagal memperbarui NAB reksa dana" else "Failed to update mutual fund NAV")
            }
        }
    }

    fun uploadStockLogo(
        stockId: Long,
        uri: Uri,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.setStockLogoFromUri(stockId, uri)
                showToast(if (isId()) "Logo aset investasi berhasil disimpan" else "Investment asset logo saved")
                onResult(true, null)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "uploadStockLogo failed for stockId=$stockId", e)
                val msg = if (isId()) "File gambar tidak valid atau gagal disimpan." else "Invalid image file or failed to save."
                showToast(msg)
                onResult(false, msg)
            }
        }
    }

    fun removeStockLogo(
        stockId: Long,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.removeStockLogo(stockId)
                showToast(if (isId()) "Logo aset investasi dihapus" else "Investment asset logo removed")
                onResult(true, null)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "removeStockLogo failed for stockId=$stockId", e)
                val msg = if (isId()) "Gagal menghapus logo aset investasi." else "Failed to remove investment asset logo."
                showToast(msg)
                onResult(false, msg)
            }
        }
    }

    fun uploadMutualFundLogo(
        fundId: Long,
        uri: Uri,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.setMutualFundLogoFromUri(fundId, uri)
                showToast(if (isId()) "Logo aset investasi berhasil disimpan" else "Investment asset logo saved")
                onResult(true, null)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "uploadMutualFundLogo failed for fundId=$fundId", e)
                val msg = if (isId()) "File gambar tidak valid atau gagal disimpan." else "Invalid image file or failed to save."
                showToast(msg)
                onResult(false, msg)
            }
        }
    }

    fun removeMutualFundLogo(
        fundId: Long,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.removeMutualFundLogo(fundId)
                showToast(if (isId()) "Logo aset investasi dihapus" else "Investment asset logo removed")
                onResult(true, null)
            } catch (e: Exception) {
                Log.e("VeloraViewModel", "removeMutualFundLogo failed for fundId=$fundId", e)
                val msg = if (isId()) "Gagal menghapus logo aset investasi." else "Failed to remove investment asset logo."
                showToast(msg)
                onResult(false, msg)
            }
        }
    }

    fun setMarketSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setMarketSyncEnabled(enabled)
            if (enabled) {
                MarketSyncScheduler.enablePeriodicSync(getApplication())
                showToast(if (isId()) "Sinkronisasi harga pasar diaktifkan" else "Automatic market price sync enabled")
                if (MarketSyncService.isNetworkAvailable(getApplication())) {
                    syncQueue.enqueueFullSync(showToast = false)
                }
            } else {
                MarketSyncScheduler.disablePeriodicSync(getApplication())
                showToast(if (isId()) "Mode pembaruan manual diaktifkan" else "Manual price update mode enabled")
            }
        }
    }

    fun syncMarketPricesNow() {
        syncQueue.enqueueFullSync(showToast = true)
    }

    private suspend fun executeFullPortfolioSync(showToastOnResult: Boolean): com.example.data.remote.MarketSyncSummary {
        val isInd = isId()
        return try {
            val customUrl = preferences.customNavFeedUrlFlow.first()
            val summary = MarketSyncService.syncPortfolioPrices(
                context = getApplication(),
                repository = repository,
                isIndonesian = isInd,
                customFundFeedUrl = customUrl
            )
            preferences.updateMarketSyncStatus(
                timestampMillis = summary.timestampMillis,
                status = summary.status,
                message = summary.message
            )
            val fundMsg = if (summary.totalFundsCount > 0) {
                if (isInd) "${summary.updatedFundsCount}/${summary.totalFundsCount} NAB tersinkron"
                else "${summary.updatedFundsCount}/${summary.totalFundsCount} NAV(s) synced"
            } else summary.message
            preferences.updateFundSyncStatus(summary.timestampMillis, summary.status, fundMsg)
            if (showToastOnResult) {
                showToast(summary.message)
            }
            summary
        } catch (e: Exception) {
            Log.e("VeloraViewModel", "syncMarketPricesNow failed", e)
            val msg = e.message ?: if (isInd) "Gagal menyinkronkan harga pasar" else "Failed to sync market prices"
            val now = System.currentTimeMillis()
            preferences.updateMarketSyncStatus(now, "ERROR", msg)
            preferences.updateFundSyncStatus(now, "ERROR", msg)
            if (showToastOnResult) {
                showToast(msg)
            }
            com.example.data.remote.MarketSyncSummary(
                status = "ERROR",
                updatedStocksCount = 0,
                totalStocksCount = 0,
                message = msg,
                timestampMillis = now
            )
        } finally {
            _fundSyncDiagnostics.value = runCatching {
                MutualFundSyncDiagnosticsStore(getApplication()).loadAll()
            }.getOrDefault(_fundSyncDiagnostics.value)
        }
    }

    // =====================================================
    // v1.4.0 ACTIONS: FUND NAV MAPPING, CSV, SIMULATORS & AI
    // =====================================================

    fun setAiAssistantEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAiAssistantEnabled(enabled)
            showToast(
                if (enabled) {
                    if (isId()) "Gemini AI pendamping diaktifkan" else "Gemini AI companion enabled"
                } else {
                    if (isId()) "Mode kecerdasan offline penuh aktif" else "Offline-only intelligence active"
                }
            )
        }
    }

    fun setCustomNavFeedUrl(url: String) {
        viewModelScope.launch {
            preferences.setCustomNavFeedUrl(url)
            showToast(if (isId()) "URL feed NAB kustom disimpan" else "Custom NAV feed URL saved")
        }
    }

    fun setCashFlowSafetyBuffer(bufferRupiah: Long) {
        viewModelScope.launch {
            preferences.setCashFlowSafetyBuffer(bufferRupiah)
            showToast(if (isId()) "Batas aman saldo diperbarui" else "Cash flow safety buffer updated")
        }
    }

    fun setCashFlowHorizon(horizon: CashFlowHorizon) {
        _cashFlowHorizon.value = horizon
    }

    fun updateMutualFundIdentifiers(
        fundId: Long,
        productCode: String?,
        isinCode: String?,
        externalProviderId: String?,
        ojkName: String? = null,
        currency: String? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                repository.updateMutualFundIdentifiers(
                    fundId = fundId,
                    productCode = productCode,
                    isinCode = isinCode,
                    externalProviderId = externalProviderId,
                    ojkName = ojkName,
                    currency = currency
                )
                showToast(if (isId()) "Identifikasi produk reksa dana disimpan" else "Mutual fund identifiers saved")
                onComplete(true)
                if (!productCode.isNullOrBlank() || !isinCode.isNullOrBlank() || !externalProviderId.isNullOrBlank()) {
                    syncSingleMutualFund(fundId, showToastOnResult = false)
                }
            } catch (e: Exception) {
                showToast(e.message ?: if (isId()) "Gagal menyimpan kode" else "Failed to save code")
                onComplete(false)
            }
        }
    }

    fun confirmMutualFundDirectoryMatch(
        fundId: Long,
        entry: MutualFundDirectoryEntry,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                repository.confirmMutualFundDirectoryMatch(fundId, entry, isIndonesian = isId())
                showToast(if (isId()) "Pemetaan reksa dana terverifikasi diterapkan" else "Verified mutual fund mapping applied")
                onComplete(true)
                syncSingleMutualFund(fundId, showToastOnResult = false)
            } catch (e: Exception) {
                showToast(e.message ?: if (isId()) "Gagal menerapkan pemetaan" else "Failed to apply mapping")
                onComplete(false)
            }
        }
    }

    fun fetchMutualFundDirectory(forceRefresh: Boolean = true) {
        if (_isFetchingFundDirectory.value) return
        viewModelScope.launch {
            _isFetchingFundDirectory.value = true
            try {
                val customUrl = preferences.customNavFeedUrlFlow.first()
                val loaded = MarketSyncService.loadOrRefreshFundDirectory(
                    context = getApplication(),
                    customFundFeedUrl = customUrl,
                    forceRefresh = forceRefresh
                )
                if (loaded.entries.isNotEmpty()) {
                    _fundDirectoryEntries.value = loaded.entries
                    _fundDirectoryUpdatedAtMillis.value = loaded.updatedAtMillis
                }
            } catch (e: Exception) {
                Log.w("VeloraViewModel", "fetchMutualFundDirectory failed", e)
            } finally {
                _isFetchingFundDirectory.value = false
            }
        }
    }

    fun fetchStockDirectory(forceRefresh: Boolean = true) {
        if (_isFetchingStockDirectory.value) return
        viewModelScope.launch {
            _isFetchingStockDirectory.value = true
            try {
                val loaded = MarketSyncService.loadOrRefreshStockDirectory(
                    context = getApplication(),
                    forceRefresh = forceRefresh
                )
                if (loaded.entries.isNotEmpty()) {
                    _stockDirectoryEntries.value = loaded.entries
                    _stockDirectoryUpdatedAtMillis.value = loaded.updatedAtMillis
                }
            } catch (e: Exception) {
                Log.w("VeloraViewModel", "fetchStockDirectory failed", e)
            } finally {
                _isFetchingStockDirectory.value = false
            }
        }
    }

    fun searchRemoteIdxStocks(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        viewModelScope.launch {
            try {
                val remote = IdxStockDirectory.searchRemoteYahooIdx(clean)
                if (remote.isNotEmpty()) {
                    val merged = IdxStockDirectory.deduplicate(_stockDirectoryEntries.value + remote)
                    _stockDirectoryEntries.value = merged
                    StockDirectoryCache(getApplication()).save(
                        entries = merged,
                        updatedAtMillis = _stockDirectoryUpdatedAtMillis.value.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                }
            } catch (e: Exception) {
                Log.w("VeloraViewModel", "searchRemoteIdxStocks failed for $clean", e)
            }
        }
    }

    fun lookupLiveStockPrice(ticker: String, onResult: (Long?) -> Unit) {
        val clean = ticker.uppercase().trim().removeSuffix(".JK")
        if (clean.length < 2) {
            onResult(null)
            return
        }
        viewModelScope.launch {
            val price = MarketSyncService.fetchYahooStockPrice(clean)?.takeIf { it > 0.0 }?.roundToLong()
            if (price != null && price > 0L) {
                val now = System.currentTimeMillis()
                val updatedList = _stockDirectoryEntries.value.map { item ->
                    if (item.normalizedTicker() == clean) {
                        item.copy(latestPrice = price, priceUpdatedAtMillis = now)
                    } else item
                }
                _stockDirectoryEntries.value = updatedList
                StockDirectoryCache(getApplication()).save(
                    entries = updatedList,
                    updatedAtMillis = _stockDirectoryUpdatedAtMillis.value.takeIf { it > 0L } ?: now
                )
            }
            onResult(price)
        }
    }

    fun syncSingleMutualFund(fundId: Long, showToastOnResult: Boolean = true) {
        syncQueue.enqueueSingleFund(fundId = fundId, showToast = showToastOnResult)
    }

    private suspend fun executeSingleMutualFundSync(
        fundId: Long,
        showToastOnResult: Boolean
    ): com.example.data.remote.MutualFundSyncOutcome {
        val isInd = isId()
        return try {
            val customUrl = preferences.customNavFeedUrlFlow.first()
            val outcome = MarketSyncService.syncSingleMutualFund(
                context = getApplication(),
                repository = repository,
                fundId = fundId,
                isIndonesian = isInd,
                customFundFeedUrl = customUrl
            )
            if (showToastOnResult) {
                showToast(outcome.message)
            }
            outcome
        } catch (e: Exception) {
            val msg = e.message ?: if (isInd) "Gagal menyinkronkan NAB reksa dana" else "Failed to sync mutual fund NAV"
            if (showToastOnResult) {
                showToast(msg)
            }
            com.example.data.remote.MutualFundSyncOutcome(
                status = com.example.data.model.MutualFundSyncStatus.PROVIDER_ERROR,
                message = msg
            )
        } finally {
            _fundSyncDiagnostics.value = runCatching {
                MutualFundSyncDiagnosticsStore(getApplication()).loadAll()
            }.getOrDefault(_fundSyncDiagnostics.value)
        }
    }

    fun importMutualFundNavCsv(csvText: String, onComplete: (String) -> Unit = {}) {
        viewModelScope.launch {
            val isInd = isId()
            try {
                val summary = MarketSyncService.importFundNavCsv(csvText, repository, isIndonesian = isInd)
                preferences.updateFundSyncStatus(summary.timestampMillis, summary.status, summary.message)
                showToast(summary.message)
                onComplete(summary.message)
            } catch (e: Exception) {
                val msg = e.message ?: if (isInd) "Gagal mengimpor CSV NAB" else "Failed to import NAV CSV"
                showToast(msg)
                onComplete(msg)
            }
        }
    }

    fun askVeloraIntelligence(question: String) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        val isInd = isId()
        val answer = VeloraIntelligenceEngine.answerQuestion(
            question = clean,
            accounts = accounts.value,
            transactions = transactions.value,
            categories = categories.value,
            budgets = budgets.value,
            bills = bills.value,
            billPayments = billPayments.value,
            goals = savingsGoals.value,
            stocks = allStocks.value,
            funds = allFunds.value,
            ledger = ledger.value,
            snapshots = snapshots.value,
            safetyBufferAmount = cashFlowSafetyBuffer.value,
            isIndonesian = isInd
        )
        _intelligenceAnswer.value = answer

        geminiJob?.cancel()
        if (aiAssistantEnabled.value) {
            val ctx = wealthContextSnapshot.value
            geminiJob = viewModelScope.launch {
                VeloraGeminiService.streamGroundedExplanation(
                    userQuestion = clean,
                    deterministicAnswer = answer.directAnswer,
                    snapshot = ctx,
                    isIndonesian = isInd
                ).collect { state ->
                    _geminiStreamState.value = state
                    if (state is VeloraGeminiService.GeminiStreamState.Success) {
                        _intelligenceAnswer.value = _intelligenceAnswer.value?.copy(usedGeminiEnhancement = true)
                    }
                }
            }
        } else {
            _geminiStreamState.value = null
        }
    }

    fun clearIntelligenceAnswer() {
        geminiJob?.cancel()
        _intelligenceAnswer.value = null
        _geminiStreamState.value = null
    }

    fun simulateWhatIf(name: String, params: WhatIfParameters): WhatIfSimulationResult {
        return WhatIfSimulatorEngine.simulate(
            scenarioName = name,
            params = params,
            accounts = accounts.value,
            transactions = transactions.value,
            bills = bills.value,
            billPayments = billPayments.value,
            goals = savingsGoals.value,
            stocks = allStocks.value,
            funds = allFunds.value,
            safetyBufferAmount = cashFlowSafetyBuffer.value,
            isIndonesian = isId()
        )
    }

    fun simulateSavedWhatIf(entity: WhatIfScenarioEntity): WhatIfSimulationResult {
        return WhatIfSimulatorEngine.simulateSavedEntity(
            entity = entity,
            accounts = accounts.value,
            transactions = transactions.value,
            bills = bills.value,
            billPayments = billPayments.value,
            goals = savingsGoals.value,
            stocks = allStocks.value,
            funds = allFunds.value,
            safetyBufferAmount = cashFlowSafetyBuffer.value,
            isIndonesian = isId()
        )
    }

    fun saveWhatIfScenario(
        name: String,
        params: WhatIfParameters,
        notes: String? = null,
        existingId: Long? = null,
        onComplete: (Long?) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val id = repository.saveWhatIfScenario(
                    name = name,
                    scenarioType = params.type,
                    parametersJson = params.toJsonString(),
                    notes = notes,
                    existingId = existingId
                )
                showToast(if (isId()) "Skenario What-If disimpan" else "What-If scenario saved")
                onComplete(id)
            } catch (e: Exception) {
                showToast(e.message ?: if (isId()) "Gagal menyimpan skenario" else "Failed to save scenario")
                onComplete(null)
            }
        }
    }

    fun renameWhatIfScenario(id: Long, newName: String) {
        viewModelScope.launch {
            repository.renameWhatIfScenario(id, newName)
            showToast(if (isId()) "Nama skenario diperbarui" else "Scenario renamed")
        }
    }

    fun deleteWhatIfScenario(id: Long) {
        viewModelScope.launch {
            repository.deleteWhatIfScenario(id)
            showToast(if (isId()) "Skenario dihapus" else "Scenario deleted")
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            showToast(if (isId()) "Transaksi berhasil dihapus" else "Transaction deleted")
        }
    }

    fun updateTransaction(tx: TransactionEntity, previousTx: TransactionEntity) {
        viewModelScope.launch {
            repository.updateTransaction(tx, previousTx)
            showToast(if (isId()) "Transaksi berhasil diperbarui" else "Transaction updated")
        }
    }

    fun createAccount(name: String, type: AccountType, initialBalance: Long, colorHex: String, accountNumber: String = "", currencyCode: String = "IDR") {
        viewModelScope.launch {
            repository.createAccount(name, type, initialBalance, colorHex, accountNumber, currencyCode)
            com.example.widget.VeloraNetWorthWidgetProvider.refreshAllWidgets(getApplication())
            showToast(if (isId()) "Akun baru berhasil ditambahkan" else "Account created successfully")
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            val template = if (isId()) "Akun Dihapus (%s)" else "Deleted Account (%s)"
            repository.deleteAccountSafely(account.id, preservedLabelTemplate = template)
            com.example.widget.VeloraNetWorthWidgetProvider.refreshAllWidgets(getApplication())
            showToast(if (isId()) "Akun berhasil dihapus / diarsipkan" else "Account deleted / archived")
        }
    }

    fun setBudget(categoryId: Long, monthYear: String, limitAmount: Long) {
        viewModelScope.launch {
            repository.setBudget(categoryId, monthYear, limitAmount)
            showToast(if (isId()) "Anggaran bulanan diperbarui" else "Monthly budget updated")
        }
    }

    fun createEncryptedBackup(passphrase: String, onComplete: (ByteArray?) -> Unit) {
        viewModelScope.launch {
            try {
                val plainJson = repository.exportBackupJson()
                val encryptedBytes = BackupCryptoEngine.encryptBackup(plainJson, passphrase)
                preferences.setLastBackupMillis(System.currentTimeMillis())
                v2.logSecurityEvent(com.example.data.model.SecurityEventType.BACKUP_EXPORT, "Encrypted v6 backup created")
                onComplete(encryptedBytes)
            } catch (e: Exception) {
                showToast(e.message ?: if (isId()) "Gagal membuat cadangan" else "Failed to create backup")
                onComplete(null)
            }
        }
    }

    fun restoreEncryptedBackup(encryptedBytes: ByteArray, passphrase: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val decryptedJson = BackupCryptoEngine.decryptBackup(encryptedBytes, passphrase)
                repository.restoreBackupJson(decryptedJson)
                showToast(if (isId()) "Data berhasil dipulihkan secara aman" else "Data restored securely")
                onComplete(true)
            } catch (e: Exception) {
                showToast(
                    e.message ?: if (isId()) {
                        "Pemulihan gagal: kata sandi salah atau file rusak"
                    } else {
                        "Restore failed: incorrect passphrase or corrupted file"
                    }
                )
                onComplete(false)
            }
        }
    }

    // =====================================================
    // v1.3.0 ACTIONS: SMART INPUT, RECAP, BILLS, GOALS
    // =====================================================

    fun setWeeklyRecapOffset(offset: Int) {
        _weeklyRecapOffset.value = offset.coerceIn(-52, 0)
    }

    fun setBillRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setBillRemindersEnabled(enabled)
            if (enabled) {
                runCatching { BillReminderScheduler.scheduleDailyReminder(getApplication()) }
                showToast(if (isId()) "Pengingat tagihan pagi diaktifkan" else "Daily morning bill reminders enabled")
            } else {
                runCatching { BillReminderScheduler.cancelReminder(getApplication()) }
                showToast(if (isId()) "Pengingat tagihan dimatikan" else "Bill reminders disabled")
            }
        }
    }

    fun parseSmartTransaction(
        input: String,
        referenceNowMillis: Long = System.currentTimeMillis()
    ): Pair<ParsedTransactionDraft, TransactionEntity?> {
        val draft = SmartTransactionParser.parse(
            rawInput = input,
            accounts = accounts.value,
            categories = categories.value,
            referenceNowMillis = referenceNowMillis,
            isIndonesian = isId()
        )
        val duplicate = SmartTransactionParser.findPotentialDuplicate(draft, transactions.value)
        return draft to duplicate
    }

    fun saveParsedTransaction(
        draft: ParsedTransactionDraft,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.saveParsedTransaction(draft, isIndonesian = isId())
                showToast(if (isId()) "Transaksi pintar berhasil disimpan" else "Smart transaction saved")
                onResult(true, null)
            } catch (e: Exception) {
                val msg = e.message ?: if (isId()) "Gagal menyimpan transaksi" else "Failed to save transaction"
                showToast(msg)
                onResult(false, msg)
            }
        }
    }

    fun createBill(
        name: String,
        category: BillCategory,
        amount: Long,
        dueDateMillis: Long,
        recurrence: BillRecurrence,
        customIntervalDays: Int = 30,
        linkedAccountId: Long? = null,
        reminderDaysBefore: Int = 3,
        notes: String? = null,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.createBill(
                    name = name,
                    category = category,
                    amount = amount,
                    dueDateMillis = dueDateMillis,
                    recurrence = recurrence,
                    customIntervalDays = customIntervalDays,
                    linkedAccountId = linkedAccountId,
                    reminderDaysBefore = reminderDaysBefore,
                    notes = notes,
                    isIndonesian = isId()
                )
                showToast(if (isId()) "Tagihan berhasil ditambahkan" else "Bill added")
                onResult(true, null)
            } catch (e: Exception) {
                val msg = e.message ?: if (isId()) "Gagal menambah tagihan" else "Failed to add bill"
                showToast(msg)
                onResult(false, msg)
            }
        }
    }

    fun updateBill(
        bill: BillEntity,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.updateBill(bill, isIndonesian = isId())
                showToast(if (isId()) "Tagihan diperbarui" else "Bill updated")
                onResult(true, null)
            } catch (e: Exception) {
                val msg = e.message ?: if (isId()) "Gagal memperbarui tagihan" else "Failed to update bill"
                showToast(msg)
                onResult(false, msg)
            }
        }
    }

    fun toggleBillPause(bill: BillEntity) {
        viewModelScope.launch {
            val next = if (bill.status == BillStatus.PAUSED) BillStatus.ACTIVE else BillStatus.PAUSED
            repository.setBillStatus(bill.id, next)
            showToast(
                if (next == BillStatus.PAUSED) {
                    if (isId()) "Tagihan dijeda" else "Bill paused"
                } else {
                    if (isId()) "Tagihan diaktifkan kembali" else "Bill resumed"
                }
            )
        }
    }

    fun markBillCompleted(bill: BillEntity) {
        viewModelScope.launch {
            repository.setBillStatus(bill.id, BillStatus.COMPLETED)
            showToast(if (isId()) "Tagihan ditandai selesai" else "Bill marked completed")
        }
    }

    fun deleteBill(billId: Long) {
        viewModelScope.launch {
            repository.deleteBill(billId)
            showToast(if (isId()) "Tagihan dihapus" else "Bill deleted")
        }
    }

    fun markBillPaid(
        billId: Long,
        paidAmount: Long,
        accountId: Long?,
        alsoRecordTransaction: Boolean,
        notes: String? = null,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.markBillPaid(
                    billId = billId,
                    paidAmount = paidAmount,
                    accountId = accountId,
                    alsoRecordTransaction = alsoRecordTransaction,
                    notes = notes,
                    isIndonesian = isId()
                )
                showToast(if (isId()) "Tagihan ditandai lunas" else "Bill marked paid")
                onResult(true, null)
            } catch (e: Exception) {
                val msg = e.message ?: if (isId()) "Gagal menandai tagihan lunas" else "Failed to mark bill paid"
                showToast(msg)
                onResult(false, msg)
            }
        }
    }

    fun createSavingsGoal(
        title: String,
        category: GoalCategory,
        targetAmount: Long,
        initialSavedAmount: Long = 0L,
        targetDateMillis: Long? = null,
        plannedContributionAmount: Long? = null,
        plannedCadence: ContributionCadence = ContributionCadence.MONTHLY,
        linkedAccountId: Long? = null,
        notes: String? = null,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.createSavingsGoal(
                    title = title,
                    category = category,
                    targetAmount = targetAmount,
                    initialSavedAmount = initialSavedAmount,
                    targetDateMillis = targetDateMillis,
                    plannedContributionAmount = plannedContributionAmount,
                    plannedCadence = plannedCadence,
                    linkedAccountId = linkedAccountId,
                    notes = notes,
                    isIndonesian = isId()
                )
                showToast(if (isId()) "Target tabungan dibuat" else "Savings goal created")
                onResult(true, null)
            } catch (e: Exception) {
                val msg = e.message ?: if (isId()) "Gagal membuat target" else "Failed to create savings goal"
                showToast(msg)
                onResult(false, msg)
            }
        }
    }

    fun updateSavingsGoal(
        goal: SavingsGoalEntity,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.updateSavingsGoal(goal, isIndonesian = isId())
                showToast(if (isId()) "Target tabungan diperbarui" else "Savings goal updated")
                onResult(true, null)
            } catch (e: Exception) {
                val msg = e.message ?: if (isId()) "Gagal memperbarui target" else "Failed to update goal"
                showToast(msg)
                onResult(false, msg)
            }
        }
    }

    fun toggleGoalPause(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            val next = if (goal.status == GoalStatus.PAUSED) GoalStatus.ACTIVE else GoalStatus.PAUSED
            repository.setGoalStatus(goal.id, next)
            showToast(
                if (next == GoalStatus.PAUSED) {
                    if (isId()) "Target dijeda" else "Goal paused"
                } else {
                    if (isId()) "Target dilanjutkan" else "Goal resumed"
                }
            )
        }
    }

    fun markGoalCompleted(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.setGoalStatus(goal.id, GoalStatus.COMPLETED)
            showToast(if (isId()) "Target ditandai tercapai!" else "Goal marked completed!")
        }
    }

    fun deleteSavingsGoal(goalId: Long) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goalId)
            showToast(if (isId()) "Target tabungan dihapus" else "Savings goal deleted")
        }
    }

    fun addGoalContribution(
        goalId: Long,
        amount: Long,
        createRealTransfer: Boolean,
        fromAccountId: Long? = null,
        toAccountId: Long? = null,
        notes: String? = null,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.addGoalContribution(
                    goalId = goalId,
                    amount = amount,
                    createRealTransfer = createRealTransfer,
                    fromAccountId = fromAccountId,
                    toAccountId = toAccountId,
                    notes = notes,
                    isIndonesian = isId()
                )
                showToast(if (isId()) "Setoran target berhasil dicatat" else "Goal contribution recorded")
                onResult(true, null)
            } catch (e: Exception) {
                val msg = e.message ?: if (isId()) "Gagal mencatat setoran" else "Failed to record contribution"
                showToast(msg)
                onResult(false, msg)
            }
        }
    }
}
