package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.CorporateActionEntity
import com.example.data.model.DebtInstallmentEntity
import com.example.data.model.DebtPaymentEntity
import com.example.data.model.DebtProfileEntity
import com.example.data.model.FxRateEntity
import com.example.data.model.GoalMilestoneEntity
import com.example.data.model.InvestmentJournalEntryEntity
import com.example.data.model.MerchantRuleEntity
import com.example.data.model.ReceiptRecordEntity
import com.example.data.model.RecurringCycleLockEntity
import com.example.data.model.RecurringExecutionEntity
import com.example.data.model.RecurringOccurrenceOverrideEntity
import com.example.data.model.RuleExecutionLogEntity
import com.example.data.model.SecurityEventEntity
import com.example.data.model.SplitBillEntity
import com.example.data.model.SplitParticipantEntity
import com.example.data.model.TagEntity
import com.example.data.model.TargetAllocationEntity
import com.example.data.model.TransactionRuleEntity
import com.example.data.model.TransactionSplitEntity
import com.example.data.model.TransactionTagCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringExecutionDao {
    @Query("SELECT * FROM recurring_executions ORDER BY attemptedAtMillis DESC, id DESC")
    fun getAllExecutions(): Flow<List<RecurringExecutionEntity>>

    @Query("SELECT * FROM recurring_executions ORDER BY attemptedAtMillis DESC, id DESC")
    suspend fun getAllExecutionsSync(): List<RecurringExecutionEntity>

    @Query("SELECT * FROM recurring_executions WHERE billId = :billId ORDER BY attemptedAtMillis DESC, id DESC")
    suspend fun getExecutionsForBillSync(billId: Long): List<RecurringExecutionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(execution: RecurringExecutionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(executions: List<RecurringExecutionEntity>)

    @Query("DELETE FROM recurring_executions WHERE billId = :billId")
    suspend fun deleteByBillId(billId: Long)
}

@Dao
interface RecurringCycleLockDao {
    @Query("SELECT * FROM recurring_cycle_locks")
    suspend fun getAllLocksSync(): List<RecurringCycleLockEntity>

    @Query("SELECT * FROM recurring_cycle_locks WHERE billId = :billId AND cycleDueDateMillis = :cycleDueDateMillis LIMIT 1")
    suspend fun getLock(billId: Long, cycleDueDateMillis: Long): RecurringCycleLockEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun acquireLock(lock: RecurringCycleLockEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(locks: List<RecurringCycleLockEntity>)

    @Query("DELETE FROM recurring_cycle_locks WHERE billId = :billId AND cycleDueDateMillis = :cycleDueDateMillis")
    suspend fun releaseLock(billId: Long, cycleDueDateMillis: Long)

    @Query("DELETE FROM recurring_cycle_locks WHERE billId = :billId")
    suspend fun deleteByBillId(billId: Long)
}

@Dao
interface RecurringOccurrenceOverrideDao {
    @Query("SELECT * FROM recurring_occurrence_overrides ORDER BY cycleDueDateMillis ASC")
    fun getAllOverrides(): Flow<List<RecurringOccurrenceOverrideEntity>>

    @Query("SELECT * FROM recurring_occurrence_overrides ORDER BY cycleDueDateMillis ASC")
    suspend fun getAllOverridesSync(): List<RecurringOccurrenceOverrideEntity>

    @Query("SELECT * FROM recurring_occurrence_overrides WHERE billId = :billId AND cycleDueDateMillis = :cycleDueDateMillis LIMIT 1")
    suspend fun getOverrideForCycle(billId: Long, cycleDueDateMillis: Long): RecurringOccurrenceOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(overrideEntity: RecurringOccurrenceOverrideEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(overrides: List<RecurringOccurrenceOverrideEntity>)

    @Query("DELETE FROM recurring_occurrence_overrides WHERE billId = :billId AND cycleDueDateMillis = :cycleDueDateMillis")
    suspend fun deleteForCycle(billId: Long, cycleDueDateMillis: Long)

    @Query("DELETE FROM recurring_occurrence_overrides WHERE billId = :billId")
    suspend fun deleteByBillId(billId: Long)
}

@Dao
interface TransactionRuleDao {
    @Query("SELECT * FROM transaction_rules ORDER BY priority ASC, id ASC")
    fun getAllRules(): Flow<List<TransactionRuleEntity>>

    @Query("SELECT * FROM transaction_rules ORDER BY priority ASC, id ASC")
    suspend fun getAllRulesSync(): List<TransactionRuleEntity>

    @Query("SELECT * FROM transaction_rules WHERE id = :id LIMIT 1")
    suspend fun getRuleById(id: Long): TransactionRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: TransactionRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<TransactionRuleEntity>)

    @Update
    suspend fun update(rule: TransactionRuleEntity)

    @Query("DELETE FROM transaction_rules WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface RuleExecutionLogDao {
    @Query("SELECT * FROM rule_execution_logs ORDER BY executedAtMillis DESC, id DESC")
    fun getAllLogs(): Flow<List<RuleExecutionLogEntity>>

    @Query("SELECT * FROM rule_execution_logs ORDER BY executedAtMillis DESC, id DESC")
    suspend fun getAllLogsSync(): List<RuleExecutionLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: RuleExecutionLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<RuleExecutionLogEntity>)

    @Query("DELETE FROM rule_execution_logs WHERE ruleId = :ruleId")
    suspend fun deleteByRuleId(ruleId: Long)
}

@Dao
interface TransactionSplitDao {
    @Query("SELECT * FROM transaction_splits ORDER BY id ASC")
    fun getAllSplits(): Flow<List<TransactionSplitEntity>>

    @Query("SELECT * FROM transaction_splits ORDER BY id ASC")
    suspend fun getAllSplitsSync(): List<TransactionSplitEntity>

    @Query("SELECT * FROM transaction_splits WHERE parentTransactionId = :parentId ORDER BY id ASC")
    suspend fun getSplitsForTransactionSync(parentId: Long): List<TransactionSplitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(split: TransactionSplitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(splits: List<TransactionSplitEntity>)

    @Query("DELETE FROM transaction_splits WHERE parentTransactionId = :parentId")
    suspend fun deleteByParentTransactionId(parentId: Long)
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY name ASC")
    suspend fun getAllTagsSync(): List<TagEntity>

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun getTagByName(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tags: List<TagEntity>)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface TransactionTagDao {
    @Query("SELECT * FROM transaction_tags")
    fun getAllCrossRefs(): Flow<List<TransactionTagCrossRef>>

    @Query("SELECT * FROM transaction_tags")
    suspend fun getAllCrossRefsSync(): List<TransactionTagCrossRef>

    @Query("SELECT * FROM transaction_tags WHERE transactionId = :transactionId")
    suspend fun getTagsForTransactionSync(transactionId: Long): List<TransactionTagCrossRef>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(crossRef: TransactionTagCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(crossRefs: List<TransactionTagCrossRef>)

    @Query("DELETE FROM transaction_tags WHERE transactionId = :transactionId")
    suspend fun deleteByTransactionId(transactionId: Long)
}

@Dao
interface MerchantRuleDao {
    @Query("SELECT * FROM merchant_rules ORDER BY priority ASC, id ASC")
    fun getAllMerchantRules(): Flow<List<MerchantRuleEntity>>

    @Query("SELECT * FROM merchant_rules ORDER BY priority ASC, id ASC")
    suspend fun getAllMerchantRulesSync(): List<MerchantRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: MerchantRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<MerchantRuleEntity>)

    @Query("DELETE FROM merchant_rules WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ReceiptRecordDao {
    @Query("SELECT * FROM receipt_records ORDER BY receiptDateMillis DESC, id DESC")
    fun getAllReceipts(): Flow<List<ReceiptRecordEntity>>

    @Query("SELECT * FROM receipt_records ORDER BY receiptDateMillis DESC, id DESC")
    suspend fun getAllReceiptsSync(): List<ReceiptRecordEntity>

    @Query("SELECT * FROM receipt_records WHERE id = :id LIMIT 1")
    suspend fun getReceiptById(id: Long): ReceiptRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(receipt: ReceiptRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(receipts: List<ReceiptRecordEntity>)

    @Query("DELETE FROM receipt_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SplitBillDao {
    @Query("SELECT * FROM split_bills ORDER BY createdAtMillis DESC, id DESC")
    fun getAllSplitBills(): Flow<List<SplitBillEntity>>

    @Query("SELECT * FROM split_bills ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getAllSplitBillsSync(): List<SplitBillEntity>

    @Query("SELECT * FROM split_bills WHERE id = :id LIMIT 1")
    suspend fun getSplitBillById(id: Long): SplitBillEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bill: SplitBillEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(bills: List<SplitBillEntity>)

    @Update
    suspend fun update(bill: SplitBillEntity)

    @Query("DELETE FROM split_bills WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SplitParticipantDao {
    @Query("SELECT * FROM split_participants ORDER BY id ASC")
    fun getAllParticipants(): Flow<List<SplitParticipantEntity>>

    @Query("SELECT * FROM split_participants ORDER BY id ASC")
    suspend fun getAllParticipantsSync(): List<SplitParticipantEntity>

    @Query("SELECT * FROM split_participants WHERE splitBillId = :splitBillId ORDER BY id ASC")
    suspend fun getParticipantsForBillSync(splitBillId: Long): List<SplitParticipantEntity>

    @Query("SELECT * FROM split_participants WHERE id = :id LIMIT 1")
    suspend fun getParticipantById(id: Long): SplitParticipantEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(participant: SplitParticipantEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(participants: List<SplitParticipantEntity>)

    @Update
    suspend fun update(participant: SplitParticipantEntity)

    @Query("DELETE FROM split_participants WHERE splitBillId = :splitBillId")
    suspend fun deleteBySplitBillId(splitBillId: Long)
}

@Dao
interface DebtProfileDao {
    @Query("SELECT * FROM debt_profiles ORDER BY id ASC")
    fun getAllDebtProfiles(): Flow<List<DebtProfileEntity>>

    @Query("SELECT * FROM debt_profiles ORDER BY id ASC")
    suspend fun getAllDebtProfilesSync(): List<DebtProfileEntity>

    @Query("SELECT * FROM debt_profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DebtProfileEntity?

    @Query("SELECT * FROM debt_profiles WHERE accountId = :accountId LIMIT 1")
    suspend fun getByAccountId(accountId: Long): DebtProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: DebtProfileEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(profiles: List<DebtProfileEntity>)

    @Update
    suspend fun update(profile: DebtProfileEntity)

    @Query("DELETE FROM debt_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface DebtInstallmentDao {
    @Query("SELECT * FROM debt_installments ORDER BY dueDateMillis ASC, installmentNumber ASC")
    fun getAllInstallments(): Flow<List<DebtInstallmentEntity>>

    @Query("SELECT * FROM debt_installments ORDER BY dueDateMillis ASC, installmentNumber ASC")
    suspend fun getAllInstallmentsSync(): List<DebtInstallmentEntity>

    @Query("SELECT * FROM debt_installments WHERE debtProfileId = :debtProfileId ORDER BY installmentNumber ASC")
    suspend fun getByDebtProfileSync(debtProfileId: Long): List<DebtInstallmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(installment: DebtInstallmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(installments: List<DebtInstallmentEntity>)

    @Update
    suspend fun update(installment: DebtInstallmentEntity)

    @Query("DELETE FROM debt_installments WHERE debtProfileId = :debtProfileId")
    suspend fun deleteByDebtProfileId(debtProfileId: Long)
}

@Dao
interface DebtPaymentDao {
    @Query("SELECT * FROM debt_payments ORDER BY paidAtMillis DESC, id DESC")
    fun getAllDebtPayments(): Flow<List<DebtPaymentEntity>>

    @Query("SELECT * FROM debt_payments ORDER BY paidAtMillis DESC, id DESC")
    suspend fun getAllDebtPaymentsSync(): List<DebtPaymentEntity>

    @Query("SELECT * FROM debt_payments WHERE debtProfileId = :debtProfileId ORDER BY paidAtMillis DESC, id DESC")
    suspend fun getByDebtProfileSync(debtProfileId: Long): List<DebtPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: DebtPaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<DebtPaymentEntity>)

    @Query("DELETE FROM debt_payments WHERE debtProfileId = :debtProfileId")
    suspend fun deleteByDebtProfileId(debtProfileId: Long)
}

@Dao
interface GoalMilestoneDao {
    @Query("SELECT * FROM goal_milestones ORDER BY targetAmount ASC, id ASC")
    fun getAllMilestones(): Flow<List<GoalMilestoneEntity>>

    @Query("SELECT * FROM goal_milestones ORDER BY targetAmount ASC, id ASC")
    suspend fun getAllMilestonesSync(): List<GoalMilestoneEntity>

    @Query("SELECT * FROM goal_milestones WHERE goalId = :goalId ORDER BY targetAmount ASC, id ASC")
    suspend fun getByGoalIdSync(goalId: Long): List<GoalMilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(milestone: GoalMilestoneEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(milestones: List<GoalMilestoneEntity>)

    @Update
    suspend fun update(milestone: GoalMilestoneEntity)

    @Query("DELETE FROM goal_milestones WHERE goalId = :goalId")
    suspend fun deleteByGoalId(goalId: Long)
}

@Dao
interface TargetAllocationDao {
    @Query("SELECT * FROM target_allocations ORDER BY assetClassKey ASC")
    fun getAllTargets(): Flow<List<TargetAllocationEntity>>

    @Query("SELECT * FROM target_allocations ORDER BY assetClassKey ASC")
    suspend fun getAllTargetsSync(): List<TargetAllocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(target: TargetAllocationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(targets: List<TargetAllocationEntity>)

    @Query("DELETE FROM target_allocations WHERE assetClassKey = :assetClassKey")
    suspend fun deleteByClassKey(assetClassKey: String)
}

@Dao
interface CorporateActionDao {
    @Query("SELECT * FROM corporate_actions ORDER BY paymentDateMillis ASC, id ASC")
    fun getAllActions(): Flow<List<CorporateActionEntity>>

    @Query("SELECT * FROM corporate_actions ORDER BY paymentDateMillis ASC, id ASC")
    suspend fun getAllActionsSync(): List<CorporateActionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(action: CorporateActionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(actions: List<CorporateActionEntity>)

    @Update
    suspend fun update(action: CorporateActionEntity)

    @Query("DELETE FROM corporate_actions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface InvestmentJournalDao {
    @Query("SELECT * FROM investment_journal_entries ORDER BY createdAtMillis DESC, id DESC")
    fun getAllEntries(): Flow<List<InvestmentJournalEntryEntity>>

    @Query("SELECT * FROM investment_journal_entries ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getAllEntriesSync(): List<InvestmentJournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: InvestmentJournalEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<InvestmentJournalEntryEntity>)

    @Update
    suspend fun update(entry: InvestmentJournalEntryEntity)

    @Query("DELETE FROM investment_journal_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FxRateDao {
    @Query("SELECT * FROM fx_rates ORDER BY effectiveAtMillis DESC, id DESC")
    fun getAllRates(): Flow<List<FxRateEntity>>

    @Query("SELECT * FROM fx_rates ORDER BY effectiveAtMillis DESC, id DESC")
    suspend fun getAllRatesSync(): List<FxRateEntity>

    @Query(
        """
        SELECT * FROM fx_rates
        WHERE sourceCurrency = :source AND targetCurrency = :target AND effectiveAtMillis <= :asOfMillis
        ORDER BY effectiveAtMillis DESC, updatedAtMillis DESC, id DESC
        LIMIT 1
        """
    )
    suspend fun getLatestRateAsOf(source: String, target: String, asOfMillis: Long): FxRateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rate: FxRateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rates: List<FxRateEntity>)

    @Query("DELETE FROM fx_rates WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SecurityEventDao {
    @Query("SELECT * FROM security_events ORDER BY timestampMillis DESC, id DESC")
    fun getAllEvents(): Flow<List<SecurityEventEntity>>

    @Query("SELECT * FROM security_events ORDER BY timestampMillis DESC, id DESC")
    suspend fun getAllEventsSync(): List<SecurityEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: SecurityEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<SecurityEventEntity>)

    @Query("DELETE FROM security_events WHERE timestampMillis < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)
}
