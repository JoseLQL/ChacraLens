package com.chacralens.app.domain.usecase

import com.chacralens.app.domain.model.FarmCode
import com.chacralens.app.domain.model.FarmSettings
import com.chacralens.app.domain.port.SettingsRepository
import kotlinx.coroutines.flow.Flow

/** Farm settings as they change. */
class ObserveSettingsUseCase(private val settings: SettingsRepository) {
    operator fun invoke(): Flow<FarmSettings> = settings.observe()
}

/**
 * Saves the farm code typed by the user and syncs, so the analyses of another device with the
 * same code show up here. Returns `false` (and saves nothing) when the code is too short.
 */
class UpdateFarmCodeUseCase(private val settings: SettingsRepository, private val syncEngine: SyncEngine) {
    suspend operator fun invoke(input: String): Boolean {
        val code = FarmCode.normalize(input)
        if (!FarmCode.isValid(code)) return false
        settings.update { it.copy(farmCode = code) }
        syncEngine.requestSync()
        return true
    }
}
