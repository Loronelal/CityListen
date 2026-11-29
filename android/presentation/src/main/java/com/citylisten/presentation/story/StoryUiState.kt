package com.citylisten.presentation.story

import com.citylisten.domain.model.Story

/**
 * UI-состояние экрана подробностей истории.
 */
sealed interface StoryUiState {

    /**
     * История загружается.
     */
    data object Loading : StoryUiState

    /**
     * История для отображения.
     */
    data class Content(val story: Story) : StoryUiState

    /**
     * Ни одна история не соответствует запрошенному id.
     */
    data object NotFound : StoryUiState
}
