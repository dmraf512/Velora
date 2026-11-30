package com.example.data.local

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.BillEntity
import com.example.data.repository.PreferencesRepository
import com.example.domain.BillSummary
import com.example.domain.BillTrackerEngine
import com.example.domain.FinanceCalculator
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class BillNotificationContent(
    val title: String,
    val body: String,
    val shouldNotify: Boolean
)

class BillReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val prefs = PreferencesRepository(applicationContext)
            val db = AppDatabase.getInstance(applicationContext)
            val autoPost = runCatching { prefs.autoPostRecurringEnabledFlow.first() }.getOrDefault(true)
            if (autoPost) {
                com.example.data.repository.VeloraV2Repository(db).executeDueAutoPostSchedules(
                    workerRunId = id.toString()
                )
            }

            val remindersEnabled = runCatching { prefs.billRemindersEnabledFlow.first() }.getOrDefault(true)
            if (!remindersEnabled) return Result.success()

            val isIndonesian = runCatching { prefs.languageFlow.first() == AppLanguage.ID }.getOrDefault(true)
            val bills = db.billDao().getAllBillsSync()
            val summary = BillTrackerEngine.summarize(bills)

            val content = BillReminderScheduler.buildNotificationContent(summary, isIndonesian)
            if (content.shouldNotify && BillReminderScheduler.canPostNotifications(applicationContext)) {
                BillReminderScheduler.postNotification(applicationContext, content)
            }
            com.example.widget.VeloraNetWorthWidgetProvider.refreshAllWidgets(applicationContext)
            Result.success()
        } catch (e: Exception) {
            Log.e("BillReminderWorker", "Failed to evaluate bill reminders & recurring schedules", e)
            Result.success()
        }
    }
}

object BillReminderScheduler {
    const val CHANNEL_ID = "velora_bill_reminders"
    const val NOTIFICATION_ID = 1301
    private const val PERIODIC_WORK_NAME = "velora_daily_bill_reminder_check"

    fun buildNotificationContent(
        summary: BillSummary,
        isIndonesian: Boolean
    ): BillNotificationContent {
        val totalActionable = summary.overdueCount + summary.dueSoonCount
        if (totalActionable == 0) {
            return BillNotificationContent(title = "", body = "", shouldNotify = false)
        }

        val highlightBill: BillEntity? = summary.overdueBills.firstOrNull() ?: summary.dueSoonBills.firstOrNull()
        val totalDueAmount = (summary.overdueBills + summary.dueSoonBills).sumOf { it.amount }
        val formattedTotal = FinanceCalculator.formatRupiah(totalDueAmount)

        val title = if (isIndonesian) {
            when {
                summary.overdueCount > 0 && summary.dueSoonCount > 0 ->
                    "Tagihan Terlambat & Jatuh Tempo"
                summary.overdueCount > 0 ->
                    "${summary.overdueCount} Tagihan Melewati Jatuh Tempo"
                else ->
                    "${summary.dueSoonCount} Tagihan Segera Jatuh Tempo"
            }
        } else {
            when {
                summary.overdueCount > 0 && summary.dueSoonCount > 0 ->
                    "Overdue & Upcoming Bills"
                summary.overdueCount > 0 ->
                    "${summary.overdueCount} Overdue Bill${if (summary.overdueCount > 1) "s" else ""}"
                else ->
                    "${summary.dueSoonCount} Bill${if (summary.dueSoonCount > 1) "s" else ""} Due Soon"
            }
        }

        val body = if (isIndonesian) {
            val focus = highlightBill?.let { "${it.name} (${FinanceCalculator.formatRupiah(it.amount)})" }.orEmpty()
            if (totalActionable == 1) {
                "Segera selesaikan $focus agar arus kas tetap tertib."
            } else {
                "$focus dan ${totalActionable - 1} tagihan lain • Total $formattedTotal."
            }
        } else {
            val focus = highlightBill?.let { "${it.name} (${FinanceCalculator.formatRupiah(it.amount)})" }.orEmpty()
            if (totalActionable == 1) {
                "$focus requires attention to keep your bill record on track."
            } else {
                "$focus and ${totalActionable - 1} more • Total $formattedTotal."
            }
        }

        return BillNotificationContent(title = title, body = body, shouldNotify = true)
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.bill_reminder_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.bill_reminder_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun postNotification(context: Context, content: BillNotificationContent) {
        if (!canPostNotifications(context)) return
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_velora_mark)
            .setContentTitle(content.title)
            .setContentText(content.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (se: SecurityException) {
            Log.w("BillReminderScheduler", "Notification permission missing at runtime", se)
        }
    }

    fun calculateInitialMorningDelayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val nextRun = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return (nextRun.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }

    fun scheduleDailyReminder(context: Context) {
        ensureChannel(context.applicationContext)
        val initialDelayMs = calculateInitialMorningDelayMillis()
        val request = PeriodicWorkRequestBuilder<BillReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelReminder(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(PERIODIC_WORK_NAME)
    }
}
