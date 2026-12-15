package com.example.androidai.ui.summariser

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidai.common.CoroutineDispatchers
import com.example.androidai.common.ElapsedTimeClock
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.SummaryRoute
import com.example.androidai.domain.model.SummaryStreamEvent
import com.example.androidai.domain.repository.SummariserSession
import com.example.androidai.domain.usecase.CreateSummariserSessionUseCase
import com.example.androidai.domain.usecase.EstimateSummaryTokensUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
open class OfflineSummariserViewModel @Inject constructor(
    createSession: CreateSummariserSessionUseCase,
    private val estimateTokens: EstimateSummaryTokensUseCase,
    private val dispatchers: CoroutineDispatchers,
    private val clock: ElapsedTimeClock,
) : ViewModel() {

    private val session: SummariserSession = createSession()

    private val _uiState = MutableStateFlow(OfflineSummariserUiState())
    val uiState: StateFlow<OfflineSummariserUiState> = _uiState.asStateFlow()

    private var summarizeJob: Job? = null

    init {
        prepareNanoOnce()
    }

    private fun prepareNanoOnce() {
        viewModelScope.launch(dispatchers.io) {
            val result = try {
                session.ensureReady { progress ->
                    val percent = (progress * 100f).toInt().coerceIn(0, 100)
                    _uiState.update { state ->
                        state.copy(nanoState = NanoReadinessState.Downloading(percent))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                DomainResult.Success(false)
            }

            val nextState = when (result) {
                is DomainResult.Success -> if (result.value) {
                    NanoReadinessState.Ready
                } else {
                    NanoReadinessState.Unavailable
                }

                is DomainResult.Failure -> NanoReadinessState.Unavailable
            }
            _uiState.update { state -> state.copy(nanoState = nextState) }
        }
    }

    fun onTextChanged(text: String) {
        val tokens = estimateTokens(text)
        _uiState.update { state ->
            state.copy(
                inputText = text,
                charCount = text.length,
                estimatedTokens = tokens,
                willUseCloudForLength = tokens > EstimateSummaryTokensUseCase.ON_DEVICE_TOKEN_LIMIT,
                blockedReason = null,
            )
        }
    }

    fun onAllowCloudChanged(allowed: Boolean) {
        _uiState.update { state ->
            state.copy(
                allowCloud = allowed,
                blockedReason = null,
            )
        }
    }

    fun summarise() {
        val current = _uiState.value
        if (current.isRunning) return

        val nanoReady = current.nanoState is NanoReadinessState.Ready
        when (val route = session.chooseRoute(current.inputText, nanoReady, current.allowCloud)) {
            is SummaryRoute.Blocked -> {
                _uiState.update { state ->
                    state.copy(
                        blockedReason = route.reason,
                        errorMessage = null,
                    )
                }
            }

            is SummaryRoute.OnDevice -> startOnDeviceSummarisation(
                text = current.inputText,
                cloudAllowed = current.allowCloud,
            )

            is SummaryRoute.Cloud -> startCloudSummarisation(
                text = current.inputText,
                reason = route.reason,
            )
        }
    }

    private fun startOnDeviceSummarisation(
        text: String,
        cloudAllowed: Boolean,
    ) {
        val startMillis = clock.elapsedRealtimeMillis()
        _uiState.update { state ->
            state.copy(
                isRunning = true,
                sourceLabel = null,
                sourceKind = null,
                summaryText = "",
                firstWordsMillis = null,
                doneMillis = null,
                blockedReason = null,
                errorMessage = null,
            )
        }

        summarizeJob = viewModelScope.launch {
            try {
                var failed = false
                session.summarizeWithFallback(text, cloudAllowed).collect { result ->
                    when (result) {
                        is DomainResult.Success -> handleFallbackEvent(result.value, startMillis)
                        is DomainResult.Failure -> {
                            failed = true
                            _uiState.update { state ->
                                state.copy(
                                    isRunning = false,
                                    errorMessage = result.error.toFriendlyMessage(),
                                )
                            }
                        }
                    }
                }
                if (!failed) {
                    val doneMillis = (clock.elapsedRealtimeMillis() - startMillis).coerceAtLeast(0L)
                    _uiState.update { state ->
                        state.copy(
                            isRunning = false,
                            doneMillis = doneMillis,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _uiState.update { state ->
                    state.copy(
                        isRunning = false,
                        errorMessage = DEFAULT_FRIENDLY_ERROR,
                    )
                }
            } finally {
                if (summarizeJob === coroutineContext[Job]) {
                    summarizeJob = null
                }
            }
        }
    }

    private fun startCloudSummarisation(
        text: String,
        reason: String,
    ) {
        val startMillis = clock.elapsedRealtimeMillis()
        _uiState.update { state ->
            state.copy(
                isRunning = true,
                sourceLabel = "Cloud · $reason",
                sourceKind = SummarySourceKind.CLOUD,
                summaryText = "",
                firstWordsMillis = null,
                doneMillis = null,
                blockedReason = null,
                errorMessage = null,
            )
        }

        summarizeJob = viewModelScope.launch {
            try {
                var failed = false
                session.summarizeInCloud(text).collect { result ->
                    when (result) {
                        is DomainResult.Success -> appendSummaryPiece(result.value, startMillis)
                        is DomainResult.Failure -> {
                            failed = true
                            _uiState.update { state ->
                                state.copy(
                                    isRunning = false,
                                    errorMessage = result.error.toFriendlyMessage(),
                                )
                            }
                        }
                    }
                }
                if (!failed) {
                    val doneMillis = (clock.elapsedRealtimeMillis() - startMillis).coerceAtLeast(0L)
                    _uiState.update { state ->
                        state.copy(
                            isRunning = false,
                            doneMillis = doneMillis,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _uiState.update { state ->
                    state.copy(
                        isRunning = false,
                        errorMessage = DEFAULT_FRIENDLY_ERROR,
                    )
                }
            } finally {
                if (summarizeJob === coroutineContext[Job]) {
                    summarizeJob = null
                }
            }
        }
    }

    private fun handleFallbackEvent(
        event: SummaryStreamEvent,
        startMillis: Long,
    ) {
        when (event) {
            is SummaryStreamEvent.Source -> {
                val kind = if (event.label.startsWith(CLOUD_SOURCE_PREFIX, ignoreCase = true)) {
                    SummarySourceKind.CLOUD
                } else {
                    SummarySourceKind.ON_DEVICE
                }
                _uiState.update { state ->
                    state.copy(
                        sourceLabel = event.label,
                        sourceKind = kind,
                    )
                }
            }

            is SummaryStreamEvent.Reset -> {
                _uiState.update { state ->
                    state.copy(
                        summaryText = "",
                        firstWordsMillis = null,
                    )
                }
            }

            is SummaryStreamEvent.Piece -> appendSummaryPiece(event.text, startMillis)
        }
    }

    private fun appendSummaryPiece(
        piece: String,
        startMillis: Long,
    ) {
        if (piece.isEmpty()) return
        _uiState.update { state ->
            val firstWords = state.firstWordsMillis
                ?: (clock.elapsedRealtimeMillis() - startMillis).coerceAtLeast(0L)
            state.copy(
                summaryText = state.summaryText + piece,
                firstWordsMillis = firstWords,
            )
        }
    }

    fun cancel() {
        val job = summarizeJob ?: return
        summarizeJob = null
        _uiState.update { state -> state.copy(isRunning = false) }
        job.cancel()
    }

    override fun onCleared() {
        super.onCleared()
        summarizeJob?.cancel()
        summarizeJob = null
        session.close()
    }

    private fun DomainError.toFriendlyMessage(): String =
        message?.takeIf(String::isNotBlank) ?: DEFAULT_FRIENDLY_ERROR

    private companion object {
        const val CLOUD_SOURCE_PREFIX = "Cloud"
        const val DEFAULT_FRIENDLY_ERROR =
            "Something went wrong while summarising. Please try again."
    }
}
