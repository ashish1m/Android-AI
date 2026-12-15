package com.example.androidai.ui.summariser

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.androidai.core.ui.R as CoreUiR
import com.example.androidai.feature.summariser.R
import java.text.NumberFormat
import java.util.Locale

private val OnDeviceBgLight = Color(0xFFDDF3E6)
private val OnDeviceFgLight = Color(0xFF0A4728)
private val OnDeviceBgDark = Color(0xFF123524)
private val OnDeviceFgDark = Color(0xFF8CE9B8)

private val CloudBgLight = Color(0xFFE1E7FF)
private val CloudFgLight = Color(0xFF1A34A8)
private val CloudBgDark = Color(0xFF1A2552)
private val CloudFgDark = Color(0xFFBCC8FF)

@Composable
internal fun NanoStatusChip(
    nanoState: NanoReadinessState,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val statusText = when (nanoState) {
        NanoReadinessState.Checking -> stringResource(R.string.summariser_status_checking)
        is NanoReadinessState.Downloading ->
            stringResource(R.string.summariser_status_downloading, nanoState.percent)
        NanoReadinessState.Ready -> stringResource(R.string.summariser_status_ready)
        NanoReadinessState.Unavailable -> stringResource(R.string.summariser_status_unavailable)
    }

    val containerColor = when (nanoState) {
        NanoReadinessState.Ready ->
            if (isDark) OnDeviceBgDark else OnDeviceBgLight
        NanoReadinessState.Unavailable ->
            MaterialTheme.colorScheme.surfaceVariant
        NanoReadinessState.Checking,
        is NanoReadinessState.Downloading ->
            MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = when (nanoState) {
        NanoReadinessState.Ready ->
            if (isDark) OnDeviceFgDark else OnDeviceFgLight
        NanoReadinessState.Unavailable ->
            MaterialTheme.colorScheme.onSurfaceVariant
        NanoReadinessState.Checking,
        is NanoReadinessState.Downloading ->
            MaterialTheme.colorScheme.onSecondaryContainer
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(dimensionResource(CoreUiR.dimen.roast_card_corner_radius)),
        color = containerColor,
        border = BorderStroke(
            width = dimensionResource(CoreUiR.dimen.border_stroke_thin),
            color = contentColor.copy(alpha = 0.35f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = dimensionResource(CoreUiR.dimen.spacing_12),
                vertical = dimensionResource(CoreUiR.dimen.spacing_small),
            ),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_6)),
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = contentColor,
            )
            when (nanoState) {
                NanoReadinessState.Checking -> {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = contentColor,
                    )
                }

                is NanoReadinessState.Downloading -> {
                    LinearProgressIndicator(
                        progress = { (nanoState.percent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = contentColor,
                    )
                }

                NanoReadinessState.Ready,
                NanoReadinessState.Unavailable -> Unit
            }
        }
    }
}

@Composable
internal fun CloudFallbackSwitchRow(
    allowCloud: Boolean,
    enabled: Boolean,
    onAllowCloudChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = dimensionResource(CoreUiR.dimen.touch_target_min)),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.summariser_allow_cloud),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .weight(1f)
                .padding(end = dimensionResource(CoreUiR.dimen.spacing_12)),
        )
        Switch(
            checked = allowCloud,
            onCheckedChange = onAllowCloudChanged,
            enabled = enabled,
        )
    }
}

@Composable
internal fun SummariserInputSection(
    inputText: String,
    charCount: Int,
    estimatedTokens: Int,
    willUseCloudForLength: Boolean,
    isRunning: Boolean,
    onTextChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }
    val counterColor = if (willUseCloudForLength) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_6)),
    ) {
        OutlinedTextField(
            value = inputText,
            onValueChange = onTextChanged,
            modifier = Modifier
                .widthIn(max = 488.dp)
                .fillMaxWidth(),
            enabled = !isRunning,
            label = { Text(stringResource(R.string.summariser_input_label)) },
            placeholder = { Text(stringResource(R.string.summariser_input_placeholder)) },
            singleLine = false,
            minLines = 5,
            maxLines = 10,
            isError = willUseCloudForLength,
        )
        Row(
            modifier = Modifier
                .widthIn(max = 488.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    R.string.summariser_counter,
                    numberFormat.format(charCount),
                    numberFormat.format(estimatedTokens),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = counterColor,
            )
            if (willUseCloudForLength) {
                Text(
                    text = stringResource(R.string.summariser_will_use_cloud),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
internal fun SummaryAnswerCard(
    sourceLabel: String?,
    sourceKind: SummarySourceKind?,
    summaryText: String,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val sourceBgColor = when (sourceKind) {
        SummarySourceKind.ON_DEVICE ->
            if (isDark) OnDeviceBgDark else OnDeviceBgLight
        SummarySourceKind.CLOUD ->
            if (isDark) CloudBgDark else CloudBgLight
        null -> MaterialTheme.colorScheme.secondaryContainer
    }
    val sourceFgColor = when (sourceKind) {
        SummarySourceKind.ON_DEVICE ->
            if (isDark) OnDeviceFgDark else OnDeviceFgLight
        SummarySourceKind.CLOUD ->
            if (isDark) CloudFgDark else CloudFgLight
        null -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(dimensionResource(CoreUiR.dimen.roast_card_corner_radius)),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(CoreUiR.dimen.spacing_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
        ) {
            if (sourceLabel != null) {
                Surface(
                    shape = RoundedCornerShape(dimensionResource(CoreUiR.dimen.bar_corner_radius)),
                    color = sourceBgColor,
                ) {
                    Text(
                        text = sourceLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = sourceFgColor,
                        modifier = Modifier.padding(
                            horizontal = dimensionResource(CoreUiR.dimen.spacing_12),
                            vertical = dimensionResource(CoreUiR.dimen.spacing_6),
                        ),
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            if (summaryText.isNotEmpty()) {
                SelectionContainer {
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SummariserMessageBanner(
    title: String,
    message: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (isError) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(CoreUiR.dimen.spacing_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_extra_small)),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = contentColor,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
            )
        }
    }
}
