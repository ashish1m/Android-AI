package com.example.androidai.ui.interview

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
import com.example.androidai.feature.interview.R
import com.example.androidai.ui.common.ShareImageRequest
import com.example.androidai.ui.theme.AndroidAITheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val SCORECARD_CACHE_SUBDIRECTORY = "interview-scorecards"
private const val SCORECARD_FILE_PREFIX = "interview_scorecard_"

@Composable
fun MockInterviewerApp(
    viewModel: InterviewViewModel = hiltViewModel(),
    onShareImage: suspend (ShareImageRequest) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val graphicsLayer = rememberGraphicsLayer()
    val coroutineScope = rememberCoroutineScope()
    val chooserTitle = stringResource(R.string.interview_share_chooser_title)
    val shareErrorFallback = stringResource(R.string.interview_share_error_fallback)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is InterviewUiEvent.ShowMessage -> onShowMessage(event.message)
            }
        }
    }

    val captureModifier = Modifier.drawWithContent {
        graphicsLayer.record { this@drawWithContent.drawContent() }
        drawLayer(graphicsLayer)
    }

    AndroidAITheme(useNotebookPalette = true) {
        when (uiState.screen) {
            MockInterviewScreen.Setup -> SetupScreen(
                selectedTopic = uiState.selectedTopic,
                selectedLevel = uiState.selectedLevel,
                onTopicSelected = viewModel::selectTopic,
                onLevelSelected = viewModel::selectLevel,
                onStartInterview = viewModel::start,
            )

            MockInterviewScreen.Interview -> InterviewScreen(
                questionNumber = uiState.questionNumber,
                messages = uiState.messages,
                isWaiting = uiState.isWaiting,
                answer = uiState.answer,
                errorMessage = uiState.errorMessage,
                totalUsage = uiState.totalUsage,
                requestInputTokens = uiState.requestInputTokens,
                onAnswerChanged = viewModel::onAnswerChanged,
                onSend = viewModel::submit,
                onRetry = viewModel::retry,
            )

            MockInterviewScreen.Scorecard -> ScorecardScreen(
                fullMemoryFeedback = uiState.fullMemoryScorecard,
                lastThreeTurnsFeedback = uiState.lastThreeTurnsScorecard,
                totalUsage = uiState.totalUsage,
                captureModifier = captureModifier,
                onShare = {
                    coroutineScope.launch {
                        try {
                            val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                            onShareImage(
                                ShareImageRequest(
                                    bitmap = bitmap,
                                    subdirectory = SCORECARD_CACHE_SUBDIRECTORY,
                                    filePrefix = SCORECARD_FILE_PREFIX,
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
                onNewInterview = viewModel::newInterview,
            )
        }
    }
}
