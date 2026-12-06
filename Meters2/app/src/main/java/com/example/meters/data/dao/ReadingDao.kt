package com.example.meters.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.meters.data.database.Reading
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingDao {
    @Insert
    suspend fun insertReading(reading: Reading)

    @Update
    suspend fun updateReading(reading: Reading)

    @Query("DELETE FROM readings WHERE id = :id")
    suspend fun deleteReadingById(id: Int)

    @Query("SELECT * FROM readings WHERE counterId = :counterId ORDER BY date DESC, id DESC")
    fun getReadingsForCounter(counterId: Int): Flow<List<Reading>>

    @Query("SELECT * FROM readings WHERE counterId = :counterId ORDER BY date ASC, id ASC")
    suspend fun getReadingsList(counterId: Int): List<Reading>

    @Query("SELECT * FROM readings WHERE counterId = :counterId ORDER BY date DESC, id DESC LIMIT 1")
    suspend fun getLastReading(counterId: Int): Reading?

    @Query("DELETE FROM readings WHERE counterId = :counterId")
    suspend fun deleteReadingsForCounter(counterId: Int)

    @Transaction
    suspend fun recalculateAll(counterId: Int, correctionFactor: Double) {
        val sortedAsc = getReadingsList(counterId)
        for (i in sortedAsc.indices) {
            val current = sortedAsc[i]
            val expectedConsumption = if (i == 0) {
                0.0
            } else {
                (current.value - sortedAsc[i - 1].value) * correctionFactor
            }
            if (current.adjustedConsumption != expectedConsumption) {
                updateReading(current.copy(adjustedConsumption = expectedConsumption))
            }
        }
    }

    @Transaction
    suspend fun insertAndRecalculate(reading: Reading, correctionFactor: Double) {
        insertReading(reading)
        recalculateAll(reading.counterId, correctionFactor)
    }

    @Transaction
    suspend fun updateAndRecalculate(
        counterId: Int,
        readingId: Int,
        newValue: Double,
        correctionFactor: Double
    ) {
        val target = getReadingsList(counterId).find { it.id == readingId } ?: return
        updateReading(target.copy(value = newValue))
        recalculateAll(counterId, correctionFactor)
    }

    @Transaction
    suspend fun deleteAndRecalculate(
        counterId: Int,
        readingId: Int,
        correctionFactor: Double
    ) {
        deleteReadingById(readingId)
        recalculateAll(counterId, correctionFactor)
    }
}