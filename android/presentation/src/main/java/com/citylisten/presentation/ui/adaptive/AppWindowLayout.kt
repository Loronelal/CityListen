package com.citylisten.presentation.ui.adaptive

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Категории раскладки, используемые оболочкой приложения и экранами.
 *
 * Они один раз вычисляются из Material 3 [WindowSizeClass] на уровне Activity
 * и передаются через [LocalAppWindowLayout].
 */
enum class AppWindowLayout {
    COMPACT,
    MEDIUM,
    EXPANDED;

    /**
     * Должна ли раскладка использовать боковую панель навигации вместо нижней панели.
     */
    val hasSideNavigation: Boolean
        get() = this != COMPACT

    /**
     * Достаточно ли окно широкое для планшетной раскладки.
     */
    val isTablet: Boolean
        get() = this == EXPANDED
}

/**
 * Предоставляет текущий [AppWindowLayout] дереву composable-функций.
 */
val LocalAppWindowLayout = staticCompositionLocalOf { AppWindowLayout.COMPACT }

/**
 * Сопоставляет класс ширины окна Material 3 с [AppWindowLayout].
 */
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
fun WindowSizeClass.toAppWindowLayout(): AppWindowLayout = when (widthSizeClass) {
    WindowWidthSizeClass.Compact -> AppWindowLayout.COMPACT
    WindowWidthSizeClass.Medium -> AppWindowLayout.MEDIUM
    else -> AppWindowLayout.EXPANDED
}
