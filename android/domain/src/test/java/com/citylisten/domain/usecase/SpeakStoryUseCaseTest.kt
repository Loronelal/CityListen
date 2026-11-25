package com.citylisten.domain.usecase

import com.citylisten.domain.fake.FakeTtsRepository
import com.citylisten.domain.model.Story
import com.citylisten.domain.repository.TtsState
import com.citylisten.domain.result.DomainResult
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeakStoryUseCaseTest {

    private val tts = FakeTtsRepository()
    private var now = 10_000L
    private val useCase = SpeakStoryUseCase(tts) { now }

    @Test
    fun `speaks story text in the story language`() = runTest {
        val story = story()

        val result = useCase(story)

        assertTrue(result is DomainResult.Success)
        assertEquals(story.text, tts.spokenText)
        assertEquals("ru", tts.spokenLanguage)
    }

    @Test
    fun `rejects a story that is too short`() = runTest {
        val result = useCase(story(text = "Коротко"))

        assertTrue(result is DomainResult.Failure)
        assertEquals(null, tts.spokenText)
    }

    @Test
    fun `throttles repeated playback`() = runTest {
        val story = story()

        assertTrue(useCase(story) is DomainResult.Success)
        now += SpeakStoryUseCase.MIN_INTERVAL_MS - 1
        assertTrue(useCase(story) is DomainResult.Failure)

        now += 1
        assertTrue(useCase(story) is DomainResult.Success)
    }

    @Test
    fun `delegates playback controls and exposes state`() = runTest {
        useCase(story())
        assertEquals(TtsState.SPEAKING, useCase.observeState().first())

        useCase.pause()
        assertEquals(1, tts.pauseCalls)
        assertEquals(TtsState.PAUSED, useCase.observeState().first())

        useCase.resume()
        assertEquals(1, tts.resumeCalls)

        useCase.stop()
        assertEquals(1, tts.stopCalls)
        assertEquals(TtsState.IDLE, useCase.observeState().first())
    }

    private fun story(
        text: String = "Вы находитесь у здания по адресу Административная улица, 8. " +
            "Типичная городская застройка начала XX века."
    ) = Story(
        id = "story-1",
        placeId = "place-1",
        title = "Административная, 8",
        text = text,
        language = "ru",
        createdAt = Instant.parse("2026-11-17T10:00:00Z"),
        cached = true
    )
}
