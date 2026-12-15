package com.example.sugrnote.ui.overview.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sugrnote.data.settings.UserPreferences
import com.example.sugrnote.domain.util.GlucoseUnitConverter
import com.example.sugrnote.ui.common.SugrCard
import com.example.sugrnote.ui.common.SugrSectionHeader
import com.example.sugrnote.ui.common.SugrStatusPill
import com.example.sugrnote.ui.common.pluralize
import com.example.sugrnote.ui.overview.PeriodStats
import com.example.sugrnote.ui.theme.LocalSugrColors
import com.example.sugrnote.ui.theme.StatusHigh
import com.example.sugrnote.ui.theme.StatusInRange
import com.example.sugrnote.ui.theme.StatusLow
import com.example.sugrnote.ui.trends.TimeRange
import com.example.sugrnote.ui.trends.TrendsData
import com.example.sugrnote.ui.trends.TrendsGraph
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrendsCard(
    modifier: Modifier = Modifier,
    selectedTimeRange: TimeRange,
    onTimeRangeSelected: (TimeRange) -> Unit,
    aggregatedData: TrendsData,
    periodStats: PeriodStats,
    prefs: UserPreferences
) {
    val sugrColors = LocalSugrColors.current

    SugrCard(modifier = modifier) {
        val tirPercent = if (periodStats.count > 0) {
            ((periodStats.inRangeCount.toFloat() / periodStats.count) * 100f).roundToInt()
        } else {
            null
        }

        SugrSectionHeader(
            title = "Glucose Trend",
            trailing = tirPercent?.let { pct ->
                {
                    SugrStatusPill(
                        text = "$pct% in range",
                        containerColor = if (pct >= 70) StatusInRange.copy(alpha = 0.16f) else sugrColors.subtleTileContainer,
                        contentColor = if (pct >= 70) StatusInRange else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )

        Spacer(Modifier.height(12.dp))

        // Time Range Selector
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            TimeRange.entries.forEachIndexed { index, range ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = TimeRange.entries.size,
                        baseShape = RoundedCornerShape(10.dp)
                    ),
                    onClick = { onTimeRangeSelected(range) },
                    selected = selectedTimeRange == range,
                    icon = {}
                ) {
                    Text(range.display, maxLines = 1)
                }
            }
        }

        // Graph Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .padding(top = 14.dp, bottom = 12.dp)
        ) {
            TrendsGraph(
                data = aggregatedData,
                prefs = prefs,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Averages and stats
        if (periodStats.average != null) {
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Average",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = GlucoseUnitConverter.format(periodStats.average, prefs.glucoseUnit),
                            style = MaterialTheme.typography.displayLarge
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = prefs.glucoseUnit.displayLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 7.dp)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = periodStats.count.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = pluralize(periodStats.count, "reading").substringAfter(" "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            val total = periodStats.count.toFloat()
            val lowWeight = if (total > 0) periodStats.lowCount / total else 0f
            val inRangeWeight = if (total > 0) periodStats.inRangeCount / total else 0f
            val highWeight = if (total > 0) periodStats.highCount / total else 0f

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
            ) {
                if (lowWeight > 0f) {
                    Box(modifier = Modifier.weight(lowWeight).fillMaxHeight().background(StatusLow))
                }
                if (inRangeWeight > 0f) {
                    Box(modifier = Modifier.weight(inRangeWeight).fillMaxHeight().background(StatusInRange))
                }
                if (highWeight > 0f) {
                    Box(modifier = Modifier.weight(highWeight).fillMaxHeight().background(StatusHigh))
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(periodStats.lowCount.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = StatusLow)
                        Text("Low", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(periodStats.inRangeCount.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = StatusInRange)
                        Text("Target", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(periodStats.highCount.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = StatusHigh)
                        Text("High", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                )

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = periodStats.min?.let { GlucoseUnitConverter.format(it, prefs.glucoseUnit) } ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text("Lowest", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = periodStats.max?.let { GlucoseUnitConverter.format(it, prefs.glucoseUnit) } ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text("Highest", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            Text(
                text = "No readings in this window",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
