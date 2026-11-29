package com.citylisten.presentation.map

import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Story
import com.citylisten.presentation.ui.UiError

/**
 * UI-состояние экрана карты сохранённых историй.
 */
sealed interface MapUiState {

    /**
     * Данные карты загружаются.
     */
    data object Loading : MapUiState

    /**
     * Истории с координатами для отображения на карте.
     */
    data class Content(
        val places: List<Story>,
        val userLocation: GeoPoint? = null
    ) : MapUiState

    /**
     * Сохранённых историй с местоположением пока нет.
     */
    data object Empty : MapUiState

    /**
     * Не удалось загрузить данные карты.
     */
    data class Error(val error: UiError) : MapUiState
}
