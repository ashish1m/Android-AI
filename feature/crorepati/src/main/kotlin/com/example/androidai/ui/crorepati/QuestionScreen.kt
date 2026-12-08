package com.example.androidai.ui.crorepati

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.example.androidai.core.ui.R as CoreUiR
import com.example.androidai.feature.crorepati.R

@Composable
fun QuestionScreen(
    questionNumber: Int,
    totalQuestions: Int,
    currentPrize: String,
    question: QuizQuestion,
    selectedOptionIndex: Int?,
    eliminatedOptionIndices: Set<Int>,
    fiftyFiftyUsed: Boolean,
    askAiUsed: Boolean,
    aiHintMessage: String?,
    hasReportedCurrentQuestion: Boolean,
    onOptionSelected: (Int) -> Unit,
    onUseFiftyFifty: () -> Unit,
    onUseAskAi: () -> Unit,
    onContinue: () -> Unit,
    onReportWrongAnswer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val screenPadding = dimensionResource(R.dimen.crorepati_screen_padding)
    val cardPadding = dimensionResource(R.dimen.crorepati_card_padding)
    val cardRadius = dimensionResource(R.dimen.crorepati_card_radius)
    val touchTargetMin = dimensionResource(R.dimen.crorepati_touch_target_min)
    val buttonMinHeight = dimensionResource(R.dimen.crorepati_button_min_height)
    val colors = CrorepatiTheme.colors
    val isAnswerRevealed = selectedOptionIndex != null
    val isRightAnswer = selectedOptionIndex == question.correctIndex

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(screenPadding),
    ) {
        Text(
            text = stringResource(R.string.crorepati_question_header, questionNumber, currentPrize),
            style = MaterialTheme.typography.titleLarge,
            color = colors.prizeGoldText,
        )
        Spacer(Modifier.height(dimensionResource(CoreUiR.dimen.spacing_small)))
        SlimPrizeLadder(
            currentStepIndex = questionNumber - 1,
            totalSteps = totalQuestions.coerceAtLeast(1),
        )

        Spacer(Modifier.height(screenPadding))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_12)),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(cardRadius),
                color = colors.cardBackground,
                border = BorderStroke(
                    width = dimensionResource(CoreUiR.dimen.border_stroke_thin),
                    color = colors.cardBorder,
                ),
            ) {
                Text(
                    text = question.prompt,
                    modifier = Modifier.padding(cardPadding),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (aiHintMessage != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(cardRadius),
                    color = colors.cardBackground,
                    border = BorderStroke(
                        width = dimensionResource(CoreUiR.dimen.border_stroke_thin),
                        color = colors.goldAccent,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(cardPadding),
                        verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_extra_small)),
                    ) {
                        Text(
                            text = stringResource(R.string.crorepati_ai_hint_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.prizeGoldText,
                        )
                        Text(
                            text = aiHintMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            question.options.forEachIndexed { index, optionText ->
                val label = AiCrorepatiUiState.OPTION_LABELS.getOrElse(index) { (index + 1).toString() }
                val isEliminated = index in eliminatedOptionIndices
                val isCorrectOption = index == question.correctIndex
                val isSelectedOption = index == selectedOptionIndex

                OptionButton(
                    label = label,
                    text = optionText,
                    isEliminated = isEliminated,
                    isRevealed = isAnswerRevealed,
                    isCorrectOption = isCorrectOption,
                    isSelectedOption = isSelectedOption,
                    onClick = { onOptionSelected(index) },
                )
            }
        }

        if (isAnswerRevealed) {
            Spacer(Modifier.height(dimensionResource(CoreUiR.dimen.spacing_12)))
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = buttonMinHeight),
                shape = RoundedCornerShape(cardRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.goldAccent,
                    contentColor = colors.onGoldAccent,
                ),
            ) {
                Text(
                    text = if (isRightAnswer && questionNumber < totalQuestions) {
                        stringResource(R.string.crorepati_next_question)
                    } else {
                        stringResource(R.string.crorepati_see_result)
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }

        Spacer(Modifier.height(dimensionResource(CoreUiR.dimen.spacing_12)))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_12)),
        ) {
            LifelineButton(
                text = stringResource(R.string.crorepati_lifeline_fifty_fifty),
                used = fiftyFiftyUsed,
                enabled = !fiftyFiftyUsed && !isAnswerRevealed,
                onClick = onUseFiftyFifty,
                modifier = Modifier.weight(1f),
            )
            LifelineButton(
                text = stringResource(R.string.crorepati_lifeline_ask_ai),
                used = askAiUsed,
                enabled = !askAiUsed && !isAnswerRevealed,
                onClick = onUseAskAi,
                modifier = Modifier.weight(1f),
            )
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            TextButton(
                onClick = onReportWrongAnswer,
                enabled = !hasReportedCurrentQuestion,
                modifier = Modifier.heightIn(min = touchTargetMin),
            ) {
                Text(
                    text = if (hasReportedCurrentQuestion) {
                        stringResource(R.string.crorepati_reported_confirmation)
                    } else {
                        stringResource(R.string.crorepati_report_wrong_answer)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (hasReportedCurrentQuestion) {
                        colors.disabledContent
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun SlimPrizeLadder(
    currentStepIndex: Int,
    totalSteps: Int,
) {
    val colors = CrorepatiTheme.colors
    val stepHeight = dimensionResource(R.dimen.crorepati_ladder_step_height)
    val activeHeight = dimensionResource(R.dimen.crorepati_ladder_active_height)
    val gap = dimensionResource(R.dimen.crorepati_ladder_gap)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(totalSteps) { index ->
            val stepColor = when {
                index < currentStepIndex -> colors.correct
                index == currentStepIndex -> colors.goldAccent
                else -> colors.ladderUpcoming
            }
            val height = if (index == currentStepIndex) activeHeight else stepHeight
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(height)
                    .clip(CircleShape)
                    .background(stepColor),
            )
        }
    }
}

@Composable
private fun OptionButton(
    label: String,
    text: String,
    isEliminated: Boolean,
    isRevealed: Boolean,
    isCorrectOption: Boolean,
    isSelectedOption: Boolean,
    onClick: () -> Unit,
) {
    val colors = CrorepatiTheme.colors
    val cardRadius = dimensionResource(R.dimen.crorepati_card_radius)
    val cardPadding = dimensionResource(R.dimen.crorepati_card_padding)
    val buttonMinHeight = dimensionResource(R.dimen.crorepati_button_min_height)
    val badgeSize = dimensionResource(R.dimen.crorepati_option_badge_size)

    val containerColor: Color
    val contentColor: Color
    val borderColor: Color
    val badgeBg: Color
    val badgeText: Color

    when {
        isEliminated -> {
            containerColor = colors.disabledContainer
            contentColor = colors.disabledContent
            borderColor = colors.cardBorder.copy(alpha = 0.4f)
            badgeBg = colors.cardBorder.copy(alpha = 0.35f)
            badgeText = colors.disabledContent
        }
        isRevealed && isCorrectOption -> {
            containerColor = colors.correct
            contentColor = colors.onCorrect
            borderColor = colors.correct
            badgeBg = Color.White.copy(alpha = 0.22f)
            badgeText = colors.onCorrect
        }
        isRevealed && isSelectedOption -> {
            containerColor = colors.wrong
            contentColor = colors.onWrong
            borderColor = colors.wrong
            badgeBg = Color.White.copy(alpha = 0.22f)
            badgeText = colors.onWrong
        }
        else -> {
            containerColor = colors.cardBackground
            contentColor = MaterialTheme.colorScheme.onSurface
            borderColor = colors.cardBorder
            badgeBg = MaterialTheme.colorScheme.surfaceVariant
            badgeText = colors.prizeGoldText
        }
    }

    val visualAlpha = when {
        isEliminated -> 0.42f
        isRevealed && !isCorrectOption && !isSelectedOption -> 0.65f
        else -> 1f
    }

    Surface(
        onClick = onClick,
        enabled = !isEliminated && !isRevealed,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = buttonMinHeight)
            .alpha(visualAlpha),
        shape = RoundedCornerShape(cardRadius),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(
            width = dimensionResource(CoreUiR.dimen.border_stroke_thin),
            color = borderColor,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = cardPadding, vertical = dimensionResource(CoreUiR.dimen.spacing_12)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_12)),
        ) {
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = badgeText,
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = contentColor,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LifelineButton(
    text: String,
    used: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CrorepatiTheme.colors
    val cardRadius = dimensionResource(R.dimen.crorepati_card_radius)
    val touchTargetMin = dimensionResource(R.dimen.crorepati_touch_target_min)

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = touchTargetMin),
        shape = RoundedCornerShape(cardRadius),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (used) colors.disabledContainer else colors.cardBackground,
            contentColor = colors.prizeGoldText,
            disabledContainerColor = colors.disabledContainer,
            disabledContentColor = colors.disabledContent,
        ),
        border = BorderStroke(
            width = dimensionResource(CoreUiR.dimen.border_stroke_thin),
            color = if (used) colors.disabledContainer else colors.goldAccent,
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Preview(name = "Question - Dark", showBackground = true)
@Composable
private fun QuestionScreenDarkPreview() {
    AiCrorepatiTheme(darkTheme = true) {
        QuestionScreen(
            questionNumber = 7,
            totalQuestions = 10,
            currentPrize = "₹1,00,000",
            question = PreviewQuizData.questions("Cricket")[6],
            selectedOptionIndex = null,
            eliminatedOptionIndices = emptySet(),
            fiftyFiftyUsed = false,
            askAiUsed = false,
            aiHintMessage = null,
            hasReportedCurrentQuestion = false,
            onOptionSelected = {},
            onUseFiftyFifty = {},
            onUseAskAi = {},
            onContinue = {},
            onReportWrongAnswer = {},
        )
    }
}

@Preview(name = "Question - Light", showBackground = true)
@Composable
private fun QuestionScreenLightPreview() {
    AiCrorepatiTheme(darkTheme = false) {
        QuestionScreen(
            questionNumber = 7,
            totalQuestions = 10,
            currentPrize = "₹1,00,000",
            question = PreviewQuizData.questions("Space")[6],
            selectedOptionIndex = null,
            eliminatedOptionIndices = setOf(1, 3),
            fiftyFiftyUsed = true,
            askAiUsed = false,
            aiHintMessage = null,
            hasReportedCurrentQuestion = false,
            onOptionSelected = {},
            onUseFiftyFifty = {},
            onUseAskAi = {},
            onContinue = {},
            onReportWrongAnswer = {},
        )
    }
}

@Preview(name = "Question Wrong Revealed - Dark", showBackground = true)
@Composable
private fun QuestionScreenWrongDarkPreview() {
    AiCrorepatiTheme(darkTheme = true) {
        val sample = PreviewQuizData.questions("Cricket")[6]
        QuestionScreen(
            questionNumber = 7,
            totalQuestions = 10,
            currentPrize = "₹1,00,000",
            question = sample,
            selectedOptionIndex = 0,
            eliminatedOptionIndices = emptySet(),
            fiftyFiftyUsed = true,
            askAiUsed = true,
            aiHintMessage = sample.aiHint,
            hasReportedCurrentQuestion = false,
            onOptionSelected = {},
            onUseFiftyFifty = {},
            onUseAskAi = {},
            onContinue = {},
            onReportWrongAnswer = {},
        )
    }
}
