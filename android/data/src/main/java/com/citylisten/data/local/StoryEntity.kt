package com.citylisten.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Увеличивается, когда генерация историй начинает использовать новые данные
 * места; старые кэшированные истории игнорируются и создаются заново. Записи истории остаются доступными.
 */
const val STORY_CACHE_VERSION = 3

/**
 * Сущность Room для истории, сохранённой в локальной истории или кэше.
 */
@Entity(tableName = "stories")
data class StoryEntity(
    @PrimaryKey val id: String,
    val placeId: String,
    val title: String,
    val text: String,
    val language: String,
    val createdAt: Long,
    val cached: Boolean,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val version: Int = STORY_CACHE_VERSION
)