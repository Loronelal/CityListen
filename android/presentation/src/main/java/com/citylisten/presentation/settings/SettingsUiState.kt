package com.citylisten.presentation.settings

import com.citylisten.domain.model.ThemeMode

/**
 * Текущие сохранённые настройки, отображаемые на экране настроек.
 */
data class SettingsUiState(
    val isLoading: Boolean = true,
    val language: String = "ru",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val locationConsent: Boolean = false,
    val profileName: String = ""
)
