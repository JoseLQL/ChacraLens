package com.chacralens.app.feature.analyze

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chacralens.app.domain.model.Diagnosis
import com.chacralens.app.domain.port.IdTimeSource
import com.chacralens.app.domain.port.SampleImageSource
import com.chacralens.app.domain.usecase.CompleteFollowUpUseCase
import com.chacralens.app.domain.usecase.DiagnoseLeafUseCase
import com.chacralens.app.domain.usecase.ObserveHistoryUseCase
import com.chacralens.app.domain.usecase.ObservePendingFollowUpsUseCase
import com.chacralens.app.domain.usecase.OpenAnalysisUseCase
import com.chacralens.app.domain.usecase.SyncEngine
import com.chacralens.app.navigation.Destination
import com.chacralens.app.navigation.Navigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val RECENT_COUNT = 3

class AnalyzeViewModel(
    private val diagnoseLeaf: DiagnoseLeafUseCase,
    private val completeFollowUp: CompleteFollowUpUseCase,
    private val samples: SampleImageSource,
    private val openAnalysis: OpenAnalysisUseCase,
    private val navigator: Navigator,
    private val idTime: IdTimeSource,
    private val syncEngine: SyncEngine,
    observeHistory: ObserveHistoryUseCase,
    observePendingFollowUps: ObservePendingFollowUpsUseCase,
) : ViewModel() {
    private val state = MutableStateFlow(AnalyzeUiState(nowMillis = idTime.nowMillis()))
    val uiState: StateFlow<AnalyzeUiState> = state.asStateFlow()

    init {
        observeHistory()
            .onEach { all -> state.update { it.copy(recent = all.take(RECENT_COUNT), nowMillis = idTime.nowMillis()) } }
            .launchIn(viewModelScope)
        observePendingFollowUps()
            .onEach { pending -> state.update { it.copy(pendingFollowUps = pending, nowMillis = idTime.nowMillis()) } }
            .launchIn(viewModelScope)
        syncEngine.startAutoSync()
    }

    fun onEvent(event: AnalyzeEvent) {
        when (event) {
            is AnalyzeEvent.SampleSelected -> diagnoseAndOpen { diagnoseLeaf(samples.load(event.label)) }
            is AnalyzeEvent.ImageSelected -> diagnoseAndOpen { diagnoseLeaf(event.bytes) }
            is AnalyzeEvent.FollowUpImageSelected -> diagnoseAndOpen { completeFollowUp(event.followUpId, event.bytes) }
            is AnalyzeEvent.RecentOpened -> viewModelScope.launch {
                if (openAnalysis(event.id)) navigator.navigate(Destination.Result)
            }
            AnalyzeEvent.MessageDismissed -> state.update { it.copy(errorMessage = null) }
            AnalyzeEvent.FollowUpsOpened -> navigator.navigate(Destination.FollowUps)
            AnalyzeEvent.SettingsOpened -> navigator.navigate(Destination.Settings)
        }
    }

    private fun diagnoseAndOpen(action: suspend () -> Result<Diagnosis>) {
        if (state.value.isRunning) return
        state.update { it.copy(isRunning = true, errorMessage = null) }
        viewModelScope.launch {
            val result = action()
            state.update { it.copy(isRunning = false, errorMessage = result.exceptionOrNull()?.message) }
            if (result.isSuccess) navigator.navigate(Destination.Result)
        }
    }
}
