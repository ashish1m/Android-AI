package com.example.androidai.ui.roast

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.androidai.core.ui.R as CoreUiR
import com.example.androidai.feature.roast.R
import com.example.androidai.domain.model.ParsedRoast

private val RoastCardBackground = Color(0xFF14161D)
private val RoastCardBorder = Color(0xFF282C3A)
private val RoastCodeBlockBackground = Color(0xFF1E222D)
private val RoastPrimaryText = Color(0xFFF9FAFB)
private val RoastSecondaryText = Color(0xFFD1D5DB)
private val RoastMutedText = Color(0xFF9CA3AF)
private val RoastFixAccent = Color(0xFF34D399)
private val ScoreRed = Color(0xFFEF4444)
private val ScoreAmber = Color(0xFFF59E0B)
private val ScoreGreen = Color(0xFF22C55E)

@Composable
internal fun RoastCard(
    submittedCode: String,
    parsedRoast: ParsedRoast?,
    isStreaming: Boolean,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(dimensionResource(CoreUiR.dimen.roast_card_corner_radius)),
        colors = CardDefaults.cardColors(containerColor = RoastCardBackground),
        border = BorderStroke(dimensionResource(CoreUiR.dimen.border_stroke_thin), RoastCardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimensionResource(CoreUiR.dimen.roast_card_padding)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_medium)),
        ) {
            CodeSnippetBlock(
                code = submittedCode,
                maxLines = 6,
            )

            when (parsedRoast) {
                null -> {
                    if (isStreaming) {
                        Text(
                            text = stringResource(R.string.roast_warming_up),
                            style = MaterialTheme.typography.bodyMedium,
                            color = RoastMutedText,
                        )
                    }
                }

                is ParsedRoast.Structured -> {
                    StructuredRoastBody(roast = parsedRoast)
                }

                is ParsedRoast.Plain -> {
                    Text(
                        text = parsedRoast.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = RoastSecondaryText,
                    )
                }
            }

            HorizontalDivider(color = RoastCardBorder)

            Text(
                text = stringResource(R.string.roast_card_footer),
                style = MaterialTheme.typography.labelSmall,
                color = RoastMutedText,
            )
        }
    }
}

@Composable
private fun StructuredRoastBody(roast: ParsedRoast.Structured) {
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_medium)),
    ) {
        Text(
            text = roast.roast,
            color = RoastPrimaryText,
            fontSize = 22.sp,
            lineHeight = 29.sp,
            fontWeight = FontWeight.Bold,
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_extra_small)),
        ) {
            Text(
                text = stringResource(R.string.roast_fix_label),
                style = MaterialTheme.typography.labelMedium,
                color = RoastFixAccent,
                fontWeight = FontWeight.SemiBold,
            )
            CodeSnippetBlock(
                code = roast.fix,
                maxLines = Int.MAX_VALUE,
            )
        }

        AnimatedScoreSection(score = roast.score)
    }
}

@Composable
private fun CodeSnippetBlock(
    code: String,
    maxLines: Int,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(dimensionResource(CoreUiR.dimen.roast_code_block_corner_radius)))
            .background(RoastCodeBlockBackground)
            .padding(dimensionResource(CoreUiR.dimen.spacing_12)),
    ) {
        Text(
            text = code,
            color = RoastSecondaryText,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                lineHeight = 18.sp,
            ),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AnimatedScoreSection(score: Int) {
    val isInspection = LocalInspectionMode.current
    var targetScore by remember(score) { mutableIntStateOf(if (isInspection) score else 0) }
    LaunchedEffect(score) {
        targetScore = score
    }
    val displayedScore by animateIntAsState(
        targetValue = targetScore,
        animationSpec = tween(durationMillis = 800),
        label = "roastScoreCountUp",
    )
    val scoreColor = scoreTierColor(displayedScore)

    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_extra_small)),
    ) {
        Text(
            text = displayedScore.toString(),
            color = scoreColor,
            fontSize = 56.sp,
            lineHeight = 60.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = stringResource(R.string.roast_score_out_of),
            color = RoastMutedText,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = dimensionResource(CoreUiR.dimen.spacing_small)),
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.roast_score_label),
            color = RoastMutedText,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(bottom = dimensionResource(CoreUiR.dimen.spacing_12)),
        )
    }
}

private fun scoreTierColor(score: Int): Color = when (score) {
    in 0..4 -> ScoreRed
    in 5..7 -> ScoreAmber
    else -> ScoreGreen
}
