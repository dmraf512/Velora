package com.example.domain

import com.example.data.model.MerchantRuleEntity
import com.example.data.model.RuleExecutionLogEntity
import com.example.data.model.RuleExecutionStatus
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionRuleEntity
import com.example.data.model.TransactionType
import org.json.JSONArray
import org.json.JSONObject

data class RuleConditions(
    val titleContains: String = "",
    val merchantContains: String = "",
    val transactionType: TransactionType? = null,
    val accountId: Long? = null,
    val minAmount: Long? = null,
    val maxAmount: Long? = null
) {
    fun toJson(): String = JSONObject().apply {
        put("titleContains", titleContains)
        put("merchantContains", merchantContains)
        if (transactionType != null) put("transactionType", transactionType.name)
        if (accountId != null) put("accountId", accountId)
        if (minAmount != null) put("minAmount", minAmount)
        if (maxAmount != null) put("maxAmount", maxAmount)
    }.toString()

    companion object {
        fun fromJson(json: String): RuleConditions {
            return runCatching {
                val obj = JSONObject(json)
                val typeStr = obj.optString("transactionType", "")
                RuleConditions(
                    titleContains = obj.optString("titleContains", ""),
                    merchantContains = obj.optString("merchantContains", ""),
                    transactionType = typeStr.takeIf { it.isNotBlank() }?.let { runCatching { TransactionType.valueOf(it) }.getOrNull() },
                    accountId = if (obj.has("accountId") && !obj.isNull("accountId")) obj.getLong("accountId") else null,
                    minAmount = if (obj.has("minAmount") && !obj.isNull("minAmount")) obj.getLong("minAmount") else null,
                    maxAmount = if (obj.has("maxAmount") && !obj.isNull("maxAmount")) obj.getLong("maxAmount") else null
                )
            }.getOrDefault(RuleConditions())
        }
    }
}

data class RuleActions(
    val assignCategoryId: Long? = null,
    val setNormalizedMerchant: String? = null,
    val appendNote: String? = null,
    val addTagIds: List<Long> = emptyList(),
    val overwriteExistingCategory: Boolean = false
) {
    fun toJson(): String = JSONObject().apply {
        if (assignCategoryId != null) put("assignCategoryId", assignCategoryId)
        if (!setNormalizedMerchant.isNullOrBlank()) put("setNormalizedMerchant", setNormalizedMerchant)
        if (!appendNote.isNullOrBlank()) put("appendNote", appendNote)
        put("addTagIds", JSONArray(addTagIds))
        put("overwriteExistingCategory", overwriteExistingCategory)
    }.toString()

    companion object {
        fun fromJson(json: String): RuleActions {
            return runCatching {
                val obj = JSONObject(json)
                val arr = obj.optJSONArray("addTagIds") ?: JSONArray()
                val tags = (0 until arr.length()).mapNotNull { i -> arr.optLong(i, -1L).takeIf { it > 0L } }
                RuleActions(
                    assignCategoryId = if (obj.has("assignCategoryId") && !obj.isNull("assignCategoryId")) obj.getLong("assignCategoryId") else null,
                    setNormalizedMerchant = obj.optString("setNormalizedMerchant", "").ifBlank { null },
                    appendNote = obj.optString("appendNote", "").ifBlank { null },
                    addTagIds = tags,
                    overwriteExistingCategory = obj.optBoolean("overwriteExistingCategory", false)
                )
            }.getOrDefault(RuleActions())
        }
    }
}

data class RuleEvaluationOutcome(
    val updatedTransaction: TransactionEntity,
    val tagIdsToAttach: Set<Long>,
    val logs: List<RuleExecutionLogEntity>
)

data class RuleDryRunMatch(
    val transaction: TransactionEntity,
    val matchedRuleNames: List<String>,
    val resultingCategoryId: Long?,
    val resultingMerchant: String?,
    val conflictNotes: List<String>
)

object TransactionRulesEngine {

    fun normalizeMerchantName(rawText: String, merchantRules: List<MerchantRuleEntity>): String {
        val cleaned = rawText.trim()
        val matched = merchantRules
            .sortedWith(compareBy<MerchantRuleEntity> { it.priority }.thenBy { it.id })
            .firstOrNull { rule ->
                rule.matchPattern.isNotBlank() && cleaned.contains(rule.matchPattern, ignoreCase = true)
            }
        if (matched != null) return matched.normalizedMerchant

        return cleaned
            .replace(Regex("\\s+(QRIS|POS|TRX|DEBIT|TRANSFER|IDC|ID)\\b.*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[*#_]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(64)
            .ifBlank { cleaned }
    }

    fun matchesConditions(tx: TransactionEntity, cond: RuleConditions, merchantRules: List<MerchantRuleEntity>): List<String> {
        val matched = mutableListOf<String>()
        if (cond.titleContains.isNotBlank()) {
            if (!tx.title.contains(cond.titleContains, ignoreCase = true)) return emptyList()
            matched.add("title~=${cond.titleContains}")
        }
        if (cond.merchantContains.isNotBlank()) {
            val merchantText = tx.merchantNormalized ?: normalizeMerchantName(tx.title, merchantRules)
            if (!merchantText.contains(cond.merchantContains, ignoreCase = true) &&
                !tx.title.contains(cond.merchantContains, ignoreCase = true)
            ) return emptyList()
            matched.add("merchant~=${cond.merchantContains}")
        }
        if (cond.transactionType != null) {
            if (tx.type != cond.transactionType) return emptyList()
            matched.add("type=${tx.type.name}")
        }
        if (cond.accountId != null) {
            if (tx.accountId != cond.accountId) return emptyList()
            matched.add("accountId=${cond.accountId}")
        }
        if (cond.minAmount != null) {
            if (tx.amount < cond.minAmount) return emptyList()
            matched.add("amount>=${cond.minAmount}")
        }
        if (cond.maxAmount != null) {
            if (tx.amount > cond.maxAmount) return emptyList()
            matched.add("amount<=${cond.maxAmount}")
        }
        return if (matched.isEmpty()) emptyList() else matched
    }

    fun applyRules(
        transaction: TransactionEntity,
        rules: List<TransactionRuleEntity>,
        merchantRules: List<MerchantRuleEntity>,
        isDryRun: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): RuleEvaluationOutcome {
        var current = transaction
        if (current.merchantNormalized.isNullOrBlank()) {
            val normalized = normalizeMerchantName(current.title, merchantRules)
            if (normalized.isNotBlank()) {
                current = current.copy(merchantNormalized = normalized)
            }
        }

        val orderedRules = rules.filter { it.isEnabled }.sortedWith(compareBy<TransactionRuleEntity> { it.priority }.thenBy { it.id })
        val tagsToAttach = linkedSetOf<Long>()
        val logs = mutableListOf<RuleExecutionLogEntity>()
        var categoryAssignedByRuleName: String? = null
        var merchantAssignedByRuleName: String? = null

        for (rule in orderedRules) {
            val cond = RuleConditions.fromJson(rule.conditionsJson)
            val matchedFields = matchesConditions(current, cond, merchantRules)
            if (matchedFields.isEmpty()) continue

            val act = RuleActions.fromJson(rule.actionsJson)
            val appliedParts = mutableListOf<String>()
            val conflicts = mutableListOf<String>()

            if (act.assignCategoryId != null) {
                if (categoryAssignedByRuleName != null && !act.overwriteExistingCategory) {
                    conflicts.add("Category already set by higher-priority rule '$categoryAssignedByRuleName'")
                } else {
                    current = current.copy(categoryId = act.assignCategoryId, ruleAppliedId = rule.id)
                    categoryAssignedByRuleName = rule.name
                    appliedParts.add("categoryId=${act.assignCategoryId}")
                }
            }

            if (!act.setNormalizedMerchant.isNullOrBlank()) {
                if (merchantAssignedByRuleName != null && !act.overwriteExistingCategory) {
                    conflicts.add("Merchant already normalized by rule '$merchantAssignedByRuleName'")
                } else {
                    current = current.copy(merchantNormalized = act.setNormalizedMerchant, ruleAppliedId = rule.id)
                    merchantAssignedByRuleName = rule.name
                    appliedParts.add("merchant=${act.setNormalizedMerchant}")
                }
            }

            if (!act.appendNote.isNullOrBlank()) {
                val curNote = current.notes.orEmpty()
                if (!curNote.contains(act.appendNote)) {
                    current = current.copy(
                        notes = if (curNote.isBlank()) act.appendNote else "$curNote • ${act.appendNote}",
                        ruleAppliedId = rule.id
                    )
                    appliedParts.add("appendNote")
                }
            }

            if (act.addTagIds.isNotEmpty()) {
                tagsToAttach.addAll(act.addTagIds)
                appliedParts.add("tags=${act.addTagIds.joinToString(",")}")
            }

            val status = when {
                isDryRun -> RuleExecutionStatus.PREVIEW
                appliedParts.isEmpty() && conflicts.isNotEmpty() -> RuleExecutionStatus.SKIPPED_CONFLICT
                else -> RuleExecutionStatus.APPLIED
            }

            logs.add(
                RuleExecutionLogEntity(
                    ruleId = rule.id,
                    ruleNameSnapshot = rule.name,
                    transactionId = transaction.id.takeIf { it > 0L },
                    matchedFieldsJson = JSONArray(matchedFields).toString(),
                    appliedActionsJson = JSONArray(appliedParts).toString(),
                    status = status,
                    conflictNote = conflicts.takeIf { it.isNotEmpty() }?.joinToString("; "),
                    executedAtMillis = nowMillis
                )
            )
        }

        return RuleEvaluationOutcome(
            updatedTransaction = current,
            tagIdsToAttach = tagsToAttach,
            logs = logs
        )
    }

    fun dryRunRulePreview(
        candidateRule: TransactionRuleEntity,
        allRules: List<TransactionRuleEntity>,
        transactions: List<TransactionEntity>,
        merchantRules: List<MerchantRuleEntity>
    ): List<RuleDryRunMatch> {
        val mergedRules = (allRules.filter { it.id != candidateRule.id } + candidateRule.copy(isEnabled = true))
        return transactions.mapNotNull { tx ->
            val outcome = applyRules(tx, mergedRules, merchantRules, isDryRun = true)
            val hit = outcome.logs.any { it.ruleNameSnapshot == candidateRule.name || it.ruleId == candidateRule.id }
            if (!hit) null
            else RuleDryRunMatch(
                transaction = tx,
                matchedRuleNames = outcome.logs.map { it.ruleNameSnapshot },
                resultingCategoryId = outcome.updatedTransaction.categoryId,
                resultingMerchant = outcome.updatedTransaction.merchantNormalized,
                conflictNotes = outcome.logs.mapNotNull { it.conflictNote }
            )
        }
    }
}
