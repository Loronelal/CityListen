package com.citylisten.domain.result

/**
 * Исключение времени выполнения, несущее [DomainError]; используется для передачи доменных ошибок из suspend-кода.
 */
class DomainException(
    val error: DomainError
) : RuntimeException(error.message, error.cause)
