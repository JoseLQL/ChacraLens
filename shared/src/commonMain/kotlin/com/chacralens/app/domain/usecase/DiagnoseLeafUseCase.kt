package com.chacralens.app.domain.usecase

import com.chacralens.app.domain.model.Diagnosis
import com.chacralens.app.domain.port.DiagnosisSession
import com.chacralens.app.domain.port.LeafDiagnoser
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.measureTimedValue

/** Diagnoses a photo and makes it the current diagnosis. */
class DiagnoseLeafUseCase(
    private val diagnoser: LeafDiagnoser,
    private val session: DiagnosisSession,
) {
    /** Returns the diagnosis, or a failure if the image could not be analyzed. */
    suspend operator fun invoke(imageBytes: ByteArray): Result<Diagnosis> =
        try {
            val timed = measureTimedValue { diagnoser.diagnose(imageBytes) }
            val diagnosis = Diagnosis(imageBytes, timed.value, timed.duration.inWholeMilliseconds)
            session.set(diagnosis)
            Result.success(diagnosis)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Result.failure(error)
        }
}
