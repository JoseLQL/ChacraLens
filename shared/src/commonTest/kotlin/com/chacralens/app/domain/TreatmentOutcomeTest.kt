package com.chacralens.app.domain

import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.SyncStatus
import com.chacralens.app.domain.model.TreatmentOutcome
import com.chacralens.app.domain.model.Verdict
import com.chacralens.app.ml.DiagnosisEngine
import com.chacralens.app.ml.DiseaseLabel
import com.chacralens.app.ml.probabilitiesFor
import kotlin.test.Test
import kotlin.test.assertEquals

class TreatmentOutcomeTest {

    private fun analysis(id: String, label: DiseaseLabel, confidence: Float) = Analysis(
        id = id,
        createdAtMillis = 0,
        prediction = DiagnosisEngine.toPrediction(probabilitiesFor(label, confidence)),
        syncStatus = SyncStatus.LOCAL_ONLY,
    )

    @Test
    fun rustGoingDownIsImproving() {
        val outcome = TreatmentOutcome.of("f", analysis("a", DiseaseLabel.COMMON_RUST, 0.94f), analysis("b", DiseaseLabel.HEALTHY, 0.9f))
        assertEquals(Verdict.IMPROVING, outcome.verdict)
        assertEquals(DiseaseLabel.COMMON_RUST, outcome.disease)
    }

    @Test
    fun smallChangeIsStable() {
        val outcome = TreatmentOutcome.of("f", analysis("a", DiseaseLabel.COMMON_RUST, 0.80f), analysis("b", DiseaseLabel.COMMON_RUST, 0.85f))
        assertEquals(Verdict.STABLE, outcome.verdict)
    }

    @Test
    fun rustGoingUpIsWorsening() {
        val outcome = TreatmentOutcome.of("f", analysis("a", DiseaseLabel.COMMON_RUST, 0.65f), analysis("b", DiseaseLabel.COMMON_RUST, 0.95f))
        assertEquals(Verdict.WORSENING, outcome.verdict)
    }
}
