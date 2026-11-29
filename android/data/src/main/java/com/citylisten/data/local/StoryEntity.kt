package com.citylisten.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Bumped when story generation starts using new place data, so old cached
 * stories are ignored and regenerated. History rows stay available.
 */
const val STORY_CACHE_VERSION = 2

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