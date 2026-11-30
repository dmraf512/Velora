package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.AccountType
import com.example.data.model.AssetType
import com.example.data.model.BillCategory
import com.example.data.model.BillRecurrence
import com.example.data.model.BillStatus
import com.example.data.model.BudgetPeriodType
import com.example.data.model.CategoryGroup
import com.example.data.model.ContributionCadence
import com.example.data.model.CorporateActionType
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.FxRateSource
import com.example.data.model.GoalCategory
import com.example.data.model.GoalContributionType
import com.example.data.model.GoalStatus
import com.example.data.model.InstallmentStatus
import com.example.data.model.InvestmentAction
import com.example.data.model.MutualFundType
import com.example.data.model.RecurringExecutionStatus
import com.example.data.model.RecurringScheduleType
import com.example.data.model.RuleExecutionStatus
import com.example.data.model.SecurityEventType
import com.example.data.model.SnapshotSource
import com.example.data.model.TransactionType
import com.example.data.model.WhatIfScenarioType

class Converters {
    @TypeConverter fun fromAccountType(value: AccountType): String = value.name
    @TypeConverter fun toAccountType(value: String): AccountType = enumValueOf(value)

    @TypeConverter fun fromTransactionType(value: TransactionType): String = value.name
    @TypeConverter fun toTransactionType(value: String): TransactionType = enumValueOf(value)

    @TypeConverter fun fromAssetType(value: AssetType): String = value.name
    @TypeConverter fun toAssetType(value: String): AssetType = enumValueOf(value)

    @TypeConverter fun fromInvestmentAction(value: InvestmentAction): String = value.name
    @TypeConverter fun toInvestmentAction(value: String): InvestmentAction = enumValueOf(value)

    @TypeConverter fun fromMutualFundType(value: MutualFundType): String = value.name
    @TypeConverter fun toMutualFundType(value: String): MutualFundType = enumValueOf(value)

    @TypeConverter fun fromCategoryGroup(value: CategoryGroup): String = value.name
    @TypeConverter fun toCategoryGroup(value: String): CategoryGroup = enumValueOf(value)

    @TypeConverter fun fromSnapshotSource(value: SnapshotSource): String = value.name
    @TypeConverter fun toSnapshotSource(value: String): SnapshotSource = enumValueOf(value)

    @TypeConverter fun fromBillCategory(value: BillCategory): String = value.name
    @TypeConverter fun toBillCategory(value: String): BillCategory = enumValueOf(value)

    @TypeConverter fun fromBillRecurrence(value: BillRecurrence): String = value.name
    @TypeConverter fun toBillRecurrence(value: String): BillRecurrence = enumValueOf(value)

    @TypeConverter fun fromBillStatus(value: BillStatus): String = value.name
    @TypeConverter fun toBillStatus(value: String): BillStatus = enumValueOf(value)

    @TypeConverter fun fromGoalCategory(value: GoalCategory): String = value.name
    @TypeConverter fun toGoalCategory(value: String): GoalCategory = enumValueOf(value)

    @TypeConverter fun fromGoalStatus(value: GoalStatus): String = value.name
    @TypeConverter fun toGoalStatus(value: String): GoalStatus = enumValueOf(value)

    @TypeConverter fun fromGoalContributionType(value: GoalContributionType): String = value.name
    @TypeConverter fun toGoalContributionType(value: String): GoalContributionType = enumValueOf(value)

    @TypeConverter fun fromContributionCadence(value: ContributionCadence): String = value.name
    @TypeConverter fun toContributionCadence(value: String): ContributionCadence = enumValueOf(value)

    @TypeConverter fun fromWhatIfScenarioType(value: WhatIfScenarioType): String = value.name
    @TypeConverter fun toWhatIfScenarioType(value: String): WhatIfScenarioType = enumValueOf(value)

    @TypeConverter fun fromBudgetPeriodType(value: BudgetPeriodType): String = value.name
    @TypeConverter fun toBudgetPeriodType(value: String): BudgetPeriodType = enumValueOf(value)

    @TypeConverter fun fromRecurringScheduleType(value: RecurringScheduleType): String = value.name
    @TypeConverter fun toRecurringScheduleType(value: String): RecurringScheduleType = enumValueOf(value)

    @TypeConverter fun fromRecurringExecutionStatus(value: RecurringExecutionStatus): String = value.name
    @TypeConverter fun toRecurringExecutionStatus(value: String): RecurringExecutionStatus = enumValueOf(value)

    @TypeConverter fun fromRuleExecutionStatus(value: RuleExecutionStatus): String = value.name
    @TypeConverter fun toRuleExecutionStatus(value: String): RuleExecutionStatus = enumValueOf(value)

    @TypeConverter fun fromDebtKind(value: DebtKind): String = value.name
    @TypeConverter fun toDebtKind(value: String): DebtKind = enumValueOf(value)

    @TypeConverter fun fromDebtStatus(value: DebtStatus): String = value.name
    @TypeConverter fun toDebtStatus(value: String): DebtStatus = enumValueOf(value)

    @TypeConverter fun fromInstallmentStatus(value: InstallmentStatus): String = value.name
    @TypeConverter fun toInstallmentStatus(value: String): InstallmentStatus = enumValueOf(value)

    @TypeConverter fun fromCorporateActionType(value: CorporateActionType): String = value.name
    @TypeConverter fun toCorporateActionType(value: String): CorporateActionType = enumValueOf(value)

    @TypeConverter fun fromSecurityEventType(value: SecurityEventType): String = value.name
    @TypeConverter fun toSecurityEventType(value: String): SecurityEventType = enumValueOf(value)

    @TypeConverter fun fromFxRateSource(value: FxRateSource): String = value.name
    @TypeConverter fun toFxRateSource(value: String): FxRateSource = enumValueOf(value)
}
