package com.example.domain

import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.DebtInstallmentEntity
import com.example.data.model.DebtPaymentEntity
import com.example.data.model.DebtProfileEntity
import com.example.data.model.DebtStatus
import com.example.data.model.InstallmentStatus
import kotlin.math.roundToLong

enum class PayoffStrategy {
    SNOWBALL,
    AVALANCHE
}

data class DebtOverviewItem(
    val profile: DebtProfileEntity,
    val account: AccountEntity?,
    val remainingBalance: Long,
    val totalInstallments: Int,
    val remainingInstallments: Int,
    val overdueInstallmentsCount: Int,
    val nextInstallment: DebtInstallmentEntity?,
    val paymentHistory: List<DebtPaymentEntity>,
    val effectiveStatus: DebtStatus
)

data class DebtTrackerSummary(
    val items: List<DebtOverviewItem>,
    val totalOutstandingBalance: Long,
    val totalOriginalPrincipal: Long,
    val totalInterestAndFees: Long,
    val overdueCount: Int
)

data class DebtPayoffStep(
    val monthIndex: Int,
    val totalRemainingBalance: Long,
    val monthlyInterestPaid: Long,
    val monthlyPrincipalPaid: Long
)

data class DebtPayoffComparison(
    val strategy: PayoffStrategy,
    val monthsToDebtFree: Int,
    val totalInterestPaid: Long,
    val timeline: List<DebtPayoffStep>,
    val orderOfPayoffNames: List<String>,
    val interestSavedVsMinimumOnly: Long,
    val monthsSavedVsMinimumOnly: Int
)

object DebtAndPayoffEngine {

    fun summarizeDebts(
        profiles: List<DebtProfileEntity>,
        accounts: List<AccountEntity>,
        installments: List<DebtInstallmentEntity>,
        payments: List<DebtPaymentEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): DebtTrackerSummary {
        val accMap = accounts.associateBy { it.id }
        val instByProfile = installments.groupBy { it.debtProfileId }
        val payByProfile = payments.groupBy { it.debtProfileId }

        val items = profiles.mapNotNull { profile ->
            val account = accMap[profile.accountId]
            if (account?.isDeleted == true) return@mapNotNull null

            val profInsts = instByProfile[profile.id].orEmpty().sortedBy { it.installmentNumber }
            val profPays = payByProfile[profile.id].orEmpty().sortedByDescending { it.paidAtMillis }

            // Remaining balance synchronizes cleanly with the authoritative LIABILITY account when present
            val remainingBal = account?.currentBalance ?: profile.outstandingPrincipal
            val unpaidInsts = profInsts.filter { it.installmentStatus != InstallmentStatus.PAID }
            val overdueInsts = unpaidInsts.filter {
                it.installmentStatus == InstallmentStatus.OVERDUE || it.dueDateMillis < nowMillis
            }
            val nextInst = unpaidInsts.minByOrNull { it.dueDateMillis }

            val status = when {
                remainingBal <= 0L -> DebtStatus.PAID_OFF
                overdueInsts.isNotEmpty() -> DebtStatus.OVERDUE
                profile.nextDueDateMillis != null && profile.nextDueDateMillis < nowMillis && remainingBal > 0L -> DebtStatus.OVERDUE
                else -> DebtStatus.ACTIVE
            }

            DebtOverviewItem(
                profile = profile,
                account = account,
                remainingBalance = remainingBal,
                totalInstallments = maxOf(profile.totalInstallmentsCount, profInsts.size),
                remainingInstallments = if (profInsts.isNotEmpty()) unpaidInsts.size else profile.remainingInstallmentsCount,
                overdueInstallmentsCount = overdueInsts.size,
                nextInstallment = nextInst,
                paymentHistory = profPays,
                effectiveStatus = status
            )
        }

        // Also include standalone LIABILITY accounts without an explicit DebtProfileEntity yet
        val profiledAccountIds = profiles.map { it.accountId }.toHashSet()
        val unprofiledLiabilities = accounts
            .filter { !it.isDeleted && it.type == AccountType.LIABILITY && it.id !in profiledAccountIds }
            .map { acc ->
                val synth = DebtProfileEntity(
                    id = -acc.id,
                    accountId = acc.id,
                    lenderName = acc.name,
                    originalPrincipal = acc.initialBalance.coerceAtLeast(acc.currentBalance),
                    outstandingPrincipal = acc.currentBalance,
                    minimumPayment = maxOf(50_000L, (acc.currentBalance * 0.05).roundToLong()),
                    debtStatus = if (acc.currentBalance <= 0L) DebtStatus.PAID_OFF else DebtStatus.ACTIVE
                )
                DebtOverviewItem(
                    profile = synth,
                    account = acc,
                    remainingBalance = acc.currentBalance,
                    totalInstallments = 1,
                    remainingInstallments = if (acc.currentBalance > 0L) 1 else 0,
                    overdueInstallmentsCount = 0,
                    nextInstallment = null,
                    paymentHistory = emptyList(),
                    effectiveStatus = synth.debtStatus
                )
            }

        val allItems = items + unprofiledLiabilities
        return DebtTrackerSummary(
            items = allItems,
            totalOutstandingBalance = allItems.sumOf { it.remainingBalance },
            totalOriginalPrincipal = allItems.sumOf { maxOf(it.profile.originalPrincipal, it.remainingBalance) },
            totalInterestAndFees = allItems.sumOf { it.profile.totalAccruedInterest + it.profile.totalFeesCharged },
            overdueCount = allItems.count { it.effectiveStatus == DebtStatus.OVERDUE }
        )
    }

    fun simulatePayoff(
        strategy: PayoffStrategy,
        debts: List<DebtOverviewItem>,
        extraMonthlyPayment: Long = 0L
    ): DebtPayoffComparison {
        val activeDebts = debts.filter { it.remainingBalance > 0L }
        if (activeDebts.isEmpty()) {
            return DebtPayoffComparison(strategy, 0, 0L, emptyList(), emptyList(), 0L, 0)
        }

        val baseline = runPayoffSimulation(strategy, activeDebts, extraBudget = 0L)
        val accelerated = runPayoffSimulation(strategy, activeDebts, extraBudget = extraMonthlyPayment.coerceAtLeast(0L))

        return accelerated.copy(
            interestSavedVsMinimumOnly = (baseline.totalInterestPaid - accelerated.totalInterestPaid).coerceAtLeast(0L),
            monthsSavedVsMinimumOnly = (baseline.monthsToDebtFree - accelerated.monthsToDebtFree).coerceAtLeast(0)
        )
    }

    private data class SimDebt(
        val name: String,
        var balance: Double,
        val aprPct: Double,
        val minPayment: Double
    )

    private fun runPayoffSimulation(
        strategy: PayoffStrategy,
        items: List<DebtOverviewItem>,
        extraBudget: Long
    ): DebtPayoffComparison {
        val simList = items.map {
            SimDebt(
                name = it.account?.name ?: it.profile.lenderName.ifBlank { "Debt #${it.profile.id}" },
                balance = it.remainingBalance.toDouble(),
                aprPct = it.profile.interestRateApr.coerceIn(0.0, 200.0),
                minPayment = maxOf(50_000L, it.profile.minimumPayment).toDouble()
            )
        }.toMutableList()

        val sortedOrder = when (strategy) {
            PayoffStrategy.SNOWBALL -> simList.sortedBy { it.balance }
            PayoffStrategy.AVALANCHE -> simList.sortedByDescending { it.aprPct }
        }.map { it.name }

        var totalInterest = 0.0
        val timeline = mutableListOf<DebtPayoffStep>()
        var month = 0
        val maxMonths = 240

        while (simList.any { it.balance > 0.5 } && month < maxMonths) {
            month++
            var monthInterest = 0.0
            var monthPrincipal = 0.0
            var availableSnowball = extraBudget.toDouble()

            // Accrue monthly interest
            for (d in simList) {
                if (d.balance <= 0.0) continue
                val interest = d.balance * (d.aprPct / 100.0 / 12.0)
                d.balance += interest
                monthInterest += interest
                totalInterest += interest
            }

            // Pay minimums first; unused freed minimums cascade into priority snowball
            for (d in simList) {
                if (d.balance <= 0.0) {
                    availableSnowball += d.minPayment
                    continue
                }
                val pay = minOf(d.balance, d.minPayment)
                d.balance -= pay
                monthPrincipal += pay
                if (d.minPayment > pay) {
                    availableSnowball += (d.minPayment - pay)
                }
            }

            // Apply extra / snowball budget by strategy order
            val orderedTargets = when (strategy) {
                PayoffStrategy.SNOWBALL -> simList.filter { it.balance > 0.5 }.sortedBy { it.balance }
                PayoffStrategy.AVALANCHE -> simList.filter { it.balance > 0.5 }.sortedByDescending { it.aprPct }
            }
            for (target in orderedTargets) {
                if (availableSnowball <= 0.5) break
                val extraPay = minOf(target.balance, availableSnowball)
                target.balance -= extraPay
                availableSnowball -= extraPay
                monthPrincipal += extraPay
            }

            timeline.add(
                DebtPayoffStep(
                    monthIndex = month,
                    totalRemainingBalance = simList.sumOf { maxOf(0.0, it.balance) }.roundToLong(),
                    monthlyInterestPaid = monthInterest.roundToLong(),
                    monthlyPrincipalPaid = monthPrincipal.roundToLong()
                )
            )
        }

        return DebtPayoffComparison(
            strategy = strategy,
            monthsToDebtFree = month,
            totalInterestPaid = totalInterest.roundToLong(),
            timeline = timeline,
            orderOfPayoffNames = sortedOrder,
            interestSavedVsMinimumOnly = 0L,
            monthsSavedVsMinimumOnly = 0
        )
    }
}
