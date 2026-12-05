package com.chacralens.app.domain.model

/**
 * Settings of this farm, kept on the device.
 *
 * @property farmCode anonymous id generated on first use; groups this device's analyses in the cloud.
 */
data class FarmSettings(val farmCode: String = "")

/** State of the cloud sync. */
data class SyncState(
    val isConfigured: Boolean,
    val isSyncing: Boolean = false,
    val lastSyncedAtMillis: Long? = null,
    val lastError: String? = null,
)
