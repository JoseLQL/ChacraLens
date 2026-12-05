package com.chacralens.app.feature.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chacralens.app.domain.model.Diagnosis
import com.chacralens.app.domain.usecase.ExplainDiagnosisUseCase
import com.chacralens.app.domain.usecase.FollowUpLink
import com.chacralens.app.domain.usecase.ObserveCurrentDiagnosisUseCase
import com.chacralens.app.domain.usecase.ObserveFollowUpLinkUseCase
import com.chacralens.app.domain.usecase.SaveAnalysisUseCase
import com.chacralens.app.domain.usecase.StartFollowUpUseCase
import com.chacralens.app.ml.Heatmap
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Heatmap overlay state for one diagnosis. */
sealed interface HeatmapState {
    data object Hidden : HeatmapState
    data object Loading : HeatmapState
    class Shown(val heatmap: Heatmap) : HeatmapState
}

/** Exposes the current diagnosis, saves it, computes its heatmap and handles treatment follow-up. */
@OptIn(ExperimentalCoroutinesApi::class)
class ResultViewModel(
    observeCurrentDiagnosis: ObserveCurrentDiagnosisUseCase,
    private val saveAnalysis: SaveAnalysisUseCase,
    private val explainDiagnosis: ExplainDiagnosisUseCase,
    private val startFollowUp: StartFollowUpUseCase,
    observeFollowUpLink: ObserveFollowUpLinkUseCase,
) : ViewModel() {
    val diagnosis: StateFlow<Diagnosis?> = observeCurrentDiagnosis()

    /** Follow-up state of the shown diagnosis (scheduled, or part of a before/after comparison). */
    val followUpLink: StateFlow<FollowUpLink> = diagnosis
        .flatMapLatest { current ->
            current?.savedId?.let { observeFollowUpLink(it) } ?: flowOf(FollowUpLink.None)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FollowUpLink.None)

    private val saving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = saving.asStateFlow()

    private val heatmap = MutableStateFlow<HeatmapState>(HeatmapState.Hidden)
    val heatmapState: StateFlow<HeatmapState> = heatmap.asStateFlow()

    private var heatmapFor: ByteArray? = null
    private var cachedHeatmap: Heatmap? = null
    private var heatmapJob: Job? = null

    fun onSave() {
        val current = diagnosis.value ?: return
        if (saving.value || current.savedId != null) return
        saving.value = true
        viewModelScope.launch {
            try {
                saveAnalysis(current)
            } finally {
                saving.value = false
            }
        }
    }

    fun onStartFollowUp() {
        val current = diagnosis.value ?: return
        if (saving.value) return
        saving.value = true
        viewModelScope.launch {
            try {
                startFollowUp(current)
            } finally {
                saving.value = false
            }
        }
    }

    fun onToggleHeatmap() {
        val current = diagnosis.value ?: return
        if (heatmapFor !== current.imageBytes) {
            heatmapJob?.cancel()
            heatmapFor = current.imageBytes
            cachedHeatmap = null
            heatmap.value = HeatmapState.Hidden
        }
        when (heatmap.value) {
            is HeatmapState.Shown -> heatmap.value = HeatmapState.Hidden
            HeatmapState.Loading -> Unit
            HeatmapState.Hidden -> cachedHeatmap?.let { heatmap.value = HeatmapState.Shown(it) } ?: compute(current)
        }
    }

    /** Called when the screen shows a different photo, so a stale overlay is never drawn. */
    fun onDiagnosisShown(current: Diagnosis) {
        if (heatmapFor !== current.imageBytes) {
            heatmapJob?.cancel()
            heatmapFor = current.imageBytes
            cachedHeatmap = null
            heatmap.value = HeatmapState.Hidden
        }
    }

    private fun compute(current: Diagnosis) {
        heatmap.value = HeatmapState.Loading
        heatmapJob = viewModelScope.launch {
            explainDiagnosis(current)
                .onSuccess {
                    cachedHeatmap = it
                    heatmap.value = HeatmapState.Shown(it)
                }
                .onFailure { heatmap.value = HeatmapState.Hidden }
        }
    }
}
