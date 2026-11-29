package com.citylisten.domain.usecase

import com.citylisten.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Наблюдает за сохранённым именем гостевого профиля.
 */
class ObserveProfileUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    /**
     * Передаёт текущее имя профиля.
     */
    operator fun invoke(): Flow<String> = settingsRepository.observeProfileName()
}
