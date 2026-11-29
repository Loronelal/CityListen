package com.citylisten.domain.repository

import com.citylisten.domain.model.Place
import com.citylisten.domain.model.Story
import kotlinx.coroutines.flow.Flow

/**
 * Генерирует, хранит и читает рассказы о местах.
 */
interface StoryRepository {
    /**
     * Генерирует новый рассказ о [place] для языка [language].
     */
    suspend fun generate(place: Place, language: String): Story

    /**
     * Сохраняет [story] в локальное хранилище.
     */
    suspend fun save(story: Story)

    /**
     * Возвращает кешированный рассказ для [placeId] на языке [language] или null, если его нет.
     */
    suspend fun getCached(placeId: String, language: String): Story?

    /**
     * Передаёт историю сохранённых рассказов при каждом изменении.
     */
    fun observeHistory(): Flow<List<Story>>
}