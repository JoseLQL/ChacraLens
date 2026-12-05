package com.chacralens.app.domain.model

import com.chacralens.app.ml.DiseaseLabel

/** Days between a diagnosis and its follow-up photo. */
const val FOLLOW_UP_DAYS: Int = 7

/** One day in milliseconds. */
const val DAY_MILLIS: Long = 24L * 60 * 60 * 1000

/**
 * A treatment follow-up: re-photograph the same plant [FOLLOW_UP_DAYS] days after [baselineId].
 *
 * @property followUpAnalysisId the second analysis, once taken.
 */
data class FollowUp(
    val id: String,
    val baselineId: String,
    val dueAtMillis: Long,
    val followUpAnalysisId: String? = null,
) {
    val isCompleted: Boolean get() = followUpAnalysisId != null
}

/** An open follow-up with its first analysis. */
data class PendingFollowUp(val followUp: FollowUp, val baseline: Analysis)

/** How the treated disease evolved between two photos. */
enum class Verdict { IMPROVING, STABLE, WORSENING }

/**
 * Before/after comparison for the disease found in [before].
 *
 * @property delta change of that disease's probability, `after - before` (negative is better).
 */
data class TreatmentOutcome(
    val followUpId: String,
    val before: Analysis,
    val after: Analysis,
    val disease: DiseaseLabel,
    val delta: Float,
    val verdict: Verdict,
) {
    companion object {
        /** Drop of at least 20 points counts as improving. */
        const val IMPROVING_THRESHOLD: Float = -0.20f

        /** Rise of at least 10 points counts as worsening. */
        const val WORSENING_THRESHOLD: Float = 0.10f

        /** Compares two analyses of the same plant (SPEC §5). */
        fun of(followUpId: String, before: Analysis, after: Analysis): TreatmentOutcome {
            val disease = before.prediction.label
            val delta = (after.prediction.probabilities[disease] ?: 0f) - (before.prediction.probabilities[disease] ?: 0f)
            val verdict = when {
                delta <= IMPROVING_THRESHOLD -> Verdict.IMPROVING
                delta >= WORSENING_THRESHOLD -> Verdict.WORSENING
                else -> Verdict.STABLE
            }
            return TreatmentOutcome(followUpId, before, after, disease, delta, verdict)
        }
    }
}
