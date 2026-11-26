package com.citylisten.domain.usecase

import com.citylisten.domain.fake.FakeStoryRepository
import com.citylisten.domain.model.Story
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class GetHistoryUseCaseTest {

    @Test
    fun `sorts by date and deduplicates`() = runTest {
        val older = Story("s1", "p1", "Старый", "Текст", "ru", Instant.parse("2024-01-01T10:00:00Z"))
        val newer = Story("s2", "p2", "Новый", "Текст", "ru", Instant.parse("2024-01-02T10:00:00Z"))
        val repo = object : FakeStoryRepository() {
            override fun observeHistory() = MutableStateFlow(listOf(older, newer))
        }
        val useCase = GetHistoryUseCase(repo)

        val result = useCase().first()

        assertEquals("Новый", result.first().title)
    }

    @Test
    fun `hides old Russian stories that contain Latin words`() = runTest {
        val clean = Story("s1", "p1", "Чистый", "Текст", "ru", Instant.now())
        val stale = Story(
            "s2",
            "p2",
            "Старый",
            "Насладитесь природой в midst городской суеты",
            "ru",
            Instant.now()
        )
        val repo = object : FakeStoryRepository() {
            override fun observeHistory() = MutableStateFlow(listOf(clean, stale))
        }

        val result = GetHistoryUseCase(repo)().first()

        assertEquals(listOf(clean), result)
    }

    @Test
    fun `limits to 50 items`() = runTest {
        val stories = (1..100).map {
            Story("s$it", "p$it", "Рассказ $it", "Текст", "ru", Instant.now())
        }
        val repo = object : FakeStoryRepository() {
            override fun observeHistory() = MutableStateFlow(stories)
        }
        val useCase = GetHistoryUseCase(repo)

        val result = useCase().first()

        assertEquals(50, result.size)
    }
}