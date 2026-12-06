package com.example.meters.utils

import android.content.Context
import com.example.meters.data.database.Counter
import com.example.meters.data.database.Place
import com.example.meters.data.database.Reading
import com.example.meters.ui.screens.SummaryItem
import jxl.Workbook
import jxl.write.Label
import jxl.write.WritableSheet
import jxl.write.WritableWorkbook
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class ExcelExporter(private val context: Context) {

    private val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())

    // ---- ЭКСПОРТ ВСЕХ ПОКАЗАНИЙ (с группировкой по датам) ----
    fun exportToExcel(
        readingsByCounter: Map<Int, List<Reading>>,
        counters: List<Counter>,
        places: List<Place>,
        fileName: String = "export_${System.currentTimeMillis()}"
    ): File? {
        return try {
            if (readingsByCounter.isEmpty()) {
                println("📊 ExcelExporter: нет данных для экспорта")
                return null
            }

            println("📊 ExcelExporter: экспортируем данные")

            val file = File(context.cacheDir, "$fileName.xls")
            val workbook: WritableWorkbook = Workbook.createWorkbook(file)
            val sheet: WritableSheet = workbook.createSheet("Показания", 0)

            // ---- 1. Собираем все уникальные даты ----
            val allDates = mutableSetOf<Long>()
            for ((_, readings) in readingsByCounter) {
                for (reading in readings) {
                    allDates.add(reading.date)
                }
            }
            val sortedDates = allDates.sorted()

            if (sortedDates.isEmpty()) {
                println("📊 ExcelExporter: нет дат")
                return null
            }

            // ---- 2. Заголовки ----
            var colNum = 0
            sheet.addCell(Label(colNum++, 0, "Помещение"))
            sheet.addCell(Label(colNum++, 0, "Счётчик"))
            for (date in sortedDates) {
                sheet.addCell(Label(colNum++, 0, dateFormat.format(Date(date))))
            }

            // ---- 3. Заполняем данные ----
            var rowNum = 1

            // Сначала идут помещения с привязкой
            for (place in places) {
                val countersForPlace = counters.filter { it.placeId == place.id }
                if (countersForPlace.isEmpty()) continue

                // Заголовок помещения
                sheet.addCell(Label(0, rowNum, "🏠 ${place.name}"))
                rowNum++

                // Для каждого счётчика — строка
                for (counter in countersForPlace) {
                    val readings = readingsByCounter[counter.id] ?: emptyList()
                    val readingsMap = readings.associateBy { it.date }

                    sheet.addCell(Label(0, rowNum, "")) // пусто под названием помещения
                    sheet.addCell(Label(1, rowNum, counter.name))

                    var colIndex = 2
                    for (date in sortedDates) {
                        val reading = readingsMap[date]
                        val value = reading?.value ?: 0.0
                        sheet.addCell(jxl.write.Number(colIndex++, rowNum, value))
                    }
                    rowNum++
                }

                // Пустая строка между помещениями
                rowNum++
            }

            // ---- 4. Счётчики без помещения ----
            val noPlaceCounters = counters.filter { it.placeId == 0 }
            if (noPlaceCounters.isNotEmpty()) {
                sheet.addCell(Label(0, rowNum, "🏠 Без помещения"))
                rowNum++
                for (counter in noPlaceCounters) {
                    val readings = readingsByCounter[counter.id] ?: emptyList()
                    val readingsMap = readings.associateBy { it.date }

                    sheet.addCell(Label(0, rowNum, ""))
                    sheet.addCell(Label(1, rowNum, counter.name))

                    var colIndex = 2
                    for (date in sortedDates) {
                        val reading = readingsMap[date]
                        val value = reading?.value ?: 0.0
                        sheet.addCell(jxl.write.Number(colIndex++, rowNum, value))
                    }
                    rowNum++
                }
            }

            workbook.write()
            workbook.close()
            println("📊 ExcelExporter: файл сохранён: ${file.absolutePath}")
            file
        } catch (e: Exception) {
            println("📊 ExcelExporter: ошибка - ${e.message}")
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
            if (summaryItems.isEmpty()) {
                println("📊 ExcelExporter: summaryItems пуст")
                return null
            }

            println("📊 ExcelExporter: экспортируем ${summaryItems.size} групп")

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
                    sheet.addCell(Label(4, rowNum, reading?.value?.toString() ?: "0.0"))
                    sheet.addCell(Label(5, rowNum, if (reading != null) dateFormat.format(Date(reading.date)) else ""))
                    sheet.addCell(Label(6, rowNum, counterItem.consumption.toString()))
                    sheet.addCell(Label(7, rowNum, counter.correctionFactor.toString()))
                    rowNum++
                }
            }

            workbook.write()
            workbook.close()
            println("📊 ExcelExporter: файл сохранён: ${file.absolutePath}")
            file
        } catch (e: Exception) {
            println("📊 ExcelExporter: ошибка - ${e.message}")
            e.printStackTrace()
            null
        }
    }
}