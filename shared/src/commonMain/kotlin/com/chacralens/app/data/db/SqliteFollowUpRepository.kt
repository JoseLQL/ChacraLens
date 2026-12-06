package com.chacralens.app.data.db

import androidx.sqlite.SQLiteConnection
import com.chacralens.app.domain.model.FollowUp
import com.chacralens.app.domain.port.FollowUpRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Adapter: treatment follow-ups in the SQLite table `follow_ups`. */
class SqliteFollowUpRepository(private val db: ChacraDatabase) : FollowUpRepository {

    override fun observeAll(): Flow<List<FollowUp>> = db.changes.map {
        db.read { conn -> conn.queryFollowUps(
            "SELECT $COLUMNS FROM follow_ups WHERE baseline_id IN " +
                "(SELECT id FROM analyses WHERE farm_code = ${ChacraDatabase.Schema.CURRENT_FARM}) ORDER BY due_at",
        ) }
    }

    override suspend fun save(followUp: FollowUp) {
        db.write { conn -> conn.insertFollowUp(followUp) }
    }

    override suspend fun get(id: String): FollowUp? = db.read { conn ->
        conn.queryFollowUps("SELECT $COLUMNS FROM follow_ups WHERE id = ?", id).firstOrNull()
    }

    override suspend fun deleteAll() {
        db.write { conn -> conn.prepare("DELETE FROM follow_ups").use { it.step() } }
    }

    internal companion object {
        private const val COLUMNS = "id, baseline_id, due_at, follow_up_analysis_id"

        fun SQLiteConnection.insertFollowUp(followUp: FollowUp) {
            prepare(
                "INSERT OR REPLACE INTO follow_ups (id, baseline_id, due_at, follow_up_analysis_id) VALUES (?, ?, ?, ?)",
            ).use { statement ->
                statement.bindText(1, followUp.id)
                statement.bindText(2, followUp.baselineId)
                statement.bindLong(3, followUp.dueAtMillis)
                followUp.followUpAnalysisId?.let { statement.bindText(4, it) } ?: statement.bindNull(4)
                statement.step()
            }
        }

        private fun SQLiteConnection.queryFollowUps(sql: String, id: String? = null): List<FollowUp> =
            prepare(sql).use { statement ->
                id?.let { statement.bindText(1, it) }
                buildList {
                    while (statement.step()) {
                        add(
                            FollowUp(
                                id = statement.getText(0),
                                baselineId = statement.getText(1),
                                dueAtMillis = statement.getLong(2),
                                followUpAnalysisId = if (statement.isNull(3)) null else statement.getText(3),
                            ),
                        )
                    }
                }
            }
    }
}
