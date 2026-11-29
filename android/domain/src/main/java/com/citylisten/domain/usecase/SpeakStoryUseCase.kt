package com.citylisten.domain.usecase

import com.citylisten.domain.model.Story
import com.citylisten.domain.repository.TtsRepository
import com.citylisten.domain.repository.TtsState
import com.citylisten.domain.result.DomainError
import com.citylisten.domain.result.DomainErrorType
import com.citylisten.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

/**
 * Озвучивает рассказ с помощью синтеза речи, проверяя входные данные и частоту вызовов.
 */
class SpeakStoryUseCase(
    private val ttsRepository: TtsRepository,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private var lastSpokenAt: Long = -MIN_INTERVAL_MS

    /**
     * Озвучивает [story], если она достаточно длинная и лимит частоты истёк;
     * возвращает ошибку при неверном вводе или сбое TTS.
     */
    suspend operator fun invoke(story: Story): DomainResult<Unit> {
        if (story.text.length < MIN_TEXT_LENGTH) {
            return DomainResult.Failure(
                DomainError(DomainErrorType.INVALID_INPUT, "Рассказ слишком короткий")
            )
        }
        val now = clock()
        if (now - lastSpokenAt < MIN_INTERVAL_MS) {
            return DomainResult.Failure(
                DomainError(DomainErrorType.INVALID_INPUT, "Слишком часто")
            )
        }
        try {
            ttsRepository.speak(story.text, story.language)
        } catch (e: Exception) {
            return DomainResult.Failure(
                DomainError(DomainErrorType.TTS, "Ошибка озвучки", e)
            )
        }
        lastSpokenAt = now
        return DomainResult.Success(Unit)
    }

    /**
     * Приостанавливает воспроизведение TTS.
     */
    fun pause() = ttsRepository.pause()

    /**
     * Возобновляет приостановленное воспроизведение TTS.
     */
    fun resume() = ttsRepository.resume()

    /**
     * Останавливает воспроизведение TTS.
     */
    fun stop() = ttsRepository.stop()

    /**
     * Передаёт текущее состояние воспроизведения TTS.
     */
    fun observeState(): Flow<TtsState> = ttsRepository.observeState()

    companion object {
        const val MIN_TEXT_LENGTH = 50
        const val MIN_INTERVAL_MS = 2_000L
    }
}