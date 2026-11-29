package com.citylisten.presentation.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.citylisten.domain.model.ThemeMode
import com.citylisten.presentation.ui.adaptive.AppWindowLayout
import com.citylisten.presentation.ui.adaptive.LocalAppWindowLayout
import com.citylisten.presentation.ui.adaptive.toAppWindowLayout
import com.citylisten.presentation.ui.localization.ProvideAppLocale
import com.citylisten.presentation.ui.theme.CityListenTheme

/**
 * Корневой composable, применяющий тему, язык и раскладку окна, а затем показывающий приложение или онбординг.
 */
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun CityListenRoot(viewModel: AppViewModel = hiltViewModel()) {
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val appWindowLayout = if (activity != null) {
        calculateWindowSizeClass(activity).toAppWindowLayout()
    } else {
        AppWindowLayout.COMPACT
    }

    CityListenTheme(darkTheme = themeMode.isDarkTheme()) {
        val currentLanguage = language
        if (onboardingCompleted == null || currentLanguage == null) {
            LoadingScreen()
        } else {
            ProvideAppLocale(language = currentLanguage) {
                CompositionLocalProvider(LocalAppWindowLayout provides appWindowLayout) {
                    // Фиксируем стартовый экран на время жизни графа: смена startDestination
                    // пересоздаёт NavHost и может сбросить текущий back stack.
                    val startDestination = remember {
                        if (onboardingCompleted == true) WalkRoute else OnboardingRoute
                    }
                    CityListenApp(startDestination = startDestination)
                }
            }
        }
    }
}

@Composable
private fun ThemeMode.isDarkTheme(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}
