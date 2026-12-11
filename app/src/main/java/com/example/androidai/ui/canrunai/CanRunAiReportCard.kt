package com.example.androidai.ui.canrunai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.androidai.R
import com.example.androidai.core.ui.R as CoreUiR
import com.example.androidai.ui.theme.AndroidAITheme
import com.example.androidai.util.LocalModel
import com.example.androidai.util.NanoStatus

private val ReportCardBackground = Color(0xFF14161D)
private val ReportCardBorder = Color(0xFF282C3A)
private val ReportCardPrimaryText = Color(0xFFF9FAFB)
private val ReportCardMutedText = Color(0xFF9CA3AF)

/** Fixed-colour card so the captured share image reads well in any theme. */
@Composable
internal fun CanRunAiReportCard(
    deviceName: String,
    nanoStatus: NanoStatus?,
    isCheckingNano: Boolean,
    biggestFittingModel: LocalModel?,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(dimensionResource(CoreUiR.dimen.roast_card_corner_radius)),
        colors = CardDefaults.cardColors(containerColor = ReportCardBackground),
        border = BorderStroke(dimensionResource(CoreUiR.dimen.border_stroke_thin), ReportCardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimensionResource(CoreUiR.dimen.roast_card_padding)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreUiR.dimen.spacing_medium)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.can_run_ai_title),
                style = MaterialTheme.typography.titleMedium,
                color = ReportCardMutedText,
            )
            Text(
                text = deviceName,
                style = MaterialTheme.typography.headlineSmall,
                color = ReportCardPrimaryText,
            )

            NanoBadge(
                status = nanoStatus,
                isCheckingNano = isCheckingNano,
                labelColor = ReportCardMutedText,
            )

            Text(
                text = if (biggestFittingModel != null) {
                    stringResource(
                        R.string.can_run_ai_report_biggest_fits,
                        biggestFittingModel.name,
                        formatGb(biggestFittingModel.fileGb),
                    )
                } else {
                    stringResource(R.string.can_run_ai_report_no_fit)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = ReportCardPrimaryText,
                textAlign = TextAlign.Center,
            )

            HorizontalDivider(color = ReportCardBorder)

            Text(
                text = stringResource(R.string.can_run_ai_report_footer),
                style = MaterialTheme.typography.labelSmall,
                color = ReportCardMutedText,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CanRunAiReportCardPreview() {
    AndroidAITheme {
        CanRunAiReportCard(
            deviceName = "Google Pixel 9",
            nanoStatus = NanoStatus.AVAILABLE,
            isCheckingNano = false,
            biggestFittingModel = LocalModel("Gemma 4 E2B", 2.58, "47 tok/s · S26 Ultra"),
            modifier = Modifier.padding(16.dp),
        )
    }
}
