package com.example.androidai.ui.canrunai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.androidai.R
import com.example.androidai.core.ui.R as CoreUiR
import com.example.androidai.ui.common.ShareImageRequest
import com.example.androidai.ui.theme.AndroidAITheme
import com.example.androidai.util.DeviceFacts
import com.example.androidai.util.Fit
import com.example.androidai.util.NanoStatus
import com.example.androidai.util.catalogue
import com.example.androidai.util.fitOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val REPORT_CACHE_SUBDIRECTORY = "can-run-ai-reports"
private const val REPORT_FILE_PREFIX = "can_run_ai_report_"

private val FitFitsColor = Color(0xFF166534)
private val FitTightColor = Color(0xFF92400E)
private val FitNoRoomColor = Color(0xFF991B1B)

@Composable
fun CanRunAiScreen(
    modifier: Modifier = Modifier,
    viewModel: CanRunAiViewModel = hiltViewModel(),
    onShareImage: suspend (ShareImageRequest) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val graphicsLayer = rememberGraphicsLayer()
    val coroutineScope = rememberCoroutineScope()
    val chooserTitle = stringResource(R.string.can_run_ai_share_chooser_title)
    val shareErrorMessage = stringResource(R.string.can_run_ai_share_error)

    // Records only the report card wrapped below, never the whole screen.
    val captureModifier = Modifier.drawWithContent {
        graphicsLayer.record { this@drawWithContent.drawContent() }
        drawLayer(graphicsLayer)
    }

    CanRunAiContent(
        uiState = uiState,
        onShareClick = {
            coroutineScope.launch {
                try {
                    val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                    onShareImage(
                        ShareImageRequest(
                            bitmap = bitmap,
                            subdirectory = REPORT_CACHE_SUBDIRECTORY,
                            filePrefix = REPORT_FILE_PREFIX,
                            chooserTitle = chooserTitle,
                        ),
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    onShowMessage(shareErrorMessage)
                }
            }
        },
        modifier = modifier,
        captureModifier = captureModifier,
    )
}

@Composable
internal fun CanRunAiContent(
    uiState: CanRunAiUiState,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
    captureModifier: Modifier = Modifier,
) {
    val spacingMedium = dimensionResource(CoreUiR.dimen.spacing_medium)
    val spacingSmall = dimensionResource(CoreUiR.dimen.spacing_small)

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(spacingMedium),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacingMedium),
        ) {
            Text(
                text = stringResource(R.string.can_run_ai_title),
                style = MaterialTheme.typography.headlineMedium,
            )

            HeaderCard(device = uiState.device)

            uiState.device?.let { device -> StatTiles(device = device) }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                NanoBadge(
                    status = uiState.nanoStatus,
                    isCheckingNano = uiState.isCheckingNano,
                )
            }

            ModelsSection(models = uiState.models)

            Text(
                text = stringResource(R.string.can_run_ai_rule_of_thumb),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = stringResource(R.string.can_run_ai_report_section_title),
                style = MaterialTheme.typography.titleMedium,
            )

            uiState.device?.let { device ->
                Box(modifier = captureModifier.fillMaxWidth()) {
                    CanRunAiReportCard(
                        deviceName = device.name,
                        nanoStatus = uiState.nanoStatus,
                        isCheckingNano = uiState.isCheckingNano,
                        biggestFittingModel = uiState.biggestFittingModel,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.size(spacingMedium))

        FilledTonalButton(
            onClick = onShareClick,
            enabled = uiState.device != null && !uiState.isCheckingNano,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                painter = painterResource(CoreUiR.drawable.ic_share),
                contentDescription = null,
                modifier = Modifier.size(dimensionResource(CoreUiR.dimen.progress_indicator_button)),
            )
            Spacer(modifier = Modifier.width(spacingSmall))
            Text(text = stringResource(R.string.can_run_ai_share_button))
        }
    }
}

@Composable
private fun HeaderCard(device: DeviceFacts?) {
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
            if (device == null) {
                Text(
                    text = stringResource(R.string.can_run_ai_reading_device),
                    style = MaterialTheme.typography.titleLarge,
                )
            } else {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = device.chip,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.can_run_ai_android_api, device.android),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StatTiles(device: DeviceFacts) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
    ) {
        StatTile(
            label = stringResource(R.string.can_run_ai_stat_total_ram),
            valueGb = device.totalRamGb,
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.can_run_ai_stat_free_ram),
            valueGb = device.freeRamGb,
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.can_run_ai_stat_free_storage),
            valueGb = device.freeStorageGb,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatTile(label: String, valueGb: Double, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(dimensionResource(CoreUiR.dimen.spacing_medium)),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(CoreUiR.dimen.spacing_small)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_extra_small)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = formatGb(valueGb),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ModelsSection(models: List<ModelFit>) {
    Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small))) {
        Text(
            text = stringResource(R.string.can_run_ai_models_title),
            style = MaterialTheme.typography.titleMedium,
        )
        models.forEachIndexed { index, modelFit ->
            ModelRow(modelFit = modelFit)
            if (index < models.lastIndex) {
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun ModelRow(modelFit: ModelFit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = dimensionResource(CoreUiR.dimen.spacing_small)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_small)),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = modelFit.model.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "${formatGb(modelFit.model.fileGb)} · ${modelFit.model.measured}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FitChip(fit = modelFit.fit)
    }
}

@Composable
private fun FitChip(fit: Fit) {
    val (label, containerColor) = when (fit) {
        Fit.FITS -> stringResource(R.string.can_run_ai_fit_fits) to FitFitsColor
        Fit.TIGHT -> stringResource(R.string.can_run_ai_fit_tight) to FitTightColor
        Fit.NO_ROOM -> stringResource(R.string.can_run_ai_fit_no_room) to FitNoRoomColor
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(
                horizontal = dimensionResource(CoreUiR.dimen.spacing_small),
                vertical = dimensionResource(CoreUiR.dimen.spacing_extra_small),
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CanRunAiContentPreview() {
    val device = DeviceFacts(
        name = "Google Pixel 9",
        chip = "Google Tensor G4",
        android = 35,
        totalRamGb = 12.0,
        freeRamGb = 5.4,
        freeStorageGb = 100.0,
        lowRam = false,
    )
    AndroidAITheme {
        CanRunAiContent(
            uiState = CanRunAiUiState(
                device = device,
                nanoStatus = NanoStatus.AVAILABLE,
                isCheckingNano = false,
                models = catalogue.map { ModelFit(it, fitOf(it, device)) },
            ),
            onShareClick = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CanRunAiContentCheckingPreview() {
    AndroidAITheme {
        CanRunAiContent(
            uiState = CanRunAiUiState(isCheckingNano = true),
            onShareClick = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
        )
    }
}
