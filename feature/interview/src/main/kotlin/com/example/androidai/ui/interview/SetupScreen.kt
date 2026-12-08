package com.example.androidai.ui.interview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.androidai.core.ui.R as CoreUiR
import com.example.androidai.feature.interview.R
import com.example.androidai.ui.theme.AndroidAITheme

@Composable
fun SetupScreen(
    selectedTopic: String,
    selectedLevel: String,
    onTopicSelected: (String) -> Unit,
    onLevelSelected: (String) -> Unit,
    onStartInterview: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(dimensionResource(CoreUiR.dimen.spacing_medium)),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_12)),
        ) {
            Spacer(Modifier.height(dimensionResource(CoreUiR.dimen.spacing_large)))
            Text(
                text = stringResource(R.string.interview_setup_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.interview_setup_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(dimensionResource(CoreUiR.dimen.spacing_small)))
            Text(
                text = stringResource(R.string.interview_topic_label),
                style = MaterialTheme.typography.titleMedium,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_12)),
                verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
            ) {
                InterviewOptions.topics.forEach { topic ->
                    SelectionChip(
                        text = topic,
                        selected = selectedTopic == topic,
                        onClick = { onTopicSelected(topic) },
                    )
                }
            }

            Spacer(Modifier.height(dimensionResource(CoreUiR.dimen.spacing_extra_small)))
            Text(
                text = stringResource(R.string.interview_level_label),
                style = MaterialTheme.typography.titleMedium,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_12)),
                verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
            ) {
                InterviewOptions.levels.forEach { level ->
                    SelectionChip(
                        text = level,
                        selected = selectedLevel == level,
                        onClick = { onLevelSelected(level) },
                    )
                }
            }
        }

        Button(
            onClick = onStartInterview,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = dimensionResource(CoreUiR.dimen.roast_button_min_height)),
            shape = RoundedCornerShape(dimensionResource(CoreUiR.dimen.roast_card_corner_radius)),
        ) {
            Text(
                text = stringResource(R.string.interview_start_button),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun SelectionChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text, style = MaterialTheme.typography.bodyLarge) },
        modifier = Modifier.heightIn(min = dimensionResource(CoreUiR.dimen.touch_target_min)),
        shape = RoundedCornerShape(dimensionResource(CoreUiR.dimen.roast_card_corner_radius)),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            selectedLabelColor = MaterialTheme.colorScheme.primary,
        ),
        border = BorderStroke(
            width = dimensionResource(CoreUiR.dimen.border_stroke_thin),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
    )
}

@Preview(name = "Setup - Light", showBackground = true)
@Composable
private fun SetupScreenLightPreview() {
    AndroidAITheme(darkTheme = false, useNotebookPalette = true) {
        SetupScreen("Compose", "Mid", {}, {}, {})
    }
}

@Preview(name = "Setup - Dark", showBackground = true)
@Composable
private fun SetupScreenDarkPreview() {
    AndroidAITheme(darkTheme = true, useNotebookPalette = true) {
        SetupScreen("Compose", "Mid", {}, {}, {})
    }
}
