package com.chacralens.app.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.TreatmentOutcome
import com.chacralens.app.domain.usecase.ObserveHistoryUseCase
import com.chacralens.app.domain.usecase.ObserveTreatmentOutcomesUseCase
import com.chacralens.app.domain.usecase.OpenAnalysisUseCase
import com.chacralens.app.domain.usecase.SyncEngine
import com.chacralens.app.ml.DiseaseLabel
import com.chacralens.app.navigation.Destination
import com.chacralens.app.navigation.Navigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(
    observeHistory: ObserveHistoryUseCase,
    observeOutcomes: ObserveTreatmentOutcomesUseCase,
    private val openAnalysis: OpenAnalysisUseCase,
    private val navigator: Navigator,
    syncEngine: SyncEngine,
) : ViewModel() {
    init {
        // Fresh data from the farm's other devices every time History opens.
        syncEngine.requestSync()
    }

    /** Saved analyses, newest first; `null` while loading. */
    val analyses: StateFlow<List<Analysis>?> = observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Before/after comparisons, newest first. */
    val outcomes: StateFlow<List<TreatmentOutcome>> = observeOutcomes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val selectedFilter = MutableStateFlow<DiseaseLabel?>(null)

    /** Disease the list is filtered by, or `null` for all. */
    val filter: StateFlow<DiseaseLabel?> = selectedFilter.asStateFlow()

    fun onFilter(label: DiseaseLabel?) {
        selectedFilter.value = label
    }

    fun onOpen(id: String) {
        viewModelScope.launch {
            if (openAnalysis(id)) navigator.navigate(Destination.Result)
        }
    }
}
