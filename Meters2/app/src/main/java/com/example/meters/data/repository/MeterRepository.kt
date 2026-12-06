package com.example.meters.data.repository

import com.example.meters.data.database.Counter
import com.example.meters.data.database.Place
import com.example.meters.data.database.Reading
import com.example.meters.data.dao.CounterDao
import com.example.meters.data.dao.PlaceDao
import com.example.meters.data.dao.ReadingDao
import kotlinx.coroutines.flow.Flow

class MeterRepository(
    private val counterDao: CounterDao,
    private val readingDao: ReadingDao,
    private val placeDao: PlaceDao
) {
    // ---- Счётчики ----
    fun getAllCounters(): Flow<List<Counter>> = counterDao.getAllCounters()
    suspend fun getCounterById(id: Int): Counter? = counterDao.getCounterById(id)
    suspend fun addCounter(counter: Counter) = counterDao.insertCounter(counter)
    suspend fun updateCounter(counter: Counter) = counterDao.updateCounter(counter)
    suspend fun updateCounterName(counterId: Int, newName: String) {
        counterDao.updateCounterName(counterId, newName)
    }
    suspend fun deleteCounter(id: Int) = counterDao.deleteCounter(id)
    fun getCountersForPlace(placeId: Int): Flow<List<Counter>> = counterDao.getCountersForPlace(placeId)

    // ---- Показания ----
    fun getReadings(counterId: Int): Flow<List<Reading>> = readingDao.getReadingsForCounter(counterId)
    suspend fun getReadingsList(counterId: Int): List<Reading> = readingDao.getReadingsList(counterId)
    suspend fun getLastReading(counterId: Int): Reading? = readingDao.getLastReading(counterId)
    suspend fun addReading(reading: Reading) = readingDao.insertReading(reading)
    suspend fun updateReading(reading: Reading) = readingDao.updateReading(reading)
    suspend fun deleteReading(id: Int) = readingDao.deleteReadingById(id)
    suspend fun deleteReadings(counterId: Int) = readingDao.deleteReadingsForCounter(counterId)

    // ---- Помещения ----
    fun getAllPlaces(): Flow<List<Place>> = placeDao.getAllPlaces()
    suspend fun addPlace(place: Place) = placeDao.insertPlace(place)
    suspend fun deletePlace(id: Int) = placeDao.deletePlace(id)
    suspend fun updatePlaceName(placeId: Int, newName: String) {
        placeDao.updatePlaceName(placeId, newName)
    }
    suspend fun updatePlace(id: Int, name: String, owner: String) {
        placeDao.updatePlace(id, name, owner)
    }

    // ---- Расчёт скорректированного потребления ----
    suspend fun calculateAdjustedConsumption(counterId: Int, newValue: Double): Double {
        val counter = getCounterById(counterId) ?: return 0.0
        val lastReading = getLastReading(counterId)
        val rawConsumption = if (lastReading != null) {
            newValue - lastReading.value
        } else {
            0.0
        }
        return rawConsumption * counter.correctionFactor
    }
}