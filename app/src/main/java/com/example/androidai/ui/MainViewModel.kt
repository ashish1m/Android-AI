package com.example.androidai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.androidai.data.repository.FirebaseGenerativeAiRepository
import com.example.androidai.data.repository.FirebaseGenerativeModelDataSource
import com.example.androidai.domain.common.DefaultCoroutineDispatchers
import com.example.androidai.domain.usecase.CountPromptTokensUseCase
import com.example.androidai.domain.usecase.StreamPromptResponseUseCase
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.DurationUnit
import kotlin.time.TimeMark
import kotlin.time.TimeSource

sealed interface PromptUiState {
    data object Initial : PromptUiState
    data object Loading : PromptUiState
    data class Success(
        val responseText: String,
        val tokenCount: Int,
        val isStreaming: Boolean = false,
        val ttftMillis: Long? = null,
        val totalSeconds: Double? = null
    ) : PromptUiState

    data class Error(val errorMessage: String) : PromptUiState
}

class MainViewModel(
    private val countPromptTokens: CountPromptTokensUseCase,
    private val streamPromptResponse: StreamPromptResponseUseCase,
    private val timeSource: TimeSource = TimeSource.Monotonic
) : ViewModel() {

    private val _uiState = MutableStateFlow<PromptUiState>(PromptUiState.Initial)
    val uiState: StateFlow<PromptUiState> = _uiState.asStateFlow()

    private var streamingJob: Job? = null
    private var streamStartMark: TimeMark? = null

    fun sendPrompt(prompt: String) {
        val currentState = _uiState.value
        if (currentState is PromptUiState.Loading ||
            (currentState as? PromptUiState.Success)?.isStreaming == true
        ) {
            return
        }

        val trimmedPrompt = prompt.trim()
        if (trimmedPrompt.isEmpty()) return

        streamingJob = viewModelScope.launch {
            _uiState.value = PromptUiState.Loading
            try {
                val tokenCount = countPromptTokens(trimmedPrompt)

                val startMark = timeSource.markNow()
                streamStartMark = startMark
                var ttftMillis: Long? = null
                val responseBuilder = StringBuilder()

                streamPromptResponse(trimmedPrompt).collect { chunk ->
                    if (ttftMillis == null) {
                        ttftMillis = startMark.elapsedNow().inWholeMilliseconds
                    }
                    responseBuilder.append(chunk)
                    _uiState.value = PromptUiState.Success(
                        responseText = responseBuilder.toString(),
                        tokenCount = tokenCount,
                        isStreaming = true,
                        ttftMillis = ttftMillis,
                        totalSeconds = null
                    )
                }

                val totalSeconds = startMark.elapsedNow().toDouble(DurationUnit.SECONDS)
                _uiState.value = PromptUiState.Success(
                    responseText = responseBuilder.toString(),
                    tokenCount = tokenCount,
                    isStreaming = false,
                    ttftMillis = ttftMillis,
                    totalSeconds = totalSeconds
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = PromptUiState.Error(
                    errorMessage = e.localizedMessage
                        ?: "An unknown error occurred while communicating with Gemini."
                )
            } finally {
                if (streamingJob === coroutineContext[Job]) {
                    streamingJob = null
                    streamStartMark = null
                }
            }
        }
    }

    fun cancelStreaming() {
        val job = streamingJob ?: return
        streamingJob = null
        val startMark = streamStartMark
        streamStartMark = null

        when (val current = _uiState.value) {
            is PromptUiState.Success -> if (current.isStreaming) {
                val totalSeconds = startMark?.elapsedNow()?.toDouble(DurationUnit.SECONDS)
                _uiState.value = current.copy(
                    isStreaming = false,
                    totalSeconds = totalSeconds
                )
            }

            is PromptUiState.Loading -> {
                _uiState.value = PromptUiState.Initial
            }

            else -> Unit
        }
        job.cancel()
    }

    companion object {
        private const val MODEL_NAME = "gemini-3.6-flash"

        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI())
                    .generativeModel(MODEL_NAME)
                val dispatchers = DefaultCoroutineDispatchers()
                val repository = FirebaseGenerativeAiRepository(
                    dataSource = FirebaseGenerativeModelDataSource(model),
                    dispatchers = dispatchers
                )
                return MainViewModel(
                    countPromptTokens = CountPromptTokensUseCase(repository),
                    streamPromptResponse = StreamPromptResponseUseCase(repository),
                    timeSource = TimeSource.Monotonic
                ) as T
            }
        }
    }
}
