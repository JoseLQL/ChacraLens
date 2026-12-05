package com.chacralens.app.data.catalog

import chacralens.shared.generated.resources.Res
import com.chacralens.app.domain.model.AssistantEntry
import com.chacralens.app.domain.model.KnowledgeBase
import com.chacralens.app.domain.port.KnowledgeBaseSource
import com.chacralens.app.ml.DiseaseLabel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.ExperimentalResourceApi

@Serializable
internal data class KnowledgeFile(
    val version: Int,
    /** Citation of each source id, shown under the answers that use it. */
    val sources: Map<String, String> = emptyMap(),
    val fallback: Map<String, String>,
    val entries: List<KnowledgeEntry>,
)

@Serializable
internal data class KnowledgeEntry(
    val id: String,
    val label: String? = null,
    val keywords: Map<String, List<String>>,
    val question: Map<String, String>,
    val answer: Map<String, String>,
    val sources: List<String> = emptyList(),
)

/** Adapter: reads `files/assistant.json` from compose resources once and caches it. */
class ResourceKnowledgeBaseSource : KnowledgeBaseSource {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private var cached: KnowledgeFile? = null

    override suspend fun load(language: String): KnowledgeBase {
        val file = mutex.withLock { cached ?: read().also { cached = it } }
        val lang = if (language == SPANISH) SPANISH else ENGLISH
        return KnowledgeBase(
            entries = file.entries.map { entry ->
                AssistantEntry(
                    id = entry.id,
                    label = entry.label?.let(DiseaseLabel::fromKey),
                    // Keywords of both languages, so mixed questions still match.
                    keywords = entry.keywords.values.flatten(),
                    question = entry.question[lang] ?: entry.question.getValue(ENGLISH),
                    answer = entry.answer[lang] ?: entry.answer.getValue(ENGLISH),
                    source = entry.sources.mapNotNull(file.sources::get).joinToString(" · ").ifEmpty { null },
                )
            },
            fallback = file.fallback[lang] ?: file.fallback.getValue(ENGLISH),
        )
    }

    @OptIn(ExperimentalResourceApi::class)
    private suspend fun read(): KnowledgeFile =
        json.decodeFromString(KnowledgeFile.serializer(), Res.readBytes(PATH).decodeToString())

    private companion object {
        const val PATH = "files/assistant.json"
        const val SPANISH = "es"
        const val ENGLISH = "en"
    }
}
