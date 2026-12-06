package com.example.meters.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.meters.data.database.Counter
import com.example.meters.ui.viewmodel.MainViewModel
import android.util.Log

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounterListScreen(
    placeId: Int? = null,
    viewModel: MainViewModel,
    navController: NavController
) {
    val allCounters by viewModel.counters.collectAsState(initial = emptyList())
    val placeCounters by viewModel.getCountersForPlace(placeId ?: 0).collectAsState(initial = emptyList())
    val counters = if (placeId != null && placeId != 0) placeCounters else allCounters

    val places by viewModel.places.collectAsState(initial = emptyList())
    val currentPlace = places.find { it.id == placeId }

    // Состояния для диалога редактирования
    var showEditDialog by remember { mutableStateOf(false) }
    var editingCounter by remember { mutableStateOf<Counter?>(null) }
    var editName by remember { mutableStateOf("") }
    var editType by remember { mutableStateOf("electricity") }
    var editUnit by remember { mutableStateOf("кВт·ч") }
    var editCorrectionFactor by remember { mutableStateOf("1.0") }
    var editDigitLength by remember { mutableStateOf("7") }
    var editSerialNumber by remember { mutableStateOf("") }

    // Состояния для диалога подтверждения удаления
    var showDeleteDialog by remember { mutableStateOf(false) }
    var counterToDelete by remember { mutableStateOf<Counter?>(null) }

    Log.d("CounterList", "placeId=$placeId, currentPlace=${currentPlace?.name}, counters=${counters.size}")

    val error by viewModel.lastError.collectAsState()

    val title = when {
        placeId != null && placeId != 0 && currentPlace != null -> "🏠 ${currentPlace.name}"
        placeId != null && placeId != 0 -> "Помещение #$placeId"
        else -> "Все счётчики"
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    val destination = if (placeId != null && placeId != 0) {
                        "add_counter?placeId=$placeId"
                    } else {
                        "add_counter"
                    }
                    navController.navigate(destination)
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Добавить счётчик")
            }
        },
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (placeId != null && placeId != 0) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            error?.let {
                Snackbar { Text(it) }
            }
            if (counters.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (placeId != null && placeId != 0) "В этом помещении нет счётчиков" else "Нет счётчиков",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            } else {
                LazyColumn {
                    items(counters) { counter ->
                        CounterItem(
                            counter = counter,
                            onDelete = {
                                counterToDelete = counter
                                showDeleteDialog = true
                            },
                            onClick = { navController.navigate("counter_detail/${counter.id}") },
                            onEdit = {
                                // Открываем диалог редактирования
                                editingCounter = counter
                                editName = counter.name
                                editType = counter.type
                                editUnit = counter.unit
                                editCorrectionFactor = counter.correctionFactor.toString()
                                editDigitLength = counter.digitLength.toString()
                                editSerialNumber = counter.serialNumber
                                showEditDialog = true
                            }
                        )
                    }
                }
            }
        }
    }

    // --- ДИАЛОГ РЕДАКТИРОВАНИЯ СЧЁТЧИКА ---
    if (showEditDialog && editingCounter != null) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Редактировать счётчик") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Название") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editSerialNumber,
                        onValueChange = { editSerialNumber = it },
                        label = { Text("Заводской номер") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Тип", style = MaterialTheme.typography.bodySmall)
                    Row {
                        listOf("electricity" to "Свет", "water" to "Вода", "gas" to "Газ").forEach { (typeOption, label) ->
                            FilterChip(
                                selected = editType == typeOption,
                                onClick = { editType = typeOption },
                                label = { Text(label) },
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = editUnit,
                        onValueChange = { editUnit = it },
                        label = { Text("Единица измерения") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editCorrectionFactor,
                        onValueChange = { editCorrectionFactor = it },
                        label = { Text("Поправочный коэффициент") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editDigitLength,
                        onValueChange = { editDigitLength = it },
                        label = { Text("Разрядность") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val factor = editCorrectionFactor.toDoubleOrNull()
                        val digits = editDigitLength.toIntOrNull()
                        if (editName.isNotBlank() && factor != null && digits != null && digits > 0) {
                            // Вызываем updateCounter из ViewModel
                            viewModel.updateCounter(
                                editingCounter!!.id,
                                editName,
                                editType,
                                editUnit,
                                factor,
                                digits,
                                editSerialNumber
                            )
                            showEditDialog = false
                        }
                    }
                ) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    // --- ДИАЛОГ ПОДТВЕРЖДЕНИЯ УДАЛЕНИЯ ---
    if (showDeleteDialog && counterToDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Удалить счётчик?") },
            text = { Text("Вы уверены, что хотите удалить счётчик '${counterToDelete?.name}' вместе со всеми показаниями?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCounter(counterToDelete!!.id)
                        showDeleteDialog = false
                        counterToDelete = null
                    }
                ) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    counterToDelete = null
                }) {
                    Text("Отмена")
                }
            }
        )
    }
}

// --- ЭЛЕМЕНТ СПИСКА СЧЁТЧИКА ---
@Composable
fun CounterItem(
    counter: Counter,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = counter.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Ед.: ${counter.unit}  |  Коэф.: ${counter.correctionFactor}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (counter.serialNumber.isNotBlank()) {
                    Text(
                        text = "Зав. №: ${counter.serialNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
            Row {
                // Кнопка редактирования – вызывает onEdit
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Редактировать")
                }
                // Кнопка удаления – вызывает onDelete
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить")
                }
            }
        }
    }
}