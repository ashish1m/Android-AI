package com.example.androidai.ui.roast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.ParsedRoast
import com.example.androidai.domain.service.Style
import com.example.androidai.domain.usecase.ParseRoastResponseUseCase
import com.example.androidai.domain.usecase.StreamCodeRoastUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RoastUiState(
    val codeInput: String = "",
    val selectedStyle: Style = Style.EXAMPLES,
    val submittedCode: String = "",
    val rawReply: String = "",
    val parsedRoast: ParsedRoast? = null,
    val isStreaming: Boolean = false,
    val errorMessage: String? = null,
)

sealed interface RoastUiEvent {
    data class ShowMessage(val message: String) : RoastUiEvent
}

@HiltViewModel
class RoastMyCodeViewModel @Inject constructor(
    private val streamCodeRoast: StreamCodeRoastUseCase,
    private val parseRoastResponse: ParseRoastResponseUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoastUiState())
    val uiState: StateFlow<RoastUiState> = _uiState.asStateFlow()

    private val _events = Channel<RoastUiEvent>(Channel.BUFFERED)
    val events: Flow<RoastUiEvent> = _events.receiveAsFlow()

    fun onCodeChanged(code: String) {
        _uiState.update { current ->
            current.copy(
                codeInput = code,
                errorMessage = null,
            )
        }
    }

    fun onStyleSelected(style: Style) {
        _uiState.update { current ->
            current.copy(
                selectedStyle = style,
                errorMessage = null,
            )
        }
    }

    fun roastCode() {
        val current = _uiState.value
        if (current.isStreaming || current.codeInput.isBlank()) return

        val codeToRoast = current.codeInput.trim()
        val style = current.selectedStyle

        _uiState.update {
            it.copy(
                submittedCode = codeToRoast,
                rawReply = "",
                parsedRoast = null,
                isStreaming = true,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            try {
                val responseBuilder = StringBuilder()
                var failedMessage: String? = null
                streamCodeRoast(style = style, code = codeToRoast).collect { chunkResult ->
                    when (chunkResult) {
                        is DomainResult.Success -> {
                            responseBuilder.append(chunkResult.value)
                            val fullReply = responseBuilder.toString()
                            val parsed = parseRoastResponse(fullReply)
                            _uiState.update {
                                it.copy(
                                    rawReply = fullReply,
                                    parsedRoast = parsed,
                                )
                            }
                        }

                        is DomainResult.Failure -> {
                            failedMessage = chunkResult.error.toDisplayMessage()
                        }
                    }
                }
                _uiState.update {
                    it.copy(
                        isStreaming = false,
                        errorMessage = failedMessage,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun onShareError(message: String) {
        _events.trySend(RoastUiEvent.ShowMessage(message))
    }

    private fun DomainError.toDisplayMessage(): String =
        message ?: "An error occurred while generating the roast."
}
