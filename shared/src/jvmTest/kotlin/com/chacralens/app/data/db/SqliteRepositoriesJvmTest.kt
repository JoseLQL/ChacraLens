package com.chacralens.app.data.db

import com.chacralens.app.data.storage.FileStore
import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.FarmSettings
import com.chacralens.app.domain.model.FollowUp
import com.chacralens.app.domain.model.SyncStatus
import com.chacralens.app.ml.DiagnosisEngine
import com.chacralens.app.ml.DiseaseLabel
import com.chacralens.app.ml.probabilitiesFor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class MemoryFileStore(private val root: File) : FileStore {
    val files = mutableMapOf<String, ByteArray>()
    override suspend fun read(path: String): ByteArray? = files[path]
    override suspend fun write(path: String, bytes: ByteArray) {
        files[path] = bytes
    }
    override suspend fun delete(path: String) {
        files.keys.removeAll { it == path || it.startsWith("$path/") }
    }
    override fun absolutePath(path: String): String = File(root, path).path
}

class SqliteRepositoriesJvmTest {
    private val dir: File = Files.createTempDirectory("chacralens-db").toFile()
    private val files = MemoryFileStore(dir)
    private val databases = mutableListOf<ChacraDatabase>()

    private fun database() = ChacraDatabase(
        path = files.absolutePath("test.db"),
        onOpened = { LegacyJsonImport(files)(it) },
    ).also { databases += it }

    private fun analysis(id: String, time: Long, label: DiseaseLabel) = Analysis(
        id = id,
        createdAtMillis = time,
        prediction = DiagnosisEngine.toPrediction(probabilitiesFor(label, 0.9f)),
        syncStatus = SyncStatus.PENDING,
    )

    @AfterTest
    fun cleanUp() {
        databases.forEach { it.close() }
        dir.deleteRecursively()
    }

    @Test
    fun analysesPersistNewestFirstAcrossReopen() = runTest {
        val repository = SqliteAnalysisRepository(database(), files)
        repository.save(analysis("a", 1, DiseaseLabel.COMMON_RUST), byteArrayOf(1))
        repository.save(analysis("b", 2, DiseaseLabel.HEALTHY), byteArrayOf(2))
        repository.updateSyncStatus("a", SyncStatus.SYNCED)
        databases.forEach { it.close() }

        val reopened = SqliteAnalysisRepository(database(), files)
        val all = reopened.observeAll().first()

        assertEquals(listOf("b", "a"), all.map { it.id })
        assertEquals(DiseaseLabel.HEALTHY, all.first().prediction.label)
        assertEquals(SyncStatus.SYNCED, reopened.get("a")?.syncStatus)
        assertEquals(0.9f, reopened.get("a")!!.prediction.confidence, 1e-4f)
        assertContentEquals(byteArrayOf(1), reopened.loadImage("a"))
    }

    @Test
    fun deleteAllRemovesRowsAndPhotos() = runTest {
        val db = database()
        val analyses = SqliteAnalysisRepository(db, files)
        val followUps = SqliteFollowUpRepository(db)
        analyses.save(analysis("a", 1, DiseaseLabel.COMMON_RUST), byteArrayOf(1))
        followUps.save(FollowUp("f", baselineId = "a", dueAtMillis = 10))

        analyses.deleteAll()

        assertTrue(analyses.observeAll().first().isEmpty())
        assertNull(analyses.loadImage("a"))
        assertTrue(followUps.observeAll().first().isEmpty())
    }

    @Test
    fun followUpsInsertAndComplete() = runTest {
        val db = database()
        SqliteAnalysisRepository(db, files).save(analysis("a", 1, DiseaseLabel.COMMON_RUST), byteArrayOf(1))
        val repository = SqliteFollowUpRepository(db)
        repository.save(FollowUp("f", baselineId = "a", dueAtMillis = 10))
        repository.save(FollowUp("f", baselineId = "a", dueAtMillis = 10, followUpAnalysisId = "b"))

        assertEquals(1, repository.observeAll().first().size)
        assertEquals("b", repository.get("f")?.followUpAnalysisId)
    }

    @Test
    fun settingsCreateAFarmCodeOnce() = runTest {
        val repository = SqliteSettingsRepository(database())
        val first = repository.current().farmCode
        assertTrue(Regex("""CHACRA-[A-Z2-9]{4}-[A-Z2-9]{4}""").matches(first), first)
        assertEquals(first, repository.current().farmCode)

        repository.update { FarmSettings(farmCode = "MI-CHACRA") }
        assertEquals("MI-CHACRA", repository.observe().first().farmCode)
    }

    @Test
    fun changingTheFarmCodeSwitchesTheVisibleHistory() = runTest {
        val db = database()
        val analyses = SqliteAnalysisRepository(db, files)
        val settings = SqliteSettingsRepository(db)
        val firstCode = settings.current().farmCode
        analyses.save(analysis("mine", 1, DiseaseLabel.COMMON_RUST), byteArrayOf(1))

        settings.update { FarmSettings(farmCode = "OTRA-CHACRA-2026") }
        assertTrue(analyses.observeAll().first().isEmpty())
        analyses.save(analysis("theirs", 2, DiseaseLabel.HEALTHY), byteArrayOf(2))
        assertEquals(listOf("theirs"), analyses.observeAll().first().map { it.id })

        settings.update { FarmSettings(farmCode = firstCode) }
        assertEquals(listOf("mine"), analyses.observeAll().first().map { it.id })
    }

    @Test
    fun importsOldJsonFilesOnceAndDeletesThem() = runTest {
        files.files["analyses.json"] =
            """[{"id":"old","createdAtMillis":5,"probabilities":[0,0,0,0.95,0.05,0],"syncStatus":"SYNCED","zone":"IMPERIAL"}]"""
                .encodeToByteArray()
        files.files["follow_ups.json"] = """[{"id":"f","baselineId":"old","dueAtMillis":9}]""".encodeToByteArray()
        files.files["settings.json"] = """[{"farmCode":"CHACRA-1234","zone":null}]""".encodeToByteArray()

        val db = database()
        val old = SqliteAnalysisRepository(db, files).get("old")

        assertEquals(DiseaseLabel.COMMON_RUST, old?.prediction?.label)
        assertEquals(SyncStatus.SYNCED, old?.syncStatus)
        assertEquals("old", SqliteFollowUpRepository(db).get("f")?.baselineId)
        // Short legacy codes are guessable, so they are replaced by a long random one.
        val code = SqliteSettingsRepository(db).current().farmCode
        assertTrue(code != "CHACRA-1234" && code.length == "CHACRA-XXXX-XXXX".length, code)
        assertTrue(files.files.keys.none { it.endsWith(".json") })
    }
}
