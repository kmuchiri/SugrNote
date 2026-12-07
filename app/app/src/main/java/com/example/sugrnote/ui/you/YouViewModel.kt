package com.example.sugrnote.ui.you

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sugrnote.data.local.HbA1cTest
import com.example.sugrnote.data.repository.HbA1cRepository
import com.example.sugrnote.data.settings.DarkThemeStyle
import com.example.sugrnote.data.settings.SettingsRepository
import com.example.sugrnote.data.settings.ThemeMode
import com.example.sugrnote.data.settings.UserPreferences
import com.example.sugrnote.domain.model.LongActingInsulin
import com.example.sugrnote.domain.model.ShortActingInsulin
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class YouViewModel(
    private val settingsRepository: SettingsRepository,
    hbA1cRepository: HbA1cRepository
) : ViewModel() {

    val userPreferences: StateFlow<UserPreferences> = settingsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val latestHbA1cTest: StateFlow<HbA1cTest?> = hbA1cRepository.observeLatestTest()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setDarkThemeStyle(style: DarkThemeStyle) {
        viewModelScope.launch {
            settingsRepository.setDarkThemeStyle(style)
        }
    }

    fun setLongActingInsulin(insulin: LongActingInsulin?) {
        viewModelScope.launch {
            settingsRepository.setLongActingInsulin(insulin)
        }
    }

    fun setShortActingInsulin(insulin: ShortActingInsulin?) {
        viewModelScope.launch {
            settingsRepository.setShortActingInsulin(insulin)
        }
    }
}
