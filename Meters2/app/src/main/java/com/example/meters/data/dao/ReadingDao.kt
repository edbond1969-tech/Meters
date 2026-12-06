package com.example.meters.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.meters.data.database.Reading
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingDao {
    @Insert suspend fun insertReading(reading: Reading)
    @Update suspend fun updateReading(reading: Reading)
    @Query("DELETE FROM readings WHERE id = :id")
    suspend fun deleteReadingById(id: Int)   // ← новый метод
    @Query("SELECT * FROM readings WHERE counterId = :counterId ORDER BY date DESC")
    fun getReadingsForCounter(counterId: Int): Flow<List<Reading>>
    @Query("SELECT * FROM readings WHERE counterId = :counterId ORDER BY date ASC")
    suspend fun getReadingsList(counterId: Int): List<Reading>
    @Query("SELECT * FROM readings WHERE counterId = :counterId ORDER BY date DESC LIMIT 1")
    suspend fun getLastReading(counterId: Int): Reading?
    @Query("DELETE FROM readings WHERE counterId = :counterId")
    suspend fun deleteReadingsForCounter(counterId: Int)
}