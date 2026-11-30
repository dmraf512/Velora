package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "accounts",
    indices = [Index(value = ["uuid"], unique = true)]
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val type: AccountType,
    val initialBalance: Long = 0L,
    val currentBalance: Long = 0L,
    val colorHex: String = "#D4AF37",
    val accountNumber: String = "",
    val isArchived: Boolean = false,
    val isDeleted: Boolean = false,
    val currencyCode: String = "IDR"
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["accountId"]),
        Index(value = ["toAccountId"]),
        Index(value = ["categoryId"]),
        Index(value = ["dateMillis"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val title: String,
    val amount: Long,
    val dateMillis: Long,
    val type: TransactionType,
    val accountId: Long,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val notes: String? = null,
    val linkedInvestmentTxId: Long? = null,
    val originalCurrency: String = "IDR",
    val originalAmount: Long = amount,
    val baseCurrencyAtTx: String = "IDR",
    val fxRateToBaseApplied: Double? = 1.0,
    val fxRateSourceAtTx: String = "IDENTITY",
    val merchantNormalized: String? = null,
    val receiptId: Long? = null,
    val splitBillId: Long? = null,
    val isReconciliationAdjustment: Boolean = false,
    val reconciliationBatchUuid: String? = null,
    val ruleAppliedId: Long? = null
)

@Entity(
    tableName = "investment_transactions",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["assetId"]),
        Index(value = ["dateMillis"]),
        Index(value = ["switchGroupUuid"])
    ]
)
data class InvestmentTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val assetType: AssetType,
    val assetId: Long,
    val tickerOrName: String,
    val actionType: InvestmentAction,
    val unitsOrLots: Double,
    val pricePerUnit: Long,
    val grossAmount: Long,
    val feeAmount: Long = 0L,
    val costBasisDeducted: Long? = null,
    val realizedProfitLoss: Long? = null,
    val dateMillis: Long,
    val sourceAccountId: Long,
    val notes: String? = null,
    val pricePerUnitDecimal: Double = 0.0,
    val grossAmountDecimal: Double = 0.0,
    val dividendPerShareDecimal: Double = 0.0,
    val eligibleShares: Long = 0L,
    val switchGroupUuid: String? = null,
    val linkedAssetId: Long? = null,
    val linkedAssetName: String? = null,
    val settlementStatus: String = "SETTLED",
    val estimatedUnitsOrLots: Double? = null,
    val estimatedPricePerUnitDecimal: Double? = null,
    val navValuationDateMillis: Long? = null,
    val settledAtMillis: Long? = null,
    val reversedAtMillis: Long? = null,
    val reversalOfLedgerId: Long? = null,
    val recordDateMillis: Long? = null,
    val eligibleUnitsSnapshot: Double? = null,
    val brokerTag: String? = null
) {
    fun effectivePricePerUnit(): Double =
        if (pricePerUnitDecimal > 0.0) pricePerUnitDecimal else pricePerUnit.toDouble()

    fun effectiveGrossAmount(): Double =
        if (grossAmountDecimal > 0.0) grossAmountDecimal else grossAmount.toDouble()

    fun isSettled(): Boolean = settlementStatus == "SETTLED"

    fun isSwitchRelated(): Boolean =
        actionType == InvestmentAction.SWITCH_OUT ||
            actionType == InvestmentAction.SWITCH_IN ||
            actionType == InvestmentAction.SWITCH_REVERSAL
}

@Entity(
    tableName = "stock_holdings",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["ticker"], unique = true)
    ]
)
data class StockHoldingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val ticker: String,
    val companyName: String,
    val totalLots: Int,
    val totalCostBasis: Long,
    val avgPricePerShare: Long,
    val currentMarketPrice: Long,
    val lastUpdatedMillis: Long,
    val realizedPnlTotal: Long = 0L,
    val totalDividendsReceived: Long = 0L,
    val logoFileName: String? = null,
    val exchange: String = "IDX",
    val brokerTag: String? = null
)

@Entity(
    tableName = "mutual_fund_holdings",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["fundName"], unique = true)
    ]
)
data class MutualFundHoldingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val fundName: String,
    val fundManager: String,
    val fundType: MutualFundType,
    val totalUnits: Double,
    val totalCostBasis: Long,
    val avgNav: Double,
    val currentNav: Double,
    val lastUpdatedMillis: Long,
    val realizedPnlTotal: Long = 0L,
    val totalDistributionsReinvested: Double = 0.0,
    val totalReinvestedUnits: Double = 0.0,
    val logoFileName: String? = null,
    val productCode: String? = null,
    val isinCode: String? = null,
    val externalProviderId: String? = null,
    val navSource: String = "MANUAL",
    val valuationDateMillis: Long = 0L,
    val lastSyncStatus: String = "MANUAL",
    val lastSyncMessage: String? = null,
    val currency: String = "IDR",
    val ojkName: String? = null,
    val brokerTag: String? = null,
    val providerSource: String? = null
)

@Entity(
    tableName = "market_price_snapshots",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["assetType", "assetKey", "recordedAtMillis"]),
        Index(value = ["assetType", "assetKey", "valuationDateMillis"])
    ]
)
data class MarketPriceSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val assetType: AssetType,
    val assetKey: String,
    val priceOrNav: Double,
    val recordedAtMillis: Long,
    val source: SnapshotSource = SnapshotSource.MANUAL,
    val valuationDateMillis: Long = 0L,
    val providerSource: String? = null
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["uuid"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val group: CategoryGroup,
    val iconName: String = "category",
    val colorHex: String = "#D4AF37"
)

@Entity(
    tableName = "budgets",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["categoryId", "periodType", "periodKey", "accountScopeKey"], unique = true)
    ]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val categoryId: Long,
    val monthYear: String,
    val limitAmount: Long,
    val periodType: BudgetPeriodType = BudgetPeriodType.MONTHLY,
    val periodKey: String = monthYear,
    val accountScopeKey: Long = -1L,
    val rolloverEnabled: Boolean = false,
    val carryoverAmount: Long = 0L,
    val alertThresholdsCsv: String = "50,75,90,100",
    val lastNotifiedThresholdPct: Int = 0
)

@Entity(
    tableName = "bills",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["dueDateMillis"]),
        Index(value = ["status"])
    ]
)
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val category: BillCategory,
    val amount: Long,
    val dueDateMillis: Long,
    val recurrence: BillRecurrence = BillRecurrence.MONTHLY,
    val customIntervalDays: Int = 30,
    val linkedAccountId: Long? = null,
    val reminderDaysBefore: Int = 3,
    val status: BillStatus = BillStatus.ACTIVE,
    val notes: String? = null,
    val lastPaidAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val scheduleType: RecurringScheduleType = RecurringScheduleType.EXPENSE,
    val categoryId: Long? = null,
    val toAccountId: Long? = null,
    val autoPostEnabled: Boolean = false,
    val effectiveFromMillis: Long = createdAtMillis,
    val lastSkippedAtMillis: Long? = null
)

@Entity(
    tableName = "bill_payments",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["billId"]),
        Index(value = ["billId", "cycleDueDateMillis"], unique = true)
    ]
)
data class BillPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val billId: Long,
    val paidAmount: Long,
    val paidAtMillis: Long,
    val cycleDueDateMillis: Long,
    val accountId: Long? = null,
    val linkedTransactionId: Long? = null,
    val notes: String? = null,
    val executionStatus: String = "PAID"
)

@Entity(
    tableName = "savings_goals",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["status"])
    ]
)
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val title: String,
    val category: GoalCategory,
    val targetAmount: Long,
    val currentSavedAmount: Long = 0L,
    val targetDateMillis: Long? = null,
    val plannedContributionAmount: Long? = null,
    val plannedCadence: ContributionCadence = ContributionCadence.MONTHLY,
    val linkedAccountId: Long? = null,
    val status: GoalStatus = GoalStatus.ACTIVE,
    val notes: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "goal_contributions",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["goalId"]),
        Index(value = ["contributedAtMillis"])
    ]
)
data class GoalContributionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val goalId: Long,
    val amount: Long,
    val contributedAtMillis: Long,
    val type: GoalContributionType = GoalContributionType.VIRTUAL_ALLOCATION,
    val fromAccountId: Long? = null,
    val toAccountId: Long? = null,
    val linkedTransactionId: Long? = null,
    val notes: String? = null
)

@Entity(
    tableName = "what_if_scenarios",
    indices = [
        Index(value = ["uuid"], unique = true),
        Index(value = ["updatedAtMillis"])
    ]
)
data class WhatIfScenarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val scenarioType: WhatIfScenarioType,
    val parametersJson: String,
    val notes: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
