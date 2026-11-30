package com.example.domain

import com.example.data.model.BillEntity
import com.example.data.model.BillStatus
import com.example.data.model.RecurringExecutionEntity
import com.example.data.model.RecurringExecutionStatus
import com.example.data.model.RecurringOccurrenceOverrideEntity
import com.example.data.model.RecurringScheduleType

data class EffectiveRecurringOccurrence(
    val bill: BillEntity,
    val cycleDueDateMillis: Long,
    val effectiveDueDateMillis: Long,
    val effectiveTitle: String,
    val effectiveAmount: Long,
    val effectiveAccountId: Long?,
    val effectiveToAccountId: Long?,
    val effectiveCategoryId: Long?,
    val scheduleType: RecurringScheduleType,
    val hasNextOnlyOverride: Boolean,
    val isSkipped: Boolean
)

data class RecurringExecutionSummary(
    val totalExecutions: Int,
    val successCount: Int,
    val failedCount: Int,
    val skippedCount: Int,
    val pendingCount: Int,
    val latestStatus: RecurringExecutionStatus?
)

object RecurringEngine2 {

    fun resolveNextOccurrence(
        bill: BillEntity,
        overrides: List<RecurringOccurrenceOverrideEntity>
    ): EffectiveRecurringOccurrence {
        val match = overrides.firstOrNull {
            it.billId == bill.id && it.cycleDueDateMillis == bill.dueDateMillis
        }
        return EffectiveRecurringOccurrence(
            bill = bill,
            cycleDueDateMillis = bill.dueDateMillis,
            effectiveDueDateMillis = match?.overrideDueDateMillis ?: bill.dueDateMillis,
            effectiveTitle = match?.overrideTitle?.takeIf { it.isNotBlank() } ?: bill.name,
            effectiveAmount = match?.overrideAmount ?: bill.amount,
            effectiveAccountId = match?.overrideAccountId ?: bill.linkedAccountId,
            effectiveToAccountId = match?.overrideToAccountId ?: bill.toAccountId,
            effectiveCategoryId = match?.overrideCategoryId ?: bill.categoryId,
            scheduleType = bill.scheduleType,
            hasNextOnlyOverride = match != null,
            isSkipped = match?.isSkipped == true
        )
    }

    fun buildNextOccurrenceOverride(
        bill: BillEntity,
        overrideTitle: String?,
        overrideAmount: Long?,
        overrideAccountId: Long?,
        overrideToAccountId: Long?,
        overrideCategoryId: Long?,
        overrideDueDateMillis: Long?,
        isSkipped: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): RecurringOccurrenceOverrideEntity {
        return RecurringOccurrenceOverrideEntity(
            billId = bill.id,
            cycleDueDateMillis = bill.dueDateMillis,
            overrideTitle = overrideTitle?.takeIf { it != bill.name },
            overrideAmount = overrideAmount?.takeIf { it != bill.amount },
            overrideAccountId = overrideAccountId?.takeIf { it != bill.linkedAccountId },
            overrideToAccountId = overrideToAccountId?.takeIf { it != bill.toAccountId },
            overrideCategoryId = overrideCategoryId?.takeIf { it != bill.categoryId },
            overrideDueDateMillis = overrideDueDateMillis?.takeIf { it != bill.dueDateMillis },
            isSkipped = isSkipped,
            updatedAtMillis = nowMillis
        )
    }

    /**
     * Future-all edit updates template fields for upcoming cycles only.
     * Past executions & historical transactions remain strictly untouched snapshots.
     */
    fun applyFutureTemplateEdit(
        existing: BillEntity,
        newName: String,
        newAmount: Long,
        newDueDateMillis: Long,
        newRecurrence: com.example.data.model.BillRecurrence,
        newCustomDays: Int,
        newScheduleType: RecurringScheduleType,
        newCategoryId: Long?,
        newAccountId: Long?,
        newToAccountId: Long?,
        newAutoPostEnabled: Boolean,
        newReminderDays: Int,
        newNotes: String?,
        nowMillis: Long = System.currentTimeMillis()
    ): BillEntity {
        return existing.copy(
            name = newName.trim(),
            amount = newAmount.coerceAtLeast(1L),
            dueDateMillis = newDueDateMillis,
            recurrence = newRecurrence,
            customIntervalDays = newCustomDays.coerceAtLeast(1),
            scheduleType = newScheduleType,
            categoryId = newCategoryId,
            linkedAccountId = newAccountId,
            toAccountId = newToAccountId,
            autoPostEnabled = newAutoPostEnabled,
            reminderDaysBefore = newReminderDays.coerceIn(0, 30),
            notes = newNotes?.trim()?.ifBlank { null },
            effectiveFromMillis = nowMillis
        )
    }

    fun findDueAutoPostCandidates(
        bills: List<BillEntity>,
        overrides: List<RecurringOccurrenceOverrideEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<EffectiveRecurringOccurrence> {
        return bills
            .filter { it.status == BillStatus.ACTIVE && it.autoPostEnabled }
            .map { resolveNextOccurrence(it, overrides) }
            .filter { !it.isSkipped && it.effectiveDueDateMillis <= nowMillis }
    }

    fun summarizeExecutions(executions: List<RecurringExecutionEntity>): RecurringExecutionSummary {
        val sorted = executions.sortedByDescending { it.attemptedAtMillis }
        return RecurringExecutionSummary(
            totalExecutions = sorted.size,
            successCount = sorted.count { it.executionStatus == RecurringExecutionStatus.SUCCESS },
            failedCount = sorted.count { it.executionStatus == RecurringExecutionStatus.FAILED },
            skippedCount = sorted.count { it.executionStatus == RecurringExecutionStatus.SKIPPED },
            pendingCount = sorted.count { it.executionStatus == RecurringExecutionStatus.PENDING },
            latestStatus = sorted.firstOrNull()?.executionStatus
        )
    }
}
