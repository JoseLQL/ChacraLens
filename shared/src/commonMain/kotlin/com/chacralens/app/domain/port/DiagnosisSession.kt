package com.chacralens.app.domain.port

import com.chacralens.app.domain.model.Diagnosis
import kotlinx.coroutines.flow.StateFlow

/** Port: holds the diagnosis currently shown on the Result screen. */
interface DiagnosisSession {
    /** Latest diagnosis, or `null` before the first one. */
    val current: StateFlow<Diagnosis?>

    /** Replaces the current diagnosis. */
    fun set(diagnosis: Diagnosis)
}
