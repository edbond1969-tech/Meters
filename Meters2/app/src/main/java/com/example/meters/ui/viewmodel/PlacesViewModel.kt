package com.example.meters.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.meters.data.database.Counter
import com.example.meters.data.database.Place
import com.example.meters.data.repository.MeterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlacesViewModel(private val repository: MeterRepository) : ViewModel() {
    val places: StateFlow<List<Place>> = repository.getAllPlaces()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val counters: StateFlow<List<Counter>> = repository.getAllCounters()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun getCountersForPlace(placeId: Int): Flow<List<Counter>> = repository.getCountersForPlace(placeId)

    suspend fun getPlaceById(placeId: Int): Place? {
        return repository.getAllPlaces().first().find { it.id == placeId }
    }

    fun addPlace(name: String, owner: String = "", address: String = "") {
        viewModelScope.launch {
            repository.addPlace(Place(name = name.trim(), owner = owner.trim(), address = address.trim()))
        }
    }

    fun updatePlace(id: Int, name: String, owner: String) {
        viewModelScope.launch {
            repository.updatePlace(id, name.trim(), owner.trim())
        }
    }

    fun deletePlace(id: Int) {
        viewModelScope.launch {
            repository.deletePlace(id)
        }
    }

    fun addCounter(
        name: String,
        type: String,
        unit: String,
        correctionFactor: Double,
        placeId: Int,
        digitLength: Int,
        serialNumber: String
    ) {
        viewModelScope.launch {
            repository.addCounter(
                Counter(
                    name = name.trim(),
                    type = type,
                    unit = unit.trim(),
                    correctionFactor = correctionFactor,
                    placeId = placeId,
                    digitLength = digitLength,
                    serialNumber = serialNumber.trim()
                )
            )
        }
    }

    fun updateCounter(
        counterId: Int,
        name: String,
        type: String,
        unit: String,
        correctionFactor: Double,
        digitLength: Int,
        serialNumber: String
    ) {
        viewModelScope.launch {
            val counter = repository.getCounterById(counterId) ?: return@launch
            repository.updateCounter(
                counter.copy(
                    name = name.trim(),
                    type = type,
                    unit = unit.trim(),
                    correctionFactor = correctionFactor,
                    digitLength = digitLength,
                    serialNumber = serialNumber.trim()
                )
            )
            repository.recalculateAllReadings(counterId)
        }
    }

    fun deleteCounter(id: Int) {
        viewModelScope.launch {
            repository.deleteCounter(id)
        }
    }

    fun clearError() {
        _error.value = null
    }
}