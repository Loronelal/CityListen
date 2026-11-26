package com.citylisten.domain.model

import java.time.Instant

data class Story(
    val id: String,
    val placeId: String,
    val title: String,
    val text: String,
    val language: String,
    val createdAt: Instant,
    val cached: Boolean = false,
    val location: GeoPoint? = null
) {
    /**
     * Stories composed on the device are only a fallback. When the LLM is
     * available again, a cached fallback must not hide a fresh story.
     */
    val isLocalFallback: Boolean
        get() = id.startsWith(LOCAL_ID_PREFIX)

    /**
     * A Russian story must not contain Latin letters. Older cached LLM stories
     * can contain words like "midst", so they are regenerated instead of
     * being treated as stable cache entries.
     */
    fun containsLatinLetters(): Boolean =
        language.startsWith("ru") &&
            text.any { it in 'A'..'Z' || it in 'a'..'z' }

    companion object {
        const val LOCAL_ID_PREFIX = "local:"
    }
}