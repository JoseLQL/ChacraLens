package com.chacralens.app.data.db

import androidx.sqlite.SQLiteConnection
import com.chacralens.app.domain.model.FarmSettings
import com.chacralens.app.domain.port.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.random.Random

/** Adapter: farm settings as key/value rows in the SQLite table `settings`. A farm code is created on first use. */
class SqliteSettingsRepository(private val db: ChacraDatabase) : SettingsRepository {

    override fun observe(): Flow<FarmSettings> = db.changes.map { db.read { conn -> conn.readSettings() } }

    override suspend fun current(): FarmSettings {
        val stored = db.read { conn -> conn.readSettings() }
        if (stored.farmCode.isNotBlank()) return stored
        val withCode = stored.copy(farmCode = "CHACRA-${Random.nextInt(1000, 10000)}")
        db.write { conn -> conn.writeSettings(withCode) }
        return withCode
    }

    override suspend fun update(transform: (FarmSettings) -> FarmSettings) {
        val updated = transform(current())
        db.write { conn -> conn.writeSettings(updated) }
    }

    internal companion object {
        private const val FARM_CODE = "farm_code"

        fun SQLiteConnection.writeSettings(settings: FarmSettings) {
            prepare("INSERT OR REPLACE INTO settings (key, value) VALUES (?, ?)").use { statement ->
                statement.bindText(1, FARM_CODE)
                statement.bindText(2, settings.farmCode)
                statement.step()
            }
        }

        private fun SQLiteConnection.readSettings(): FarmSettings =
            prepare("SELECT value FROM settings WHERE key = ?").use { statement ->
                statement.bindText(1, FARM_CODE)
                FarmSettings(farmCode = if (statement.step()) statement.getText(0) else "")
            }
    }
}
