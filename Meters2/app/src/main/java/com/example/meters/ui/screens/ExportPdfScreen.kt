package com.example.meters.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.meters.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportPdfScreen(
    viewModel: MainViewModel,
    navController: NavController
) {
    val context = LocalContext.current
    val places by viewModel.places.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    val months = listOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
        "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь")
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    val years = (currentYear - 10..currentYear + 1).toList()

    var selectedMonthIndex by remember { mutableStateOf(Calendar.getInstance().get(Calendar.MONTH)) }
    var selectedYear by remember { mutableStateOf(currentYear) }
    var landlord by remember { mutableStateOf("") }
    var representative by remember { mutableStateOf("") }
    var selectedPlaceId by remember { mutableStateOf<Int?>(null) }
    var exportAll by remember { mutableStateOf(false) }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var expandedMonth by remember { mutableStateOf(false) }
    var expandedYear by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        landlord = prefs.getString("landlord_name", "") ?: ""
        representative = prefs.getString("representative_name", "") ?: ""
    }

    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    isGenerating = true
                    errorMessage = null
                    val result = if (exportAll) {
                        viewModel.generateAllPlacesActPdf(context, selectedMonthIndex, selectedYear, landlord, representative)
                    } else {
                        viewModel.generateActPdf(context, selectedPlaceId!!, selectedMonthIndex, selectedYear, landlord, representative)
                    }
                    if (result != null) {
                        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                            result.inputStream().use { inputStream ->
                                inputStream.copyTo(outputStream)
                            }
                        }
                        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
                        prefs.edit().putString("landlord_name", landlord).apply()
                        prefs.edit().putString("representative_name", representative).apply()
                        Toast.makeText(context, "PDF сохранён", Toast.LENGTH_SHORT).show()
                        result.delete()
                    } else {
                        errorMessage = "Не удалось создать PDF"
                    }
                } catch (e: Exception) {
                    errorMessage = "Ошибка: ${e.message}"
                } finally {
                    isGenerating = false
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Экспорт в PDF") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Месяц
            ExposedDropdownMenuBox(
                expanded = expandedMonth,
                onExpandedChange = { expandedMonth = it }
            ) {
                OutlinedTextField(
                    value = months[selectedMonthIndex],
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Месяц") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedMonth) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                DropdownMenu(
                    expanded = expandedMonth,
                    onDismissRequest = { expandedMonth = false }
                ) {
                    months.forEachIndexed { index, month ->
                        DropdownMenuItem(
                            text = { Text(month) },
                            onClick = { selectedMonthIndex = index; expandedMonth = false }
                        )
                    }
                }
            }

            // Год
            ExposedDropdownMenuBox(
                expanded = expandedYear,
                onExpandedChange = { expandedYear = it }
            ) {
                OutlinedTextField(
                    value = selectedYear.toString(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Год") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedYear) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                DropdownMenu(
                    expanded = expandedYear,
                    onDismissRequest = { expandedYear = false }
                ) {
                    years.forEach { year ->
                        DropdownMenuItem(
                            text = { Text(year.toString()) },
                            onClick = { selectedYear = year; expandedYear = false }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = landlord,
                onValueChange = { landlord = it },
                label = { Text("Арендодатель") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = representative,
                onValueChange = { representative = it },
                label = { Text("Представитель арендодателя") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = exportAll, onCheckedChange = { exportAll = it })
                Text("Все помещения")
            }

            if (!exportAll) {
                if (places.isEmpty()) {
                    Text("Нет помещений")
                } else {
                    LazyColumn(modifier = Modifier.height(150.dp)) {
                        items(places) { place ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = selectedPlaceId == place.id,
                                    onClick = { selectedPlaceId = place.id }
                                )
                                Text("${place.name} (${place.owner.ifBlank { "без владельца" }})")
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (landlord.isBlank() || representative.isBlank()) {
                        errorMessage = "Заполните арендодателя и представителя"
                        return@Button
                    }
                    if (!exportAll && selectedPlaceId == null) {
                        errorMessage = "Выберите помещение"
                        return@Button
                    }
                    saveFileLauncher.launch("Акт_${System.currentTimeMillis()}.pdf")
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isGenerating
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (isGenerating) "Генерация..." else "Создать PDF")
            }

            errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}