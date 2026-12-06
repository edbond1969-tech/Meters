package com.example.meters.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.meters.data.database.Counter
import kotlinx.coroutines.flow.Flow

@Dao
interface CounterDao {
    @Insert suspend fun insertCounter(counter: Counter)
    @Update suspend fun updateCounter(counter: Counter)
    @Query("UPDATE counters SET name = :name WHERE id = :id")
    suspend fun updateCounterName(id: Int, name: String)
    @Query("SELECT * FROM counters ORDER BY name ASC")
    fun getAllCounters(): Flow<List<Counter>>
    @Query("SELECT * FROM counters WHERE id = :id")
    suspend fun getCounterById(id: Int): Counter?
    @Query("SELECT * FROM counters WHERE placeId = :placeId ORDER BY name ASC")
    fun getCountersForPlace(placeId: Int): Flow<List<Counter>>
    @Query("DELETE FROM counters WHERE id = :id")
    suspend fun deleteCounter(id: Int)
}