package com.citylisten.presentation.permission

import androidx.lifecycle.ViewModel
import com.citylisten.domain.usecase.SetLocationConsentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Сохраняет согласие пользователя на доступ к местоположению.
 */
@HiltViewModel
class PermissionViewModel @Inject constructor(
    private val setLocationConsent: SetLocationConsentUseCase
) : ViewModel() {

    /**
     * Сохраняет, предоставил ли пользователь доступ к местоположению.
     */
    suspend fun setConsent(granted: Boolean) {
        setLocationConsent(granted)
    }
}
