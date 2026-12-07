package com.chacralens.app.domain.usecase

import com.chacralens.app.domain.model.SyncState
import com.chacralens.app.domain.model.SyncStatus
import com.chacralens.app.domain.port.AnalysisRepository
import com.chacralens.app.domain.port.CloudSync
import com.chacralens.app.domain.port.IdTimeSource
import com.chacralens.app.domain.port.SettingsRepository
import com.chacralens.app.domain.port.ThumbnailMaker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlin.coroutines.cancellation.CancellationException

/**
 * Offline-first sync (SPEC §8.3): local storage stays the source of truth; when the cloud is
 * configured and reachable, pending analyses are pushed, the farm's analyses from other devices
 * are pulled. Failures are recorded and retried later.
 */
class SyncEngine(
    private val analyses: AnalysisRepository,
    private val settings: SettingsRepository,
    private val cloud: CloudSync,
    private val thumbnails: ThumbnailMaker,
    private val idTime: IdTimeSource,
    private val scope: CoroutineScope,
) {
    private val mutex = Mutex()
    private var autoSync: Job? = null

    /** Set when a sync was requested while another one was running: it runs again right after. */
    private var requestedAgain = false
    private val state = MutableStateFlow(SyncState(isConfigured = cloud.isConfigured))

    val isConfigured: Boolean get() = cloud.isConfigured
    val syncState: StateFlow<SyncState> = state.asStateFlow()

    /** Starts a sync in the background; ignored when one is already running or the cloud is off. */
    fun requestSync() {
        if (!cloud.isConfigured) return
        scope.launch { syncNow() }
    }

    /**
     * Keeps the device in sync without user action: one sync now and then every [intervalMillis]
     * while the app runs, so analyses made on another device with the same farm code show up alone.
     * Calling it again does nothing.
     */
    fun startAutoSync(intervalMillis: Long = AUTO_SYNC_INTERVAL_MILLIS) {
        if (!cloud.isConfigured || autoSync?.isActive == true) return
        autoSync = scope.launch {
            while (isActive) {
                // One failed cycle (no network, server error) must never stop the loop.
                try {
                    syncNow()
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    state.update { it.copy(isSyncing = false, lastError = error.message ?: error::class.simpleName) }
                }
                delay(intervalMillis)
            }
        }
    }

    /** Runs one full sync. */
    suspend fun syncNow() {
        if (!cloud.isConfigured) return
        if (!mutex.tryLock()) {
            requestedAgain = true
            return
        }
        try {
            state.update { it.copy(isSyncing = true, lastError = null) }
            val farm = settings.current()
            val errors = mutableListOf<String>()
            val local = analyses.observeAll().first()

            local.filter { it.syncStatus != SyncStatus.SYNCED }.forEach { analysis ->
                attempt(errors) {
                    val thumbnail = analyses.loadImage(analysis.id)?.let { thumbnails.thumbnail(it) }
                    cloud.upload(analysis, farm.farmCode, thumbnail)
                    analyses.updateSyncStatus(analysis.id, SyncStatus.SYNCED)
                }.onFailure { analyses.updateSyncStatus(analysis.id, SyncStatus.FAILED) }
            }

            if (farm.farmCode.isNotBlank()) {
                attempt(errors) {
                    val known = local.map { it.id }.toSet()
                    cloud.fetchFarm(farm.farmCode)
                        .filter { it.analysis.id !in known }
                        .forEach { remote ->
                            analyses.save(remote.analysis.copy(syncStatus = SyncStatus.SYNCED), remote.thumbnail ?: ByteArray(0))
                        }
                }
            }

            state.update {
                it.copy(
                    isSyncing = false,
                    lastSyncedAtMillis = if (errors.isEmpty()) idTime.nowMillis() else it.lastSyncedAtMillis,
                    lastError = errors.firstOrNull(),
                )
            }
        } finally {
            mutex.unlock()
            if (requestedAgain) {
                requestedAgain = false
                requestSync()
            }
        }
    }

    private suspend fun attempt(errors: MutableList<String>, block: suspend () -> Unit): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            errors += error.message ?: error::class.simpleName.orEmpty()
            Result.failure(error)
        }

    private companion object {
        const val AUTO_SYNC_INTERVAL_MILLIS = 30_000L
    }
}
