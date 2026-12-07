package com.chacralens.app.domain.usecase

import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.Diagnosis
import com.chacralens.app.domain.port.AnalysisRepository
import com.chacralens.app.domain.port.DiagnosisSession
import com.chacralens.app.domain.port.CloudSync
import com.chacralens.app.domain.port.FollowUpRepository
import com.chacralens.app.domain.port.SettingsRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow

/** Observes saved analyses, newest first. */
class ObserveHistoryUseCase(private val repository: AnalysisRepository) {
    operator fun invoke(): Flow<List<Analysis>> = repository.observeAll()
}

/** Loads a saved analysis photo (for thumbnails). */
class LoadAnalysisImageUseCase(private val repository: AnalysisRepository) {
    suspend operator fun invoke(id: String): ByteArray? = repository.loadImage(id)
}

/** Makes a saved analysis the current diagnosis. Returns `false` if it no longer exists. */
class OpenAnalysisUseCase(
    private val repository: AnalysisRepository,
    private val session: DiagnosisSession,
) {
    suspend operator fun invoke(id: String): Boolean {
        val analysis = repository.get(id) ?: return false
        val image = repository.loadImage(id) ?: return false
        session.set(Diagnosis(image, analysis.prediction, inferenceMillis = null, savedId = analysis.id))
        return true
    }
}

/**
 * Deletes this farm's data everywhere: first in the cloud (otherwise the next sync would bring it
 * back), then on this device. Returns `false` when the cloud could not be reached; the local data
 * is deleted anyway.
 */
class ResetAllDataUseCase(
    private val repository: AnalysisRepository,
    private val followUps: FollowUpRepository,
    private val settings: SettingsRepository,
    private val cloud: CloudSync,
) {
    suspend operator fun invoke(): Boolean {
        val cloudDeleted = if (!cloud.isConfigured) {
            true
        } else {
            try {
                val code = settings.current().farmCode
                cloud.deleteFarm(code)
                // Without the delete policy the server answers "OK" and deletes nothing: check it.
                cloud.fetchFarm(code).isEmpty()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                false
            }
        }
        repository.deleteAll()
        followUps.deleteAll()
        return cloudDeleted
    }
}
