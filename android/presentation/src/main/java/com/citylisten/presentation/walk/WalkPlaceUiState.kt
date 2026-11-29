package com.citylisten.presentation.walk

import com.citylisten.domain.model.Place
import com.citylisten.domain.model.Story

/**
 * Ход обнаружения ближайшего места и генерации его истории.
 */
sealed interface WalkPlaceUiState {

    /**
     * Обнаружение ещё не выполнялось.
     */
    data object Idle : WalkPlaceUiState

    /**
     * Идёт поиск ближайшего места.
     */
    data object Searching : WalkPlaceUiState

    /**
     * Место найдено, идёт генерация его истории.
     */
    data class Generating(val place: Place) : WalkPlaceUiState

    /**
     * Место и сгенерированная история готовы к отображению.
     */
    data class Ready(
        val place: Place,
        val story: Story
    ) : WalkPlaceUiState

    /**
     * Рядом с текущим местоположением ничего не найдено.
     */
    data object Empty : WalkPlaceUiState

    /**
     * Обнаружение места или генерация истории не удались.
     */
    data class Error(val error: WalkError) : WalkPlaceUiState
}
