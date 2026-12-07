package com.chacralens.app.domain.port

import com.chacralens.app.domain.model.Analysis

/** A remote analysis of the same farm, pulled to another device. */
class RemoteAnalysis(val analysis: Analysis, val thumbnail: ByteArray?)

/** Port: optional cloud backend (Supabase). Every call may fail; callers keep working offline. */
interface CloudSync {
    /** `false` when no backend is configured: the app runs 100% offline. */
    val isConfigured: Boolean

    /** Uploads [analysis] (anonymous) with an optional small JPEG [thumbnail]. Idempotent. */
    suspend fun upload(analysis: Analysis, farmCode: String, thumbnail: ByteArray?)

    /** Analyses of [farmCode] stored by any device. */
    suspend fun fetchFarm(farmCode: String): List<RemoteAnalysis>

    /** Deletes every analysis of [farmCode] from the cloud. */
    suspend fun deleteFarm(farmCode: String)
}

/** Port: makes small JPEG thumbnails for upload. */
interface ThumbnailMaker {
    /** JPEG whose longest side is at most [maxSide], or `null` if the image can't be decoded. */
    fun thumbnail(imageBytes: ByteArray, maxSide: Int = 256): ByteArray?
}
