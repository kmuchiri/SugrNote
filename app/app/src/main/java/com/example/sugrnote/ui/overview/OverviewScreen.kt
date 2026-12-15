package com.example.sugrnote.ui.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sugrnote.R
import com.example.sugrnote.ui.common.SugrCard
import com.example.sugrnote.ui.overview.components.InsulinIntake24hCard
import com.example.sugrnote.ui.overview.components.LatestReadingCard
import com.example.sugrnote.ui.overview.components.TrendsCard

val MyCustomFontFamily = FontFamily(
    Font(R.font.baflion)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewScreen(
    viewModel: OverviewViewModel,
    trendsViewModel: com.example.sugrnote.ui.trends.TrendsViewModel,
    onAddEntry: () -> Unit,
    onEntryClick: (Long) -> Unit = {},
    onNavigateToInsights: () -> Unit = {}
) {
    val latestEntry by viewModel.latestEntry.collectAsState()
    val latestLongActingEntry by viewModel.latestLongActingEntry.collectAsState()
    val latestShortActingEntry by viewModel.latestShortActingEntry.collectAsState()
    val insulinStats24h by viewModel.insulinStats24h.collectAsState()
    val prefs by viewModel.userPreferences.collectAsState()
    val selectedTimeRange by trendsViewModel.selectedTimeRange.collectAsState()
    val aggregatedData by trendsViewModel.aggregatedData.collectAsState()
    val trendsPeriodStats by trendsViewModel.periodStats.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "SugrNote",
                        fontFamily = MyCustomFontFamily,
                        fontSize = 28.sp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                windowInsets = WindowInsets(0.dp)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddEntry,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add entry")
            }
        },
        contentWindowInsets = WindowInsets(0.dp)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LatestReadingCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    latestEntry = latestEntry,
                    prefs = prefs,
                    onEntryClick = onEntryClick
                )

                InsulinIntake24hCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    insulinStats24h = insulinStats24h,
                    latestLongActingEntry = latestLongActingEntry,
                    latestShortActingEntry = latestShortActingEntry,
                    prefs = prefs
                )
            }

            TrendsCard(
                modifier = Modifier.fillMaxWidth(),
                selectedTimeRange = selectedTimeRange,
                onTimeRangeSelected = { trendsViewModel.setTimeRange(it) },
                aggregatedData = aggregatedData,
                periodStats = trendsPeriodStats,
                prefs = prefs
            )

            // Compact entry point to the dedicated Insights tab
            SugrCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onNavigateToInsights,
                contentPadding = 14.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Explore Insights",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Est. HbA1c, mealtime averages, insulin balance & activity",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open Insights",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(88.dp))
        }
    }
}
