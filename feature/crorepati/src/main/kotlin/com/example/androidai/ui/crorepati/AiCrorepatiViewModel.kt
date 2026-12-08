package com.example.androidai.ui.crorepati

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

sealed interface AiCrorepatiUiEvent {
    data class ShowMessage(val message: String) : AiCrorepatiUiEvent
    data class ShareText(val text: String) : AiCrorepatiUiEvent
}

@HiltViewModel
class AiCrorepatiViewModel @Inject constructor(
    private val quizProvider: QuizProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiCrorepatiUiState())
    val uiState: StateFlow<AiCrorepatiUiState> = _uiState.asStateFlow()

    private val _events = Channel<AiCrorepatiUiEvent>(Channel.BUFFERED)
    val events: Flow<AiCrorepatiUiEvent> = _events.receiveAsFlow()

    private val _reportedWrongQuestions = mutableListOf<ReportedWrongQuestion>()
    val reportedWrongQuestions: List<ReportedWrongQuestion>
        get() = _reportedWrongQuestions.toList()

    fun selectPresetTopic(topic: String) {
        val state = _uiState.value
        if (state.screen != CrorepatiScreen.Topic || state.isLoading) return
        _uiState.value = state.copy(
            selectedPresetTopic = topic,
            customTopic = "",
        )
    }

    fun onCustomTopicChanged(topic: String) {
        val state = _uiState.value
        if (state.screen != CrorepatiScreen.Topic || state.isLoading) return
        _uiState.value = state.copy(
            customTopic = topic,
            selectedPresetTopic = if (topic.isNotEmpty()) null else state.selectedPresetTopic,
        )
    }

    fun startGame() {
        val state = _uiState.value
        val topic = state.activeTopic
        if (state.screen != CrorepatiScreen.Topic || state.isLoading || topic.isBlank()) return

        _uiState.value = state.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            delay(LOADING_DELAY)
            val loadedQuestions = try {
                quizProvider.getQuestions(topic)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            }
            if (loadedQuestions.isNullOrEmpty()) {
                _uiState.value = _uiState.value.copy(
                    screen = CrorepatiScreen.Topic,
                    isLoading = false,
                    errorMessage = INVALID_QUESTIONS_MESSAGE,
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    screen = CrorepatiScreen.Question,
                    isLoading = false,
                    errorMessage = null,
                    questions = loadedQuestions,
                    currentQuestionIndex = 0,
                    selectedOptionIndex = null,
                    eliminatedOptionIndices = emptySet(),
                    fiftyFiftyUsed = false,
                    askAiUsed = false,
                    aiHintMessage = null,
                    hasReportedCurrentQuestion = false,
                    correctCount = 0,
                    missedQuestion = null,
                    wonPrize = AiCrorepatiUiState.ZERO_PRIZE,
                )
            }
        }
    }

    fun selectOption(optionIndex: Int) {
        val state = _uiState.value
        if (state.screen != CrorepatiScreen.Question ||
            state.isAnswerRevealed ||
            optionIndex in state.eliminatedOptionIndices
        ) {
            return
        }
        val question = state.currentQuestion ?: return
        if (optionIndex !in question.options.indices) return

        val isCorrect = optionIndex == question.correctIndex
        _uiState.value = if (isCorrect) {
            state.copy(
                selectedOptionIndex = optionIndex,
                correctCount = state.correctCount + 1,
                wonPrize = state.currentPrize,
                missedQuestion = null,
            )
        } else {
            state.copy(
                selectedOptionIndex = optionIndex,
                missedQuestion = question,
            )
        }
    }

    fun continueAfterAnswer() {
        val state = _uiState.value
        if (state.screen != CrorepatiScreen.Question || !state.isAnswerRevealed) return

        if (state.isCurrentAnswerCorrect && state.currentQuestionIndex < state.questions.lastIndex) {
            _uiState.value = state.copy(
                currentQuestionIndex = state.currentQuestionIndex + 1,
                selectedOptionIndex = null,
                eliminatedOptionIndices = emptySet(),
                aiHintMessage = null,
                hasReportedCurrentQuestion = false,
            )
        } else {
            _uiState.value = state.copy(screen = CrorepatiScreen.Result)
        }
    }

    fun useFiftyFifty() {
        val state = _uiState.value
        if (state.screen != CrorepatiScreen.Question || state.fiftyFiftyUsed || state.isAnswerRevealed) {
            return
        }
        val question = state.currentQuestion ?: return
        val wrongIndices = question.options.indices.filter { it != question.correctIndex }
        if (wrongIndices.size < 2) return

        val first = wrongIndices[question.id % wrongIndices.size]
        val second = wrongIndices[(question.id + 1) % wrongIndices.size]
        _uiState.value = state.copy(
            fiftyFiftyUsed = true,
            eliminatedOptionIndices = setOf(first, second),
        )
    }

    fun useAskAi() {
        val state = _uiState.value
        if (state.screen != CrorepatiScreen.Question || state.askAiUsed || state.isAnswerRevealed) {
            return
        }
        val question = state.currentQuestion ?: return
        _uiState.value = state.copy(
            askAiUsed = true,
            aiHintMessage = question.aiHint.ifBlank { "Asking AI for a hint..." },
        )
        viewModelScope.launch {
            val hint = try {
                quizProvider.getHint(state.activeTopic, question)
                    ?.takeIf { it.isNotBlank() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            }
            val current = _uiState.value
            if (current.screen == CrorepatiScreen.Question &&
                current.currentQuestion == question &&
                current.askAiUsed
            ) {
                _uiState.value = current.copy(
                    aiHintMessage = hint
                        ?: question.aiHint.ifBlank { "I couldn't come up with a hint. Try again later." },
                )
            }
        }
    }

    fun reportWrongAnswer() {
        val state = _uiState.value
        val question = state.currentQuestion
        if (state.screen != CrorepatiScreen.Question ||
            state.hasReportedCurrentQuestion ||
            question == null
        ) return
        _reportedWrongQuestions += ReportedWrongQuestion(
            topic = state.activeTopic,
            question = question,
        )
        _uiState.value = state.copy(hasReportedCurrentQuestion = true)
        _events.trySend(AiCrorepatiUiEvent.ShowMessage(REPORT_CONFIRMATION_MESSAGE))
    }

    fun shareText() {
        val state = _uiState.value
        val text = """
            I reached ${state.wonPrize} on my AI Crorepati 💰
            Topic: ${state.activeTopic}
            Can you beat me?
            #31DaysOfAndroidAI
        """.trimIndent()
        _events.trySend(AiCrorepatiUiEvent.ShareText(text))
    }

    fun playAgain() {
        val current = _uiState.value
        _uiState.value = AiCrorepatiUiState(
            selectedPresetTopic = current.selectedPresetTopic,
            customTopic = current.customTopic,
        )
    }

    private companion object {
        val LOADING_DELAY = 900.milliseconds
        const val REPORT_CONFIRMATION_MESSAGE = "Thanks! Reported this question for review."
        const val INVALID_QUESTIONS_MESSAGE = "Those questions didn't pass our checks. Try again."
    }
}
