package com.example.sugrnote.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HbA1cTestDao {
    @Insert
    suspend fun insert(test: HbA1cTest): Long

    @Update
    suspend fun update(test: HbA1cTest)

    @Delete
    suspend fun delete(test: HbA1cTest)

    @Query("SELECT * FROM hba1c_tests ORDER BY dateTakenEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<HbA1cTest>>

    @Query("SELECT * FROM hba1c_tests ORDER BY dateTakenEpochDay DESC, id DESC LIMIT 1")
    fun observeLatest(): Flow<HbA1cTest?>
}
