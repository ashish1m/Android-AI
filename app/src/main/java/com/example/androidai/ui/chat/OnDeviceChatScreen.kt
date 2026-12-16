package com.example.androidai.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.androidai.data.model.ReplyStats
import com.example.androidai.ui.theme.AndroidAITheme
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun OnDeviceChatScreen(
    modifier: Modifier = Modifier,
    viewModel: OnDeviceChatViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    OnDeviceChatContent(
        uiState = uiState,
        onLoadClick = viewModel::loadModel,
        onSendClick = viewModel::sendMessage,
        onStopClick = viewModel::stopStreaming,
        onNewChatClick = viewModel::newChat,
        onInputTextChange = viewModel::onInputTextChange,
        onDismissError = viewModel::dismissError,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnDeviceChatContent(
    uiState: OnDeviceChatUiState,
    onLoadClick: () -> Unit,
    onSendClick: () -> Unit,
    onStopClick: () -> Unit,
    onNewChatClick: () -> Unit,
    onInputTextChange: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.messages.size, uiState.messages.lastOrNull()?.text) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "On-device chat",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    TextButton(onClick = onNewChatClick) {
                        Text(text = "New chat")
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModelTopCard(
                uiState = uiState,
                onLoadClick = onLoadClick,
                modifier = Modifier.fillMaxWidth()
            )

            if (uiState.errorMessage != null) {
                ErrorMessageCard(
                    errorMessage = uiState.errorMessage,
                    onDismiss = onDismissError,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = uiState.messages,
                    key = { it.id }
                ) { message ->
                    ChatMessageItem(
                        message = message,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            ChatInputRow(
                inputText = uiState.inputText,
                isStreaming = uiState.isStreaming,
                isModelLoaded = uiState.modelLoadState == ModelLoadState.LOADED,
                onInputTextChange = onInputTextChange,
                onSendClick = onSendClick,
                onStopClick = onStopClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun ModelTopCard(
    uiState: OnDeviceChatUiState,
    onLoadClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboardManager = LocalClipboardManager.current

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                uiState.isModelFileMissing -> {
                    Text(
                        text = "Model file missing",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "The file gemma.litertlm was not found in external files directory. Run this command to push it:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SelectionContainer {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = uiState.adbPushCommand,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(uiState.adbPushCommand))
                            }
                        ) {
                            Text("Copy command")
                        }
                    }
                }

                uiState.modelLoadState == ModelLoadState.LOADING -> {
                    Text(
                        text = "Loading... (up to 10 s)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }

                uiState.modelLoadState == ModelLoadState.LOADED -> {
                    val formattedTime = String.format(Locale.US, "%,d", uiState.loadTimeMs)
                    val statusText = "Gemma · ${uiState.backend} · loaded in $formattedTime ms"
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                else -> { // NOT_LOADED or FAILED
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Model not loaded",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Button(onClick = onLoadClick) {
                            Text(text = if (uiState.modelLoadState == ModelLoadState.FAILED) "Retry" else "Load")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorMessageCard(
    errorMessage: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Dismiss",
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
private fun ChatMessageItem(
    message: ChatMessage,
    modifier: Modifier = Modifier,
) {
    val isUser = message.sender == Sender.USER

    Box(
        modifier = modifier,
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            Surface(
                shape = if (isUser) {
                    RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
                } else {
                    RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)
                },
                color = if (isUser) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                contentColor = if (isUser) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (message.text.isNotEmpty()) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    } else if (message.isStreaming) {
                        Text(
                            text = "Thinking...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            if (!isUser) {
                if (message.isStreaming) {
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .width(100.dp)
                            .height(2.dp)
                    )
                } else if (message.stats != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val statsText = formatReplyStats(message.stats)
                    Text(
                        text = statsText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
    }
}

private fun formatReplyStats(stats: ReplyStats): String {
    val firstTokenMs = stats.firstTokenMs
    val tokensPerSec = stats.tokensPerSecond.roundToInt()
    return "First token $firstTokenMs ms · ≈ $tokensPerSec tokens/s"
}

@Composable
private fun ChatInputRow(
    inputText: String,
    isStreaming: Boolean,
    isModelLoaded: Boolean,
    onInputTextChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = inputText,
            onValueChange = onInputTextChange,
            placeholder = { Text("Ask Gemma...") },
            enabled = !isStreaming && isModelLoaded,
            singleLine = false,
            maxLines = 4,
            modifier = Modifier.weight(1f)
        )

        if (isStreaming) {
            FilledTonalButton(
                onClick = onStopClick,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Stop")
            }
        } else {
            Button(
                onClick = onSendClick,
                enabled = inputText.isNotBlank() && isModelLoaded,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Send")
            }
        }
    }
}

@Preview(name = "Model Not Loaded", showBackground = true)
@Composable
private fun OnDeviceChatNotLoadedPreview() {
    AndroidAITheme {
        OnDeviceChatContent(
            uiState = OnDeviceChatUiState(
                modelLoadState = ModelLoadState.NOT_LOADED
            ),
            onLoadClick = {},
            onSendClick = {},
            onStopClick = {},
            onNewChatClick = {},
            onInputTextChange = {},
            onDismissError = {}
        )
    }
}

@Preview(name = "Model Loaded & Chat", showBackground = true)
@Composable
private fun OnDeviceChatLoadedPreview() {
    AndroidAITheme {
        OnDeviceChatContent(
            uiState = OnDeviceChatUiState(
                modelLoadState = ModelLoadState.LOADED,
                loadTimeMs = 3420L,
                backend = "GPU",
                messages = listOf(
                    ChatMessage(
                        sender = Sender.USER,
                        text = "How do I optimize Jetpack Compose layouts?"
                    ),
                    ChatMessage(
                        sender = Sender.MODEL,
                        text = "To optimize Jetpack Compose layouts:\n1. Use key in LazyColumn items.\n2. Defer state reads to layout/draw phases.\n3. Mark data classes @Immutable or @Stable.\n4. Avoid allocating objects inside @Composable scope.",
                        stats = ReplyStats(firstTokenMs = 640L, tokensPerSecond = 24.0)
                    )
                ),
                inputText = "Tell me more about state hoisting"
            ),
            onLoadClick = {},
            onSendClick = {},
            onStopClick = {},
            onNewChatClick = {},
            onInputTextChange = {},
            onDismissError = {}
        )
    }
}

@Preview(name = "Missing File", showBackground = true)
@Composable
private fun OnDeviceChatMissingFilePreview() {
    AndroidAITheme {
        OnDeviceChatContent(
            uiState = OnDeviceChatUiState(
                isModelFileMissing = true,
                adbPushCommand = "adb push gemma.litertlm /sdcard/Android/data/com.example.androidai/files/gemma.litertlm"
            ),
            onLoadClick = {},
            onSendClick = {},
            onStopClick = {},
            onNewChatClick = {},
            onInputTextChange = {},
            onDismissError = {}
        )
    }
}
