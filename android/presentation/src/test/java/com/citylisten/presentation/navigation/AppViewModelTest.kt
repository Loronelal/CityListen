package com.citylisten.presentation.navigation

import app.cash.turbine.test
import com.citylisten.domain.model.ThemeMode
import com.citylisten.domain.repository.SettingsRepository
import com.citylisten.domain.usecase.ObserveLanguageUseCase
import com.citylisten.domain.usecase.ObserveOnboardingCompletedUseCase
import com.citylisten.domain.usecase.ObserveThemeModeUseCase
import com.citylisten.presentation.MainDispatcherRule
import com.citylisten.presentation.testing.FakeSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class AppViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `exposes saved onboarding theme and language`() = runTest {
        val repository = FakeSettingsRepository(
            onboardingCompleted = true,
            themeMode = ThemeMode.DARK,
            language = "en"
        )
        val viewModel = createViewModel(repository)

        viewModel.onboardingCompleted.test {
            var value = awaitItem()
            while (value == null) value = awaitItem()
            assertEquals(true, value)
            cancelAndIgnoreRemainingEvents()
        }
        viewModel.themeMode.test {
            var value = awaitItem()
            while (value == ThemeMode.SYSTEM) value = awaitItem()
            assertEquals(ThemeMode.DARK, value)
            cancelAndIgnoreRemainingEvents()
        }
        viewModel.language.test {
            var value = awaitItem()
            while (value == null) value = awaitItem()
            assertEquals("en", value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `falls back to safe defaults when settings fail`() = runTest {
        val repository = FailingSettingsRepository()
        val viewModel = createViewModel(repository)

        viewModel.onboardingCompleted.test {
            var value = awaitItem()
            while (value == null) value = awaitItem()
            assertEquals(false, value)
            cancelAndIgnoreRemainingEvents()
        }
        viewModel.themeMode.test {
            assertEquals(ThemeMode.SYSTEM, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        viewModel.language.test {
            var value = awaitItem()
            while (value == null) value = awaitItem()
            assertEquals(AppViewModel.DEFAULT_LANGUAGE, value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun createViewModel(repository: SettingsRepository): AppViewModel =
        AppViewModel(
            observeOnboardingCompleted = ObserveOnboardingCompletedUseCase(repository),
            observeThemeMode = ObserveThemeModeUseCase(repository),
            observeLanguage = ObserveLanguageUseCase(repository)
        )
}

private class FailingSettingsRepository : SettingsRepository {

    override fun observeLocationConsent(): Flow<Boolean> = broken()

    override suspend fun setLocationConsent(consent: Boolean) = Unit

    override fun observeLanguage(): Flow<String> = broken()

    override suspend fun setLanguage(language: String) = Unit

    override fun observeOnboardingCompleted(): Flow<Boolean> = broken()

    override suspend fun setOnboardingCompleted(completed: Boolean) = Unit

    override fun observeThemeMode(): Flow<ThemeMode> = broken()

    override suspend fun setThemeMode(mode: ThemeMode) = Unit

    override fun observeProfileName(): Flow<String> = broken()

    override suspend fun setProfileName(name: String) = Unit

    private fun <T> broken(): Flow<T> = flow {
        throw IOException("broken preferences")
    }
}
