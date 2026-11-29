package com.citylisten.domain.usecase

import com.citylisten.domain.repository.SettingsRepository
import javax.inject.Inject

/**
 * Отмечает прохождение онбординга как завершённое.
 */
class CompleteOnboardingUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    /**
     * Сохраняет признак завершённого онбординга.
     */
    suspend operator fun invoke() {
        settingsRepository.setOnboardingCompleted(true)
    }
}
