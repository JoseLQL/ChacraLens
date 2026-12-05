package com.chacralens.app.domain.model

import com.chacralens.app.ml.Prediction

/**
 * A diagnosis shown on the Result screen.
 *
 * @property imageBytes the encoded photo that was analyzed.
 * @property prediction the model output.
 * @property inferenceMillis time spent on the device, or `null` when reopened from history.
 * @property savedId id of the stored [Analysis], or `null` if not saved yet.
 */
class Diagnosis(
    val imageBytes: ByteArray,
    val prediction: Prediction,
    val inferenceMillis: Long?,
    val savedId: String? = null,
) {
    /** Copy of this diagnosis marked as saved under [id]. */
    fun savedAs(id: String): Diagnosis = Diagnosis(imageBytes, prediction, inferenceMillis, id)
}
