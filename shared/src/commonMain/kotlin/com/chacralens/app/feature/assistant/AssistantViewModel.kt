package com.chacralens.app.feature.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chacralens.app.domain.model.AssistantEntry
import com.chacralens.app.domain.model.ChatMessage
import com.chacralens.app.domain.model.KnowledgeBase
import com.chacralens.app.domain.port.KnowledgeBaseSource
import com.chacralens.app.domain.usecase.AssistantMatcher
import com.chacralens.app.domain.usecase.ObserveCurrentDiagnosisUseCase
import com.chacralens.app.ml.DecisionRules
import com.chacralens.app.ml.DiseaseLabel
import com.chacralens.app.navigation.Destination
import com.chacralens.app.navigation.Navigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** UI state of the offline assistant. */
data class AssistantUiState(
    val context: DiseaseLabel? = null,
    val suggestions: List<AssistantEntry> = emptyList(),
    val messages: List<ChatMessage> = emptyList(),
)

class AssistantViewModel(
    private val knowledge: KnowledgeBaseSource,
    private val navigator: Navigator,
    observeCurrentDiagnosis: ObserveCurrentDiagnosisUseCase,
) : ViewModel() {
    private val state = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = state.asStateFlow()

    private var base: KnowledgeBase? = null
    private val currentDiagnosis = observeCurrentDiagnosis()

    /** Loads the content in [language] and suggests questions about the latest diagnosis. */
    fun onLanguage(language: String) {
        viewModelScope.launch {
            val loaded = knowledge.load(language)
            base = loaded
            val context = currentDiagnosis.value?.prediction
                ?.takeIf { !DecisionRules.isNotALeaf(it) && !DecisionRules.isUncertain(it) }
                ?.label
            state.update { it.copy(context = context, suggestions = AssistantMatcher.suggestions(loaded.entries, context)) }
        }
    }

    fun onAsk(question: String) {
        val loaded = base ?: return
        val text = question.trim()
        if (text.isEmpty()) return
        val match = AssistantMatcher.bestMatch(text, loaded.entries, state.value.context)
        val reply = match?.let { ChatMessage.Assistant(it.answer, it.label, it.source) } ?: ChatMessage.Assistant(loaded.fallback)
        state.update { it.copy(messages = it.messages + ChatMessage.User(text) + reply) }
    }

    fun onSuggestion(entry: AssistantEntry) {
        state.update {
            it.copy(messages = it.messages + ChatMessage.User(entry.question) + ChatMessage.Assistant(entry.answer, entry.label, entry.source))
        }
    }

    fun onOpenGuide(label: DiseaseLabel) {
        navigator.navigate(Destination.GuideDetail(label.key))
    }
}
