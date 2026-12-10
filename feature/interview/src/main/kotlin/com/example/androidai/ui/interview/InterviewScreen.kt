package com.example.androidai.ui.interview

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.example.androidai.core.ui.R as CoreUiR
import com.example.androidai.feature.interview.R
import com.example.androidai.domain.model.Usage
import com.example.androidai.ui.theme.AndroidAITheme
import java.util.Locale

@Composable
fun InterviewScreen(
    questionNumber: Int,
    messages: List<InterviewMessage>,
    isWaiting: Boolean,
    answer: String,
    errorMessage: String?,
    totalUsage: Usage,
    requestInputTokens: List<Int>,
    onAnswerChanged: (String) -> Unit,
    onSend: () -> Unit,
    onRetry: () -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, isWaiting) {
        val finalIndex = messages.size + if (isWaiting) 1 else 0
        if (finalIndex > 0) listState.animateScrollToItem(finalIndex - 1)
    }
    val maxInputTokens = requestInputTokens.maxOrNull()?.coerceAtLeast(1) ?: 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = dimensionResource(CoreUiR.dimen.spacing_medium)),
    ) {
        Text(
            text = if (questionNumber == 0) {
                stringResource(R.string.interview_starting_title)
            } else {
                stringResource(
                    R.string.interview_question_progress,
                    questionNumber,
                    InterviewOptions.questionCount,
                )
            },
            modifier = Modifier.heightIn(min = dimensionResource(CoreUiR.dimen.touch_target_min)),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = dimensionResource(CoreUiR.dimen.spacing_small)),
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_6)),
        ) {
            repeat(InterviewOptions.questionCount) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(dimensionResource(CoreUiR.dimen.progress_bar_height))
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (index < questionNumber) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                        ),
                )
            }
        }
        Text(
            text = stringResource(
                R.string.interview_usage_summary,
                totalUsage.input,
                totalUsage.output,
                String.format(Locale.US, "%.6f", totalUsage.usd),
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = dimensionResource(CoreUiR.dimen.spacing_small),
                    bottom = dimensionResource(CoreUiR.dimen.spacing_12),
                ),
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_6)),
        ) {
            requestInputTokens.forEach { tokens ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(dimensionResource(CoreUiR.dimen.progress_bar_height))
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(tokens.toFloat() / maxInputTokens)
                            .height(dimensionResource(CoreUiR.dimen.progress_bar_height))
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.secondary),
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_12)),
        ) {
            items(messages, key = { it.id }) { message ->
                MessageBubble(message)
            }
            if (isWaiting) {
                item(key = "waiting") {
                    WaitingIndicator()
                }
            }
        }

        if (errorMessage != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = dimensionResource(CoreUiR.dimen.spacing_small)),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(dimensionResource(CoreUiR.dimen.spacing_medium)),
                    verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = dimensionResource(CoreUiR.dimen.spacing_12),
                    bottom = dimensionResource(CoreUiR.dimen.spacing_12),
                ),
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_12)),
            verticalAlignment = Alignment.Bottom,
        ) {
            OutlinedTextField(
                value = answer,
                onValueChange = onAnswerChanged,
                enabled = !isWaiting && errorMessage == null,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(
                        min = dimensionResource(CoreUiR.dimen.answer_input_min_height),
                        max = dimensionResource(CoreUiR.dimen.answer_input_max_height),
                    ),
                placeholder = {
                    Text(
                        text = stringResource(R.string.interview_answer_placeholder),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                shape = RoundedCornerShape(dimensionResource(CoreUiR.dimen.roast_card_corner_radius)),
            )
            Button(
                onClick = if (errorMessage == null) onSend else onRetry,
                enabled = !isWaiting && (errorMessage != null || answer.isNotBlank()),
                modifier = Modifier.heightIn(min = dimensionResource(CoreUiR.dimen.touch_target_min)),
                shape = RoundedCornerShape(dimensionResource(CoreUiR.dimen.roast_card_corner_radius)),
            ) {
                Text(
                    text = if (errorMessage == null) {
                        stringResource(R.string.interview_send_button)
                    } else {
                        stringResource(R.string.interview_retry_button)
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(message: InterviewMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromInterviewer) Arrangement.Start else Arrangement.End,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.88f),
            shape = RoundedCornerShape(dimensionResource(CoreUiR.dimen.roast_card_corner_radius)),
            color = if (message.fromInterviewer) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary,
            border = if (message.fromInterviewer) {
                BorderStroke(
                    dimensionResource(CoreUiR.dimen.border_stroke_thin),
                    MaterialTheme.colorScheme.outline,
                )
            } else {
                null
            },
        ) {
            Text(
                text = message.text,
                modifier = Modifier.padding(dimensionResource(CoreUiR.dimen.spacing_14)),
                style = MaterialTheme.typography.bodyLarge,
                color = if (message.fromInterviewer) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun WaitingIndicator() {
    val transition = rememberInfiniteTransition(label = "waiting-dots")
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(dimensionResource(CoreUiR.dimen.roast_card_corner_radius)))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(
                horizontal = dimensionResource(CoreUiR.dimen.spacing_14),
                vertical = dimensionResource(CoreUiR.dimen.spacing_12),
            ),
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_5)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 650,
                        delayMillis = index * 140,
                        easing = FastOutSlowInEasing,
                    ),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "waiting-dot-$index",
            )
            Box(
                modifier = Modifier
                    .size(dimensionResource(CoreUiR.dimen.waiting_dot_size))
                    .alpha(alpha)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant),
            )
        }
    }
}

@Preview(name = "Interview - Light", showBackground = true)
@Composable
private fun InterviewScreenLightPreview() {
    AndroidAITheme(darkTheme = false, useNotebookPalette = true) {
        InterviewScreen(
            questionNumber = 3,
            messages = InterviewPreviewData.messages,
            isWaiting = true,
            answer = "",
            errorMessage = null,
            totalUsage = Usage(input = 1_240, output = 420),
            requestInputTokens = InterviewPreviewData.requestInputTokens,
            onAnswerChanged = {},
            onSend = {},
            onRetry = {},
        )
    }
}

@Preview(name = "Interview - Dark", showBackground = true)
@Composable
private fun InterviewScreenDarkPreview() {
    AndroidAITheme(darkTheme = true, useNotebookPalette = true) {
        InterviewScreen(
            questionNumber = 3,
            messages = InterviewPreviewData.messages,
            isWaiting = false,
            answer = "I would use the Layout Inspector.",
            errorMessage = null,
            totalUsage = Usage(input = 1_240, output = 420),
            requestInputTokens = InterviewPreviewData.requestInputTokens,
            onAnswerChanged = {},
            onSend = {},
            onRetry = {},
        )
    }
}
