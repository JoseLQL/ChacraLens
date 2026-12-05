package com.chacralens.app.domain.port

import com.chacralens.app.ml.DiseaseLabel
import com.chacralens.app.ml.Heatmap
import com.chacralens.app.ml.Prediction

/** Port: classifies an encoded leaf photo on the device. */
interface LeafDiagnoser {
    /** Diagnoses [imageBytes] (JPEG/PNG). Safe to call from any thread. */
    suspend fun diagnose(imageBytes: ByteArray): Prediction

    /** Explains which regions of [imageBytes] drove the [label] prediction. */
    suspend fun explain(imageBytes: ByteArray, label: DiseaseLabel): Heatmap
}
