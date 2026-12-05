package com.chacralens.app.domain.model

import com.chacralens.app.ml.DiseaseLabel

/** One curated question and answer of the offline assistant, already in the user's language. */
data class AssistantEntry(
    val id: String,
    val label: DiseaseLabel?,
    val keywords: List<String>,
    val question: String,
    val answer: String,
    /** Where the answer comes from, ready to show (e.g. "INIA Perú, ... (2020)"). */
    val source: String? = null,
)

/** The assistant's curated content in one language. */
data class KnowledgeBase(val entries: List<AssistantEntry>, val fallback: String)

/** One message of the assistant chat. */
sealed interface ChatMessage {
    data class User(val text: String) : ChatMessage
    data class Assistant(
        val text: String,
        val label: DiseaseLabel? = null,
        val source: String? = null,
    ) : ChatMessage
}
