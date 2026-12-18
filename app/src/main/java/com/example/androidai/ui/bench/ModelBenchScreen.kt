package com.example.androidai.ui.bench

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.androidai.ui.theme.AndroidAITheme
import java.io.File
import java.util.Locale

@Composable
fun ModelBenchScreen(
    modifier: Modifier = Modifier,
    viewModel: ModelBenchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    ModelBenchContent(
        uiState = uiState,
        onToggleModel = viewModel::toggleModelSelection,
        onRunBench = viewModel::runBench,
        onCopyResults = {
            val text = viewModel.generateCopyableResultsText()
            if (text.isNotEmpty()) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Benchmark Results", text)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(context, "Results copied to clipboard", Toast.LENGTH_SHORT).show()
            }
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelBenchContent(
    uiState: ModelBenchUiState,
    onToggleModel: (File) -> Unit,
    onRunBench: () -> Unit,
    onCopyResults: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Model bench",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Model files list card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Discovered .litertlm Models",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (uiState.modelFiles.isEmpty()) {
                        Text(
                            text = "No .litertlm models found on device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        uiState.modelFiles.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.isChecked,
                                    onCheckedChange = { onToggleModel(item.file) },
                                    enabled = !uiState.isRunning
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${item.sizeMb} MB",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ADB push command prompt if fewer than 2 models found
            if (uiState.showAdbCommand) {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Fewer than 2 models found",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Push more models to compare benchmark performance:",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uiState.adbPushCommand,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // Run Bench button
            val isButtonEnabled = !uiState.isRunning && uiState.modelFiles.any { it.isChecked }
            Button(
                onClick = onRunBench,
                enabled = isButtonEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (uiState.isRunning) "Running bench..." else "Run bench",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            // Current benchmark status indicator
            if (uiState.isRunning && uiState.currentRunningStatus != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = uiState.currentRunningStatus,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Results Section
            if (uiState.results.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Results Table",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = onCopyResults,
                                enabled = !uiState.isRunning
                            ) {
                                Text(text = "Copy results")
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Results table composable
                        ResultsTable(results = uiState.results)

                        // One line summary if available
                        uiState.comparisonSummary?.let { summary ->
                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResultsTable(
    results: List<BenchModelResult>,
    modifier: Modifier = Modifier
) {
    val successful = results.filter { !it.isFailed }

    val bestLoadMs = successful.mapNotNull { it.loadMs }.minOrNull()
    val bestRamMb = successful.mapNotNull { it.ramMb }.minOrNull()
    val bestPassed = successful.mapNotNull { it.passed }.maxOrNull()
    val bestSpeed = successful.mapNotNull { it.tokensPerSecond }.maxOrNull()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        // Left column for row names
        Column {
            TableRowHeader("Metric")
            HorizontalDivider()
            TableRowHeader("File")
            TableRowHeader("Backend")
            TableRowHeader("Load time")
            TableRowHeader("Memory")
            TableRowHeader("Probes passed")
            TableRowHeader("Speed")
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Data columns (one per model)
        results.forEach { result ->
            Column(
                modifier = Modifier
                    .width(140.dp)
                    .padding(horizontal = 4.dp)
            ) {
                TableRowHeader(result.fileName, isHeaderCol = true)
                HorizontalDivider()
                TableCell(text = result.fileName)
                TableCell(text = result.backend, isFailed = result.isFailed)
                TableCell(
                    text = if (result.loadMs != null) "${result.loadMs} ms" else "N/A",
                    isHighlighted = result.loadMs != null && result.loadMs == bestLoadMs
                )
                TableCell(
                    text = if (result.ramMb != null) "${result.ramMb} MB" else "N/A",
                    isHighlighted = result.ramMb != null && result.ramMb == bestRamMb
                )
                TableCell(
                    text = if (result.passed != null && result.total != null) "${result.passed}/${result.total}" else "N/A",
                    isHighlighted = result.passed != null && result.passed == bestPassed
                )
                TableCell(
                    text = if (result.tokensPerSecond != null) String.format(Locale.US, "%.1f tok/s", result.tokensPerSecond) else "N/A",
                    isHighlighted = result.tokensPerSecond != null && result.tokensPerSecond == bestSpeed
                )
            }
        }
    }
}

@Composable
private fun TableRowHeader(
    text: String,
    isHeaderCol: Boolean = false
) {
    Box(
        modifier = Modifier
            .height(40.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (isHeaderCol) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TableCell(
    text: String,
    isHighlighted: Boolean = false,
    isFailed: Boolean = false
) {
    val bgColor = when {
        isFailed -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
        isHighlighted -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }

    val textColor = when {
        isFailed -> MaterialTheme.colorScheme.error
        isHighlighted -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = Modifier
            .height(40.dp)
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .background(
                color = bgColor,
                shape = RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
            color = textColor
        )
    }
}

@Preview(name = "Model Bench Content Preview")
@Composable
private fun ModelBenchContentPreview() {
    AndroidAITheme {
        ModelBenchContent(
            uiState = ModelBenchUiState(
                modelFiles = listOf(
                    ModelFileItem(File("Qwen3-0.6B.litertlm"), "Qwen3-0.6B.litertlm", 600, true),
                    ModelFileItem(File("Gemma-2B.litertlm"), "Gemma-2B.litertlm", 1200, true)
                ),
                showAdbCommand = false,
                results = listOf(
                    BenchModelResult(
                        fileName = "Qwen3-0.6B.litertlm",
                        fileMb = 600,
                        backend = "GPU",
                        loadMs = 450,
                        ramMb = 120,
                        passed = 7,
                        total = 8,
                        tokensPerSecond = 18.5
                    ),
                    BenchModelResult(
                        fileName = "Gemma-2B.litertlm",
                        fileMb = 1200,
                        backend = "GPU",
                        loadMs = 890,
                        ramMb = 310,
                        passed = 8,
                        total = 8,
                        tokensPerSecond = 14.2
                    )
                ),
                comparisonSummary = "Smaller model passes 7 of 8 probes at 50% of the size."
            ),
            onToggleModel = {},
            onRunBench = {},
            onCopyResults = {}
        )
    }
}
