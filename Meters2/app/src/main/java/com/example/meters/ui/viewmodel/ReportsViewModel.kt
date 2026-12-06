package com.example.meters.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import com.example.meters.data.database.AppDatabase
import com.example.meters.data.database.Counter
import com.example.meters.data.database.Place
import com.example.meters.data.database.Reading
import com.example.meters.data.repository.MeterRepository
import com.example.meters.data.repository.SettingsRepository
import com.example.meters.utils.CsvExporter
import com.example.meters.utils.DbUtils
import com.example.meters.utils.ExcelExporter
import com.example.meters.utils.PdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import androidx.lifecycle.viewModelScope
import java.io.File
import java.util.Calendar

class ReportsViewModel(
    private val repository: MeterRepository,
    val settingsRepository: SettingsRepository
) : ViewModel() {

    val places: StateFlow<List<Place>> = repository.getAllPlaces()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    suspend fun exportAllReadingsToCsv(context: Context): File? = withContext(Dispatchers.IO) {
        val countersList = repository.getAllCounters().first()
        val placesList = repository.getAllPlaces().first()
        if (countersList.isEmpty() || placesList.isEmpty()) return@withContext null

        val readingsByCounter = mutableMapOf<Int, List<Reading>>()
        for (counter in countersList) {
            val readings = repository.getReadingsList(counter.id)
            if (readings.isNotEmpty()) readingsByCounter[counter.id] = readings
        }
        if (readingsByCounter.isEmpty()) return@withContext null

        val outputFile = File(context.cacheDir, "export_${System.currentTimeMillis()}.csv")
        val success = CsvExporter().exportToCsv(
            readingsByCounter = readingsByCounter,
            counters = countersList,
            places = placesList,
            outputFile = outputFile
        )
        if (success) outputFile else null
    }

    suspend fun exportAllReadingsToExcel(context: Context): File? = withContext(Dispatchers.IO) {
        val countersList = repository.getAllCounters().first()
        val placesList = repository.getAllPlaces().first()
        if (countersList.isEmpty() || placesList.isEmpty()) return@withContext null

        val readingsByCounter = mutableMapOf<Int, List<Reading>>()
        for (counter in countersList) {
            val readings = repository.getReadingsList(counter.id)
            if (readings.isNotEmpty()) readingsByCounter[counter.id] = readings
        }
        if (readingsByCounter.isEmpty()) return@withContext null

        ExcelExporter(context).exportToExcel(
            readingsByCounter = readingsByCounter,
            counters = countersList,
            places = placesList
        )
    }

    suspend fun generateActPdf(
        context: Context,
        placeId: Int,
        month: Int,
        year: Int,
        landlord: String,
        representative: String
    ): File? = withContext(Dispatchers.IO) {
        try {
            val place = repository.getAllPlaces().first().find { it.id == placeId } ?: return@withContext null
            val counters = repository.getCountersForPlace(placeId).first()
            val readingsMap = buildMonthReadingsMap(counters, month, year)
            val outputFile = File(context.cacheDir, "act_${System.currentTimeMillis()}.pdf")
            val success = PdfGenerator().generateActPdf(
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
            Log.e("ReportsViewModel", "PDF error", e)
            null
        }
    }

    suspend fun generateAllPlacesActPdf(
        context: Context,
        month: Int,
        year: Int,
        landlord: String,
        representative: String
    ): File? = withContext(Dispatchers.IO) {
        try {
            val places = repository.getAllPlaces().first()
            if (places.isEmpty()) return@withContext null
            val countersMap = mutableMapOf<Int, List<Counter>>()
            val readingsMap = mutableMapOf<Int, Pair<Reading?, Reading?>>()
            for (place in places) {
                val counters = repository.getCountersForPlace(place.id).first()
                countersMap[place.id] = counters
                readingsMap.putAll(buildMonthReadingsMap(counters, month, year))
            }
            val outputFile = File(context.cacheDir, "all_acts_${System.currentTimeMillis()}.pdf")
            val success = PdfGenerator().generateAllPlacesActPdf(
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
            Log.e("ReportsViewModel", "All PDF error", e)
            null
        }
    }

    private suspend fun buildMonthReadingsMap(
        counters: List<Counter>,
        month: Int,
        year: Int
    ): Map<Int, Pair<Reading?, Reading?>> {
        val cal = Calendar.getInstance()
        cal.set(year, month, 1, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        cal.set(year, month, cal.getActualMaximum(Calendar.DAY_OF_MONTH), 23, 59, 59)
        cal.set(Calendar.MILLISECOND, 999)
        val end = cal.timeInMillis

        val result = mutableMapOf<Int, Pair<Reading?, Reading?>>()
        for (counter in counters) {
            val allReadings = repository.getReadingsList(counter.id).sortedBy { it.date }
            val startReading = allReadings.lastOrNull { it.date < start }
            val endReading = allReadings.filter { it.date in start..end }.lastOrNull() ?: startReading
            result[counter.id] = Pair(startReading, endReading)
        }
        return result
    }

    suspend fun createBackupFile(context: Context): File? = withContext(Dispatchers.IO) {
        DbUtils.copyDatabaseToTemp(context)
    }

    suspend fun restoreBackupFromUri(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            AppDatabase.getInstance(context).close()
            val dbFile = context.getDatabasePath("meter_db")
            dbFile.delete()
            File(dbFile.absolutePath + "-shm").delete()
            File(dbFile.absolutePath + "-wal").delete()
            DbUtils.restoreDatabaseFromUri(context, uri)
        } catch (e: Exception) {
            Log.e("ReportsViewModel", "Restore error", e)
            false
        }
    }
}