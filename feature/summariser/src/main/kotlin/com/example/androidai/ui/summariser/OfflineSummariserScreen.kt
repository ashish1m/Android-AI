package com.example.androidai.ui.summariser

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.androidai.core.ui.R as CoreUiR
import com.example.androidai.feature.summariser.R
import com.example.androidai.ui.theme.AndroidAITheme

@Composable
fun OfflineSummariserScreen(
    modifier: Modifier = Modifier,
    viewModel: OfflineSummariserViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current

    OfflineSummariserContent(
        uiState = uiState,
        onTextChanged = viewModel::onTextChanged,
        onAllowCloudChanged = viewModel::onAllowCloudChanged,
        onSummariseClick = {
            keyboardController?.hide()
            viewModel.summarise()
        },
        onCancelClick = viewModel::cancel,
        modifier = modifier,
    )
}

@Composable
fun OfflineSummariserContent(
    uiState: OfflineSummariserUiState,
    onTextChanged: (String) -> Unit,
    onAllowCloudChanged: (Boolean) -> Unit,
    onSummariseClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacingMedium = dimensionResource(CoreUiR.dimen.spacing_medium)
    val spacingSmall = dimensionResource(CoreUiR.dimen.spacing_small)
    val minTouchTarget = dimensionResource(CoreUiR.dimen.touch_target_min)

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(spacingMedium)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacingMedium),
        ) {
            Text(
                text = stringResource(R.string.summariser_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )

            NanoStatusChip(
                nanoState = uiState.nanoState,
                modifier = Modifier.fillMaxWidth(),
            )

            CloudFallbackSwitchRow(
                allowCloud = uiState.allowCloud,
                enabled = !uiState.isRunning,
                onAllowCloudChanged = onAllowCloudChanged,
            )

            SummariserInputSection(
                inputText = uiState.inputText,
                charCount = uiState.charCount,
                estimatedTokens = uiState.estimatedTokens,
                willUseCloudForLength = uiState.willUseCloudForLength,
                isRunning = uiState.isRunning,
                onTextChanged = onTextChanged,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacingSmall, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (uiState.isRunning) {
                    OutlinedButton(
                        onClick = onCancelClick,
                        modifier = Modifier.heightIn(min = minTouchTarget),
                    ) {
                        Text(stringResource(R.string.summariser_cancel_button))
                    }
                } else {
                    Button(
                        onClick = onSummariseClick,
                        modifier = Modifier.heightIn(min = minTouchTarget),
                    ) {
                        Text(stringResource(R.string.summariser_button))
                    }
                }
            }

            if (uiState.blockedReason != null) {
                SummariserMessageBanner(
                    title = stringResource(R.string.summariser_blocked_title),
                    message = uiState.blockedReason,
                    isError = false,
                )
            }

            if (uiState.errorMessage != null) {
                SummariserMessageBanner(
                    title = stringResource(R.string.summariser_error_title),
                    message = uiState.errorMessage,
                    isError = true,
                )
            }

            if (uiState.sourceLabel != null || uiState.summaryText.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(spacingSmall)) {
                    SummaryAnswerCard(
                        sourceLabel = uiState.sourceLabel,
                        sourceKind = uiState.sourceKind,
                        summaryText = uiState.summaryText,
                    )

                    val firstWordsMillis = uiState.firstWordsMillis
                    if (firstWordsMillis != null) {
                        val timingText = if (uiState.doneMillis != null) {
                            stringResource(
                                R.string.summariser_timing_done,
                                firstWordsMillis,
                                uiState.doneMillis,
                            )
                        } else {
                            stringResource(
                                R.string.summariser_timing_streaming,
                                firstWordsMillis,
                            )
                        }
                        Text(
                            text = timingText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Nano Ready Light", showBackground = true)
@Preview(name = "Nano Ready Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OfflineSummariserReadyPreview() {
    AndroidAITheme {
        OfflineSummariserContent(
            uiState = OfflineSummariserUiState(
                nanoState = NanoReadinessState.Ready,
                allowCloud = true,
                inputText = "Android 16 brings on-device summarization via Gemini Nano so apps can stay fast and private even offline.",
                charCount = 620,
                estimatedTokens = 155,
                sourceLabel = "On this phone · Gemini Nano",
                sourceKind = SummarySourceKind.ON_DEVICE,
                summaryText = "* Summarises articles directly on the device.\n* Protects user privacy without network calls.\n* Falls back to cloud only when allowed.",
                firstWordsMillis = 142L,
                doneMillis = 684L,
            ),
            onTextChanged = {},
            onAllowCloudChanged = {},
            onSummariseClick = {},
            onCancelClick = {},
        )
    }
}

@Preview(name = "Downloading & Cloud Limit", showBackground = true)
@Composable
private fun OfflineSummariserDownloadingPreview() {
    AndroidAITheme {
        OfflineSummariserContent(
            uiState = OfflineSummariserUiState(
                nanoState = NanoReadinessState.Downloading(42),
                allowCloud = true,
                inputText = "Long article text...",
                charCount = 14_400,
                estimatedTokens = 3_600,
                willUseCloudForLength = true,
                sourceLabel = "Cloud · Too long for on-device",
                sourceKind = SummarySourceKind.CLOUD,
                summaryText = "* Handles longer documents in the cloud.",
                firstWordsMillis = 310L,
                doneMillis = 920L,
            ),
            onTextChanged = {},
            onAllowCloudChanged = {},
            onSummariseClick = {},
            onCancelClick = {},
        )
    }
}
