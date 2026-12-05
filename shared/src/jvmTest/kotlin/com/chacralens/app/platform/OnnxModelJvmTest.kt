package com.chacralens.app.platform

import com.chacralens.app.ml.DiseaseLabel
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** End-to-end check of the real model on the bundled samples (Desktop runtime). */
class OnnxModelJvmTest {

    private val resources = File("src/commonMain/composeResources/files")

    @Test
    fun everySampleIsClassifiedCorrectly() {
        createDiagnosisEngine(File(resources, "best.onnx").readBytes()).use { engine ->
            DiseaseLabel.entries.forEach { expected ->
                val prediction = engine.diagnose(File(resources, "samples/${expected.key}.jpg").readBytes())
                assertEquals(expected, prediction.label, "Sample ${expected.key}")
                assertTrue(prediction.confidence > 0.6f, "Low confidence for ${expected.key}")
            }
        }
    }
}
