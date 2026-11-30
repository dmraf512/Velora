package com.example.data.remote

import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundType
import java.util.Locale

data class IdentifierValidationResult(
    val isValid: Boolean,
    val reason: String? = null
)

data class DirectoryMatchSuggestion(
    val entry: MutualFundDirectoryEntry,
    val score: Double
)

object MutualFundMatcher {

    private val isinRegex = Regex("^[A-Z]{2}[A-Z0-9]{10}$")

    private val noiseTokens = setOf(
        "reksa", "dana", "reksadana", "rd", "pt", "tbk", "asset", "assets",
        "management", "manajemen", "investasi", "am", "mi", "indonesia",
        "fund", "funds", "mutual", "class", "kelas", "a", "b", "c"
    )

    fun isValidIsinFormat(isin: String?): Boolean {
        val clean = isin?.trim()?.uppercase(Locale.ROOT) ?: return false
        return isinRegex.matches(clean)
    }

    /**
     * Detects holdings affected by the pre-v1.4.5 bug where the full Product Name or OJK Name
     * was written into the `productCode` column.
     */
    fun isPollutedProductCode(holding: MutualFundHoldingEntity): Boolean {
        val code = holding.productCode?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        if (holding.ojkName != null && code.equals(holding.ojkName.trim(), ignoreCase = true)) return true
        return MutualFundNavParser.sanitizeProductCodeCandidate(
            raw = code,
            fundName = holding.fundName,
            slugId = holding.externalProviderId
        ) == null
    }

    /**
     * Validates holding identifiers by priority:
     * 1) Verified ISIN, 2) Verified External Provider ID, 3) Verified Official Product Code.
     *
     * A holding with a valid External Provider ID or ISIN MUST NOT be rejected solely because
     * its official productCode or ISIN is unavailable (or legacy-polluted with the fund name).
     */
    fun validateIdentifiers(holding: MutualFundHoldingEntity): IdentifierValidationResult {
        val isin = holding.isinCode?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
        val extId = holding.externalProviderId?.trim()?.takeIf { it.isNotEmpty() }
        val rawProdCode = holding.productCode?.trim()?.takeIf { it.isNotEmpty() }

        val validIsin = isin != null && isValidIsinFormat(isin)
        val validExtId = extId != null && MutualFundNavParser.splitPlatformIds(extId).any { token ->
            token.length >= 2 && !token.contains(',') && !token.contains(';')
        }
        val validProdCode = rawProdCode != null && MutualFundNavParser.sanitizeProductCodeCandidate(
            raw = rawProdCode,
            fundName = holding.fundName,
            slugId = extId
        ) != null

        if (validIsin || validExtId || validProdCode) {
            return IdentifierValidationResult(isValid = true)
        }

        if (isin != null && !isValidIsinFormat(isin)) {
            return IdentifierValidationResult(
                isValid = false,
                reason = "Invalid ISIN format: $isin"
            )
        }
        if (rawProdCode != null) {
            return IdentifierValidationResult(
                isValid = false,
                reason = "Product Code contains fund name or invalid format: $rawProdCode"
            )
        }
        if (extId != null) {
            return IdentifierValidationResult(
                isValid = false,
                reason = "Invalid External Provider ID format: $extId"
            )
        }
        return IdentifierValidationResult(
            isValid = false,
            reason = "No verified identifier (ISIN, External Provider ID, or Product Code)"
        )
    }

    fun hasValidIdentifiers(holding: MutualFundHoldingEntity): Boolean =
        validateIdentifiers(holding).isValid

    /**
     * Strict priority matching against NAV quotes:
     * 1) ISIN > 2) External Provider ID > 3) Product Code.
     * Name and investment manager are used ONLY as supporting verification,
     * never as the sole basis for automatic mapping.
     */
    fun matchQuoteForHolding(
        holding: MutualFundHoldingEntity,
        quotes: List<MutualFundNavQuote>
    ): MutualFundNavQuote? {
        if (!hasValidIdentifiers(holding) || quotes.isEmpty()) return null

        val hIsin = holding.isinCode?.trim()?.uppercase(Locale.ROOT)?.takeIf { isValidIsinFormat(it) }
        val hExtTokens = MutualFundNavParser.splitPlatformIds(holding.externalProviderId)
            .map { it.lowercase(Locale.ROOT) }
            .toSet()
        val hCode = MutualFundNavParser.sanitizeProductCodeCandidate(
            holding.productCode,
            holding.fundName,
            holding.externalProviderId
        )

        // Tier 1: ISIN
        if (hIsin != null) {
            val isinCandidates = quotes.filter { q ->
                val qIsin = q.isinCode?.trim()?.uppercase(Locale.ROOT)
                val qCode = q.productCode?.trim()?.uppercase(Locale.ROOT)
                qIsin == hIsin || (qIsin == null && qCode == hIsin)
            }
            pickVerifiedBestQuote(holding, isinCandidates)?.let { return it }
        }

        // Tier 2: External Provider ID (including split Bibit/Bareksa/Kontan/Makmur/slug IDs)
        if (hExtTokens.isNotEmpty()) {
            val extCandidates = quotes.filter { q ->
                val qExt = q.allExternalIdsLower()
                hExtTokens.any { it in qExt } ||
                    q.productCode?.trim()?.lowercase(Locale.ROOT) in hExtTokens
            }
            pickVerifiedBestQuote(holding, extCandidates)?.let { return it }
        }

        // Tier 3: Official Product Code / OJK Code
        if (hCode != null) {
            val codeCandidates = quotes.filter { q ->
                val qCode = q.productCode?.trim()?.uppercase(Locale.ROOT)
                val qOjk = q.ojkCode?.trim()?.uppercase(Locale.ROOT)
                val qIsin = q.isinCode?.trim()?.uppercase(Locale.ROOT)
                qCode == hCode || qOjk == hCode || qIsin == hCode
            }
            pickVerifiedBestQuote(holding, codeCandidates)?.let { return it }
        }

        return null
    }

    /**
     * Strict priority matching against Directory Entries:
     * 1) ISIN > 2) External Provider ID > 3) Product Code.
     * Name and manager act solely as supporting verification.
     */
    fun matchDirectoryEntryForHolding(
        holding: MutualFundHoldingEntity,
        directory: List<MutualFundDirectoryEntry>
    ): MutualFundDirectoryEntry? {
        if (!hasValidIdentifiers(holding) || directory.isEmpty()) return null

        val hIsin = holding.isinCode?.trim()?.uppercase(Locale.ROOT)?.takeIf { isValidIsinFormat(it) }
        val hExtTokens = MutualFundNavParser.splitPlatformIds(holding.externalProviderId)
            .map { it.lowercase(Locale.ROOT) }
            .toSet()
        val hCode = MutualFundNavParser.sanitizeProductCodeCandidate(
            holding.productCode,
            holding.fundName,
            holding.externalProviderId
        )

        if (hIsin != null) {
            val candidates = directory.filter { it.isinCode?.trim()?.uppercase(Locale.ROOT) == hIsin }
            pickVerifiedBestDirectory(holding, candidates)?.let { return it }
        }

        if (hExtTokens.isNotEmpty()) {
            val candidates = directory.filter { entry ->
                val entryIds = entry.allExternalIdsLower()
                hExtTokens.any { it in entryIds } ||
                    entry.productCode?.trim()?.lowercase(Locale.ROOT) in hExtTokens
            }
            pickVerifiedBestDirectory(holding, candidates)?.let { return it }
        }

        if (hCode != null) {
            val candidates = directory.filter { entry ->
                entry.productCode?.trim()?.uppercase(Locale.ROOT) == hCode ||
                    entry.ojkCode?.trim()?.uppercase(Locale.ROOT) == hCode ||
                    entry.isinCode?.trim()?.uppercase(Locale.ROOT) == hCode
            }
            pickVerifiedBestDirectory(holding, candidates)?.let { return it }
        }

        return null
    }

    /**
     * Finds the strongest verified directory candidate for legacy remediation UI so users can
     * inspect and confirm with 1 tap (never mutating identifiers silently).
     */
    fun findBestRemediationMatch(
        holding: MutualFundHoldingEntity,
        directory: List<MutualFundDirectoryEntry>
    ): DirectoryMatchSuggestion? {
        if (directory.isEmpty()) return null
        val idMatched = matchDirectoryEntryForHolding(holding, directory)
        if (idMatched != null) {
            val codeDiffers = holding.productCode != idMatched.productCode
            val extMissing = holding.externalProviderId.isNullOrBlank() && !idMatched.resolvedExternalId().isNullOrBlank()
            val isinMissing = holding.isinCode.isNullOrBlank() && !idMatched.isinCode.isNullOrBlank()
            val ojkNameMissing = holding.ojkName.isNullOrBlank() && !idMatched.ojkName.isNullOrBlank()
            if (codeDiffers || extMissing || isinMissing || ojkNameMissing || isPollutedProductCode(holding)) {
                return DirectoryMatchSuggestion(entry = idMatched, score = 1.0)
            }
            return null
        }
        return suggestMatchesForUnmappedHolding(holding, directory, limit = 1)
            .firstOrNull { it.score >= 0.65 }
    }

    /**
     * Used ONLY for UI search/suggestions so users can easily review and confirm matches
     * without having to memorize technical identifiers. Never auto-applies without confirmation.
     */
    fun suggestMatchesForUnmappedHolding(
        holding: MutualFundHoldingEntity,
        directory: List<MutualFundDirectoryEntry>,
        limit: Int = 8
    ): List<DirectoryMatchSuggestion> {
        if (directory.isEmpty()) return emptyList()
        val holdingNameTokens = tokenize("${holding.fundName} ${holding.ojkName.orEmpty()}")
        val holdingMgrTokens = tokenize(holding.fundManager)
        if (holdingNameTokens.isEmpty()) return emptyList()

        return directory.mapNotNull { entry ->
            val nameScore = computeTokenSimilarity(holdingNameTokens, tokenize(entry.allNamesCombined()))
            if (nameScore <= 0.15) return@mapNotNull null
            val mgrScore = if (holdingMgrTokens.isNotEmpty() && entry.manager.isNotBlank()) {
                computeTokenSimilarity(holdingMgrTokens, tokenize(entry.manager))
            } else 0.0
            val typeBonus = if (entry.fundType == holding.fundType ||
                (holding.fundType == MutualFundType.SHARIA && entry.isSharia)
            ) 0.1 else 0.0
            val totalScore = (nameScore * 0.72) + (mgrScore * 0.28) + typeBonus
            DirectoryMatchSuggestion(entry = entry, score = totalScore)
        }
            .sortedByDescending { it.score }
            .take(limit)
    }

    fun inferFundType(
        rawType: String?,
        isSharia: Boolean,
        fundName: String
    ): MutualFundType {
        val typeClean = rawType?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val nameClean = fundName.trim().lowercase(Locale.ROOT)
        return when {
            typeClean.contains("money market") || typeClean.contains("pasar uang") || typeClean == "mm" ->
                MutualFundType.MONEY_MARKET
            typeClean.contains("fixed income") || typeClean.contains("pendapatan tetap") ||
                typeClean.contains("bond") || typeClean.contains("obligasi") || typeClean == "fi" ->
                MutualFundType.FIXED_INCOME
            typeClean.contains("index") || typeClean.contains("indeks") || typeClean.contains("etf") ->
                MutualFundType.INDEX
            typeClean.contains("mixed") || typeClean.contains("balanced") || typeClean.contains("campuran") ->
                MutualFundType.BALANCED
            typeClean.contains("equity") || typeClean.contains("saham") || typeClean == "eq" ->
                MutualFundType.EQUITY
            typeClean.contains("sharia") || typeClean.contains("syariah") ->
                MutualFundType.SHARIA
            nameClean.contains("pasar uang") || nameClean.contains("money market") || nameClean.contains("liquid") ->
                MutualFundType.MONEY_MARKET
            nameClean.contains("obligasi") || nameClean.contains("pendapatan tetap") || nameClean.contains("fixed income") ->
                MutualFundType.FIXED_INCOME
            nameClean.contains("indeks") || nameClean.contains("index") || nameClean.contains("etf") ->
                MutualFundType.INDEX
            nameClean.contains("campuran") || nameClean.contains("balanced") || nameClean.contains("mixed") ->
                MutualFundType.BALANCED
            isSharia -> MutualFundType.SHARIA
            else -> MutualFundType.EQUITY
        }
    }

    fun isSupportingCompatible(
        holding: MutualFundHoldingEntity,
        candidateName: String,
        candidateManager: String
    ): Boolean {
        val hNameTokens = tokenize(holding.fundName)
        val cNameTokens = tokenize(candidateName)
        if (hNameTokens.isEmpty() || cNameTokens.isEmpty()) return true
        if (computeTokenSimilarity(hNameTokens, cNameTokens) > 0.0) return true

        val hMgrTokens = tokenize(holding.fundManager)
        val cMgrTokens = tokenize(candidateManager)
        return hMgrTokens.isNotEmpty() && cMgrTokens.isNotEmpty() &&
            computeTokenSimilarity(hMgrTokens, cMgrTokens) > 0.0
    }

    private fun pickVerifiedBestQuote(
        holding: MutualFundHoldingEntity,
        candidates: List<MutualFundNavQuote>
    ): MutualFundNavQuote? {
        if (candidates.isEmpty()) return null
        val compatible = candidates.filter {
            isSupportingCompatible(holding, it.productName, it.managerName)
        }
        if (compatible.isEmpty()) return null
        return compatible.maxWithOrNull(
            compareBy<MutualFundNavQuote> { supportingScore(holding, it.productName, it.managerName) }
                .thenBy { it.valuationDateMillis }
        )
    }

    private fun pickVerifiedBestDirectory(
        holding: MutualFundHoldingEntity,
        candidates: List<MutualFundDirectoryEntry>
    ): MutualFundDirectoryEntry? {
        if (candidates.isEmpty()) return null
        val compatible = candidates.filter {
            isSupportingCompatible(holding, it.allNamesCombined(), it.manager)
        }
        if (compatible.isEmpty()) return null
        return compatible.maxByOrNull { supportingScore(holding, it.allNamesCombined(), it.manager) }
    }

    private fun supportingScore(
        holding: MutualFundHoldingEntity,
        candidateName: String,
        candidateManager: String
    ): Double {
        val nScore = computeTokenSimilarity(tokenize(holding.fundName), tokenize(candidateName))
        val mScore = computeTokenSimilarity(tokenize(holding.fundManager), tokenize(candidateManager))
        return nScore * 2.0 + mScore
    }

    private fun tokenize(raw: String): Set<String> {
        return raw.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), " ")
            .split(" ")
            .map { it.trim() }
            .filter { it.length >= 2 && it !in noiseTokens }
            .toSet()
    }

    private fun computeTokenSimilarity(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        var matches = 0
        for (tA in a) {
            val hit = b.any { tB ->
                tA == tB || (tA.length >= 4 && tB.startsWith(tA)) || (tB.length >= 4 && tA.startsWith(tB))
            }
            if (hit) matches++
        }
        if (matches == 0) return 0.0
        val denom = minOf(a.size, b.size).coerceAtLeast(1)
        return (matches.toDouble() / denom.toDouble()).coerceIn(0.0, 1.0)
    }
}
