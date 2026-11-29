package com.citylisten.domain.usecase

import com.citylisten.domain.repository.SettingsRepository
import javax.inject.Inject

/**
 * Сохраняет выбор пользователя о согласии на геолокацию.
 */
class SetLocationConsentUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    /**
     * Сохраняет, выдал ли пользователь согласие на геолокацию.
     */
    suspend operator fun invoke(consent: Boolean) {
        settingsRepository.setLocationConsent(consent)
    }
}
