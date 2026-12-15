package com.example.sugrnote.ui.overview.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sugrnote.data.local.GlucoseEntry
import com.example.sugrnote.data.settings.UserPreferences
import com.example.sugrnote.domain.util.DateTimeUtils
import com.example.sugrnote.ui.common.SugrCard
import com.example.sugrnote.ui.common.formatInsulinUnits
import com.example.sugrnote.ui.overview.InsulinStats24h
import com.example.sugrnote.ui.theme.LocalSugrColors
import java.time.Instant
import java.time.ZoneId

@Composable
fun InsulinIntake24hCard(
    modifier: Modifier = Modifier,
    insulinStats24h: InsulinStats24h? = null,
    latestLongActingEntry: GlucoseEntry?,
    latestShortActingEntry: GlucoseEntry?,
    prefs: UserPreferences
) {
    val sugrColors = LocalSugrColors.current

    SugrCard(modifier = modifier) {
        Text(
            text = "Recent Insulin",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))

        if (latestLongActingEntry != null || latestShortActingEntry != null) {
            // Long-Acting dose block with full-height vertical accent bar
            val longUnits = latestLongActingEntry?.longActingUnits
            val longTime = latestLongActingEntry?.let { entry ->
                DateTimeUtils.formatRelativeDateTime(
                    Instant.ofEpochMilli(entry.dateTime).atZone(ZoneId.systemDefault()),
                    prefs
                )
            }
            InsulinDoseAccentRow(
                accentColor = sugrColors.longActing,
                unitsText = longUnits?.let { "${formatInsulinUnits(it)}u" } ?: "—",
                label = "Long-Acting",
                timeText = longTime ?: "None",
                hasValue = longUnits != null
            )

            Spacer(Modifier.height(10.dp))

            // Short-Acting dose block with full-height vertical accent bar
            val shortUnits = latestShortActingEntry?.shortActingUnits
            val shortTime = latestShortActingEntry?.let { entry ->
                DateTimeUtils.formatRelativeDateTime(
                    Instant.ofEpochMilli(entry.dateTime).atZone(ZoneId.systemDefault()),
                    prefs
                )
            }
            InsulinDoseAccentRow(
                accentColor = sugrColors.shortActing,
                unitsText = shortUnits?.let { "${formatInsulinUnits(it)}u" } ?: "—",
                label = "Short-Acting",
                timeText = shortTime ?: "None",
                hasValue = shortUnits != null
            )
        } else {
            Text(
                text = "No injections yet",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InsulinDoseAccentRow(
    accentColor: Color,
    unitsText: String,
    label: String,
    timeText: String,
    hasValue: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(accentColor)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = unitsText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (hasValue) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
            )
        }
    }
}
