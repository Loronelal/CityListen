package com.citylisten.domain.usecase

import com.citylisten.domain.model.Story
import com.citylisten.domain.repository.StoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Предоставляет последний сохранённый рассказ.
 */
class GetLastStoryUseCase @Inject constructor(
    private val storyRepository: StoryRepository
) {
    /**
     * Передаёт самый новый рассказ с ожидаемой письменностью или null, если история пуста.
     */
    operator fun invoke(): Flow<Story?> =
        storyRepository.observeHistory()
            .map { stories ->
                stories.filterNot { it.containsLatinLetters() }
                    .maxByOrNull { it.createdAt }
            }
}
