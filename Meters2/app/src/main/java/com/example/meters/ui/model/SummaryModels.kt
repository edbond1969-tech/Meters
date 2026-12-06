package com.example.meters.ui.model

import com.example.meters.data.database.Counter
import com.example.meters.data.database.Place
import com.example.meters.data.database.Reading

data class SummaryItem(
    val place: Place,
    val countersWithReadings: List<CounterWithReading>
)

data class CounterWithReading(
    val counter: Counter,
    val lastReading: Reading?,
    val consumption: Double
)