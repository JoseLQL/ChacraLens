package com.chacralens.app.domain.usecase

import com.chacralens.app.domain.model.FarmSettings
import com.chacralens.app.domain.port.SettingsRepository
import kotlinx.coroutines.flow.Flow

/** Farm settings as they change. */
class ObserveSettingsUseCase(private val settings: SettingsRepository) {
    operator fun invoke(): Flow<FarmSettings> = settings.observe()
}

/**
 * Changes the farm code (letters, digits and dashes, upper case, max 20) and syncs, so the
 * analyses of another device with the same code show up here.
 */
class UpdateFarmCodeUseCase(private val settings: SettingsRepository, private val syncEngine: SyncEngine) {
    suspend operator fun invoke(code: String) {
        val clean = code.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(MAX_LENGTH)
        settings.update { it.copy(farmCode = clean) }
        syncEngine.requestSync()
    }

    private companion object {
        const val MAX_LENGTH = 20
    }
}
