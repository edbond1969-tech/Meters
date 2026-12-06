package com.example.meters.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.meters.data.repository.AppSettings
import com.example.meters.data.repository.SettingsRepository
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    val settings: StateFlow<AppSettings> = settingsRepository.settings

    fun saveSettings(email: String, landlord: String, representative: String) {
        settingsRepository.saveSettings(email, landlord, representative)
    }
}