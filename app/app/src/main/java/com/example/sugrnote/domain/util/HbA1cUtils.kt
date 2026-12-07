package com.example.sugrnote.domain.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

object HbA1cUtils {
    const val MIN_PERCENTAGE = 2.0f
    const val MAX_PERCENTAGE = 25.0f

    sealed interface PercentageValidationResult {
        data class Valid(val percentage: Float) : PercentageValidationResult
        data class Invalid(val errorMessage: String) : PercentageValidationResult
    }

    fun validatePercentage(input: String): PercentageValidationResult {
        val normalized = input.trim().replace(',', '.')
        val parsed = normalized.toFloatOrNull()
        if (parsed == null || parsed.isNaN() || parsed.isInfinite()) {
            return PercentageValidationResult.Invalid("Enter a valid HbA1c percentage")
        }
        if (parsed < MIN_PERCENTAGE || parsed > MAX_PERCENTAGE) {
            return PercentageValidationResult.Invalid("Enter a value between 2.0% and 25.0%")
        }
        return PercentageValidationResult.Valid(parsed)
    }

    fun isValidDateTaken(date: LocalDate, today: LocalDate = LocalDate.now()): Boolean =
        !date.isAfter(today)

    fun formatPercentage(percentage: Float): String =
        String.format(Locale.US, "%.1f%%", percentage)

    fun formatInputValue(percentage: Float): String =
        String.format(Locale.US, "%.1f", percentage)

    fun localDateToUtcMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun utcMillisToLocalDate(utcMillis: Long): LocalDate =
        Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
}
