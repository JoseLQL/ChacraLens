package com.chacralens.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chacralens.app.domain.model.FarmSettings
import com.chacralens.app.domain.model.SyncState
import com.chacralens.app.domain.model.SyncStatus
import com.chacralens.app.domain.usecase.ObserveHistoryUseCase
import com.chacralens.app.domain.usecase.ObserveSettingsUseCase
import com.chacralens.app.domain.usecase.ResetAllDataUseCase
import com.chacralens.app.domain.usecase.SyncEngine
import com.chacralens.app.domain.usecase.UpdateFarmCodeUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    observeSettings: ObserveSettingsUseCase,
    observeHistory: ObserveHistoryUseCase,
    private val updateFarmCode: UpdateFarmCodeUseCase,
    private val resetAllData: ResetAllDataUseCase,
    private val syncEngine: SyncEngine,
) : ViewModel() {
    val settings: StateFlow<FarmSettings> = observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FarmSettings())

    val syncState: StateFlow<SyncState> = syncEngine.syncState

    /** Analyses not yet in the cloud. */
    val pendingCount: StateFlow<Int> = observeHistory()
        .map { all -> all.count { it.syncStatus != SyncStatus.SYNCED } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val resetDone = MutableStateFlow(false)
    val isResetDone: StateFlow<Boolean> = resetDone.asStateFlow()

    private val cloudResetFailed = MutableStateFlow(false)

    /** `true` when the last reset could not delete the cloud copy (no internet). */
    val isCloudResetFailed: StateFlow<Boolean> = cloudResetFailed.asStateFlow()

    /** Saves the code only when the user confirms it, never while typing. */
    fun onFarmCodeSaved(code: String) {
        viewModelScope.launch { updateFarmCode(code) }
    }

    fun onReset() {
        viewModelScope.launch {
            cloudResetFailed.value = !resetAllData()
            resetDone.value = true
        }
    }
}
