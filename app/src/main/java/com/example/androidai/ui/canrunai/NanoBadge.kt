package com.example.androidai.ui.canrunai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.androidai.R
import com.example.androidai.util.NanoStatus

internal val NanoGreen = Color(0xFF166534)
internal val NanoAmber = Color(0xFF92400E)
internal val NanoGrey = Color(0xFF374151)

internal fun nanoBadgeColor(status: NanoStatus?): Color = when (status) {
    NanoStatus.AVAILABLE -> NanoGreen
    NanoStatus.DOWNLOADABLE, NanoStatus.DOWNLOADING -> NanoAmber
    NanoStatus.UNAVAILABLE, null -> NanoGrey
}

/**
 * Big Gemini Nano badge with its status label underneath. While the check is
 * running it shows a spinner instead of a colour.
 */
@Composable
internal fun NanoBadge(
    status: NanoStatus?,
    isCheckingNano: Boolean,
    modifier: Modifier = Modifier,
    labelColor: Color = Color.Unspecified,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(CircleShape)
                .background(
                    if (isCheckingNano) MaterialTheme.colorScheme.surfaceVariant
                    else nanoBadgeColor(status),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isCheckingNano) {
                CircularProgressIndicator(modifier = Modifier.size(40.dp))
            } else {
                Text(
                    text = stringResource(R.string.can_run_ai_nano_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Text(
            text = if (isCheckingNano) {
                stringResource(R.string.can_run_ai_nano_checking)
            } else {
                status?.label.orEmpty()
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (labelColor == Color.Unspecified) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                labelColor
            },
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
