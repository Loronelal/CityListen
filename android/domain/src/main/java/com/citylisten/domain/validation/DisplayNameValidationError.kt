package com.citylisten.domain.validation

/**
 * Stable codes for display-name validation failures.
 * The presentation layer maps them to localized strings.
 */
enum class DisplayNameValidationError {
    EMPTY,
    TOO_SHORT,
    TOO_LONG,
    INVALID_CHARACTERS
}
