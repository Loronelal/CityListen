package com.citylisten.data.remote.mapper

import com.citylisten.data.remote.dto.StoryDto
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Story
import java.time.Instant

/**
 * Преобразует DTO истории с бэкенда в доменную модель [Story], прикрепляя указанное местоположение
 * и заменяя некорректные отметки времени текущим временем.
 */
fun StoryDto.toDomain(location: GeoPoint? = null): Story = Story(
    id = id,
    placeId = placeId,
    title = title,
    text = text,
    language = language,
    createdAt = try { Instant.parse(createdAt) } catch (e: Exception) { Instant.now() },
    cached = false,
    location = location
)