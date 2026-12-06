package com.example.meters.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.meters.ui.theme.ElectricityColor
import com.example.meters.ui.theme.GasColor
import com.example.meters.ui.theme.WaterColor
import java.util.Locale
import kotlin.math.floor

data class MeterTypeInfo(
    val key: String,
    val label: String,
    val defaultUnit: String,
    val icon: ImageVector,
    val accentColor: Color
)

object MeterTypes {
    val all = listOf(
        MeterTypeInfo("electricity", "Свет", "кВт·ч", Icons.Rounded.Bolt, ElectricityColor),
        MeterTypeInfo("water", "Вода", "м³", Icons.Rounded.WaterDrop, WaterColor),
        MeterTypeInfo("gas", "Газ", "м³", Icons.Rounded.LocalFireDepartment, GasColor)
    )

    fun getInfo(type: String): MeterTypeInfo {
        return all.find { it.key == type }
            ?: MeterTypeInfo(type, "Счётчик", "ед.", Icons.Rounded.Speed, Color(0xFF607D8B))
    }
}

fun formatMeterValue(value: Double, digitLength: Int): String {
    val intPart = floor(value).toLong()
    val fracPart = value - intPart
    val paddedInt = String.format(Locale.US, "%0${digitLength.coerceAtLeast(1)}d", intPart)
    return if (fracPart > 0.0001) {
        val fracStr = String.format(Locale.US, "%.2f", value).substringAfter('.')
        "$paddedInt.$fracStr"
    } else {
        paddedInt
    }
}

fun parseNumberInput(raw: String): Double? {
    return raw.trim().replace(',', '.').toDoubleOrNull()
}