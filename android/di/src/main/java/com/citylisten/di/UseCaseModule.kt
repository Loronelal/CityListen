package com.citylisten.di

import com.citylisten.domain.repository.PlaceRepository
import com.citylisten.domain.repository.StoryRepository
import com.citylisten.domain.repository.TtsRepository
import com.citylisten.domain.usecase.DetectNearbyPlaceUseCase
import com.citylisten.domain.usecase.EnrichPlaceUseCase
import com.citylisten.domain.usecase.GenerateStoryUseCase
import com.citylisten.domain.usecase.SpeakStoryUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {

    @Provides
    @Singleton
    fun provideSpeakStoryUseCase(ttsRepository: TtsRepository): SpeakStoryUseCase =
        SpeakStoryUseCase(ttsRepository)

    @Provides
    @Singleton
    fun provideEnrichPlaceUseCase(placeRepository: PlaceRepository): EnrichPlaceUseCase =
        EnrichPlaceUseCase(placeRepository)

    @Provides
    @Singleton
    fun provideDetectNearbyPlaceUseCase(
        placeRepository: PlaceRepository
    ): DetectNearbyPlaceUseCase = DetectNearbyPlaceUseCase(placeRepository)

    @Provides
    @Singleton
    fun provideGenerateStoryUseCase(
        storyRepository: StoryRepository,
        enrichPlaceUseCase: EnrichPlaceUseCase
    ): GenerateStoryUseCase = GenerateStoryUseCase(storyRepository, enrichPlaceUseCase)
}
