package com.example.meters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.meters.data.repository.MeterRepository
import com.example.meters.data.repository.SettingsRepository
import com.example.meters.ui.viewmodel.CounterDetailViewModel
import com.example.meters.ui.viewmodel.PlacesViewModel
import com.example.meters.ui.viewmodel.ReportsViewModel
import com.example.meters.ui.viewmodel.SettingsViewModel
import com.example.meters.ui.viewmodel.SummaryViewModel

class AppViewModelFactory(
    private val repository: MeterRepository,
    private val settingsRepository: SettingsRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(PlacesViewModel::class.java) -> PlacesViewModel(repository) as T
            modelClass.isAssignableFrom(CounterDetailViewModel::class.java) -> CounterDetailViewModel(repository) as T
            modelClass.isAssignableFrom(SummaryViewModel::class.java) -> SummaryViewModel(repository) as T
            modelClass.isAssignableFrom(ReportsViewModel::class.java) -> ReportsViewModel(repository, settingsRepository) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(settingsRepository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}