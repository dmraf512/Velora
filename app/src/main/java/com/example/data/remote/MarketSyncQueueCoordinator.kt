package com.example.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Race-free atomic sync queue coordinator guaranteeing:
 * - Zero lost requests during RUNNING -> IDLE handoff (both check and clear under [queueLock])
 * - Never holding [queueLock] across suspending network or Room I/O
 * - FIFO single-fund priority ahead of coalesced full-portfolio syncs
 * - Deduplication of duplicate pending `fundId` requests with OR-merged toast intent
 * - Isolated per-caller [Deferred] cancellation & per-item exception recovery
 */
class MarketSyncQueueCoordinator(
    private val scope: CoroutineScope,
    private val runSingleSync: suspend (fundId: Long, showToast: Boolean) -> MutualFundSyncOutcome,
    private val runFullSync: suspend (showToast: Boolean) -> MarketSyncSummary
) {
    private data class PendingSingleEntry(
        val fundId: Long,
        var showToast: Boolean,
        val waiters: MutableList<CompletableDeferred<MutualFundSyncOutcome>> = mutableListOf()
    )

    private data class PendingFullEntry(
        var showToast: Boolean,
        val waiters: MutableList<CompletableDeferred<MarketSyncSummary>> = mutableListOf()
    )

    private val queueLock = Any()
    private var workerActive: Boolean = false
    private var workerGeneration: Long = 0L
    private val pendingSingles: LinkedHashMap<Long, PendingSingleEntry> = LinkedHashMap()
    private var pendingFullSync: PendingFullEntry? = null
    private var workerJob: Job? = null

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    fun enqueueSingleFund(fundId: Long, showToast: Boolean = false): Deferred<MutualFundSyncOutcome> {
        val waiter = CompletableDeferred<MutualFundSyncOutcome>()
        var shouldStartWorker = false
        var generationToStart = 0L

        synchronized(queueLock) {
            val existing = pendingSingles[fundId]
            if (existing != null) {
                existing.showToast = existing.showToast || showToast
                existing.waiters.add(waiter)
            } else {
                pendingSingles[fundId] = PendingSingleEntry(
                    fundId = fundId,
                    showToast = showToast,
                    waiters = mutableListOf(waiter)
                )
            }
            if (!workerActive) {
                workerActive = true
                workerGeneration += 1L
                generationToStart = workerGeneration
                _isSyncing.value = true
                shouldStartWorker = true
            }
        }

        waiter.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                detachSingleWaiter(fundId, waiter)
            }
        }

        if (shouldStartWorker) {
            startWorker(generationToStart)
        }
        return waiter
    }

    fun enqueueFullSync(showToast: Boolean = true): Deferred<MarketSyncSummary> {
        val waiter = CompletableDeferred<MarketSyncSummary>()
        var shouldStartWorker = false
        var generationToStart = 0L

        synchronized(queueLock) {
            val existing = pendingFullSync
            if (existing != null) {
                existing.showToast = existing.showToast || showToast
                existing.waiters.add(waiter)
            } else {
                pendingFullSync = PendingFullEntry(
                    showToast = showToast,
                    waiters = mutableListOf(waiter)
                )
            }
            if (!workerActive) {
                workerActive = true
                workerGeneration += 1L
                generationToStart = workerGeneration
                _isSyncing.value = true
                shouldStartWorker = true
            }
        }

        waiter.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                detachFullWaiter(waiter)
            }
        }

        if (shouldStartWorker) {
            startWorker(generationToStart)
        }
        return waiter
    }

    private fun detachSingleWaiter(fundId: Long, waiter: CompletableDeferred<MutualFundSyncOutcome>) {
        synchronized(queueLock) {
            val entry = pendingSingles[fundId] ?: return
            entry.waiters.remove(waiter)
            if (entry.waiters.isEmpty()) {
                pendingSingles.remove(fundId)
            }
        }
    }

    private fun detachFullWaiter(waiter: CompletableDeferred<MarketSyncSummary>) {
        synchronized(queueLock) {
            val entry = pendingFullSync ?: return
            entry.waiters.remove(waiter)
            if (entry.waiters.isEmpty()) {
                pendingFullSync = null
            }
        }
    }

    private fun startWorker(generation: Long) {
        val job = scope.launch {
            runDrainLoop(generation)
        }
        synchronized(queueLock) {
            if (workerActive && workerGeneration == generation) {
                workerJob = job
            }
        }
    }

    private suspend fun runDrainLoop(myGeneration: Long) {
        var completedCleanly = false
        try {
            while (true) {
                var nextSingle: PendingSingleEntry? = null
                var nextFull: PendingFullEntry? = null

                synchronized(queueLock) {
                    val firstKey = pendingSingles.keys.firstOrNull()
                    if (firstKey != null) {
                        nextSingle = pendingSingles.remove(firstKey)
                    } else if (pendingFullSync != null) {
                        nextFull = pendingFullSync
                        pendingFullSync = null
                    } else {
                        // Atomic RUNNING -> IDLE transition inside queueLock
                        workerActive = false
                        _isSyncing.value = false
                        workerJob = null
                        completedCleanly = true
                    }
                }

                if (completedCleanly || (nextSingle == null && nextFull == null)) {
                    break
                }

                nextSingle?.let { entry ->
                    executeSingle(entry)
                } ?: nextFull?.let { entry ->
                    executeFull(entry)
                }
            }
        } finally {
            if (!completedCleanly) {
                withContext(NonCancellable) {
                    var leftoverSingles: List<PendingSingleEntry> = emptyList()
                    var leftoverFull: PendingFullEntry? = null
                    synchronized(queueLock) {
                        if (workerActive && workerGeneration == myGeneration) {
                            leftoverSingles = pendingSingles.values.toList()
                            pendingSingles.clear()
                            leftoverFull = pendingFullSync
                            pendingFullSync = null
                            workerActive = false
                            _isSyncing.value = false
                            workerJob = null
                        }
                    }
                    if (leftoverSingles.isNotEmpty() || leftoverFull != null) {
                        val cancelEx = CancellationException("Sync worker terminated")
                        leftoverSingles.forEach { entry ->
                            entry.waiters.forEach { waiter -> waiter.completeExceptionally(cancelEx) }
                        }
                        leftoverFull?.waiters?.forEach { waiter -> waiter.completeExceptionally(cancelEx) }
                    }
                }
            }
        }
    }

    private suspend fun executeSingle(entry: PendingSingleEntry) {
        try {
            val outcome = runSingleSync(entry.fundId, entry.showToast)
            entry.waiters.forEach { waiter ->
                if (waiter.isActive) waiter.complete(outcome)
            }
        } catch (ce: CancellationException) {
            if (!scope.isActive) throw ce
            entry.waiters.forEach { waiter -> waiter.completeExceptionally(ce) }
        } catch (t: Throwable) {
            entry.waiters.forEach { waiter -> waiter.completeExceptionally(t) }
        }
    }

    private suspend fun executeFull(entry: PendingFullEntry) {
        try {
            val summary = runFullSync(entry.showToast)
            entry.waiters.forEach { waiter ->
                if (waiter.isActive) waiter.complete(summary)
            }
        } catch (ce: CancellationException) {
            if (!scope.isActive) throw ce
            entry.waiters.forEach { waiter -> waiter.completeExceptionally(ce) }
        } catch (t: Throwable) {
            entry.waiters.forEach { waiter -> waiter.completeExceptionally(t) }
        }
    }
}
