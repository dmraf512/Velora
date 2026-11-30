package com.example.domain

import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class ParsedTransactionDraft(
    val rawInput: String,
    val type: TransactionType,
    val amount: Long?,
    val title: String,
    val sourceAccountId: Long?,
    val destinationAccountId: Long?,
    val categoryId: Long?,
    val dateMillis: Long,
    val notes: String?,
    val confidence: Float,
    val missingAmount: Boolean,
    val missingSourceAccount: Boolean,
    val missingDestinationAccount: Boolean,
    val missingCategory: Boolean
) {
    val isReadyToSave: Boolean
        get() = !missingAmount &&
            amount != null &&
            amount > 0L &&
            !missingSourceAccount &&
            !(type in listOf(TransactionType.TRANSFER, TransactionType.DEBT_PAYMENT) && missingDestinationAccount) &&
            !(type in listOf(TransactionType.TRANSFER, TransactionType.DEBT_PAYMENT) && sourceAccountId == destinationAccountId)
}

object SmartTransactionParser {

    private val amountPattern = Regex(
        """(?i)(?:rp\.?\s*)?(\d{1,3}(?:[.,]\d{3})+|\d+(?:[.,]\d+)?)\s*(juta|jt|ribu|rb|k|m)?\b"""
    )

    private val incomeKeywords = listOf(
        "gaji", "salary", "payroll", "bonus", "thr", "terima", "dapat", "pemasukan",
        "income", "freelance", "project", "proyek", "dividen", "dividend", "bunga",
        "cashback", "refund", "hadiah", "gift", "komisi", "commission", "jualan", "omzet"
    )

    private val debtPaymentKeywords = listOf(
        "bayar cicilan", "bayar tagihan kartu kredit", "bayar kartu kredit",
        "bayar paylater", "lunasin paylater", "pay credit card", "pay debt", "pelunasan hutang",
        "cicilan paylater", "tagihan cc"
    )

    private val transferKeywords = listOf(
        "transfer", "tf", "pindah", "kirim saldo", "topup", "top up", "isi saldo", "move"
    )

    private val expenseKeywords = listOf(
        "beli", "bayar", "makan", "minum", "kopi", "coffee", "ngopi", "belanja",
        "ongkir", "parkir", "bensin", "bbm", "ojek", "gojek", "grab", "taksi",
        "langganan", "listrik", "token", "pln", "internet", "wifi", "pulsa", "paket data",
        "obat", "dokter", "klinik", "kuliah", "sekolah", "buku", "tiket", "hotel",
        "nonton", "bioskop", "jajan", "snack", "lunch", "dinner", "breakfast", "spent", "paid", "bought"
    )

    fun parse(
        rawInput: String,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        referenceNowMillis: Long = System.currentTimeMillis(),
        isIndonesian: Boolean = true
    ): ParsedTransactionDraft {
        val trimmed = rawInput.trim()
        val lower = trimmed.lowercase(Locale.getDefault())
        val activeAccounts = accounts.filter { !it.isDeleted && !it.isArchived }

        // 1. Parse Date
        val dateMillis = extractDateMillis(lower, referenceNowMillis)

        // 2. Extract Amount
        val amountMatchResult = extractAmount(lower)
        val parsedAmount = amountMatchResult?.first
        val amountRawSpan = amountMatchResult?.second

        // 3. Extract Accounts
        val matchedAccounts = findMentionedAccounts(lower, activeAccounts)

        // 4. Detect Transaction Type
        val detectedType = detectTransactionType(lower, matchedAccounts)

        // 5. Assign Source / Destination Accounts
        var sourceAccount: AccountEntity? = null
        var destinationAccount: AccountEntity? = null

        when (detectedType) {
            TransactionType.TRANSFER -> {
                val directional = extractDirectionalAccounts(lower, activeAccounts)
                if (directional.first != null || directional.second != null) {
                    sourceAccount = directional.first
                    destinationAccount = directional.second
                } else {
                    sourceAccount = matchedAccounts.getOrNull(0)
                    destinationAccount = matchedAccounts.getOrNull(1)
                }
                if (sourceAccount == null && activeAccounts.size == 1) {
                    sourceAccount = activeAccounts.first()
                }
            }
            TransactionType.DEBT_PAYMENT -> {
                val directional = extractDirectionalAccounts(lower, activeAccounts)
                val liabilityMatched = matchedAccounts.firstOrNull { it.type == AccountType.LIABILITY }
                    ?: activeAccounts.firstOrNull { it.type == AccountType.LIABILITY }
                val liquidMatched = matchedAccounts.firstOrNull { it.type != AccountType.LIABILITY }
                sourceAccount = directional.first?.takeIf { it.type != AccountType.LIABILITY } ?: liquidMatched
                destinationAccount = directional.second?.takeIf { it.type == AccountType.LIABILITY } ?: liabilityMatched
            }
            TransactionType.INCOME -> {
                sourceAccount = matchedAccounts.firstOrNull { it.type != AccountType.LIABILITY }
                    ?: matchedAccounts.firstOrNull()
                    ?: activeAccounts.singleOrNull { it.type != AccountType.LIABILITY }
            }
            else -> {
                sourceAccount = matchedAccounts.firstOrNull()
                    ?: activeAccounts.singleOrNull()
            }
        }

        // 6. Infer Category
        val inferredCategory = inferCategory(lower, detectedType, categories)

        // 7. Build Clean Title
        val cleanTitle = buildCleanTitle(
            trimmed = trimmed,
            amountSpan = amountRawSpan,
            detectedType = detectedType,
            matchedAccounts = matchedAccounts,
            isIndonesian = isIndonesian
        )

        val missingAmount = parsedAmount == null || parsedAmount <= 0L
        val missingSource = sourceAccount == null
        val missingDest = (detectedType == TransactionType.TRANSFER || detectedType == TransactionType.DEBT_PAYMENT) &&
            (destinationAccount == null || destinationAccount.id == sourceAccount?.id)
        val missingCat = (detectedType == TransactionType.EXPENSE || detectedType == TransactionType.INCOME) &&
            inferredCategory == null

        var confidence = 1.0f
        if (missingAmount) confidence -= 0.4f
        if (missingSource) confidence -= 0.2f
        if (missingDest) confidence -= 0.25f
        if (missingCat) confidence -= 0.15f
        confidence = confidence.coerceIn(0.05f, 1.0f)

        return ParsedTransactionDraft(
            rawInput = trimmed,
            type = detectedType,
            amount = parsedAmount,
            title = cleanTitle,
            sourceAccountId = sourceAccount?.id,
            destinationAccountId = destinationAccount?.id,
            categoryId = inferredCategory?.id,
            dateMillis = dateMillis,
            notes = null,
            confidence = confidence,
            missingAmount = missingAmount,
            missingSourceAccount = missingSource,
            missingDestinationAccount = missingDest,
            missingCategory = missingCat
        )
    }

    fun findPotentialDuplicate(
        draft: ParsedTransactionDraft,
        existingTransactions: List<TransactionEntity>,
        windowMillis: Long = 24L * 3_600_000L
    ): TransactionEntity? {
        val amount = draft.amount ?: return null
        val sourceId = draft.sourceAccountId ?: return null
        return existingTransactions.firstOrNull { tx ->
            tx.type == draft.type &&
                tx.amount == amount &&
                tx.accountId == sourceId &&
                abs(tx.dateMillis - draft.dateMillis) <= windowMillis &&
                (tx.title.equals(draft.title, ignoreCase = true) ||
                    tx.title.contains(draft.title, ignoreCase = true) ||
                    draft.title.contains(tx.title, ignoreCase = true))
        }
    }

    private fun extractDateMillis(lower: String, referenceNowMillis: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = referenceNowMillis }
        val daysAgoRegex = Regex("""(\d+)\s*(hari lalu|days? ago)""")
        val daysAgoMatch = daysAgoRegex.find(lower)
        if (daysAgoMatch != null) {
            val days = daysAgoMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 365) ?: 0
            cal.add(Calendar.DAY_OF_YEAR, -days)
            return cal.timeInMillis
        }
        return when {
            lower.contains("kemarin lusa") || lower.contains("2 hari lalu") -> {
                cal.add(Calendar.DAY_OF_YEAR, -2)
                cal.timeInMillis
            }
            lower.contains("kemarin") || lower.contains("yesterday") -> {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                cal.timeInMillis
            }
            lower.contains("lusa") || lower.contains("besok") -> {
                // Only backdate/forward if explicit; keep today for lusa ambiguity unless yesterday
                cal.timeInMillis
            }
            else -> referenceNowMillis
        }
    }

    private fun extractAmount(lower: String): Pair<Long, String>? {
        val matches = amountPattern.findAll(lower).toList()
        if (matches.isEmpty()) return null

        // Skip tokens that are part of "2 hari lalu" or "3 days ago"
        val candidateMatches = matches.filter { match ->
            val after = lower.substring(match.range.last + 1).trimStart()
            val hasUnit = match.groupValues[2].isNotBlank() || match.value.contains("rp")
            val isRelativeDateNumber = after.startsWith("hari lalu") || after.startsWith("day ago") || after.startsWith("days ago")
            !isRelativeDateNumber && (hasUnit || match.groupValues[1].length >= 2 || matches.size == 1)
        }

        val chosen = candidateMatches.firstOrNull { it.groupValues[2].isNotBlank() || it.value.contains("rp") }
            ?: candidateMatches.maxByOrNull { parseMatchedNumber(it.groupValues[1], it.groupValues[2]) ?: 0L }
            ?: return null

        val value = parseMatchedNumber(chosen.groupValues[1], chosen.groupValues[2]) ?: return null
        if (value <= 0L) return null
        return value to chosen.value
    }

    private fun parseMatchedNumber(numRaw: String, suffixRaw: String): Long? {
        val suffix = suffixRaw.lowercase(Locale.US)
        val multiplier = when (suffix) {
            "jt", "juta", "m" -> 1_000_000.0
            "rb", "ribu", "k" -> 1_000.0
            else -> 1.0
        }
        if (multiplier > 1.0) {
            // Accept both "1,5jt" and "1.5jt" unless grouped with 3 digits like "1.500rb"
            val groupedDot = Regex("""^\d{1,3}(\.\d{3})+$""").matches(numRaw)
            val groupedComma = Regex("""^\d{1,3}(,\d{3})+$""").matches(numRaw)
            val normalized = when {
                groupedDot -> numRaw.replace(".", "")
                groupedComma -> numRaw.replace(",", "")
                else -> numRaw.replace(',', '.')
            }
            val base = normalized.toDoubleOrNull() ?: return null
            return (base * multiplier).roundToLong()
        }

        return LocaleNumberParser.parseLongAmount(numRaw)
            ?: numRaw.replace(".", "").replace(",", "").toLongOrNull()
    }

    private fun findMentionedAccounts(lower: String, accounts: List<AccountEntity>): List<AccountEntity> {
        val hits = mutableListOf<Pair<Int, AccountEntity>>()
        for (acc in accounts) {
            val aliases = buildAccountAliases(acc)
            var earliest = Int.MAX_VALUE
            for (alias in aliases) {
                val idx = Regex("""\b${Regex.escape(alias)}\b""").find(lower)?.range?.first
                if (idx != null && idx < earliest) {
                    earliest = idx
                }
            }
            if (earliest != Int.MAX_VALUE) {
                hits.add(earliest to acc)
            }
        }
        return hits.sortedBy { it.first }.map { it.second }.distinctBy { it.id }
    }

    private fun buildAccountAliases(account: AccountEntity): List<String> {
        val base = account.name.lowercase(Locale.getDefault()).trim()
        val aliases = mutableListOf(base)
        if (base.contains("cash") || base.contains("tunai")) {
            aliases.add("cash")
            aliases.add("tunai")
            aliases.add("dompet")
        }
        if (base.contains("kartu kredit") || base.contains("credit card")) {
            aliases.add("cc")
            aliases.add("kartu kredit")
            aliases.add("credit card")
        }
        if (base.contains("paylater")) {
            aliases.add("paylater")
        }
        if (base.contains("shopeepay")) {
            aliases.add("shopee pay")
            aliases.add("spay")
        }
        if (base.contains("seabank")) {
            aliases.add("sea bank")
        }
        return aliases.distinct()
    }

    private fun extractDirectionalAccounts(
        lower: String,
        accounts: List<AccountEntity>
    ): Pair<AccountEntity?, AccountEntity?> {
        val arrowMatch = Regex("""(?i)(.+?)(?:\s+ke\s+|\s+to\s+|\s*->\s*|\s*➔\s*)(.+)""").find(lower)
        if (arrowMatch != null) {
            val leftPart = arrowMatch.groupValues[1]
            val rightPart = arrowMatch.groupValues[2]
            val fromAcc = findMentionedAccounts(leftPart, accounts).lastOrNull()
            val toAcc = findMentionedAccounts(rightPart, accounts).firstOrNull()
            return fromAcc to toAcc
        }
        return null to null
    }

    private fun detectTransactionType(lower: String, matchedAccounts: List<AccountEntity>): TransactionType {
        if (debtPaymentKeywords.any { lower.contains(it) } ||
            (lower.contains("bayar") && matchedAccounts.any { it.type == AccountType.LIABILITY } && matchedAccounts.size >= 2)
        ) {
            return TransactionType.DEBT_PAYMENT
        }
        if (transferKeywords.any { lower.contains(it) } ||
            (matchedAccounts.size >= 2 && (lower.contains(" ke ") || lower.contains(" to ") || lower.contains("->")))
        ) {
            return TransactionType.TRANSFER
        }
        if (incomeKeywords.any { Regex("""\b${Regex.escape(it)}\b""").containsMatchIn(lower) }) {
            return TransactionType.INCOME
        }
        if (expenseKeywords.any { Regex("""\b${Regex.escape(it)}\b""").containsMatchIn(lower) }) {
            return TransactionType.EXPENSE
        }
        return TransactionType.EXPENSE
    }

    private fun inferCategory(
        lower: String,
        type: TransactionType,
        categories: List<CategoryEntity>
    ): CategoryEntity? {
        if (type == TransactionType.TRANSFER || type == TransactionType.DEBT_PAYMENT) return null

        val matchingGroup = if (type == TransactionType.INCOME) {
            categories.filter { it.group == CategoryGroup.INCOME }
        } else {
            categories.filter { it.group != CategoryGroup.INCOME }
        }

        // Direct category name match
        matchingGroup.firstOrNull { lower.contains(it.name.lowercase(Locale.getDefault())) }?.let { return it }

        val keywordToCategoryHint: List<Pair<List<String>, List<String>>> = if (type == TransactionType.INCOME) {
            listOf(
                listOf("gaji", "salary", "payroll") to listOf("Salary", "Gaji"),
                listOf("uang bulanan", "allowance") to listOf("Monthly Allowance", "Uang Bulanan"),
                listOf("freelance", "proyek", "project", "konsultasi") to listOf("Freelance", "Lepas"),
                listOf("usaha", "jualan", "bisnis", "omzet", "business") to listOf("Business", "Usaha", "Bisnis"),
                listOf("hadiah", "gift", "bonus", "thr") to listOf("Gifts Received", "Hadiah")
            )
        } else {
            listOf(
                listOf("kopi", "coffee", "ngopi", "makan", "lunch", "dinner", "sarapan", "resto", "cafe", "bakso", "nasi", "food", "snack", "minum", "warteg") to listOf("Food", "Makanan"),
                listOf("belanja bulanan", "groceries", "supermarket", "indomaret", "alfamart", "sayur", "buah", "sembako") to listOf("Groceries", "Belanja Bulanan", "Kebutuhan"),
                listOf("bensin", "pertalite", "pertamax", "gojek", "grab", "ojek", "parkir", "tol", "kereta", "krl", "mrt", "transport", "taksi") to listOf("Transportation", "Transportasi"),
                listOf("listrik", "pln", "token", "air", "pdam", "internet", "wifi", "indihome", "pulsa", "tagihan", "bill") to listOf("Bills", "Tagihan"),
                listOf("buku", "kursus", "kuliah", "sekolah", "education", "seminar") to listOf("Education", "Pendidikan"),
                listOf("obat", "apotek", "dokter", "klinik", "rumah sakit", "health", "medical", "vitamin") to listOf("Health", "Kesehatan"),
                listOf("netflix", "spotify", "youtube", "icloud", "disney", "langganan", "subscription") to listOf("Subscriptions", "Langganan"),
                listOf("nonton", "bioskop", "film", "cinema", "konser", "entertainment") to listOf("Entertainment", "Hiburan"),
                listOf("baju", "sepatu", "tokopedia", "shopee", "shopping", "lazada", "mall") to listOf("Shopping", "Belanja"),
                listOf("game", "hobi", "hobby", "steam", "olahraga", "gym") to listOf("Hobbies", "Hobi"),
                listOf("tiket", "pesawat", "hotel", "liburan", "travel", "holiday") to listOf("Travel", "Liburan"),
                listOf("donasi", "zakat", "sedekah", "hadiah", "kado", "gift", "donation") to listOf("Gifts & Donations", "Donasi", "Hadiah")
            )
        }

        for ((keywords, catHints) in keywordToCategoryHint) {
            if (keywords.any { lower.contains(it) }) {
                val found = matchingGroup.firstOrNull { cat ->
                    catHints.any { hint -> cat.name.contains(hint, ignoreCase = true) }
                }
                if (found != null) return found
            }
        }

        return matchingGroup.firstOrNull {
            it.name.contains("Other", ignoreCase = true) || it.name.contains("Lainnya", ignoreCase = true)
        } ?: matchingGroup.firstOrNull()
    }

    private fun buildCleanTitle(
        trimmed: String,
        amountSpan: String?,
        detectedType: TransactionType,
        matchedAccounts: List<AccountEntity>,
        isIndonesian: Boolean
    ): String {
        if (trimmed.isBlank()) {
            return when (detectedType) {
                TransactionType.TRANSFER -> if (isIndonesian) "Transfer Internal" else "Internal Transfer"
                TransactionType.DEBT_PAYMENT -> if (isIndonesian) "Pembayaran Hutang" else "Debt Payment"
                TransactionType.INCOME -> if (isIndonesian) "Pemasukan" else "Income"
                else -> if (isIndonesian) "Pengeluaran" else "Expense"
            }
        }
        var result = trimmed
        if (!amountSpan.isNullOrBlank()) {
            result = result.replace(amountSpan, " ", ignoreCase = true)
        }
        result = result
            .replace(Regex("""\b\d+\s*(hari lalu|days? ago)\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\b(hari ini|kemarin lusa|kemarin|today|yesterday)\b""", RegexOption.IGNORE_CASE), " ")
        for (acc in matchedAccounts) {
            for (alias in buildAccountAliases(acc)) {
                result = result.replace(
                    Regex("""\b(pakai|pake|dari|ke|via|dengan|using|from|to)?\s*${Regex.escape(alias)}\b""", RegexOption.IGNORE_CASE),
                    " "
                )
            }
        }
        result = result.replace(Regex("""\s+"""), " ").trim(' ', '-', ',', '.')
        return if (result.isBlank()) {
            when (detectedType) {
                TransactionType.TRANSFER -> if (isIndonesian) "Transfer Internal" else "Internal Transfer"
                TransactionType.DEBT_PAYMENT -> if (isIndonesian) "Pembayaran Hutang" else "Debt Payment"
                TransactionType.INCOME -> if (isIndonesian) "Pemasukan" else "Income"
                else -> if (isIndonesian) "Pengeluaran" else "Expense"
            }
        } else {
            result.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        }
    }
}
