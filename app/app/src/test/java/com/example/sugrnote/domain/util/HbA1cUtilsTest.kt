package com.example.sugrnote.domain.util

import com.example.sugrnote.data.local.HbA1cTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HbA1cUtilsTest {

    @Test
    fun validatePercentage_acceptsValidValues() {
        assertEquals(
            HbA1cUtils.PercentageValidationResult.Valid(6.5f),
            HbA1cUtils.validatePercentage("6.5")
        )
        assertEquals(
            HbA1cUtils.PercentageValidationResult.Valid(7.0f),
            HbA1cUtils.validatePercentage("7")
        )
        assertEquals(
            HbA1cUtils.PercentageValidationResult.Valid(5.8f),
            HbA1cUtils.validatePercentage(" 5.8 ")
        )
        assertEquals(
            HbA1cUtils.PercentageValidationResult.Valid(6.4f),
            HbA1cUtils.validatePercentage("6,4")
        )
        assertEquals(
            HbA1cUtils.PercentageValidationResult.Valid(2.0f),
            HbA1cUtils.validatePercentage("2.0")
        )
        assertEquals(
            HbA1cUtils.PercentageValidationResult.Valid(25.0f),
            HbA1cUtils.validatePercentage("25.0")
        )
    }

    @Test
    fun validatePercentage_rejectsInvalidAndOutOfRangeValues() {
        val invalidInputs = listOf(
            "",
            "   ",
            "abc",
            "-1",
            "0",
            "1.9",
            "25.1",
            "NaN",
            "Infinity"
        )
        for (input in invalidInputs) {
            val result = HbA1cUtils.validatePercentage(input)
            assertTrue(
                "Expected '$input' to be invalid",
                result is HbA1cUtils.PercentageValidationResult.Invalid
            )
        }
    }

    @Test
    fun isValidDateTaken_allowsPastAndTodayRejectsFuture() {
        val today = LocalDate.of(2026, 12, 2)
        assertTrue(HbA1cUtils.isValidDateTaken(today.minusDays(90), today))
        assertTrue(HbA1cUtils.isValidDateTaken(today, today))
        assertFalse(HbA1cUtils.isValidDateTaken(today.plusDays(1), today))
    }

    @Test
    fun formatHelpers_formatWithSingleDecimalPlace() {
        assertEquals("6.5%", HbA1cUtils.formatPercentage(6.5f))
        assertEquals("7.0%", HbA1cUtils.formatPercentage(7f))
        assertEquals("6.5", HbA1cUtils.formatInputValue(6.5f))
        assertEquals("7.0", HbA1cUtils.formatInputValue(7f))
    }

    @Test
    fun utcDateRoundTrip_preservesExactCalendarDates() {
        val dates = listOf(
            LocalDate.of(2024, 2, 29),
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 12, 31),
            LocalDate.now()
        )
        for (date in dates) {
            val millis = HbA1cUtils.localDateToUtcMillis(date)
            assertEquals(date, HbA1cUtils.utcMillisToLocalDate(millis))
        }
    }

    @Test
    fun hba1cTest_toLocalDate_matchesEpochDay() {
        val expected = LocalDate.of(2026, 10, 15)
        val test = HbA1cTest(id = 1L, percentage = 6.4f, dateTakenEpochDay = expected.toEpochDay())
        assertEquals(expected, test.toLocalDate())
    }

    @Test
    fun estimateAverageGlucoseMgDl_usesAdagFormula() {
        // 28.7 * 6.0 - 46.7 = 125.5
        assertEquals(125.5f, HbA1cUtils.estimateAverageGlucoseMgDl(6.0f), 0.01f)
        // 28.7 * 7.0 - 46.7 = 154.2
        assertEquals(154.2f, HbA1cUtils.estimateAverageGlucoseMgDl(7.0f), 0.01f)
        // Clamps negative values to 0
        assertEquals(0f, HbA1cUtils.estimateAverageGlucoseMgDl(1.0f), 0.01f)
    }

    @Test
    fun estimateA1cPercentage_invertsAdagFormula() {
        // (125.5 + 46.7) / 28.7 = 6.0
        assertEquals(6.0f, HbA1cUtils.estimateA1cPercentage(125.5f), 0.01f)
        // (154.2 + 46.7) / 28.7 = 7.0
        assertEquals(7.0f, HbA1cUtils.estimateA1cPercentage(154.2f), 0.01f)
    }

    @Test
    fun percentageToMmolMol_usesIfccFormula() {
        assertEquals(31, HbA1cUtils.percentageToMmolMol(5.0f))
        assertEquals(42, HbA1cUtils.percentageToMmolMol(6.0f))
        assertEquals(48, HbA1cUtils.percentageToMmolMol(6.5f))
        assertEquals(53, HbA1cUtils.percentageToMmolMol(7.0f))
        assertEquals(64, HbA1cUtils.percentageToMmolMol(8.0f))
        assertEquals(0, HbA1cUtils.percentageToMmolMol(1.0f))
        assertEquals("48 mmol/mol", HbA1cUtils.formatMmolMol(6.5f))
    }
}
