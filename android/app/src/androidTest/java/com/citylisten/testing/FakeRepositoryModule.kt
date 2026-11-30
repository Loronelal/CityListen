package com.citylisten.testing

import com.citylisten.domain.repository.AddressRepository
import com.citylisten.domain.repository.LocationRepository
import com.citylisten.domain.repository.PlaceRepository
import com.citylisten.domain.repository.SettingsRepository
import com.citylisten.domain.repository.StoryRepository
import com.citylisten.domain.repository.TtsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Replaces production repositories and hardware-backed implementations with
 * deterministic fakes for instrumented tests.
 */
@Module
@InstallIn(SingletonComponent::class)
object FakeRepositoryModule {

    @Provides
    @Singleton
    fun provideSettingsRepository(): SettingsRepository = FakeSettingsRepository()

    @Provides
    @Singleton
    fun provideLocationRepository(): LocationRepository = FakeLocationRepository()

    @Provides
    @Singleton
    fun providePlaceRepository(): PlaceRepository = FakePlaceRepository()

    @Provides
    @Singleton
    fun provideAddressRepository(): AddressRepository = FakeAddressRepository()

    @Provides
    @Singleton
    fun provideStoryRepository(): StoryRepository = FakeStoryRepository()

    @Provides
    @Singleton
    fun provideTtsRepository(): TtsRepository = FakeTtsRepository()
}
