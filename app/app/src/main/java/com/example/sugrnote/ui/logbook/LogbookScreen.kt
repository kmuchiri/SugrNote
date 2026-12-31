package com.example.sugrnote.ui.logbook

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sugrnote.data.local.GlucoseEntry
import com.example.sugrnote.data.settings.UserPreferences
import com.example.sugrnote.domain.model.ExerciseTiming
import com.example.sugrnote.domain.model.GlucoseStatus
import com.example.sugrnote.domain.model.InsulinType
import com.example.sugrnote.domain.model.Period
import com.example.sugrnote.domain.util.DateTimeUtils
import com.example.sugrnote.domain.util.GlucoseUnitConverter
import com.example.sugrnote.ui.common.SugrCard
import com.example.sugrnote.ui.common.SugrCardShape
import com.example.sugrnote.ui.common.formatCarbsGrams
import com.example.sugrnote.ui.common.formatInsulinUnits
import com.example.sugrnote.ui.common.pluralize
import com.example.sugrnote.ui.overview.MyCustomFontFamily
import com.example.sugrnote.ui.theme.LocalSugrColors
import com.example.sugrnote.ui.theme.StatusHigh
import com.example.sugrnote.ui.theme.StatusInRange
import com.example.sugrnote.ui.theme.StatusLow
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogbookScreen(
    viewModel: LogbookViewModel,
    onEntryClick: (Long) -> Unit,
    onAddEntry: () -> Unit
) {
    val entries by viewModel.entries.collectAsState()
    val prefs by viewModel.userPreferences.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Logbook",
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
        ) {
            var selectedTabIndex by remember { mutableIntStateOf(0) }
            val tabs = listOf("Glucose", "Doses")

            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTabIndex == index) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            if (selectedTabIndex == 0) {
                // Glucose View
                if (entries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No entries yet.\nTap + to log your first reading.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val groupedEntries = remember(entries, prefs) {
                        entries.groupBy {
                            val instant = Instant.ofEpochMilli(it.dateTime)
                            val zoned = instant.atZone(ZoneId.systemDefault())
                            DateTimeUtils.formatDayHeader(zoned, prefs)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
                    ) {
                        groupedEntries.forEach { (dateHeader, entriesForDate) ->
                            item(key = "header_$dateHeader") {
                                val dayAvg = entriesForDate.map { it.glucoseMgDl }.average().toFloat()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, bottom = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = dateHeader,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${pluralize(entriesForDate.size, "reading")} · ${
                                            GlucoseUnitConverter.format(dayAvg, prefs.glucoseUnit) 
                                        } ${prefs.glucoseUnit.displayLabel}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            items(entriesForDate, key = { it.id }) { entry ->
                                LogbookEntryCard(
                                    entry = entry,
                                    displayValue = GlucoseUnitConverter.format(
                                        entry.glucoseMgDl,
                                        prefs.glucoseUnit
                                    ),
                                    unitLabel = prefs.glucoseUnit.displayLabel,
                                    status = GlucoseStatus.fromValue(
                                        entry.glucoseMgDl,
                                        prefs.lowThresholdMgDl,
                                        prefs.highThresholdMgDl
                                    ),
                                    prefs = prefs,
                                    onClick = { onEntryClick(entry.id) }
                                )
                            }
                        }
                    }
                }
            } else {
                // Doses View
                val doseEntries = remember(entries) {
                    entries.filter { it.insulinType != InsulinType.NONE }
                }

                if (doseEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No insulin doses logged yet.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val groupedDoses = remember(doseEntries, prefs) {
                        doseEntries.groupBy {
                            val instant = Instant.ofEpochMilli(it.dateTime)
                            val zoned = instant.atZone(ZoneId.systemDefault())
                            DateTimeUtils.formatDayHeader(zoned, prefs)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
                    ) {
                        groupedDoses.forEach { (dateHeader, dosesForDate) ->
                            item(key = "dose_header_$dateHeader") {
                                val totalUnits = dosesForDate.sumOf {
                                    (it.longActingUnits?.toDouble() ?: 0.0) + (it.shortActingUnits?.toDouble() ?: 0.0)
                                }.toFloat()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = dateHeader,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Total: ${formatInsulinUnits(totalUnits)}u",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            items(dosesForDate, key = { "dose_${it.id}" }) { entry ->
                                LogbookDoseCard(
                                    entry = entry,
                                    prefs = prefs,
                                    onClick = { onEntryClick(entry.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogbookDoseCard(
    entry: GlucoseEntry,
    prefs: UserPreferences,
    onClick: () -> Unit
) {
    val sugrColors = LocalSugrColors.current
    val instant = Instant.ofEpochMilli(entry.dateTime)
    val zoned = instant.atZone(ZoneId.systemDefault())
    val timeStr = DateTimeUtils.formatTime(zoned, prefs)

    val accentColor = when (entry.insulinType) {
        InsulinType.LONG_ACTING -> sugrColors.longActing
        InsulinType.SHORT_ACTING -> sugrColors.shortActing
        else -> MaterialTheme.colorScheme.primary
    }

    SugrCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor)
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (entry.longActingUnits != null) {
                        Text(
                            text = "${formatInsulinUnits(entry.longActingUnits)}u Long",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = sugrColors.longActing
                        )
                    }
                    if (entry.shortActingUnits != null) {
                        Text(
                            text = "${formatInsulinUnits(entry.shortActingUnits)}u Short",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = sugrColors.shortActing
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                Text(
                    text = "$timeStr · ${entry.period.displayLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (entry.hasFood && entry.carbAmount != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = sugrColors.subtleTileContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restaurant,
                            contentDescription = "Carbs logged",
                            modifier = Modifier.size(14.dp),
                            tint = sugrColors.foodAccent
                        )
                        Text(
                            text = formatCarbsGrams(entry.carbAmount),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LogbookEntryCard(
    entry: GlucoseEntry,
    displayValue: String,
    unitLabel: String,
    status: GlucoseStatus,
    prefs: UserPreferences,
    onClick: () -> Unit
) {
    val sugrColors = LocalSugrColors.current
    val instant = Instant.ofEpochMilli(entry.dateTime)
    val zoned = instant.atZone(ZoneId.systemDefault())
    val timeStr = DateTimeUtils.formatTime(zoned, prefs)

    val statusColor = when (status) {
        GlucoseStatus.LOW -> StatusLow
        GlucoseStatus.IN_RANGE -> StatusInRange
        GlucoseStatus.HIGH -> StatusHigh
    }

    val washAlpha = 0.8f
    val gradientBrush = Brush.horizontalGradient(
        colorStops = arrayOf(
            0.0f to Color.Transparent,
            0.65f to Color.Transparent,
            1.0f to statusColor.copy(alpha = washAlpha)
        )
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = SugrCardShape,
        border = BorderStroke(1.dp, sugrColors.cardBorder),
        colors = CardDefaults.cardColors(
            containerColor = sugrColors.cardContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradientBrush)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Reading + Time + Context (flush left, no status dot taking horizontal space)
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = displayValue,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = unitLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    Spacer(Modifier.height(3.dp))

                    val periodLabel = if (entry.exerciseTiming != ExerciseTiming.NONE) {
                        "${entry.period.displayLabel} · ${entry.exerciseTiming.displayLabel}"
                    } else {
                        entry.period.displayLabel
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                        Text(
                            text = periodLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                        )
                    }
                }

                // Right: Larger, right-aligned modifier icons (replacing delete icon)
                val hasInsulin = entry.insulinType != InsulinType.NONE
                val isAfterMeal = entry.period.isAfterMeal
                val hasFood = entry.hasFood && !isAfterMeal
                val isBeforeSleep = entry.period == Period.BEFORE_SLEEP
                val hasExercise = entry.exerciseTiming != ExerciseTiming.NONE

                if (hasInsulin || hasFood || isAfterMeal || isBeforeSleep || hasExercise) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasExercise) {
                            ModifierIconBadge(
                                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                                contentDescription = "Exercise logged",
                                tint = sugrColors.exerciseAccent
                            )
                        }
                        if (hasInsulin) {
                            val insulinTint = when (entry.insulinType) {
                                InsulinType.LONG_ACTING -> sugrColors.longActing
                                InsulinType.SHORT_ACTING -> sugrColors.shortActing
                                else -> MaterialTheme.colorScheme.primary
                            }
                            ModifierIconBadge(
                                icon = Icons.Default.Medication,
                                contentDescription = "Insulin taken",
                                tint = insulinTint
                            )
                        }
                        if (isBeforeSleep) {
                            ModifierIconBadge(
                                icon = Icons.Default.DarkMode,
                                contentDescription = "Before sleep",
                                tint = sugrColors.sleepAccent
                            )
                        }
                        if (isAfterMeal) {
                            ModifierIconBadge(
                                icon = Icons.Default.DinnerDining,
                                contentDescription = "After meal",
                                tint = sugrColors.foodAccent
                            )
                        }
                        if (hasFood) {
                            ModifierIconBadge(
                                icon = Icons.Default.Restaurant,
                                contentDescription = "Food logged",
                                tint = sugrColors.foodAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModifierIconBadge(
    icon: ImageVector,
    contentDescription: String,
    tint: Color
) {
    val sugrColors = LocalSugrColors.current
    Surface(
        modifier = Modifier.size(36.dp),
        shape = RoundedCornerShape(10.dp),
        color = sugrColors.cardContainer.copy(alpha = if (sugrColors.isDark) 0.82f else 0.90f),
        border = BorderStroke(1.dp, sugrColors.cardBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp),
                tint = tint
            )
        }
    }
}
