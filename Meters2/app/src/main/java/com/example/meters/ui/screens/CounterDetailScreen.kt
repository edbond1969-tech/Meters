package com.example.meters.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.meters.data.database.Reading
import com.example.meters.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounterDetailScreen(
    counterId: Int,
    viewModel: MainViewModel,
    navController: NavController
) {
    val scope = rememberCoroutineScope()
    val counters by viewModel.counters.collectAsState(initial = emptyList())
    val counter = counters.find { it.id == counterId }
    val readings by viewModel.readings.collectAsState()
    var newValue by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var showEditDialog by remember { mutableStateOf(false) }
    var editingReading by remember { mutableStateOf<Reading?>(null) }
    var editValue by remember { mutableStateOf("") }

    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var showTimePicker by remember { mutableStateOf(false) }

    // Состояние для диалога удаления
    var showDeleteDialog by remember { mutableStateOf<Reading?>(null) }

    LaunchedEffect(counterId) {
        viewModel.loadReadings(counterId)
    }

    val lastReading = readings.firstOrNull()
    val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(counter?.name ?: "Счётчик")
                        if (counter?.serialNumber?.isNotBlank() == true) {
                            Text(
                                text = "Зав. №: ${counter.serialNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    }
                },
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
                .padding(16.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Внести показание", style = MaterialTheme.typography.titleMedium)

                    if (lastReading != null) {
                        Text(
                            text = "Последнее: ${lastReading.value} ${counter?.unit ?: ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedTextField(
                        value = newValue,
                        onValueChange = { newValue = it },
                        label = { Text("Новое показание (${counter?.unit ?: "ед."})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("📅 ${SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(selectedDate))}")
                        }
                        TextButton(
                            onClick = { showTimePicker = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("🕒 ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(selectedDate))}")
                        }
                    }

                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }

                    Button(
                        onClick = {
                            val value = newValue.toDoubleOrNull()
                            if (value == null) {
                                error = "Введите корректное число"
                                return@Button
                            }
                            scope.launch {
                                saving = true
                                val success = viewModel.saveReading(counterId, value, selectedDate)
                                saving = false
                                if (success) {
                                    newValue = ""
                                    error = null
                                    selectedDate = System.currentTimeMillis()
                                } else {
                                    error = "Ошибка сохранения"
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving
                    ) {
                        if (saving) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        } else {
                            Text("Сохранить")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("История", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))

            if (readings.isEmpty()) {
                Text("Пока нет показаний", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            } else {
                LazyColumn {
                    items(readings) { reading ->
                        ReadingItem(
                            reading = reading,
                            unit = counter?.unit ?: "",
                            digitLength = counter?.digitLength ?: 7,
                            onEdit = {
                                editingReading = reading
                                editValue = reading.value.toString()
                                showEditDialog = true
                            },
                            onDelete = {
                                showDeleteDialog = reading
                            }
                        )
                    }
                }
            }
        }
    }

    // Диалог подтверждения удаления
    if (showDeleteDialog != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Удалить показание") },
            text = {
                val formattedDate = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                    .format(Date(showDeleteDialog!!.date))
                Text("Вы действительно хотите удалить запись от $formattedDate?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val reading = showDeleteDialog
                        if (reading != null) {
                            scope.launch {
                                val success = viewModel.deleteReading(counterId, reading.id)
                                if (!success) {
                                    error = "Не удалось удалить запись"
                                }
                                showDeleteDialog = null
                            }
                        } else {
                            showDeleteDialog = null
                        }
                    }
                ) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("Отмена")
                }
            }
        )
    }

    // Диалог редактирования
    if (showEditDialog && editingReading != null) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Редактировать показание") },
            text = {
                Column {
                    Text("Текущее значение: ${editingReading?.value}")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editValue,
                        onValueChange = { editValue = it },
                        label = { Text("Новое значение") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val newVal = editValue.toDoubleOrNull()
                        if (newVal == null) return@TextButton
                        scope.launch {
                            val success = viewModel.updateReading(counterId, editingReading!!.id, newVal)
                            if (success) {
                                showEditDialog = false
                                editingReading = null
                            } else {
                                error = "Ошибка обновления"
                            }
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

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            onDateSelected = { timestamp ->
                selectedDate = timestamp
                showDatePicker = false
            }
        )
    }

    if (showTimePicker) {
        TimePickerDialog(
            onDismissRequest = { showTimePicker = false },
            onTimeSelected = { hour, minute ->
                val calendar = Calendar.getInstance().apply { timeInMillis = selectedDate }
                calendar.set(Calendar.HOUR_OF_DAY, hour)
                calendar.set(Calendar.MINUTE, minute)
                selectedDate = calendar.timeInMillis
                showTimePicker = false
            }
        )
    }
}

@Composable
fun ReadingItem(
    reading: Reading,
    unit: String,
    digitLength: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
    val formattedValue = String.format("%0${digitLength}d", reading.value.toInt())
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = dateFormat.format(Date(reading.date)), style = MaterialTheme.typography.bodySmall)
                Text(text = "Сырое: $formattedValue $unit", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "Расход: ${String.format(Locale.getDefault(), "%.2f", reading.adjustedConsumption)} $unit",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (reading.adjustedConsumption > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Редактировать")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(
    onDismissRequest: () -> Unit,
    onDateSelected: (Long) -> Unit
) {
    val datePickerState = rememberDatePickerState()
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Выберите дату") },
        text = {
            DatePicker(
                state = datePickerState,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { onDateSelected(it) }
                    onDismissRequest()
                }
            ) {
                Text("Выбрать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Отмена")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    onDismissRequest: () -> Unit,
    onTimeSelected: (Int, Int) -> Unit
) {
    val calendar = Calendar.getInstance()
    val timePickerState = rememberTimePickerState(
        initialHour = calendar.get(Calendar.HOUR_OF_DAY),
        initialMinute = calendar.get(Calendar.MINUTE)
    )
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Выберите время") },
        text = {
            TimePicker(
                state = timePickerState,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onTimeSelected(timePickerState.hour, timePickerState.minute)
                    onDismissRequest()
                }
            ) {
                Text("Выбрать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Отмена")
            }
        }
    )
}