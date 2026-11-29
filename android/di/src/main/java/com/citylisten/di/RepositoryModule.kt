package com.citylisten.di

import com.citylisten.data.hardware.AndroidLocationRepository
import com.citylisten.data.hardware.AndroidTtsRepository
import com.citylisten.data.repository.NominatimAddressRepository
import com.citylisten.data.repository.PlaceRepositoryImpl
import com.citylisten.data.repository.SettingsRepositoryImpl
import com.citylisten.data.repository.StoryRepositoryImpl
import com.citylisten.domain.repository.AddressRepository
import com.citylisten.domain.repository.LocationRepository
import com.citylisten.domain.repository.PlaceRepository
import com.citylisten.domain.repository.SettingsRepository
import com.citylisten.domain.repository.StoryRepository
import com.citylisten.domain.repository.TtsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Модуль Hilt, связывающий интерфейсы репозиториев с их singleton-реализациями уровня данных.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    /**
     * Связывает [StoryRepositoryImpl] с singleton [StoryRepository].
     */
    @Binds
    @Singleton
    abstract fun bindStoryRepository(impl: StoryRepositoryImpl): StoryRepository

    /**
     * Связывает [PlaceRepositoryImpl] с singleton [PlaceRepository].
     */
    @Binds
    @Singleton
    abstract fun bindPlaceRepository(impl: PlaceRepositoryImpl): PlaceRepository

    /**
     * Связывает [SettingsRepositoryImpl] с singleton [SettingsRepository].
     */
    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    /**
     * Связывает [AndroidLocationRepository] с singleton [LocationRepository].
     */
    @Binds
    @Singleton
    abstract fun bindLocationRepository(impl: AndroidLocationRepository): LocationRepository

    /**
     * Связывает [NominatimAddressRepository] с singleton [AddressRepository].
     */
    @Binds
    @Singleton
    abstract fun bindAddressRepository(impl: NominatimAddressRepository): AddressRepository

    /**
     * Связывает [AndroidTtsRepository] с singleton [TtsRepository].
     */
    @Binds
    @Singleton
    abstract fun bindTtsRepository(impl: AndroidTtsRepository): TtsRepository
}