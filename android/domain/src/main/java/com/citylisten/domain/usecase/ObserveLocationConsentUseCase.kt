package com.citylisten.domain.usecase

import com.citylisten.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Наблюдает за тем, выдал ли пользователь согласие на геолокацию.
 */
class ObserveLocationConsentUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    /**
     * Передаёт текущее значение согласия на геолокацию.
     */
    operator fun invoke(): Flow<Boolean> = settingsRepository.observeLocationConsent()
}
