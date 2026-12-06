package com.example.meters.data.repository

import com.example.meters.data.dao.CounterDao
import com.example.meters.data.dao.PlaceDao
import com.example.meters.data.dao.ReadingDao
import com.example.meters.data.database.Counter
import com.example.meters.data.database.Place
import com.example.meters.data.database.Reading
import com.example.meters.ui.model.CounterWithReading
import com.example.meters.ui.model.SummaryItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class MeterRepository(
    private val counterDao: CounterDao,
    private val readingDao: ReadingDao,
    private val placeDao: PlaceDao
) {
    // ---- Счётчики ----
    fun getAllCounters(): Flow<List<Counter>> = counterDao.getAllCounters()
    fun observeCounterById(id: Int): Flow<Counter?> = counterDao.observeCounterById(id)
    suspend fun getCounterById(id: Int): Counter? = counterDao.getCounterById(id)
    suspend fun addCounter(counter: Counter) = counterDao.insertCounter(counter)
    suspend fun updateCounter(counter: Counter) = counterDao.updateCounter(counter)
    suspend fun deleteCounter(id: Int) = counterDao.deleteCounterCascade(id)
    fun getCountersForPlace(placeId: Int): Flow<List<Counter>> = counterDao.getCountersForPlace(placeId)

    // ---- Показания ----
    fun getReadings(counterId: Int): Flow<List<Reading>> = readingDao.getReadingsForCounter(counterId)
    suspend fun getReadingsList(counterId: Int): List<Reading> = readingDao.getReadingsList(counterId)
    suspend fun getLastReading(counterId: Int): Reading? = readingDao.getLastReading(counterId)

    suspend fun addReadingAndRecalculate(counterId: Int, value: Double, date: Long, note: String = "") {
        val factor = getCounterById(counterId)?.correctionFactor ?: 1.0
        readingDao.insertAndRecalculate(
            reading = Reading(
                counterId = counterId,
                value = value,
                adjustedConsumption = 0.0,
                date = date,
                note = note
            ),
            correctionFactor = factor
        )
    }

    suspend fun updateReadingAndRecalculate(counterId: Int, readingId: Int, newValue: Double) {
        val factor = getCounterById(counterId)?.correctionFactor ?: 1.0
        readingDao.updateAndRecalculate(counterId, readingId, newValue, factor)
    }

    suspend fun deleteReadingAndRecalculate(counterId: Int, readingId: Int) {
        val factor = getCounterById(counterId)?.correctionFactor ?: 1.0
        readingDao.deleteAndRecalculate(counterId, readingId, factor)
    }

    suspend fun recalculateAllReadings(counterId: Int) {
        val factor = getCounterById(counterId)?.correctionFactor ?: 1.0
        readingDao.recalculateAll(counterId, factor)
    }

    // ---- Помещения ----
    fun getAllPlaces(): Flow<List<Place>> = placeDao.getAllPlaces()
    suspend fun addPlace(place: Place) = placeDao.insertPlace(place)
    suspend fun deletePlace(id: Int) = placeDao.deletePlaceCascade(id)
    suspend fun updatePlace(id: Int, name: String, owner: String) = placeDao.updatePlace(id, name, owner)

    // ---- Сводка ----
    suspend fun getSummaryData(): List<SummaryItem> {
        val allPlaces = placeDao.getAllPlaces().first()
        return allPlaces.map { place ->
            val countersForPlace = counterDao.getCountersForPlace(place.id).first()
            val items = countersForPlace.map { counter ->
                val sortedAsc = readingDao.getReadingsList(counter.id)
                val lastReading = sortedAsc.lastOrNull()
                val prevReading = if (sortedAsc.size >= 2) sortedAsc[sortedAsc.size - 2] else null
                val consumption = if (lastReading != null && prevReading != null) {
                    (lastReading.value - prevReading.value) * counter.correctionFactor
                } else {
                    0.0
                }
                CounterWithReading(counter, lastReading, consumption)
            }
            SummaryItem(place, items)
        }
    }
}