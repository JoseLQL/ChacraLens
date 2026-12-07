package com.chacralens.app.feature.analyze

import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.PendingFollowUp
import com.chacralens.app.ml.DiseaseLabel

/** UI state of the Analyze screen. */
data class AnalyzeUiState(
    val isRunning: Boolean = false,
    val errorMessage: String? = null,
    val recent: List<Analysis> = emptyList(),
    val pendingFollowUps: List<PendingFollowUp> = emptyList(),
    val nowMillis: Long = 0L,
)

/** User actions on the Analyze screen. */
sealed interface AnalyzeEvent {
    data class SampleSelected(val label: DiseaseLabel) : AnalyzeEvent
    class ImageSelected(val bytes: ByteArray) : AnalyzeEvent
    class FollowUpImageSelected(val followUpId: String, val bytes: ByteArray) : AnalyzeEvent
    data class RecentOpened(val id: String) : AnalyzeEvent
    data object MessageDismissed : AnalyzeEvent
    data object FollowUpsOpened : AnalyzeEvent
    data object SettingsOpened : AnalyzeEvent
}
