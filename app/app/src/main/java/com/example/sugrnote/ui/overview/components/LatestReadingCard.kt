package com.example.sugrnote.ui.overview.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sugrnote.data.local.GlucoseEntry
import com.example.sugrnote.data.settings.UserPreferences
import com.example.sugrnote.domain.model.ExerciseTiming
import com.example.sugrnote.domain.model.GlucoseStatus
import com.example.sugrnote.domain.util.DateTimeUtils
import com.example.sugrnote.domain.util.GlucoseUnitConverter
import com.example.sugrnote.ui.common.SugrCardShape
import com.example.sugrnote.ui.common.SugrStatusPill
import com.example.sugrnote.ui.theme.LocalSugrColors
import com.example.sugrnote.ui.theme.StatusHigh
import com.example.sugrnote.ui.theme.StatusInRange
import com.example.sugrnote.ui.theme.StatusLow
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LatestReadingCard(
    modifier: Modifier = Modifier,
    latestEntry: GlucoseEntry?,
    prefs: UserPreferences,
    onEntryClick: (Long) -> Unit
) {
    val sugrColors = LocalSugrColors.current
    val latestStatus = latestEntry?.let { entry ->
        GlucoseStatus.fromValue(entry.glucoseMgDl, prefs.lowThresholdMgDl, prefs.highThresholdMgDl)
    }
    val latestStatusColor = when (latestStatus) {
        GlucoseStatus.LOW -> StatusLow
        GlucoseStatus.IN_RANGE -> StatusInRange
        GlucoseStatus.HIGH -> StatusHigh
        null -> null
    }
    val statusLabel = when (latestStatus) {
        GlucoseStatus.LOW -> "Low"
        GlucoseStatus.IN_RANGE -> "In Range"
        GlucoseStatus.HIGH -> "High"
        null -> null
    }

    val latestCardBgColor = latestStatusColor ?: sugrColors.cardContainer
    val latestCardContentColor = if (latestStatusColor != null) Color.White else MaterialTheme.colorScheme.onSurface
    val latestCardVariantColor = if (latestStatusColor != null) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
    val latestCardBorderColor = if (latestStatusColor != null) Color.White.copy(alpha = 0.16f) else sugrColors.cardBorder

    Card(
        modifier = modifier,
        shape = SugrCardShape,
        onClick = {
            latestEntry?.let { onEntryClick(it.id) }
        },
        border = BorderStroke(1.dp, latestCardBorderColor),
        colors = CardDefaults.cardColors(
            containerColor = latestCardBgColor,
            contentColor = latestCardContentColor
        )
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
                    text = "Latest Reading",
                    style = MaterialTheme.typography.labelLarge,
                    color = latestCardVariantColor
                )
            }

            Spacer(Modifier.height(8.dp))

            if (latestEntry != null) {
                val entry = latestEntry

                Text(
                    text = GlucoseUnitConverter.format(entry.glucoseMgDl, prefs.glucoseUnit),
                    style = MaterialTheme.typography.displayLarge,
                    color = latestCardContentColor
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = prefs.glucoseUnit.displayLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = latestCardVariantColor
                    )
                    if (statusLabel != null) {
                        SugrStatusPill(
                            text = statusLabel,
                            containerColor = Color.Black.copy(alpha = 0.22f),
                            contentColor = Color.White
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                val periodLabel = if (entry.exerciseTiming != ExerciseTiming.NONE) {
                    "${entry.period.displayLabel} · ${entry.exerciseTiming.displayLabel}"
                } else {
                    entry.period.displayLabel
                }
                Text(
                    text = periodLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = latestCardContentColor
                )

                Spacer(Modifier.height(2.dp))

                val instant = Instant.ofEpochMilli(entry.dateTime)
                val zoned = instant.atZone(ZoneId.systemDefault())
                Text(
                    text = DateTimeUtils.formatRelativeDateTime(zoned, prefs),
                    style = MaterialTheme.typography.bodySmall,
                    color = latestCardVariantColor
                )
            } else {
                Text(
                    text = "No readings yet",
                    style = MaterialTheme.typography.bodyLarge,
                    color = latestCardVariantColor
                )
            }
        }
    }
}
