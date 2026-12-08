package com.example.androidai.ui.interview

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.androidai.core.ui.R as CoreUiR
import com.example.androidai.feature.interview.R
import com.example.androidai.domain.model.ScorecardFeedback
import com.example.androidai.domain.model.Usage
import com.example.androidai.ui.theme.AndroidAITheme
import java.util.Locale

@Composable
fun ScorecardScreen(
    fullMemoryFeedback: ScorecardFeedback?,
    lastThreeTurnsFeedback: ScorecardFeedback?,
    totalUsage: Usage,
    onShare: () -> Unit,
    onNewInterview: () -> Unit,
    captureModifier: Modifier = Modifier,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(dimensionResource(CoreUiR.dimen.spacing_medium)),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .then(captureModifier),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_12)),
        ) {
            Spacer(Modifier.height(dimensionResource(CoreUiR.dimen.spacing_extra_small)))
            Text(
                text = stringResource(R.string.interview_scorecard_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(
                    R.string.interview_session_usage_summary,
                    totalUsage.input,
                    totalUsage.output,
                    String.format(Locale.US, "%.6f", totalUsage.usd),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.interview_memory_comparison_title),
                style = MaterialTheme.typography.titleMedium,
            )
            ScorecardFeedbackCard(
                title = stringResource(R.string.interview_full_memory_title),
                feedback = fullMemoryFeedback,
            )
            ScorecardFeedbackCard(
                title = stringResource(R.string.interview_last_three_turns_title),
                feedback = lastThreeTurnsFeedback,
            )
            Text(
                text = stringResource(R.string.interview_scorecard_footer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = dimensionResource(CoreUiR.dimen.spacing_small)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = dimensionResource(CoreUiR.dimen.spacing_12)),
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_12)),
        ) {
            OutlinedButton(
                onClick = onShare,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = dimensionResource(CoreUiR.dimen.roast_button_min_height)),
                shape = RoundedCornerShape(dimensionResource(CoreUiR.dimen.roast_card_corner_radius)),
                border = BorderStroke(
                    dimensionResource(CoreUiR.dimen.border_stroke_thin),
                    MaterialTheme.colorScheme.outline,
                ),
            ) {
                Text(
                    text = stringResource(R.string.interview_share_button),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Button(
                onClick = onNewInterview,
                modifier = Modifier
                    .weight(1.4f)
                    .heightIn(min = dimensionResource(CoreUiR.dimen.roast_button_min_height)),
                shape = RoundedCornerShape(dimensionResource(CoreUiR.dimen.roast_card_corner_radius)),
            ) {
                Text(
                    text = stringResource(R.string.interview_new_button),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun ScorecardFeedbackCard(
    title: String,
    feedback: ScorecardFeedback?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(dimensionResource(CoreUiR.dimen.roast_card_corner_radius)),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            dimensionResource(CoreUiR.dimen.border_stroke_thin),
            MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(CoreUiR.dimen.spacing_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_6)),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            if (feedback == null) {
                Text(
                    text = stringResource(R.string.interview_scorecard_unavailable),
                    style = MaterialTheme.typography.bodyLarge,
                )
            } else {
                Text(
                    text = stringResource(R.string.interview_input_tokens_label, feedback.inputTokens),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val plainReply = feedback.plainReply
                if (plainReply != null) {
                    Text(plainReply, style = MaterialTheme.typography.bodyLarge)
                } else {
                    Text(
                        text = stringResource(R.string.interview_score_line, feedback.score.orEmpty()),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    FeedbackLine(
                        title = stringResource(R.string.interview_strongest_label),
                        body = feedback.strongest.orEmpty(),
                    )
                    FeedbackLine(
                        title = stringResource(R.string.interview_weakest_label),
                        body = feedback.weakest.orEmpty(),
                        titleColor = MaterialTheme.colorScheme.tertiary,
                    )
                    FeedbackLine(
                        title = stringResource(R.string.interview_study_next_label),
                        body = feedback.studyNext.orEmpty(),
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedbackLine(
    title: String,
    body: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Text(
        text = stringResource(R.string.interview_feedback_line, title, body),
        style = MaterialTheme.typography.bodyLarge,
        color = titleColor,
    )
}

@Preview(name = "Scorecard - Light", showBackground = true)
@Composable
private fun ScorecardScreenLightPreview() {
    AndroidAITheme(darkTheme = false, useNotebookPalette = true) {
        ScorecardScreen(
            fullMemoryFeedback = InterviewPreviewData.fullMemoryScorecard,
            lastThreeTurnsFeedback = InterviewPreviewData.lastThreeTurnsScorecard,
            totalUsage = Usage(input = 1_240, output = 420),
            onShare = {},
            onNewInterview = {},
        )
    }
}

@Preview(name = "Scorecard - Dark", showBackground = true)
@Composable
private fun ScorecardScreenDarkPreview() {
    AndroidAITheme(darkTheme = true, useNotebookPalette = true) {
        ScorecardScreen(
            fullMemoryFeedback = InterviewPreviewData.fullMemoryScorecard,
            lastThreeTurnsFeedback = InterviewPreviewData.lastThreeTurnsScorecard,
            totalUsage = Usage(input = 1_240, output = 420),
            onShare = {},
            onNewInterview = {},
        )
    }
}
