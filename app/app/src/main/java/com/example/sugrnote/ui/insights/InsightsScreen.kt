package com.example.sugrnote.ui.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sugrnote.ui.insights.components.GlycemicControlCard
import com.example.sugrnote.ui.insights.components.InsulinBalanceCard
import com.example.sugrnote.ui.insights.components.MealtimePatternsCard
import com.example.sugrnote.ui.insights.components.NutritionActivityCard
import com.example.sugrnote.ui.overview.MyCustomFontFamily
import com.example.sugrnote.ui.overview.StatsPeriod

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    viewModel: InsightsViewModel
) {
    val state by viewModel.uiState.collectAsState()
    val is24h = state.selectedPeriod == StatsPeriod.HOURS_24

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Insights",
                        fontFamily = MyCustomFontFamily,
                        fontSize = 24.sp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                windowInsets = WindowInsets(0.dp)
            )
        },
        contentWindowInsets = WindowInsets(0.dp)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    StatsPeriod.entries.forEachIndexed { index, period ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = StatsPeriod.entries.size,
                                baseShape = RoundedCornerShape(10.dp)
                            ),
                            onClick = { viewModel.selectPeriod(period) },
                            selected = state.selectedPeriod == period,
                            icon = {}
                        ) {
                            Text(period.label, maxLines = 1)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlycemicControlCard(state = state)

                MealtimePatternsCard(state = state)

                InsulinBalanceCard(
                    insulin = state.insulin,
                    is24h = is24h
                )

                NutritionActivityCard(
                    nutrition = state.nutritionActivity,
                    prefs = state.prefs,
                    is24h = is24h
                )

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
