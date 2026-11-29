package com.citylisten.presentation.walk

import com.citylisten.domain.model.GeoPoint

/**
 * Текущее состояние прогулки и местоположения, включая последнюю точку и возможную ошибку определения местоположения.
 */
data class WalkLocationUiState(
    val isWalking: Boolean = false,
    val point: GeoPoint? = null,
    val error: WalkLocationError? = null
)

/**
 * Причина недоступности потока местоположения.
 */
enum class WalkLocationError {
    PERMISSION,
    UNAVAILABLE
}
