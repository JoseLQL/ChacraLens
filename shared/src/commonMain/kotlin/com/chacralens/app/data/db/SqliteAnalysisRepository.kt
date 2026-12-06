package com.chacralens.app.data.db

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import com.chacralens.app.data.storage.FileStore
import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.SyncStatus
import com.chacralens.app.domain.port.AnalysisRepository
import com.chacralens.app.ml.DiagnosisEngine
import com.chacralens.app.ml.DiseaseLabel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Adapter: [AnalysisRepository] on SQLite (table `analyses`) plus one JPEG file per analysis.
 * Behind the port, so domain and UI did not change when it replaced the JSON files.
 */
class SqliteAnalysisRepository(
    private val db: ChacraDatabase,
    private val files: FileStore,
) : AnalysisRepository {

    override fun observeAll(): Flow<List<Analysis>> = db.changes.map {
        db.read { conn -> conn.queryAnalyses("SELECT $COLUMNS FROM analyses WHERE farm_code = ${ChacraDatabase.Schema.CURRENT_FARM} ORDER BY created_at DESC") }
    }

    override suspend fun save(analysis: Analysis, imageBytes: ByteArray) {
        files.write(imagePath(analysis.id), imageBytes)
        db.write { conn -> conn.insertAnalysis(analysis) }
    }

    override suspend fun get(id: String): Analysis? = db.read { conn ->
        conn.queryAnalyses("SELECT $COLUMNS FROM analyses WHERE id = ?") { bindText(1, id) }.firstOrNull()
    }

    override suspend fun loadImage(id: String): ByteArray? = files.read(imagePath(id))?.takeIf { it.isNotEmpty() }

    override suspend fun updateSyncStatus(id: String, status: SyncStatus) {
        db.write { conn ->
            conn.prepare("UPDATE analyses SET sync_status = ? WHERE id = ?").use { statement ->
                statement.bindText(1, status.name)
                statement.bindText(2, id)
                statement.step()
            }
        }
    }

    override suspend fun markAllPending() {
        db.write { conn ->
            conn.prepare("UPDATE analyses SET sync_status = 'PENDING' WHERE farm_code = ${ChacraDatabase.Schema.CURRENT_FARM}").use { it.step() }
        }
    }

    override suspend fun deleteAll() {
        files.delete(IMAGES_DIR)
        db.write { conn ->
            conn.prepare("DELETE FROM follow_ups").use { it.step() }
            conn.prepare("DELETE FROM analyses").use { it.step() }
        }
    }

    private fun imagePath(id: String) = "$IMAGES_DIR/$id.jpg"

    internal companion object {
        const val IMAGES_DIR = "images"
        private const val COLUMNS = "id, created_at, probabilities, sync_status"

        /** Inserts or replaces [analysis] in the current farm; probabilities are kept in model output order. */
        fun SQLiteConnection.insertAnalysis(analysis: Analysis) {
            prepare(
                "INSERT OR REPLACE INTO analyses (id, created_at, label, confidence, probabilities, sync_status, farm_code) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ${ChacraDatabase.Schema.CURRENT_FARM})",
            ).use { statement ->
                statement.bindText(1, analysis.id)
                statement.bindLong(2, analysis.createdAtMillis)
                statement.bindText(3, analysis.prediction.label.key)
                statement.bindDouble(4, analysis.prediction.confidence.toDouble())
                statement.bindText(5, DiseaseLabel.entries.joinToString(",") { (analysis.prediction.probabilities[it] ?: 0f).toString() })
                statement.bindText(6, analysis.syncStatus.name)
                statement.step()
            }
        }

        private fun SQLiteConnection.queryAnalyses(sql: String, bind: SQLiteStatement.() -> Unit = {}): List<Analysis> =
            prepare(sql).use { statement ->
                statement.bind()
                buildList {
                    while (statement.step()) {
                        val probabilities = statement.getText(2).split(',').map { it.toFloatOrNull() ?: 0f }
                        add(
                            Analysis(
                                id = statement.getText(0),
                                createdAtMillis = statement.getLong(1),
                                prediction = DiagnosisEngine.toPrediction(probabilities.toFloatArray()),
                                syncStatus = SyncStatus.entries.firstOrNull { it.name == statement.getText(3) } ?: SyncStatus.LOCAL_ONLY,
                            ),
                        )
                    }
                }
            }
    }
}
