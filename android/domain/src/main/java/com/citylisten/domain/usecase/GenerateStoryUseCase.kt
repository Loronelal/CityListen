package com.citylisten.domain.usecase

import com.citylisten.domain.model.Place
import com.citylisten.domain.model.Story
import com.citylisten.domain.repository.StoryRepository
import com.citylisten.domain.result.DomainError
import com.citylisten.domain.result.DomainErrorType
import com.citylisten.domain.result.DomainException
import com.citylisten.domain.result.DomainResult

/**
 * Создаёт рассказ о месте, используя корректный кеш и сохраняя новые результаты.
 */
class GenerateStoryUseCase(
    private val storyRepository: StoryRepository,
    private val enrichPlaceUseCase: EnrichPlaceUseCase
) {
    /**
     * Возвращает кешированный или новый рассказ о [place] для языка [language], сначала
     * дополняя место; при неудачной генерации возвращает кешированный рассказ или ошибку.
     */
    suspend operator fun invoke(place: Place, language: String): DomainResult<Story> {
        val cached = storyRepository.getCached(place.id, language)
        // A cached LLM story is stable. A cached local fallback is not: retry
        // the server so a previously offline place can get a proper story.
        // Stories cached in the wrong script are also stale.
        if (cached != null && !cached.isLocalFallback && !cached.isStaleForLanguage()) {
            return DomainResult.Success(cached)
        }
        val enriched = enrichPlaceUseCase(place, language)
        val story = try {
            storyRepository.generate(enriched, language)
        } catch (e: DomainException) {
            return cached?.let { DomainResult.Success(it) }
                ?: DomainResult.Failure(e.error)
        } catch (e: Exception) {
            return cached?.let { DomainResult.Success(it) }
                ?: DomainResult.Failure(
                    DomainError(DomainErrorType.SERVER, "Не удалось сгенерировать рассказ", e)
                )
        }
        storyRepository.save(story)
        return DomainResult.Success(story)
    }
}