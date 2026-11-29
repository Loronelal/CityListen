@file:OptIn(kotlinx.serialization.InternalSerializationApi::class)
package com.citylisten.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * История, возвращённая бэкендом CityListen.
 */
@Serializable
data class StoryDto(
    val id: String,
    val placeId: String,
    val title: String,
    val text: String,
    val language: String,
    val createdAt: String
)

/**
 * Тело запроса, отправляемого бэкенду для генерации истории о месте.
 */
@Serializable
data class GenerateStoryRequest(
    val placeId: String,
    val language: String,
    val placeName: String? = null,
    val placeType: String? = null,
    val address: String? = null,
    val facts: List<String> = emptyList()
)