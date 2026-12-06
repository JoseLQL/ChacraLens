package com.chacralens.app.domain.usecase

import com.chacralens.app.domain.model.FarmCode
import com.chacralens.app.domain.model.FarmSettings
import com.chacralens.app.domain.port.AnalysisRepository
import com.chacralens.app.domain.port.SettingsRepository
import kotlinx.coroutines.flow.Flow

/** Farm settings as they change. */
class ObserveSettingsUseCase(private val settings: SettingsRepository) {
    operator fun invoke(): Flow<FarmSettings> = settings.observe()
}

/**
 * Saves the farm code typed by the user and syncs: this device's analyses are uploaded again under
 * the new code, and the analyses of other devices with that code come down. Returns `false`
 * (and saves nothing) when the code is too short.
 */
class UpdateFarmCodeUseCase(
    private val settings: SettingsRepository,
    private val analyses: AnalysisRepository,
    private val syncEngine: SyncEngine,
) {
    suspend operator fun invoke(input: String): Boolean {
        val code = FarmCode.normalize(input)
        if (!FarmCode.isValid(code)) return false
        if (code == settings.current().farmCode) return true
        settings.update { it.copy(farmCode = code) }
        analyses.markAllPending()
        syncEngine.requestSync()
        return true
    }
}
