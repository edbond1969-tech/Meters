package com.example.meters.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "counters")
data class Counter(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String = "electricity",
    val unit: String = "кВт·ч",
    val correctionFactor: Double = 1.0,
    val placeId: Int = 0,
    val digitLength: Int = 7,
    val serialNumber: String = ""
)