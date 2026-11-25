package com.citylisten.presentation.ui.localization

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import java.util.Locale

/**
 * Applies the language selected in settings without recreating the activity.
 *
 * [LocalConfiguration] and [LocalResources] are overridden, so every
 * `stringResource(...)` and configuration-aware formatter follows the choice at once.
 * [LocalContext] is intentionally left untouched: it keeps the Activity available for
 * permission APIs and `openAppSettings()`.
 */
@Composable
fun ProvideAppLocale(
    language: String,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val locale = remember(language) { Locale.forLanguageTag(language) }
    val localizedResources = remember(context, locale, baseConfiguration) {
        val configuration = Configuration(baseConfiguration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        context.createConfigurationContext(configuration).resources
    }

    CompositionLocalProvider(
        LocalConfiguration provides localizedResources.configuration,
        LocalResources provides localizedResources,
        content = content
    )
}
