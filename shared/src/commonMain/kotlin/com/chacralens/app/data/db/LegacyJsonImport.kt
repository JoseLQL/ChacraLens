package com.chacralens.app.data.db

import androidx.sqlite.SQLiteConnection
import com.chacralens.app.data.db.SqliteAnalysisRepository.Companion.insertAnalysis
import com.chacralens.app.data.db.SqliteFollowUpRepository.Companion.insertFollowUp
import com.chacralens.app.data.db.SqliteSettingsRepository.Companion.writeSettings
import com.chacralens.app.data.storage.FileStore
import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.FarmCode
import com.chacralens.app.domain.model.FarmSettings
import com.chacralens.app.domain.model.FollowUp
import com.chacralens.app.domain.model.SyncStatus
import com.chacralens.app.ml.DiagnosisEngine
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Serializable
internal data class LegacyAnalysis(
    val id: String,
    val createdAtMillis: Long,
    val probabilities: List<Float>,
    val syncStatus: String,
)

@Serializable
internal data class LegacyFollowUp(
    val id: String,
    val baselineId: String,
    val dueAtMillis: Long,
    val followUpAnalysisId: String? = null,
)

@Serializable
internal data class LegacySettings(val farmCode: String = "")

/**
 * One-time import of the JSON files used before SQLite (analyses.json, follow_ups.json, settings.json),
 * so updating the app keeps the farmer's history. Each file is deleted once its rows are in the database.
 */
class LegacyJsonImport(private val files: FileStore) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend operator fun invoke(conn: SQLiteConnection) {
        readList(ANALYSES, LegacyAnalysis.serializer())?.let { records ->
            conn.transaction {
                records.forEach { record ->
                    conn.insertAnalysis(
                        Analysis(
                            id = record.id,
                            createdAtMillis = record.createdAtMillis,
                            prediction = DiagnosisEngine.toPrediction(record.probabilities.toFloatArray()),
                            syncStatus = SyncStatus.entries.firstOrNull { it.name == record.syncStatus } ?: SyncStatus.LOCAL_ONLY,
                        ),
                    )
                }
            }
            files.delete(ANALYSES)
        }
        readList(FOLLOW_UPS, LegacyFollowUp.serializer())?.let { records ->
            conn.transaction {
                records.forEach { conn.insertFollowUp(FollowUp(it.id, it.baselineId, it.dueAtMillis, it.followUpAnalysisId)) }
            }
            files.delete(FOLLOW_UPS)
        }
        readList(SETTINGS, LegacySettings.serializer())?.firstOrNull()?.let { record ->
            // Old 4-digit codes are guessable: keep the random code created when the database opened.
            if (!FarmCode.needsNewCode(record.farmCode)) conn.transaction { conn.writeSettings(FarmSettings(record.farmCode)) }
            files.delete(SETTINGS)
        }
    }

    private suspend fun <T> readList(path: String, serializer: KSerializer<T>): List<T>? {
        val text = files.read(path)?.decodeToString() ?: return null
        return runCatching { json.decodeFromString(ListSerializer(serializer), text) }.getOrDefault(emptyList())
    }

    private companion object {
        const val ANALYSES = "analyses.json"
        const val FOLLOW_UPS = "follow_ups.json"
        const val SETTINGS = "settings.json"
    }
}
