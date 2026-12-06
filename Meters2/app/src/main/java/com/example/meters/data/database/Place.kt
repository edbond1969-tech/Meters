package com.example.meters.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "places")
data class Place(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val owner: String = "",   // ← НОВОЕ ПОЛЕ
    val address: String = ""
)