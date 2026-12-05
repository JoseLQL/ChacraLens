package com.chacralens.app.ml

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DiagnosisEngineTest {

    @Test
    fun labelsFollowModelOutputOrder() {
        val keys = DiseaseLabel.entries.map { it.key }
        assertEquals(listOf("dano_insectos", "mancha_gris", "no_hoja", "roya_comun", "sana", "tizon_foliar"), keys)
    }

    @Test
    fun diagnosePicksHighestProbability() {
        val decoder = FakeImageDecoder()
        val engine = DiagnosisEngine(decoder, FakeLeafClassifier(probabilitiesFor(DiseaseLabel.COMMON_RUST, 0.9f)))

        val prediction = engine.diagnose(byteArrayOf(1, 2, 3))

        assertEquals(DiseaseLabel.COMMON_RUST, prediction.label)
        assertEquals(0.9f, prediction.confidence)
        assertEquals(ModelSpec.CLASS_COUNT, prediction.probabilities.size)
        assertEquals(1, decoder.decodedCount)
    }

    @Test
    fun toPredictionRejectsWrongOutputSize() {
        assertFailsWith<IllegalArgumentException> { DiagnosisEngine.toPrediction(floatArrayOf(0.5f, 0.5f)) }
    }

    @Test
    fun closeReleasesClassifier() {
        val classifier = FakeLeafClassifier(probabilitiesFor(DiseaseLabel.HEALTHY, 0.99f))
        DiagnosisEngine(FakeImageDecoder(), classifier).close()
        assertTrue(classifier.closed)
    }

    @Test
    fun keysRoundTrip() {
        DiseaseLabel.entries.forEach { assertEquals(it, DiseaseLabel.fromKey(it.key)) }
        assertEquals(null, DiseaseLabel.fromKey("unknown"))
    }
}
