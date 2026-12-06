package com.example.meters.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.meters.data.database.Counter
import com.example.meters.data.database.Reading
import com.example.meters.data.repository.MeterRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class CounterDetailViewModel(private val repository: MeterRepository) : ViewModel() {

    private val selectedCounterId = MutableStateFlow<Int?>(null)

    val counter: StateFlow<Counter?> = selectedCounterId
        .flatMapLatest { id ->
            if (id != null && id > 0) repository.observeCounterById(id) else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val readings: StateFlow<List<Reading>> = selectedCounterId
        .flatMapLatest { id ->
            if (id != null && id > 0) repository.getReadings(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun observeCounter(counterId: Int): Flow<Counter?> = repository.observeCounterById(counterId)

    fun observeReadings(counterId: Int): Flow<List<Reading>> = repository.getReadings(counterId)

    fun selectCounter(counterId: Int) {
        if (selectedCounterId.value != counterId) {
            selectedCounterId.value = counterId
        }
    }

    suspend fun saveReading(counterId: Int, value: Double, date: Long): Result<Unit> {
        return runCatching {
            repository.addReadingAndRecalculate(counterId, value, date)
        }
    }

    suspend fun updateReading(counterId: Int, readingId: Int, newValue: Double): Result<Unit> {
        return runCatching {
            repository.updateReadingAndRecalculate(counterId, readingId, newValue)
        }
    }

    suspend fun deleteReading(counterId: Int, readingId: Int): Result<Unit> {
        return runCatching {
            repository.deleteReadingAndRecalculate(counterId, readingId)
        }
    }
}