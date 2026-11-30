package com.example.data.model

enum class AccountType {
    BANK,
    CASH,
    EWALLET,
    LIABILITY
}

enum class TransactionType {
    INCOME,
    EXPENSE,
    TRANSFER,
    DEBT_PAYMENT,
    INVESTMENT_BUY,
    INVESTMENT_SELL
}

enum class AssetType {
    STOCK,
    MUTUAL_FUND
}

enum class InvestmentAction {
    BUY,
    SELL,
    DIVIDEND_CASH,
    DIVIDEND_REINVESTMENT,
    SWITCH_OUT,
    SWITCH_IN,
    SWITCH_REVERSAL
}

enum class SnapshotSource {
    MANUAL,
    YAHOO_FINANCE,
    TRANSACTION,
    COMMUNITY_FEED,
    CUSTOM_URL,
    CSV_IMPORT
}

enum class MutualFundType {
    MONEY_MARKET,
    FIXED_INCOME,
    EQUITY,
    BALANCED,
    INDEX,
    SHARIA
}

enum class MutualFundSyncStatus {
    SUCCESS,
    DELAYED_NAV,
    SOURCE_CONFLICT,
    FUND_NOT_FOUND,
    NAV_NOT_FOUND,
    FUND_NOT_SUPPORTED,
    INVALID_MAPPING,
    PRODUCT_NOT_MAPPED,
    PROVIDER_ID_MISSING,
    NETWORK_ERROR,
    PROVIDER_ERROR,
    HTTP_ERROR,
    PARSE_ERROR,
    RESPONSE_PARSE_ERROR,
    INVALID_NAV,
    STALE_DATA
}

enum class CategoryGroup {
    NEEDS,
    WANTS,
    OTHER,
    INCOME
}

enum class AppTheme {
    DARK,
    LIGHT
}

enum class AppLanguage {
    ID,
    EN
}

enum class BillCategory {
    ELECTRICITY,
    INTERNET,
    WATER,
    PHONE,
    SUBSCRIPTION,
    CREDIT_CARD,
    PAYLATER,
    OTHER
}

enum class BillRecurrence {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
    CUSTOM_DAYS
}

enum class BillStatus {
    ACTIVE,
    PAUSED,
    COMPLETED
}

enum class GoalCategory {
    EMERGENCY_FUND,
    LAPTOP,
    VACATION,
    EDUCATION,
    PERSONAL,
    CUSTOM
}

enum class GoalStatus {
    ACTIVE,
    PAUSED,
    COMPLETED
}

enum class GoalContributionType {
    VIRTUAL_ALLOCATION,
    LINKED_TRANSFER,
    WITHDRAWAL
}

enum class ContributionCadence {
    NONE,
    WEEKLY,
    MONTHLY
}

enum class WhatIfScenarioType {
    PURCHASE,
    EXPENSE_CUT,
    SAVINGS_BOOST,
    DEBT_PAYOFF,
    ALLOCATION_SHIFT,
    MARKET_SHOCK,
    INCOME_SHIFT
}

enum class CashFlowHorizon(val days: Int) {
    DAYS_7(7),
    DAYS_30(30),
    DAYS_90(90),
    DAYS_365(365)
}

enum class BudgetPeriodType {
    WEEKLY,
    MONTHLY
}

enum class RecurringScheduleType {
    INCOME,
    EXPENSE,
    TRANSFER,
    DEBT_PAYMENT
}

enum class RecurringExecutionStatus {
    SUCCESS,
    FAILED,
    SKIPPED,
    PENDING
}

enum class RuleExecutionStatus {
    APPLIED,
    SKIPPED_CONFLICT,
    PREVIEW
}

enum class DebtKind {
    CREDIT_CARD,
    PAYLATER,
    PERSONAL_LOAN,
    MORTGAGE
}

enum class DebtStatus {
    ACTIVE,
    PAID_OFF,
    OVERDUE
}

enum class InstallmentStatus {
    UPCOMING,
    DUE_SOON,
    PARTIAL,
    OVERDUE,
    PAID
}

enum class CorporateActionType {
    CASH_DIVIDEND,
    REINVESTED_DISTRIBUTION,
    STOCK_SPLIT,
    REVERSE_SPLIT,
    RIGHTS_ISSUE,
    BONUS_SHARES,
    OTHER
}

enum class SecurityEventType {
    PIN_SETUP,
    PIN_DISABLED,
    PIN_UNLOCK_SUCCESS,
    PIN_UNLOCK_FAIL,
    BIOMETRIC_TOGGLE,
    BIOMETRIC_UNLOCK_SUCCESS,
    BIOMETRIC_UNLOCK_FAIL,
    AUTO_LOCK_TRIGGERED,
    BACKUP_EXPORT,
    BACKUP_RESTORE,
    RECONCILIATION_POSTED,
    RULE_UPDATED,
    PRIVACY_TOGGLED,
    AUTO_LOCK_TIMEOUT_CHANGED
}

enum class FxRateSource {
    IDENTITY,
    MANUAL,
    TX_OBSERVED,
    CSV_IMPORTED,
    INVERSE_DERIVED
}
