package com.chacralens.app.domain.usecase

import com.chacralens.app.domain.model.AssistantEntry
import com.chacralens.app.ml.DiseaseLabel

/**
 * Offline question matching: picks the curated entry whose keywords best match the question.
 * It never generates text, so it cannot invent doses or products; unknown questions get the fallback.
 */
object AssistantMatcher {
    private const val MIN_SCORE = 1.0
    private const val LONG_KEYWORD = 6
    private const val CONTEXT_BONUS = 0.25
    private const val SUGGESTION_COUNT = 4
    private val GeneralSuggestions = listOf("good_photo", "scouting", "uncertain", "rotation")
    private val Accents = mapOf('á' to 'a', 'é' to 'e', 'í' to 'i', 'ó' to 'o', 'ú' to 'u', 'ü' to 'u', 'ñ' to 'n')

    /**
     * Question words ("what is", "when"...). They only add to the score when a topic keyword
     * (roya, cogollero, foto...) also matches, so "¿qué es el algodón?" gets the fallback.
     */
    /**
     * Words that name each disease. An answer about one disease is only given when the question
     * names it, or when it is the user's last diagnosis: "¿qué es clima?" must not get the blight answer.
     */
    private val SubjectWords: Map<DiseaseLabel, List<String>> = mapOf(
        DiseaseLabel.COMMON_RUST to listOf("roya", "rust"),
        DiseaseLabel.LEAF_BLIGHT to listOf("tizon", "blight"),
        DiseaseLabel.GRAY_LEAF_SPOT to listOf("mancha gris", "gray leaf spot", "cercospora"),
        DiseaseLabel.INSECT_DAMAGE to listOf("cogollero", "gusano", "larva", "oruga", "insecto", "armyworm", "worm", "caterpillar", "insect"),
        DiseaseLabel.HEALTHY to listOf("sana", "sano", "saludable", "healthy"),
    )

    private val IntentWords = setOf(
        "que es", "como", "como se", "se ve", "saber", "cuando", "por que", "que hago",
        "what is", "how", "when", "why", "look", "know", "what do i do",
    )

    /** Lower case, no accents, only letters, digits and single spaces. */
    fun normalize(text: String): String =
        text.lowercase()
            .map { Accents[it] ?: it }
            .joinToString("") { if (it.isLetterOrDigit()) it.toString() else " " }
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ")

    /** Best entry for [query], preferring entries about [context] on ties; `null` if nothing matches. */
    fun bestMatch(query: String, entries: List<AssistantEntry>, context: DiseaseLabel? = null): AssistantEntry? {
        val padded = " ${normalize(query)} "
        return entries
            .map { entry -> entry to score(padded, entry, context) }
            .filter { (_, score) -> score >= MIN_SCORE }
            .maxByOrNull { (_, score) -> score }
            ?.first
    }

    /** Up to four suggested questions: first about [context], then general ones. */
    fun suggestions(entries: List<AssistantEntry>, context: DiseaseLabel?): List<AssistantEntry> {
        val about = if (context == null) {
            entries.filter { it.id in setOf("rust_identify", "armyworm_identify") }
        } else {
            entries.filter { it.label == context }
        }
        val general = GeneralSuggestions.mapNotNull { id -> entries.firstOrNull { it.id == id } }
        return (about + general).distinctBy { it.id }.take(SUGGESTION_COUNT)
    }

    private fun score(paddedQuery: String, entry: AssistantEntry, context: DiseaseLabel?): Double {
        val label = entry.label
        if (label != null && label != context && !mentions(paddedQuery, label)) return 0.0
        var topic = 0.0
        var intent = 0.0
        entry.keywords.forEach { raw ->
            val keyword = normalize(raw)
            if (keyword.isEmpty()) return@forEach
            val matches = paddedQuery.contains(" $keyword ") ||
                (keyword.length >= LONG_KEYWORD - 1 && keyword !in IntentWords && paddedQuery.contains(keyword))
            if (!matches) return@forEach
            val points = if (keyword.length >= LONG_KEYWORD) 1.5 else 1.0
            if (keyword in IntentWords) intent += points else topic += points
        }
        if (topic == 0.0) return 0.0
        val bonus = if (context != null && entry.label == context) CONTEXT_BONUS else 0.0
        return topic + intent + bonus
    }

    private fun mentions(paddedQuery: String, label: DiseaseLabel): Boolean =
        SubjectWords[label].orEmpty().any { word -> paddedQuery.contains(" $word ") || (word.length >= LONG_KEYWORD - 1 && paddedQuery.contains(word)) }
}
