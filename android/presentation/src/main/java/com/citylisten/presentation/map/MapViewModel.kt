package com.citylisten.presentation.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.usecase.GetHistoryUseCase
import com.citylisten.domain.usecase.StartWalkUseCase
import com.citylisten.presentation.ui.toUiError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/**
 * Загружает сохранённые истории и местоположение пользователя для экрана карты.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MapViewModel @Inject constructor(
    private val getHistory: GetHistoryUseCase,
    private val observeUserLocation: StartWalkUseCase
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)

    val uiState: StateFlow<MapUiState> = retryTrigger
        .flatMapLatest {
            combine(
                getHistory(),
                observeUserLocation()
                    .map<GeoPoint, GeoPoint?> { it }
                    .onStart { emit(null) }
                    // The map still works without permission or a GPS fix.
                    .catch { emit(null) }
            ) { stories, userLocation ->
                val places = stories.distinctBy { it.placeId }
                if (places.isEmpty()) {
                    MapUiState.Empty
                } else {
                    MapUiState.Content(places, userLocation)
                }
            }
                .onStart { emit(MapUiState.Loading) }
                .catch { throwable -> emit(MapUiState.Error(throwable.toUiError())) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = MapUiState.Loading
        )

    /**
     * Повторно загружает данные карты после ошибки.
     */
    fun retry() {
        retryTrigger.update { attempt -> attempt + 1 }
    }

    companion object {
        /**
         * Как долго потоки карты остаются подписанными после того, как экран перестаёт собирать данные.
         */
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
