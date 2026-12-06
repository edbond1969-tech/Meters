package com.example.meters.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.meters.ui.viewmodel.ReportsViewModel
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportPdfScreen(
    viewModel: ReportsViewModel,
    navController: NavController
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val places by viewModel.places.collectAsState()
    val savedSettings by viewModel.settingsRepository.settings.collectAsState()

    val months = listOf(
        "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
        "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    )
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    val years = (currentYear - 10..currentYear + 1).toList()

    var selectedMonthIndex by remember { mutableStateOf(Calendar.getInstance().get(Calendar.MONTH)) }
    var selectedYear by remember { mutableStateOf(currentYear) }
    var landlord by remember(savedSettings.landlord) { mutableStateOf(savedSettings.landlord) }
    var representative by remember(savedSettings.landlordRepresentative) {
        mutableStateOf(savedSettings.landlordRepresentative)
    }
    var selectedPlaceId by remember { mutableStateOf<Int?>(null) }
    var exportAll by remember { mutableStateOf(false) }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var expandedMonth by remember { mutableStateOf(false) }
    var expandedYear by remember { mutableStateOf(false) }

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
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            result.inputStream().use { input -> input.copyTo(out) }
                        }
                        viewModel.settingsRepository.saveActSigners(landlord, representative)
                        result.delete()
                        snackbarHostState.showSnackbar("PDF сохранён")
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
                title = { Text("Экспорт акта в PDF") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expandedMonth,
                    onExpandedChange = { expandedMonth = it },
                    modifier = Modifier.weight(1.4f)
                ) {
                    OutlinedTextField(
                        value = months[selectedMonthIndex],
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Месяц") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedMonth) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(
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

                ExposedDropdownMenuBox(
                    expanded = expandedYear,
                    onExpandedChange = { expandedYear = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedYear.toString(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Год") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedYear) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { exportAll = !exportAll }
            ) {
                Checkbox(checked = exportAll, onCheckedChange = { exportAll = it })
                Text("Сформировать по всем помещениям")
            }

            if (!exportAll) {
                if (places.isEmpty()) {
                    Text("Нет помещений", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            places.forEach { place ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedPlaceId = place.id }
                                        .padding(vertical = 4.dp)
                                ) {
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
            }

            errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }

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
                    saveFileLauncher.launch("Акт_${months[selectedMonthIndex]}_$selectedYear.pdf")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                enabled = !isGenerating
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (isGenerating) "Генерация..." else "Создать PDF")
            }
        }
    }
}