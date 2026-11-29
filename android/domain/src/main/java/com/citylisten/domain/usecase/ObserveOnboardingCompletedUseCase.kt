package com.citylisten.domain.usecase

import com.citylisten.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Наблюдает за тем, завершил ли пользователь онбординг.
 */
class ObserveOnboardingCompletedUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    /**
     * Передаёт текущее значение признака завершения онбординга.
     */
    operator fun invoke(): Flow<Boolean> = settingsRepository.observeOnboardingCompleted()
}
