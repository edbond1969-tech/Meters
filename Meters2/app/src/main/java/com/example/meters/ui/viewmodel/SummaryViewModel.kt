package com.example.meters.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.meters.data.repository.MeterRepository
import com.example.meters.ui.model.SummaryItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SummaryUiState(
    val isLoading: Boolean = true,
    val items: List<SummaryItem> = emptyList(),
    val error: String? = null
)

class SummaryViewModel(private val repository: MeterRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(SummaryUiState())
    val uiState: StateFlow<SummaryUiState> = _uiState.asStateFlow()

    fun loadSummary() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val items = repository.getSummaryData()
                _uiState.value = SummaryUiState(isLoading = false, items = items)
            } catch (e: Exception) {
                _uiState.value = SummaryUiState(
                    isLoading = false,
                    items = _uiState.value.items,
                    error = "Ошибка загрузки: ${e.message}"
                )
            }
        }
    }
}