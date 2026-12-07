package com.example.sugrnote.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "hba1c_tests")
data class HbA1cTest(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val percentage: Float,
    val dateTakenEpochDay: Long
) {
    fun toLocalDate(): LocalDate = LocalDate.ofEpochDay(dateTakenEpochDay)
}
