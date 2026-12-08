package com.example.androidai.ui.crorepati

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.androidai.feature.crorepati.R
import com.example.androidai.ui.common.ShareImageRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val RESULT_CACHE_SUBDIRECTORY = "crorepati-results"
private const val RESULT_FILE_PREFIX = "crorepati_result_"

@Composable
fun AiCrorepatiApp(
    viewModel: AiCrorepatiViewModel = hiltViewModel(),
    onShareImage: suspend (ShareImageRequest) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val graphicsLayer = rememberGraphicsLayer()
    val coroutineScope = rememberCoroutineScope()
    val chooserTitle = stringResource(R.string.crorepati_share_chooser_title)
    val shareErrorFallback = stringResource(R.string.crorepati_share_error_fallback)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AiCrorepatiUiEvent.ShowMessage -> onShowMessage(event.message)
            }
        }
    }

    val captureModifier = Modifier.drawWithContent {
        graphicsLayer.record { this@drawWithContent.drawContent() }
        drawLayer(graphicsLayer)
    }

    AiCrorepatiTheme {
        when (uiState.screen) {
            CrorepatiScreen.Topic -> TopicScreen(
                availableTopics = uiState.availableTopics,
                selectedPresetTopic = uiState.selectedPresetTopic,
                customTopic = uiState.customTopic,
                isLoading = uiState.isLoading,
                canStart = uiState.activeTopic.isNotBlank() && !uiState.isLoading,
                onTopicSelected = viewModel::selectPresetTopic,
                onCustomTopicChanged = viewModel::onCustomTopicChanged,
                onStartGame = viewModel::startGame,
            )

            CrorepatiScreen.Question -> {
                val question = uiState.currentQuestion
                if (question != null) {
                    QuestionScreen(
                        questionNumber = uiState.currentQuestionNumber,
                        totalQuestions = uiState.totalQuestions,
                        currentPrize = uiState.currentPrize,
                        question = question,
                        selectedOptionIndex = uiState.selectedOptionIndex,
                        eliminatedOptionIndices = uiState.eliminatedOptionIndices,
                        fiftyFiftyUsed = uiState.fiftyFiftyUsed,
                        askAiUsed = uiState.askAiUsed,
                        aiHintMessage = uiState.aiHintMessage,
                        hasReportedCurrentQuestion = uiState.hasReportedCurrentQuestion,
                        onOptionSelected = viewModel::selectOption,
                        onUseFiftyFifty = viewModel::useFiftyFifty,
                        onUseAskAi = viewModel::useAskAi,
                        onContinue = viewModel::continueAfterAnswer,
                        onReportWrongAnswer = viewModel::reportWrongAnswer,
                    )
                }
            }

            CrorepatiScreen.Result -> ResultScreen(
                wonPrize = uiState.wonPrize,
                topic = uiState.activeTopic,
                missedQuestion = uiState.missedQuestion,
                captureModifier = captureModifier,
                onShare = {
                    coroutineScope.launch {
                        try {
                            val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                            onShareImage(
                                ShareImageRequest(
                                    bitmap = bitmap,
                                    subdirectory = RESULT_CACHE_SUBDIRECTORY,
                                    filePrefix = RESULT_FILE_PREFIX,
                                    chooserTitle = chooserTitle,
                                ),
                            )
                        } catch (exception: CancellationException) {
                            throw exception
                        } catch (exception: Exception) {
                            viewModel.onShareError(exception.localizedMessage ?: shareErrorFallback)
                        }
                    }
                },
                onPlayAgain = viewModel::playAgain,
            )
        }
    }
}
