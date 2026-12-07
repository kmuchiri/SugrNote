package com.example.sugrnote.ui.entry

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private const val WHEEL_CYCLE_COUNT = 2000

/**
 * Finds the closest page index for a target item in a cyclic list so that snapping
 * takes the shortest rotational path (e.g. from 59 to 00 is +1, not -59).
 */
internal fun <T> findClosestPageIndex(currentPage: Int, targetItem: T, items: List<T>): Int {
    val size = items.size
    if (size <= 0) return currentPage
    val targetIndex = items.indexOf(targetItem)
    if (targetIndex < 0) return currentPage
    val currentIndex = ((currentPage % size) + size) % size
    val diff = targetIndex - currentIndex
    val normalizedDiff = ((diff % size) + size) % size
    val shortestDiff = if (normalizedDiff > size / 2) normalizedDiff - size else normalizedDiff
    return currentPage + shortestDiff
}

/**
 * A single scrollable wheel column built using VerticalPager for deterministic,
 * synchronous page selection with center alignment.
 * Supports responsive rotation with fling behavior scaling to dramatic swipes.
 */
@Composable
fun <T> WheelColumn(
    items: List<T>,
    state: PagerState,
    modifier: Modifier = Modifier,
    visibleItemCount: Int = 5,
    itemHeight: Dp = 44.dp,
    formatItem: (T) -> String = { it.toString() }
) {
    val coroutineScope = rememberCoroutineScope()
    val halfVisible = visibleItemCount / 2

    VerticalPager(
        state = state,
        pageSize = PageSize.Fixed(itemHeight),
        contentPadding = PaddingValues(vertical = itemHeight * halfVisible),
        modifier = modifier.height(itemHeight * visibleItemCount),
        horizontalAlignment = Alignment.CenterHorizontally,
        beyondViewportPageCount = 2,
        flingBehavior = PagerDefaults.flingBehavior(
            state = state,
            pagerSnapDistance = PagerSnapDistance.atMost(100)
        )
    ) { page ->
        val isSelected = page == state.currentPage
        val distance = kotlin.math.abs(page - state.currentPage)

        val textAlpha = when (distance) {
            0 -> 1f
            1 -> 0.55f
            2 -> 0.28f
            else -> 0.12f
        }

        val fontSize = when (distance) {
            0 -> 19.sp
            1 -> 16.sp
            else -> 14.sp
        }

        val fontStyle = if (distance > 0) FontStyle.Italic else FontStyle.Normal
        val fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal

        val itemIndex = ((page % items.size) + items.size) % items.size
        val item = items[itemIndex]

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .clickable {
                    coroutineScope.launch {
                        state.animateScrollToPage(page)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = formatItem(item),
                fontSize = fontSize,
                fontWeight = fontWeight,
                fontStyle = fontStyle,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = textAlpha),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/**
 * Scrollable drum/wheel picker bottom sheet.
 * Only allows past dates up to Today (no tomorrow/future dates).
 * Restricts time to current or past when Today is selected.
 * Minutes (and hours) rotate infinitely so going past 59 wraps to 00/01.
 * Snaps to current time when the user lets go if the selected time is in the future.
 * Prevents swipe-down dismissal so users can rotate wheels freely.
 */
@Composable
fun DateTimeWheelPickerSheet(
    initialDate: LocalDate,
    initialTime: LocalTime,
    is24Hour: Boolean,
    onConfirm: (LocalDate, LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val now = remember { LocalTime.now() }

    // Dates range: past 60 days up to today (NO FUTURE DATES)
    val dates = remember {
        (-60..0).map { today.plusDays(it.toLong()) }
    }

    val safeInitialDate = remember(initialDate) {
        if (initialDate.isAfter(today)) today else initialDate
    }
    val initialDateIndex = remember(safeInitialDate) {
        val idx = dates.indexOf(safeInitialDate)
        if (idx >= 0) idx else dates.lastIndex
    }

    val safeInitialTime = remember(initialTime, safeInitialDate) {
        if (safeInitialDate >= today && initialTime.isAfter(now)) now else initialTime
    }

    // Minutes: 0..59, cyclic repeating wheel
    val minutes = remember { (0..59).toList() }
    val minutePageCount = remember { minutes.size * WHEEL_CYCLE_COUNT }
    val initialMinutePage = remember(safeInitialTime) {
        (WHEEL_CYCLE_COUNT / 2) * minutes.size + safeInitialTime.minute.coerceIn(0, 59)
    }

    // Hours
    val isPm = safeInitialTime.hour >= 12
    val hours24 = remember { (0..23).toList() }
    val hour24PageCount = remember { hours24.size * WHEEL_CYCLE_COUNT }
    val initialHour24Page = remember(safeInitialTime) {
        (WHEEL_CYCLE_COUNT / 2) * hours24.size + safeInitialTime.hour.coerceIn(0, 23)
    }

    val hours12 = remember { (1..12).toList() }
    val hour12PageCount = remember { hours12.size * WHEEL_CYCLE_COUNT }
    val initialHour12Page = remember(safeInitialTime) {
        val h12 = when (val h = safeInitialTime.hour % 12) {
            0 -> 12
            else -> h
        }
        val idx = hours12.indexOf(h12).coerceAtLeast(0)
        (WHEEL_CYCLE_COUNT / 2) * hours12.size + idx
    }

    // Pager states
    val datePagerState = rememberPagerState(initialPage = initialDateIndex) { dates.size }
    val minutePagerState = rememberPagerState(initialPage = initialMinutePage) { minutePageCount }
    val hour24PagerState = rememberPagerState(initialPage = initialHour24Page) { hour24PageCount }
    val hour12PagerState = rememberPagerState(initialPage = initialHour12Page) { hour12PageCount }
    val amPmPagerState = rememberPagerState(initialPage = if (isPm) 1 else 0) { 2 }

    val isAnyScrollInProgress by remember {
        derivedStateOf {
            datePagerState.isScrollInProgress ||
            minutePagerState.isScrollInProgress ||
            (if (is24Hour) hour24PagerState.isScrollInProgress else (hour12PagerState.isScrollInProgress || amPmPagerState.isScrollInProgress))
        }
    }

    var isSnapping by remember { mutableStateOf(false) }

    // If on Today and the selected time is in the future, when user lets go snap to current time
    LaunchedEffect(Unit) {
        snapshotFlow { isAnyScrollInProgress }
            .collect { scrolling ->
                if (!scrolling && !isSnapping) {
                    val selectedDate = dates[datePagerState.currentPage.coerceIn(dates.indices)]
                    val isToday = !selectedDate.isBefore(today)
                    if (isToday) {
                        val currentNow = LocalTime.now()
                        val selectedMinute = minutes[((minutePagerState.currentPage % minutes.size) + minutes.size) % minutes.size]
                        val selectedHour = if (is24Hour) {
                            hours24[((hour24PagerState.currentPage % hours24.size) + hours24.size) % hours24.size]
                        } else {
                            val h12 = hours12[((hour12PagerState.currentPage % hours12.size) + hours12.size) % hours12.size]
                            val isSelectedPm = amPmPagerState.currentPage == 1
                            when {
                                isSelectedPm && h12 < 12 -> h12 + 12
                                !isSelectedPm && h12 == 12 -> 0
                                else -> h12
                            }
                        }

                        // Also treat 12 AM in the morning (< 12 PM) as future so rotating past 11 to 12 snaps back
                        val isFuture = selectedHour > currentNow.hour ||
                            (selectedHour == currentNow.hour && selectedMinute > currentNow.minute) ||
                            (!is24Hour && amPmPagerState.currentPage == 0 && hours12[((hour12PagerState.currentPage % hours12.size) + hours12.size) % hours12.size] == 12 && currentNow.hour < 12 && currentNow.hour > 0)

                        if (isFuture) {
                            isSnapping = true
                            try {
                                val targetMinutePage = findClosestPageIndex(minutePagerState.currentPage, currentNow.minute, minutes)
                                if (is24Hour) {
                                    val targetHourPage = findClosestPageIndex(hour24PagerState.currentPage, currentNow.hour, hours24)
                                    coroutineScope {
                                        launch { hour24PagerState.animateScrollToPage(targetHourPage) }
                                        launch { minutePagerState.animateScrollToPage(targetMinutePage) }
                                    }
                                } else {
                                    val targetH12 = when (val h = currentNow.hour % 12) {
                                        0 -> 12
                                        else -> h
                                    }
                                    val targetHourPage = findClosestPageIndex(hour12PagerState.currentPage, targetH12, hours12)
                                    val targetAmPm = if (currentNow.hour >= 12) 1 else 0
                                    coroutineScope {
                                        launch { hour12PagerState.animateScrollToPage(targetHourPage) }
                                        launch { amPmPagerState.animateScrollToPage(targetAmPm) }
                                        launch { minutePagerState.animateScrollToPage(targetMinutePage) }
                                    }
                                }
                            } finally {
                                isSnapping = false
                            }
                        }
                    }
                }
            }
    }

    val itemHeight = 44.dp
    val visibleItemCount = 5

    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isVisible = true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visible = isVisible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(durationMillis = 150)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(durationMillis = 150))
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {} // Consume click inside sheet to prevent dismiss
                        ),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 24.dp)
                    ) {
                        // Header with Close 'X' icon
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Drum wheels container
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemHeight * visibleItemCount)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Highlight band across the center row for all columns
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(itemHeight)
                                    .background(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                            )

                            // Wheel columns
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Date Column (bounded up to today)
                                WheelColumn(
                                    items = dates,
                                    state = datePagerState,
                                    formatItem = { formatWheelDate(it, today) },
                                    itemHeight = itemHeight,
                                    visibleItemCount = visibleItemCount,
                                    modifier = Modifier.weight(if (is24Hour) 1.8f else 1.5f)
                                )

                                if (is24Hour) {
                                    // 24-hour hour column (rotating wheel)
                                    WheelColumn(
                                        items = hours24,
                                        state = hour24PagerState,
                                        formatItem = { "%02d".format(it) },
                                        itemHeight = itemHeight,
                                        visibleItemCount = visibleItemCount,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    // 12-hour hour column (rotating wheel)
                                    WheelColumn(
                                        items = hours12,
                                        state = hour12PagerState,
                                        formatItem = { "%d".format(it) },
                                        itemHeight = itemHeight,
                                        visibleItemCount = visibleItemCount,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                }

                                // Minute column (rotating wheel, past 59 goes back to 00/01)
                                WheelColumn(
                                    items = minutes,
                                    state = minutePagerState,
                                    formatItem = { "%02d".format(it) },
                                    itemHeight = itemHeight,
                                    visibleItemCount = visibleItemCount,
                                    modifier = Modifier.weight(if (is24Hour) 1f else 0.9f)
                                )

                                if (!is24Hour) {
                                    // AM / PM Column
                                    val amPmList = remember { listOf("AM", "PM") }
                                    WheelColumn(
                                        items = amPmList,
                                        state = amPmPagerState,
                                        formatItem = { it },
                                        itemHeight = itemHeight,
                                        visibleItemCount = visibleItemCount,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                }
                            }

                            // Top & Bottom gradient overlay for 3D drum fade effect
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(itemHeight * 1.5f)
                                    .align(Alignment.TopCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.surface,
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(itemHeight * 1.5f)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                MaterialTheme.colorScheme.surface
                                            )
                                        )
                                    )
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Primary Update Button
                        Button(
                            onClick = {
                                val selectedDate = dates[datePagerState.currentPage.coerceIn(dates.indices)]
                                val selectedMinute = minutes[((minutePagerState.currentPage % minutes.size) + minutes.size) % minutes.size]
                                val selectedHour = if (is24Hour) {
                                    hours24[((hour24PagerState.currentPage % hours24.size) + hours24.size) % hours24.size]
                                } else {
                                    val h12 = hours12[((hour12PagerState.currentPage % hours12.size) + hours12.size) % hours12.size]
                                    val isSelectedPm = amPmPagerState.currentPage == 1
                                    when {
                                        isSelectedPm && h12 < 12 -> h12 + 12
                                        !isSelectedPm && h12 == 12 -> 0
                                        else -> h12
                                    }
                                }

                                val currentNow = LocalTime.now()
                                val candidateTime = LocalTime.of(selectedHour.coerceIn(0, 23), selectedMinute.coerceIn(0, 59))

                                // User can only log current time and time past
                                val finalTime = if (selectedDate >= today && candidateTime.isAfter(currentNow)) {
                                    currentNow
                                } else {
                                    candidateTime
                                }

                                onConfirm(selectedDate, finalTime)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                                .height(52.dp),
                            shape = RoundedCornerShape(26.dp)
                        ) {
                            Text(
                                text = "Update time",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Format relative dates for the wheel picker:
 * - "Today"
 * - "Yesterday"
 * - "Mon 12 Oct"
 */
private fun formatWheelDate(date: LocalDate, today: LocalDate = LocalDate.now()): String {
    val diff = ChronoUnit.DAYS.between(date, today)
    return when (diff) {
        0L -> "Today"
        1L -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE d MMM"))
    }
}
