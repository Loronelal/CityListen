package com.citylisten.domain.usecase

import com.citylisten.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Наблюдает за сохранённым кодом языка приложения.
 */
class ObserveLanguageUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    /**
     * Передаёт текущий код языка, например "ru" или "en".
     */
    operator fun invoke(): Flow<String> = settingsRepository.observeLanguage()
}
