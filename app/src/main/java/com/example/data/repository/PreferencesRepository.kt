package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore by preferencesDataStore(name = "velora_user_preferences")

object DashboardWidgetDefaults {
    const val WIDGET_NET_WORTH = "net_worth"
    const val WIDGET_SAFE_TO_SPEND = "safe_to_spend"
    const val WIDGET_ACCOUNTS = "accounts"
    const val WIDGET_CASH_FLOW_MINI = "cash_flow_mini"
    const val WIDGET_BUDGET_PULSE = "budget_pulse"
    const val WIDGET_UPCOMING_BILLS = "upcoming_bills"
    const val WIDGET_GOALS_PROGRESS = "goals_progress"
    const val WIDGET_RECENT_TX = "recent_transactions"

    val DEFAULT_ORDER = listOf(
        WIDGET_NET_WORTH,
        WIDGET_SAFE_TO_SPEND,
        WIDGET_ACCOUNTS,
        WIDGET_CASH_FLOW_MINI,
        WIDGET_BUDGET_PULSE,
        WIDGET_UPCOMING_BILLS,
        WIDGET_GOALS_PROGRESS,
        WIDGET_RECENT_TX
    )
}

class PreferencesRepository(private val context: Context) {
    private val THEME_KEY = stringPreferencesKey("app_theme")
    private val LANGUAGE_KEY = stringPreferencesKey("app_language")
    private val HIDE_BALANCE_KEY = booleanPreferencesKey("hide_balance")
    private val ONBOARDING_COMPLETED_KEY = booleanPreferencesKey("onboarding_completed")
    private val MARKET_SYNC_ENABLED_KEY = booleanPreferencesKey("market_sync_enabled")
    private val LAST_SYNC_MILLIS_KEY = longPreferencesKey("last_market_sync_millis")
    private val LAST_SYNC_STATUS_KEY = stringPreferencesKey("last_market_sync_status")
    private val LAST_SYNC_MESSAGE_KEY = stringPreferencesKey("last_market_sync_message")
    private val BILL_REMINDERS_ENABLED_KEY = booleanPreferencesKey("bill_reminders_enabled")
    private val AI_ASSISTANT_ENABLED_KEY = booleanPreferencesKey("ai_assistant_enabled")
    private val CUSTOM_NAV_FEED_URL_KEY = stringPreferencesKey("custom_nav_feed_url")
    private val CASH_FLOW_SAFETY_BUFFER_KEY = longPreferencesKey("cash_flow_safety_buffer")
    private val LAST_FUND_SYNC_MILLIS_KEY = longPreferencesKey("last_fund_sync_millis")
    private val LAST_FUND_SYNC_STATUS_KEY = stringPreferencesKey("last_fund_sync_status")
    private val LAST_FUND_SYNC_MESSAGE_KEY = stringPreferencesKey("last_fund_sync_message")

    // VELORA 2.0.0 preferences
    private val BASE_DISPLAY_CURRENCY_KEY = stringPreferencesKey("base_display_currency")
    private val DASHBOARD_WIDGETS_CONFIG_KEY = stringPreferencesKey("dashboard_widgets_config")
    private val EMERGENCY_FUND_MONTHS_KEY = intPreferencesKey("emergency_fund_target_months")
    private val AUTO_BACKUP_REMINDER_KEY = booleanPreferencesKey("auto_backup_enabled")
    private val LAST_BACKUP_MILLIS_KEY = longPreferencesKey("last_backup_millis")
    private val BUDGET_ALERTS_ENABLED_KEY = booleanPreferencesKey("budget_alerts_enabled")
    private val AUTO_POST_RECURRING_KEY = booleanPreferencesKey("auto_post_recurring_enabled")

    val themeFlow: Flow<AppTheme> = context.userPrefsDataStore.data.map { prefs ->
        val name = prefs[THEME_KEY] ?: AppTheme.DARK.name
        runCatching { AppTheme.valueOf(name) }.getOrDefault(AppTheme.DARK)
    }

    val languageFlow: Flow<AppLanguage> = context.userPrefsDataStore.data.map { prefs ->
        val name = prefs[LANGUAGE_KEY] ?: AppLanguage.ID.name
        runCatching { AppLanguage.valueOf(name) }.getOrDefault(AppLanguage.ID)
    }

    val hideBalanceFlow: Flow<Boolean> = context.userPrefsDataStore.data.map { prefs ->
        prefs[HIDE_BALANCE_KEY] ?: false
    }

    val onboardingCompletedFlow: Flow<Boolean> = context.userPrefsDataStore.data.map { prefs ->
        prefs[ONBOARDING_COMPLETED_KEY] ?: false
    }

    val marketSyncEnabledFlow: Flow<Boolean> = context.userPrefsDataStore.data.map { prefs ->
        prefs[MARKET_SYNC_ENABLED_KEY] ?: true
    }

    val lastMarketSyncMillisFlow: Flow<Long> = context.userPrefsDataStore.data.map { prefs ->
        prefs[LAST_SYNC_MILLIS_KEY] ?: 0L
    }

    val lastMarketSyncStatusFlow: Flow<String> = context.userPrefsDataStore.data.map { prefs ->
        prefs[LAST_SYNC_STATUS_KEY] ?: "MANUAL"
    }

    val lastMarketSyncMessageFlow: Flow<String> = context.userPrefsDataStore.data.map { prefs ->
        prefs[LAST_SYNC_MESSAGE_KEY] ?: ""
    }

    val billRemindersEnabledFlow: Flow<Boolean> = context.userPrefsDataStore.data.map { prefs ->
        prefs[BILL_REMINDERS_ENABLED_KEY] ?: true
    }

    val aiAssistantEnabledFlow: Flow<Boolean> = context.userPrefsDataStore.data.map { prefs ->
        prefs[AI_ASSISTANT_ENABLED_KEY] ?: false
    }

    val customNavFeedUrlFlow: Flow<String> = context.userPrefsDataStore.data.map { prefs ->
        prefs[CUSTOM_NAV_FEED_URL_KEY] ?: ""
    }

    val cashFlowSafetyBufferFlow: Flow<Long> = context.userPrefsDataStore.data.map { prefs ->
        prefs[CASH_FLOW_SAFETY_BUFFER_KEY] ?: 0L
    }

    val lastFundSyncMillisFlow: Flow<Long> = context.userPrefsDataStore.data.map { prefs ->
        prefs[LAST_FUND_SYNC_MILLIS_KEY] ?: 0L
    }

    val lastFundSyncStatusFlow: Flow<String> = context.userPrefsDataStore.data.map { prefs ->
        prefs[LAST_FUND_SYNC_STATUS_KEY] ?: "MANUAL"
    }

    val lastFundSyncMessageFlow: Flow<String> = context.userPrefsDataStore.data.map { prefs ->
        prefs[LAST_FUND_SYNC_MESSAGE_KEY] ?: ""
    }

    val baseDisplayCurrencyFlow: Flow<String> = context.userPrefsDataStore.data.map { prefs ->
        prefs[BASE_DISPLAY_CURRENCY_KEY]?.ifBlank { "IDR" } ?: "IDR"
    }

    val dashboardWidgetsConfigFlow: Flow<String> = context.userPrefsDataStore.data.map { prefs ->
        prefs[DASHBOARD_WIDGETS_CONFIG_KEY].orEmpty()
    }

    val emergencyFundMonthsFlow: Flow<Int> = context.userPrefsDataStore.data.map { prefs ->
        (prefs[EMERGENCY_FUND_MONTHS_KEY] ?: 6).coerceIn(1, 24)
    }

    val autoBackupReminderEnabledFlow: Flow<Boolean> = context.userPrefsDataStore.data.map { prefs ->
        prefs[AUTO_BACKUP_REMINDER_KEY] ?: false
    }

    val lastBackupMillisFlow: Flow<Long> = context.userPrefsDataStore.data.map { prefs ->
        prefs[LAST_BACKUP_MILLIS_KEY] ?: 0L
    }

    val budgetAlertsEnabledFlow: Flow<Boolean> = context.userPrefsDataStore.data.map { prefs ->
        prefs[BUDGET_ALERTS_ENABLED_KEY] ?: true
    }

    val autoPostRecurringEnabledFlow: Flow<Boolean> = context.userPrefsDataStore.data.map { prefs ->
        prefs[AUTO_POST_RECURRING_KEY] ?: true
    }

    suspend fun setTheme(theme: AppTheme) {
        context.userPrefsDataStore.edit { it[THEME_KEY] = theme.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.userPrefsDataStore.edit { it[LANGUAGE_KEY] = language.name }
    }

    suspend fun toggleHideBalance(hide: Boolean) {
        context.userPrefsDataStore.edit { it[HIDE_BALANCE_KEY] = hide }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.userPrefsDataStore.edit { it[ONBOARDING_COMPLETED_KEY] = completed }
    }

    suspend fun setMarketSyncEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit {
            it[MARKET_SYNC_ENABLED_KEY] = enabled
            if (!enabled) {
                it[LAST_SYNC_STATUS_KEY] = "MANUAL"
            }
        }
    }

    suspend fun updateMarketSyncStatus(timestampMillis: Long, status: String, message: String) {
        context.userPrefsDataStore.edit {
            it[LAST_SYNC_MILLIS_KEY] = timestampMillis
            it[LAST_SYNC_STATUS_KEY] = status
            it[LAST_SYNC_MESSAGE_KEY] = message
        }
    }

    suspend fun setBillRemindersEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[BILL_REMINDERS_ENABLED_KEY] = enabled }
    }

    suspend fun setAiAssistantEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[AI_ASSISTANT_ENABLED_KEY] = enabled }
    }

    suspend fun setCustomNavFeedUrl(url: String) {
        context.userPrefsDataStore.edit { it[CUSTOM_NAV_FEED_URL_KEY] = url.trim() }
    }

    suspend fun setCashFlowSafetyBuffer(bufferRupiah: Long) {
        context.userPrefsDataStore.edit { it[CASH_FLOW_SAFETY_BUFFER_KEY] = bufferRupiah.coerceAtLeast(0L) }
    }

    suspend fun updateFundSyncStatus(timestampMillis: Long, status: String, message: String) {
        context.userPrefsDataStore.edit {
            it[LAST_FUND_SYNC_MILLIS_KEY] = timestampMillis
            it[LAST_FUND_SYNC_STATUS_KEY] = status
            it[LAST_FUND_SYNC_MESSAGE_KEY] = message
        }
    }

    suspend fun setBaseDisplayCurrency(currency: String) {
        context.userPrefsDataStore.edit {
            it[BASE_DISPLAY_CURRENCY_KEY] = currency.trim().uppercase().ifBlank { "IDR" }
        }
    }

    suspend fun setDashboardWidgetsConfig(configCsvOrJson: String) {
        context.userPrefsDataStore.edit { it[DASHBOARD_WIDGETS_CONFIG_KEY] = configCsvOrJson }
    }

    suspend fun setEmergencyFundMonths(months: Int) {
        context.userPrefsDataStore.edit { it[EMERGENCY_FUND_MONTHS_KEY] = months.coerceIn(1, 24) }
    }

    suspend fun setAutoBackupReminderEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[AUTO_BACKUP_REMINDER_KEY] = enabled }
    }

    suspend fun setLastBackupMillis(millis: Long) {
        context.userPrefsDataStore.edit { it[LAST_BACKUP_MILLIS_KEY] = millis }
    }

    suspend fun setBudgetAlertsEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[BUDGET_ALERTS_ENABLED_KEY] = enabled }
    }

    suspend fun setAutoPostRecurringEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[AUTO_POST_RECURRING_KEY] = enabled }
    }
}
