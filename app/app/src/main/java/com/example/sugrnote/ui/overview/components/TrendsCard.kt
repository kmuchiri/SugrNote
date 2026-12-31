package com.example.sugrnote.ui.overview.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.sugrnote.data.settings.UserPreferences
import com.example.sugrnote.ui.common.SugrCard
import com.example.sugrnote.ui.common.SugrSectionHeader
import com.example.sugrnote.ui.overview.InsulinPeriodStats
import com.example.sugrnote.ui.overview.PeriodStats
import com.example.sugrnote.ui.trends.TimeRange
import com.example.sugrnote.ui.trends.TrendsData
import com.example.sugrnote.ui.trends.TrendsGraph
import kotlinx.coroutines.launch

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
    val pagerState = rememberPagerState(pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()

    SugrCard(modifier = modifier) {
        SugrSectionHeader(title = "Glucose Trend")

        // Trend Graph
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .padding(top = 12.dp, bottom = 12.dp)
        ) {
            TrendsGraph(
                data = aggregatedData,
                prefs = prefs,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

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

        Spacer(Modifier.height(14.dp))

        // Carousel for Glucose Average & Insulin Intake
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            pageSpacing = 16.dp
        ) { page ->
            when (page) {
                0 -> GlucoseAverageSection(
                    periodStats = periodStats,
                    prefs = prefs
                )
                1 -> InsulinIntakeSection(
                    insulinStats = insulinStats,
                    is24h = is24h
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Page indicator dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pagerState.pageCount) { index ->
                val isSelected = pagerState.currentPage == index
                val indicatorWidth by animateDpAsState(
                    targetValue = if (isSelected) 18.dp else 6.dp,
                    label = "carouselIndicatorWidth"
                )
                val indicatorColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    label = "carouselIndicatorColor"
                )
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(indicatorWidth)
                        .clip(CircleShape)
                        .background(indicatorColor)
                        .clickable {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        }
                )
            }
        }
    }
}
