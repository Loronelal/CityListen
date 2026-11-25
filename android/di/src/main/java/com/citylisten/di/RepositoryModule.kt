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

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindStoryRepository(impl: StoryRepositoryImpl): StoryRepository

    @Binds
    @Singleton
    abstract fun bindPlaceRepository(impl: PlaceRepositoryImpl): PlaceRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindLocationRepository(impl: AndroidLocationRepository): LocationRepository

    @Binds
    @Singleton
    abstract fun bindAddressRepository(impl: NominatimAddressRepository): AddressRepository

    @Binds
    @Singleton
    abstract fun bindTtsRepository(impl: AndroidTtsRepository): TtsRepository
}