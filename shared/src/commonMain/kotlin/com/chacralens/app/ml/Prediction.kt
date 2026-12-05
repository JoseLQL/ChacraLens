package com.chacralens.app.ml

/**
 * Result of classifying one leaf image.
 *
 * @property label class with the highest probability.
 * @property confidence probability of [label], between 0 and 1.
 * @property probabilities probability of every class.
 * @property plantCoverage share of plant-colored pixels in the input (see [PlantColorCheck]).
 * @property rejectedByColorCheck `true` when the app reported "not a leaf" because of [plantCoverage],
 *   overriding the model.
 */
data class Prediction(
    val label: DiseaseLabel,
    val confidence: Float,
    val probabilities: Map<DiseaseLabel, Float>,
    val plantCoverage: Float = 1f,
    val rejectedByColorCheck: Boolean = false,
)
