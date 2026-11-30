package com.citylisten.data.local

import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Story
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class StoryEntityMapperTest {

    private val story = Story(
        id = "story-1",
        placeId = "osm:node/1",
        title = "Парк",
        text = "Рассказ о парке.",
        language = "ru",
        createdAt = Instant.ofEpochMilli(1_800_000_000_000),
        cached = true,
        location = GeoPoint(56.3108606, 43.9334479)
    )

    @Test
    fun `round trips a story with coordinates`() {
        val restored = story.toEntity().toDomain()

        assertEquals(story, restored)
    }

    @Test
    fun `keeps a story without coordinates location null`() {
        val entity = story.toEntity().copy(
            latitude = null,
            longitude = null
        )

        assertNull(entity.toDomain().location)
    }

    @Test
    fun `stores the current cache version`() {
        assertEquals(STORY_CACHE_VERSION, story.toEntity().version)
    }

    @Test
    fun `maps cached flag and timestamp`() {
        val entity = story.toEntity()

        assertEquals(true, entity.cached)
        assertEquals(story.createdAt.toEpochMilli(), entity.createdAt)
        assertEquals(story.id, entity.id)
        assertEquals(story.placeId, entity.placeId)
    }
}
