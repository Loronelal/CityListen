package com.citylisten.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.citylisten.domain.model.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.File

class SettingsRepositoryImplTest {

    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: SettingsRepositoryImpl

    @Before
    fun setUp() {
        val file = File.createTempFile("citylisten-settings", ".preferences_pb").also {
            it.delete()
            it.deleteOnExit()
        }
        dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file }
        )
        repository = SettingsRepositoryImpl(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `defaults are used for empty settings`() = runTest {
        assertEquals(false, repository.observeLocationConsent().first())
        assertEquals("ru", repository.observeLanguage().first())
        assertEquals(false, repository.observeOnboardingCompleted().first())
        assertEquals(ThemeMode.SYSTEM, repository.observeThemeMode().first())
        assertEquals("", repository.observeProfileName().first())
    }

    @Test
    fun `stores and reads all settings`() = runTest {
        repository.setLocationConsent(true)
        repository.setLanguage("en")
        repository.setOnboardingCompleted(true)
        repository.setThemeMode(ThemeMode.DARK)
        repository.setProfileName("Анна")

        assertEquals(true, repository.observeLocationConsent().first())
        assertEquals("en", repository.observeLanguage().first())
        assertEquals(true, repository.observeOnboardingCompleted().first())
        assertEquals(ThemeMode.DARK, repository.observeThemeMode().first())
        assertEquals("Анна", repository.observeProfileName().first())
    }

    @Test
    fun `unknown theme falls back to system`() = runTest {
        dataStore.edit { it[stringPreferencesKey("theme_mode")] = "BROKEN" }

        assertEquals(ThemeMode.SYSTEM, repository.observeThemeMode().first())
    }
}
