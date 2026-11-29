package com.citylisten.domain.validation

/**
 * Стабильные коды ошибок валидации отображаемого имени.
 * Слой представления сопоставляет их с локализованными строками.
 */
enum class DisplayNameValidationError {
    EMPTY,
    TOO_SHORT,
    TOO_LONG,
    INVALID_CHARACTERS
}
