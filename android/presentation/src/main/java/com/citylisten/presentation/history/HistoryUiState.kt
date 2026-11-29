package com.citylisten.presentation.history

import com.citylisten.domain.model.Story
import com.citylisten.presentation.ui.UiError
import java.time.LocalDate

/**
 * UI-состояние экрана истории сохранённых историй.
 */
sealed interface HistoryUiState {

    /**
     * Истории загружаются.
     */
    data object Loading : HistoryUiState

    /**
     * Истории, сгруппированные по дням.
     */
    data class Content(val days: List<HistoryDay>) : HistoryUiState

    /**
     * Сохранённых историй пока нет.
     */
    data object Empty : HistoryUiState

    /**
     * Загрузка не удалась; [cachedDays] сохраняет последний успешно загруженный список.
     */
    data class Error(
        val error: UiError,
        val cachedDays: List<HistoryDay> = emptyList()
    ) : HistoryUiState
}

/**
 * Истории, сохранённые за один календарный день.
 */
data class HistoryDay(
    val date: LocalDate,
    val stories: List<Story>
)
