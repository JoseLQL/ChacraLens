package com.chacralens.app.data.session

import com.chacralens.app.domain.model.Diagnosis
import com.chacralens.app.domain.port.DiagnosisSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Adapter: keeps the current diagnosis in memory (persistence comes with Room in Phase 3). */
class InMemoryDiagnosisSession : DiagnosisSession {
    private val state = MutableStateFlow<Diagnosis?>(null)

    override val current: StateFlow<Diagnosis?> = state.asStateFlow()

    override fun set(diagnosis: Diagnosis) {
        state.value = diagnosis
    }
}
