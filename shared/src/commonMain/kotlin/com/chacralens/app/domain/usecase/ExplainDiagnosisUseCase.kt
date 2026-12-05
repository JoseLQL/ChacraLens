package com.chacralens.app.domain.usecase

import com.chacralens.app.domain.model.Diagnosis
import com.chacralens.app.domain.port.LeafDiagnoser
import com.chacralens.app.ml.Heatmap
import kotlin.coroutines.cancellation.CancellationException

/** Computes the explainability heatmap of a diagnosis (about 50 model runs, a few seconds). */
class ExplainDiagnosisUseCase(private val diagnoser: LeafDiagnoser) {
    suspend operator fun invoke(diagnosis: Diagnosis): Result<Heatmap> =
        try {
            Result.success(diagnoser.explain(diagnosis.imageBytes, diagnosis.prediction.label))
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Result.failure(error)
        }
}
