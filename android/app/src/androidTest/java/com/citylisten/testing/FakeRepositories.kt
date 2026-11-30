package com.citylisten.testing

import com.citylisten.domain.model.Address
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place
import com.citylisten.domain.model.PlaceType
import com.citylisten.domain.model.Story
import com.citylisten.domain.model.ThemeMode
import com.citylisten.domain.repository.AddressRepository
import com.citylisten.domain.repository.LocationRepository
import com.citylisten.domain.repository.PlaceRepository
import com.citylisten.domain.repository.SettingsRepository
import com.citylisten.domain.repository.StoryRepository
import com.citylisten.domain.repository.TtsRepository
import com.citylisten.domain.repository.TtsState
import com.citylisten.domain.result.DomainResult
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import java.time.Instant

val TEST_POINT = GeoPoint(56.3108606, 43.9334479)

class FakeSettingsRepository : SettingsRepository {
    private val consent = MutableStateFlow(true)
    private val language = MutableStateFlow("ru")
    private val onboarding = MutableStateFlow(true)
    private val theme = MutableStateFlow(ThemeMode.SYSTEM)
    private val profile = MutableStateFlow("")

    override fun observeLocationConsent(): Flow<Boolean> = consent

    override suspend fun setLocationConsent(consent: Boolean) {
        this.consent.value = consent
    }

    override fun observeLanguage(): Flow<String> = language

    override suspend fun setLanguage(language: String) {
        this.language.value = language
    }

    override fun observeOnboardingCompleted(): Flow<Boolean> = onboarding

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        onboarding.value = completed
    }

    override fun observeThemeMode(): Flow<ThemeMode> = theme

    override suspend fun setThemeMode(mode: ThemeMode) {
        theme.value = mode
    }

    override fun observeProfileName(): Flow<String> = profile

    override suspend fun setProfileName(name: String) {
        profile.value = name
    }
}

class FakeLocationRepository : LocationRepository {
    override fun isLocationAvailable(): Boolean = true

    override fun observeLocation(): Flow<GeoPoint> = flow {
        emit(TEST_POINT)
        awaitCancellation()
    }
}

class FakePlaceRepository : PlaceRepository {
    private val place = Place(
        id = "osm:node/1",
        name = "Парк имени 1 Мая",
        type = PlaceType.PARK,
        location = TEST_POINT
    )

    override suspend fun findNearby(
        point: GeoPoint,
        radiusMeters: Int,
        language: String
    ): List<Place> = listOf(place)

    override suspend fun enrich(place: Place, language: String): Place = place
}

class FakeAddressRepository : AddressRepository {
    override suspend fun reverseGeocode(
        point: GeoPoint,
        language: String
    ): DomainResult<Address> = DomainResult.Success(
        Address(
            displayName = "улица Ленина, 1, Нижний Новгород",
            road = "улица Ленина",
            houseNumber = "1",
            city = "Нижний Новгород"
        )
    )
}

class FakeStoryRepository : StoryRepository {
    private val story = Story(
        id = "story-1",
        placeId = "osm:node/1",
        title = "Парк имени 1 Мая",
        text = "Парк появился в городе как место для прогулок и отдыха.",
        language = "ru",
        createdAt = Instant.parse("2026-11-29T12:00:00Z"),
        location = TEST_POINT
    )

    override suspend fun generate(place: Place, language: String): Story =
        story.copy(
            placeId = place.id,
            language = language,
            location = place.location
        )

    override suspend fun save(story: Story) = Unit

    override suspend fun getCached(placeId: String, language: String): Story? = null

    override fun observeHistory(): Flow<List<Story>> = MutableStateFlow(listOf(story))
}

class FakeTtsRepository : TtsRepository {
    private val state = MutableStateFlow(TtsState.IDLE)

    override suspend fun speak(text: String, language: String) {
        state.value = TtsState.SPEAKING
    }

    override fun pause() {
        state.value = TtsState.PAUSED
    }

    override fun resume() {
        state.value = TtsState.SPEAKING
    }

    override fun stop() {
        state.value = TtsState.IDLE
    }

    override fun observeState(): Flow<TtsState> = state
}
