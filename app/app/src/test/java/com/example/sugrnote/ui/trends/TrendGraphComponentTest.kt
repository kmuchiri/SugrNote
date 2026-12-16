package com.example.sugrnote.ui.trends

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrendGraphComponentTest {

    @Test
    fun `extractAggregatedPlotPoints keeps single-count buckets on graph but excludes them from connected line`() {
        val buckets = MutableList<BucketData?>(24) { null }
        buckets[2] = BucketData(value = 100f, count = 3)
        buckets[6] = BucketData(value = 150f, count = 1)
        buckets[10] = BucketData(value = 120f, count = 2)

        val (allPoints, connectedPoints) = extractAggregatedPlotPoints(
            buckets = buckets,
            bucketCount = 25,
            xPadding = 10f,
            bucketWidth = 10f,
            graphHeight = 200f,
            yMin = 50f,
            yRange = 200f
        )

        assertEquals(3, allPoints.size)
        assertFalse(allPoints[0].isSinglePoint)
        assertTrue(allPoints[1].isSinglePoint)
        assertFalse(allPoints[2].isSinglePoint)

        // Only buckets with count > 1 should be connected
        assertEquals(2, connectedPoints.size)
        assertEquals(allPoints[0].offset, connectedPoints[0])
        assertEquals(allPoints[2].offset, connectedPoints[1])
    }

    @Test
    fun `extractAggregatedPlotPoints produces no connected points when all buckets have count 1`() {
        val buckets = MutableList<BucketData?>(24) { null }
        buckets[0] = BucketData(value = 110f, count = 1)
        buckets[8] = BucketData(value = 130f, count = 1)
        buckets[16] = BucketData(value = 95f, count = 1)

        val (allPoints, connectedPoints) = extractAggregatedPlotPoints(
            buckets = buckets,
            bucketCount = 25,
            xPadding = 0f,
            bucketWidth = 10f,
            graphHeight = 200f,
            yMin = 50f,
            yRange = 200f
        )

        // Hour 0 wraps around to index 24, so 4 plotted dots total
        assertEquals(4, allPoints.size)
        assertTrue(allPoints.all { it.isSinglePoint })
        assertTrue(connectedPoints.isEmpty())
    }

    @Test
    fun `computeMonotoneCubicSegments returns empty for fewer than two points`() {
        assertTrue(computeMonotoneCubicSegments(emptyList()).isEmpty())
        assertTrue(computeMonotoneCubicSegments(listOf(Offset(10f, 20f))).isEmpty())
    }

    @Test
    fun `computeMonotoneCubicSegments flattens tangent at local extremum without overshoot`() {
        val points = listOf(
            Offset(0f, 100f),
            Offset(50f, 20f),
            Offset(100f, 100f)
        )

        val segments = computeMonotoneCubicSegments(points)
        assertEquals(2, segments.size)

        // At the peak (50, 20), incoming control2.y and outgoing control1.y should both equal 20 (horizontal tangent)
        assertEquals(20f, segments[0].control2.y, 0.001f)
        assertEquals(20f, segments[1].control1.y, 0.001f)
        assertEquals(points[1], segments[0].end)
        assertEquals(points[2], segments[1].end)
    }

    @Test
    fun `computeMonotoneCubicSegments handles duplicate x coordinates without NaN`() {
        val points = listOf(
            Offset(10f, 100f),
            Offset(10f, 150f),
            Offset(40f, 120f)
        )

        val segments = computeMonotoneCubicSegments(points)
        assertEquals(2, segments.size)
        segments.forEach { seg ->
            assertFalse(seg.control1.x.isNaN())
            assertFalse(seg.control1.y.isNaN())
            assertFalse(seg.control2.x.isNaN())
            assertFalse(seg.control2.y.isNaN())
        }
    }
}
