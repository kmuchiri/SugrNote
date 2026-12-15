package com.example.sugrnote.ui.insights.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.sugrnote.data.settings.UserPreferences
import com.example.sugrnote.domain.model.GlucoseStatus
import com.example.sugrnote.domain.model.GlucoseUnit
import com.example.sugrnote.domain.util.GlucoseUnitConverter
import com.example.sugrnote.ui.common.SugrCard
import com.example.sugrnote.ui.common.SugrSectionHeader
import com.example.sugrnote.ui.common.pluralize
import com.example.sugrnote.ui.insights.InsightsUiState
import com.example.sugrnote.ui.insights.MealBucketStat
import com.example.sugrnote.ui.theme.LocalSugrColors
import com.example.sugrnote.ui.theme.StatusHigh
import com.example.sugrnote.ui.theme.StatusInRange
import com.example.sugrnote.ui.theme.StatusLow
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun MealtimePatternsCard(
    state: InsightsUiState,
    modifier: Modifier = Modifier
) {
    val prefs = state.prefs
    val sugrColors = LocalSugrColors.current

    SugrCard(modifier = modifier.fillMaxWidth()) {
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
                            deltaMgDl <= 80f -> StatusInRange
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
