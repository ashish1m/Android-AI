package com.example.androidai.ui.roast

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.androidai.R
import com.example.androidai.domain.model.ParsedRoast
import com.example.androidai.domain.service.Style
import com.example.androidai.ui.theme.AndroidAITheme
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface RoastCardSharerEntryPoint {
    fun roastCardSharer(): RoastCardSharer
}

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
fun RoastMyCodeScreen(
    modifier: Modifier = Modifier,
    viewModel: RoastMyCodeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val graphicsLayer = rememberGraphicsLayer()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val sharer = remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            RoastCardSharerEntryPoint::class.java,
        ).roastCardSharer()
    }

    val chooserTitle = stringResource(R.string.roast_share_chooser_title)
    val shareErrorFallback = stringResource(R.string.roast_share_error_fallback)

    RoastMyCodeContent(
        uiState = uiState,
        onCodeChanged = viewModel::onCodeChanged,
        onStyleSelected = viewModel::onStyleSelected,
        onRoastClick = {
            keyboardController?.hide()
            viewModel.roastCode()
        },
        onShareClick = {
            coroutineScope.launch {
                try {
                    val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                    val uri = sharer.saveBitmapToCache(context, bitmap)
                    sharer.launchShareSheet(
                        context = context,
                        imageUri = uri,
                        chooserTitle = chooserTitle,
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    viewModel.onShareError(e.localizedMessage ?: shareErrorFallback)
                }
            }
        },
        cardCaptureModifier = Modifier.drawWithContent {
            graphicsLayer.record {
                this@drawWithContent.drawContent()
            }
            drawLayer(graphicsLayer)
        },
        modifier = modifier,
    )
}

@Composable
fun RoastMyCodeContent(
    uiState: RoastUiState,
    onCodeChanged: (String) -> Unit,
    onStyleSelected: (Style) -> Unit,
    onRoastClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardCaptureModifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(dimensionResource(R.dimen.spacing_medium))
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
        ) {
            Text(
                text = stringResource(R.string.roast_my_code_title),
                style = MaterialTheme.typography.headlineMedium,
            )

            OutlinedTextField(
                value = uiState.codeInput,
                onValueChange = onCodeChanged,
                label = { Text(stringResource(R.string.roast_code_label)) },
                placeholder = {
                    Text(
                        text = stringResource(R.string.roast_code_placeholder),
                        fontFamily = FontFamily.Monospace,
                    )
                },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace,
                ),
                minLines = 5,
                maxLines = 10,
                enabled = !uiState.isStreaming,
                modifier = Modifier.fillMaxWidth(),
            )

            StyleFilterChips(
                selectedStyle = uiState.selectedStyle,
                enabled = !uiState.isStreaming,
                onStyleSelected = onStyleSelected,
            )

            Button(
                onClick = onRoastClick,
                enabled = uiState.codeInput.isNotBlank() && !uiState.isStreaming,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = dimensionResource(R.dimen.roast_button_min_height)),
            ) {
                if (uiState.isStreaming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(dimensionResource(R.dimen.spacing_small)))
                    Text(
                        text = stringResource(R.string.roasting_button),
                        style = MaterialTheme.typography.titleMedium,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.roast_me_button),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            uiState.errorMessage?.let { errorText ->
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            if (uiState.submittedCode.isNotEmpty() && (uiState.parsedRoast != null || uiState.isStreaming)) {
                Box(modifier = cardCaptureModifier.fillMaxWidth()) {
                    RoastCard(
                        submittedCode = uiState.submittedCode,
                        parsedRoast = uiState.parsedRoast,
                        isStreaming = uiState.isStreaming,
                    )
                }

                if (uiState.parsedRoast != null && !uiState.isStreaming) {
                    FilledTonalButton(
                        onClick = onShareClick,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_share),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(dimensionResource(R.dimen.spacing_small)))
                        Text(text = stringResource(R.string.roast_share_button))
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleFilterChips(
    selectedStyle: Style,
    enabled: Boolean,
    onStyleSelected: (Style) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_extra_small)),
    ) {
        Style.entries.forEach { style ->
            FilterChip(
                selected = style == selectedStyle,
                onClick = { onStyleSelected(style) },
                enabled = enabled,
                label = { Text(text = stringResource(style.labelRes())) },
            )
        }
    }
}

private fun Style.labelRes(): Int = when (this) {
    Style.PLAIN -> R.string.roast_style_plain
    Style.PERSONA -> R.string.roast_style_persona
    Style.EXAMPLES -> R.string.roast_style_examples
}

@Composable
private fun RoastCard(
    submittedCode: String,
    parsedRoast: ParsedRoast?,
    isStreaming: Boolean,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(dimensionResource(R.dimen.roast_card_corner_radius)),
        colors = CardDefaults.cardColors(containerColor = RoastCardBackground),
        border = BorderStroke(1.dp, RoastCardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimensionResource(R.dimen.roast_card_padding)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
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
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
    ) {
        Text(
            text = roast.roast,
            color = RoastPrimaryText,
            fontSize = 22.sp,
            lineHeight = 29.sp,
            fontWeight = FontWeight.Bold,
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_extra_small)),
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
            .clip(RoundedCornerShape(dimensionResource(R.dimen.roast_code_block_corner_radius)))
            .background(RoastCodeBlockBackground)
            .padding(12.dp),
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
        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.roast_score_label),
            color = RoastMutedText,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(bottom = 10.dp),
        )
    }
}

private fun scoreTierColor(score: Int): Color = when (score) {
    in 0..4 -> ScoreRed
    in 5..7 -> ScoreAmber
    else -> ScoreGreen
}

@Preview(showBackground = true)
@Composable
private fun RoastMyCodeStructuredPreview() {
    AndroidAITheme {
        RoastMyCodeContent(
            uiState = RoastUiState(
                codeInput = "val name = user!!.profile!!.name!!",
                selectedStyle = Style.EXAMPLES,
                submittedCode = "val name = user!!.profile!!.name!!",
                parsedRoast = ParsedRoast.Structured(
                    roast = "Three !! in one line. That's not null safety, that's a trust exercise.",
                    fix = "val name = user?.profile?.name ?: \"Guest\"",
                    score = 2,
                ),
                isStreaming = false,
            ),
            onCodeChanged = {},
            onStyleSelected = {},
            onRoastClick = {},
            onShareClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RoastMyCodePlainFallbackPreview() {
    AndroidAITheme {
        RoastMyCodeContent(
            uiState = RoastUiState(
                codeInput = "fun greet() = println(\"Hi\")",
                selectedStyle = Style.PLAIN,
                submittedCode = "fun greet() = println(\"Hi\")",
                parsedRoast = ParsedRoast.Plain(
                    text = "Clean one-liner! Consider adding a return type if it grows.",
                ),
                isStreaming = false,
            ),
            onCodeChanged = {},
            onStyleSelected = {},
            onRoastClick = {},
            onShareClick = {},
        )
    }
}
