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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.sugrnote.domain.util.GlucoseUnitConverter
import com.example.sugrnote.domain.util.HbA1cUtils
import com.example.sugrnote.ui.common.SugrCard
import com.example.sugrnote.ui.common.SugrSectionHeader
import com.example.sugrnote.ui.common.pluralize
import com.example.sugrnote.ui.insights.InsightsUiState
import com.example.sugrnote.ui.overview.StatsPeriod
import com.example.sugrnote.ui.theme.StatusHigh
import com.example.sugrnote.ui.theme.StatusInRange
import com.example.sugrnote.ui.theme.StatusLow
import com.example.sugrnote.ui.theme.StatusVeryHigh
import com.example.sugrnote.ui.theme.StatusVeryLow
import com.example.sugrnote.ui.theme.LocalSugrColors
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun GlycemicControlCard(
    state: InsightsUiState,
    modifier: Modifier = Modifier
) {
    val metrics = state.metrics
    val prefs = state.prefs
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

    SugrCard(modifier = modifier.fillMaxWidth()) {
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
        val sd = metrics.standardDeviation
        val gmi = metrics.estimatedHbA1c
        val latestLab = state.latestLabHbA1c

        // Row 1: Est. HbA1c and Latest Lab HbA1c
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

            if (latestLab != null) {
                val labEagMgDl = HbA1cUtils.estimateAverageGlucoseMgDl(latestLab.percentage)
                KpiMiniTile(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    label = "Latest Lab HbA1c",
                    labelIcon = Icons.Default.Science,
                    value = HbA1cUtils.formatPercentage(latestLab.percentage),
                    subLabel = HbA1cUtils.formatMmolMol(latestLab.percentage),
                    extraSubLabel = "Avg ${GlucoseUnitConverter.format(labEagMgDl, prefs.glucoseUnit)} ${prefs.glucoseUnit.displayLabel}",
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
            } else {
                KpiMiniTile(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    label = "Latest Lab HbA1c",
                    labelIcon = Icons.Default.Science,
                    value = "—",
                    subLabel = "No lab recorded",
                    valueColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Row 2: In Range %, Variability (CV%), and Standard Deviation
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

            KpiMiniTile(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                label = "Std. Dev.",
                value = sd?.let { GlucoseUnitConverter.format(it, prefs.glucoseUnit) } ?: "—",
                subLabel = prefs.glucoseUnit.displayLabel,
                valueColor = MaterialTheme.colorScheme.onSurface
            )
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
    modifier: Modifier = Modifier,
    labelIcon: ImageVector? = null,
    extraSubLabel: String? = null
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (labelIcon != null) {
                    Icon(
                        imageVector = labelIcon,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Column {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (extraSubLabel != null) {
                    Text(
                        text = extraSubLabel,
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
