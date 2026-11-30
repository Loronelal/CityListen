package com.citylisten.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.citylisten.domain.model.ThemeMode
import com.citylisten.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Реализация [SettingsRepository] на основе DataStore для пользовательских настроек.
 */
@Singleton
class SettingsRepositoryImpl : SettingsRepository {

    private val dataStore: DataStore<Preferences>

    @Inject
    constructor(@ApplicationContext context: Context) {
        dataStore = context.dataStore
    }

    internal constructor(dataStore: DataStore<Preferences>) {
        this.dataStore = dataStore
    }

    private object Keys {
        val CONSENT = booleanPreferencesKey("location_consent")
        val LANGUAGE = stringPreferencesKey("language")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
    }

    /**
     * Наблюдает за тем, дал ли пользователь согласие на геолокацию.
     */
    override fun observeLocationConsent(): Flow<Boolean> {
        return dataStore.data.map { prefs ->
            prefs[Keys.CONSENT] ?: false
        }
    }

    /**
     * Сохраняет согласие пользователя на геолокацию.
     */
    override suspend fun setLocationConsent(consent: Boolean) {
        dataStore.edit { it[Keys.CONSENT] = consent }
    }

    /**
     * Наблюдает за выбранным языком интерфейса, по умолчанию русским.
     */
    override fun observeLanguage(): Flow<String> {
        return dataStore.data.map { prefs ->
            prefs[Keys.LANGUAGE] ?: "ru"
        }
    }

    /**
     * Сохраняет выбранный язык интерфейса.
     */
    override suspend fun setLanguage(language: String) {
        dataStore.edit { it[Keys.LANGUAGE] = language }
    }

    /**
     * Наблюдает за тем, завершён ли онбординг.
     */
    override fun observeOnboardingCompleted(): Flow<Boolean> {
        return dataStore.data.map { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] ?: false
        }
    }

    /**
     * Сохраняет флаг завершения онбординга.
     */
    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    /**
     * Наблюдает за выбранным режимом темы, по умолчанию системным.
     */
    override fun observeThemeMode(): Flow<ThemeMode> {
        return dataStore.data.map { prefs ->
            ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
                ?: ThemeMode.SYSTEM
        }
    }

    /**
     * Сохраняет выбранный режим темы.
     */
    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    /**
     * Наблюдает за сохранённым именем профиля.
     */
    override fun observeProfileName(): Flow<String> {
        return dataStore.data.map { prefs ->
            prefs[Keys.PROFILE_NAME] ?: ""
        }
    }

    /**
     * Сохраняет имя профиля.
     */
    override suspend fun setProfileName(name: String) {
        dataStore.edit { it[Keys.PROFILE_NAME] = name }
    }
}
