package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "recurring_executions",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["billId", "cycleDueDateMillis"]),
        Index(value = ["attemptedAtMillis"])
    ]
)
data class RecurringExecutionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val billId: Long,
    val cycleDueDateMillis: Long,
    val executionStatus: RecurringExecutionStatus,
    val attemptedAtMillis: Long,
    val linkedTransactionId: Long? = null,
    val titleSnapshot: String,
    val amountSnapshot: Long,
    val accountIdSnapshot: Long? = null,
    val categoryIdSnapshot: Long? = null,
    val failureReason: String? = null,
    val retryCount: Int = 0,
    val workerRunId: String? = null,
    val triggerSource: String = "WORKER"
)

@Entity(
    tableName = "recurring_cycle_locks",
    primaryKeys = ["billId", "cycleDueDateMillis"]
)
data class RecurringCycleLockEntity(
    val billId: Long,
    val cycleDueDateMillis: Long,
    val status: RecurringExecutionStatus,
    val lockedAtMillis: Long,
    val executionUuid: String
)

@Entity(
    tableName = "recurring_occurrence_overrides",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["billId", "cycleDueDateMillis"], unique = true)
    ]
)
data class RecurringOccurrenceOverrideEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val billId: Long,
    val cycleDueDateMillis: Long,
    val overrideTitle: String? = null,
    val overrideAmount: Long? = null,
    val overrideAccountId: Long? = null,
    val overrideToAccountId: Long? = null,
    val overrideCategoryId: Long? = null,
    val overrideDueDateMillis: Long? = null,
    val isSkipped: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transaction_rules",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["priority"])
    ]
)
data class TransactionRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val priority: Int = 100,
    val isEnabled: Boolean = true,
    val conditionsJson: String,
    val actionsJson: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "rule_execution_logs",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["ruleId"]),
        Index(value = ["transactionId"]),
        Index(value = ["executedAtMillis"])
    ]
)
data class RuleExecutionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val ruleId: Long,
    val ruleNameSnapshot: String,
    val transactionId: Long? = null,
    val matchedFieldsJson: String,
    val appliedActionsJson: String,
    val status: RuleExecutionStatus,
    val conflictNote: String? = null,
    val executedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transaction_splits",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["parentTransactionId"]),
        Index(value = ["categoryId"])
    ]
)
data class TransactionSplitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val parentTransactionId: Long,
    val categoryId: Long? = null,
    val amount: Long,
    val percentage: Double? = null,
    val notes: String? = null
)

@Entity(
    tableName = "tags",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["name"], unique = true)
    ]
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: String = "#22D3EE",
    val isTaxDeductible: Boolean = false
)

@Entity(
    tableName = "transaction_tags",
    primaryKeys = ["transactionId", "tagId"],
    indices = [Index(value = ["tagId"])]
)
data class TransactionTagCrossRef(
    val transactionId: Long,
    val tagId: Long
)

@Entity(
    tableName = "merchant_rules",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["priority"])
    ]
)
data class MerchantRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val matchPattern: String,
    val normalizedMerchant: String,
    val defaultCategoryId: Long? = null,
    val defaultTagIdsCsv: String = "",
    val priority: Int = 100
)

@Entity(
    tableName = "receipt_records",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["receiptDateMillis"])
    ]
)
data class ReceiptRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val merchantRaw: String,
    val merchantNormalized: String? = null,
    val receiptDateMillis: Long,
    val subtotal: Long,
    val taxAmount: Long = 0L,
    val serviceCharge: Long = 0L,
    val totalAmount: Long,
    val currencyCode: String = "IDR",
    val lineItemsJson: String = "[]",
    val ocrRawText: String = "",
    val confidenceScore: Double = 0.0,
    val imageUriString: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "split_bills",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["linkedTransactionId"])
    ]
)
data class SplitBillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val title: String,
    val linkedTransactionId: Long? = null,
    val totalAmount: Long,
    val ownShareAmount: Long,
    val currencyCode: String = "IDR",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isFullySettled: Boolean = false
)

@Entity(
    tableName = "split_participants",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["splitBillId"])
    ]
)
data class SplitParticipantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val splitBillId: Long,
    val participantName: String,
    val shareAmount: Long,
    val isSettled: Boolean = false,
    val settledAmount: Long = 0L,
    val settledAtMillis: Long? = null,
    val settlementTransactionId: Long? = null
)

@Entity(
    tableName = "debt_profiles",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["accountId"], unique = true)
    ]
)
data class DebtProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val accountId: Long,
    val debtKind: DebtKind = DebtKind.CREDIT_CARD,
    val lenderName: String = "",
    val originalPrincipal: Long = 0L,
    val outstandingPrincipal: Long = 0L,
    val interestRateApr: Double = 0.0,
    val totalAccruedInterest: Long = 0L,
    val totalFeesCharged: Long = 0L,
    val creditLimit: Long = 0L,
    val minimumPayment: Long = 0L,
    val statementDay: Int = 1,
    val dueDay: Int = 20,
    val totalInstallmentsCount: Int = 1,
    val remainingInstallmentsCount: Int = 1,
    val debtStatus: DebtStatus = DebtStatus.ACTIVE,
    val nextDueDateMillis: Long? = null,
    val notes: String? = null,
    val lastSyncedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "debt_installments",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["debtProfileId"]),
        Index(value = ["dueDateMillis"])
    ]
)
data class DebtInstallmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val debtProfileId: Long,
    val installmentNumber: Int,
    val dueDateMillis: Long,
    val principalDue: Long,
    val interestDue: Long = 0L,
    val feeDue: Long = 0L,
    val totalDue: Long,
    val paidAmount: Long = 0L,
    val installmentStatus: InstallmentStatus = InstallmentStatus.UPCOMING
)

@Entity(
    tableName = "debt_payments",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["debtProfileId"]),
        Index(value = ["linkedTransactionId"]),
        Index(value = ["paidAtMillis"])
    ]
)
data class DebtPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val debtProfileId: Long,
    val installmentId: Long? = null,
    val linkedTransactionId: Long? = null,
    val principalPaid: Long,
    val interestPaid: Long = 0L,
    val feePaid: Long = 0L,
    val totalPaid: Long,
    val paidAtMillis: Long,
    val notes: String? = null
)

@Entity(
    tableName = "goal_milestones",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["goalId"])
    ]
)
data class GoalMilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val goalId: Long,
    val title: String,
    val targetAmount: Long,
    val isReached: Boolean = false,
    val reachedAtMillis: Long? = null
)

@Entity(
    tableName = "target_allocations",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["assetClassKey"], unique = true)
    ]
)
data class TargetAllocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val assetClassKey: String,
    val targetPercent: Double,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "corporate_actions",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["assetKey"]),
        Index(value = ["exDateMillis"]),
        Index(value = ["paymentDateMillis"])
    ]
)
data class CorporateActionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val assetType: AssetType,
    val assetId: Long? = null,
    val assetKey: String,
    val actionType: CorporateActionType,
    val title: String,
    val cumDateMillis: Long? = null,
    val exDateMillis: Long? = null,
    val recordDateMillis: Long? = null,
    val paymentDateMillis: Long,
    val valueOrRatio: Double = 0.0,
    val currencyCode: String = "IDR",
    val notes: String? = null
)

@Entity(
    tableName = "investment_journal_entries",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["assetKey"]),
        Index(value = ["createdAtMillis"])
    ]
)
data class InvestmentJournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val assetType: AssetType,
    val assetId: Long? = null,
    val assetKey: String,
    val linkedLedgerId: Long? = null,
    val thesis: String,
    val convictionScore: Int = 3,
    val emotionTag: String = "DISCIPLINED",
    val catalyst: String = "",
    val targetPriceOrNav: Double? = null,
    val exitPlan: String = "",
    val outcomeLesson: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "fx_rates",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["sourceCurrency", "targetCurrency", "effectiveAtMillis"], unique = true),
        Index(value = ["sourceCurrency", "targetCurrency", "updatedAtMillis"])
    ]
)
data class FxRateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val sourceCurrency: String,
    val targetCurrency: String,
    val rate: Double,
    val effectiveAtMillis: Long,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val rateSource: FxRateSource = FxRateSource.MANUAL,
    val isVerified: Boolean = true
)

@Entity(
    tableName = "security_events",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["timestampMillis"])
    ]
)
data class SecurityEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val eventType: SecurityEventType,
    val detail: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isSuccess: Boolean = true
)
