package com.chacralens.app.ml

/** Severity used only to color the result in the UI (SPEC §3.1). */
enum class Severity { HEALTHY, MODERATE, HIGH, UNKNOWN }

/** Business rules applied on top of a raw [Prediction] (SPEC §3.1). */
object DecisionRules {
    /** Below this confidence the result is reported as uncertain. */
    const val UNCERTAIN_THRESHOLD: Float = 0.60f

    /** At or above this confidence a disease is shown as high severity. */
    const val HIGH_SEVERITY_THRESHOLD: Float = 0.85f

    /** `true` when the image does not contain a corn leaf. */
    fun isNotALeaf(prediction: Prediction): Boolean = prediction.label == DiseaseLabel.NOT_A_LEAF

    /** `true` when the model is not confident enough to trust the label. */
    fun isUncertain(prediction: Prediction): Boolean = prediction.confidence < UNCERTAIN_THRESHOLD

    /** Severity color bucket for [prediction]. */
    fun severity(prediction: Prediction): Severity = when {
        isNotALeaf(prediction) || isUncertain(prediction) -> Severity.UNKNOWN
        prediction.label == DiseaseLabel.HEALTHY -> Severity.HEALTHY
        prediction.confidence >= HIGH_SEVERITY_THRESHOLD -> Severity.HIGH
        else -> Severity.MODERATE
    }
}
