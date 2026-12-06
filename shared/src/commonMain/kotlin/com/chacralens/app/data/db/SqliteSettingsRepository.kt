package com.chacralens.app.data.db

import androidx.sqlite.SQLiteConnection
import com.chacralens.app.domain.model.FarmCode
import com.chacralens.app.domain.model.FarmSettings
import com.chacralens.app.domain.port.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Adapter: farm settings as key/value rows in the SQLite table `settings`.
 * A random farm code is created on first use, and short codes of earlier versions are replaced.
 */
class SqliteSettingsRepository(private val db: ChacraDatabase) : SettingsRepository {

    /** Always emits a usable code: the first read creates it if needed (even with no cloud configured). */
    override fun observe(): Flow<FarmSettings> = db.changes.map { current() }.distinctUntilChanged()

    override suspend fun current(): FarmSettings {
        val stored = db.read { conn -> conn.readSettings() }
        if (!FarmCode.needsNewCode(stored.farmCode)) return stored
        val withCode = stored.copy(farmCode = FarmCode.generate())
        db.write { conn -> conn.writeSettings(withCode) }
        return withCode
    }

    override suspend fun update(transform: (FarmSettings) -> FarmSettings) {
        val updated = transform(current())
        db.write { conn -> conn.writeSettings(updated) }
    }

    internal companion object {
        private const val FARM_CODE = ChacraDatabase.Schema.FARM_CODE_KEY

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
