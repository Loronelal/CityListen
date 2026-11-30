package com.citylisten.presentation.walk

import app.cash.turbine.test
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place
import com.citylisten.domain.model.PlaceType
import com.citylisten.domain.model.Story
import com.citylisten.domain.repository.StoryRepository
import com.citylisten.domain.result.DomainError
import com.citylisten.domain.result.DomainErrorType
import com.citylisten.domain.result.DomainException
import com.citylisten.domain.result.DomainResult
import com.citylisten.domain.usecase.DetectNearbyPlaceUseCase
import com.citylisten.domain.usecase.EnrichPlaceUseCase
import com.citylisten.domain.usecase.GenerateStoryUseCase
import com.citylisten.domain.usecase.GetAddressUseCase
import com.citylisten.domain.usecase.GetLastStoryUseCase
import com.citylisten.domain.usecase.ObserveLanguageUseCase
import com.citylisten.domain.usecase.ObserveLocationConsentUseCase
import com.citylisten.domain.usecase.SpeakStoryUseCase
import com.citylisten.domain.usecase.StartWalkUseCase
import com.citylisten.presentation.MainDispatcherRule
import com.citylisten.presentation.testing.FakeAddressRepository
import com.citylisten.presentation.testing.FakeLocationRepository
import com.citylisten.presentation.testing.FakePlaceRepository
import com.citylisten.presentation.testing.FakeSettingsRepository
import com.citylisten.presentation.testing.FakeTtsRepository
import com.citylisten.presentation.ui.UiError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class WalkViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `content state contains latest story and consent`() = runTest {
        val older = story(id = "old", createdAt = "2026-11-16T10:00:00Z")
        val latest = story(id = "new", createdAt = "2026-11-17T10:00:00Z")
        val repository = FakeStoryRepository(
            history = MutableStateFlow(listOf(older, latest))
        )
        val viewModel = createViewModel(repository, consent = true)

        assertEquals(WalkUiState.Loading, viewModel.uiState.value)

        viewModel.uiState.test {
            var state = awaitItem()
            while (state is WalkUiState.Loading) {
                state = awaitItem()
            }
            assertEquals(
                WalkUiState.Content(story = latest, locationConsent = true),
                state
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `empty state is emitted when story history is empty`() = runTest {
        val viewModel = createViewModel(
            repository = FakeStoryRepository(history = MutableStateFlow(emptyList())),
            consent = false
        )

        assertEquals(WalkUiState.Loading, viewModel.uiState.value)

        viewModel.uiState.test {
            var state = awaitItem()
            while (state is WalkUiState.Loading) {
                state = awaitItem()
            }
            assertEquals(WalkUiState.Empty(locationConsent = false), state)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `network failure is mapped to error state`() = runTest {
        val viewModel = createViewModel(
            repository = FakeStoryRepository(
                history = flow { throw IOException("Нет сети") }
            )
        )

        assertEquals(WalkUiState.Loading, viewModel.uiState.value)

        viewModel.uiState.test {
            var state = awaitItem()
            while (state is WalkUiState.Loading) {
                state = awaitItem()
            }
            assertEquals(WalkUiState.Error(WalkError.NETWORK), state)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `retry loads data again after error`() = runTest {
        val repository = FakeStoryRepository(
            history = flow { throw IOException("Нет сети") }
        )
        val viewModel = createViewModel(repository)
        val story = story(id = "after-retry")

        assertEquals(WalkUiState.Loading, viewModel.uiState.value)

        viewModel.uiState.test {
            var state = awaitItem()
            while (state is WalkUiState.Loading) {
                state = awaitItem()
            }
            assertEquals(WalkUiState.Error(WalkError.NETWORK), state)

            repository.history = MutableStateFlow(listOf(story))
            viewModel.retry()

            state = awaitItem()
            while (state is WalkUiState.Loading || state is WalkUiState.Error) {
                state = awaitItem()
            }
            assertEquals(
                WalkUiState.Content(story = story, locationConsent = true),
                state
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `start walk collects gps coordinates`() = runTest {
        val locationRepository = FakeLocationRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository
        )
        val point = GeoPoint(55.75, 37.61)

        viewModel.startWalk()
        assertTrue(viewModel.locationState.value.isWalking)
        runCurrent()

        locationRepository.emit(point)
        advanceUntilIdle()

        assertEquals(point, viewModel.locationState.value.point)
        assertTrue(viewModel.locationState.value.isWalking)
        viewModel.stopWalk()
    }

    @Test
    fun `stop walk clears gps state`() = runTest {
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = FakeLocationRepository(
                initialPoints = listOf(GeoPoint(55.75, 37.61))
            )
        )

        viewModel.startWalk()
        advanceUntilIdle()
        viewModel.stopWalk()

        assertEquals(WalkLocationUiState(), viewModel.locationState.value)
        assertFalse(viewModel.locationState.value.isWalking)
    }

    @Test
    fun `pause keeps coordinates and stops updates until resume`() = runTest {
        val locationRepository = FakeLocationRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository
        )
        val first = GeoPoint(55.75, 37.61)
        val ignored = GeoPoint(55.76, 37.62)
        val resumed = GeoPoint(55.77, 37.63)

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(first)
        advanceUntilIdle()
        assertEquals(first, viewModel.locationState.value.point)

        viewModel.pauseWalk()
        advanceUntilIdle()
        locationRepository.emit(ignored)
        advanceUntilIdle()

        assertTrue(viewModel.locationState.value.isWalking)
        assertEquals(first, viewModel.locationState.value.point)

        viewModel.resumeWalk()
        runCurrent()
        locationRepository.emit(resumed)
        advanceUntilIdle()

        assertTrue(viewModel.locationState.value.isWalking)
        assertEquals(resumed, viewModel.locationState.value.point)
        viewModel.stopWalk()
    }

    @Test
    fun `resume does not start walk before it was started`() = runTest {
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = FakeLocationRepository(
                initialPoints = listOf(GeoPoint(55.75, 37.61))
            )
        )

        viewModel.resumeWalk()
        advanceUntilIdle()

        assertFalse(viewModel.locationState.value.isWalking)
        assertEquals(WalkLocationUiState(), viewModel.locationState.value)
    }

    @Test
    fun `unavailable location becomes unavailable error`() = runTest {
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = FakeLocationRepository(available = false)
        )

        viewModel.startWalk()
        advanceUntilIdle()

        assertEquals(
            WalkLocationError.UNAVAILABLE,
            viewModel.locationState.value.error
        )
        assertFalse(viewModel.locationState.value.isWalking)
    }

    @Test
    fun `security failure becomes permission error`() = runTest {
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = FakeLocationRepository(
                failure = SecurityException("no permission")
            )
        )

        viewModel.startWalk()
        advanceUntilIdle()

        assertEquals(
            WalkLocationError.PERMISSION,
            viewModel.locationState.value.error
        )
        assertFalse(viewModel.locationState.value.isWalking)
    }

    @Test
    fun `loads address for first gps point`() = runTest {
        val locationRepository = FakeLocationRepository()
        val addressRepository = FakeAddressRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository,
            addressRepository = addressRepository
        )
        val point = GeoPoint(55.75, 37.61)

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(point)
        advanceUntilIdle()

        assertEquals(
            WalkAddressUiState.Content(FakeAddressRepository.ADDRESS),
            viewModel.addressState.value
        )
        assertEquals(listOf(point), addressRepository.requests)
        assertEquals(listOf("ru"), addressRepository.languages)

        viewModel.stopWalk()
        assertEquals(WalkAddressUiState.Idle, viewModel.addressState.value)
    }

    @Test
    fun `changing language reloads address in the new language`() = runTest {
        val locationRepository = FakeLocationRepository()
        val addressRepository = FakeAddressRepository()
        val settingsRepository = FakeSettingsRepository(consent = true)
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository,
            addressRepository = addressRepository,
            settingsRepository = settingsRepository
        )
        val point = GeoPoint(55.75, 37.61)

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(point)
        advanceUntilIdle()
        assertEquals(listOf("ru"), addressRepository.languages)

        settingsRepository.setLanguage("en")
        advanceUntilIdle()

        assertEquals(listOf("ru", "en"), addressRepository.languages)
        assertEquals(
            WalkAddressUiState.Content(FakeAddressRepository.ADDRESS),
            viewModel.addressState.value
        )
    }

    @Test
    fun `address failure shows retry and reloads the same point`() = runTest {
        val locationRepository = FakeLocationRepository()
        val addressRepository = FakeAddressRepository(
            result = DomainResult.Failure(
                DomainError(DomainErrorType.NETWORK, "Нет сети")
            )
        )
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository,
            addressRepository = addressRepository
        )
        val point = GeoPoint(55.75, 37.61)

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(point)
        advanceUntilIdle()

        assertEquals(
            WalkAddressUiState.Error(UiError.NETWORK),
            viewModel.addressState.value
        )

        addressRepository.result = DomainResult.Success(FakeAddressRepository.ADDRESS)
        viewModel.retryAddress()
        advanceUntilIdle()

        assertEquals(
            WalkAddressUiState.Content(FakeAddressRepository.ADDRESS),
            viewModel.addressState.value
        )
        assertEquals(listOf(point, point), addressRepository.requests)
        viewModel.stopWalk()
    }

    @Test
    fun `address refreshes only after one hundred meters`() = runTest {
        val locationRepository = FakeLocationRepository()
        val addressRepository = FakeAddressRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository,
            addressRepository = addressRepository
        )
        val first = GeoPoint(55.75, 37.61)
        val near = GeoPoint(55.75045, 37.61)
        val far = GeoPoint(55.75135, 37.61)

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(first)
        advanceUntilIdle()
        locationRepository.emit(near)
        advanceUntilIdle()
        locationRepository.emit(far)
        advanceUntilIdle()

        assertEquals(listOf(first, far), addressRepository.requests)
        viewModel.stopWalk()
    }

    @Test
    fun `play story narrates the current story`() = runTest {
        val tts = FakeTtsRepository()
        val story = story(id = "narration")
        val viewModel = createViewModel(
            repository = FakeStoryRepository(history = MutableStateFlow(listOf(story))),
            ttsRepository = tts
        )

        viewModel.uiState.test {
            var state = awaitItem()
            while (state is WalkUiState.Loading) {
                state = awaitItem()
            }
            viewModel.playStory()
            advanceUntilIdle()

            assertEquals(story.text, tts.spokenText)
            assertEquals("ru", tts.spokenLanguage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `narration controls delegate to tts`() = runTest {
        val tts = FakeTtsRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            ttsRepository = tts
        )

        viewModel.pauseStory()
        viewModel.resumeStory()
        viewModel.stopStory()

        assertEquals(1, tts.pauseCalls)
        assertEquals(1, tts.resumeCalls)
        assertEquals(1, tts.stopCalls)
    }

    @Test
    fun `stop walk stops narration`() = runTest {
        val tts = FakeTtsRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            ttsRepository = tts
        )

        viewModel.startWalk()
        runCurrent()
        viewModel.stopWalk()

        assertEquals(1, tts.stopCalls)
    }

    @Test
    fun `nearby place is generated and auto narrated`() = runTest {
        val tts = FakeTtsRepository()
        val point = GeoPoint(55.75, 37.61)
        val place = Place(
            id = "osm:node/1",
            name = "Красная площадь",
            type = PlaceType.PARK,
            location = point
        )
        val locationRepository = FakeLocationRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository,
            placeRepository = FakePlaceRepository(nearbyPlaces = listOf(place)),
            ttsRepository = tts
        )

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(point)
        advanceUntilIdle()

        val state = viewModel.placeState.value
        assertTrue("state=$state", state is WalkPlaceUiState.Ready)
        assertEquals(place.name, (state as WalkPlaceUiState.Ready).place.name)
        assertEquals(place.id, state.story.placeId)
        assertEquals(state.story.text, tts.spokenText)
        assertEquals("ru", tts.spokenLanguage)
        viewModel.stopWalk()
    }

    @Test
    fun `bare address becomes a neighborhood story`() = runTest {
        val point = GeoPoint(55.75, 37.61)
        val locationRepository = FakeLocationRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository,
            placeRepository = FakePlaceRepository(nearbyPlaces = emptyList())
        )

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(point)
        advanceUntilIdle()

        val state = viewModel.placeState.value
        assertTrue("state=$state", state is WalkPlaceUiState.Ready)
        assertEquals(
            FakeAddressRepository.ADDRESS.shortName,
            (state as WalkPlaceUiState.Ready).place.name
        )
        assertTrue(state.place.facts.any { it.text.startsWith("Адрес:") })
        viewModel.stopWalk()
    }

    @Test
    fun `bare address story mentions nearby named places`() = runTest {
        val point = GeoPoint(55.75, 37.61)
        val school = Place(
            id = "osm:node/1",
            name = "Школа № 64",
            type = PlaceType.BUILDING,
            location = GeoPoint(55.751, 37.61),
            tags = mapOf("amenity" to "school")
        )
        val locationRepository = FakeLocationRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository,
            placeRepository = FakePlaceRepository(
                nearbyPlacesByRadius = mapOf(600 to listOf(school))
            )
        )

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(point)
        advanceUntilIdle()

        val state = viewModel.placeState.value
        assertTrue("state=$state", state is WalkPlaceUiState.Ready)
        assertTrue(
            (state as WalkPlaceUiState.Ready).place.facts.any {
                it.text.contains("Школа № 64")
            }
        )
        viewModel.stopWalk()
    }

    @Test
    fun `a plain building farther than 50 m becomes an address story`() = runTest {
        val point = GeoPoint(55.75, 37.61)
        val building = Place(
            id = "osm:way/1",
            name = "Жилой дом",
            type = PlaceType.BUILDING,
            location = GeoPoint(55.751, 37.61),
            tags = mapOf("building" to "yes")
        )
        val locationRepository = FakeLocationRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository,
            placeRepository = FakePlaceRepository(nearbyPlaces = listOf(building))
        )

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(point)
        advanceUntilIdle()

        val state = viewModel.placeState.value
        assertTrue("state=$state", state is WalkPlaceUiState.Ready)
        assertEquals(
            FakeAddressRepository.ADDRESS.shortName,
            (state as WalkPlaceUiState.Ready).place.name
        )
        assertTrue(state.place.facts.any { it.text.contains("Жилой дом") })
        viewModel.stopWalk()
    }

    @Test
    fun `named address poi becomes a place when nothing is mapped nearby`() = runTest {
        val point = GeoPoint(55.75, 37.61)
        val locationRepository = FakeLocationRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository,
            addressRepository = FakeAddressRepository(
                result = DomainResult.Success(FakeAddressRepository.POI_ADDRESS)
            ),
            placeRepository = FakePlaceRepository(nearbyPlaces = emptyList())
        )

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(point)
        advanceUntilIdle()

        val state = viewModel.placeState.value
        assertTrue("state=$state", state is WalkPlaceUiState.Ready)
        assertEquals(
            FakeAddressRepository.POI_ADDRESS.poiName,
            (state as WalkPlaceUiState.Ready).place.name
        )
        viewModel.stopWalk()
    }

    @Test
    fun `place search failure with a known address still builds a story`() = runTest {
        val point = GeoPoint(55.75, 37.61)
        val locationRepository = FakeLocationRepository()
        val placeRepository = FakePlaceRepository(failure = IOException("offline"))
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository,
            placeRepository = placeRepository
        )

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(point)
        advanceUntilIdle()

        val state = viewModel.placeState.value
        assertTrue("state=$state", state is WalkPlaceUiState.Ready)
        assertEquals(
            FakeAddressRepository.ADDRESS.shortName,
            (state as WalkPlaceUiState.Ready).place.name
        )
        viewModel.stopWalk()
    }

    @Test
    fun `stop walk clears place state`() = runTest {
        val point = GeoPoint(55.75, 37.61)
        val place = Place("osm:node/1", "Парк", PlaceType.PARK, point)
        val locationRepository = FakeLocationRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository,
            placeRepository = FakePlaceRepository(nearbyPlaces = listOf(place))
        )

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(point)
        advanceUntilIdle()
        assertTrue(viewModel.placeState.value is WalkPlaceUiState.Ready)

        viewModel.stopWalk()

        assertEquals(WalkPlaceUiState.Idle, viewModel.placeState.value)
    }

    @Test
    fun `place failure without an address becomes a network error`() = runTest {
        val point = GeoPoint(55.75, 37.61)
        val locationRepository = FakeLocationRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository,
            addressRepository = FakeAddressRepository(
                result = DomainResult.Failure(
                    DomainError(DomainErrorType.NETWORK, "Нет адреса")
                )
            ),
            placeRepository = FakePlaceRepository(failure = IOException("offline"))
        )

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(point)
        advanceUntilIdle()

        assertEquals(
            WalkPlaceUiState.Error(WalkError.NETWORK),
            viewModel.placeState.value
        )
        viewModel.stopWalk()
    }

    @Test
    fun `story timeout becomes a timeout error`() = runTest {
        val point = GeoPoint(55.75, 37.61)
        val place = Place("osm:node/1", "Парк", PlaceType.PARK, point)
        val locationRepository = FakeLocationRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(
                generateError = DomainException(
                    DomainError(DomainErrorType.TIMEOUT, "timeout")
                )
            ),
            locationRepository = locationRepository,
            placeRepository = FakePlaceRepository(nearbyPlaces = listOf(place))
        )

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(point)
        advanceUntilIdle()

        assertEquals(
            WalkPlaceUiState.Error(WalkError.TIMEOUT),
            viewModel.placeState.value
        )
        viewModel.stopWalk()
    }

    @Test
    fun `story server failure becomes a server error`() = runTest {
        val point = GeoPoint(55.75, 37.61)
        val place = Place("osm:node/1", "Парк", PlaceType.PARK, point)
        val locationRepository = FakeLocationRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(
                generateError = RuntimeException("server down")
            ),
            locationRepository = locationRepository,
            placeRepository = FakePlaceRepository(nearbyPlaces = listOf(place))
        )

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(point)
        advanceUntilIdle()

        assertEquals(
            WalkPlaceUiState.Error(WalkError.SERVER),
            viewModel.placeState.value
        )
        viewModel.stopWalk()
    }

    @Test
    fun `pause and resume before start do nothing`() = runTest {
        val viewModel = createViewModel(repository = FakeStoryRepository())

        viewModel.pauseWalk()
        viewModel.resumeWalk()

        assertFalse(viewModel.locationState.value.isWalking)
        assertEquals(null, viewModel.locationState.value.point)
    }

    @Test
    fun `play story without a story does nothing`() = runTest {
        val tts = FakeTtsRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            ttsRepository = tts
        )

        viewModel.playStory()

        assertNull(tts.spokenText)
    }

    @Test
    fun `retry without a point keeps idle state`() = runTest {
        val viewModel = createViewModel(repository = FakeStoryRepository())

        viewModel.retryPlace()
        viewModel.retryAddress()

        assertEquals(WalkPlaceUiState.Idle, viewModel.placeState.value)
        assertEquals(WalkAddressUiState.Idle, viewModel.addressState.value)
    }

    @Test
    fun `stop walk twice is safe`() = runTest {
        val viewModel = createViewModel(repository = FakeStoryRepository())

        viewModel.stopWalk()
        viewModel.stopWalk()

        assertEquals(WalkPlaceUiState.Idle, viewModel.placeState.value)
        assertFalse(viewModel.locationState.value.isWalking)
    }

    @Test
    fun `start walk twice keeps walking`() = runTest {
        val locationRepository = FakeLocationRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(),
            locationRepository = locationRepository
        )

        viewModel.startWalk()
        viewModel.startWalk()

        assertTrue(viewModel.locationState.value.isWalking)
        viewModel.stopWalk()
    }

    @Test
    fun `unknown domain error becomes unknown error`() = runTest {
        val point = GeoPoint(55.75, 37.61)
        val place = Place("osm:node/1", "Парк", PlaceType.PARK, point)
        val locationRepository = FakeLocationRepository()
        val viewModel = createViewModel(
            repository = FakeStoryRepository(
                generateError = DomainException(
                    DomainError(DomainErrorType.UNKNOWN, "unknown")
                )
            ),
            locationRepository = locationRepository,
            placeRepository = FakePlaceRepository(nearbyPlaces = listOf(place))
        )

        viewModel.startWalk()
        runCurrent()
        locationRepository.emit(point)
        advanceUntilIdle()

        assertEquals(
            WalkPlaceUiState.Error(WalkError.UNKNOWN),
            viewModel.placeState.value
        )
        viewModel.stopWalk()
    }

    private fun createViewModel(
        repository: FakeStoryRepository,
        consent: Boolean = true,
        locationRepository: FakeLocationRepository = FakeLocationRepository(),
        addressRepository: FakeAddressRepository = FakeAddressRepository(),
        placeRepository: FakePlaceRepository = FakePlaceRepository(),
        ttsRepository: FakeTtsRepository = FakeTtsRepository(),
        settingsRepository: FakeSettingsRepository? = null
    ): WalkViewModel {
        val settings = settingsRepository ?: FakeSettingsRepository(consent = consent)
        return WalkViewModel(
            getLastStory = GetLastStoryUseCase(repository),
            observeLocationConsent = ObserveLocationConsentUseCase(settings),
            startWalkUseCase = StartWalkUseCase(locationRepository, settings),
            getAddress = GetAddressUseCase(addressRepository),
            detectNearbyPlace = DetectNearbyPlaceUseCase(placeRepository),
            generateStory = GenerateStoryUseCase(
                repository,
                EnrichPlaceUseCase(placeRepository)
            ),
            speakStoryUseCase = SpeakStoryUseCase(ttsRepository),
            observeLanguage = ObserveLanguageUseCase(settings)
        )
    }

    private fun story(
        id: String,
        createdAt: String = "2026-11-17T10:00:00Z"
    ): Story = Story(
        id = id,
        placeId = "place-$id",
        title = "Рассказ $id",
        text = "Текст рассказа. ".repeat(4),
        language = "ru",
        createdAt = Instant.parse(createdAt),
        cached = true
    )
}

private class FakeStoryRepository(
    var history: Flow<List<Story>> = MutableStateFlow(emptyList()),
    var generateError: Throwable? = null
) : StoryRepository {

    override suspend fun generate(place: Place, language: String): Story {
        generateError?.let { throw it }
        return Story(
            id = "story_${place.id}",
            placeId = place.id,
            title = place.name ?: "Рассказ",
            text = "Это достаточно длинный текст рассказа для проверки озвучки места.",
            language = language,
            createdAt = Instant.now()
        )
    }

    override suspend fun save(story: Story) = Unit

    override suspend fun getCached(placeId: String, language: String): Story? = null

    override fun observeHistory(): Flow<List<Story>> = history
}
