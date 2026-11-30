package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.model.AppLanguage
import com.example.data.repository.PreferencesRepository
import com.example.domain.BudgetEngine2
import com.example.domain.FinanceCalculator
import com.example.domain.SafeToSpendEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class VeloraNetWorthWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgetsInternal(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, VeloraNetWorthWidgetProvider::class.java))
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { updateWidgetsInternal(context, manager, ids) }
            }
        }

        private suspend fun updateWidgetsInternal(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val prefs = PreferencesRepository(context)
            val hideBalance = runCatching { prefs.hideBalanceFlow.first() }.getOrDefault(false)
            val isIndonesian = runCatching { prefs.languageFlow.first() == AppLanguage.ID }.getOrDefault(true)
            val db = AppDatabase.getInstance(context)

            val accounts = db.accountDao().getAllAccountsSync()
            val stocks = db.stockHoldingDao().getAllStocksSync()
            val funds = db.mutualFundHoldingDao().getAllFundsSync()
            val goals = db.savingsGoalDao().getAllGoalsSync()
            val bills = db.billDao().getAllBillsSync()
            val budgets = db.budgetDao().getAllBudgetsSync()
            val transactions = db.transactionDao().getAllTransactionsSync()
            val splits = db.transactionSplitDao().getAllSplitsSync()

            val nw = FinanceCalculator.calculateNetWorthBreakdown(accounts, stocks, funds)
            val evals = BudgetEngine2.evaluateBudgets(budgets, transactions, splits, emptyList(), accounts)
            val safe = SafeToSpendEngine.calculate(accounts, goals, bills, evals)

            val nwText = if (hideBalance) "Rp ••••••••" else FinanceCalculator.formatRupiah(nw.netWorth)
            val stsLabel = if (isIndonesian) {
                val amt = if (hideBalance) "••••••••" else FinanceCalculator.formatRupiah(safe.safeToSpendAmount)
                "Aman Dipakai: $amt"
            } else {
                val amt = if (hideBalance) "••••••••" else FinanceCalculator.formatRupiah(safe.safeToSpendAmount)
                "Safe to Spend: $amt"
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPendingIntent = PendingIntent.getActivity(
                context,
                2401,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_velora_networth)
                views.setTextViewText(
                    R.id.widget_net_worth_label,
                    if (isIndonesian) "TOTAL KEKAYAAN BERSIH" else "TOTAL NET WORTH"
                )
                views.setTextViewText(R.id.widget_net_worth_value, nwText)
                views.setTextViewText(R.id.widget_safe_value, stsLabel)
                views.setOnClickPendingIntent(R.id.widget_root, openPendingIntent)
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
