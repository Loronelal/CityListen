package com.citylisten.presentation.ui.adaptive

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Layout buckets used by the app shell and screens.
 *
 * They are derived from the Material 3 [WindowSizeClass] once, at the activity level,
 * and shared through [LocalAppWindowLayout].
 */
enum class AppWindowLayout {
    COMPACT,
    MEDIUM,
    EXPANDED;

    val hasSideNavigation: Boolean
        get() = this != COMPACT

    val isTablet: Boolean
        get() = this == EXPANDED
}

val LocalAppWindowLayout = staticCompositionLocalOf { AppWindowLayout.COMPACT }

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
fun WindowSizeClass.toAppWindowLayout(): AppWindowLayout = when (widthSizeClass) {
    WindowWidthSizeClass.Compact -> AppWindowLayout.COMPACT
    WindowWidthSizeClass.Medium -> AppWindowLayout.MEDIUM
    else -> AppWindowLayout.EXPANDED
}
