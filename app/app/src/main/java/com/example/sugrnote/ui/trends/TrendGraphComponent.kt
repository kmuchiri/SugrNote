package com.example.sugrnote.ui.trends

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.example.sugrnote.data.settings.UserPreferences
import com.example.sugrnote.domain.model.GlucoseUnit
import com.example.sugrnote.domain.util.GlucoseUnitConverter
import com.example.sugrnote.ui.theme.StatusHigh
import com.example.sugrnote.ui.theme.StatusLow
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.hypot

internal data class CubicSegment(
    val control1: Offset,
    val control2: Offset,
    val end: Offset
)

/**
 * Computes Fritsch-Carlson monotone cubic Hermite spline segments for a list of points
 * ordered by non-decreasing x. Produces smooth C1 curves that never overshoot local extrema.
 */
internal fun computeMonotoneCubicSegments(points: List<Offset>): List<CubicSegment> {
    val n = points.size
    if (n < 2) return emptyList()

    val dx = FloatArray(n - 1)
    val dy = FloatArray(n - 1)
    val secants = FloatArray(n - 1)

    for (i in 0 until n - 1) {
        dx[i] = points[i + 1].x - points[i].x
        dy[i] = points[i + 1].y - points[i].y
        secants[i] = if (dx[i] != 0f) dy[i] / dx[i] else 0f
    }

    val tangents = FloatArray(n)
    tangents[0] = secants[0]
    tangents[n - 1] = secants[n - 2]

    for (i in 1 until n - 1) {
        val dPrev = secants[i - 1]
        val dNext = secants[i]
        if (dPrev * dNext <= 0f || dx[i - 1] == 0f || dx[i] == 0f) {
            tangents[i] = 0f
        } else {
            val w1 = 2f * dx[i] + dx[i - 1]
            val w2 = dx[i] + 2f * dx[i - 1]
            tangents[i] = (w1 + w2) / (w1 / dPrev + w2 / dNext)
        }
    }

    for (i in 0 until n - 1) {
        val delta = secants[i]
        if (delta == 0f) {
            tangents[i] = 0f
            tangents[i + 1] = 0f
        } else {
            val alpha = tangents[i] / delta
            val beta = tangents[i + 1] / delta
            val magnitude = hypot(alpha.toDouble(), beta.toDouble()).toFloat()
            if (magnitude > 3f) {
                val tau = 3f / magnitude
                tangents[i] = tau * alpha * delta
                tangents[i + 1] = tau * beta * delta
            }
        }
    }

    return List(n - 1) { i ->
        val p0 = points[i]
        val p1 = points[i + 1]
        val thirdDx = dx[i] / 3f
        CubicSegment(
            control1 = Offset(p0.x + thirdDx, p0.y + tangents[i] * thirdDx),
            control2 = Offset(p1.x - thirdDx, p1.y - tangents[i + 1] * thirdDx),
            end = p1
        )
    }
}

internal fun buildCurvedPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    computeMonotoneCubicSegments(points).forEach { segment ->
        path.cubicTo(
            segment.control1.x,
            segment.control1.y,
            segment.control2.x,
            segment.control2.y,
            segment.end.x,
            segment.end.y
        )
    }
    return path
}

internal data class PlottedBucketPoint(
    val offset: Offset,
    val isSinglePoint: Boolean
)

/**
 * Separates aggregated buckets into all plotted points (including count == 1)
 * and connected line points (excluding count == 1 so single-reading buckets are
 * shown on the graph without being connected by the trend line).
 */
internal fun extractAggregatedPlotPoints(
    buckets: List<BucketData?>,
    bucketCount: Int,
    xPadding: Float,
    bucketWidth: Float,
    graphHeight: Float,
    yMin: Float,
    yRange: Float
): Pair<List<PlottedBucketPoint>, List<Offset>> {
    val displayData = buckets.toMutableList()
    if (displayData.isNotEmpty()) {
        displayData.add(displayData.first())
    }
    val allPoints = mutableListOf<PlottedBucketPoint>()
    val connectedPoints = mutableListOf<Offset>()

    for (i in 0 until bucketCount) {
        val bucket = displayData.getOrNull(i)
        if (bucket != null) {
            val xPos = xPadding + (i * bucketWidth)
            val yPos = graphHeight - ((bucket.value - yMin) / yRange * graphHeight)
            val offset = Offset(xPos, yPos)
            val isSinglePoint = bucket.count == 1
            allPoints.add(PlottedBucketPoint(offset = offset, isSinglePoint = isSinglePoint))
            if (!isSinglePoint) {
                connectedPoints.add(offset)
            }
        }
    }
    return allPoints to connectedPoints
}

@Composable
fun TrendsGraph(
    data: TrendsData,
    prefs: UserPreferences,
    color: Color
) {
    val lowThreshold = GlucoseUnitConverter.toDisplayValue(prefs.lowThresholdMgDl.toFloat(), prefs.glucoseUnit)
    val highThreshold = GlucoseUnitConverter.toDisplayValue(prefs.highThresholdMgDl.toFloat(), prefs.glucoseUnit)

    val (dataMax, dataMin) = when (data) {
        is TrendsData.Aggregated -> {
            val max = data.buckets.filterNotNull().maxOfOrNull { it.value } ?: highThreshold
            val min = data.buckets.filterNotNull().minOfOrNull { it.value } ?: lowThreshold
            Pair(max, min)
        }
        is TrendsData.Raw -> {
            val max = data.entries.maxOfOrNull {
                GlucoseUnitConverter.toDisplayValue(it.glucoseMgDl.toFloat(), prefs.glucoseUnit)
            } ?: highThreshold
            val min = data.entries.minOfOrNull {
                GlucoseUnitConverter.toDisplayValue(it.glucoseMgDl.toFloat(), prefs.glucoseUnit)
            } ?: lowThreshold
            Pair(max, min)
        }
    }

    val yMax = maxOf(dataMax, highThreshold) * 1.2f
    val yMin = minOf(dataMin, lowThreshold) * 0.8f
    val yRange = if (yMax == yMin) 100f else (yMax - yMin)

    val xLabelPaint = android.graphics.Paint().apply {
        textSize = 35f
        this.color = android.graphics.Color.DKGRAY
        textAlign = android.graphics.Paint.Align.CENTER
    }

    val yLabelPaint = android.graphics.Paint().apply {
        textSize = 35f
        this.color = android.graphics.Color.DKGRAY
        textAlign = android.graphics.Paint.Align.LEFT
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        val rightPadding = 140f
        val yPadding = 80f
        val xPadding = 10f

        val graphWidth = width - xPadding - rightPadding
        val graphHeight = height - yPadding

        // 1. Draw High and Low Threshold lines
        val yPosHigh = graphHeight - ((highThreshold - yMin) / yRange * graphHeight)
        val yPosLow = graphHeight - ((lowThreshold - yMin) / yRange * graphHeight)

        drawLine(
            color = StatusHigh,
            start = Offset(xPadding, yPosHigh),
            end = Offset(xPadding + graphWidth, yPosHigh),
            strokeWidth = 3f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
        )

        drawLine(
            color = StatusLow,
            start = Offset(xPadding, yPosLow),
            end = Offset(xPadding + graphWidth, yPosLow),
            strokeWidth = 3f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
        )

        // 2. Draw Y-axis labels and horizontal grid lines
        val ySteps = 5
        for (i in 0..ySteps) {
            val yValue = yMin + (yRange * i / ySteps)
            val yPos = graphHeight - (i.toFloat() / ySteps * graphHeight)

            val formatStr = if (prefs.glucoseUnit == GlucoseUnit.MG_DL) "%.0f" else "%.1f"

            drawContext.canvas.nativeCanvas.drawText(
                String.format(Locale.getDefault(), formatStr, yValue),
                width - rightPadding + 20f,
                yPos + 12f,
                yLabelPaint
            )

            drawLine(
                color = Color.LightGray.copy(alpha = 0.5f),
                start = Offset(xPadding, yPos),
                end = Offset(xPadding + graphWidth, yPos),
                strokeWidth = 2f
            )
        }

        drawLine(
            color = Color.Gray.copy(alpha = 0.5f),
            start = Offset(xPadding + graphWidth, 0f),
            end = Offset(xPadding + graphWidth, graphHeight),
            strokeWidth = 2f
        )

        drawLine(
            color = Color.Gray.copy(alpha = 0.5f),
            start = Offset(xPadding, graphHeight),
            end = Offset(xPadding + graphWidth, graphHeight),
            strokeWidth = 2f
        )

        val lineStroke = Stroke(
            width = 5f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        if (data is TrendsData.Aggregated) {
            val buckets = 25
            val bucketWidth = graphWidth / (buckets - 1)

            for (i in 0 until buckets) {
                val xPos = xPadding + (i * bucketWidth)
                val hour = i
                drawLine(
                    color = Color.Gray,
                    start = Offset(xPos, graphHeight),
                    end = Offset(xPos, graphHeight + 15f),
                    strokeWidth = 2f
                )
                if (hour % 4 == 0) {
                    if (prefs.is24HourClock) {
                        drawContext.canvas.nativeCanvas.drawText(
                            String.format(Locale.getDefault(), "%02dH", hour),
                            xPos, graphHeight + 50f, xLabelPaint
                        )
                    } else {
                        val amPm = if (hour < 12) "AM" else "PM"
                        val displayHour = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
                        drawContext.canvas.nativeCanvas.drawText(displayHour.toString(), xPos, graphHeight + 40f, xLabelPaint)
                        drawContext.canvas.nativeCanvas.drawText(amPm, xPos, graphHeight + 75f, xLabelPaint)
                    }
                }
            }

            val (allPoints, connectedPoints) = extractAggregatedPlotPoints(
                buckets = data.buckets,
                bucketCount = buckets,
                xPadding = xPadding,
                bucketWidth = bucketWidth,
                graphHeight = graphHeight,
                yMin = yMin,
                yRange = yRange
            )

            if (connectedPoints.size >= 2) {
                val path = buildCurvedPath(connectedPoints)
                drawPath(path = path, color = color, style = lineStroke)
            }

            allPoints.forEach { point ->
                val pointColor = if (point.isSinglePoint) Color.LightGray else color
                drawCircle(color = pointColor, radius = 6f, center = point.offset)
            }
        } else if (data is TrendsData.Raw) {
            val zoneId = ZoneId.systemDefault()
            val nowMillis = System.currentTimeMillis()
            val upcomingHourZoned = Instant.ofEpochMilli(nowMillis)
                .atZone(zoneId)
                .truncatedTo(ChronoUnit.HOURS)
                .plusHours(1)
            val endMillis = upcomingHourZoned.toInstant().toEpochMilli()
            val startMillis = upcomingHourZoned.minusHours(24).toInstant().toEpochMilli()
            val timeSpan = endMillis - startMillis

            for (h in 0..24) {
                val hourMillis = startMillis + (h * 60 * 60 * 1000L)
                val xPos = xPadding + ((hourMillis - startMillis).toFloat() / timeSpan) * graphWidth

                drawLine(
                    color = Color.Gray,
                    start = Offset(xPos, graphHeight),
                    end = Offset(xPos, graphHeight + 15f),
                    strokeWidth = 2f
                )

                if (h % 4 == 0 || h == 24) {
                    if (h == 24) {
                        drawContext.canvas.nativeCanvas.drawText("Now", xPos, graphHeight + 50f, xLabelPaint)
                    } else {
                        val tickZoned = Instant.ofEpochMilli(hourMillis).atZone(zoneId)
                        val hour = tickZoned.hour
                        if (prefs.is24HourClock) {
                            drawContext.canvas.nativeCanvas.drawText(
                                String.format(Locale.getDefault(), "%02dH", hour),
                                xPos, graphHeight + 50f, xLabelPaint
                            )
                        } else {
                            val amPm = if (hour < 12) "AM" else "PM"
                            val displayHour = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
                            drawContext.canvas.nativeCanvas.drawText(displayHour.toString(), xPos, graphHeight + 40f, xLabelPaint)
                            drawContext.canvas.nativeCanvas.drawText(amPm, xPos, graphHeight + 75f, xLabelPaint)
                        }
                    }
                }
            }

            val rawPoints = mutableListOf<Offset>()
            val sortedEntries = data.entries.sortedBy { it.dateTime }

            for (entry in sortedEntries) {
                if (entry.dateTime in startMillis..endMillis) {
                    val xPos = xPadding + ((entry.dateTime - startMillis).toFloat() / timeSpan) * graphWidth
                    val value = GlucoseUnitConverter.toDisplayValue(entry.glucoseMgDl.toFloat(), prefs.glucoseUnit)
                    val yPos = graphHeight - ((value - yMin) / yRange * graphHeight)
                    rawPoints.add(Offset(xPos, yPos))
                }
            }

            if (rawPoints.size >= 2) {
                val path = buildCurvedPath(rawPoints)
                drawPath(path = path, color = color, style = lineStroke)
            }

            rawPoints.forEach { center ->
                drawCircle(color = color, radius = 6f, center = center)
            }
        }
    }
}
