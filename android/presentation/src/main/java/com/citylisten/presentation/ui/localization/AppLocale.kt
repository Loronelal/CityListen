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
 * Применяет выбранный в настройках язык без пересоздания Activity.
 *
 * [LocalConfiguration] и [LocalResources] переопределяются, поэтому каждый
 * вызов `stringResource(...)` и учитывающий конфигурацию форматтер сразу следуют выбору.
 * [LocalContext] намеренно оставлен без изменений: он сохраняет Activity доступным для
 * API разрешений и `openAppSettings()`.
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
