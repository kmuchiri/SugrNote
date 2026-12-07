package com.example.sugrnote.ui.entry

import org.junit.Assert.assertEquals
import org.junit.Test

class WheelPickerTest {

    @Test
    fun testFindClosestPageIndex_minutesForwardWrap() {
        val minutes = (0..59).toList()
        // At minute 59 (page 60059), target minute is 1
        // Closest path is forward +2 to 60061 (which is 1), rather than -58 backwards
        val result = findClosestPageIndex(60059, 1, minutes)
        assertEquals(60061, result)
        assertEquals(1, minutes[result % minutes.size])
    }

    @Test
    fun testFindClosestPageIndex_minutesBackwardWrap() {
        val minutes = (0..59).toList()
        // At minute 1 (page 60001), target minute is 59
        // Closest path is backward -2 to 59999 (which is 59), rather than +58 forward
        val result = findClosestPageIndex(60001, 59, minutes)
        assertEquals(59999, result)
        assertEquals(59, minutes[result % minutes.size])
    }

    @Test
    fun testFindClosestPageIndex_minutesDirectSteps() {
        val minutes = (0..59).toList()
        // At minute 15, target 10 -> -5
        val resultBack = findClosestPageIndex(60015, 10, minutes)
        assertEquals(60010, resultBack)
        assertEquals(10, minutes[resultBack % minutes.size])

        // At minute 10, target 15 -> +5
        val resultFwd = findClosestPageIndex(60010, 15, minutes)
        assertEquals(60015, resultFwd)
        assertEquals(15, minutes[resultFwd % minutes.size])

        // At minute 14, target 14 -> 0
        val resultSame = findClosestPageIndex(60014, 14, minutes)
        assertEquals(60014, resultSame)
        assertEquals(14, minutes[resultSame % minutes.size])
    }

    @Test
    fun testFindClosestPageIndex_hours12Wrap() {
        val hours12 = (1..12).toList()
        // At hour 12 (index 11, page 12011), target hour is 1 (index 0)
        // Shortest diff is +1 page (to 12012)
        val result = findClosestPageIndex(12011, 1, hours12)
        assertEquals(12012, result)
        assertEquals(1, hours12[result % hours12.size])

        // At hour 1 (index 0, page 12000), target hour is 12 (index 11)
        // Shortest diff is -1 page (to 11999)
        val resultBack = findClosestPageIndex(12000, 12, hours12)
        assertEquals(11999, resultBack)
        assertEquals(12, hours12[resultBack % hours12.size])
    }

    @Test
    fun testFindClosestPageIndex_hours24Wrap() {
        val hours24 = (0..23).toList()
        // At hour 23 (page 24023), target is 0 -> +1 to 24024
        val result = findClosestPageIndex(24023, 0, hours24)
        assertEquals(24024, result)
        assertEquals(0, hours24[result % hours24.size])

        // At hour 0 (page 24000), target is 23 -> -1 to 23999
        val resultBack = findClosestPageIndex(24000, 23, hours24)
        assertEquals(23999, resultBack)
        assertEquals(23, hours24[resultBack % hours24.size])
    }
}
