package com.example.meters.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.meters.data.database.Counter
import com.example.meters.data.database.Reading
import com.example.meters.data.repository.MeterRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Set of Material typography styles to start with
val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    )
    /* Other default text styles to override
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
    */
)

class MainViewModel(private val repository: MeterRepository) : ViewModel() {

    val counters = repository.getAllCounters()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    fun addCounter(name: String, type: String = "electricity", unit: String = "кВт·ч", correctionFactor: Double = 1.0) {
        viewModelScope.launch {
            repository.addCounter(
                Counter(
                    name = name,
                    type = type,
                    unit = unit,
                    correctionFactor = correctionFactor
                )
            )
        }
    }

    fun deleteCounter(id: Int) {
        viewModelScope.launch {
            repository.deleteCounter(id)
            repository.deleteReadings(id)
        }
    }

    suspend fun saveReading(counterId: Int, value: Double): Boolean {
        return try {
            val adjusted = repository.calculateAdjustedConsumption(counterId, value)
            val reading = Reading(
                counterId = counterId,
                value = value,
                adjustedConsumption = adjusted,
                date = System.currentTimeMillis()
            )
            repository.addReading(reading)
            _lastError.value = null
            true
        } catch (e: Exception) {
            _lastError.value = "Ошибка сохранения: ${e.message}"
            false
        }
    }

    fun clearError() { _lastError.value = null }
}