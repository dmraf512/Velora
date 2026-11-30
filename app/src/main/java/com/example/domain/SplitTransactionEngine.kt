package com.example.domain

import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionSplitEntity
import com.example.data.model.TransactionType
import kotlin.math.roundToLong

data class SplitAllocationInput(
    val categoryId: Long?,
    val amount: Long? = null,
    val percentage: Double? = null,
    val notes: String? = null
)

data class SplitValidationResult(
    val isValid: Boolean,
    val splits: List<TransactionSplitEntity>,
    val allocatedTotal: Long,
    val remainingDelta: Long,
    val errorReason: String? = null
)

object SplitTransactionEngine {

    fun buildSplitsByAmounts(
        parentTransactionId: Long,
        parentAmount: Long,
        inputs: List<SplitAllocationInput>
    ): SplitValidationResult {
        if (parentAmount <= 0L || inputs.isEmpty()) {
            return SplitValidationResult(false, emptyList(), 0L, parentAmount, "Split requires at least one entry and positive total")
        }
        val entities = inputs.map { input ->
            val amt = (input.amount ?: 0L).coerceAtLeast(0L)
            val pct = (amt.toDouble() / parentAmount.toDouble()) * 100.0
            TransactionSplitEntity(
                parentTransactionId = parentTransactionId,
                categoryId = input.categoryId,
                amount = amt,
                percentage = pct,
                notes = input.notes?.trim()?.ifBlank { null }
            )
        }
        val sum = entities.sumOf { it.amount }
        val delta = parentAmount - sum
        val valid = entities.all { it.amount > 0L } && delta == 0L
        return SplitValidationResult(
            isValid = valid,
            splits = entities,
            allocatedTotal = sum,
            remainingDelta = delta,
            errorReason = if (valid) null else "Sum of split amounts ($sum) must equal parent amount ($parentAmount)"
        )
    }

    fun buildSplitsByPercentages(
        parentTransactionId: Long,
        parentAmount: Long,
        inputs: List<SplitAllocationInput>
    ): SplitValidationResult {
        if (parentAmount <= 0L || inputs.isEmpty()) {
            return SplitValidationResult(false, emptyList(), 0L, parentAmount, "Split requires percentages")
        }
        val pctSum = inputs.sumOf { (it.percentage ?: 0.0).coerceAtLeast(0.0) }
        if (kotlin.math.abs(pctSum - 100.0) > 0.2) {
            return SplitValidationResult(false, emptyList(), 0L, parentAmount, "Percentages must total 100%")
        }
        val out = mutableListOf<TransactionSplitEntity>()
        var runningSum = 0L
        inputs.forEachIndexed { idx, input ->
            val pct = (input.percentage ?: 0.0).coerceAtLeast(0.0)
            val amt = if (idx == inputs.lastIndex) {
                (parentAmount - runningSum).coerceAtLeast(0L)
            } else {
                ((parentAmount.toDouble() * pct) / 100.0).roundToLong()
            }
            runningSum += amt
            out.add(
                TransactionSplitEntity(
                    parentTransactionId = parentTransactionId,
                    categoryId = input.categoryId,
                    amount = amt,
                    percentage = pct,
                    notes = input.notes?.trim()?.ifBlank { null }
                )
            )
        }
        val sum = out.sumOf { it.amount }
        return SplitValidationResult(
            isValid = sum == parentAmount && out.all { it.amount > 0L },
            splits = out,
            allocatedTotal = sum,
            remainingDelta = parentAmount - sum,
            errorReason = if (sum == parentAmount) null else "Rounding mismatch"
        )
    }

    /**
     * Canonical split-aware expense attribution by categoryId.
     * Ensures split parent transactions never double-count parent + child rows.
     */
    fun attributeExpensesByCategory(
        transactions: List<TransactionEntity>,
        splits: List<TransactionSplitEntity>
    ): Map<Long?, Long> {
        val splitsByParent = splits.groupBy { it.parentTransactionId }
        val result = linkedMapOf<Long?, Long>()
        for (tx in transactions) {
            if (tx.type != TransactionType.EXPENSE || tx.isReconciliationAdjustment) continue
            val children = splitsByParent[tx.id].orEmpty()
            if (children.isNotEmpty()) {
                for (child in children) {
                    val cat = child.categoryId ?: tx.categoryId
                    result[cat] = (result[cat] ?: 0L) + child.amount
                }
            } else {
                result[tx.categoryId] = (result[tx.categoryId] ?: 0L) + tx.amount
            }
        }
        return result
    }
}
