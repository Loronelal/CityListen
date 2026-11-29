package com.citylisten.domain.repository

import com.citylisten.domain.model.GeoPoint
import kotlinx.coroutines.flow.Flow

/**
 * Предоставляет информацию о доступности геолокации и обновления местоположения.
 */
interface LocationRepository {
    /**
     * Возвращает true, если службы геолокации доступны и разрешение выдано.
     */
    fun isLocationAvailable(): Boolean

    /**
     * Передаёт текущее местоположение устройства и последующие обновления.
     */
    fun observeLocation(): Flow<GeoPoint>
}