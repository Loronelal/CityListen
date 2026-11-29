package com.citylisten.data.hardware

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.citylisten.domain.repository.TtsRepository
import com.citylisten.domain.repository.TtsState
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Реализация [TtsRepository] для Android, оборачивающая системный движок TextToSpeech.
 */
@Singleton
class AndroidTtsRepository @Inject constructor(
    @ApplicationContext context: Context
) : TtsRepository {

    private val state = MutableStateFlow(TtsState.IDLE)
    private val ready = CompletableDeferred<Boolean>()

    private var engine: TextToSpeech? = null
    private var currentText: String? = null
    private var utteranceId: String? = null
    private var baseOffset = 0
    private var resumeOffset = 0
    private var lastRangeStart = 0

    init {
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.setOnUtteranceProgressListener(progressListener)
                ready.complete(true)
            } else {
                state.value = TtsState.ERROR
                ready.complete(false)
            }
        }
    }

    /**
     * Наблюдает за текущим состоянием синтеза речи.
     */
    override fun observeState(): Flow<TtsState> = state.asStateFlow()

    /**
     * Озвучивает переданный текст на указанном языке, прерывая предыдущую фразу.
     */
    override suspend fun speak(text: String, language: String) {
        if (!ready.await()) {
            state.value = TtsState.ERROR
            error("TextToSpeech is not available")
        }
        val tts = engine ?: run {
            state.value = TtsState.ERROR
            error("TextToSpeech is not initialized")
        }

        tts.setLanguage(Locale.forLanguageTag(language))
        currentText = text
        utteranceId = UUID.randomUUID().toString()
        baseOffset = 0
        resumeOffset = 0
        lastRangeStart = 0

        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId) != TextToSpeech.SUCCESS) {
            state.value = TtsState.ERROR
            error("TextToSpeech failed to start")
        }
        state.value = TtsState.SPEAKING
    }

    /**
     * Останавливает движок на текущей позиции, чтобы позже продолжить воспроизведение.
     */
    override fun pause() {
        if (state.value != TtsState.SPEAKING) return
        engine?.stop()
        resumeOffset = (baseOffset + lastRangeStart)
            .coerceIn(0, currentText?.length ?: 0)
        state.value = TtsState.PAUSED
    }

    /**
     * Продолжает воспроизведение с сохранённой позиции, если репозиторий приостановлен.
     */
    override fun resume() {
        if (state.value != TtsState.PAUSED) return
        val tts = engine ?: return
        val text = currentText ?: return
        val offset = resumeOffset.coerceIn(0, text.length)
        if (offset >= text.length) {
            stop()
            return
        }

        baseOffset = offset
        lastRangeStart = 0
        utteranceId = UUID.randomUUID().toString()
        if (tts.speak(text.substring(offset), TextToSpeech.QUEUE_FLUSH, null, utteranceId) !=
            TextToSpeech.SUCCESS
        ) {
            state.value = TtsState.ERROR
            return
        }
        state.value = TtsState.SPEAKING
    }

    /**
     * Останавливает воспроизведение и переводит репозиторий в состояние ожидания.
     */
    override fun stop() {
        engine?.stop()
        currentText = null
        utteranceId = null
        baseOffset = 0
        resumeOffset = 0
        lastRangeStart = 0
        state.value = TtsState.IDLE
    }

    private val progressListener = object : UtteranceProgressListener() {
        override fun onStart(id: String?) {
            if (id == utteranceId) state.value = TtsState.SPEAKING
        }

        override fun onDone(id: String?) {
            if (id == utteranceId) {
                currentText = null
                utteranceId = null
                state.value = TtsState.IDLE
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onError(id: String?) {
            if (id == utteranceId) state.value = TtsState.ERROR
        }

        override fun onError(id: String?, errorCode: Int) {
            if (id == utteranceId) state.value = TtsState.ERROR
        }

        override fun onRangeStart(id: String?, start: Int, end: Int, frame: Int) {
            if (id == utteranceId) lastRangeStart = start
        }
    }
}
