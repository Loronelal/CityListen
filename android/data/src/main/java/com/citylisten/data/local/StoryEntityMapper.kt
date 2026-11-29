package com.citylisten.data.local

import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Story
import java.time.Instant

/**
 * Преобразует сохранённую сущность истории в доменную модель [Story], восстанавливая координаты, если они есть.
 */
fun StoryEntity.toDomain(): Story = Story(
    id = id,
    placeId = placeId,
    title = title,
    text = text,
    language = language,
    createdAt = Instant.ofEpochMilli(createdAt),
    cached = cached,
    location = if (latitude != null && longitude != null) {
        GeoPoint(latitude, longitude)
    } else {
        null
    }
)

/**
 * Преобразует доменную модель [Story] в сохраняемую сущность с текущей версией кэша.
 */
fun Story.toEntity(): StoryEntity = StoryEntity(
    id = id,
    placeId = placeId,
    title = title,
    text = text,
    language = language,
    createdAt = createdAt.toEpochMilli(),
    cached = cached,
    latitude = location?.latitude,
    longitude = location?.longitude,
    version = STORY_CACHE_VERSION
)