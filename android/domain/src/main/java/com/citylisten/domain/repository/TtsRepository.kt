package com.citylisten.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Управление воспроизведением речи (TTS).
 */
interface TtsRepository {
    /**
     * Озвучивает [text] голосом для языка [language].
     */
    suspend fun speak(text: String, language: String)

    /**
     * Приостанавливает текущее воспроизведение.
     */
    fun pause()

    /**
     * Возобновляет приостановленное воспроизведение.
     */
    fun resume()

    /**
     * Останавливает воспроизведение и сбрасывает прогресс.
     */
    fun stop()

    /**
     * Передаёт текущее состояние воспроизведения.
     */
    fun observeState(): Flow<TtsState>
}

/**
 * Состояние воспроизведения, передаваемое [TtsRepository].
 */
enum class TtsState { IDLE, SPEAKING, PAUSED, ERROR }