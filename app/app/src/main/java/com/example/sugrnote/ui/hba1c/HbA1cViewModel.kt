package com.example.sugrnote.ui.hba1c

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sugrnote.data.local.HbA1cTest
import com.example.sugrnote.data.repository.HbA1cRepository
import com.example.sugrnote.data.settings.SettingsRepository
import com.example.sugrnote.data.settings.UserPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class HbA1cViewModel(
    private val hbA1cRepository: HbA1cRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val tests: StateFlow<List<HbA1cTest>> = hbA1cRepository.observeAllTests()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userPreferences: StateFlow<UserPreferences> = settingsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    fun addTest(percentage: Float, dateTaken: LocalDate) {
        viewModelScope.launch {
            hbA1cRepository.insertTest(
                HbA1cTest(
                    percentage = percentage,
                    dateTakenEpochDay = dateTaken.toEpochDay()
                )
            )
        }
    }

    fun updateTest(test: HbA1cTest, percentage: Float, dateTaken: LocalDate) {
        viewModelScope.launch {
            hbA1cRepository.updateTest(
                test.copy(
                    percentage = percentage,
                    dateTakenEpochDay = dateTaken.toEpochDay()
                )
            )
        }
    }

    fun deleteTest(test: HbA1cTest) {
        viewModelScope.launch {
            hbA1cRepository.deleteTest(test)
        }
    }
}
