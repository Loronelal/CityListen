package com.citylisten.domain.usecase

import com.citylisten.domain.fake.FakePlaceRepository
import com.citylisten.domain.fake.FakeStoryRepository
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place
import com.citylisten.domain.model.PlaceType
import com.citylisten.domain.model.Story
import com.citylisten.domain.result.DomainError
import com.citylisten.domain.result.DomainErrorType
import com.citylisten.domain.result.DomainException
import com.citylisten.domain.result.DomainResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class GenerateStoryUseCaseTest {

    private val place = Place("p1", "Test", PlaceType.BUILDING, GeoPoint(55.75, 37.61))

    @Test
    fun `returns cached story when available`() = runTest {
        val cached = Story("s1", "p1", "Title", "Текст рассказа", "ru", Instant.now(), cached = true)
        val storyRepo = FakeStoryRepository(cached = cached)
        val useCase = GenerateStoryUseCase(storyRepo, EnrichPlaceUseCase(FakePlaceRepository()))

        val result = useCase(place, "ru")

        assertTrue(result is DomainResult.Success)
        assertEquals("s1", (result as DomainResult.Success).data.id)
        assertTrue(storyRepo.savedStories.isEmpty())
    }

    @Test
    fun `retries the server when the cached story is a local fallback`() = runTest {
        val cached = Story(
            id = "local:p1:ru",
            placeId = "p1",
            title = "Title",
            text = "Dry local text",
            language = "ru",
            createdAt = Instant.now(),
            cached = true
        )
        val storyRepo = FakeStoryRepository(cached = cached)
        val useCase = GenerateStoryUseCase(storyRepo, EnrichPlaceUseCase(FakePlaceRepository()))

        val result = useCase(place, "ru")

        assertTrue(result is DomainResult.Success)
        assertEquals("story_p1", (result as DomainResult.Success).data.id)
        assertEquals(1, storyRepo.savedStories.size)
    }

    @Test
    fun `regenerates a cached Russian story that contains Latin words`() = runTest {
        val cached = Story(
            id = "s1",
            placeId = "p1",
            title = "Title",
            text = "Насладитесь природой в midst городской суеты",
            language = "ru",
            createdAt = Instant.now(),
            cached = true
        )
        val storyRepo = FakeStoryRepository(cached = cached)
        val useCase = GenerateStoryUseCase(storyRepo, EnrichPlaceUseCase(FakePlaceRepository()))

        val result = useCase(place, "ru")

        assertTrue(result is DomainResult.Success)
        assertEquals("story_p1", (result as DomainResult.Success).data.id)
        assertEquals(1, storyRepo.savedStories.size)
    }

    @Test
    fun `keeps a local cached story when the server still fails`() = runTest {
        val cached = Story(
            id = "local:p1:ru",
            placeId = "p1",
            title = "Title",
            text = "Dry local text",
            language = "ru",
            createdAt = Instant.now(),
            cached = true
        )
        val storyRepo = FakeStoryRepository(cached = cached, generateThrows = true)
        val useCase = GenerateStoryUseCase(storyRepo, EnrichPlaceUseCase(FakePlaceRepository()))

        val result = useCase(place, "ru")

        assertTrue(result is DomainResult.Success)
        assertEquals("local:p1:ru", (result as DomainResult.Success).data.id)
        assertTrue(storyRepo.savedStories.isEmpty())
    }

    @Test
    fun `generates and saves new story when cache is empty`() = runTest {
        val storyRepo = FakeStoryRepository(cached = null)
        val useCase = GenerateStoryUseCase(storyRepo, EnrichPlaceUseCase(FakePlaceRepository()))

        val result = useCase(place, "ru")

        assertTrue(result is DomainResult.Success)
        assertEquals(1, storyRepo.savedStories.size)
    }

    @Test
    fun `returns Failure when generation throws`() = runTest {
        val storyRepo = FakeStoryRepository(generateThrows = true)
        val useCase = GenerateStoryUseCase(storyRepo, EnrichPlaceUseCase(FakePlaceRepository()))

        val result = useCase(place, "ru")

        assertTrue(result is DomainResult.Failure)
    }

    @Test
    fun `preserves typed network error from repository`() = runTest {
        val error = DomainError(DomainErrorType.NETWORK, "Нет сети")
        val storyRepo = FakeStoryRepository(generateError = DomainException(error))
        val useCase = GenerateStoryUseCase(storyRepo, EnrichPlaceUseCase(FakePlaceRepository()))

        val result = useCase(place, "ru")

        assertTrue(result is DomainResult.Failure)
        assertEquals(error, (result as DomainResult.Failure).error)
    }
}