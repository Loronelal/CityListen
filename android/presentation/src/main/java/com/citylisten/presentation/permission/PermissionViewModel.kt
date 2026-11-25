package com.citylisten.presentation.permission

import androidx.lifecycle.ViewModel
import com.citylisten.domain.usecase.SetLocationConsentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class PermissionViewModel @Inject constructor(
    private val setLocationConsent: SetLocationConsentUseCase
) : ViewModel() {

    suspend fun setConsent(granted: Boolean) {
        setLocationConsent(granted)
    }
}
