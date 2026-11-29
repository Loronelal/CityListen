package com.citylisten.data.repository

import com.citylisten.data.local.STORY_CACHE_VERSION
import com.citylisten.data.local.StoryDao
import com.citylisten.data.local.toDomain
import com.citylisten.data.local.toEntity
import com.citylisten.data.remote.api.CityListenApi
import com.citylisten.data.remote.dto.GenerateStoryRequest
import com.citylisten.data.remote.mapper.toDomain
import com.citylisten.data.remote.safeApiCall
import com.citylisten.domain.model.Place
import com.citylisten.domain.model.Story
import com.citylisten.domain.repository.StoryRepository
import com.citylisten.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Генерирует истории с помощью LLM на бэкенде и переходит к локальной сборке
 * из фактов OSM/Wikipedia, когда сервис недоступен.
 *
 * Запасной вариант важен для основного сценария прогулки: история места должна
 * воспроизводиться, даже если сеть медленная, LLM недоступна или пользователь офлайн.
 */
class StoryRepositoryImpl @Inject constructor(
    private val api: CityListenApi,
    private val storyDao: StoryDao,
    private val localStoryComposer: LocalStoryComposer
) : StoryRepository {

    /**
     * Генерирует историю удалённо с локальным запасным вариантом, затем сохраняет её в историю.
     */
    override suspend fun generate(place: Place, language: String): Story {
        val story = remoteStory(place, language)
            ?: localStoryComposer.compose(place, language)
        storyDao.insert(story.toEntity())
        return story
    }

    /**
     * Сохраняет историю в локальном хранилище.
     */
    override suspend fun save(story: Story) {
        storyDao.insert(story.toEntity())
    }

    /**
     * Возвращает кэшированную историю для места и языка с текущей версией кэша.
     */
    override suspend fun getCached(placeId: String, language: String): Story? {
        return storyDao.getCached(placeId, language, STORY_CACHE_VERSION)
            ?.toDomain()
            ?.copy(cached = true)
    }

    /**
     * Наблюдает за историей, оставляя только самую новую историю для каждого места.
     */
    override fun observeHistory(): Flow<List<Story>> {
        return storyDao.observeAll().map { entities ->
            // A place can be revisited and regenerated, especially when an old
            // local fallback was replaced by a proper story. The history is a
            // list of places the user heard, so keep only the newest story per
            // place instead of showing the same address several times.
            entities
                .distinctBy { it.placeId }
                .map { it.toDomain() }
        }
    }

    private suspend fun remoteStory(place: Place, language: String): Story? {
        val address = place.facts
            .firstOrNull {
                it.text.startsWith(ADDRESS_PREFIX) || it.text.startsWith(EN_ADDRESS_PREFIX)
            }
            ?.text
            ?.substringAfter(':')
            ?.trim()
        val request = GenerateStoryRequest(
            placeId = place.id,
            language = language.take(2),
            placeName = place.name,
            placeType = place.tags["amenity"]
                ?: place.tags["tourism"]
                ?: place.tags["historic"]
                ?: place.type.name.lowercase(),
            address = address,
            facts = place.facts
                .map { it.text }
                .filter { it.isNotBlank() }
                .take(MAX_FACTS)
        )
        return when (val result = safeApiCall { api.generateStory(request) }) {
            is DomainResult.Success -> {
                val remote = result.data.toDomain(location = place.location)
                if (remote.text.length < MIN_REMOTE_TEXT_LENGTH) {
                    null
                } else {
                    remote.copy(title = place.name ?: remote.title)
                }
            }
            is DomainResult.Failure -> null
        }
    }

    companion object {
        private const val ADDRESS_PREFIX = "Адрес:"
        private const val EN_ADDRESS_PREFIX = "Address:"
        private const val MAX_FACTS = 4
        private const val MIN_REMOTE_TEXT_LENGTH = 50
    }
}
