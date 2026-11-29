package com.citylisten.presentation.navigation

import kotlinx.serialization.Serializable

/**
 * Навигационный маршрут экрана онбординга.
 */
@Serializable
data object OnboardingRoute

/**
 * Навигационный маршрут основного экрана прогулки.
 */
@Serializable
data object WalkRoute

/**
 * Навигационный маршрут экрана истории сохранённых историй.
 */
@Serializable
data object HistoryRoute

/**
 * Навигационный маршрут экрана карты сохранённых историй.
 */
@Serializable
data object MapRoute

/**
 * Навигационный маршрут экрана настроек.
 */
@Serializable
data object SettingsRoute

/**
 * Навигационный маршрут экрана профиля.
 */
@Serializable
data object ProfileRoute

/**
 * Навигационный маршрут экрана запроса разрешения на местоположение.
 */
@Serializable
data object PermissionRoute

/**
 * Навигационный маршрут экрана отказа в разрешении; [canAskAgain] отражает состояние разрешения на платформе.
 */
@Serializable
data class PermissionDeniedRoute(val canAskAgain: Boolean)

/**
 * Навигационный маршрут сохранённой истории; [storyId] выбирает историю для открытия.
 */
@Serializable
data class StoryRoute(val storyId: String)
