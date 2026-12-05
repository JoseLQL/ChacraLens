package com.chacralens.app.domain.port

import com.chacralens.app.domain.model.FarmSettings
import kotlinx.coroutines.flow.Flow

/** Port: farm settings stored on the device. */
interface SettingsRepository {
    fun observe(): Flow<FarmSettings>

    suspend fun current(): FarmSettings

    suspend fun update(transform: (FarmSettings) -> FarmSettings)
}
