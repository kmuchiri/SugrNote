package com.example.sugrnote.ui.insights

import com.example.sugrnote.data.local.GlucoseEntry
import com.example.sugrnote.data.settings.UserPreferences
import com.example.sugrnote.domain.model.ExerciseTiming
import com.example.sugrnote.domain.model.InsulinType
import com.example.sugrnote.domain.model.Period
import com.example.sugrnote.ui.overview.StatsPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class InsightsCalculatorTest {

    @Test
    fun `empty entries produce empty insights state`() {
        val state = InsightsCalculator.buildState(
            entries = emptyList(),
            period = StatsPeriod.DAYS_14,
            prefs = UserPreferences(),
            latestLabHbA1c = null
        )

        assertEquals(0, state.metrics.count)
        assertNull(state.metrics.estimatedHbA1c)
        assertNull(state.postMealDeltaMgDl)
        assertNull(state.insulin.dailyTotalUnits)
        assertNull(state.nutritionActivity.dailyCarbsGrams)
        assertEquals(0, state.nutritionActivity.exerciseSessionsCount)
    }

    @Test
    fun `computes mealtime averages, post-meal delta, insulin split, and activity`() {
        val prefs = UserPreferences(lowThresholdMgDl = 70f, highThresholdMgDl = 180f)
        val entries = listOf(
            GlucoseEntry(
                id = 1,
                glucoseMgDl = 100f,
                dateTime = 1_000L,
                period = Period.FASTING,
                insulinType = InsulinType.LONG_ACTING,
                longActingUnits = 12f
            ),
            GlucoseEntry(
                id = 2,
                glucoseMgDl = 110f,
                dateTime = 2_000L,
                period = Period.BEFORE_BREAKFAST,
                insulinType = InsulinType.SHORT_ACTING,
                shortActingUnits = 6f,
                hasFood = true,
                carbAmount = 40f
            ),
            GlucoseEntry(
                id = 3,
                glucoseMgDl = 160f,
                dateTime = 3_000L,
                period = Period.AFTER_BREAKFAST,
                exerciseTiming = ExerciseTiming.BEFORE_EXERCISE,
                exerciseDuration = 30
            ),
            GlucoseEntry(
                id = 4,
                glucoseMgDl = 120f,
                dateTime = 4_000L,
                period = Period.RANDOM,
                exerciseTiming = ExerciseTiming.AFTER_EXERCISE,
                insulinType = InsulinType.SHORT_ACTING,
                shortActingUnits = 6f,
                hasFood = true,
                carbAmount = 20f
            )
        )

        val state = InsightsCalculator.buildState(
            entries = entries,
            period = StatsPeriod.HOURS_24,
            prefs = prefs,
            latestLabHbA1c = null
        )

        assertEquals(4, state.metrics.count)
        assertEquals(4, state.metrics.inRangeCount)
        assertNotNull(state.metrics.estimatedHbA1c)
        assertEquals(50f, state.postMealDeltaMgDl!!, 0.01f)

        // 12u long + 12u short = 24u total -> 50% / 50%
        assertEquals(24f, state.insulin.dailyTotalUnits!!, 0.01f)
        assertEquals(50f, state.insulin.longPercent!!, 0.01f)
        assertEquals(50f, state.insulin.shortPercent!!, 0.01f)
        assertEquals(3, state.insulin.totalInjections)

        // Carbs & Exercise
        assertEquals(60f, state.nutritionActivity.dailyCarbsGrams!!, 0.01f)
        assertEquals(2, state.nutritionActivity.mealsLoggedCount)
        assertEquals(2, state.nutritionActivity.exerciseSessionsCount)
        assertEquals(30, state.nutritionActivity.totalExerciseMinutes)
        assertEquals(160f, state.nutritionActivity.beforeExerciseAvgMgDl!!, 0.01f)
        assertEquals(120f, state.nutritionActivity.afterExerciseAvgMgDl!!, 0.01f)
    }
}
