package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface UiState {
    object Idle : UiState
    object Generating : UiState
    data class Success(val output: SocialMediaOutput) : UiState
    data class Error(val message: String) : UiState
}

class SocialViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = ContentRepository(database.postDao())

    // Live UI State
    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    // History Flow
    val history: StateFlow<List<GujaratiPostGeneration>> = repository.allGenerations
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    var currentInputTopic = MutableStateFlow("")

    fun setInputTopic(topic: String) {
        currentInputTopic.value = topic
    }

    fun generateContent(newsOrTopic: String) {
        if (newsOrTopic.trim().isEmpty()) {
            _uiState.value = UiState.Error("Please enter a news article or topic first.")
            return
        }

        viewModelScope.launch {
            _uiState.value = UiState.Generating
            try {
                val output = repository.generateGujaratiContent(newsOrTopic)
                
                // Automatically save successful generations to history so they are never lost
                val generation = GujaratiPostGeneration(
                    topic = newsOrTopic,
                    reelImageDirection = output.reel.image_direction,
                    reelTitle = output.reel.title,
                    reelPointsString = output.reel.points.joinToString("|||"),
                    reelCta = output.reel.cta,
                    postTitle = output.post.title,
                    postParagraph = output.post.paragraph,
                    keywordsString = output.seo.keywords.joinToString("|||"),
                    hashtagsString = output.seo.hashtags.joinToString("|||")
                )
                repository.saveGeneration(generation)
                
                _uiState.value = UiState.Success(output)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "An unknown error occurred.")
            }
        }
    }

    fun selectHistoryItem(item: GujaratiPostGeneration) {
        currentInputTopic.value = item.topic
        val restoredOutput = SocialMediaOutput(
            reel = ReelOutput(
                image_direction = item.reelImageDirection,
                title = item.reelTitle,
                points = item.getReelPoints(),
                cta = item.reelCta
            ),
            post = PostOutput(
                title = item.postTitle,
                paragraph = item.postParagraph
            ),
            seo = SeoOutput(
                keywords = item.getKeywords(),
                hashtags = item.getHashtags()
            )
        )
        _uiState.value = UiState.Success(restoredOutput)
    }

    fun deleteHistoryItem(id: Int) {
        viewModelScope.launch {
            repository.deleteGeneration(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    fun resetState() {
        _uiState.value = UiState.Idle
    }
}
