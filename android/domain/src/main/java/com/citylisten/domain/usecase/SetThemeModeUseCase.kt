package com.citylisten.domain.usecase

import com.citylisten.domain.model.ThemeMode
import com.citylisten.domain.repository.SettingsRepository
import javax.inject.Inject

/**
 * Сохраняет выбранную цветовую тему.
 */
class SetThemeModeUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    /**
     * Сохраняет [mode] как активное предпочтение темы.
     */
    suspend operator fun invoke(mode: ThemeMode) {
        settingsRepository.setThemeMode(mode)
    }
}
