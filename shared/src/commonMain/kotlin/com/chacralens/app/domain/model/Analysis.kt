package com.chacralens.app.domain.model

import com.chacralens.app.ml.Prediction

/** Sync state of a stored analysis (SPEC §8.3). */
enum class SyncStatus { LOCAL_ONLY, PENDING, SYNCED, FAILED }

/**
 * A saved diagnosis.
 *
 * @property createdAtMillis creation time, epoch milliseconds.
 */
data class Analysis(
    val id: String,
    val createdAtMillis: Long,
    val prediction: Prediction,
    val syncStatus: SyncStatus,
)
