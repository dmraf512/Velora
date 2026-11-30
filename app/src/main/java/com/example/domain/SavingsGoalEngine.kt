package com.example.domain

import com.example.data.model.ContributionCadence
import com.example.data.model.GoalContributionEntity
import com.example.data.model.GoalStatus
import com.example.data.model.SavingsGoalEntity
import kotlin.math.ceil

data class GoalProjection(
    val goal: SavingsGoalEntity,
    val progressFraction: Float,
    val progressPercent: Int,
    val remainingAmount: Long,
    val estimatedCompletionMillis: Long?,
    val requiredMonthlyContribution: Long?,
    val averageMonthlyPace: Long?
)

object SavingsGoalEngine {

    fun project(
        goal: SavingsGoalEntity,
        contributions: List<GoalContributionEntity>,
        referenceNowMillis: Long = System.currentTimeMillis()
    ): GoalProjection {
        val target = goal.targetAmount.coerceAtLeast(1L)
        val saved = goal.currentSavedAmount.coerceAtLeast(0L)
        val fraction = (saved.toDouble() / target.toDouble()).toFloat().coerceIn(0f, 1f)
        val percent = ((saved.toDouble() / target.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        val remaining = (target - saved).coerceAtLeast(0L)

        val goalContribs = contributions.filter { it.goalId == goal.id }
        val avgMonthlyPace = computeMonthlyPace(goal, goalContribs, referenceNowMillis)

        // Effective monthly pace prefers planned cadence if user specified one, otherwise historical pace
        val plannedMonthly = when (goal.plannedCadence) {
            ContributionCadence.WEEKLY -> goal.plannedContributionAmount?.let { (it * 52L) / 12L }
            ContributionCadence.MONTHLY -> goal.plannedContributionAmount
            ContributionCadence.NONE -> null
        }
        val effectivePace = plannedMonthly?.takeIf { it > 0L } ?: avgMonthlyPace

        val estimatedCompletionMillis = when {
            remaining == 0L || goal.status == GoalStatus.COMPLETED -> referenceNowMillis
            effectivePace != null && effectivePace > 0L -> {
                val monthsNeeded = remaining.toDouble() / effectivePace.toDouble()
                val millisNeeded = (monthsNeeded * 30.4375 * 86_400_000.0).toLong()
                referenceNowMillis + millisNeeded
            }
            else -> null
        }

        val requiredMonthly = goal.targetDateMillis?.let { targetDate ->
            if (remaining <= 0L) 0L
            else if (targetDate <= referenceNowMillis) remaining
            else {
                val monthsRemaining = ((targetDate - referenceNowMillis).toDouble() / (30.4375 * 86_400_000.0))
                    .coerceAtLeast(1.0 / 30.0)
                ceil(remaining.toDouble() / monthsRemaining).toLong()
            }
        }

        return GoalProjection(
            goal = goal,
            progressFraction = fraction,
            progressPercent = percent,
            remainingAmount = remaining,
            estimatedCompletionMillis = estimatedCompletionMillis,
            requiredMonthlyContribution = requiredMonthly,
            averageMonthlyPace = avgMonthlyPace
        )
    }

    fun calculateTotalVirtualSaved(goals: List<SavingsGoalEntity>): Long {
        return goals.filter { it.status != GoalStatus.PAUSED }.sumOf { it.currentSavedAmount.coerceAtLeast(0L) }
    }

    private fun computeMonthlyPace(
        goal: SavingsGoalEntity,
        contributions: List<GoalContributionEntity>,
        nowMillis: Long
    ): Long? {
        if (contributions.isEmpty()) return null
        val totalContributed = contributions.sumOf { it.amount }
        if (totalContributed <= 0L) return null
        val earliest = minOf(goal.createdAtMillis, contributions.minOf { it.contributedAtMillis })
        val elapsedDays = ((nowMillis - earliest).coerceAtLeast(86_400_000L)).toDouble() / 86_400_000.0
        val months = (elapsedDays / 30.4375).coerceAtLeast(1.0)
        return (totalContributed.toDouble() / months).toLong().takeIf { it > 0L }
    }
}
