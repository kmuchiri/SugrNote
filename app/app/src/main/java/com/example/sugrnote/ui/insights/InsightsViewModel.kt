package com.example.sugrnote.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sugrnote.data.local.GlucoseEntry
import com.example.sugrnote.data.local.HbA1cTest
import com.example.sugrnote.data.repository.GlucoseRepository
import com.example.sugrnote.data.repository.HbA1cRepository
import com.example.sugrnote.data.settings.SettingsRepository
import com.example.sugrnote.data.settings.UserPreferences
import com.example.sugrnote.domain.export.ExportDataCalculator
import com.example.sugrnote.domain.export.GlucoseMetricSummary
import com.example.sugrnote.domain.export.TirThresholdLabels
import com.example.sugrnote.domain.model.ExerciseTiming
import com.example.sugrnote.domain.model.Period
import com.example.sugrnote.ui.overview.StatsPeriod
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class MealBucketStat(
    val label: String,
    val averageMgDl: Float?,
    val count: Int
)

data class InsulinInsights(
    val dailyTotalUnits: Float?,
    val dailyLongUnits: Float?,
    val dailyShortUnits: Float?,
    val longPercent: Float?,
    val shortPercent: Float?,
    val totalInjections: Int,
    val injectionsPerDay: Float
)

data class NutritionActivityInsights(
    val dailyCarbsGrams: Float?,
    val totalCarbsGrams: Float,
    val mealsLoggedCount: Int,
    val exerciseSessionsCount: Int,
    val totalExerciseMinutes: Int,
    val beforeExerciseAvgMgDl: Float?,
    val afterExerciseAvgMgDl: Float?
)

data class InsightsUiState(
    val selectedPeriod: StatsPeriod = StatsPeriod.DAYS_14,
    val prefs: UserPreferences = UserPreferences(),
    val metrics: GlucoseMetricSummary = ExportDataCalculator.computeMetrics(emptyList(), 70f, 180f),
    val tirLabels: TirThresholdLabels = ExportDataCalculator.buildTirLabels(UserPreferences()),
    val readingsPerDay: Float = 0f,
    val latestLabHbA1c: HbA1cTest? = null,
    val mealBuckets: List<MealBucketStat> = emptyList(),
    val postMealDeltaMgDl: Float? = null,
    val insulin: InsulinInsights = InsulinInsights(null, null, null, null, null, 0, 0f),
    val nutritionActivity: NutritionActivityInsights = NutritionActivityInsights(
        dailyCarbsGrams = null,
        totalCarbsGrams = 0f,
        mealsLoggedCount = 0,
        exerciseSessionsCount = 0,
        totalExerciseMinutes = 0,
        beforeExerciseAvgMgDl = null,
        afterExerciseAvgMgDl = null
    )
)

object InsightsCalculator {
    fun buildState(
        entries: List<GlucoseEntry>,
        period: StatsPeriod,
        prefs: UserPreferences,
        latestLabHbA1c: HbA1cTest?
    ): InsightsUiState {
        val days = period.daysBack.coerceAtLeast(1)
        val metrics = ExportDataCalculator.computeMetrics(
            entries = entries,
            lowThresh = prefs.lowThresholdMgDl,
            highThresh = prefs.highThresholdMgDl
        )
        val tirLabels = ExportDataCalculator.buildTirLabels(prefs)

        // Meal buckets
        val fasting = entries.filter { it.period == Period.FASTING }
        val beforeMeal = entries.filter {
            it.period == Period.BEFORE_BREAKFAST ||
                it.period == Period.BEFORE_LUNCH ||
                it.period == Period.BEFORE_DINNER ||
                it.period == Period.BEFORE_SNACK
        }
        val afterMeal = entries.filter {
            it.period == Period.AFTER_BREAKFAST ||
                it.period == Period.AFTER_LUNCH ||
                it.period == Period.AFTER_DINNER ||
                it.period == Period.AFTER_SNACK
        }
        val beforeSleep = entries.filter { it.period == Period.BEFORE_SLEEP }
        val random = entries.filter { it.period == Period.RANDOM }

        fun avgOrNull(list: List<GlucoseEntry>): Float? =
            if (list.isNotEmpty()) list.map { it.glucoseMgDl }.average().toFloat() else null

        val beforeMealAvg = avgOrNull(beforeMeal)
        val afterMealAvg = avgOrNull(afterMeal)
        val postMealDelta = if (beforeMealAvg != null && afterMealAvg != null) {
            afterMealAvg - beforeMealAvg
        } else {
            null
        }

        val mealBuckets = listOf(
            MealBucketStat("Fasting", avgOrNull(fasting), fasting.size),
            MealBucketStat("Before Meal", beforeMealAvg, beforeMeal.size),
            MealBucketStat("After Meal", afterMealAvg, afterMeal.size),
            MealBucketStat("Before Sleep", avgOrNull(beforeSleep), beforeSleep.size),
            MealBucketStat("Random", avgOrNull(random), random.size)
        )

        // Insulin
        val totalLong = entries.sumOf { (it.longActingUnits?.toDouble() ?: 0.0) }.toFloat()
        val totalShort = entries.sumOf { (it.shortActingUnits?.toDouble() ?: 0.0) }.toFloat()
        val totalInsulin = totalLong + totalShort
        val totalInjections =
            entries.count { it.longActingUnits != null } + entries.count { it.shortActingUnits != null }

        val insulin = if (totalInjections > 0 || totalInsulin > 0f) {
            InsulinInsights(
                dailyTotalUnits = totalInsulin / days,
                dailyLongUnits = totalLong / days,
                dailyShortUnits = totalShort / days,
                longPercent = if (totalInsulin > 0f) (totalLong / totalInsulin) * 100f else null,
                shortPercent = if (totalInsulin > 0f) (totalShort / totalInsulin) * 100f else null,
                totalInjections = totalInjections,
                injectionsPerDay = totalInjections.toFloat() / days
            )
        } else {
            InsulinInsights(null, null, null, null, null, 0, 0f)
        }

        // Nutrition & Activity
        val carbEntries = entries.mapNotNull { it.carbAmount }
        val totalCarbs = carbEntries.sum()
        val mealsLogged = entries.count { it.hasFood }
        val beforeEx = entries.filter { it.exerciseTiming == ExerciseTiming.BEFORE_EXERCISE }
        val afterEx = entries.filter { it.exerciseTiming == ExerciseTiming.AFTER_EXERCISE }
        val exerciseSessions = beforeEx.size + afterEx.size
        val totalExerciseMins = entries.mapNotNull { it.exerciseDuration }.sum()

        val nutritionActivity = NutritionActivityInsights(
            dailyCarbsGrams = if (carbEntries.isNotEmpty()) totalCarbs / days else null,
            totalCarbsGrams = totalCarbs,
            mealsLoggedCount = mealsLogged,
            exerciseSessionsCount = exerciseSessions,
            totalExerciseMinutes = totalExerciseMins,
            beforeExerciseAvgMgDl = avgOrNull(beforeEx),
            afterExerciseAvgMgDl = avgOrNull(afterEx)
        )

        return InsightsUiState(
            selectedPeriod = period,
            prefs = prefs,
            metrics = metrics,
            tirLabels = tirLabels,
            readingsPerDay = entries.size.toFloat() / days,
            latestLabHbA1c = latestLabHbA1c,
            mealBuckets = mealBuckets,
            postMealDeltaMgDl = postMealDelta,
            insulin = insulin,
            nutritionActivity = nutritionActivity
        )
    }
}

class InsightsViewModel(
    private val glucoseRepository: GlucoseRepository,
    hbA1cRepository: HbA1cRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val _selectedPeriod = MutableStateFlow(StatsPeriod.DAYS_14)
    val selectedPeriod: StateFlow<StatsPeriod> = _selectedPeriod

    @OptIn(ExperimentalCoroutinesApi::class)
    private val entriesFlow = _selectedPeriod.flatMapLatest { period ->
        val sinceMillis = System.currentTimeMillis() - period.daysBack * 24L * 60L * 60L * 1000L
        glucoseRepository.observeEntriesSince(sinceMillis)
    }

    val uiState: StateFlow<InsightsUiState> = combine(
        entriesFlow,
        _selectedPeriod,
        settingsRepository.preferencesFlow,
        hbA1cRepository.observeLatestTest()
    ) { entries, period, prefs, latestLabHbA1c ->
        InsightsCalculator.buildState(
            entries = entries,
            period = period,
            prefs = prefs,
            latestLabHbA1c = latestLabHbA1c
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = InsightsUiState()
    )

    fun selectPeriod(period: StatsPeriod) {
        _selectedPeriod.value = period
    }
}
