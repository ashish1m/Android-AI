package com.example.androidai.ui.crorepati

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.example.androidai.core.ui.R as CoreUiR
import com.example.androidai.feature.crorepati.R

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopicScreen(
    availableTopics: List<String>,
    selectedPresetTopic: String?,
    customTopic: String,
    isLoading: Boolean,
    canStart: Boolean,
    onTopicSelected: (String) -> Unit,
    onCustomTopicChanged: (String) -> Unit,
    onStartGame: () -> Unit,
    errorMessage: String? = null,
    modifier: Modifier = Modifier,
) {
    val screenPadding = dimensionResource(R.dimen.crorepati_screen_padding)
    val cardPadding = dimensionResource(R.dimen.crorepati_card_padding)
    val cardRadius = dimensionResource(R.dimen.crorepati_card_radius)
    val touchTargetMin = dimensionResource(R.dimen.crorepati_touch_target_min)
    val buttonMinHeight = dimensionResource(R.dimen.crorepati_button_min_height)
    val colors = CrorepatiTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(screenPadding),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(screenPadding),
        ) {
            Spacer(Modifier.height(dimensionResource(CoreUiR.dimen.spacing_small)))
            Text(
                text = stringResource(R.string.crorepati_title),
                style = MaterialTheme.typography.headlineLarge,
                color = colors.prizeGoldText,
            )
            Text(
                text = stringResource(R.string.crorepati_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (errorMessage != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(cardRadius),
                    color = colors.cardBackground,
                    border = BorderStroke(
                        width = dimensionResource(CoreUiR.dimen.border_stroke_thin),
                        color = colors.wrong,
                    ),
                ) {
                    Text(
                        text = errorMessage,
                        modifier = Modifier.padding(cardPadding),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.wrong,
                    )
                }
            }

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
                    verticalArrangement = Arrangement.spacedBy(screenPadding),
                ) {
                    Text(
                        text = stringResource(R.string.crorepati_topics_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
                        verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
                    ) {
                        availableTopics.forEach { topic ->
                            val isSelected = selectedPresetTopic == topic && customTopic.isBlank()
                            TopicFilterChip(
                                text = topic,
                                selected = isSelected,
                                enabled = !isLoading,
                                onClick = { onTopicSelected(topic) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = customTopic,
                        onValueChange = onCustomTopicChanged,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = touchTargetMin),
                        enabled = !isLoading,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge,
                        label = {
                            Text(
                                text = stringResource(R.string.crorepati_custom_topic_label),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.crorepati_custom_topic_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        shape = RoundedCornerShape(cardRadius),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = { if (canStart) onStartGame() },
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.goldAccent,
                            unfocusedBorderColor = colors.cardBorder,
                            focusedLabelColor = colors.prizeGoldText,
                            cursorColor = colors.goldAccent,
                        ),
                    )
                }
            }
        }

        Spacer(Modifier.height(screenPadding))

        Button(
            onClick = onStartGame,
            enabled = canStart,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = buttonMinHeight),
            shape = RoundedCornerShape(cardRadius),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.goldAccent,
                contentColor = colors.onGoldAccent,
                disabledContainerColor = if (isLoading) colors.goldAccent else colors.disabledContainer,
                disabledContentColor = if (isLoading) colors.onGoldAccent else colors.disabledContent,
            ),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(dimensionResource(CoreUiR.dimen.progress_indicator_button)),
                    strokeWidth = dimensionResource(CoreUiR.dimen.progress_stroke_thin),
                    color = colors.onGoldAccent,
                )
                Spacer(Modifier.width(dimensionResource(CoreUiR.dimen.spacing_12)))
                Text(
                    text = stringResource(R.string.crorepati_loading_button),
                    style = MaterialTheme.typography.titleMedium,
                )
            } else {
                Text(
                    text = if (errorMessage != null) {
                        stringResource(R.string.crorepati_retry_button)
                    } else {
                        stringResource(R.string.crorepati_start_button)
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun TopicFilterChip(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = CrorepatiTheme.colors
    val cardRadius = dimensionResource(R.dimen.crorepati_card_radius)
    val touchTargetMin = dimensionResource(R.dimen.crorepati_touch_target_min)

    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        modifier = Modifier.heightIn(min = touchTargetMin),
        shape = RoundedCornerShape(cardRadius),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = colors.goldAccent,
            selectedLabelColor = colors.onGoldAccent,
        ),
        border = BorderStroke(
            width = dimensionResource(CoreUiR.dimen.border_stroke_thin),
            color = if (selected) colors.goldAccent else colors.cardBorder,
        ),
    )
}

@Preview(name = "Topic - Dark", showBackground = true)
@Composable
private fun TopicScreenDarkPreview() {
    AiCrorepatiTheme(darkTheme = true) {
        TopicScreen(
            availableTopics = AiCrorepatiUiState.DEFAULT_TOPICS,
            selectedPresetTopic = "Cricket",
            customTopic = "",
            isLoading = false,
            canStart = true,
            onTopicSelected = {},
            onCustomTopicChanged = {},
            onStartGame = {},
        )
    }
}

@Preview(name = "Topic - Light", showBackground = true)
@Composable
private fun TopicScreenLightPreview() {
    AiCrorepatiTheme(darkTheme = false) {
        TopicScreen(
            availableTopics = AiCrorepatiUiState.DEFAULT_TOPICS,
            selectedPresetTopic = "Space",
            customTopic = "",
            isLoading = false,
            canStart = true,
            onTopicSelected = {},
            onCustomTopicChanged = {},
            onStartGame = {},
        )
    }
}

@Preview(name = "Topic Loading - Dark", showBackground = true)
@Composable
private fun TopicScreenLoadingDarkPreview() {
    AiCrorepatiTheme(darkTheme = true) {
        TopicScreen(
            availableTopics = AiCrorepatiUiState.DEFAULT_TOPICS,
            selectedPresetTopic = null,
            customTopic = "Indian Railways",
            isLoading = true,
            canStart = false,
            onTopicSelected = {},
            onCustomTopicChanged = {},
            onStartGame = {},
        )
    }
}
