package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import com.example.data.model.AccountEntity
import com.example.data.model.AppLanguage
import com.example.data.model.BillCategory
import com.example.data.model.BillEntity
import com.example.data.model.BillRecurrence
import com.example.data.model.BudgetEntity
import com.example.data.model.BudgetPeriodType
import com.example.data.model.CategoryEntity
import com.example.data.model.CorporateActionEntity
import com.example.data.model.DebtInstallmentEntity
import com.example.data.model.DebtKind
import com.example.data.model.DebtPaymentEntity
import com.example.data.model.DebtProfileEntity
import com.example.data.model.FxRateEntity
import com.example.data.model.GoalMilestoneEntity
import com.example.data.model.InvestmentJournalEntryEntity
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.MarketPriceSnapshotEntity
import com.example.data.model.MerchantRuleEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.ReceiptRecordEntity
import com.example.data.model.RecurringExecutionEntity
import com.example.data.model.RecurringOccurrenceOverrideEntity
import com.example.data.model.RecurringScheduleType
import com.example.data.model.RuleExecutionLogEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.SecurityEventEntity
import com.example.data.model.SecurityEventType
import com.example.data.model.SplitBillEntity
import com.example.data.model.SplitParticipantEntity
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TagEntity
import com.example.data.model.TargetAllocationEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionRuleEntity
import com.example.data.model.TransactionSplitEntity
import com.example.data.model.TransactionTagCrossRef
import com.example.data.repository.DashboardWidgetDefaults
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.RecurringExecutionOutcome
import com.example.data.repository.VeloraRepository
import com.example.domain.BackupPreviewSummary
import com.example.domain.BudgetEngine2
import com.example.domain.BudgetEvaluation
import com.example.domain.ConsolidatedCurrencySummary
import com.example.domain.CsvBankImportEngine
import com.example.domain.CsvImportPreview
import com.example.domain.CsvImportRow
import com.example.domain.DebtAndPayoffEngine
import com.example.domain.DebtTrackerSummary
import com.example.domain.DividendCalendarSummary
import com.example.domain.EmergencyFundEngine
import com.example.domain.EmergencyFundStatus
import com.example.domain.FinancialCalendarEngine
import com.example.domain.FinancialCalendarMonth
import com.example.domain.FxCurrencyEngine
import com.example.domain.InvestmentIntelEngines2
import com.example.domain.InvestmentJournalSummary
import com.example.domain.MonthlyFinancialReportData
import com.example.domain.MonthlyReportEngine
import com.example.domain.PortfolioAllocationReport
import com.example.domain.ReceiptOcrDraft
import com.example.domain.ReceiptOcrParser
import com.example.domain.RuleDryRunMatch
import com.example.domain.SafeToSpendBreakdown
import com.example.domain.SafeToSpendEngine
import com.example.domain.SpendingInsightsEngine2
import com.example.domain.SpendingInsightsReport
import com.example.domain.SplitAllocationInput
import com.example.domain.TransactionRulesEngine
import com.example.security.BackupCryptoEngine
import com.example.security.SecurityManager
import com.example.widget.VeloraNetWorthWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VeloraV2Controller(
    private val app: Application,
    private val scope: CoroutineScope,
    private val repository: VeloraRepository,
    private val preferences: PreferencesRepository,
    private val language: StateFlow<AppLanguage>,
    private val accounts: StateFlow<List<AccountEntity>>,
    private val transactions: StateFlow<List<TransactionEntity>>,
    private val stocks: StateFlow<List<StockHoldingEntity>>,
    private val allStocks: StateFlow<List<StockHoldingEntity>>,
    private val funds: StateFlow<List<MutualFundHoldingEntity>>,
    private val allFunds: StateFlow<List<MutualFundHoldingEntity>>,
    private val ledger: StateFlow<List<InvestmentTransactionEntity>>,
    private val snapshots: StateFlow<List<MarketPriceSnapshotEntity>>,
    private val categories: StateFlow<List<CategoryEntity>>,
    private val budgets: StateFlow<List<BudgetEntity>>,
    private val bills: StateFlow<List<BillEntity>>,
    private val savingsGoals: StateFlow<List<SavingsGoalEntity>>,
    private val showToast: (String) -> Unit
) {
    private val v2Repo = repository.v2
    private fun isId(): Boolean = language.value == AppLanguage.ID

    val recurringExecutions: StateFlow<List<RecurringExecutionEntity>> =
        v2Repo.allRecurringExecutions.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recurringOverrides: StateFlow<List<RecurringOccurrenceOverrideEntity>> =
        v2Repo.allRecurringOverrides.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val transactionRules: StateFlow<List<TransactionRuleEntity>> =
        v2Repo.allTransactionRules.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val ruleExecutionLogs: StateFlow<List<RuleExecutionLogEntity>> =
        v2Repo.allRuleExecutionLogs.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val transactionSplits: StateFlow<List<TransactionSplitEntity>> =
        v2Repo.allTransactionSplits.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val tags: StateFlow<List<TagEntity>> =
        v2Repo.allTags.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val transactionTags: StateFlow<List<TransactionTagCrossRef>> =
        v2Repo.allTransactionTagCrossRefs.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val merchantRules: StateFlow<List<MerchantRuleEntity>> =
        v2Repo.allMerchantRules.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val receiptRecords: StateFlow<List<ReceiptRecordEntity>> =
        v2Repo.allReceipts.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val splitBills: StateFlow<List<SplitBillEntity>> =
        v2Repo.allSplitBills.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val splitParticipants: StateFlow<List<SplitParticipantEntity>> =
        v2Repo.allSplitParticipants.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val debtProfiles: StateFlow<List<DebtProfileEntity>> =
        v2Repo.allDebtProfiles.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val debtInstallments: StateFlow<List<DebtInstallmentEntity>> =
        v2Repo.allDebtInstallments.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val debtPayments: StateFlow<List<DebtPaymentEntity>> =
        v2Repo.allDebtPayments.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val goalMilestones: StateFlow<List<GoalMilestoneEntity>> =
        v2Repo.allGoalMilestones.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val targetAllocations: StateFlow<List<TargetAllocationEntity>> =
        v2Repo.allTargetAllocations.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val corporateActions: StateFlow<List<CorporateActionEntity>> =
        v2Repo.allCorporateActions.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val journalEntries: StateFlow<List<InvestmentJournalEntryEntity>> =
        v2Repo.allJournalEntries.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val fxRates: StateFlow<List<FxRateEntity>> =
        v2Repo.allFxRates.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val securityEvents: StateFlow<List<SecurityEventEntity>> =
        v2Repo.allSecurityEvents.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val baseDisplayCurrency: StateFlow<String> =
        preferences.baseDisplayCurrencyFlow.stateIn(scope, SharingStarted.WhileSubscribed(5000), "IDR")
    val lockTimeoutMinutes: StateFlow<Int> =
        SecurityManager.lockTimeoutMinutesFlow(app).stateIn(scope, SharingStarted.WhileSubscribed(5000), 1)
    val isBiometricEnabled: StateFlow<Boolean> =
        SecurityManager.isBiometricEnabledFlow(app).stateIn(scope, SharingStarted.WhileSubscribed(5000), false)
    val emergencyFundMonths: StateFlow<Int> =
        preferences.emergencyFundMonthsFlow.stateIn(scope, SharingStarted.WhileSubscribed(5000), 6)
    val budgetAlertsEnabled: StateFlow<Boolean> =
        preferences.budgetAlertsEnabledFlow.stateIn(scope, SharingStarted.WhileSubscribed(5000), true)
    val autoPostRecurringEnabled: StateFlow<Boolean> =
        preferences.autoPostRecurringEnabledFlow.stateIn(scope, SharingStarted.WhileSubscribed(5000), true)

    val dashboardWidgetOrder: StateFlow<List<Pair<String, Boolean>>> = preferences.dashboardWidgetsConfigFlow
        .map { raw -> parseDashboardConfig(raw) }
        .stateIn(
            scope,
            SharingStarted.WhileSubscribed(5000),
            DashboardWidgetDefaults.DEFAULT_ORDER.map { it to true }
        )

    private val _selectedReportMonthKey = MutableStateFlow(BudgetEngine2.currentMonthKey())
    val selectedReportMonthKey: StateFlow<String> = _selectedReportMonthKey.asStateFlow()

    private val _selectedBrokerTag = MutableStateFlow<String?>(null)
    val selectedBrokerTag: StateFlow<String?> = _selectedBrokerTag.asStateFlow()

    private val _pendingOcrDraft = MutableStateFlow<ReceiptOcrDraft?>(null)
    val pendingOcrDraft: StateFlow<ReceiptOcrDraft?> = _pendingOcrDraft.asStateFlow()

    private val _isScanningOcr = MutableStateFlow(false)
    val isScanningOcr: StateFlow<Boolean> = _isScanningOcr.asStateFlow()

    val availableBrokerTags: StateFlow<List<String>> = combine(allStocks, allFunds) { s, f ->
        (s.mapNotNull { it.brokerTag?.trim()?.ifBlank { null } } +
            f.mapNotNull { it.brokerTag?.trim()?.ifBlank { null } })
            .distinct()
            .sorted()
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgetEvaluations: StateFlow<List<BudgetEvaluation>> = combine(
        budgets, transactions, transactionSplits, categories, accounts
    ) { b, t, s, c, a ->
        BudgetEngine2.evaluateBudgets(b, t, s, c, a)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val safeToSpend: StateFlow<SafeToSpendBreakdown> = combine(
        accounts, savingsGoals, bills, budgetEvaluations, debtInstallments
    ) { a, g, b, evals, insts ->
        val upcomingInst = insts.filter { it.installmentStatus != com.example.data.model.InstallmentStatus.PAID }
            .take(4).sumOf { it.totalDue }
        SafeToSpendEngine.calculate(a, g, b, evals, upcomingInstallmentsTotal = upcomingInst)
    }.stateIn(
        scope,
        SharingStarted.WhileSubscribed(5000),
        SafeToSpendEngine.calculate(emptyList(), emptyList(), emptyList(), emptyList())
    )

    val emergencyFundStatus: StateFlow<EmergencyFundStatus> = combine(
        combine(emergencyFundMonths, accounts, transactions) { m, a, t -> Triple(m, a, t) },
        combine(transactionSplits, categories, bills) { s, c, b -> Triple(s, c, b) },
        savingsGoals
    ) { (m, a, t), (s, c, b), g ->
        EmergencyFundEngine.evaluate(m, a, t, s, c, b, g)
    }.stateIn(
        scope,
        SharingStarted.WhileSubscribed(5000),
        EmergencyFundEngine.evaluate(6, emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
    )

    val debtSummary: StateFlow<DebtTrackerSummary> = combine(
        debtProfiles, accounts, debtInstallments, debtPayments
    ) { p, a, i, pay ->
        DebtAndPayoffEngine.summarizeDebts(p, a, i, pay)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), DebtTrackerSummary(emptyList(), 0L, 0L, 0L, 0))

    val allocationReport: StateFlow<PortfolioAllocationReport> = combine(
        stocks, funds, targetAllocations
    ) { s, f, t ->
        InvestmentIntelEngines2.analyzeAllocationAndRebalance(s, f, t)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), PortfolioAllocationReport(0L, 0.0, emptyList(), 0.0))

    val dividendCalendar: StateFlow<DividendCalendarSummary> = combine(
        corporateActions, allStocks, allFunds, ledger
    ) { ca, s, f, l ->
        InvestmentIntelEngines2.buildDividendAndCorporateActionCalendar(ca, s, f, l)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), DividendCalendarSummary(emptyList(), 0L, 0L))

    val journalSummary: StateFlow<InvestmentJournalSummary> = journalEntries
        .map { InvestmentIntelEngines2.summarizeJournal(it) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), InvestmentJournalSummary(emptyList(), 0, 0.0, 0))

    val consolidatedCurrencySummary: StateFlow<ConsolidatedCurrencySummary> = combine(
        baseDisplayCurrency, accounts, stocks, funds, fxRates
    ) { base, a, s, f, fx ->
        FxCurrencyEngine.summarizeNetWorthInBase(base, a, s, f, fx)
    }.stateIn(
        scope,
        SharingStarted.WhileSubscribed(5000),
        ConsolidatedCurrencySummary("IDR", 0L, 0L, 0L, 0L, emptyList(), false, emptyList())
    )

    val monthlyReport: StateFlow<MonthlyFinancialReportData> = combine(
        combine(_selectedReportMonthKey, accounts, transactions) { m, a, t -> Triple(m, a, t) },
        combine(transactionSplits, categories, stocks) { s, c, st -> Triple(s, c, st) },
        combine(funds, ledger, snapshots) { f, l, sn -> Triple(f, l, sn) }
    ) { (m, a, t), (s, c, st), (f, l, sn) ->
        MonthlyReportEngine.generate(m, a, t, s, c, st, f, l, sn)
    }.stateIn(
        scope,
        SharingStarted.WhileSubscribed(5000),
        MonthlyReportEngine.generate(BudgetEngine2.currentMonthKey(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
    )

    val spendingInsights: StateFlow<SpendingInsightsReport> = combine(
        _selectedReportMonthKey, transactions, transactionSplits, categories
    ) { m, t, s, c ->
        SpendingInsightsEngine2.analyze(t, s, c, m)
    }.stateIn(
        scope,
        SharingStarted.WhileSubscribed(5000),
        SpendingInsightsEngine2.analyze(emptyList(), emptyList(), emptyList())
    )

    val financialCalendarMonth: StateFlow<FinancialCalendarMonth> = combine(
        combine(_selectedReportMonthKey, transactions, bills) { m, t, b -> Triple(m, t, b) },
        combine(debtProfiles, debtInstallments, corporateActions) { dp, di, ca -> Triple(dp, di, ca) },
        combine(savingsGoals, ledger) { g, l -> g to l }
    ) { (m, t, b), (dp, di, ca), (g, l) ->
        FinancialCalendarEngine.buildMonth(m, t, b, dp, di, ca, g, l)
    }.stateIn(
        scope,
        SharingStarted.WhileSubscribed(5000),
        FinancialCalendarEngine.buildMonth(BudgetEngine2.currentMonthKey(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
    )

    // --- Actions ---

    fun setSelectedReportMonthKey(monthKey: String) {
        _selectedReportMonthKey.value = monthKey
    }

    fun setSelectedBrokerTag(tag: String?) {
        _selectedBrokerTag.value = tag?.ifBlank { null }
    }

    fun upsertBudget2(
        categoryId: Long,
        periodType: BudgetPeriodType,
        periodKey: String,
        limitAmount: Long,
        accountScopeKey: Long = -1L,
        rolloverEnabled: Boolean = false,
        carryoverAmount: Long = 0L
    ) = scope.launch {
        v2Repo.upsertBudget2(categoryId, periodType, periodKey, limitAmount, accountScopeKey, rolloverEnabled, carryoverAmount)
        showToast(if (isId()) "Anggaran 2.0 diperbarui" else "Budget 2.0 updated")
    }

    fun deleteBudget2(budgetId: Long) = scope.launch {
        v2Repo.deleteBudget2(budgetId)
        showToast(if (isId()) "Anggaran dihapus" else "Budget removed")
    }

    fun createRecurringSchedule(
        name: String,
        scheduleType: RecurringScheduleType,
        category: BillCategory,
        categoryId: Long?,
        amount: Long,
        dueDateMillis: Long,
        recurrence: BillRecurrence,
        customIntervalDays: Int,
        linkedAccountId: Long?,
        toAccountId: Long?,
        autoPostEnabled: Boolean,
        reminderDaysBefore: Int,
        notes: String?
    ) = scope.launch {
        runCatching {
            v2Repo.createRecurringSchedule(
                name, scheduleType, category, categoryId, amount, dueDateMillis,
                recurrence, customIntervalDays, linkedAccountId, toAccountId,
                autoPostEnabled, reminderDaysBefore, notes
            )
        }.onSuccess {
            showToast(if (isId()) "Jadwal berulang disimpan" else "Recurring schedule saved")
        }.onFailure {
            showToast(it.message ?: "Error")
        }
    }

    fun saveNextOccurrenceOverride(
        billId: Long,
        overrideTitle: String?,
        overrideAmount: Long?,
        overrideAccountId: Long?,
        overrideToAccountId: Long?,
        overrideCategoryId: Long?,
        overrideDueDateMillis: Long?
    ) = scope.launch {
        v2Repo.saveNextOccurrenceOverride(billId, overrideTitle, overrideAmount, overrideAccountId, overrideToAccountId, overrideCategoryId, overrideDueDateMillis)
        showToast(if (isId()) "Jadwal berikutnya saja diperbarui" else "Next occurrence updated")
    }

    fun saveFutureTemplateEdit(
        billId: Long,
        newName: String,
        newAmount: Long,
        newDueDateMillis: Long,
        newRecurrence: BillRecurrence,
        newCustomDays: Int,
        newScheduleType: RecurringScheduleType,
        newCategoryId: Long?,
        newAccountId: Long?,
        newToAccountId: Long?,
        newAutoPostEnabled: Boolean,
        newReminderDays: Int,
        newNotes: String?
    ) = scope.launch {
        v2Repo.saveFutureTemplateEdit(
            billId, newName, newAmount, newDueDateMillis, newRecurrence,
            newCustomDays, newScheduleType, newCategoryId, newAccountId,
            newToAccountId, newAutoPostEnabled, newReminderDays, newNotes
        )
        showToast(if (isId()) "Semua jadwal mendatang diperbarui" else "All future occurrences updated")
    }

    fun skipRecurringCycle(billId: Long) = scope.launch {
        runCatching { v2Repo.skipRecurringCycle(billId) }
            .onSuccess { showToast(if (isId()) "Siklus ini dilewati" else "Occurrence skipped") }
            .onFailure { showToast(it.message ?: "Error") }
    }

    fun executeRecurringNow(billId: Long) = scope.launch {
        when (val res = v2Repo.executeRecurringCycleAtomically(billId = billId, triggerSource = "USER_RETRY_OR_POST")) {
            is RecurringExecutionOutcome.Success -> showToast(if (isId()) "Transaksi berulang diposting" else "Recurring cycle posted")
            is RecurringExecutionOutcome.Failed -> showToast((if (isId()) "Gagal posting: " else "Post failed: ") + res.reason)
            RecurringExecutionOutcome.AlreadyLocked -> showToast(if (isId()) "Siklus ini sudah diproses" else "Cycle already processed")
        }
        VeloraNetWorthWidgetProvider.refreshAllWidgets(app)
    }

    fun upsertTransactionRule(rule: TransactionRuleEntity) = scope.launch {
        v2Repo.upsertTransactionRule(rule)
        showToast(if (isId()) "Aturan transaksi disimpan" else "Transaction rule saved")
    }

    fun deleteTransactionRule(id: Long) = scope.launch {
        v2Repo.deleteTransactionRule(id)
        showToast(if (isId()) "Aturan dihapus" else "Rule deleted")
    }

    fun dryRunRulePreview(rule: TransactionRuleEntity): List<RuleDryRunMatch> {
        return TransactionRulesEngine.dryRunRulePreview(
            candidateRule = rule,
            allRules = transactionRules.value,
            transactions = transactions.value,
            merchantRules = merchantRules.value
        )
    }

    fun applyRulesRetroactively() = scope.launch {
        val count = v2Repo.applyRulesRetroactively()
        showToast(if (isId()) "$count transaksi diperbarui aturan" else "$count transactions updated by rules")
    }

    fun saveExpenseWithSplits(
        title: String,
        totalAmount: Long,
        dateMillis: Long,
        accountId: Long,
        notes: String?,
        splits: List<SplitAllocationInput>,
        byPercentages: Boolean,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) = scope.launch {
        runCatching {
            v2Repo.saveExpenseWithSplits(title, totalAmount, dateMillis, accountId, notes, splits, byPercentages)
        }.onSuccess {
            VeloraNetWorthWidgetProvider.refreshAllWidgets(app)
            showToast(if (isId()) "Transaksi terbagi disimpan" else "Split transaction saved")
            onResult(true, null)
        }.onFailure {
            showToast(it.message ?: "Error")
            onResult(false, it.message)
        }
    }

    fun scanReceiptFromUri(uri: Uri) = scope.launch {
        _isScanningOcr.value = true
        runCatching {
            ReceiptOcrParser.recognizeAndParseUri(app, uri)
        }.onSuccess { draft ->
            _pendingOcrDraft.value = draft
        }.onFailure {
            showToast(if (isId()) "Gagal memindai struk" else "Failed to scan receipt")
        }
        _isScanningOcr.value = false
    }

    fun setDraftFromRawText(rawText: String) {
        _pendingOcrDraft.value = ReceiptOcrParser.parseRawReceiptText(rawText)
    }

    fun clearOcrDraft() {
        _pendingOcrDraft.value = null
    }

    fun confirmSaveReceiptDraft(
        draft: ReceiptOcrDraft,
        accountId: Long,
        categoryId: Long?,
        finalTitle: String,
        finalTotalAmount: Long,
        finalDateMillis: Long,
        notes: String?,
        onSaved: () -> Unit = {}
    ) = scope.launch {
        runCatching {
            v2Repo.saveConfirmedReceiptTransaction(draft, accountId, categoryId, finalTitle, finalTotalAmount, finalDateMillis, notes)
        }.onSuccess {
            _pendingOcrDraft.value = null
            VeloraNetWorthWidgetProvider.refreshAllWidgets(app)
            showToast(if (isId()) "Struk OCR tersimpan sebagai transaksi" else "OCR receipt saved as transaction")
            onSaved()
        }.onFailure {
            showToast(it.message ?: "Error")
        }
    }

    fun withdrawFromGoal(goalId: Long, amount: Long, notes: String?) = scope.launch {
        runCatching { v2Repo.withdrawFromGoal(goalId, amount, notes) }
            .onSuccess { showToast(if (isId()) "Penarikan target dicatat" else "Goal withdrawal recorded") }
            .onFailure { showToast(it.message ?: "Error") }
    }

    fun setEmergencyFundMonths(months: Int) = scope.launch {
        preferences.setEmergencyFundMonths(months)
    }

    fun createDebtProfile(
        lenderName: String,
        debtKind: DebtKind,
        originalPrincipal: Long,
        apr: Double,
        totalFees: Long,
        installmentsCount: Int,
        minPayment: Long,
        firstDueDateMillis: Long,
        notes: String?
    ) = scope.launch {
        runCatching {
            v2Repo.createOrUpdateDebtWithSchedule(
                lenderName, debtKind, originalPrincipal, apr, totalFees,
                installmentsCount, minPayment, firstDueDateMillis, notes = notes
            )
        }.onSuccess {
            VeloraNetWorthWidgetProvider.refreshAllWidgets(app)
            showToast(if (isId()) "Hutang / PayLater ditambahkan" else "Debt / PayLater added")
        }.onFailure { showToast(it.message ?: "Error") }
    }

    fun recordDebtPayment(
        debtProfileId: Long,
        fromLiquidAccountId: Long,
        principalPaid: Long,
        interestPaid: Long,
        feePaid: Long,
        notes: String?
    ) = scope.launch {
        runCatching {
            v2Repo.recordDebtPaymentDetailed(debtProfileId, fromLiquidAccountId, principalPaid, interestPaid, feePaid, notes = notes)
        }.onSuccess {
            VeloraNetWorthWidgetProvider.refreshAllWidgets(app)
            showToast(if (isId()) "Pembayaran hutang dicatat" else "Debt payment recorded")
        }.onFailure { showToast(it.message ?: "Error") }
    }

    fun saveTargetAllocation(assetClassKey: String, targetPct: Double) = scope.launch {
        v2Repo.saveTargetAllocation(assetClassKey, targetPct)
        showToast(if (isId()) "Target alokasi disimpan" else "Target allocation saved")
    }

    fun upsertCorporateAction(action: CorporateActionEntity) = scope.launch {
        v2Repo.upsertCorporateAction(action)
        showToast(if (isId()) "Aksi korporasi disimpan" else "Corporate action saved")
    }

    fun deleteCorporateAction(id: Long) = scope.launch {
        v2Repo.deleteCorporateAction(id)
    }

    fun upsertJournalEntry(entry: InvestmentJournalEntryEntity) = scope.launch {
        v2Repo.upsertJournalEntry(entry)
        showToast(if (isId()) "Catatan jurnal investasi disimpan" else "Investment journal saved")
    }

    fun deleteJournalEntry(id: Long) = scope.launch {
        v2Repo.deleteJournalEntry(id)
    }

    fun setBaseDisplayCurrency(currency: String) = scope.launch {
        preferences.setBaseDisplayCurrency(currency)
        showToast(if (isId()) "Mata uang dasar diubah ke $currency" else "Base display currency set to $currency")
    }

    fun upsertFxRate(source: String, target: String, rate: Double) = scope.launch {
        runCatching { v2Repo.upsertFxRate(source, target, rate) }
            .onSuccess { showToast(if (isId()) "Kurs $source → $target disimpan" else "Rate $source → $target saved") }
            .onFailure { showToast(it.message ?: "Error") }
    }

    fun deleteFxRate(id: Long) = scope.launch {
        v2Repo.deleteFxRate(id)
    }

    fun reconcileWithStatement(accountId: Long, statementBalance: Long, notes: String?) = scope.launch {
        runCatching { v2Repo.reconcileWithStatement(accountId, statementBalance, notes) }
            .onSuccess {
                VeloraNetWorthWidgetProvider.refreshAllWidgets(app)
                showToast(if (isId()) "Rekonsiliasi saldo selesai" else "Account reconciliation completed")
            }.onFailure { showToast(it.message ?: "Error") }
    }

    fun previewEncryptedBackup(bytes: ByteArray, passphrase: String, onResult: (BackupPreviewSummary?, String?) -> Unit) = scope.launch {
        runCatching {
            val json = BackupCryptoEngine.decryptBackup(bytes, passphrase)
            v2Repo.previewBackupSummary(json) to json
        }.onSuccess { (summary, json) ->
            onResult(summary, json)
        }.onFailure { err ->
            onResult(null, err.message ?: "Invalid passphrase or backup")
        }
    }

    fun restoreValidatedBackupJson(plainJson: String, onComplete: (Boolean) -> Unit) = scope.launch {
        runCatching {
            repository.restoreBackupJson(plainJson)
            v2Repo.logSecurityEvent(SecurityEventType.BACKUP_RESTORE, "Encrypted backup v6/legacy restored")
        }.onSuccess {
            VeloraNetWorthWidgetProvider.refreshAllWidgets(app)
            showToast(if (isId()) "Data berhasil dipulihkan" else "Backup restored successfully")
            onComplete(true)
        }.onFailure {
            showToast(it.message ?: "Restore failed")
            onComplete(false)
        }
    }

    fun parseCsvImport(csvText: String): CsvImportPreview {
        return CsvBankImportEngine.parseCsv(csvText, transactions.value)
    }

    fun commitCsvImport(rows: List<CsvImportRow>, targetAccountId: Long, skipDuplicates: Boolean = true) = scope.launch {
        runCatching { v2Repo.importCsvBatch(rows, targetAccountId, skipDuplicates) }
            .onSuccess { count ->
                VeloraNetWorthWidgetProvider.refreshAllWidgets(app)
                showToast(if (isId()) "$count transaksi CSV diimpor" else "$count CSV transactions imported")
            }.onFailure { showToast(it.message ?: "CSV import error") }
    }

    fun saveDashboardWidgetOrder(order: List<Pair<String, Boolean>>) = scope.launch {
        val serialized = order.joinToString(",") { (id, enabled) -> "$id:${if (enabled) 1 else 0}" }
        preferences.setDashboardWidgetsConfig(serialized)
    }

    fun setBiometricEnabled(enabled: Boolean) = scope.launch {
        SecurityManager.setBiometricEnabled(app, enabled)
        v2Repo.logSecurityEvent(SecurityEventType.BIOMETRIC_TOGGLE, if (enabled) "Biometric unlock enabled" else "Biometric unlock disabled")
    }

    fun setLockTimeoutMinutes(minutes: Int) = scope.launch {
        SecurityManager.setLockTimeoutMinutes(app, minutes)
        v2Repo.logSecurityEvent(SecurityEventType.AUTO_LOCK_TIMEOUT_CHANGED, "Timeout set to $minutes min")
    }

    fun logSecurityEvent(type: SecurityEventType, detail: String, isSuccess: Boolean = true) = scope.launch {
        v2Repo.logSecurityEvent(type, detail, isSuccess)
    }

    private fun parseDashboardConfig(raw: String): List<Pair<String, Boolean>> {
        if (raw.isBlank()) return DashboardWidgetDefaults.DEFAULT_ORDER.map { it to true }
        val parsed = raw.split(",").mapNotNull { token ->
            val parts = token.split(":")
            val id = parts.getOrNull(0)?.trim().orEmpty()
            if (id in DashboardWidgetDefaults.DEFAULT_ORDER) {
                id to ((parts.getOrNull(1) ?: "1") == "1")
            } else null
        }
        val missing = DashboardWidgetDefaults.DEFAULT_ORDER.filter { key -> parsed.none { it.first == key } }.map { it to true }
        return parsed + missing
    }
}
