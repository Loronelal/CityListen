package com.citylisten.domain.model

import java.time.Instant

/**
 * Сгенерированный рассказ о месте, кешированный локально для истории и офлайн-использования.
 */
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
     * Рассказы, созданные на устройстве, — лишь запасной вариант. Когда LLM
     * снова доступна, кешированный запасной рассказ не должен скрывать свежий.
     */
    val isLocalFallback: Boolean
        get() = id.startsWith(LOCAL_ID_PREFIX)

    /**
     * Русский рассказ не должен содержать латинские буквы. Английский рассказ не
     * должен содержать кириллицу: в старых английских рассказах могло оставаться
     * русское название улицы из адреса, поэтому они генерируются заново.
     */
    fun containsLatinLetters(): Boolean =
        language.startsWith("ru") &&
            text.any { it in 'A'..'Z' || it in 'a'..'z' }

    /**
     * Возвращает true, если в английском рассказе есть кириллица и его нужно сгенерировать заново.
     */
    fun containsCyrillicLetters(): Boolean =
        language.startsWith("en") &&
            text.any { it in '\u0400'..'\u04FF' }

    /**
     * Возвращает true, если текст рассказа использует неподходящую письменность для своего [language].
     */
    fun isStaleForLanguage(): Boolean =
        containsLatinLetters() || containsCyrillicLetters()

    companion object {
        const val LOCAL_ID_PREFIX = "local:"
    }
}