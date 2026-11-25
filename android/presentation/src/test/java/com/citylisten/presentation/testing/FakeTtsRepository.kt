package com.citylisten.presentation.testing

import com.citylisten.domain.repository.TtsRepository
import com.citylisten.domain.repository.TtsState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeTtsRepository : TtsRepository {

    var spokenText: String? = null
    var spokenLanguage: String? = null
    var pauseCalls = 0
    var resumeCalls = 0
    var stopCalls = 0

    val state = MutableStateFlow(TtsState.IDLE)

    override suspend fun speak(text: String, language: String) {
        spokenText = text
        spokenLanguage = language
        state.value = TtsState.SPEAKING
    }

    override fun pause() {
        pauseCalls++
        state.value = TtsState.PAUSED
    }

    override fun resume() {
        resumeCalls++
        state.value = TtsState.SPEAKING
    }

    override fun stop() {
        stopCalls++
        state.value = TtsState.IDLE
    }

    override fun observeState(): Flow<TtsState> = state
}
