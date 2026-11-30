package com.example.domain

import com.example.data.model.BillEntity
import com.example.data.model.BillRecurrence
import com.example.data.model.BillStatus
import java.util.Calendar
import kotlin.math.min

enum class BillUrgency {
    OVERDUE,
    DUE_SOON,
    UPCOMING,
    PAUSED,
    COMPLETED
}

data class BillSummary(
    val overdueCount: Int = 0,
    val dueSoonCount: Int = 0,
    val activeCount: Int = 0,
    val totalMonthlyRecurringEstimate: Long = 0L,
    val overdueBills: List<BillEntity> = emptyList(),
    val dueSoonBills: List<BillEntity> = emptyList()
)

object BillTrackerEngine {

    fun classifyBill(bill: BillEntity, referenceNowMillis: Long = System.currentTimeMillis()): BillUrgency {
        return when (bill.status) {
            BillStatus.PAUSED -> BillUrgency.PAUSED
            BillStatus.COMPLETED -> BillUrgency.COMPLETED
            BillStatus.ACTIVE -> {
                val todayStart = startOfDay(referenceNowMillis)
                val dueDayStart = startOfDay(bill.dueDateMillis)
                val reminderWindowEnd = todayStart + (bill.reminderDaysBefore.coerceAtLeast(0).toLong() * 86_400_000L)
                when {
                    dueDayStart < todayStart -> BillUrgency.OVERDUE
                    dueDayStart <= reminderWindowEnd -> BillUrgency.DUE_SOON
                    else -> BillUrgency.UPCOMING
                }
            }
        }
    }

    fun calculateNextDueDate(
        currentDueMillis: Long,
        recurrence: BillRecurrence,
        customIntervalDays: Int = 30
    ): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = currentDueMillis }
        val originalDay = cal.get(Calendar.DAY_OF_MONTH)
        when (recurrence) {
            BillRecurrence.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            BillRecurrence.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            BillRecurrence.MONTHLY -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.MONTH, 1)
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, min(originalDay, maxDay))
            }
            BillRecurrence.YEARLY -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.YEAR, 1)
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, min(originalDay, maxDay))
            }
            BillRecurrence.CUSTOM_DAYS -> {
                val days = customIntervalDays.coerceAtLeast(1)
                cal.add(Calendar.DAY_OF_YEAR, days)
            }
        }
        return cal.timeInMillis
    }

    fun estimateMonthlyRecurringTotal(bills: List<BillEntity>): Long {
        return bills.filter { it.status == BillStatus.ACTIVE }.sumOf { bill ->
            when (bill.recurrence) {
                BillRecurrence.DAILY -> bill.amount * 30L
                BillRecurrence.WEEKLY -> (bill.amount * 52L) / 12L
                BillRecurrence.MONTHLY -> bill.amount
                BillRecurrence.YEARLY -> bill.amount / 12L
                BillRecurrence.CUSTOM_DAYS -> {
                    val days = bill.customIntervalDays.coerceAtLeast(1)
                    ((bill.amount.toDouble() * 30.0) / days.toDouble()).toLong()
                }
            }
        }
    }

    fun summarize(bills: List<BillEntity>, referenceNowMillis: Long = System.currentTimeMillis()): BillSummary {
        val active = bills.filter { it.status == BillStatus.ACTIVE }
        val overdue = active.filter { classifyBill(it, referenceNowMillis) == BillUrgency.OVERDUE }
        val dueSoon = active.filter { classifyBill(it, referenceNowMillis) == BillUrgency.DUE_SOON }
        return BillSummary(
            overdueCount = overdue.size,
            dueSoonCount = dueSoon.size,
            activeCount = active.size,
            totalMonthlyRecurringEstimate = estimateMonthlyRecurringTotal(bills),
            overdueBills = overdue,
            dueSoonBills = dueSoon
        )
    }

    fun daysUntilDue(dueDateMillis: Long, referenceNowMillis: Long = System.currentTimeMillis()): Int {
        val diff = startOfDay(dueDateMillis) - startOfDay(referenceNowMillis)
        return (diff / 86_400_000L).toInt()
    }

    private fun startOfDay(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
