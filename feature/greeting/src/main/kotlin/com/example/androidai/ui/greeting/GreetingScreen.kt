package com.example.androidai.ui.greeting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.androidai.core.ui.R as CoreUiR
import com.example.androidai.feature.greeting.R
import com.example.androidai.ui.theme.AndroidAITheme
import java.util.Locale

@Composable
fun GreetingScreen(
    modifier: Modifier = Modifier,
    viewModel: GreetingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val promptText by viewModel.promptInput.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current

    GreetingContent(
        uiState = uiState,
        promptText = promptText,
        onPromptChange = viewModel::onPromptChanged,
        onSendClick = {
            keyboardController?.hide()
            viewModel.sendPrompt()
        },
        onCancelClick = viewModel::cancelStreaming,
        modifier = modifier,
    )
}

@Composable
fun GreetingContent(
    uiState: PromptUiState,
    promptText: String,
    onPromptChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isStreaming = uiState is PromptUiState.Loading ||
        (uiState as? PromptUiState.Success)?.isStreaming == true

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(dimensionResource(CoreUiR.dimen.spacing_medium))
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_medium)),
        ) {
            Text(
                text = stringResource(R.string.ask_gemini_title),
                style = MaterialTheme.typography.headlineMedium,
            )

            OutlinedTextField(
                value = promptText,
                onValueChange = onPromptChange,
                label = { Text(stringResource(R.string.prompt_label)) },
                placeholder = { Text(stringResource(R.string.prompt_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isStreaming,
                singleLine = false,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (promptText.isNotBlank() && !isStreaming) {
                            onSendClick()
                        }
                    },
                ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small), Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isStreaming) {
                    OutlinedButton(onClick = onCancelClick) {
                        Text(stringResource(R.string.cancel_button))
                    }
                }

                Button(
                    onClick = {
                        if (promptText.isNotBlank() && !isStreaming) {
                            onSendClick()
                        }
                    },
                    enabled = promptText.isNotBlank() && !isStreaming,
                ) {
                    Text(stringResource(R.string.send_button))
                }
            }

            Spacer(modifier = Modifier.height(dimensionResource(CoreUiR.dimen.spacing_small)))

            when (uiState) {
                is PromptUiState.Initial -> {
                    Text(
                        text = stringResource(R.string.initial_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                is PromptUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_12)),
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = stringResource(R.string.loading_message),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                is PromptUiState.Success -> {
                    ReplyCard(state = uiState)
                }

                is PromptUiState.Error -> {
                    ErrorCard(
                        errorMessage = uiState.errorMessage,
                        onRetry = onSendClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReplyCard(state: PromptUiState.Success) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(CoreUiR.dimen.spacing_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
                ) {
                    Text(
                        text = stringResource(R.string.gemini_reply_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (state.isStreaming) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(dimensionResource(CoreUiR.dimen.progress_indicator_small)),
                            strokeWidth = dimensionResource(CoreUiR.dimen.progress_stroke_thin),
                        )
                    }
                }
                SuggestionChip(
                    onClick = {},
                    label = {
                        Text(
                            text = stringResource(R.string.tokens_label, state.tokenCount),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                )
            }
            Text(
                text = state.responseText,
                style = MaterialTheme.typography.bodyLarge,
            )

            val ttftMillis = state.ttftMillis
            if (ttftMillis != null) {
                HorizontalDivider()
                val metricsText = if (state.totalSeconds != null) {
                    stringResource(
                        R.string.metrics_complete,
                        ttftMillis,
                        String.format(Locale.US, "%.2f", state.totalSeconds),
                    )
                } else {
                    stringResource(R.string.metrics_streaming, ttftMillis)
                }
                Text(
                    text = metricsText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ErrorCard(
    errorMessage: String,
    onRetry: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(CoreUiR.dimen.spacing_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
        ) {
            Text(
                text = stringResource(R.string.error_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Button(
                onClick = onRetry,
            ) {
                Text(text = stringResource(R.string.retry_button))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    AndroidAITheme {
        GreetingContent(
            uiState = PromptUiState.Success(
                responseText = "Kotlin is a modern, concise, and safe programming language.",
                tokenCount = 12,
                isStreaming = false,
                ttftMillis = 240L,
                totalSeconds = 1.42,
            ),
            promptText = "Tell me about Kotlin",
            onPromptChange = {},
            onSendClick = {},
            onCancelClick = {},
        )
    }
}
