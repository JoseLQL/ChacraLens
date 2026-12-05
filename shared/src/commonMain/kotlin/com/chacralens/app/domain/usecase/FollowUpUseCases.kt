package com.chacralens.app.domain.usecase

import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.DAY_MILLIS
import com.chacralens.app.domain.model.Diagnosis
import com.chacralens.app.domain.model.FOLLOW_UP_DAYS
import com.chacralens.app.domain.model.FollowUp
import com.chacralens.app.domain.model.PendingFollowUp
import com.chacralens.app.domain.model.TreatmentOutcome
import com.chacralens.app.domain.port.AnalysisRepository
import com.chacralens.app.domain.port.FollowUpRepository
import com.chacralens.app.domain.port.IdTimeSource
import com.chacralens.app.ml.DecisionRules
import com.chacralens.app.ml.DiseaseLabel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** `true` when a diagnosis shows a disease worth following up. */
fun Diagnosis.canFollowUp(): Boolean {
    val prediction = prediction
    return !DecisionRules.isNotALeaf(prediction) &&
        !DecisionRules.isUncertain(prediction) &&
        prediction.label != DiseaseLabel.HEALTHY
}

/** Saves the diagnosis if needed and schedules a follow-up in [FOLLOW_UP_DAYS] days. */
class StartFollowUpUseCase(
    private val saveAnalysis: SaveAnalysisUseCase,
    private val followUps: FollowUpRepository,
    private val idTime: IdTimeSource,
) {
    suspend operator fun invoke(diagnosis: Diagnosis): FollowUp? {
        if (!diagnosis.canFollowUp()) return null
        val baseline = saveAnalysis(diagnosis) ?: return null
        val followUp = FollowUp(
            id = idTime.newId(),
            baselineId = baseline.id,
            dueAtMillis = baseline.createdAtMillis + FOLLOW_UP_DAYS * DAY_MILLIS,
        )
        followUps.save(followUp)
        return followUp
    }
}

/** Diagnoses the follow-up photo, saves it and links it to its follow-up. */
class CompleteFollowUpUseCase(
    private val diagnoseLeaf: DiagnoseLeafUseCase,
    private val saveAnalysis: SaveAnalysisUseCase,
    private val followUps: FollowUpRepository,
) {
    suspend operator fun invoke(followUpId: String, imageBytes: ByteArray): Result<Diagnosis> {
        val followUp = followUps.get(followUpId) ?: return Result.failure(IllegalStateException("Follow-up not found"))
        return diagnoseLeaf(imageBytes).mapCatching { diagnosis ->
            val saved = saveAnalysis(diagnosis) ?: error("Could not save the follow-up photo")
            followUps.save(followUp.copy(followUpAnalysisId = saved.id))
            diagnosis.savedAs(saved.id)
        }
    }
}

/** Open follow-ups with their first analysis, soonest due first. */
class ObservePendingFollowUpsUseCase(
    private val followUps: FollowUpRepository,
    private val analyses: AnalysisRepository,
) {
    operator fun invoke(): Flow<List<PendingFollowUp>> =
        combine(followUps.observeAll(), analyses.observeAll()) { all, stored ->
            val byId = stored.associateBy { it.id }
            all.filterNot { it.isCompleted }
                .mapNotNull { followUp -> byId[followUp.baselineId]?.let { PendingFollowUp(followUp, it) } }
                .sortedBy { it.followUp.dueAtMillis }
        }
}

/** Completed before/after comparisons, newest first. */
class ObserveTreatmentOutcomesUseCase(
    private val followUps: FollowUpRepository,
    private val analyses: AnalysisRepository,
) {
    operator fun invoke(): Flow<List<TreatmentOutcome>> =
        combine(followUps.observeAll(), analyses.observeAll()) { all, stored ->
            val byId: Map<String, Analysis> = stored.associateBy { it.id }
            all.mapNotNull { followUp ->
                val before = byId[followUp.baselineId]
                val after = followUp.followUpAnalysisId?.let(byId::get)
                if (before != null && after != null) TreatmentOutcome.of(followUp.id, before, after) else null
            }.sortedByDescending { it.after.createdAtMillis }
        }
}

/** Follow-up state of one saved analysis, for the Result screen. */
sealed interface FollowUpLink {
    data object None : FollowUpLink
    data object Scheduled : FollowUpLink
    data class Outcome(val outcome: TreatmentOutcome) : FollowUpLink
}

/** Tells whether [analysisId] has a scheduled follow-up or is part of a finished comparison. */
class ObserveFollowUpLinkUseCase(
    private val followUps: FollowUpRepository,
    private val outcomes: ObserveTreatmentOutcomesUseCase,
) {
    operator fun invoke(analysisId: String): Flow<FollowUpLink> =
        combine(followUps.observeAll(), outcomes()) { all, done ->
            done.firstOrNull { it.after.id == analysisId || it.before.id == analysisId }
                ?.let { FollowUpLink.Outcome(it) }
                ?: if (all.any { it.baselineId == analysisId }) FollowUpLink.Scheduled else FollowUpLink.None
        }
}
