package com.chacralens.app.feature.followup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chacralens.app.domain.model.PendingFollowUp
import com.chacralens.app.domain.model.TreatmentOutcome
import com.chacralens.app.domain.port.IdTimeSource
import com.chacralens.app.domain.usecase.CompleteFollowUpUseCase
import com.chacralens.app.domain.usecase.ObservePendingFollowUpsUseCase
import com.chacralens.app.domain.usecase.ObserveTreatmentOutcomesUseCase
import com.chacralens.app.domain.usecase.OpenAnalysisUseCase
import com.chacralens.app.navigation.Destination
import com.chacralens.app.navigation.Navigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Treatment follow-ups: plants waiting for their control photo and finished comparisons. */
class FollowUpViewModel(
    observePending: ObservePendingFollowUpsUseCase,
    observeOutcomes: ObserveTreatmentOutcomesUseCase,
    private val completeFollowUp: CompleteFollowUpUseCase,
    private val openAnalysis: OpenAnalysisUseCase,
    private val navigator: Navigator,
    private val idTime: IdTimeSource,
) : ViewModel() {
    val pending: StateFlow<List<PendingFollowUp>?> = observePending()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val outcomes: StateFlow<List<TreatmentOutcome>> = observeOutcomes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val running = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = running.asStateFlow()

    private val error = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = error.asStateFlow()

    fun nowMillis(): Long = idTime.nowMillis()

    fun onPhoto(followUpId: String, imageBytes: ByteArray) {
        if (running.value) return
        running.value = true
        error.value = null
        viewModelScope.launch {
            val result = completeFollowUp(followUpId, imageBytes)
            running.value = false
            error.value = result.exceptionOrNull()?.message
            if (result.isSuccess) navigator.navigate(Destination.Result)
        }
    }

    fun onOpenOutcome(outcome: TreatmentOutcome) {
        viewModelScope.launch {
            if (openAnalysis(outcome.after.id)) navigator.navigate(Destination.Result)
        }
    }
}
