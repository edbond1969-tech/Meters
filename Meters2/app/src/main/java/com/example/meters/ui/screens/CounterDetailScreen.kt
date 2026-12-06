package com.example.meters.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.meters.data.database.Reading
import com.example.meters.ui.components.MeterTypes
import com.example.meters.ui.components.formatMeterValue
import com.example.meters.ui.components.parseNumberInput
import com.example.meters.ui.viewmodel.CounterDetailViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounterDetailScreen(
    counterId: Int,
    viewModel: CounterDetailViewModel,
    navController: NavController
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val counter by viewModel.counter.collectAsState()
    val readings by viewModel.readings.collectAsState()

    var showAddSheet by remember { mutableStateOf(false) }
    var newValue by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var inputError by remember { mutableStateOf<String?>(null) }
    var selectedDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    var editingReading by remember { mutableStateOf<Reading?>(null) }
    var editValue by remember { mutableStateOf("") }
    var deletingReading by remember { mutableStateOf<Reading?>(null) }

    LaunchedEffect(counterId) {
        viewModel.selectCounter(counterId)
    }

    val lastReading = readings.firstOrNull()
    val typeInfo = MeterTypes.getInfo(counter?.type ?: "electricity")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(counter?.name ?: "Счётчик")
                        if (counter?.serialNumber?.isNotBlank() == true) {
                            Text(
                                text = "Зав. № ${counter?.serialNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    selectedDate = System.currentTimeMillis()
                    inputError = null
                    showAddSheet = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Показание") }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(typeInfo.accentColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(typeInfo.icon, contentDescription = null, tint = typeInfo.accentColor)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Текущее показание",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (lastReading != null) {
                                    "${formatMeterValue(lastReading.value, counter?.digitLength ?: 7)} ${counter?.unit ?: ""}"
                                } else {
                                    "Нет данных"
                                },
                                style = MaterialTheme.typography.titleLarge.merge(
                                    TextStyle(fontFeatureSettings = "tnum")
                                )
                            )
                            Text(
                                text = "Коэф.: ${counter?.correctionFactor ?: 1.0} · Разрядов: ${counter?.digitLength ?: 7}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (readings.size >= 2) {
                item {
                    ConsumptionMiniChart(
                        readings = readings.take(8).reversed(),
                        unit = counter?.unit ?: "",
                        accentColor = typeInfo.accentColor
                    )
                }
            }

            item {
                Text(
                    text = "История показаний (${readings.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (readings.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = "Записей пока нет. Нажмите «+ Показание», чтобы внести первое значение.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(readings, key = { it.id }) { reading ->
                    ReadingItem(
                        reading = reading,
                        unit = counter?.unit ?: "",
                        digitLength = counter?.digitLength ?: 7,
                        onEdit = {
                            editingReading = reading
                            editValue = reading.value.toString()
                        },
                        onDelete = { deletingReading = reading }
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Новое показание", style = MaterialTheme.typography.titleLarge)
                if (lastReading != null) {
                    Text(
                        text = "Предыдущее: ${formatMeterValue(lastReading.value, counter?.digitLength ?: 7)} ${counter?.unit ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = newValue,
                    onValueChange = {
                        newValue = it
                        if (inputError != null) inputError = null
                    },
                    label = { Text("Значение (${counter?.unit ?: "ед."})") },
                    isError = inputError != null,
                    supportingText = inputError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(selectedDate)))
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(selectedDate)))
                    }
                }
                Button(
                    onClick = {
                        val parsed = parseNumberInput(newValue)
                        if (parsed == null || parsed < 0) {
                            inputError = "Введите корректное число"
                            return@Button
                        }
                        scope.launch {
                            saving = true
                            val result = viewModel.saveReading(counterId, parsed, selectedDate)
                            saving = false
                            if (result.isSuccess) {
                                newValue = ""
                                showAddSheet = false
                                snackbarHostState.showSnackbar("Показание сохранено")
                            } else {
                                inputError = "Ошибка сохранения"
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    enabled = !saving
                ) {
                    if (saving) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Сохранить")
                    }
                }
            }
        }
    }

    deletingReading?.let { target ->
        val formattedDate = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(target.date))
        AlertDialog(
            onDismissRequest = { deletingReading = null },
            title = { Text("Удалить показание?") },
            text = { Text("Запись от $formattedDate будет удалена, а расход пересчитан.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            val res = viewModel.deleteReading(counterId, target.id)
                            deletingReading = null
                            if (res.isFailure) {
                                snackbarHostState.showSnackbar("Не удалось удалить запись")
                            }
                        }
                    }
                ) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingReading = null }) { Text("Отмена") }
            }
        )
    }

    editingReading?.let { target ->
        AlertDialog(
            onDismissRequest = { editingReading = null },
            title = { Text("Редактировать показание") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Текущее значение: ${target.value}")
                    OutlinedTextField(
                        value = editValue,
                        onValueChange = { editValue = it },
                        label = { Text("Новое значение") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val newVal = parseNumberInput(editValue) ?: return@TextButton
                        scope.launch {
                            val res = viewModel.updateReading(counterId, target.id, newVal)
                            editingReading = null
                            if (res.isFailure) {
                                snackbarHostState.showSnackbar("Ошибка обновления")
                            }
                        }
                    }
                ) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingReading = null }) { Text("Отмена") }
            }
        )
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            onDateSelected = { timestamp ->
                val oldCal = Calendar.getInstance().apply { timeInMillis = selectedDate }
                val newCal = Calendar.getInstance().apply { timeInMillis = timestamp }
                newCal.set(Calendar.HOUR_OF_DAY, oldCal.get(Calendar.HOUR_OF_DAY))
                newCal.set(Calendar.MINUTE, oldCal.get(Calendar.MINUTE))
                selectedDate = newCal.timeInMillis
                showDatePicker = false
            }
        )
    }

    if (showTimePicker) {
        TimePickerDialog(
            onDismissRequest = { showTimePicker = false },
            onTimeSelected = { hour, minute ->
                val cal = Calendar.getInstance().apply { timeInMillis = selectedDate }
                cal.set(Calendar.HOUR_OF_DAY, hour)
                cal.set(Calendar.MINUTE, minute)
                selectedDate = cal.timeInMillis
                showTimePicker = false
            }
        )
    }
}

@Composable
private fun ConsumptionMiniChart(
    readings: List<Reading>,
    unit: String,
    accentColor: androidx.compose.ui.graphics.Color
) {
    val maxVal = readings.maxOfOrNull { it.adjustedConsumption.coerceAtLeast(0.0) }?.takeIf { it > 0 } ?: 1.0
    val shortDate = SimpleDateFormat("dd.MM", Locale.getDefault())

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Динамика расхода ($unit)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
            ) {
                val count = readings.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.52f).coerceAtMost(36.dp.toPx())
                readings.forEachIndexed { index, r ->
                    val ratio = (r.adjustedConsumption.coerceAtLeast(0.0) / maxVal).toFloat()
                    val barHeight = (size.height * ratio).coerceAtLeast(4.dp.toPx())
                    val left = index * slotWidth + (slotWidth - barWidth) / 2f
                    val top = size.height - barHeight
                    drawRoundRect(
                        color = accentColor.copy(alpha = if (index == readings.lastIndex) 1f else 0.55f),
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                readings.forEach { r ->
                    Text(
                        text = shortDate.format(Date(r.date)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadingItem(
    reading: Reading,
    unit: String,
    digitLength: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
    val formattedValue = formatMeterValue(reading.value, digitLength)
    val isNegative = reading.adjustedConsumption < 0

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dateFormat.format(Date(reading.date)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$formattedValue $unit",
                    style = MaterialTheme.typography.titleMedium.merge(
                        TextStyle(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold)
                    )
                )
                Text(
                    text = "Расход: ${String.format(Locale.getDefault(), "%.2f", reading.adjustedConsumption)} $unit",
                    style = MaterialTheme.typography.bodyMedium,
                    color = when {
                        isNegative -> MaterialTheme.colorScheme.error
                        reading.adjustedConsumption > 0 -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Редактировать")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Удалить",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                    )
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
        text = { DatePicker(state = datePickerState, modifier = Modifier.fillMaxWidth()) },
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let(onDateSelected)
                    onDismissRequest()
                }
            ) { Text("Выбрать") }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text("Отмена") }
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
        text = { TimePicker(state = timePickerState, modifier = Modifier.fillMaxWidth()) },
        confirmButton = {
            TextButton(
                onClick = {
                    onTimeSelected(timePickerState.hour, timePickerState.minute)
                    onDismissRequest()
                }
            ) { Text("Выбрать") }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text("Отмена") }
        }
    )
}