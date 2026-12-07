package com.chacralens.app.data.remote

import com.chacralens.app.domain.model.Analysis
import com.chacralens.app.domain.model.SyncStatus
import com.chacralens.app.domain.port.CloudSync
import com.chacralens.app.domain.port.RemoteAnalysis
import com.chacralens.app.ml.DiagnosisEngine
import com.chacralens.app.ml.DiseaseLabel
import com.chacralens.app.ml.ModelSpec
import com.chacralens.app.platform.deviceKind
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@Serializable
internal data class AnalysisRow(
    val id: String,
    @SerialName("farm_code") val farmCode: String,
    val label: String,
    val confidence: Float,
    @SerialName("created_at") val createdAt: String,
    @SerialName("photo_path") val photoPath: String? = null,
    val device: String,
)

/**
 * Adapter: [CloudSync] over the Supabase REST APIs (PostgREST + Storage), with the public anon key.
 * Row Level Security on the server restricts every request to the rows of the farm code it sends (SPEC §8.2).
 */
class SupabaseCloudSync(
    private val client: HttpClient,
    projectUrl: String,
    private val anonKey: String,
) : CloudSync {
    /** Project URL without trailing `/` or `/rest/v1`, so a pasted REST URL also works. */
    private val baseUrl: String = projectUrl.trim().removeSuffix("/").removeSuffix("/rest/v1")

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    override val isConfigured: Boolean = baseUrl.startsWith("https://") && anonKey.isNotBlank()

    @OptIn(ExperimentalTime::class)
    override suspend fun upload(analysis: Analysis, farmCode: String, thumbnail: ByteArray?) {
        val photoPath = thumbnail?.let { bytes ->
            val path = "$farmCode/${analysis.id}.jpg"
            val response = client.post("$baseUrl/storage/v1/object/$BUCKET/$path") {
                authorize()
                contentType(ContentType.Image.JPEG)
                setBody(bytes)
            }
            val duplicate = response.status == HttpStatusCode.Conflict || response.bodyAsText().contains("Duplicate")
            if (!response.status.isSuccess() && !duplicate) response.fail("thumbnail upload")
            path
        }
        val row = AnalysisRow(
            id = analysis.id,
            farmCode = farmCode,
            label = analysis.prediction.label.key,
            confidence = analysis.prediction.confidence,
            createdAt = Instant.fromEpochMilliseconds(analysis.createdAtMillis).toString(),
            photoPath = photoPath,
            device = deviceKind,
        )
        val response = client.post("$baseUrl/rest/v1/analyses") {
            authorize()
            farm(farmCode)
            header("Prefer", "resolution=ignore-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(ListSerializer(AnalysisRow.serializer()), listOf(row)))
        }
        if (!response.status.isSuccess()) response.fail("analysis upload")
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun fetchFarm(farmCode: String): List<RemoteAnalysis> {
        val response = client.get("$baseUrl/rest/v1/analyses") {
            authorize()
            farm(farmCode)
            parameter("farm_code", "eq.$farmCode")
            parameter("order", "created_at.desc")
            parameter("limit", FETCH_LIMIT)
        }
        if (!response.status.isSuccess()) response.fail("farm fetch")
        return json.decodeFromString(ListSerializer(AnalysisRow.serializer()), response.bodyAsText()).mapNotNull { row ->
            val label = DiseaseLabel.fromKey(row.label) ?: return@mapNotNull null
            val analysis = Analysis(
                id = row.id,
                createdAtMillis = runCatching { Instant.parse(row.createdAt).toEpochMilliseconds() }.getOrDefault(0L),
                prediction = approximatePrediction(label, row.confidence),
                syncStatus = SyncStatus.SYNCED,
            )
            RemoteAnalysis(analysis, row.photoPath?.let { downloadThumbnail(it) })
        }
    }

    override suspend fun deleteFarm(farmCode: String) {
        val response = client.delete("$baseUrl/rest/v1/analyses") {
            authorize()
            farm(farmCode)
            parameter("farm_code", "eq.$farmCode")
        }
        if (!response.status.isSuccess()) response.fail("farm delete")
    }

    private suspend fun downloadThumbnail(path: String): ByteArray? = runCatching {
        val response = client.get("$baseUrl/storage/v1/object/public/$BUCKET/$path")
        if (response.status.isSuccess()) response.body<ByteArray>() else null
    }.getOrNull()

    private fun HttpRequestBuilder.authorize() {
        header("apikey", anonKey)
        // Legacy anon keys are JWTs and go in Authorization too; new sb_publishable_ keys only in apikey.
        if (anonKey.startsWith("eyJ")) header(HttpHeaders.Authorization, "Bearer $anonKey")
    }

    /**
     * Sends the farm code as a header: Row Level Security on the server only lets a request
     * insert or read rows of that code (see docs/supabase.sql), so other farms stay private.
     */
    private fun HttpRequestBuilder.farm(farmCode: String) {
        header(FARM_HEADER, farmCode)
    }

    private suspend fun HttpResponse.fail(what: String): Nothing =
        error("Cloud $what failed: HTTP ${status.value} ${bodyAsText().take(ERROR_BODY_LIMIT)}")

    private companion object {
        const val BUCKET = "leaf-thumbs"
        const val FARM_HEADER = "x-farm-code"
        const val FETCH_LIMIT = 100
        const val ERROR_BODY_LIMIT = 160

        /** The cloud keeps only label and confidence; spread the rest evenly. */
        fun approximatePrediction(label: DiseaseLabel, confidence: Float) = DiagnosisEngine.toPrediction(
            FloatArray(ModelSpec.CLASS_COUNT) { index ->
                if (index == label.ordinal) confidence else (1f - confidence) / (ModelSpec.CLASS_COUNT - 1)
            },
        )
    }
}
