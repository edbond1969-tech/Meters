package com.example.meters.utils

import android.content.Context
import com.example.meters.data.database.Counter
import com.example.meters.data.database.Place
import com.example.meters.data.database.Reading
import com.example.meters.ui.model.SummaryItem
import jxl.Workbook
import jxl.write.Label
import jxl.write.WritableSheet
import jxl.write.WritableWorkbook
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class ExcelExporter(private val context: Context) {
    private val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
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

    // ---- ЭКСПОРТ ВСЕХ ПОКАЗАНИЙ (группировка по месяцам) ----
    fun exportToExcel(
        readingsByCounter: Map<Int, List<Reading>>,
        counters: List<Counter>,
        places: List<Place>,
        fileName: String = "export_${System.currentTimeMillis()}"
    ): File? {
        return try {
            if (readingsByCounter.isEmpty()) return null

            val sortedMonthKeys = readingsByCounter.values
                .flatten()
                .map { monthKey(it.date) }
                .distinct()
                .sorted()
            if (sortedMonthKeys.isEmpty()) return null

            val file = File(context.cacheDir, "$fileName.xls")
            val workbook: WritableWorkbook = Workbook.createWorkbook(file)
            val sheet: WritableSheet = workbook.createSheet("Показания", 0)

            var colNum = 0
            sheet.addCell(Label(colNum++, 0, "Помещение"))
            sheet.addCell(Label(colNum++, 0, "Счётчик"))
            sheet.addCell(Label(colNum++, 0, "Ед."))
            for (key in sortedMonthKeys) {
                sheet.addCell(Label(colNum++, 0, formatMonthLabel(key)))
            }

            var rowNum = 1

            fun writeCounterRows(placeTitle: String, placeCounters: List<Counter>) {
                sheet.addCell(Label(0, rowNum, placeTitle))
                rowNum++

                for (counter in placeCounters) {
                    val readings = (readingsByCounter[counter.id] ?: emptyList()).sortedBy { it.date }
                    val byMonth = mutableMapOf<Int, Double>()
                    for (r in readings) {
                        byMonth[monthKey(r.date)] = r.value
                    }

                    sheet.addCell(Label(0, rowNum, ""))
                    sheet.addCell(Label(1, rowNum, counter.name))
                    sheet.addCell(Label(2, rowNum, counter.unit))

                    var colIndex = 3
                    for (key in sortedMonthKeys) {
                        val value = byMonth[key]
                        if (value != null) {
                            sheet.addCell(jxl.write.Number(colIndex, rowNum, value))
                        } else {
                            sheet.addCell(Label(colIndex, rowNum, ""))
                        }
                        colIndex++
                    }
                    rowNum++
                }
                rowNum++
            }

            for (place in places) {
                val countersForPlace = counters.filter { it.placeId == place.id }
                if (countersForPlace.isNotEmpty()) {
                    writeCounterRows(place.name, countersForPlace)
                }
            }

            val noPlaceCounters = counters.filter { c -> places.none { it.id == c.placeId } }
            if (noPlaceCounters.isNotEmpty()) {
                writeCounterRows("Без помещения", noPlaceCounters)
            }

            workbook.write()
            workbook.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ---- ЭКСПОРТ СВОДКИ (последние показания) ----
    fun exportSummaryToExcel(
        summaryItems: List<SummaryItem>,
        fileName: String = "summary_${System.currentTimeMillis()}"
    ): File? {
        return try {
            if (summaryItems.isEmpty()) return null

            val file = File(context.cacheDir, "$fileName.xls")
            val workbook: WritableWorkbook = Workbook.createWorkbook(file)
            val sheet: WritableSheet = workbook.createSheet("Сводка", 0)

            val headers = arrayOf("Помещение", "Счётчик", "Тип", "Единица", "Последнее показание", "Дата", "Расход", "Коэф.")
            headers.forEachIndexed { i, title ->
                sheet.addCell(Label(i, 0, title))
            }

            var rowNum = 1
            for (item in summaryItems) {
                val placeName = item.place.name
                for (counterItem in item.countersWithReadings) {
                    val counter = counterItem.counter
                    val reading = counterItem.lastReading
                    sheet.addCell(Label(0, rowNum, placeName))
                    sheet.addCell(Label(1, rowNum, counter.name))
                    sheet.addCell(Label(2, rowNum, counter.type))
                    sheet.addCell(Label(3, rowNum, counter.unit))
                    sheet.addCell(Label(4, rowNum, reading?.value?.toString() ?: ""))
                    sheet.addCell(Label(5, rowNum, if (reading != null) dateFormat.format(Date(reading.date)) else ""))
                    sheet.addCell(Label(6, rowNum, counterItem.consumption.toString()))
                    sheet.addCell(Label(7, rowNum, counter.correctionFactor.toString()))
                    rowNum++
                }
            }

            workbook.write()
            workbook.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}