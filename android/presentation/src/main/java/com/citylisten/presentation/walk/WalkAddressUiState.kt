package com.citylisten.presentation.walk

import com.citylisten.domain.model.Address
import com.citylisten.presentation.ui.UiError

/**
 * Ход обратного геокодирования текущего местоположения в адрес.
 */
sealed interface WalkAddressUiState {

    /**
     * Запрос адреса ещё не выполнялся.
     */
    data object Idle : WalkAddressUiState

    /**
     * Адрес определяется.
     */
    data object Loading : WalkAddressUiState

    /**
     * Определённый адрес.
     */
    data class Content(val address: Address) : WalkAddressUiState

    /**
     * Обратное геокодирование не удалось.
     */
    data class Error(val error: UiError) : WalkAddressUiState
}
