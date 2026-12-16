package com.example.sugrnote.ui.overview.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.sugrnote.data.settings.UserPreferences
import com.example.sugrnote.ui.common.SugrCard
import com.example.sugrnote.ui.common.SugrSectionHeader
import com.example.sugrnote.ui.overview.InsulinPeriodStats
import com.example.sugrnote.ui.overview.PeriodStats
import com.example.sugrnote.ui.trends.TimeRange
import com.example.sugrnote.ui.trends.TrendsData
import com.example.sugrnote.ui.trends.TrendsGraph

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrendsCard(
    modifier: Modifier = Modifier,
    selectedTimeRange: TimeRange,
    onTimeRangeSelected: (TimeRange) -> Unit,
    aggregatedData: TrendsData,
    periodStats: PeriodStats,
    insulinStats: InsulinPeriodStats,
    prefs: UserPreferences
) {
    val is24h = selectedTimeRange == TimeRange.DAY_1

    SugrCard(modifier = modifier) {
        SugrSectionHeader(
            title = "Glucose Trend"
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

        // Trend Graph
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

        // Glucose Average & Distribution
        GlucoseAverageSection(
            periodStats = periodStats,
            prefs = prefs
        )

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Spacer(Modifier.height(16.dp))

        // Insulin Intake & Distribution
        InsulinIntakeSection(
            insulinStats = insulinStats,
            is24h = is24h
        )
    }
}
