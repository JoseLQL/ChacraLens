package com.chacralens.app.domain

import com.chacralens.app.domain.model.AssistantEntry
import com.chacralens.app.domain.usecase.AssistantMatcher
import com.chacralens.app.ml.DiseaseLabel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AssistantMatcherTest {
    private val entries = listOf(
        AssistantEntry("rust_prevent", DiseaseLabel.COMMON_RUST, listOf("roya", "prevenir", "evitar", "evito"), "q", "a"),
        AssistantEntry("armyworm_identify", DiseaseLabel.INSECT_DAMAGE, listOf("cogollero", "gusano", "larva", "que es"), "q", "a"),
        AssistantEntry("blight_identify", DiseaseLabel.LEAF_BLIGHT, listOf("tizon", "tizon foliar", "que es"), "q", "a"),
        AssistantEntry("blight_weather", DiseaseLabel.LEAF_BLIGHT, listOf("tizon", "clima", "cuando"), "q", "a"),
        AssistantEntry("good_photo", null, listOf("foto", "camara"), "q", "a"),
    )

    @Test
    fun normalizeRemovesAccentsAndPunctuation() {
        assertEquals("como evito la roya", AssistantMatcher.normalize("¿Cómo evito la ROYA?"))
    }

    @Test
    fun matchesByKeywords() {
        assertEquals("rust_prevent", AssistantMatcher.bestMatch("¿Cómo evito la roya?", entries)?.id)
        assertEquals("armyworm_identify", AssistantMatcher.bestMatch("hay un gusano en el cogollo", entries)?.id)
        assertEquals("good_photo", AssistantMatcher.bestMatch("como tomo la foto", entries)?.id)
    }

    @Test
    fun unknownQuestionReturnsNull() {
        assertNull(AssistantMatcher.bestMatch("¿cuánto cuesta la urea?", entries))
        // A question word alone ("qué es") must not match a topic.
        assertNull(AssistantMatcher.bestMatch("¿Qué es un algodón?", entries))
    }

    @Test
    fun diseaseAnswerNeedsTheDiseaseNamedOrDiagnosed() {
        // "clima" alone does not say which disease: no blight answer.
        assertNull(AssistantMatcher.bestMatch("¿Qué es clima?", entries))
        // With a blight diagnosis as context, the same question is about blight.
        assertEquals("blight_weather", AssistantMatcher.bestMatch("¿Qué clima?", entries, DiseaseLabel.LEAF_BLIGHT)?.id)
    }

    @Test
    fun definitionQuestionPicksDefinitionEntry() {
        assertEquals("blight_identify", AssistantMatcher.bestMatch("¿Qué es el tizón foliar?", entries)?.id)
        assertEquals("blight_weather", AssistantMatcher.bestMatch("¿Cuándo aparece el tizón por el clima?", entries)?.id)
    }

    @Test
    fun suggestionsStartWithContext() {
        val suggestions = AssistantMatcher.suggestions(entries, DiseaseLabel.INSECT_DAMAGE)
        assertEquals("armyworm_identify", suggestions.first().id)
    }
}
