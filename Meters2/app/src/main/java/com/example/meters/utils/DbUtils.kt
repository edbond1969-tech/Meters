package com.example.meters.utils

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object DbUtils {

    fun getDatabaseFile(context: Context): File {
        return context.getDatabasePath("meter_db")
    }

    fun copyDatabaseToTemp(context: Context): File? {
        val dbFile = getDatabaseFile(context)
        if (!dbFile.exists()) return null
        val tempFile = File(context.cacheDir, "meters_backup_${System.currentTimeMillis()}.db")
        tempFile.delete()
        FileInputStream(dbFile).use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
            }
        }
        return tempFile
    }

    fun restoreDatabaseFromUri(context: Context, uri: Uri): Boolean {
        return try {
            println("📂 Восстановление начато")

            val dbFile = getDatabaseFile(context)
            println("📂 Путь к БД: ${dbFile.absolutePath}")

            dbFile.parentFile?.mkdirs()
            if (dbFile.exists()) {
                dbFile.delete()
                println("📂 Старая БД удалена")
            }

            // Копируем файл бэкапа
            context.contentResolver.openInputStream(uri)?.use { input ->
                println("📂 Копирование файла...")
                FileOutputStream(dbFile).use { output ->
                    input.copyTo(output)
                }
                println("📂 Файл скопирован, размер: ${dbFile.length()} байт")
            } ?: run {
                println("❌ Не удалось открыть URI: $uri")
                return false
            }

            // ---- ПРОВЕРКА: что в бэкапе есть данные ----
            try {
                println("📂 Проверка содержимого бэкапа...")
                val checkDb = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)

                // Проверяем таблицы
                val tables = listOf("places", "counters", "readings")
                for (table in tables) {
                    try {
                        val cursor = checkDb.rawQuery("SELECT COUNT(*) FROM $table", null)
                        var count = 0
                        if (cursor.moveToFirst()) {
                            count = cursor.getInt(0)
                        }
                        cursor.close()
                        println("📂 Таблица $table: $count записей")
                    } catch (e: Exception) {
                        println("📂 Таблица $table: не существует")
                    }
                }

                // Если таблицы places нет — создаём
                var hasPlacesTable = false
                var cursor = checkDb.rawQuery(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name='places'",
                    null
                )
                if (cursor.moveToFirst()) {
                    hasPlacesTable = true
                }
                cursor.close()
                checkDb.close()

                if (!hasPlacesTable) {
                    println("📂 Таблица places отсутствует в бэкапе")
                }
            } catch (e: Exception) {
                println("❌ Ошибка проверки бэкапа: ${e.message}")
            }

            // ---- ОБНОВЛЕНИЕ СХЕМЫ ----
            try {
                val db = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)

                // Проверяем таблицу places
                var hasPlacesTable = false
                var cursor = db.rawQuery(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name='places'",
                    null
                )
                if (cursor.moveToFirst()) {
                    hasPlacesTable = true
                }
                cursor.close()

                if (!hasPlacesTable) {
                    // Если таблицы нет — создаём
                    db.execSQL("""
                        CREATE TABLE places (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            name TEXT NOT NULL,
                            owner TEXT NOT NULL DEFAULT '',
                            address TEXT NOT NULL DEFAULT ''
                        )
                    """)
                    println("📂 Таблица places создана")
                } else {
                    // Добавляем недостающие колонки
                    cursor = db.rawQuery("PRAGMA table_info(places)", null)
                    val columns = mutableListOf<String>()
                    while (cursor.moveToNext()) {
                        columns.add(cursor.getString(1))
                    }
                    cursor.close()

                    if (!columns.contains("owner")) {
                        db.execSQL("ALTER TABLE places ADD COLUMN owner TEXT NOT NULL DEFAULT ''")
                        println("📂 Колонка owner добавлена")
                    }

                    if (!columns.contains("address")) {
                        db.execSQL("ALTER TABLE places ADD COLUMN address TEXT NOT NULL DEFAULT ''")
                        println("📂 Колонка address добавлена")
                    }
                }

                // Проверяем counters
                var hasDigitLength = false
                cursor = db.rawQuery("PRAGMA table_info(counters)", null)
                while (cursor.moveToNext()) {
                    if (cursor.getString(1) == "digitLength") {
                        hasDigitLength = true
                    }
                }
                cursor.close()
                if (!hasDigitLength) {
                    db.execSQL("ALTER TABLE counters ADD COLUMN digitLength INTEGER NOT NULL DEFAULT 7")
                    println("📂 Колонка digitLength добавлена")
                }

                // Проверяем readings
                var hasAdjustedConsumption = false
                cursor = db.rawQuery("PRAGMA table_info(readings)", null)
                while (cursor.moveToNext()) {
                    if (cursor.getString(1) == "adjustedConsumption") {
                        hasAdjustedConsumption = true
                    }
                }
                cursor.close()
                if (!hasAdjustedConsumption) {
                    db.execSQL("ALTER TABLE readings ADD COLUMN adjustedConsumption REAL NOT NULL DEFAULT 0.0")
                    println("📂 Колонка adjustedConsumption добавлена")
                }

                db.close()
            } catch (e: Exception) {
                println("❌ Ошибка при обновлении схемы: ${e.message}")
            }

            println("📂 Восстановление завершено")
            true
        } catch (e: Exception) {
            println("❌ Ошибка восстановления: ${e.message}")
            e.printStackTrace()
            false
        }
    }
}