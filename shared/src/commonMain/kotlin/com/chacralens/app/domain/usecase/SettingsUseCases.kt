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
 * Switches the device to the farm code typed by the user, like changing account: History then shows
 * that farm's analyses, which the sync brings down from the cloud. Analyses of the previous code stay
 * on the device and come back when that code is used again. Returns `false` (and saves nothing)
 * when the code is too short.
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
        // Upload whatever of the new farm is still pending on this device, then pull the rest.
        analyses.markAllPending()
        syncEngine.requestSync()
        return true
    }
}
