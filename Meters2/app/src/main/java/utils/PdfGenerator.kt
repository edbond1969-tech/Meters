package com.example.meters.utils

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.util.Log
import com.example.meters.data.database.Counter
import com.example.meters.data.database.Place
import com.example.meters.data.database.Reading
import java.io.File
import java.io.FileOutputStream

/**
 * Класс для генерации PDF-актов.
 * Не зависит от Context — принимает OutputStream или File для записи.
 */
class PdfGenerator {

    /**
     * Генерирует PDF-акт для одного помещения и сохраняет в файл.
     */
    fun generateActPdf(
        place: Place,
        counters: List<Counter>,
        readings: Map<Int, Pair<Reading?, Reading?>>,
        month: Int,
        year: Int,
        landlord: String,
        landlordRepresentative: String,
        outputFile: File
    ): Boolean {
        return try {
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val firstHeight = drawAct(
                canvas, place, counters, readings, month, year,
                landlord, landlordRepresentative, 0f
            )

            val lineY = firstHeight + 15f
            canvas.drawLine(30f, lineY, 565f, lineY, Paint().apply {
                color = android.graphics.Color.BLACK
                strokeWidth = 1f
            })

            drawAct(
                canvas, place, counters, readings, month, year,
                landlord, landlordRepresentative, lineY + 10f
            )

            document.finishPage(page)

            FileOutputStream(outputFile).use { fos ->
                document.writeTo(fos)
            }
            document.close()

            Log.d("PdfGenerator", "PDF создан: ${outputFile.absolutePath}")
            true
        } catch (e: Exception) {
            Log.e("PdfGenerator", "Ошибка генерации PDF: ${e.message}", e)
            false
        }
    }

    /**
     * Рисует один акт на заданном Canvas со смещением по Y.
     * Возвращает высоту, занятую актом.
     */
    private fun drawAct(
        canvas: Canvas,
        place: Place,
        counters: List<Counter>,
        readings: Map<Int, Pair<Reading?, Reading?>>,
        month: Int,
        year: Int,
        landlord: String,
        landlordRepresentative: String,
        offsetY: Float
    ): Float {
        val paint = Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 10f
            isAntiAlias = true
        }
        val titlePaint = Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 14f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 8f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val tablePaint = Paint().apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = android.graphics.Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.5f
        }

        var y = 20f + offsetY
        val xStart = 30f
        val pageWidth = 595f

        val monthName = listOf(
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
        )[month]

        // Заголовок
        canvas.drawText("Акт снятия показаний", pageWidth / 2, y, titlePaint)
        y += 20f
        canvas.drawText("за $monthName $year г.", pageWidth / 2, y, titlePaint)
        y += 22f

        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 10f

        val tenantName = place.owner.takeIf { it.isNotBlank() } ?: "________"

        // ---- Арендодатель (одна строка) ----
        canvas.drawText("Арендодатель: $landlord", xStart, y, paint)
        y += 16f

        // ---- Арендатор (две строки) ----
        canvas.drawText("Арендатор:", xStart, y, paint)
        y += 14f
        canvas.drawText(tenantName, xStart + 20f, y, paint)
        y += 20f   // отступ перед таблицей

        // ---- Таблица ----
        // Ширины колонок увеличены, чтобы номера счётчиков и заводские номера
        // помещались целиком. Сумма = 535px (укладывается в 30..565)
        //                                             №   Счётчик  Зав.№  Нач.  Кон.  Разн.  Коэф.  Расх.  Ед.
        val colWidths = floatArrayOf(25f, 90f, 120f, 55f, 55f, 50f, 40f, 50f, 50f)
        val headers = arrayOf(
            "№", "Счётчик", "Зав. №", "Нач. показ.", "Кон. показ.",
            "Разница", "Коэф.", "Расход", "Ед. изм."
        )

        var x = xStart
        val rowHeight = 18f
        var rowY = y

        paint.textSize = 8f
        boldPaint.textSize = 8f

        // Заголовки таблицы
        for (i in headers.indices) {
            canvas.drawRect(x, rowY, x + colWidths[i], rowY + rowHeight, tablePaint)
            canvas.drawRect(x, rowY, x + colWidths[i], rowY + rowHeight, borderPaint)
            // Автоподбор размера шрифта под ширину ячейки
            drawTextFitInCell(canvas, headers[i], x, rowY + 12f, colWidths[i], boldPaint)
            x += colWidths[i]
        }
        rowY += rowHeight

        // Данные таблицы
        var rowNum = 1
        for (counter in counters) {
            val readingPair = readings[counter.id]
            val startValue = readingPair?.first?.value ?: 0.0
            val endValue = readingPair?.second?.value ?: 0.0
            val diff = endValue - startValue
            val consumption = diff * counter.correctionFactor

            x = xStart
            val rowData = arrayOf(
                rowNum.toString(),
                counter.name,
                counter.serialNumber.takeIf { it.isNotBlank() } ?: "—",
                "%.1f".format(startValue),
                "%.1f".format(endValue),
                "%.1f".format(diff),
                "%.1f".format(counter.correctionFactor),
                "%.1f".format(consumption),
                counter.unit
            )

            for (i in rowData.indices) {
                canvas.drawRect(x, rowY, x + colWidths[i], rowY + rowHeight, tablePaint)
                canvas.drawRect(x, rowY, x + colWidths[i], rowY + rowHeight, borderPaint)
                // Автоподбор размера шрифта под ширину ячейки
                drawTextFitInCell(canvas, rowData[i], x, rowY + 12f, colWidths[i], paint)
                x += colWidths[i]
            }
            rowY += rowHeight
            rowNum++
        }

        // ---- Подписи сторон с автоматическим переносом длинных имён ----
        rowY += 12f
        paint.textSize = 10f
        canvas.drawText("Подписи сторон:", xStart, rowY, paint)
        rowY += 18f

        val smallPaint = Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 8f
            isAntiAlias = true
        }

        // === Представитель Арендодателя ===
        canvas.drawText("Представитель Арендодателя:", xStart, rowY, paint)
        rowY += 16f
        val repLines = splitLongText(landlordRepresentative, 250f, paint)
        for (line in repLines) {
            canvas.drawText(line, xStart, rowY, paint)
            if (line == repLines.last()) {
                // Рисуем линию на этой же строке после имени
                canvas.drawText("_________________", xStart + 260f, rowY, paint)
            }
            rowY += 16f
        }
        // Дополнительный отступ перед (подпись)
        rowY += 4f
        canvas.drawText("(подпись)", xStart + 260f, rowY, smallPaint)
        rowY += 20f // отступ до следующего блока

        // === Представитель Арендатора ===
        canvas.drawText("Представитель Арендатора:", xStart, rowY, paint)
        rowY += 16f
        val tenantLines = splitLongText(tenantName, 250f, paint)
        for (line in tenantLines) {
            canvas.drawText(line, xStart, rowY, paint)
            if (line == tenantLines.last()) {
                canvas.drawText("_________________", xStart + 260f, rowY, paint)
            }
            rowY += 16f
        }
        rowY += 4f
        canvas.drawText("(подпись)", xStart + 260f, rowY, smallPaint)

        return rowY + 10f
    }

    /**
     * Рисует текст в ячейке таблицы, автоматически уменьшая размер шрифта,
     * если текст шире доступной ширины ячейки (минус отступы).
     * Это гарантирует, что длинные номера счётчиков и заводские номера
     * поместятся целиком и не вылезут за границы.
     */
    private fun drawTextFitInCell(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        cellWidth: Float,
        basePaint: Paint,
        padding: Float = 3f
    ) {
        val available = cellWidth - padding * 2
        val paint = Paint(basePaint)
        var size = basePaint.textSize
        // Уменьшаем шрифт, пока текст не влезет (минимум 5f)
        while (paint.measureText(text) > available && size > 5f) {
            size -= 0.5f
            paint.textSize = size
        }
        canvas.drawText(text, x + padding, y, paint)
    }

    /**
     * Разбивает длинный текст на строки, каждая не длиннее maxWidth пикселей.
     * Разбиение происходит по последнему пробелу перед превышением.
     * Если текст помещается в одну строку, возвращает список из одного элемента.
     */
    private fun splitLongText(text: String, maxWidth: Float, paint: Paint): List<String> {
        if (text.isEmpty()) return listOf("")
        val fullWidth = paint.measureText(text)
        if (fullWidth <= maxWidth) {
            return listOf(text)
        }
        // Ищем последний пробел до maxWidth
        var splitIndex = 0
        var currentWidth = 0f
        for (i in text.indices) {
            val charWidth = paint.measureText(text[i].toString())
            if (currentWidth + charWidth > maxWidth) {
                splitIndex = i
                break
            }
            currentWidth += charWidth
        }
        if (splitIndex == 0 || splitIndex >= text.length) {
            splitIndex = text.length / 2
        } else {
            var lastSpace = text.lastIndexOf(' ', splitIndex - 1)
            if (lastSpace == -1) {
                lastSpace = splitIndex
            }
            splitIndex = lastSpace
        }
        val firstPart = text.substring(0, splitIndex).trim()
        val secondPart = text.substring(splitIndex).trim()
        return if (secondPart.isNotEmpty()) {
            listOf(firstPart, secondPart)
        } else {
            listOf(firstPart)
        }
    }

    /**
     * Генерирует PDF-акты для ВСЕХ помещений (каждое на отдельной странице)
     * и сохраняет в один файл.
     */
    fun generateAllPlacesActPdf(
        places: List<Place>,
        countersMap: Map<Int, List<Counter>>,
        readingsMap: Map<Int, Pair<Reading?, Reading?>>,
        month: Int,
        year: Int,
        landlord: String,
        landlordRepresentative: String,
        outputFile: File
    ): Boolean {
        return try {
            val document = PdfDocument()

            for (place in places) {
                val counters = countersMap[place.id] ?: emptyList()
                if (counters.isEmpty()) continue

                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas

                val firstHeight = drawAct(
                    canvas, place, counters, readingsMap, month, year,
                    landlord, landlordRepresentative, 0f
                )
                val lineY = firstHeight + 15f
                canvas.drawLine(30f, lineY, 565f, lineY, Paint().apply {
                    color = android.graphics.Color.BLACK
                    strokeWidth = 1f
                })
                drawAct(
                    canvas, place, counters, readingsMap, month, year,
                    landlord, landlordRepresentative, lineY + 10f
                )

                document.finishPage(page)
            }

            FileOutputStream(outputFile).use { fos ->
                document.writeTo(fos)
            }
            document.close()

            Log.d("PdfGenerator", "Общий PDF создан: ${outputFile.absolutePath}")
            true
        } catch (e: Exception) {
            Log.e("PdfGenerator", "Ошибка генерации общего PDF: ${e.message}", e)
            false
        }
    }
}