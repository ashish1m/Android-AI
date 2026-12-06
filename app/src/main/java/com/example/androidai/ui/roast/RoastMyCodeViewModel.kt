package com.example.androidai.ui.roast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidai.domain.model.ParsedRoast
import com.example.androidai.domain.repository.RoastClientFactory
import com.example.androidai.domain.repository.RoastCodeClient
import com.example.androidai.domain.service.Style
import com.example.androidai.domain.usecase.ParseRoastResponseUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

@HiltViewModel
class RoastMyCodeViewModel @Inject constructor(
    private val roastClientFactory: RoastClientFactory,
    private val parseRoastResponse: ParseRoastResponseUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoastUiState())
    val uiState: StateFlow<RoastUiState> = _uiState.asStateFlow()

    private val modelsByStyle = mutableMapOf<Style, RoastCodeClient>()

    private fun modelClientFor(style: Style): RoastCodeClient =
        modelsByStyle.getOrPut(style) { roastClientFactory.create(style) }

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

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    submittedCode = codeToRoast,
                    rawReply = "",
                    parsedRoast = null,
                    isStreaming = true,
                    errorMessage = null,
                )
            }
            try {
                val client = modelClientFor(style)
                val responseBuilder = StringBuilder()
                client.generateContentStream(codeToRoast).collect { chunk ->
                    responseBuilder.append(chunk)
                    val fullReply = responseBuilder.toString()
                    val parsed = parseRoastResponse(fullReply)
                    _uiState.update {
                        it.copy(
                            rawReply = fullReply,
                            parsedRoast = parsed,
                        )
                    }
                }
                _uiState.update { it.copy(isStreaming = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isStreaming = false,
                        errorMessage = e.localizedMessage
                            ?: "An error occurred while generating the roast.",
                    )
                }
            }
        }
    }

    fun onShareError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }
}
