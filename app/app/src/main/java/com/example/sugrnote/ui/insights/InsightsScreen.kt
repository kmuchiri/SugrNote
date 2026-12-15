package com.example.sugrnote.ui.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sugrnote.data.settings.UserPreferences
import com.example.sugrnote.domain.model.GlucoseStatus
import com.example.sugrnote.domain.model.GlucoseUnit
import com.example.sugrnote.domain.util.DateTimeUtils
import com.example.sugrnote.domain.util.GlucoseUnitConverter
import com.example.sugrnote.domain.util.HbA1cUtils
import com.example.sugrnote.ui.common.SugrCard
import com.example.sugrnote.ui.common.SugrSectionHeader
import com.example.sugrnote.ui.common.SugrStatusPill
import com.example.sugrnote.ui.common.formatCarbsGrams
import com.example.sugrnote.ui.common.formatInsulinUnits
import com.example.sugrnote.ui.common.pluralize
import com.example.sugrnote.ui.overview.MyCustomFontFamily
import com.example.sugrnote.ui.overview.StatsPeriod
import com.example.sugrnote.ui.theme.LocalSugrColors
import com.example.sugrnote.ui.theme.StatusHigh
import com.example.sugrnote.ui.theme.StatusInRange
import com.example.sugrnote.ui.theme.StatusLow
import com.example.sugrnote.ui.theme.StatusVeryHigh
import com.example.sugrnote.ui.theme.StatusVeryLow
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    viewModel: InsightsViewModel
) {
    val state by viewModel.uiState.collectAsState()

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
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Single shared period selector for all analytics on this screen
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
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

            GlycemicControlCard(state = state)

            MealtimePatternsCard(state = state)

            InsulinBalanceCard(
                insulin = state.insulin,
                is24h = state.selectedPeriod == StatsPeriod.HOURS_24
            )

            NutritionActivityCard(
                nutrition = state.nutritionActivity,
                prefs = state.prefs,
                is24h = state.selectedPeriod == StatsPeriod.HOURS_24
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun GlycemicControlCard(state: InsightsUiState) {
    val metrics = state.metrics
    val prefs = state.prefs
    val sugrColors = LocalSugrColors.current
    val is24h = state.selectedPeriod == StatsPeriod.HOURS_24

    val subtitle = if (metrics.count > 0) {
        if (is24h) {
            pluralize(metrics.count, "reading")
        } else {
            val perDay = String.format(Locale.US, "%.1f", state.readingsPerDay)
            "${pluralize(metrics.count, "reading")} · $perDay/day"
        }
    } else {
        "No readings in this window"
    }

    SugrCard(modifier = Modifier.fillMaxWidth()) {
        SugrSectionHeader(
            title = "Glycemic Control",
            subtitle = subtitle
        )

        Spacer(Modifier.height(14.dp))

        if (metrics.count == 0 || metrics.averageMgDl == null) {
            Text(
                text = "Log readings in this period to see your estimated HbA1c, variability, and time-in-range breakdown.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@SugrCard
        }

        val total = metrics.count.toFloat()
        val tirPct = (metrics.inRangeCount / total) * 100f
        val cv = metrics.coefficientOfVariation
        val gmi = metrics.estimatedHbA1c

        // 3 KPI tiles: Est. HbA1c, Time in Range, Variability (CV%)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KpiMiniTile(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                label = "Est. HbA1c",
                value = gmi?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—",
                subLabel = "Avg ${GlucoseUnitConverter.format(metrics.averageMgDl, prefs.glucoseUnit)} ${prefs.glucoseUnit.displayLabel}",
                valueColor = MaterialTheme.colorScheme.onSurface
            )

            KpiMiniTile(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                label = "In Range",
                value = "${tirPct.roundToInt()}%",
                subLabel = if (tirPct >= 70f) "On target" else "Target ≥70%",
                valueColor = if (tirPct >= 70f) StatusInRange else StatusHigh
            )

            KpiMiniTile(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                label = "Variability",
                value = cv?.let { "${it.roundToInt()}%" } ?: "—",
                subLabel = when {
                    cv == null -> "CV%"
                    cv <= 36f -> "Stable (≤36%)"
                    else -> "High (>36%)"
                },
                valueColor = when {
                    cv == null -> MaterialTheme.colorScheme.onSurface
                    cv <= 36f -> StatusInRange
                    else -> StatusHigh
                }
            )
        }

        // Latest Lab HbA1c comparison strip if recorded
        state.latestLabHbA1c?.let { lab ->
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = sugrColors.subtleTileContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Science,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Latest Lab HbA1c",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${HbA1cUtils.formatPercentage(lab.percentage)} · ${
                            DateTimeUtils.formatDate(lab.toLocalDate(), prefs)
                        }",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 5-tier Time in Range bar
        val veryLowW = metrics.veryLowCount / total
        val lowW = metrics.lowCount / total
        val inRangeW = metrics.inRangeCount / total
        val highW = metrics.highCount / total
        val veryHighW = metrics.veryHighCount / total

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
        ) {
            if (veryLowW > 0f) Box(Modifier.weight(veryLowW).fillMaxHeight().background(StatusVeryLow))
            if (lowW > 0f) Box(Modifier.weight(lowW).fillMaxHeight().background(StatusLow))
            if (inRangeW > 0f) Box(Modifier.weight(inRangeW).fillMaxHeight().background(StatusInRange))
            if (highW > 0f) Box(Modifier.weight(highW).fillMaxHeight().background(StatusHigh))
            if (veryHighW > 0f) Box(Modifier.weight(veryHighW).fillMaxHeight().background(StatusVeryHigh))
        }

        Spacer(Modifier.height(12.dp))

        // 5-tier breakdown rows (show non-zero tiers + always show Low, In Range, High)
        val tiers = listOf(
            Triple("Very Low", state.tirLabels.veryLowLabel, metrics.veryLowCount to StatusVeryLow),
            Triple("Low", state.tirLabels.lowLabel, metrics.lowCount to StatusLow),
            Triple("In Range", state.tirLabels.inRangeLabel, metrics.inRangeCount to StatusInRange),
            Triple("High", state.tirLabels.highLabel, metrics.highCount to StatusHigh),
            Triple("Very High", state.tirLabels.veryHighLabel, metrics.veryHighCount to StatusVeryHigh)
        ).filterIndexed { idx, (_, _, pair) ->
            idx in 1..3 || pair.first > 0
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            tiers.forEach { (name, rangeLabel, countAndColor) ->
                val (count, color) = countAndColor
                val pct = ((count / total) * 100f).roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = rangeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "$pct% ($count)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (count > 0) color else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiMiniTile(
    label: String,
    value: String,
    subLabel: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val sugrColors = LocalSugrColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = sugrColors.subtleTileContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MealtimePatternsCard(state: InsightsUiState) {
    val prefs = state.prefs
    val sugrColors = LocalSugrColors.current

    SugrCard(modifier = Modifier.fillMaxWidth()) {
        SugrSectionHeader(
            title = "Mealtime Averages",
            subtitle = "Average glucose (${prefs.glucoseUnit.displayLabel}) by reading context"
        )
        Spacer(Modifier.height(14.dp))

        val buckets = state.mealBuckets
        // Build a balanced 3x2 grid: 5 meal buckets + 6th Post-Meal Rise tile
        val rows = listOf(
            buckets.getOrNull(0) to buckets.getOrNull(1),
            buckets.getOrNull(2) to buckets.getOrNull(3)
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { (left, right) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (left != null) {
                        MealBucketTile(
                            bucket = left,
                            prefs = prefs,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    if (right != null) {
                        MealBucketTile(
                            bucket = right,
                            prefs = prefs,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }

            // Bottom row: Random + Post-Meal Rise
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                buckets.getOrNull(4)?.let { randomBucket ->
                    MealBucketTile(
                        bucket = randomBucket,
                        prefs = prefs,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                // 6th tile: Post-Meal Rise delta
                val deltaMgDl = state.postMealDeltaMgDl
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(12.dp),
                    color = sugrColors.subtleTileContainer
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Post-Meal Rise",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        val deltaText = if (deltaMgDl != null) {
                            val sign = if (deltaMgDl >= 0f) "+" else "−"
                            val formattedAbs = when (prefs.glucoseUnit) {
                                GlucoseUnit.MG_DL -> abs(deltaMgDl).roundToInt().toString()
                                GlucoseUnit.MMOL_L -> String.format(
                                    Locale.US,
                                    "%.1f",
                                    GlucoseUnitConverter.mgDlToMmolL(abs(deltaMgDl))
                                )
                            }
                            "$sign$formattedAbs"
                        } else {
                            "—"
                        }
                        val deltaColor = when {
                            deltaMgDl == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            deltaMgDl <= 40f -> StatusInRange
                            else -> StatusHigh
                        }
                        Text(
                            text = deltaText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = deltaColor
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (deltaMgDl != null) "After vs before meal" else "Needs meal pairs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MealBucketTile(
    bucket: MealBucketStat,
    prefs: UserPreferences,
    modifier: Modifier = Modifier
) {
    val sugrColors = LocalSugrColors.current
    val statusColor = bucket.averageMgDl?.let { avg ->
        when (GlucoseStatus.fromValue(avg, prefs.lowThresholdMgDl, prefs.highThresholdMgDl)) {
            GlucoseStatus.LOW -> StatusLow
            GlucoseStatus.IN_RANGE -> StatusInRange
            GlucoseStatus.HIGH -> StatusHigh
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = sugrColors.subtleTileContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(statusColor ?: MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = bucket.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = bucket.averageMgDl?.let {
                        GlucoseUnitConverter.format(it, prefs.glucoseUnit)
                    } ?: "—",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (bucket.count > 0) pluralize(bucket.count, "reading") else "No data",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InsulinBalanceCard(
    insulin: InsulinInsights,
    is24h: Boolean
) {
    val sugrColors = LocalSugrColors.current

    SugrCard(modifier = Modifier.fillMaxWidth()) {
        SugrSectionHeader(
            title = if (is24h) "Insulin Summary (24h)" else "Daily Insulin Balance",
            subtitle = if (insulin.dailyTotalUnits != null) {
                if (is24h) {
                    pluralize(insulin.totalInjections, "injection")
                } else {
                    val perDay = String.format(Locale.US, "%.1f", insulin.injectionsPerDay)
                    "${pluralize(insulin.totalInjections, "injection")} · $perDay/day"
                }
            } else {
                "No insulin logged in this window"
            }
        )

        Spacer(Modifier.height(14.dp))

        if (insulin.dailyTotalUnits == null) {
            Text(
                text = "Log Long-Acting or Short-Acting doses to track your basal/bolus balance.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@SugrCard
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${formatInsulinUnits(insulin.dailyTotalUnits)}u",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (is24h) "total" else "/ day avg",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (insulin.longPercent != null && insulin.shortPercent != null) {
                SugrStatusPill(
                    text = "${insulin.longPercent.roundToInt()}% Basal · ${insulin.shortPercent.roundToInt()}% Bolus",
                    containerColor = sugrColors.subtleTileContainer,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        val longAvg = insulin.dailyLongUnits ?: 0f
        val shortAvg = insulin.dailyShortUnits ?: 0f
        val total = insulin.dailyTotalUnits
        val longW = if (total > 0f) longAvg / total else 0f
        val shortW = if (total > 0f) shortAvg / total else 0f

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
        ) {
            if (longW > 0f) Box(Modifier.weight(longW).fillMaxHeight().background(sugrColors.longActing))
            if (shortW > 0f) Box(Modifier.weight(shortW).fillMaxHeight().background(sugrColors.shortActing))
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Vertical accent bar style matching Overview's Recent Insulin card
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(IntrinsicSize.Min)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(sugrColors.longActing)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "${formatInsulinUnits(longAvg)}u" + if (is24h) "" else "/day",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Long-Acting",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(IntrinsicSize.Min)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(sugrColors.shortActing)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "${formatInsulinUnits(shortAvg)}u" + if (is24h) "" else "/day",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Short-Acting",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun NutritionActivityCard(
    nutrition: NutritionActivityInsights,
    prefs: UserPreferences,
    is24h: Boolean
) {
    val sugrColors = LocalSugrColors.current

    SugrCard(modifier = Modifier.fillMaxWidth()) {
        SugrSectionHeader(
            title = "Nutrition & Activity",
            subtitle = if (is24h) "Logged in the last 24 hours" else "Daily averages and logged sessions"
        )
        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Carbs tile
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(12.dp),
                color = sugrColors.subtleTileContainer
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Restaurant,
                            contentDescription = null,
                            tint = sugrColors.foodAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (is24h) "Carbs (24h)" else "Avg Carbs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = nutrition.dailyCarbsGrams?.let {
                            formatCarbsGrams(it) + if (is24h) "" else "/day"
                        } ?: "—",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (nutrition.mealsLoggedCount > 0) {
                            pluralize(nutrition.mealsLoggedCount, "meal") + " logged"
                        } else {
                            "No meals logged"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Exercise tile
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(12.dp),
                color = sugrColors.subtleTileContainer
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                            contentDescription = null,
                            tint = sugrColors.exerciseAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Activity",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (nutrition.exerciseSessionsCount > 0) {
                            pluralize(nutrition.exerciseSessionsCount, "session")
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (nutrition.totalExerciseMinutes > 0) {
                            "${nutrition.totalExerciseMinutes} min total"
                        } else if (nutrition.exerciseSessionsCount > 0) {
                            "Duration not logged"
                        } else {
                            "No activity logged"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (nutrition.beforeExerciseAvgMgDl != null || nutrition.afterExerciseAvgMgDl != null) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Before Exercise avg: " + (nutrition.beforeExerciseAvgMgDl?.let {
                        "${GlucoseUnitConverter.format(it, prefs.glucoseUnit)} ${prefs.glucoseUnit.displayLabel}"
                    } ?: "—"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "After: " + (nutrition.afterExerciseAvgMgDl?.let {
                        "${GlucoseUnitConverter.format(it, prefs.glucoseUnit)} ${prefs.glucoseUnit.displayLabel}"
                    } ?: "—"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
