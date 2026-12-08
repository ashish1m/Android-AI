package com.example.androidai.ui.crorepati

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.androidai.core.ui.R as CoreUiR
import com.example.androidai.feature.crorepati.R

@Composable
fun ResultScreen(
    wonPrize: String,
    topic: String,
    missedQuestion: QuizQuestion?,
    onShare: () -> Unit,
    onPlayAgain: () -> Unit,
    modifier: Modifier = Modifier,
    captureModifier: Modifier = Modifier,
) {
    val screenPadding = dimensionResource(R.dimen.crorepati_screen_padding)
    val cardPadding = dimensionResource(R.dimen.crorepati_card_padding)
    val cardRadius = dimensionResource(R.dimen.crorepati_card_radius)
    val buttonMinHeight = dimensionResource(R.dimen.crorepati_button_min_height)
    val colors = CrorepatiTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(screenPadding),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .then(captureModifier)
                .background(MaterialTheme.colorScheme.background),
            verticalArrangement = Arrangement.spacedBy(screenPadding),
        ) {
            Spacer(Modifier.height(dimensionResource(CoreUiR.dimen.spacing_small)))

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
                    verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
                ) {
                    Text(
                        text = stringResource(R.string.crorepati_you_won, wonPrize),
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.prizeGoldText,
                    )
                    Text(
                        text = stringResource(R.string.crorepati_topic_badge, topic),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (missedQuestion != null) {
                val rightLabel = AiCrorepatiUiState.OPTION_LABELS.getOrElse(missedQuestion.correctIndex) {
                    (missedQuestion.correctIndex + 1).toString()
                }
                val rightText = missedQuestion.options.getOrElse(missedQuestion.correctIndex) { "" }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(cardRadius),
                    color = colors.cardBackground,
                    border = BorderStroke(
                        width = dimensionResource(CoreUiR.dimen.border_stroke_thin),
                        color = colors.cardBorder,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(cardPadding),
                        verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_12)),
                    ) {
                        Text(
                            text = stringResource(R.string.crorepati_result_missed_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.wrong,
                        )
                        Text(
                            text = missedQuestion.prompt,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.crorepati_result_right_answer, rightLabel, rightText),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.correct,
                        )
                        Text(
                            text = missedQuestion.explanation,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(cardRadius),
                    color = colors.cardBackground,
                    border = BorderStroke(
                        width = dimensionResource(CoreUiR.dimen.border_stroke_thin),
                        color = colors.correct,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.crorepati_result_grand_win),
                        modifier = Modifier.padding(cardPadding),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        Spacer(Modifier.height(screenPadding))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_12)),
        ) {
            OutlinedButton(
                onClick = onShare,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = buttonMinHeight),
                shape = RoundedCornerShape(cardRadius),
                border = BorderStroke(
                    width = dimensionResource(CoreUiR.dimen.border_stroke_thin),
                    color = colors.cardBorder,
                ),
            ) {
                Text(
                    text = stringResource(R.string.crorepati_share_button),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            Button(
                onClick = onPlayAgain,
                modifier = Modifier
                    .weight(1.2f)
                    .heightIn(min = buttonMinHeight),
                shape = RoundedCornerShape(cardRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.goldAccent,
                    contentColor = colors.onGoldAccent,
                ),
            ) {
                Text(
                    text = stringResource(R.string.crorepati_play_again_button),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Preview(name = "Result Lost - Dark", showBackground = true)
@Composable
private fun ResultScreenLostDarkPreview() {
    AiCrorepatiTheme(darkTheme = true) {
        ResultScreen(
            wonPrize = "₹12,50,000",
            topic = "Cricket",
            missedQuestion = PreviewQuizData.questions("Cricket").last(),
            onShare = {},
            onPlayAgain = {},
        )
    }
}

@Preview(name = "Result Lost - Light", showBackground = true)
@Composable
private fun ResultScreenLostLightPreview() {
    AiCrorepatiTheme(darkTheme = false) {
        ResultScreen(
            wonPrize = "₹12,50,000",
            topic = "Indian history",
            missedQuestion = PreviewQuizData.questions("Indian history").last(),
            onShare = {},
            onPlayAgain = {},
        )
    }
}

@Preview(name = "Result Won - Dark", showBackground = true)
@Composable
private fun ResultScreenWonDarkPreview() {
    AiCrorepatiTheme(darkTheme = true) {
        ResultScreen(
            wonPrize = "₹1,00,00,000",
            topic = "Space",
            missedQuestion = null,
            onShare = {},
            onPlayAgain = {},
        )
    }
}
