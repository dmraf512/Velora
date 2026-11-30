package com.example.data.remote

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.model.AppLanguage
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.VeloraRepository
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class MarketSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = PreferencesRepository(applicationContext)
        val isIndonesian = runCatching { prefs.languageFlow.first() == AppLanguage.ID }.getOrDefault(true)
        val customUrl = runCatching { prefs.customNavFeedUrlFlow.first() }.getOrDefault("")
        return try {
            val db = AppDatabase.getInstance(applicationContext)
            val repo = VeloraRepository(db)
            runCatching {
                MarketSyncService.loadOrRefreshStockDirectory(
                    context = applicationContext,
                    forceRefresh = false
                )
            }
            val summary = MarketSyncService.syncPortfolioPrices(
                context = applicationContext,
                repository = repo,
                isIndonesian = isIndonesian,
                customFundFeedUrl = customUrl
            )
            prefs.updateMarketSyncStatus(
                timestampMillis = summary.timestampMillis,
                status = summary.status,
                message = summary.message
            )
            val fundMsg = if (summary.totalFundsCount > 0) {
                if (isIndonesian) {
                    "${summary.updatedFundsCount}/${summary.totalFundsCount} NAB tersinkron"
                } else {
                    "${summary.updatedFundsCount}/${summary.totalFundsCount} NAV(s) synced"
                }
            } else ""
            prefs.updateFundSyncStatus(
                timestampMillis = summary.timestampMillis,
                status = summary.status,
                message = fundMsg.ifBlank { summary.message }
            )
            Result.success()
        } catch (e: Exception) {
            VeloraSafeLog.e("MarketSyncWorker", "Background market sync error", e)
            val fallbackErr = if (isIndonesian) {
                "Sinkronisasi gagal: ${e.message ?: "kesalahan jaringan"}"
            } else {
                "Sync failed: ${e.message ?: "network error"}"
            }
            val now = System.currentTimeMillis()
            prefs.updateMarketSyncStatus(now, "ERROR", fallbackErr)
            prefs.updateFundSyncStatus(now, "ERROR", fallbackErr)
            Result.retry()
        }
    }
}

object MarketSyncScheduler {
    private const val PERIODIC_WORK_NAME = "velora_market_price_periodic_sync"
    private const val IMMEDIATE_WORK_NAME = "velora_market_price_immediate_sync"

    fun isIdxTradingSyncWindow(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            timeInMillis = nowMillis
        }
        val day = cal.get(Calendar.DAY_OF_WEEK)
        if (day == Calendar.SATURDAY || day == Calendar.SUNDAY) return false
        val minutesOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val inMidday = minutesOfDay in (12 * 60 + 15)..(13 * 60)
        val inClosing = minutesOfDay in (16 * 60)..(17 * 60)
        return inMidday || inClosing
    }

    fun enablePeriodicSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<MarketSyncWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun disablePeriodicSync(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(PERIODIC_WORK_NAME)
    }

    fun triggerImmediateSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<MarketSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
