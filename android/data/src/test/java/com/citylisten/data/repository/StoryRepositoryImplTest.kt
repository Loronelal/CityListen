package com.citylisten.data.repository

import com.citylisten.data.local.STORY_CACHE_VERSION
import com.citylisten.data.local.StoryDao
import com.citylisten.data.local.StoryEntity
import com.citylisten.data.remote.api.CityListenApi
import com.citylisten.data.remote.dto.StoryDto
import com.citylisten.domain.model.Fact
import com.citylisten.domain.model.FactSource
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place
import com.citylisten.domain.model.PlaceType
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class StoryRepositoryImplTest {

    private val api: CityListenApi = mockk()
    private val dao: StoryDao = mockk(relaxed = true)
    private val repository = StoryRepositoryImpl(api, dao, LocalStoryComposer())

    private val place = Place(
        id = "osm:node/1808680334",
        name = "Ю. А. Гагарину",
        type = PlaceType.MONUMENT,
        location = GeoPoint(56.3280567, 43.8553248),
        facts = listOf(
            Fact("Вид памятника: бюст", FactSource.OSM),
            Fact(
                "Юрий Алексеевич Гагарин — первый человек, совершивший полёт в космос.",
                FactSource.WIKIPEDIA
            )
        )
    )

    @Test
    fun `stores and returns a remote story when the service responds`() = runTest {
        coEvery { api.generateStory(any()) } returns StoryDto(
            id = "story_remote",
            placeId = place.id,
            title = "Remote title",
            text = "Живой рассказ о Гагарине, его полёте в космос и о том, " +
                "почему этот бюст важен для города.",
            language = "ru",
            createdAt = "2026-11-30T18:00:00Z"
        )

        val story = repository.generate(place, "ru")

        assertEquals("story_remote", story.id)
        assertEquals(place.name, story.title)
        assertEquals(place.location, story.location)
        assertTrue(!story.isLocalFallback)
        coVerify { dao.insert(any()) }
    }

    @Test
    fun `falls back to local facts when the service is unavailable`() = runTest {
        coEvery { api.generateStory(any()) } throws IOException("offline")

        val story = repository.generate(place, "ru")

        assertTrue(story.isLocalFallback)
        assertTrue(story.text.contains("Гагарин"))
        assertEquals(place.location, story.location)
        coVerify { dao.insert(any()) }
    }

    @Test
    fun `returns cached local story for offline reads`() = runTest {
        coEvery { dao.getCached(place.id, "ru", STORY_CACHE_VERSION) } returns StoryEntity(
            id = "local:${place.id}:ru",
            placeId = place.id,
            title = place.name.orEmpty(),
            text = "Старый локальный рассказ",
            language = "ru",
            createdAt = 1_800_000_000_000,
            cached = false
        )

        val story = repository.getCached(place.id, "ru")

        assertTrue(story != null)
        assertTrue(story!!.isLocalFallback)
        assertTrue(story.cached)
    }

    @Test
    fun `history keeps only the newest story per place`() = runTest {
        val older = StoryEntity(
            id = "story_old",
            placeId = "address:Московское шоссе, 1",
            title = "Старый рассказ",
            text = "Старый текст",
            language = "ru",
            createdAt = 1_800_000_000_000,
            cached = false
        )
        val newer = older.copy(
            id = "story_new",
            title = "Новый рассказ",
            text = "Новый текст",
            createdAt = 1_800_000_100_000
        )
        coEvery { dao.observeAll() } returns flowOf(listOf(newer, older))

        val history = repository.observeHistory().first()

        assertEquals(1, history.size)
        assertEquals("Новый рассказ", history.first().title)
    }
}
