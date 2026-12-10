package com.example.androidai.ui.sampling

import androidx.lifecycle.ViewModel
import com.example.androidai.domain.model.WordProbability
import com.example.androidai.domain.usecase.EvaluateSamplingUseCase
import com.example.androidai.domain.usecase.PickSampleWordsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class SamplingPlaygroundUiState(
    val sentenceTemplate: String = "The best thing about Android is that it's ___",
    val temperature: Float = DEFAULT_TEMPERATURE,
    val topK: Int = MAX_TOP_K,
    val topP: Float = MAX_TOP_P,
    val words: List<WordProbability> = emptyList(),
    val pickCounts: Map<String, Int> = emptyMap(),
    val errorMessage: String? = null,
) {
    companion object {
        const val MIN_TEMPERATURE = 0.1f
        const val MAX_TEMPERATURE = 2.0f
        const val DEFAULT_TEMPERATURE = 1.0f
        const val MIN_TOP_K = 1
        const val MAX_TOP_K = 6
        const val MIN_TOP_P = 0.1f
        const val MAX_TOP_P = 1.0f
        const val PICK_BATCH_SIZE = 20
    }
}

@HiltViewModel
class SamplingPlaygroundViewModel @Inject constructor(
    private val evaluateSampling: EvaluateSamplingUseCase,
    private val pickSampleWords: PickSampleWordsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        buildState(
            temperature = SamplingPlaygroundUiState.DEFAULT_TEMPERATURE,
            topK = SamplingPlaygroundUiState.MAX_TOP_K,
            topP = SamplingPlaygroundUiState.MAX_TOP_P,
        ),
    )
    val uiState: StateFlow<SamplingPlaygroundUiState> = _uiState.asStateFlow()

    fun onTemperatureChanged(temperature: Float) {
        val clamped = temperature.coerceIn(
            SamplingPlaygroundUiState.MIN_TEMPERATURE,
            SamplingPlaygroundUiState.MAX_TEMPERATURE,
        )
        _uiState.update { current ->
            if (clamped == current.temperature) {
                current
            } else {
                buildState(
                    temperature = clamped,
                    topK = current.topK,
                    topP = current.topP,
                )
            }
        }
    }

    fun onTopKChanged(topK: Int) {
        val clamped = topK.coerceIn(
            SamplingPlaygroundUiState.MIN_TOP_K,
            SamplingPlaygroundUiState.MAX_TOP_K,
        )
        _uiState.update { current ->
            if (clamped == current.topK) {
                current
            } else {
                buildState(
                    temperature = current.temperature,
                    topK = clamped,
                    topP = current.topP,
                )
            }
        }
    }

    fun onTopPChanged(topP: Float) {
        val clamped = topP.coerceIn(
            SamplingPlaygroundUiState.MIN_TOP_P,
            SamplingPlaygroundUiState.MAX_TOP_P,
        )
        _uiState.update { current ->
            if (clamped == current.topP) {
                current
            } else {
                buildState(
                    temperature = current.temperature,
                    topK = current.topK,
                    topP = clamped,
                )
            }
        }
    }

    fun pickTwentyWords() {
        _uiState.update { current ->
            try {
                val counts = pickSampleWords(
                    temperature = current.temperature.toDouble(),
                    topK = current.topK,
                    topP = current.topP.toDouble(),
                    count = SamplingPlaygroundUiState.PICK_BATCH_SIZE,
                )
                current.copy(pickCounts = counts, errorMessage = null)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                current.copy(errorMessage = e.message ?: "Failed to pick sample words")
            }
        }
    }

    private fun buildState(
        temperature: Float,
        topK: Int,
        topP: Float,
        pickCounts: Map<String, Int> = emptyMap(),
    ): SamplingPlaygroundUiState {
        return try {
            val words = evaluateSampling(
                temperature = temperature.toDouble(),
                topK = topK,
                topP = topP.toDouble(),
            )
            SamplingPlaygroundUiState(
                temperature = temperature,
                topK = topK,
                topP = topP,
                words = words,
                pickCounts = pickCounts,
                errorMessage = null,
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            SamplingPlaygroundUiState(
                temperature = temperature,
                topK = topK,
                topP = topP,
                words = emptyList(),
                pickCounts = pickCounts,
                errorMessage = e.message ?: "Failed to evaluate sampling probabilities",
            )
        }
    }
}

