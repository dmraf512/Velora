package com.example.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AssetType
import com.example.data.model.BillEntity
import com.example.data.model.BillPaymentEntity
import com.example.data.model.BillRecurrence
import com.example.data.model.BillStatus
import com.example.data.model.BudgetEntity
import com.example.data.model.BudgetPeriodType
import com.example.data.model.CorporateActionEntity
import com.example.data.model.DebtInstallmentEntity
import com.example.data.model.DebtKind
import com.example.data.model.DebtPaymentEntity
import com.example.data.model.DebtProfileEntity
import com.example.data.model.DebtStatus
import com.example.data.model.FxRateEntity
import com.example.data.model.FxRateSource
import com.example.data.model.GoalContributionEntity
import com.example.data.model.GoalContributionType
import com.example.data.model.GoalMilestoneEntity
import com.example.data.model.GoalStatus
import com.example.data.model.InstallmentStatus
import com.example.data.model.InvestmentJournalEntryEntity
import com.example.data.model.MerchantRuleEntity
import com.example.data.model.ReceiptRecordEntity
import com.example.data.model.RecurringCycleLockEntity
import com.example.data.model.RecurringExecutionEntity
import com.example.data.model.RecurringExecutionStatus
import com.example.data.model.RecurringOccurrenceOverrideEntity
import com.example.data.model.RecurringScheduleType
import com.example.data.model.RuleExecutionLogEntity
import com.example.data.model.SecurityEventEntity
import com.example.data.model.SecurityEventType
import com.example.data.model.SplitBillEntity
import com.example.data.model.SplitParticipantEntity
import com.example.data.model.TagEntity
import com.example.data.model.TargetAllocationEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionRuleEntity
import com.example.data.model.TransactionSplitEntity
import com.example.data.model.TransactionTagCrossRef
import com.example.data.model.TransactionType
import com.example.domain.BackupPreviewSummary
import com.example.domain.BillTrackerEngine
import com.example.domain.CsvImportRow
import com.example.domain.FinanceCalculator
import com.example.domain.ReceiptOcrDraft
import com.example.domain.ReconciliationEngine
import com.example.domain.RecurringEngine2
import com.example.domain.SplitAllocationInput
import com.example.domain.SplitTransactionEngine
import com.example.domain.TransactionRulesEngine
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToLong

sealed class RecurringExecutionOutcome {
    data class Success(val executionId: Long, val transactionId: Long?) : RecurringExecutionOutcome()
    data class Failed(val executionId: Long, val reason: String) : RecurringExecutionOutcome()
    data object AlreadyLocked : RecurringExecutionOutcome()
}

class VeloraV2Repository(private val db: AppDatabase) {

    private val accountDao = db.accountDao()
    private val transactionDao = db.transactionDao()
    private val budgetDao = db.budgetDao()
    private val billDao = db.billDao()
    private val billPaymentDao = db.billPaymentDao()
    private val savingsGoalDao = db.savingsGoalDao()
    private val goalContributionDao = db.goalContributionDao()

    private val recurringExecutionDao = db.recurringExecutionDao()
    private val recurringCycleLockDao = db.recurringCycleLockDao()
    private val recurringOverrideDao = db.recurringOccurrenceOverrideDao()
    private val transactionRuleDao = db.transactionRuleDao()
    private val ruleLogDao = db.ruleExecutionLogDao()
    private val transactionSplitDao = db.transactionSplitDao()
    private val tagDao = db.tagDao()
    private val transactionTagDao = db.transactionTagDao()
    private val merchantRuleDao = db.merchantRuleDao()
    private val receiptRecordDao = db.receiptRecordDao()
    private val splitBillDao = db.splitBillDao()
    private val splitParticipantDao = db.splitParticipantDao()
    private val debtProfileDao = db.debtProfileDao()
    private val debtInstallmentDao = db.debtInstallmentDao()
    private val debtPaymentDao = db.debtPaymentDao()
    private val goalMilestoneDao = db.goalMilestoneDao()
    private val targetAllocationDao = db.targetAllocationDao()
    private val corporateActionDao = db.corporateActionDao()
    private val journalDao = db.investmentJournalDao()
    private val fxRateDao = db.fxRateDao()
    private val securityEventDao = db.securityEventDao()

    // Reactive Flows
    val allRecurringExecutions: Flow<List<RecurringExecutionEntity>> = recurringExecutionDao.getAllExecutions()
    val allRecurringOverrides: Flow<List<RecurringOccurrenceOverrideEntity>> = recurringOverrideDao.getAllOverrides()
    val allTransactionRules: Flow<List<TransactionRuleEntity>> = transactionRuleDao.getAllRules()
    val allRuleExecutionLogs: Flow<List<RuleExecutionLogEntity>> = ruleLogDao.getAllLogs()
    val allTransactionSplits: Flow<List<TransactionSplitEntity>> = transactionSplitDao.getAllSplits()
    val allTags: Flow<List<TagEntity>> = tagDao.getAllTags()
    val allTransactionTagCrossRefs: Flow<List<TransactionTagCrossRef>> = transactionTagDao.getAllCrossRefs()
    val allMerchantRules: Flow<List<MerchantRuleEntity>> = merchantRuleDao.getAllMerchantRules()
    val allReceipts: Flow<List<ReceiptRecordEntity>> = receiptRecordDao.getAllReceipts()
    val allSplitBills: Flow<List<SplitBillEntity>> = splitBillDao.getAllSplitBills()
    val allSplitParticipants: Flow<List<SplitParticipantEntity>> = splitParticipantDao.getAllParticipants()
    val allDebtProfiles: Flow<List<DebtProfileEntity>> = debtProfileDao.getAllDebtProfiles()
    val allDebtInstallments: Flow<List<DebtInstallmentEntity>> = debtInstallmentDao.getAllInstallments()
    val allDebtPayments: Flow<List<DebtPaymentEntity>> = debtPaymentDao.getAllDebtPayments()
    val allGoalMilestones: Flow<List<GoalMilestoneEntity>> = goalMilestoneDao.getAllMilestones()
    val allTargetAllocations: Flow<List<TargetAllocationEntity>> = targetAllocationDao.getAllTargets()
    val allCorporateActions: Flow<List<CorporateActionEntity>> = corporateActionDao.getAllActions()
    val allJournalEntries: Flow<List<InvestmentJournalEntryEntity>> = journalDao.getAllEntries()
    val allFxRates: Flow<List<FxRateEntity>> = fxRateDao.getAllRates()
    val allSecurityEvents: Flow<List<SecurityEventEntity>> = securityEventDao.getAllEvents()

    // =====================================================
    // #1 SMART BUDGET 2.0
    // =====================================================

    suspend fun upsertBudget2(
        categoryId: Long,
        periodType: BudgetPeriodType,
        periodKey: String,
        limitAmount: Long,
        accountScopeKey: Long = -1L,
        rolloverEnabled: Boolean = false,
        carryoverAmount: Long = 0L,
        alertThresholdsCsv: String = "50,75,90,100"
    ): Long = db.withTransaction {
        val existing = budgetDao.getBudgetScoped(categoryId, periodType, periodKey, accountScopeKey)
        val normalizedMonthYear = if (periodType == BudgetPeriodType.MONTHLY) periodKey else periodKey.take(7)
        val entity = BudgetEntity(
            id = existing?.id ?: 0L,
            uuid = existing?.uuid ?: UUID.randomUUID().toString(),
            categoryId = categoryId,
            monthYear = normalizedMonthYear,
            limitAmount = limitAmount.coerceAtLeast(1L),
            periodType = periodType,
            periodKey = periodKey,
            accountScopeKey = accountScopeKey,
            rolloverEnabled = rolloverEnabled,
            carryoverAmount = carryoverAmount.coerceAtLeast(0L),
            alertThresholdsCsv = alertThresholdsCsv.ifBlank { "50,75,90,100" },
            lastNotifiedThresholdPct = existing?.lastNotifiedThresholdPct ?: 0
        )
        budgetDao.insert(entity)
    }

    suspend fun deleteBudget2(budgetId: Long) {
        budgetDao.deleteById(budgetId)
    }

    suspend fun updateBudgetNotifiedThreshold(budgetId: Long, thresholdPct: Int) {
        val existing = budgetDao.getBudgetById(budgetId) ?: return
        if (thresholdPct > existing.lastNotifiedThresholdPct) {
            budgetDao.update(existing.copy(lastNotifiedThresholdPct = thresholdPct))
        }
    }

    // =====================================================
    // #3 RECURRING TRANSACTIONS 2.0 (ATOMIC TWO-TX LOCK)
    // =====================================================

    suspend fun createRecurringSchedule(
        name: String,
        scheduleType: RecurringScheduleType,
        category: com.example.data.model.BillCategory,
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
    ): Long {
        require(name.isNotBlank()) { "Schedule name is required" }
        require(amount > 0L) { "Amount must be greater than 0" }
        return billDao.insert(
            BillEntity(
                name = name.trim(),
                category = category,
                amount = amount,
                dueDateMillis = dueDateMillis,
                recurrence = recurrence,
                customIntervalDays = customIntervalDays.coerceAtLeast(1),
                linkedAccountId = linkedAccountId,
                reminderDaysBefore = reminderDaysBefore.coerceIn(0, 30),
                status = BillStatus.ACTIVE,
                notes = notes?.trim()?.ifBlank { null },
                scheduleType = scheduleType,
                categoryId = categoryId,
                toAccountId = toAccountId,
                autoPostEnabled = autoPostEnabled,
                effectiveFromMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveNextOccurrenceOverride(
        billId: Long,
        overrideTitle: String?,
        overrideAmount: Long?,
        overrideAccountId: Long?,
        overrideToAccountId: Long?,
        overrideCategoryId: Long?,
        overrideDueDateMillis: Long?
    ): Long = db.withTransaction {
        val bill = billDao.getBillById(billId) ?: throw IllegalArgumentException("Schedule not found")
        val existing = recurringOverrideDao.getOverrideForCycle(bill.id, bill.dueDateMillis)
        val built = RecurringEngine2.buildNextOccurrenceOverride(
            bill = bill,
            overrideTitle = overrideTitle,
            overrideAmount = overrideAmount,
            overrideAccountId = overrideAccountId,
            overrideToAccountId = overrideToAccountId,
            overrideCategoryId = overrideCategoryId,
            overrideDueDateMillis = overrideDueDateMillis,
            isSkipped = existing?.isSkipped == true
        ).copy(id = existing?.id ?: 0L, uuid = existing?.uuid ?: UUID.randomUUID().toString())
        recurringOverrideDao.insert(built)
    }

    suspend fun saveFutureTemplateEdit(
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
    ) = db.withTransaction {
        val existing = billDao.getBillById(billId) ?: throw IllegalArgumentException("Schedule not found")
        val updated = RecurringEngine2.applyFutureTemplateEdit(
            existing = existing,
            newName = newName,
            newAmount = newAmount,
            newDueDateMillis = newDueDateMillis,
            newRecurrence = newRecurrence,
            newCustomDays = newCustomDays,
            newScheduleType = newScheduleType,
            newCategoryId = newCategoryId,
            newAccountId = newAccountId,
            newToAccountId = newToAccountId,
            newAutoPostEnabled = newAutoPostEnabled,
            newReminderDays = newReminderDays,
            newNotes = newNotes
        )
        billDao.update(updated)
    }

    suspend fun skipRecurringCycle(billId: Long, triggerSource: String = "USER", nowMillis: Long = System.currentTimeMillis()): Long {
        return db.withTransaction {
            val bill = billDao.getBillById(billId) ?: throw IllegalArgumentException("Schedule not found")
            val cycleDue = bill.dueDateMillis
            val execUuid = UUID.randomUUID().toString()
            recurringCycleLockDao.acquireLock(
                RecurringCycleLockEntity(
                    billId = bill.id,
                    cycleDueDateMillis = cycleDue,
                    status = RecurringExecutionStatus.SKIPPED,
                    lockedAtMillis = nowMillis,
                    executionUuid = execUuid
                )
            )
            val execId = recurringExecutionDao.insert(
                RecurringExecutionEntity(
                    uuid = execUuid,
                    billId = bill.id,
                    cycleDueDateMillis = cycleDue,
                    executionStatus = RecurringExecutionStatus.SKIPPED,
                    attemptedAtMillis = nowMillis,
                    linkedTransactionId = null,
                    titleSnapshot = bill.name,
                    amountSnapshot = bill.amount,
                    accountIdSnapshot = bill.linkedAccountId,
                    categoryIdSnapshot = bill.categoryId,
                    triggerSource = triggerSource
                )
            )
            val nextDue = BillTrackerEngine.calculateNextDueDate(cycleDue, bill.recurrence, bill.customIntervalDays)
            billDao.update(bill.copy(dueDateMillis = nextDue, lastSkippedAtMillis = nowMillis))
            recurringOverrideDao.deleteForCycle(bill.id, cycleDue)
            execId
        }
    }

    suspend fun recordPendingExecutionConfirmation(billId: Long, nowMillis: Long = System.currentTimeMillis()): Long {
        val bill = billDao.getBillById(billId) ?: throw IllegalArgumentException("Schedule not found")
        val existingPending = recurringExecutionDao.getExecutionsForBillSync(billId)
            .firstOrNull { it.cycleDueDateMillis == bill.dueDateMillis && it.executionStatus == RecurringExecutionStatus.PENDING }
        if (existingPending != null) return existingPending.id
        return recurringExecutionDao.insert(
            RecurringExecutionEntity(
                billId = bill.id,
                cycleDueDateMillis = bill.dueDateMillis,
                executionStatus = RecurringExecutionStatus.PENDING,
                attemptedAtMillis = nowMillis,
                titleSnapshot = bill.name,
                amountSnapshot = bill.amount,
                accountIdSnapshot = bill.linkedAccountId,
                categoryIdSnapshot = bill.categoryId,
                triggerSource = "CONFIRMATION_WAIT"
            )
        )
    }

    /**
     * Authoritative two-transaction lock protocol for Recurring Transactions 2.0:
     * 1) Acquires primary-key lock `(billId, cycleDueDateMillis)` inside db.withTransaction.
     *    Concurrent workers throw SQLiteConstraintException -> cleanly return AlreadyLocked.
     * 2) On success: commits financial tx, balance reconciliation, cycle advance, SUCCESS execution log & retains lock.
     * 3) On failure: Transaction 1 rolls back cleanly (releasing lock & zero financial mutation),
     *    then Transaction 2 persists FAILED execution record with failureReason, timestamp, retryCount, workerRunId.
     */
    suspend fun executeRecurringCycleAtomically(
        billId: Long,
        attemptedAtMillis: Long = System.currentTimeMillis(),
        workerRunId: String = UUID.randomUUID().toString(),
        triggerSource: String = "WORKER",
        overrideFailureSimulationForTest: (() -> Unit)? = null
    ): RecurringExecutionOutcome {
        val snapshotBill = billDao.getBillById(billId)
            ?: return RecurringExecutionOutcome.Failed(-1L, "Recurring schedule $billId not found")
        val targetCycleDue = snapshotBill.dueDateMillis

        try {
            var createdTxId: Long? = null
            var createdExecId = 0L

            db.withTransaction {
                val bill = billDao.getBillById(billId) ?: throw IllegalStateException("Schedule deleted before execution")
                val cycleDue = bill.dueDateMillis
                val overrides = recurringOverrideDao.getAllOverridesSync()
                val eff = RecurringEngine2.resolveNextOccurrence(bill, overrides)
                val execUuid = UUID.randomUUID().toString()

                // 1. Atomic lock acquisition
                recurringCycleLockDao.acquireLock(
                    RecurringCycleLockEntity(
                        billId = bill.id,
                        cycleDueDateMillis = cycleDue,
                        status = RecurringExecutionStatus.SUCCESS,
                        lockedAtMillis = attemptedAtMillis,
                        executionUuid = execUuid
                    )
                )

                // Inject optional failure simulation inside transaction to test rollback & Transaction 2 FAILED persistence
                overrideFailureSimulationForTest?.invoke()

                val accId = eff.effectiveAccountId
                    ?: throw IllegalStateException("No source/destination account assigned for ${eff.effectiveTitle}")
                val srcAcc = accountDao.getAccountById(accId)
                    ?: throw IllegalStateException("Linked account #$accId missing")
                if (srcAcc.isDeleted) throw IllegalStateException("Linked account '${srcAcc.name}' is deleted")

                val txType = when (eff.scheduleType) {
                    RecurringScheduleType.INCOME -> TransactionType.INCOME
                    RecurringScheduleType.TRANSFER -> TransactionType.TRANSFER
                    RecurringScheduleType.DEBT_PAYMENT -> TransactionType.DEBT_PAYMENT
                    RecurringScheduleType.EXPENSE -> TransactionType.EXPENSE
                }
                if ((txType == TransactionType.TRANSFER || txType == TransactionType.DEBT_PAYMENT)) {
                    val dstId = eff.effectiveToAccountId ?: throw IllegalStateException("Destination account missing for transfer")
                    if (dstId == accId) throw IllegalStateException("Source and destination accounts cannot match")
                    accountDao.getAccountById(dstId) ?: throw IllegalStateException("Destination account #$dstId missing")
                }

                val tx = TransactionEntity(
                    title = eff.effectiveTitle,
                    amount = eff.effectiveAmount,
                    dateMillis = attemptedAtMillis,
                    type = txType,
                    accountId = accId,
                    toAccountId = eff.effectiveToAccountId,
                    categoryId = eff.effectiveCategoryId,
                    notes = bill.notes,
                    originalCurrency = srcAcc.currencyCode,
                    originalAmount = eff.effectiveAmount,
                    baseCurrencyAtTx = srcAcc.currencyCode,
                    fxRateToBaseApplied = 1.0,
                    fxRateSourceAtTx = "IDENTITY"
                )
                val txId = transactionDao.insert(tx)
                createdTxId = txId
                reconcileSingleAccount(accId)
                eff.effectiveToAccountId?.let { reconcileSingleAccount(it) }

                billPaymentDao.insert(
                    BillPaymentEntity(
                        billId = bill.id,
                        paidAmount = eff.effectiveAmount,
                        paidAtMillis = attemptedAtMillis,
                        cycleDueDateMillis = cycleDue,
                        accountId = accId,
                        linkedTransactionId = txId,
                        notes = bill.notes,
                        executionStatus = "PAID"
                    )
                )

                createdExecId = recurringExecutionDao.insert(
                    RecurringExecutionEntity(
                        uuid = execUuid,
                        billId = bill.id,
                        cycleDueDateMillis = cycleDue,
                        executionStatus = RecurringExecutionStatus.SUCCESS,
                        attemptedAtMillis = attemptedAtMillis,
                        linkedTransactionId = txId,
                        titleSnapshot = eff.effectiveTitle,
                        amountSnapshot = eff.effectiveAmount,
                        accountIdSnapshot = accId,
                        categoryIdSnapshot = eff.effectiveCategoryId,
                        retryCount = 0,
                        workerRunId = workerRunId,
                        triggerSource = triggerSource
                    )
                )

                val nextDue = BillTrackerEngine.calculateNextDueDate(cycleDue, bill.recurrence, bill.customIntervalDays)
                billDao.update(bill.copy(dueDateMillis = nextDue, lastPaidAtMillis = attemptedAtMillis))
                recurringOverrideDao.deleteForCycle(bill.id, cycleDue)
            }

            return RecurringExecutionOutcome.Success(createdExecId, createdTxId)
        } catch (_: SQLiteConstraintException) {
            return RecurringExecutionOutcome.AlreadyLocked
        } catch (t: Throwable) {
            // Transaction 1 rolled back completely (lock released, 0 partial transactions).
            // Separate Transaction 2 persists FAILED execution history safely!
            val reason = t.message?.takeIf { it.isNotBlank() } ?: t::class.java.simpleName
            val failedExecId = db.withTransaction {
                val priorAttempts = recurringExecutionDao.getExecutionsForBillSync(billId)
                    .count { it.cycleDueDateMillis == targetCycleDue && it.executionStatus == RecurringExecutionStatus.FAILED }
                recurringExecutionDao.insert(
                    RecurringExecutionEntity(
                        billId = billId,
                        cycleDueDateMillis = targetCycleDue,
                        executionStatus = RecurringExecutionStatus.FAILED,
                        attemptedAtMillis = attemptedAtMillis,
                        linkedTransactionId = null,
                        titleSnapshot = snapshotBill.name,
                        amountSnapshot = snapshotBill.amount,
                        accountIdSnapshot = snapshotBill.linkedAccountId,
                        categoryIdSnapshot = snapshotBill.categoryId,
                        failureReason = reason,
                        retryCount = priorAttempts + 1,
                        workerRunId = workerRunId,
                        triggerSource = triggerSource
                    )
                )
            }
            return RecurringExecutionOutcome.Failed(failedExecId, reason)
        }
    }

    suspend fun executeDueAutoPostSchedules(
        nowMillis: Long = System.currentTimeMillis(),
        workerRunId: String = UUID.randomUUID().toString()
    ): List<RecurringExecutionOutcome> {
        val bills = billDao.getAllBillsSync()
        val overrides = recurringOverrideDao.getAllOverridesSync()
        val candidates = RecurringEngine2.findDueAutoPostCandidates(bills, overrides, nowMillis)
        val outcomes = mutableListOf<RecurringExecutionOutcome>()
        for (item in candidates) {
            val outcome = executeRecurringCycleAtomically(
                billId = item.bill.id,
                attemptedAtMillis = nowMillis,
                workerRunId = workerRunId,
                triggerSource = "WORKER"
            )
            outcomes.add(outcome)
        }
        return outcomes
    }

    // =====================================================
    // #4 SMART RULES, TAGS & MERCHANT NORMALIZATION
    // =====================================================

    suspend fun upsertTransactionRule(rule: TransactionRuleEntity): Long = transactionRuleDao.insert(rule)
    suspend fun deleteTransactionRule(ruleId: Long) = db.withTransaction {
        ruleLogDao.deleteByRuleId(ruleId)
        transactionRuleDao.deleteById(ruleId)
    }

    suspend fun upsertTag(name: String, colorHex: String, isTaxDeductible: Boolean): Long {
        val clean = name.trim()
        val existing = tagDao.getTagByName(clean)
        return tagDao.insert(
            TagEntity(
                id = existing?.id ?: 0L,
                uuid = existing?.uuid ?: UUID.randomUUID().toString(),
                name = clean,
                colorHex = colorHex,
                isTaxDeductible = isTaxDeductible
            )
        )
    }

    suspend fun deleteTag(tagId: Long) = tagDao.deleteById(tagId)
    suspend fun upsertMerchantRule(rule: MerchantRuleEntity): Long = merchantRuleDao.insert(rule)
    suspend fun deleteMerchantRule(id: Long) = merchantRuleDao.deleteById(id)

    suspend fun applyRulesRetroactively(nowMillis: Long = System.currentTimeMillis()): Int {
        return db.withTransaction {
            val rules = transactionRuleDao.getAllRulesSync()
            val merchantRules = merchantRuleDao.getAllMerchantRulesSync()
            val allTx = transactionDao.getAllTransactionsSync()
            var changed = 0
            for (tx in allTx) {
                val res = TransactionRulesEngine.applyRules(tx, rules, merchantRules, isDryRun = false, nowMillis = nowMillis)
                if (res.updatedTransaction != tx) {
                    transactionDao.update(res.updatedTransaction)
                    changed++
                }
                if (res.tagIdsToAttach.isNotEmpty()) {
                    transactionTagDao.insertAll(res.tagIdsToAttach.map { TransactionTagCrossRef(tx.id, it) })
                }
                if (res.logs.isNotEmpty()) {
                    ruleLogDao.insertAll(res.logs.map { it.copy(transactionId = tx.id) })
                }
            }
            changed
        }
    }

    // =====================================================
    // #5 SPLIT TRANSACTIONS & SPLIT BILLS
    // =====================================================

    suspend fun saveExpenseWithSplits(
        title: String,
        totalAmount: Long,
        dateMillis: Long,
        accountId: Long,
        notes: String?,
        splitInputs: List<SplitAllocationInput>,
        byPercentages: Boolean = false
    ): Long {
        val validation = if (byPercentages) {
            SplitTransactionEngine.buildSplitsByPercentages(0L, totalAmount, splitInputs)
        } else {
            SplitTransactionEngine.buildSplitsByAmounts(0L, totalAmount, splitInputs)
        }
        require(validation.isValid) { validation.errorReason ?: "Invalid split totals" }

        return db.withTransaction {
            val acc = accountDao.getAccountById(accountId) ?: throw IllegalArgumentException("Account not found")
            val primaryCatId = validation.splits.firstOrNull()?.categoryId
            val tx = TransactionEntity(
                title = title.trim(),
                amount = totalAmount,
                dateMillis = dateMillis,
                type = TransactionType.EXPENSE,
                accountId = accountId,
                categoryId = primaryCatId,
                notes = notes?.trim()?.ifBlank { null },
                originalCurrency = acc.currencyCode,
                originalAmount = totalAmount,
                baseCurrencyAtTx = acc.currencyCode,
                fxRateToBaseApplied = 1.0,
                fxRateSourceAtTx = "IDENTITY"
            )
            val txId = transactionDao.insert(tx)
            transactionSplitDao.insertAll(validation.splits.map { it.copy(parentTransactionId = txId) })
            reconcileSingleAccount(accountId)
            txId
        }
    }

    suspend fun createSplitBillWithParticipants(
        title: String,
        linkedTransactionId: Long?,
        totalAmount: Long,
        ownShareAmount: Long,
        participants: List<Pair<String, Long>>
    ): Long = db.withTransaction {
        val billId = splitBillDao.insert(
            SplitBillEntity(
                title = title.trim(),
                linkedTransactionId = linkedTransactionId,
                totalAmount = totalAmount,
                ownShareAmount = ownShareAmount
            )
        )
        splitParticipantDao.insertAll(
            participants.map { (name, share) ->
                SplitParticipantEntity(
                    splitBillId = billId,
                    participantName = name.trim(),
                    shareAmount = share.coerceAtLeast(0L)
                )
            }
        )
        billId
    }

    suspend fun settleSplitParticipant(
        participantId: Long,
        receiveIntoAccountId: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ) = db.withTransaction {
        val part = splitParticipantDao.getParticipantById(participantId) ?: return@withTransaction
        val bill = splitBillDao.getSplitBillById(part.splitBillId) ?: return@withTransaction
        var txId: Long? = null
        if (receiveIntoAccountId != null && part.shareAmount > 0L) {
            txId = transactionDao.insert(
                TransactionEntity(
                    title = "Split Settlement: ${part.participantName} (${bill.title})",
                    amount = part.shareAmount,
                    dateMillis = nowMillis,
                    type = TransactionType.INCOME,
                    accountId = receiveIntoAccountId,
                    notes = "Settled split bill #${bill.id}"
                )
            )
            reconcileSingleAccount(receiveIntoAccountId)
        }
        splitParticipantDao.update(
            part.copy(
                isSettled = true,
                settledAmount = part.shareAmount,
                settledAtMillis = nowMillis,
                settlementTransactionId = txId
            )
        )
        val remaining = splitParticipantDao.getParticipantsForBillSync(bill.id).any { !it.isSettled }
        splitBillDao.update(bill.copy(isFullySettled = !remaining))
    }

    // =====================================================
    // #6 RECEIPT SCANNER (OCR) CONFIRM & SAVE
    // =====================================================

    suspend fun saveConfirmedReceiptTransaction(
        draft: ReceiptOcrDraft,
        accountId: Long,
        categoryId: Long?,
        finalTitle: String,
        finalTotalAmount: Long,
        finalDateMillis: Long,
        notes: String?
    ): Long = db.withTransaction {
        val acc = accountDao.getAccountById(accountId) ?: throw IllegalArgumentException("Account not found")
        val receiptId = receiptRecordDao.insert(
            ReceiptRecordEntity(
                merchantRaw = draft.merchantRaw,
                merchantNormalized = draft.merchantNormalized,
                receiptDateMillis = finalDateMillis,
                subtotal = draft.subtotal,
                taxAmount = draft.taxAmount,
                serviceCharge = draft.serviceCharge,
                totalAmount = finalTotalAmount,
                currencyCode = acc.currencyCode,
                lineItemsJson = draft.lineItemsToJson(),
                ocrRawText = draft.ocrRawText,
                confidenceScore = draft.confidenceScore,
                imageUriString = draft.imageUriString
            )
        )
        val baseTx = TransactionEntity(
            title = finalTitle.trim().ifBlank { draft.merchantNormalized },
            amount = finalTotalAmount,
            dateMillis = finalDateMillis,
            type = TransactionType.EXPENSE,
            accountId = accountId,
            categoryId = categoryId,
            notes = notes?.trim()?.ifBlank { null },
            originalCurrency = acc.currencyCode,
            originalAmount = finalTotalAmount,
            baseCurrencyAtTx = acc.currencyCode,
            merchantNormalized = draft.merchantNormalized,
            receiptId = receiptId
        )
        val ruleOutcome = TransactionRulesEngine.applyRules(
            baseTx,
            transactionRuleDao.getAllRulesSync(),
            merchantRuleDao.getAllMerchantRulesSync()
        )
        val txId = transactionDao.insert(ruleOutcome.updatedTransaction)
        if (ruleOutcome.tagIdsToAttach.isNotEmpty()) {
            transactionTagDao.insertAll(ruleOutcome.tagIdsToAttach.map { TransactionTagCrossRef(txId, it) })
        }
        if (ruleOutcome.logs.isNotEmpty()) {
            ruleLogDao.insertAll(ruleOutcome.logs.map { it.copy(transactionId = txId) })
        }
        reconcileSingleAccount(accountId)
        txId
    }

    // =====================================================
    // #7 GOALS WITHDRAWAL & MILESTONES
    // =====================================================

    suspend fun withdrawFromGoal(
        goalId: Long,
        amount: Long,
        notes: String? = null,
        withdrawnAtMillis: Long = System.currentTimeMillis()
    ): Long = db.withTransaction {
        require(amount > 0L) { "Withdrawal amount must be greater than 0" }
        val goal = savingsGoalDao.getGoalById(goalId) ?: throw IllegalArgumentException("Goal not found")
        val withdrawable = minOf(amount, goal.currentSavedAmount.coerceAtLeast(0L))
        require(withdrawable > 0L) { "No saved balance available to withdraw" }

        val contribId = goalContributionDao.insert(
            GoalContributionEntity(
                goalId = goal.id,
                amount = withdrawable,
                contributedAtMillis = withdrawnAtMillis,
                type = GoalContributionType.WITHDRAWAL,
                notes = notes?.trim()?.ifBlank { "Goal withdrawal" }
            )
        )
        val updatedSaved = (goal.currentSavedAmount - withdrawable).coerceAtLeast(0L)
        val updatedStatus = if (updatedSaved < goal.targetAmount && goal.status == GoalStatus.COMPLETED) {
            GoalStatus.ACTIVE
        } else goal.status
        savingsGoalDao.update(goal.copy(currentSavedAmount = updatedSaved, status = updatedStatus))
        contribId
    }

    suspend fun addGoalMilestone(goalId: Long, title: String, targetAmount: Long): Long {
        return goalMilestoneDao.insert(
            GoalMilestoneEntity(goalId = goalId, title = title.trim(), targetAmount = targetAmount.coerceAtLeast(1L))
        )
    }

    // =====================================================
    // #9 & #10 DEBT & PAYLATER TRACKER
    // =====================================================

    suspend fun createOrUpdateDebtWithSchedule(
        lenderName: String,
        debtKind: DebtKind,
        originalPrincipal: Long,
        interestRateApr: Double,
        totalFees: Long,
        totalInstallmentsCount: Int,
        minimumPayment: Long,
        firstDueDateMillis: Long,
        existingAccountId: Long? = null,
        notes: String? = null
    ): Long = db.withTransaction {
        require(lenderName.isNotBlank()) { "Lender or PayLater name is required" }
        require(originalPrincipal > 0L) { "Original principal must be positive" }

        val accId = if (existingAccountId != null) {
            val acc = accountDao.getAccountById(existingAccountId) ?: throw IllegalArgumentException("Account missing")
            acc.id
        } else {
            accountDao.insert(
                AccountEntity(
                    name = lenderName.trim(),
                    type = AccountType.LIABILITY,
                    initialBalance = originalPrincipal,
                    currentBalance = originalPrincipal,
                    colorHex = "#FB7185"
                )
            )
        }

        val existingProf = debtProfileDao.getByAccountId(accId)
        val safeCount = totalInstallmentsCount.coerceIn(1, 120)
        val accObj = accountDao.getAccountById(accId)!!

        val profileId = debtProfileDao.insert(
            DebtProfileEntity(
                id = existingProf?.id ?: 0L,
                uuid = existingProf?.uuid ?: UUID.randomUUID().toString(),
                accountId = accId,
                debtKind = debtKind,
                lenderName = lenderName.trim(),
                originalPrincipal = originalPrincipal,
                outstandingPrincipal = accObj.currentBalance,
                interestRateApr = interestRateApr.coerceIn(0.0, 200.0),
                totalAccruedInterest = existingProf?.totalAccruedInterest ?: 0L,
                totalFeesCharged = totalFees.coerceAtLeast(0L),
                minimumPayment = minimumPayment.coerceAtLeast(1L),
                totalInstallmentsCount = safeCount,
                remainingInstallmentsCount = safeCount,
                debtStatus = if (accObj.currentBalance <= 0L) DebtStatus.PAID_OFF else DebtStatus.ACTIVE,
                nextDueDateMillis = firstDueDateMillis,
                notes = notes?.trim()?.ifBlank { null },
                lastSyncedAtMillis = System.currentTimeMillis()
            )
        )

        if (existingProf == null) {
            // Generate clean installment schedule
            val perPrincipal = originalPrincipal / safeCount
            val remainder = originalPrincipal - (perPrincipal * safeCount)
            val monthlyInterest = ((originalPrincipal.toDouble() * (interestRateApr / 100.0)) / 12.0).roundToLong()
            val feePer = totalFees / safeCount
            val list = mutableListOf<DebtInstallmentEntity>()
            val cal = Calendar.getInstance().apply { timeInMillis = firstDueDateMillis }
            for (idx in 1..safeCount) {
                val pDue = if (idx == safeCount) perPrincipal + remainder else perPrincipal
                list.add(
                    DebtInstallmentEntity(
                        debtProfileId = profileId,
                        installmentNumber = idx,
                        dueDateMillis = cal.timeInMillis,
                        principalDue = pDue,
                        interestDue = monthlyInterest,
                        feeDue = feePer,
                        totalDue = pDue + monthlyInterest + feePer,
                        installmentStatus = InstallmentStatus.UPCOMING
                    )
                )
                cal.add(Calendar.MONTH, 1)
            }
            debtInstallmentDao.insertAll(list)
        }
        profileId
    }

    suspend fun recordDebtPaymentDetailed(
        debtProfileId: Long,
        payFromLiquidAccountId: Long,
        principalPaid: Long,
        interestPaid: Long,
        feePaid: Long,
        paidAtMillis: Long = System.currentTimeMillis(),
        notes: String? = null
    ): Long = db.withTransaction {
        val profile = debtProfileDao.getById(debtProfileId) ?: throw IllegalArgumentException("Debt profile not found")
        val totalPaid = (principalPaid + interestPaid + feePaid).coerceAtLeast(1L)

        // DEBT_PAYMENT posts principal reduction between liquid account & liability account -> ZERO double-counting in Expense reports!
        val txId = transactionDao.insert(
            TransactionEntity(
                title = "Debt Payment: ${profile.lenderName}",
                amount = principalPaid.coerceAtLeast(1L),
                dateMillis = paidAtMillis,
                type = TransactionType.DEBT_PAYMENT,
                accountId = payFromLiquidAccountId,
                toAccountId = profile.accountId,
                notes = notes?.trim()?.ifBlank { null }
            )
        )
        reconcileSingleAccount(payFromLiquidAccountId)
        reconcileSingleAccount(profile.accountId)

        // Interest & fees charged recorded transparently on profile; if > 0 also deduct cash interest cost
        if (interestPaid + feePaid > 0L) {
            transactionDao.insert(
                TransactionEntity(
                    title = "Interest/Fee: ${profile.lenderName}",
                    amount = interestPaid + feePaid,
                    dateMillis = paidAtMillis,
                    type = TransactionType.EXPENSE,
                    accountId = payFromLiquidAccountId,
                    notes = "Debt interest & fees"
                )
            )
            reconcileSingleAccount(payFromLiquidAccountId)
        }

        val unpaidInstallments = debtInstallmentDao.getByDebtProfileSync(profile.id)
            .filter { it.installmentStatus != InstallmentStatus.PAID }
            .sortedBy { it.installmentNumber }
        val targetInst = unpaidInstallments.firstOrNull()
        if (targetInst != null) {
            val newPaid = targetInst.paidAmount + totalPaid
            val newStatus = if (newPaid >= targetInst.totalDue) InstallmentStatus.PAID else InstallmentStatus.PARTIAL
            debtInstallmentDao.update(targetInst.copy(paidAmount = newPaid, installmentStatus = newStatus))
        }

        val updatedAcc = accountDao.getAccountById(profile.accountId)
        val remainingBal = updatedAcc?.currentBalance ?: (profile.outstandingPrincipal - principalPaid).coerceAtLeast(0L)
        val remainingInsts = debtInstallmentDao.getByDebtProfileSync(profile.id).count { it.installmentStatus != InstallmentStatus.PAID }
        val nextDue = debtInstallmentDao.getByDebtProfileSync(profile.id).firstOrNull { it.installmentStatus != InstallmentStatus.PAID }?.dueDateMillis

        debtProfileDao.update(
            profile.copy(
                outstandingPrincipal = remainingBal,
                totalAccruedInterest = profile.totalAccruedInterest + interestPaid,
                totalFeesCharged = profile.totalFeesCharged + feePaid,
                remainingInstallmentsCount = remainingInsts,
                debtStatus = if (remainingBal <= 0L) DebtStatus.PAID_OFF else DebtStatus.ACTIVE,
                nextDueDateMillis = nextDue,
                lastSyncedAtMillis = paidAtMillis
            )
        )

        debtPaymentDao.insert(
            DebtPaymentEntity(
                debtProfileId = profile.id,
                installmentId = targetInst?.id,
                linkedTransactionId = txId,
                principalPaid = principalPaid,
                interestPaid = interestPaid,
                feePaid = feePaid,
                totalPaid = totalPaid,
                paidAtMillis = paidAtMillis,
                notes = notes?.trim()?.ifBlank { null }
            )
        )
    }

    // =====================================================
    // #12 TARGET ALLOCATIONS, #13 CORPORATE ACTIONS, #14 JOURNAL
    // =====================================================

    suspend fun saveTargetAllocation(assetClassKey: String, targetPercent: Double) {
        val existing = targetAllocationDao.getAllTargetsSync().firstOrNull { it.assetClassKey == assetClassKey }
        targetAllocationDao.insert(
            TargetAllocationEntity(
                id = existing?.id ?: 0L,
                uuid = existing?.uuid ?: UUID.randomUUID().toString(),
                assetClassKey = assetClassKey,
                targetPercent = targetPercent.coerceIn(0.0, 100.0),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun upsertCorporateAction(action: CorporateActionEntity): Long = corporateActionDao.insert(action)
    suspend fun deleteCorporateAction(id: Long) = corporateActionDao.deleteById(id)

    suspend fun upsertJournalEntry(entry: InvestmentJournalEntryEntity): Long =
        journalDao.insert(entry.copy(updatedAtMillis = System.currentTimeMillis()))

    suspend fun deleteJournalEntry(id: Long) = journalDao.deleteById(id)

    // =====================================================
    // #19 MULTI-CURRENCY FX RATES
    // =====================================================

    suspend fun upsertFxRate(
        sourceCurrency: String,
        targetCurrency: String,
        rate: Double,
        effectiveAtMillis: Long = System.currentTimeMillis(),
        rateSource: FxRateSource = FxRateSource.MANUAL
    ): Long {
        require(rate > 0.0) { "FX rate must be greater than 0" }
        val src = sourceCurrency.trim().uppercase()
        val dst = targetCurrency.trim().uppercase()
        require(src != dst) { "Source and target currencies must differ" }
        return fxRateDao.insert(
            FxRateEntity(
                sourceCurrency = src,
                targetCurrency = dst,
                rate = rate,
                effectiveAtMillis = effectiveAtMillis,
                updatedAtMillis = System.currentTimeMillis(),
                rateSource = rateSource,
                isVerified = true
            )
        )
    }

    suspend fun deleteFxRate(id: Long) = fxRateDao.deleteById(id)

    // =====================================================
    // #20 ACCOUNT RECONCILIATION
    // =====================================================

    suspend fun reconcileWithStatement(
        accountId: Long,
        statementBalance: Long,
        notes: String? = null
    ): Long? = db.withTransaction {
        val acc = accountDao.getAccountById(accountId) ?: throw IllegalArgumentException("Account not found")
        val plan = ReconciliationEngine.prepareAdjustment(acc, statementBalance, notes)
        val adjTx = plan.adjustmentTransaction ?: return@withTransaction null
        val txId = transactionDao.insert(adjTx)
        reconcileSingleAccount(accountId)
        txId
    }

    // =====================================================
    // #22 CSV BANK IMPORT BATCH
    // =====================================================

    suspend fun importCsvBatch(
        rows: List<CsvImportRow>,
        targetAccountId: Long,
        skipDuplicates: Boolean = true
    ): Int = db.withTransaction {
        val acc = accountDao.getAccountById(targetAccountId) ?: throw IllegalArgumentException("Account not found")
        val categories = db.categoryDao().getAllCategoriesSync()
        val rules = transactionRuleDao.getAllRulesSync()
        val merchantRules = merchantRuleDao.getAllMerchantRulesSync()
        var imported = 0
        for (row in rows) {
            if (skipDuplicates && row.isDuplicate) continue
            val catId = categories.firstOrNull { it.name.equals(row.categoryName, ignoreCase = true) }?.id
            val baseTx = TransactionEntity(
                title = row.title,
                amount = row.amount,
                dateMillis = row.dateMillis,
                type = row.type,
                accountId = targetAccountId,
                categoryId = catId,
                notes = row.notes.ifBlank { null },
                originalCurrency = acc.currencyCode,
                originalAmount = row.amount,
                baseCurrencyAtTx = acc.currencyCode
            )
            val evaluated = TransactionRulesEngine.applyRules(baseTx, rules, merchantRules)
            val txId = transactionDao.insert(evaluated.updatedTransaction)
            if (evaluated.tagIdsToAttach.isNotEmpty()) {
                transactionTagDao.insertAll(evaluated.tagIdsToAttach.map { TransactionTagCrossRef(txId, it) })
            }
            if (evaluated.logs.isNotEmpty()) {
                ruleLogDao.insertAll(evaluated.logs.map { it.copy(transactionId = txId) })
            }
            imported++
        }
        reconcileSingleAccount(targetAccountId)
        imported
    }

    // =====================================================
    // #28 SECURITY ACTIVITY LOG & #21 BACKUP PREVIEW
    // =====================================================

    suspend fun logSecurityEvent(type: SecurityEventType, detail: String, isSuccess: Boolean = true) {
        securityEventDao.insert(
            SecurityEventEntity(
                eventType = type,
                detail = detail,
                timestampMillis = System.currentTimeMillis(),
                isSuccess = isSuccess
            )
        )
    }

    fun previewBackupSummary(jsonString: String): BackupPreviewSummary {
        val root = JSONObject(jsonString)
        val version = root.optInt("version", 0)
        require(version > 0) { "Invalid backup payload format" }
        fun count(key: String) = if (root.has(key)) root.optJSONArray(key)?.length() ?: 0 else 0
        return BackupPreviewSummary(
            schemaVersion = version,
            exportedAtMillis = root.optLong("timestamp", 0L),
            accountsCount = count("accounts"),
            transactionsCount = count("transactions"),
            budgetsCount = count("budgets"),
            billsCount = count("bills"),
            recurringExecutionsCount = count("recurring_executions"),
            goalsCount = count("savings_goals"),
            debtProfilesCount = count("debt_profiles"),
            stocksCount = count("stocks"),
            fundsCount = count("mutual_funds"),
            journalCount = count("investment_journal_entries"),
            fxRatesCount = count("fx_rates"),
            rulesCount = count("transaction_rules")
        )
    }

    private suspend fun reconcileSingleAccount(accountId: Long) {
        val account = accountDao.getAccountById(accountId) ?: return
        val allTx = transactionDao.getAllTransactionsSync()
        val computed = FinanceCalculator.reconcileAccountBalance(account, allTx)
        accountDao.updateBalance(accountId, computed)
    }
}
