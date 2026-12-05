package com.chacralens.app.platform

import com.chacralens.app.data.storage.FileStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Adapter: [FileStore] on a private folder of the local file system. */
class LocalFileStore(private val root: File) : FileStore {
    override suspend fun read(path: String): ByteArray? = withContext(Dispatchers.IO) {
        resolve(path).takeIf { it.isFile }?.readBytes()
    }

    override suspend fun write(path: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
        val file = resolve(path)
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeBytes(bytes)
        if (!temp.renameTo(file)) {
            file.delete()
            temp.renameTo(file)
        }
        Unit
    }

    override suspend fun delete(path: String) = withContext(Dispatchers.IO) {
        resolve(path).deleteRecursively()
        Unit
    }

    override fun absolutePath(path: String): String = resolve(path).also { it.parentFile?.mkdirs() }.path

    private fun resolve(path: String): File {
        val file = File(root, path).canonicalFile
        require(file.path.startsWith(root.canonicalPath)) { "Path escapes the app folder: $path" }
        return file
    }
}
