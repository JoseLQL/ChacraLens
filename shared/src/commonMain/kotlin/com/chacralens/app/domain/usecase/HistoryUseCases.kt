package com.chacralens.app.domain.usecase

import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.Diagnosis
import com.chacralens.app.domain.port.AnalysisRepository
import com.chacralens.app.domain.port.DiagnosisSession
import com.chacralens.app.domain.port.FollowUpRepository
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

/** Deletes all local data (judges utility, SPEC §6). */
class ResetAllDataUseCase(
    private val repository: AnalysisRepository,
    private val followUps: FollowUpRepository,
) {
    suspend operator fun invoke() {
        repository.deleteAll()
        followUps.deleteAll()
    }
}
