package com.citylisten.domain.result

/**
 * Результат доменной операции: либо [Success] с данными, либо [Failure] с [DomainError].
 */
sealed interface DomainResult<out T> {
    /**
     * Успешный результат, содержащий [data].
     */
    data class Success<T>(val data: T) : DomainResult<T>

    /**
     * Результат с ошибкой [error], вызвавшей его.
     */
    data class Failure(val error: DomainError) : DomainResult<Nothing>
}

/**
 * Общая категория [DomainError].
 */
enum class DomainErrorType {
    NETWORK,
    TIMEOUT,
    SERVER,
    CACHE_MISS,
    PERMISSION,
    TTS,
    INVALID_INPUT,
    UNKNOWN
}

/**
 * Ошибка, возвращённая доменной операцией, с необязательными [cause] и [code].
 */
data class DomainError(
    val type: DomainErrorType,
    val message: String,
    val cause: Throwable? = null,
    val code: String? = null
)