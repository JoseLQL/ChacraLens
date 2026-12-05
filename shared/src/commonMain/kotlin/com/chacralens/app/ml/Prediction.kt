package com.chacralens.app.ml

/**
 * Result of classifying one leaf image.
 *
 * @property label class with the highest probability.
 * @property confidence probability of [label], between 0 and 1.
 * @property probabilities probability of every class.
 */
data class Prediction(
    val label: DiseaseLabel,
    val confidence: Float,
    val probabilities: Map<DiseaseLabel, Float>,
)
