package com.citylisten.domain.usecase

import com.citylisten.domain.fake.FakeStoryRepository
import com.citylisten.domain.model.Story
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class GetStoryUseCaseTest {

    private val story = Story(
        id = "story-1",
        placeId = "osm:node/1",
        title = "Парк",
        text = "Рассказ о парке.",
        language = "ru",
        createdAt = Instant.parse("2026-11-29T12:00:00Z")
    )
    private val repository = FakeStoryRepository(
        history = MutableStateFlow(listOf(story))
    )
    private val useCase = GetStoryUseCase(repository)

    @Test
    fun `returns a story by id`() = runTest {
        assertEquals(story, useCase("story-1"))
    }

    @Test
    fun `returns null for an unknown story id`() = runTest {
        assertNull(useCase("missing"))
    }
}
