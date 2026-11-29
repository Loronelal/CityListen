package com.citylisten.presentation.walk

import com.citylisten.domain.model.Story

/**
 * UI-состояние экрана прогулки.
 */
sealed interface WalkUiState {

    /**
     * Последняя история и согласие на местоположение загружаются.
     */
    data object Loading : WalkUiState

    /**
     * Текущей истории нет; [locationConsent] показывает, предоставлен ли доступ к местоположению.
     */
    data class Empty(val locationConsent: Boolean) : WalkUiState

    /**
     * Последняя история и текущее согласие на местоположение.
     */
    data class Content(
        val story: Story,
        val locationConsent: Boolean
    ) : WalkUiState

    /**
     * Не удалось загрузить состояние прогулки.
     */
    data class Error(val error: WalkError) : WalkUiState
}

/**
 * Категории ошибок экрана прогулки, отображаемые пользователю.
 */
enum class WalkError {
    NETWORK,
    TIMEOUT,
    SERVER,
    UNKNOWN
}
