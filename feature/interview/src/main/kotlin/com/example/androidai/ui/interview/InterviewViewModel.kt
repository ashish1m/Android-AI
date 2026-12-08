package com.example.androidai.ui.interview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.InterviewMemory
import com.example.androidai.domain.model.InterviewReply
import com.example.androidai.domain.model.Usage
import com.example.androidai.domain.repository.InterviewSession
import com.example.androidai.domain.usecase.AskInitialInterviewQuestionUseCase
import com.example.androidai.domain.usecase.CreateInterviewSessionUseCase
import com.example.androidai.domain.usecase.EvaluateFinalInterviewTurnUseCase
import com.example.androidai.domain.usecase.ParseScorecardUseCase
import com.example.androidai.domain.usecase.SubmitInterviewAnswerUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface InterviewUiEvent {
    data class ShowMessage(val message: String) : InterviewUiEvent
}

@HiltViewModel
class InterviewViewModel @Inject constructor(
    private val createInterviewSession: CreateInterviewSessionUseCase,
    private val askInitialQuestion: AskInitialInterviewQuestionUseCase,
    private val submitInterviewAnswer: SubmitInterviewAnswerUseCase,
    private val evaluateFinalTurn: EvaluateFinalInterviewTurnUseCase,
    private val parseScorecard: ParseScorecardUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(UiState())
    val uiState = _uiState.asStateFlow()

    private val _events = Channel<InterviewUiEvent>(Channel.BUFFERED)
    val events: Flow<InterviewUiEvent> = _events.receiveAsFlow()

    private var session: InterviewSession? = null
    private var pendingRequest: PendingRequest? = null

    fun selectTopic(topic: String) {
        if (_uiState.value.screen == MockInterviewScreen.Setup) {
            _uiState.value = _uiState.value.copy(selectedTopic = topic)
        }
    }

    fun selectLevel(level: String) {
        if (_uiState.value.screen == MockInterviewScreen.Setup) {
            _uiState.value = _uiState.value.copy(selectedLevel = level)
        }
    }

    fun onAnswerChanged(answer: String) {
        val state = _uiState.value
        if (state.screen == MockInterviewScreen.Interview && !state.isWaiting) {
            _uiState.value = state.copy(answer = answer)
        }
    }

    fun start(topic: String = _uiState.value.selectedTopic, level: String = _uiState.value.selectedLevel) {
        val state = _uiState.value
        if (state.screen != MockInterviewScreen.Setup || state.isWaiting || topic.isBlank() || level.isBlank()) {
            return
        }

        session = null
        pendingRequest = PendingRequest(kind = RequestKind.INITIAL)
        _uiState.value = UiState(
            screen = MockInterviewScreen.Interview,
            selectedTopic = topic,
            selectedLevel = level,
            isWaiting = true,
        )
        runPendingRequest()
    }

    fun submit(answer: String = _uiState.value.answer) {
        val state = _uiState.value
        if (state.screen != MockInterviewScreen.Interview || state.isWaiting ||
            state.questionNumber !in 1..InterviewOptions.questionCount || answer.isBlank()
        ) {
            return
        }

        val trimmedAnswer = answer.trim()
        pendingRequest = PendingRequest(
            kind = if (state.questionNumber == InterviewOptions.questionCount) {
                RequestKind.FINAL_FULL
            } else {
                RequestKind.ANSWER
            },
            questionNumber = state.questionNumber,
            submittedAnswer = trimmedAnswer,
        )
        _uiState.value = state.copy(answer = answer, isWaiting = true, errorMessage = null)
        runPendingRequest()
    }

    fun retry() {
        if (_uiState.value.isWaiting || _uiState.value.errorMessage == null || pendingRequest == null) return
        _uiState.value = _uiState.value.copy(isWaiting = true, errorMessage = null)
        runPendingRequest()
    }

    fun newInterview() {
        if (_uiState.value.isWaiting) return
        session = null
        pendingRequest = null
        _uiState.value = UiState(
            selectedTopic = _uiState.value.selectedTopic,
            selectedLevel = _uiState.value.selectedLevel,
        )
    }

    fun onShareError(message: String) {
        _events.trySend(InterviewUiEvent.ShowMessage(message))
    }

    private fun runPendingRequest() {
        viewModelScope.launch {
            try {
                val state = _uiState.value
                val activeSession = session ?: createInterviewSession(
                    topic = state.selectedTopic,
                    level = state.selectedLevel,
                ).also { session = it }
                var request = requireNotNull(pendingRequest)

                while (true) {
                    val result: DomainResult<InterviewReply> = when (request.kind) {
                        RequestKind.INITIAL -> askInitialQuestion(activeSession)
                        RequestKind.ANSWER -> submitInterviewAnswer(
                            session = activeSession,
                            questionNumber = request.questionNumber,
                            totalQuestions = InterviewOptions.questionCount,
                            answer = request.submittedAnswer.orEmpty(),
                        )

                        RequestKind.FINAL_FULL -> evaluateFinalTurn(
                            session = activeSession,
                            questionNumber = request.questionNumber,
                            totalQuestions = InterviewOptions.questionCount,
                            answer = request.submittedAnswer.orEmpty(),
                            memory = InterviewMemory.FULL,
                        )

                        RequestKind.FINAL_LAST_3 -> evaluateFinalTurn(
                            session = activeSession,
                            questionNumber = request.questionNumber,
                            totalQuestions = InterviewOptions.questionCount,
                            answer = request.submittedAnswer.orEmpty(),
                            memory = InterviewMemory.LAST_3,
                        )
                    }

                    when (result) {
                        is DomainResult.Failure -> {
                            _uiState.value = _uiState.value.copy(
                                isWaiting = false,
                                errorMessage = result.error.toDisplayMessage(),
                            )
                            return@launch
                        }

                        is DomainResult.Success -> {
                            val reply = result.value

                            when (request.kind) {
                                RequestKind.INITIAL -> {
                                    _uiState.value = _uiState.value.withUsage(reply.usage).copy(
                                        messages = listOf(InterviewMessage(1, reply.text, fromInterviewer = true)),
                                        questionNumber = 1,
                                        isWaiting = false,
                                        errorMessage = null,
                                    )
                                    pendingRequest = null
                                    return@launch
                                }

                                RequestKind.ANSWER -> {
                                    val messages = _uiState.value.messages
                                    val nextId = (messages.maxOfOrNull { it.id } ?: 0) + 1
                                    _uiState.value = _uiState.value.withUsage(reply.usage).copy(
                                        messages = messages + listOf(
                                            InterviewMessage(
                                                nextId,
                                                request.submittedAnswer.orEmpty(),
                                                fromInterviewer = false,
                                            ),
                                            InterviewMessage(nextId + 1, reply.text, fromInterviewer = true),
                                        ),
                                        questionNumber = _uiState.value.questionNumber + 1,
                                        answer = "",
                                        isWaiting = false,
                                        errorMessage = null,
                                    )
                                    pendingRequest = null
                                    return@launch
                                }

                                RequestKind.FINAL_FULL -> {
                                    _uiState.value = _uiState.value.withUsage(reply.usage).copy(
                                        fullMemoryScorecard = parseScorecard(reply.text, reply.usage.input),
                                    )
                                    request = request.copy(kind = RequestKind.FINAL_LAST_3)
                                    pendingRequest = request
                                }

                                RequestKind.FINAL_LAST_3 -> {
                                    val messages = _uiState.value.messages
                                    val nextId = (messages.maxOfOrNull { it.id } ?: 0) + 1
                                    _uiState.value = _uiState.value.withUsage(reply.usage).copy(
                                        screen = MockInterviewScreen.Scorecard,
                                        messages = messages + InterviewMessage(
                                            nextId,
                                            request.submittedAnswer.orEmpty(),
                                            fromInterviewer = false,
                                        ),
                                        answer = "",
                                        lastThreeTurnsScorecard = parseScorecard(reply.text, reply.usage.input),
                                        isWaiting = false,
                                        errorMessage = null,
                                    )
                                    pendingRequest = null
                                    return@launch
                                }
                            }
                        }
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            }
        }
    }

    private fun UiState.withUsage(usage: Usage): UiState = copy(
        totalUsage = Usage(
            input = totalUsage.input + usage.input,
            output = totalUsage.output + usage.output,
        ),
        requestInputTokens = requestInputTokens + usage.input,
    )

    private fun DomainError.toDisplayMessage(): String =
        message ?: "The interview request failed. Please retry."

    private data class PendingRequest(
        val kind: RequestKind,
        val questionNumber: Int = 0,
        val submittedAnswer: String? = null,
    )

    private enum class RequestKind {
        INITIAL,
        ANSWER,
        FINAL_FULL,
        FINAL_LAST_3,
    }
}
