package com.example.androidai.ui.greeting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.usecase.CountPromptTokensUseCase
import com.example.androidai.domain.usecase.StreamPromptResponseUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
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

@HiltViewModel
class GreetingViewModel @Inject constructor(
    private val countPromptTokens: CountPromptTokensUseCase,
    private val streamPromptResponse: StreamPromptResponseUseCase,
    private val timeSource: TimeSource = TimeSource.Monotonic
) : ViewModel() {

    private val _promptInput = MutableStateFlow("")
    val promptInput: StateFlow<String> = _promptInput.asStateFlow()

    private val _uiState = MutableStateFlow<PromptUiState>(PromptUiState.Initial)
    val uiState: StateFlow<PromptUiState> = _uiState.asStateFlow()

    private var streamingJob: Job? = null
    private var streamStartMark: TimeMark? = null

    fun onPromptChanged(prompt: String) {
        _promptInput.value = prompt
    }

    fun sendPrompt(prompt: String = _promptInput.value) {
        val currentState = _uiState.value
        if (currentState is PromptUiState.Loading ||
            (currentState as? PromptUiState.Success)?.isStreaming == true
        ) {
            return
        }

        val trimmedPrompt = prompt.trim()
        if (trimmedPrompt.isEmpty()) return

        _uiState.value = PromptUiState.Loading
        streamingJob = viewModelScope.launch {
            try {
                when (val tokenResult = countPromptTokens(trimmedPrompt)) {
                    is DomainResult.Failure -> {
                        _uiState.value = PromptUiState.Error(tokenResult.error.toDisplayMessage())
                        return@launch
                    }

                    is DomainResult.Success -> {
                        val tokenCount = tokenResult.value
                        val startMark = timeSource.markNow()
                        streamStartMark = startMark
                        var ttftMillis: Long? = null
                        val responseBuilder = StringBuilder()

                        var streamFailed = false
                        streamPromptResponse(trimmedPrompt).collect { chunkResult ->
                            when (chunkResult) {
                                is DomainResult.Success -> {
                                    if (ttftMillis == null) {
                                        ttftMillis = startMark.elapsedNow().inWholeMilliseconds
                                    }
                                    responseBuilder.append(chunkResult.value)
                                    _uiState.value = PromptUiState.Success(
                                        responseText = responseBuilder.toString(),
                                        tokenCount = tokenCount,
                                        isStreaming = true,
                                        ttftMillis = ttftMillis,
                                        totalSeconds = null
                                    )
                                }

                                is DomainResult.Failure -> {
                                    streamFailed = true
                                    _uiState.value = PromptUiState.Error(chunkResult.error.toDisplayMessage())
                                }
                            }
                        }

                        if (!streamFailed) {
                            val totalSeconds = startMark.elapsedNow().toDouble(DurationUnit.SECONDS)
                            _uiState.value = PromptUiState.Success(
                                responseText = responseBuilder.toString(),
                                tokenCount = tokenCount,
                                isStreaming = false,
                                ttftMillis = ttftMillis,
                                totalSeconds = totalSeconds
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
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

    private fun DomainError.toDisplayMessage(): String =
        message ?: "An unknown error occurred while communicating with Gemini."
}
