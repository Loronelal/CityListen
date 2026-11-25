package com.citylisten.presentation.walk

import com.citylisten.domain.model.Place
import com.citylisten.domain.model.Story

sealed interface WalkPlaceUiState {

    data object Idle : WalkPlaceUiState

    data object Searching : WalkPlaceUiState

    data class Generating(val place: Place) : WalkPlaceUiState

    data class Ready(
        val place: Place,
        val story: Story
    ) : WalkPlaceUiState

    data object Empty : WalkPlaceUiState

    data class Error(val error: WalkError) : WalkPlaceUiState
}
