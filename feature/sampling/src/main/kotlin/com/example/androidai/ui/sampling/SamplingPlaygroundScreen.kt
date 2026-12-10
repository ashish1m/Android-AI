package com.example.androidai.ui.sampling

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.androidai.core.ui.R as CoreUiR
import com.example.androidai.feature.sampling.R
import com.example.androidai.domain.model.WordProbability
import com.example.androidai.ui.theme.AndroidAITheme
import kotlin.math.roundToInt

@Composable
fun SamplingPlaygroundScreen(
    modifier: Modifier = Modifier,
    viewModel: SamplingPlaygroundViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SamplingPlaygroundContent(
        uiState = uiState,
        onTemperatureChanged = viewModel::onTemperatureChanged,
        onTopKChanged = viewModel::onTopKChanged,
        onTopPChanged = viewModel::onTopPChanged,
        onPickTwentyWordsClick = viewModel::pickTwentyWords,
        modifier = modifier,
    )
}

@Composable
fun SamplingPlaygroundContent(
    uiState: SamplingPlaygroundUiState,
    onTemperatureChanged: (Float) -> Unit,
    onTopKChanged: (Int) -> Unit,
    onTopPChanged: (Float) -> Unit,
    onPickTwentyWordsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                text = stringResource(R.string.sampling_playground_title),
                style = MaterialTheme.typography.headlineMedium,
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Text(
                    text = uiState.sentenceTemplate,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(dimensionResource(CoreUiR.dimen.spacing_medium)),
                )
            }

            SamplingSlidersCard(
                temperature = uiState.temperature,
                topK = uiState.topK,
                topP = uiState.topP,
                onTemperatureChanged = onTemperatureChanged,
                onTopKChanged = onTopKChanged,
                onTopPChanged = onTopPChanged,
            )

            ProbabilityBarsCard(words = uiState.words)

            if (uiState.errorMessage != null) {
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
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Button(
                            onClick = onPickTwentyWordsClick,
                        ) {
                            Text(text = stringResource(R.string.retry_button))
                        }
                    }
                }
            }

            Button(
                onClick = onPickTwentyWordsClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.pick_20_words_button))
            }

            if (uiState.pickCounts.isNotEmpty()) {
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
                        Text(
                            text = stringResource(R.string.pick_results_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(
                                dimensionResource(CoreUiR.dimen.spacing_small),
                            ),
                            verticalArrangement = Arrangement.spacedBy(
                                dimensionResource(CoreUiR.dimen.spacing_extra_small),
                            ),
                        ) {
                            uiState.pickCounts.forEach { [word, count] ->
                                SuggestionChip(
                                    onClick = {},
                                    label = {
                                        Text(
                                            text = stringResource(
                                                R.string.pick_count_item,
                                                word,
                                                count,
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SamplingSlidersCard(
    temperature: Float,
    topK: Int,
    topP: Float,
    onTemperatureChanged: (Float) -> Unit,
    onTopKChanged: (Int) -> Unit,
    onTopPChanged: (Float) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(dimensionResource(CoreUiR.dimen.spacing_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
        ) {
            LabeledSlider(
                label = stringResource(R.string.sampling_temperature_label),
                valueText = stringResource(R.string.sampling_decimal_value, temperature),
                value = temperature,
                valueRange = SamplingPlaygroundUiState.MIN_TEMPERATURE..SamplingPlaygroundUiState.MAX_TEMPERATURE,
                onValueChange = onTemperatureChanged,
            )

            LabeledSlider(
                label = stringResource(R.string.sampling_top_k_label),
                valueText = stringResource(R.string.sampling_int_value, topK),
                value = topK.toFloat(),
                valueRange = SamplingPlaygroundUiState.MIN_TOP_K.toFloat()..SamplingPlaygroundUiState.MAX_TOP_K.toFloat(),
                steps = SamplingPlaygroundUiState.MAX_TOP_K - SamplingPlaygroundUiState.MIN_TOP_K - 1,
                onValueChange = { onTopKChanged(it.roundToInt()) },
            )

            LabeledSlider(
                label = stringResource(R.string.sampling_top_p_label),
                valueText = stringResource(R.string.sampling_decimal_value, topP),
                value = topP,
                valueRange = SamplingPlaygroundUiState.MIN_TOP_P..SamplingPlaygroundUiState.MAX_TOP_P,
                onValueChange = onTopPChanged,
            )
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    steps: Int = 0,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
        )
    }
}

@Composable
private fun ProbabilityBarsCard(words: List<WordProbability>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(dimensionResource(CoreUiR.dimen.spacing_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
        ) {
            Text(
                text = stringResource(R.string.sampling_probabilities_title),
                style = MaterialTheme.typography.titleMedium,
            )
            words.forEach { item ->
                ProbabilityBarRow(item = item)
            }
        }
    }
}

@Composable
private fun ProbabilityBarRow(item: WordProbability) {
    val contentAlpha = if (item.isIncluded) 1f else 0.38f
    val labelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
    val barColor = if (item.isIncluded) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val barFraction = item.probability.toFloat().coerceIn(0f, 1f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
    ) {
        Text(
            text = item.word,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (item.isIncluded) FontWeight.Medium else FontWeight.Normal,
            color = labelColor,
            modifier = Modifier.width(dimensionResource(CoreUiR.dimen.word_label_width)),
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(dimensionResource(CoreUiR.dimen.probability_bar_height))
                .clip(RoundedCornerShape(dimensionResource(CoreUiR.dimen.bar_corner_radius)))
                .background(trackColor),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(barFraction)
                    .clip(RoundedCornerShape(dimensionResource(CoreUiR.dimen.bar_corner_radius)))
                    .background(barColor),
            )
        }

        Text(
            text = stringResource(R.string.sampling_percentage_value, item.probability * 100.0),
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            textAlign = TextAlign.End,
            modifier = Modifier.width(dimensionResource(CoreUiR.dimen.percentage_label_width)),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SamplingPlaygroundPreview() {
    AndroidAITheme {
        SamplingPlaygroundContent(
            uiState = SamplingPlaygroundUiState(
                temperature = 1.0f,
                topK = 3,
                topP = 0.9f,
                words = listOf(
                    WordProbability("flexible", 0.49, isIncluded = true),
                    WordProbability("open", 0.33, isIncluded = true),
                    WordProbability("fun", 0.18, isIncluded = true),
                    WordProbability("everywhere", 0.086, isIncluded = false),
                    WordProbability("chaotic", 0.039, isIncluded = false),
                    WordProbability("purple", 0.008, isIncluded = false),
                ),
                pickCounts = mapOf("flexible" to 10, "open" to 6, "fun" to 4),
            ),
            onTemperatureChanged = {},
            onTopKChanged = {},
            onTopPChanged = {},
            onPickTwentyWordsClick = {},
        )
    }
}
