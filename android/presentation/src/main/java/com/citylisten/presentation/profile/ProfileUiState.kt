package com.citylisten.presentation.profile

/**
 * Состояние редактирования профиля, включая загрузку, ошибку валидации и результат сохранения.
 */
data class ProfileUiState(
    val isLoading: Boolean = true,
    val displayName: String = "",
    val savedName: String = "",
    val error: String? = null,
    val errorCode: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
)
