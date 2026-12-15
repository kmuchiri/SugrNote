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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sugrnote.ui.common.SugrCard
import com.example.sugrnote.ui.common.SugrSectionHeader
import com.example.sugrnote.ui.common.SugrStatusPill
import com.example.sugrnote.ui.common.formatInsulinUnits
import com.example.sugrnote.ui.common.pluralize
import com.example.sugrnote.ui.insights.InsulinInsights
import com.example.sugrnote.ui.theme.LocalSugrColors
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun InsulinBalanceCard(
    insulin: InsulinInsights,
    is24h: Boolean,
    modifier: Modifier = Modifier
) {
    val sugrColors = LocalSugrColors.current

    SugrCard(modifier = modifier.fillMaxWidth()) {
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
