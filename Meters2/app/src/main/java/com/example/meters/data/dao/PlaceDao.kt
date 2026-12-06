package com.example.meters.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.meters.data.database.Place
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaceDao {
    @Insert suspend fun insertPlace(place: Place)

    @Query("UPDATE places SET name = :name, owner = :owner WHERE id = :id")
    suspend fun updatePlace(id: Int, name: String, owner: String)

    @Query("UPDATE places SET name = :name WHERE id = :id")
    suspend fun updatePlaceName(id: Int, name: String)

    @Query("SELECT * FROM places ORDER BY name ASC")
    fun getAllPlaces(): Flow<List<Place>>

    @Query("DELETE FROM places WHERE id = :id")
    suspend fun deletePlace(id: Int)
}