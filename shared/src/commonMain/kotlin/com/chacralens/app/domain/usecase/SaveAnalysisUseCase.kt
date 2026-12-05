package com.chacralens.app.domain.usecase

import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.Diagnosis
import com.chacralens.app.domain.model.SyncStatus
import com.chacralens.app.domain.port.AnalysisRepository
import com.chacralens.app.domain.port.DiagnosisSession
import com.chacralens.app.domain.port.IdTimeSource

/** Stores the current diagnosis, marks it as saved and schedules a cloud sync. Idempotent. */
class SaveAnalysisUseCase(
    private val repository: AnalysisRepository,
    private val session: DiagnosisSession,
    private val idTime: IdTimeSource,
    private val syncEngine: SyncEngine,
) {
    suspend operator fun invoke(diagnosis: Diagnosis): Analysis? {
        diagnosis.savedId?.let { return repository.get(it) }
        val analysis = Analysis(
            id = idTime.newId(),
            createdAtMillis = idTime.nowMillis(),
            prediction = diagnosis.prediction,
            syncStatus = if (syncEngine.isConfigured) SyncStatus.PENDING else SyncStatus.LOCAL_ONLY,
        )
        repository.save(analysis, diagnosis.imageBytes)
        session.set(diagnosis.savedAs(analysis.id))
        syncEngine.requestSync()
        return analysis
    }
}
