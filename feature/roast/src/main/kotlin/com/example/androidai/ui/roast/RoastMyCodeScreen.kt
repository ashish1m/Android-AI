package com.example.androidai.ui.roast

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.androidai.core.ui.R as CoreUiR
import com.example.androidai.feature.roast.R
import com.example.androidai.domain.model.ParsedRoast
import com.example.androidai.domain.service.Style
import com.example.androidai.ui.theme.AndroidAITheme
import kotlinx.coroutines.launch

@Composable
fun RoastMyCodeScreen(
    modifier: Modifier = Modifier,
    viewModel: RoastMyCodeViewModel = hiltViewModel(),
    onShareBitmap: (Bitmap) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val graphicsLayer = rememberGraphicsLayer()
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is RoastUiEvent.ShowMessage -> onShowMessage(event.message)
            }
        }
    }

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
                val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                onShareBitmap(bitmap)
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
                .padding(dimensionResource(CoreUiR.dimen.spacing_medium))
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_medium)),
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
                    .heightIn(min = dimensionResource(CoreUiR.dimen.roast_button_min_height)),
            ) {
                if (uiState.isStreaming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(dimensionResource(CoreUiR.dimen.progress_indicator_button)),
                        strokeWidth = dimensionResource(CoreUiR.dimen.progress_stroke_thin),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(dimensionResource(CoreUiR.dimen.spacing_small)))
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
                            text = errorText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Button(
                            onClick = onRoastClick,
                        ) {
                            Text(text = stringResource(R.string.retry_button))
                        }
                    }
                }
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
                            painter = painterResource(CoreUiR.drawable.ic_share),
                            contentDescription = null,
                            modifier = Modifier.size(dimensionResource(CoreUiR.dimen.progress_indicator_button)),
                        )
                        Spacer(modifier = Modifier.width(dimensionResource(CoreUiR.dimen.spacing_small)))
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
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_extra_small)),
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
