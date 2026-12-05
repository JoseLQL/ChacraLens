package com.chacralens.app.data.storage

/** Port for the data layer: a private folder of the app on the device. Paths are relative. */
interface FileStore {
    suspend fun read(path: String): ByteArray?
    suspend fun write(path: String, bytes: ByteArray)

    /** Deletes the file or folder at [path] (folders recursively). Nothing happens if it does not exist. */
    suspend fun delete(path: String)

    /** Absolute path of [path] on the device (for the SQLite database file). */
    fun absolutePath(path: String): String
}
