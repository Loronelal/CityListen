package com.citylisten.domain.validation

import com.citylisten.domain.result.DomainError
import com.citylisten.domain.result.DomainErrorType
import com.citylisten.domain.result.DomainResult
import javax.inject.Inject

/**
 * Проверяет отображаемое имя локального гостевого профиля.
 * При успехе возвращает нормализованное имя (без пробелов по краям, с одним пробелом между словами).
 */
class DisplayNameValidator @Inject constructor() {

    /**
     * Проверяет и нормализует [rawName], возвращая имя без пробелов по краям или ошибку валидации.
     */
    fun validate(rawName: String): DomainResult<String> {
        val name = rawName.trim().replace(MULTIPLE_SPACES_REGEX, " ")
        return when {
            name.isEmpty() -> invalid(
                DisplayNameValidationError.EMPTY,
                "Введите имя"
            )
            name.length < MIN_LENGTH -> invalid(
                DisplayNameValidationError.TOO_SHORT,
                "Имя должно содержать не меньше $MIN_LENGTH символов"
            )
            name.length > MAX_LENGTH -> invalid(
                DisplayNameValidationError.TOO_LONG,
                "Имя должно содержать не больше $MAX_LENGTH символов"
            )
            !NAME_REGEX.matches(name) -> invalid(
                DisplayNameValidationError.INVALID_CHARACTERS,
                "Имя может содержать буквы, цифры, пробелы, дефис и апостроф"
            )
            else -> DomainResult.Success(name)
        }
    }

    private fun invalid(
        code: DisplayNameValidationError,
        message: String
    ): DomainResult.Failure = DomainResult.Failure(
        DomainError(
            type = DomainErrorType.INVALID_INPUT,
            message = message,
            code = code.name
        )
    )

    companion object {
        const val MIN_LENGTH = 2
        const val MAX_LENGTH = 40

        private val MULTIPLE_SPACES_REGEX = Regex(" +")
        private val NAME_REGEX = Regex("^[\\p{L}\\p{N}][\\p{L}\\p{N} .,'’-]*$")
    }
}
