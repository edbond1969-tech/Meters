package com.example.meters.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "readings")
data class Reading(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val counterId: Int,
    val value: Double,
    val adjustedConsumption: Double = 0.0,
    val date: Long = System.currentTimeMillis(),
    val note: String = ""
)