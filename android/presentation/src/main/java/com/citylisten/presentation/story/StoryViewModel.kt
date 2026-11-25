package com.citylisten.presentation.story

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.citylisten.domain.repository.TtsState
import com.citylisten.domain.usecase.GetStoryUseCase
import com.citylisten.domain.usecase.SpeakStoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getStory: GetStoryUseCase,
    private val speakStoryUseCase: SpeakStoryUseCase
) : ViewModel() {

    private val storyId: String? = savedStateHandle[STORY_ID_ARG]

    private val _uiState = MutableStateFlow<StoryUiState>(StoryUiState.Loading)
    val uiState: StateFlow<StoryUiState> = _uiState.asStateFlow()

    val narrationState: StateFlow<TtsState> = speakStoryUseCase.observeState()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TtsState.IDLE
        )

    init {
        val id = storyId
        if (id == null) {
            _uiState.value = StoryUiState.NotFound
        } else {
            viewModelScope.launch {
                val story = runCatching { getStory(id) }.getOrNull()
                _uiState.value = story?.let(StoryUiState::Content) ?: StoryUiState.NotFound
            }
        }
    }

    fun playStory() {
        val story = (uiState.value as? StoryUiState.Content)?.story ?: return
        viewModelScope.launch {
            speakStoryUseCase(story)
        }
    }

    fun pauseStory() = speakStoryUseCase.pause()

    fun resumeStory() = speakStoryUseCase.resume()

    fun stopStory() = speakStoryUseCase.stop()

    override fun onCleared() {
        speakStoryUseCase.stop()
    }

    companion object {
        const val STORY_ID_ARG = "storyId"
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
