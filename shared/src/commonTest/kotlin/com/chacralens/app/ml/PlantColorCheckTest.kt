package com.chacralens.app.ml

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlantColorCheckTest {
    private fun solid(color: Triple<Float, Float, Float>, size: Int = 8) =
        FakeImageDecoder(color).decodeToTensor(ByteArray(0), size)

    @Test
    fun greenLeafPasses() {
        assertEquals(1f, PlantColorCheck.coverage(solid(FakeImageDecoder.LEAF_GREEN), 8))
        assertTrue(PlantColorCheck.looksLikePlant(solid(FakeImageDecoder.LEAF_GREEN), 8))
    }

    @Test
    fun brownAndGrayAreNotPlants() {
        assertFalse(PlantColorCheck.looksLikePlant(solid(FakeImageDecoder.DOG_BROWN), 8))
        assertFalse(PlantColorCheck.looksLikePlant(solid(FakeImageDecoder.FLOOR_GRAY), 8))
        assertFalse(PlantColorCheck.looksLikePlant(solid(Triple(0f, 0f, 0f)), 8))
    }

    @Test
    fun yellowGreenCounts() {
        assertTrue(PlantColorCheck.isPlantColor(0.55f, 0.60f, 0.20f))
    }

    @Test
    fun engineOverridesModelWhenImageIsNotAPlant() {
        // The model says leaf blight with 90%, like it did for a photo of a dog.
        val classifier = FakeLeafClassifier(probabilitiesFor(DiseaseLabel.LEAF_BLIGHT, 0.9f))
        val prediction = DiagnosisEngine(FakeImageDecoder(FakeImageDecoder.DOG_BROWN), classifier).diagnose(ByteArray(0))

        assertEquals(DiseaseLabel.NOT_A_LEAF, prediction.label)
        assertTrue(prediction.rejectedByColorCheck)
        assertTrue(DecisionRules.isNotALeaf(prediction))
    }

    @Test
    fun engineTrustsModelOnLeaves() {
        val classifier = FakeLeafClassifier(probabilitiesFor(DiseaseLabel.LEAF_BLIGHT, 0.9f))
        val prediction = DiagnosisEngine(FakeImageDecoder(), classifier).diagnose(ByteArray(0))

        assertEquals(DiseaseLabel.LEAF_BLIGHT, prediction.label)
        assertFalse(prediction.rejectedByColorCheck)
    }
}
