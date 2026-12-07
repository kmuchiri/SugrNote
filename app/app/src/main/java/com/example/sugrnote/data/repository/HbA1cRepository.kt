package com.example.sugrnote.data.repository

import com.example.sugrnote.data.local.HbA1cTest
import com.example.sugrnote.data.local.HbA1cTestDao
import kotlinx.coroutines.flow.Flow

class HbA1cRepository(private val dao: HbA1cTestDao) {

    fun observeAllTests(): Flow<List<HbA1cTest>> = dao.observeAll()

    fun observeLatestTest(): Flow<HbA1cTest?> = dao.observeLatest()

    suspend fun insertTest(test: HbA1cTest): Long = dao.insert(test)

    suspend fun updateTest(test: HbA1cTest) = dao.update(test)

    suspend fun deleteTest(test: HbA1cTest) = dao.delete(test)
}
