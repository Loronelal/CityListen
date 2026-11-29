package com.citylisten.domain.repository

import com.citylisten.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/**
 * Постоянные настройки пользователя, доступные как наблюдаемые потоки.
 */
interface SettingsRepository {
    /**
     * Передаёт, выдал ли пользователь согласие на геолокацию.
     */
    fun observeLocationConsent(): Flow<Boolean>

    /**
     * Сохраняет, выдал ли пользователь согласие на геолокацию.
     */
    suspend fun setLocationConsent(consent: Boolean)

    /**
     * Передаёт текущий код языка, например "ru" или "en".
     */
    fun observeLanguage(): Flow<String>

    /**
     * Сохраняет код языка приложения.
     */
    suspend fun setLanguage(language: String)

    /**
     * Передаёт, завершил ли пользователь онбординг.
     */
    fun observeOnboardingCompleted(): Flow<Boolean>

    /**
     * Сохраняет, завершил ли пользователь онбординг.
     */
    suspend fun setOnboardingCompleted(completed: Boolean)

    /**
     * Передаёт выбранную цветовую тему.
     */
    fun observeThemeMode(): Flow<ThemeMode>

    /**
     * Сохраняет выбранную цветовую тему.
     */
    suspend fun setThemeMode(mode: ThemeMode)

    /**
     * Передаёт сохранённое имя гостевого профиля.
     */
    fun observeProfileName(): Flow<String>

    /**
     * Сохраняет имя гостевого профиля.
     */
    suspend fun setProfileName(name: String)
}
