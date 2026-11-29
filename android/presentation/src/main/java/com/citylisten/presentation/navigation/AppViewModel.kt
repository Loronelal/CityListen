package com.citylisten.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.citylisten.domain.model.ThemeMode
import com.citylisten.domain.usecase.ObserveLanguageUseCase
import com.citylisten.domain.usecase.ObserveOnboardingCompletedUseCase
import com.citylisten.domain.usecase.ObserveThemeModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Предоставляет общие для приложения настройки онбординга, темы и языка из сохранённых предпочтений.
 */
@HiltViewModel
class AppViewModel @Inject constructor(
    observeOnboardingCompleted: ObserveOnboardingCompletedUseCase,
    observeThemeMode: ObserveThemeModeUseCase,
    observeLanguage: ObserveLanguageUseCase
) : ViewModel() {

    /**
     * Пройден ли онбординг; `null`, пока настройка ещё загружается.
     */
    val onboardingCompleted: StateFlow<Boolean?> = observeOnboardingCompleted()
        .catch { emit(false) }
        .map<Boolean, Boolean?> { it }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    /**
     * Текущий выбранный режим темы.
     */
    val themeMode: StateFlow<ThemeMode> = observeThemeMode()
        .catch { emit(ThemeMode.SYSTEM) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ThemeMode.SYSTEM
        )

    /**
     * Код выбранного языка; `null`, пока настройка ещё загружается.
     */
    val language: StateFlow<String?> = observeLanguage()
        .catch { emit(DEFAULT_LANGUAGE) }
        .map<String, String?> { it }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    companion object {
        /**
         * Язык, который используется, пока предпочтение не сохранено.
         */
        const val DEFAULT_LANGUAGE = "ru"
        /**
         * Как долго потоки настроек остаются подписанными после прекращения сбора данных.
         */
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
