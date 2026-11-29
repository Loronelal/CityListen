package com.citylisten.data.hardware

import android.content.Context
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Модуль Hilt, предоставляющий зависимости для работы с оборудованием Android.
 */
@Module
@InstallIn(SingletonComponent::class)
object HardwareModule {

    /**
     * Предоставляет клиент Fused Location Provider, используемый репозиторием геолокации.
     */
    @Provides
    @Singleton
    fun provideFusedLocationClient(
        @ApplicationContext context: Context
    ): FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)
}
