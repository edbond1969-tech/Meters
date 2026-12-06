package com.example.meters.utils

import android.util.Log
import com.example.meters.data.database.Counter
import com.example.meters.data.database.Place
import com.example.meters.data.database.Reading
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.*

class CsvExporter {

    private val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())

    fun exportToCsv(
        readingsByCounter: Map<Int, List<Reading>>,
        counters: List<Counter>,
        places: List<Place>,
        outputFile: File
    ): Boolean {
        return try {
            if (readingsByCounter.isEmpty() || counters.isEmpty() || places.isEmpty()) {
                Log.w("CsvExporter", "Нет данных для экспорта")
                return false
            }

            val sortedDates = collectAllDates(readingsByCounter)
            if (sortedDates.isEmpty()) {
                Log.w("CsvExporter", "Нет дат для экспорта")
                return false
            }

            FileOutputStream(outputFile).use { fos ->
                fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                OutputStreamWriter(fos, Charsets.UTF_8).use { writer ->
                    writeCsvContent(writer, places, counters, readingsByCounter, sortedDates)
                }
            }
            Log.d("CsvExporter", "CSV сохранён: ${outputFile.absolutePath}")
            true
        } catch (e: Exception) {
            Log.e("CsvExporter", "Ошибка экспорта: ${e.message}", e)
            false
        }
    }

    private fun collectAllDates(readingsByCounter: Map<Int, List<Reading>>): List<Long> {
        val allDates = mutableSetOf<Long>()
        for ((_, readings) in readingsByCounter) {
            for (reading in readings) {
                val dayStart = reading.date / (24 * 60 * 60 * 1000) * (24 * 60 * 60 * 1000)
                allDates.add(dayStart)
            }
        }
        return allDates.sorted()
    }

    private fun writeCsvContent(
        writer: OutputStreamWriter,
        places: List<Place>,
        counters: List<Counter>,
        readingsByCounter: Map<Int, List<Reading>>,
        sortedDates: List<Long>
    ) {
        // Заголовки с колонками: Владелец, Помещение, Тип, Ед., Счётчик, Зав. №, Коэф., показатели, даты...
        val headers = mutableListOf("Владелец", "Помещение", "Тип", "Ед.", "Счётчик", "Зав. №", "Коэф.", "показатели")
        for (date in sortedDates) {
            headers.add(dateFormat.format(Date(date)))
        }
        writer.write(headers.joinToString(";") + "\n")

        for (place in places) {
            val countersForPlace = counters.filter { it.placeId == place.id }
            if (countersForPlace.isEmpty()) {
                val owner = place.owner.ifBlank { place.name }
                writer.write("$owner;${place.name};;;;;;;\n")
                writer.write("\n")
                continue
            }

            for (counter in countersForPlace) {
                val readings = readingsByCounter[counter.id] ?: emptyList()
                if (readings.isEmpty()) continue

                val dailyReadings = readings
                    .groupBy { it.date / (24 * 60 * 60 * 1000) * (24 * 60 * 60 * 1000) }
                    .mapValues { entry -> entry.value.maxByOrNull { it.date }!! }
                    .toSortedMap()

                val owner = place.owner.ifBlank { place.name }
                val typeDisplay = when (counter.type) {
                    "electricity" -> "Свет"
                    "water" -> "Вода"
                    "gas" -> "Газ"
                    else -> counter.type
                }
                val unit = counter.unit
                val counterName = counter.name
                val serial = counter.serialNumber.ifBlank { "" }
                val coef = counter.correctionFactor.toString()

                // Строка показаний
                val readingRow = mutableListOf(owner, place.name, typeDisplay, unit, counterName, serial, coef, "показание")
                for (date in sortedDates) {
                    val reading = dailyReadings[date]
                    readingRow.add(reading?.value?.toString() ?: "")
                }
                writer.write(readingRow.joinToString(";") + "\n")

                // Строка расхода
                val consumptionRow = mutableListOf(owner, place.name, "", "", "", "", "", "расход")
                var prev: Reading? = null
                for (date in sortedDates) {
                    val current = dailyReadings[date]
                    if (current != null && prev != null) {
                        val consumption = current.value - prev.value
                        consumptionRow.add(if (consumption != 0.0) consumption.toString() else "")
                    } else {
                        consumptionRow.add("")
                    }
                    prev = current ?: prev
                }
                writer.write(consumptionRow.joinToString(";") + "\n")
            }
            writer.write("\n")
        }
    }
}