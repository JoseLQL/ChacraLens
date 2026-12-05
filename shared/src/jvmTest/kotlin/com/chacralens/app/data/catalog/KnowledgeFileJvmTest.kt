package com.chacralens.app.data.catalog

import com.chacralens.app.ml.DiseaseLabel
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

/** Checks the bundled assistant content: every answer is cited and complete in both languages. */
class KnowledgeFileJvmTest {
    private val file: KnowledgeFile = Json { ignoreUnknownKeys = true }.decodeFromString(
        KnowledgeFile.serializer(),
        File("src/commonMain/composeResources/files/assistant.json").readText(),
    )

    @Test
    fun everyEntryCitesKnownSources() {
        file.entries.forEach { entry ->
            assertTrue(entry.sources.isNotEmpty(), "${entry.id} has no source")
            entry.sources.forEach { id -> assertTrue(id in file.sources, "${entry.id} cites unknown source $id") }
        }
    }

    @Test
    fun everyEntryHasSpanishAndEnglish() {
        file.entries.forEach { entry ->
            listOf(entry.question, entry.answer).forEach { text ->
                assertTrue(text["es"].orEmpty().isNotBlank() && text["en"].orEmpty().isNotBlank(), entry.id)
            }
        }
    }

    @Test
    fun labelsAreKnownClasses() {
        file.entries.mapNotNull { it.label }.forEach { key ->
            assertTrue(DiseaseLabel.entries.any { it.key == key }, "unknown label $key")
        }
    }
}
