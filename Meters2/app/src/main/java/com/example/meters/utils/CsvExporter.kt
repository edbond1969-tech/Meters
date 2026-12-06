package com.example.meters.utils

import android.util.Log
import com.example.meters.data.database.Counter
import com.example.meters.data.database.Place
import com.example.meters.data.database.Reading
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.util.*

class CsvExporter {
    private val monthNames = arrayOf(
        "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
        "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    )

    private fun monthKey(timestamp: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
    }

    private fun formatMonthLabel(key: Int): String {
        val year = key / 12
        val month = key % 12
        return "${monthNames[month]} $year"
    }

    fun exportToCsv(
        readingsByCounter: Map<Int, List<Reading>>,
        counters: List<Counter>,
        places: List<Place>,
        outputFile: File
    ): Boolean {
        return try {
            if (readingsByCounter.isEmpty() || counters.isEmpty()) {
                Log.w("CsvExporter", "Нет данных для экспорта")
                return false
            }

            val sortedMonthKeys = readingsByCounter.values
                .flatten()
                .map { monthKey(it.date) }
                .distinct()
                .sorted()
            if (sortedMonthKeys.isEmpty()) return false

            FileOutputStream(outputFile).use { fos ->
                fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())) // UTF-8 BOM для Excel
                OutputStreamWriter(fos, Charsets.UTF_8).use { writer ->
                    val header = listOf("Помещение", "Счётчик", "Зав. №", "Ед.") +
                            sortedMonthKeys.map { formatMonthLabel(it) }
                    writer.appendLine(header.joinToString(";"))

                    fun writeRows(placeName: String, list: List<Counter>) {
                        for (counter in list) {
                            val readings = (readingsByCounter[counter.id] ?: emptyList()).sortedBy { it.date }
                            val byMonth = mutableMapOf<Int, Double>()
                            for (r in readings) {
                                byMonth[monthKey(r.date)] = r.value
                            }
                            val cells = listOf(
                                placeName,
                                counter.name,
                                counter.serialNumber,
                                counter.unit
                            ) + sortedMonthKeys.map { key ->
                                byMonth[key]?.toString()?.replace('.', ',') ?: ""
                            }
                            writer.appendLine(cells.joinToString(";"))
                        }
                    }

                    for (place in places) {
                        val placeCounters = counters.filter { it.placeId == place.id }
                        if (placeCounters.isNotEmpty()) {
                            writeRows(place.name, placeCounters)
                        }
                    }

                    val orphans = counters.filter { c -> places.none { it.id == c.placeId } }
                    if (orphans.isNotEmpty()) {
                        writeRows("Без помещения", orphans)
                    }
                }
            }
            true
        } catch (e: Exception) {
            Log.e("CsvExporter", "Ошибка экспорта CSV", e)
            false
        }
    }
}