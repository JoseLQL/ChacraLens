package com.chacralens.app.data.db

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The app's SQLite database (androidx.sqlite, bundled driver: same SQLite on Android and Desktop).
 * One connection, used by one coroutine at a time. Photos stay as files; only their metadata lives here.
 *
 * @param path database file on the device.
 * @param onOpened runs once, right after the schema exists, with the open connection
 *   (imports the data of older JSON-based versions). It must not call [read] or [write].
 */
class ChacraDatabase(
    private val path: String,
    private val driver: SQLiteDriver = BundledSQLiteDriver(),
    private val onOpened: suspend (SQLiteConnection) -> Unit = {},
) : AutoCloseable {
    private val mutex = Mutex()
    private var connection: SQLiteConnection? = null
    private val version = MutableStateFlow(0L)

    /** Changes every time data is written; repositories re-query on each value to stay observable. */
    val changes: StateFlow<Long> = version.asStateFlow()

    /** Runs a read on the database. */
    suspend fun <T> read(block: (SQLiteConnection) -> T): T = mutex.withLock {
        val db = openUnlocked()
        withContext(Dispatchers.Default) { block(db) }
    }

    /** Runs [block] in one transaction and notifies observers. */
    suspend fun <T> write(block: (SQLiteConnection) -> T): T {
        val result = mutex.withLock {
            val db = openUnlocked()
            withContext(Dispatchers.Default) { db.transaction(block) }
        }
        version.update { it + 1 }
        return result
    }

    override fun close() {
        connection?.close()
        connection = null
    }

    private suspend fun openUnlocked(): SQLiteConnection {
        connection?.let { return it }
        val db = withContext(Dispatchers.Default) {
            driver.open(path).also { db ->
                Schema.statements.forEach(db::execSQL)
                Schema.migrate(db)
            }
        }
        connection = db
        onOpened(db)
        return db
    }

    internal object Schema {
        val statements = listOf(
            """
            CREATE TABLE IF NOT EXISTS analyses (
                id TEXT PRIMARY KEY NOT NULL,
                created_at INTEGER NOT NULL,
                label TEXT NOT NULL,
                confidence REAL NOT NULL,
                probabilities TEXT NOT NULL,
                sync_status TEXT NOT NULL
            )
            """,
            "CREATE INDEX IF NOT EXISTS analyses_created_at ON analyses (created_at DESC)",
            """
            CREATE TABLE IF NOT EXISTS follow_ups (
                id TEXT PRIMARY KEY NOT NULL,
                baseline_id TEXT NOT NULL REFERENCES analyses (id) ON DELETE CASCADE,
                due_at INTEGER NOT NULL,
                follow_up_analysis_id TEXT
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS settings (
                key TEXT PRIMARY KEY NOT NULL,
                value TEXT NOT NULL
            )
            """,
        ).map { it.trimIndent() }

        /** Version stored in SQLite's `user_version`; raise it with each data migration below. */
        const val VERSION = 2

        /**
         * Data migrations between app versions.
         * 2: farm codes became long and the cloud key became (farm_code, id), so every analysis is
         *    uploaded again under the current code.
         */
        fun migrate(db: SQLiteConnection) {
            val current = db.prepare("PRAGMA user_version").use { if (it.step()) it.getLong(0).toInt() else 0 }
            if (current < 2) db.execSQL("UPDATE analyses SET sync_status = 'PENDING' WHERE sync_status = 'SYNCED'")
            if (current < VERSION) db.execSQL("PRAGMA user_version = $VERSION")
        }
    }
}

/** Runs [block] inside BEGIN/COMMIT, rolling back if it throws. */
internal fun <T> SQLiteConnection.transaction(block: (SQLiteConnection) -> T): T {
    execSQL("BEGIN IMMEDIATE TRANSACTION")
    return try {
        block(this).also { execSQL("COMMIT TRANSACTION") }
    } catch (error: Throwable) {
        execSQL("ROLLBACK TRANSACTION")
        throw error
    }
}
