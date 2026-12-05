package com.chacralens.app.domain.usecase

import com.chacralens.app.domain.model.Diagnosis
import com.chacralens.app.domain.port.DiagnosisSession
import kotlinx.coroutines.flow.StateFlow

/** Observes the diagnosis currently shown on the Result screen. */
class ObserveCurrentDiagnosisUseCase(private val session: DiagnosisSession) {
    operator fun invoke(): StateFlow<Diagnosis?> = session.current
}
