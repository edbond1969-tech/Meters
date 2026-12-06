package com.example.meters.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.meters.data.database.AppDatabase
import com.example.meters.data.database.Counter
import com.example.meters.data.database.Place
import com.example.meters.data.database.Reading
import com.example.meters.data.repository.MeterRepository
import com.example.meters.ui.screens.CounterWithReading
import com.example.meters.ui.screens.SummaryItem
import com.example.meters.utils.CsvExporter
import com.example.meters.utils.DbUtils
import com.example.meters.utils.PdfGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class MainViewModel(private val repository: MeterRepository) : ViewModel() {

    val counters = repository.getAllCounters()
    val places = repository.getAllPlaces()

    private val _readings = MutableStateFlow<List<Reading>>(emptyList())
    val readings: StateFlow<List<Reading>> = _readings.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    // ---- ПОМЕЩЕНИЯ ----
    fun addPlace(name: String, owner: String = "", address: String = "") {
        viewModelScope.launch {
            repository.addPlace(Place(name = name, owner = owner, address = address))
        }
    }
    fun deletePlace(id: Int) { viewModelScope.launch { repository.deletePlace(id) } }
    fun updatePlace(id: Int, name: String, owner: String) {
        viewModelScope.launch { repository.updatePlace(id, name, owner) }
    }

    // ---- СЧЁТЧИКИ ----
    fun addCounter(
        name: String,
        type: String = "electricity",
        unit: String = "кВт·ч",
        correctionFactor: Double = 1.0,
        placeId: Int = 0,
        digitLength: Int = 7,
        serialNumber: String = ""
    ) {
        viewModelScope.launch {
            repository.addCounter(
                Counter(
                    name = name,
                    type = type,
                    unit = unit,
                    correctionFactor = correctionFactor,
                    placeId = placeId,
                    digitLength = digitLength,
                    serialNumber = serialNumber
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
            val updated = counter.copy(
                name = name,
                type = type,
                unit = unit,
                correctionFactor = correctionFactor,
                digitLength = digitLength,
                serialNumber = serialNumber
            )
            repository.updateCounter(updated)
        }
    }
    fun getCountersForPlace(placeId: Int) = repository.getCountersForPlace(placeId)

    // ---- ПОКАЗАНИЯ ----
    fun loadReadings(counterId: Int) {
        viewModelScope.launch { repository.getReadings(counterId).collect { _readings.value = it } }
    }
    suspend fun saveReading(counterId: Int, value: Double, date: Long = System.currentTimeMillis()): Boolean {
        return try {
            val adjusted = repository.calculateAdjustedConsumption(counterId, value)
            repository.addReading(
                Reading(
                    counterId = counterId,
                    value = value,
                    adjustedConsumption = adjusted,
                    date = date
                )
            )
            _lastError.value = null
            true
        } catch (e: Exception) {
            _lastError.value = "Ошибка сохранения: ${e.message}"
            false
        }
    }
    suspend fun updateReading(counterId: Int, readingId: Int, newValue: Double): Boolean {
        return try {
            val readingsList = repository.getReadingsList(counterId)
            val index = readingsList.indexOfFirst { it.id == readingId }
            if (index == -1) return false
            val old = readingsList[index]
            val prev = if (index > 0) readingsList[index - 1].value else 0.0
            val newAdj = if (index > 0) newValue - prev else 0.0
            repository.updateReading(
                old.copy(
                    value = newValue,
                    adjustedConsumption = newAdj
                )
            )
            if (index < readingsList.size - 1) {
                val next = readingsList[index + 1]
                val nextAdj = next.value - newValue
                repository.updateReading(
                    next.copy(
                        adjustedConsumption = nextAdj
                    )
                )
            }
            _lastError.value = null
            true
        } catch (e: Exception) {
            _lastError.value = "Ошибка обновления: ${e.message}"
            false
        }
    }
    suspend fun deleteReading(counterId: Int, readingId: Int): Boolean {
        return try {
            val readingsList = repository.getReadingsList(counterId)
            val index = readingsList.indexOfFirst { it.id == readingId }
            if (index == -1) return false
            repository.deleteReading(readingId)
            if (index < readingsList.size - 1) {
                val next = readingsList[index + 1]
                val prev = if (index > 0) readingsList[index - 1].value else 0.0
                val newAdj = next.value - prev
                repository.updateReading(
                    next.copy(
                        adjustedConsumption = newAdj
                    )
                )
            }
            _lastError.value = null
            true
        } catch (e: Exception) {
            _lastError.value = "Ошибка удаления: ${e.message}"
            false
        }
    }
    fun clearError() { _lastError.value = null }

    // ---- СВОДКА ----
    suspend fun getSummaryData(): List<SummaryItem> {
        val allPlaces = repository.getAllPlaces().first()
        val result = mutableListOf<SummaryItem>()
        for (place in allPlaces) {
            val countersForPlace = repository.getCountersForPlace(place.id).first()
            val items = countersForPlace.map { counter ->
                val lastReading = repository.getLastReading(counter.id)
                val previousReading = if (lastReading != null) {
                    val allReadings = repository.getReadingsList(counter.id)
                    val idx = allReadings.indexOfFirst { it.id == lastReading.id }
                    if (idx < allReadings.size - 1) allReadings[idx + 1] else null
                } else null
                val consumption = if (lastReading != null && previousReading != null)
                    lastReading.value - previousReading.value else 0.0
                CounterWithReading(counter, lastReading, consumption)
            }
            result.add(SummaryItem(place, items))
        }
        return result
    }

    // ---- ЭКСПОРТ CSV ----
    suspend fun exportAllReadingsToCsv(context: Context): File? {
        return try {
            val countersList = repository.getAllCounters().first()
            val placesList = repository.getAllPlaces().first()
            if (countersList.isEmpty() || placesList.isEmpty()) {
                _lastError.value = "Нет данных для экспорта"
                return null
            }
            val readingsByCounter = mutableMapOf<Int, List<Reading>>()
            for (counter in countersList) {
                val readings = repository.getReadingsList(counter.id)
                if (readings.isNotEmpty()) readingsByCounter[counter.id] = readings
            }
            if (readingsByCounter.isEmpty()) {
                _lastError.value = "Нет показаний для экспорта"
                return null
            }
            val outputFile = File(context.cacheDir, "export_${System.currentTimeMillis()}.csv")
            val exporter = CsvExporter()
            val success = exporter.exportToCsv(
                readingsByCounter = readingsByCounter,
                counters = countersList,
                places = placesList,
                outputFile = outputFile
            )
            if (success) outputFile else null
        } catch (e: Exception) {
            _lastError.value = "Ошибка экспорта: ${e.message}"
            null
        }
    }

    // ---- PDF ----
    suspend fun generateActPdf(
        context: Context,
        placeId: Int,
        month: Int,
        year: Int,
        landlord: String,
        representative: String
    ): File? {
        return try {
            val place = repository.getAllPlaces().first().find { it.id == placeId } ?: return null
            val counters = repository.getCountersForPlace(placeId).first()
            val readingsMap = mutableMapOf<Int, Pair<Reading?, Reading?>>()
            for (counter in counters) {
                val allReadings = repository.getReadingsList(counter.id).sortedBy { it.date }
                val cal = Calendar.getInstance()
                cal.set(year, month, 1, 0, 0, 0); cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                cal.set(year, month, cal.getActualMaximum(Calendar.DAY_OF_MONTH), 23, 59, 59)
                cal.set(Calendar.MILLISECOND, 999)
                val end = cal.timeInMillis
                val startReading = allReadings.lastOrNull { it.date < start }
                val endReading = allReadings.filter { it.date in start..end }.lastOrNull() ?: startReading
                readingsMap[counter.id] = Pair(startReading, endReading)
            }
            val outputFile = File(context.cacheDir, "act_${System.currentTimeMillis()}.pdf")
            val generator = PdfGenerator()
            val success = generator.generateActPdf(
                place = place,
                counters = counters,
                readings = readingsMap,
                month = month,
                year = year,
                landlord = landlord,
                landlordRepresentative = representative,
                outputFile = outputFile
            )
            if (success) outputFile else null
        } catch (e: Exception) {
            Log.e("MainViewModel", "PDF error", e)
            null
        }
    }

    suspend fun generateAllPlacesActPdf(
        context: Context,
        month: Int,
        year: Int,
        landlord: String,
        representative: String
    ): File? {
        return try {
            val places = repository.getAllPlaces().first()
            if (places.isEmpty()) return null
            val countersMap = mutableMapOf<Int, List<Counter>>()
            val readingsMap = mutableMapOf<Int, Pair<Reading?, Reading?>>()
            for (place in places) {
                val counters = repository.getCountersForPlace(place.id).first()
                countersMap[place.id] = counters
                for (counter in counters) {
                    val allReadings = repository.getReadingsList(counter.id).sortedBy { it.date }
                    val cal = Calendar.getInstance()
                    cal.set(year, month, 1, 0, 0, 0); cal.set(Calendar.MILLISECOND, 0)
                    val start = cal.timeInMillis
                    cal.set(year, month, cal.getActualMaximum(Calendar.DAY_OF_MONTH), 23, 59, 59)
                    cal.set(Calendar.MILLISECOND, 999)
                    val end = cal.timeInMillis
                    val startReading = allReadings.lastOrNull { it.date < start }
                    val endReading = allReadings.filter { it.date in start..end }.lastOrNull() ?: startReading
                    readingsMap[counter.id] = Pair(startReading, endReading)
                }
            }
            val outputFile = File(context.cacheDir, "all_acts_${System.currentTimeMillis()}.pdf")
            val generator = PdfGenerator()
            val success = generator.generateAllPlacesActPdf(
                places = places,
                countersMap = countersMap,
                readingsMap = readingsMap,
                month = month,
                year = year,
                landlord = landlord,
                landlordRepresentative = representative,
                outputFile = outputFile
            )
            if (success) outputFile else null
        } catch (e: Exception) {
            Log.e("MainViewModel", "All PDF error", e)
            null
        }
    }

    // ---- БЭКАП И ВОССТАНОВЛЕНИЕ ----
    fun sendBackupByEmail(context: Context) {
        viewModelScope.launch {
            val tempFile = DbUtils.copyDatabaseToTemp(context) ?: return@launch
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Резервная копия")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Отправить"))
        }
    }

    fun restoreBackupFromUri(context: Context, uri: Uri): Boolean {
        return try {
            AppDatabase.getInstance(context).close()
            val dbFile = context.getDatabasePath("meter_db")
            dbFile.delete()
            File(dbFile.absolutePath + "-shm").delete()
            File(dbFile.absolutePath + "-wal").delete()
            DbUtils.restoreDatabaseFromUri(context, uri)
            true
        } catch (e: Exception) {
            Log.e("MainViewModel", "Ошибка восстановления", e)
            false
        }
    }
}