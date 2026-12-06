package com.chacralens.app.domain.port

import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

/** Port: stored analyses and their photos. Local storage is the source of truth. */
interface AnalysisRepository {
    /** All analyses, newest first. */
    fun observeAll(): Flow<List<Analysis>>

    /** Stores [analysis] with its photo (replaces one with the same id). */
    suspend fun save(analysis: Analysis, imageBytes: ByteArray)

    /** Analysis by [id], or `null`. */
    suspend fun get(id: String): Analysis?

    /** Photo of the analysis [id], or `null` if missing. */
    suspend fun loadImage(id: String): ByteArray?

    /** Changes the sync state of [id]. */
    suspend fun updateSyncStatus(id: String, status: SyncStatus)

    /** Marks every analysis as waiting for upload (after the farm code changes). */
    suspend fun markAllPending()

    /** Deletes every analysis and photo. */
    suspend fun deleteAll()
}
