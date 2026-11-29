package com.citylisten.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class StoryTest {

    @Test
    fun `english story with cyrillic is stale`() {
        val story = story("en", "Nearby, Ивановский съезд connects the streets.")

        assertTrue(story.isStaleForLanguage())
    }

    @Test
    fun `russian story with latin words is stale`() {
        val story = story("ru", "Рядом находится park и улица.")

        assertTrue(story.isStaleForLanguage())
    }

    @Test
    fun `clean story in its own language is stable`() {
        assertFalse(story("en", "The Kremlin walls rise above the river.").isStaleForLanguage())
        assertFalse(story("ru", "Стены Кремля поднимаются над рекой.").isStaleForLanguage())
    }

    private fun story(language: String, text: String) = Story(
        id = "story",
        placeId = "place",
        title = "Title",
        text = text,
        language = language,
        createdAt = Instant.now()
    )
}
