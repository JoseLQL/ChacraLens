package com.chacralens.app.ml

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DecisionRulesTest {

    private fun prediction(label: DiseaseLabel, confidence: Float): Prediction =
        DiagnosisEngine.toPrediction(probabilitiesFor(label, confidence))

    @Test
    fun notALeafIsDetected() {
        assertTrue(DecisionRules.isNotALeaf(prediction(DiseaseLabel.NOT_A_LEAF, 0.95f)))
        assertFalse(DecisionRules.isNotALeaf(prediction(DiseaseLabel.COMMON_RUST, 0.95f)))
    }

    @Test
    fun lowConfidenceIsUncertain() {
        assertTrue(DecisionRules.isUncertain(prediction(DiseaseLabel.LEAF_BLIGHT, 0.59f)))
        assertFalse(DecisionRules.isUncertain(prediction(DiseaseLabel.LEAF_BLIGHT, 0.60f)))
    }

    @Test
    fun severityBuckets() {
        assertEquals(Severity.HEALTHY, DecisionRules.severity(prediction(DiseaseLabel.HEALTHY, 0.97f)))
        assertEquals(Severity.HIGH, DecisionRules.severity(prediction(DiseaseLabel.COMMON_RUST, 0.85f)))
        assertEquals(Severity.MODERATE, DecisionRules.severity(prediction(DiseaseLabel.COMMON_RUST, 0.70f)))
        assertEquals(Severity.UNKNOWN, DecisionRules.severity(prediction(DiseaseLabel.COMMON_RUST, 0.40f)))
        assertEquals(Severity.UNKNOWN, DecisionRules.severity(prediction(DiseaseLabel.NOT_A_LEAF, 0.99f)))
    }
}
