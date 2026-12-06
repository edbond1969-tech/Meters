package com.example.meters.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    val counter by remember(counterId) {
        viewModel.observeCounter(counterId)
    }.collectAsState(initial = null)

    val readings by remember(counterId) {
        viewModel.observeReadings(counterId)
    }.collectAsState(initial = emptyList())

    var newValue by remember(counterId) { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var inputError by remember { mutableStateOf<String?>(null) }
    var selectedDate by remember(counterId) { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    var editingReading by remember { mutableStateOf<Reading?>(null) }
    var editValue by remember { mutableStateOf("") }
    var deletingReading by remember { mutableStateOf<Reading?>(null) }

    val lastReading = readings.firstOrNull()
    val typeInfo = MeterTypes.getInfo(counter?.type ?: "electricity")
    val unit = counter?.unit ?: ""
    val digitLength = counter?.digitLength ?: 7
    val factor = counter?.correctionFactor ?: 1.0

    val parsedPreview = parseNumberInput(newValue)
    val previewConsumption = if (parsedPreview != null && parsedPreview >= 0 && lastReading != null) {
        (parsedPreview - lastReading.value) * factor
    } else {
        null
    }

    fun submitReading() {
        val parsed = parseNumberInput(newValue)
        if (parsed == null || parsed < 0) {
            inputError = "Введите корректное число"
            return
        }
        focusManager.clearFocus()
        scope.launch {
            saving = true
            val result = viewModel.saveReading(counterId, parsed, selectedDate)
            saving = false
            if (result.isSuccess) {
                newValue = ""
                inputError = null
                selectedDate = System.currentTimeMillis()
                listState.animateScrollToItem(0)
                snackbarHostState.showSnackbar("Показание сохранено")
            } else {
                inputError = result.exceptionOrNull()?.localizedMessage ?: "Ошибка сохранения"
            }
        }
    }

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
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "entry_card") {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(typeInfo.accentColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(typeInfo.icon, contentDescription = null, tint = typeInfo.accentColor)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Внести показание",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (lastReading != null) {
                                        "Предыдущее: ${formatMeterValue(lastReading.value, digitLength)} $unit"
                                    } else {
                                        "Показаний пока нет · Коэф.: $factor"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (lastReading != null) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = newValue,
                            onValueChange = {
                                newValue = it
                                if (inputError != null) inputError = null
                            },
                            label = { Text("Новое значение (${unit.ifBlank { "ед." }})") },
                            isError = inputError != null,
                            supportingText = when {
                                inputError != null -> {
                                    { Text(inputError!!) }
                                }
                                previewConsumption != null -> {
                                    {
                                        Text(
                                            text = "Расчётный расход: ${String.format(Locale.getDefault(), "%.2f", previewConsumption)} $unit",
                                            color = if (previewConsumption < 0) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
                                    }
                                }
                                else -> null
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { if (!saving) submitReading() }
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !saving
                        )

                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !saving
                        ) {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Дата: ${SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(selectedDate))}")
                        }

                        Button(
                            onClick = { submitReading() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            enabled = !saving
                        ) {
                            if (saving) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Сохранить показание")
                            }
                        }
                    }
                }
            }

            item(key = "history_header") {
                Text(
                    text = "Показания (${readings.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (readings.isEmpty()) {
                item(key = "empty_state") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = "Записей пока нет. Введите значение выше и нажмите «Сохранить показание».",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(readings, key = { _, item -> item.id }) { index, reading ->
                    ReadingItem(
                        reading = reading,
                        unit = unit,
                        digitLength = digitLength,
                        isLatest = index == 0,
                        onEdit = {
                            editingReading = reading
                            editValue = reading.value.toString()
                        },
                        onDelete = { deletingReading = reading }
                    )
                }
            }

            if (readings.size >= 2) {
                item(key = "chart") {
                    ConsumptionMiniChart(
                        readings = readings.take(8).reversed(),
                        unit = unit,
                        accentColor = typeInfo.accentColor
                    )
                }
            }
        }
    }

    deletingReading?.let { target ->
        val formattedDate = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(target.date))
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
                    Text("Текущее значение: ${formatMeterValue(target.value, digitLength)} $unit")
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
        MeterDatePickerDialog(
            initialDateMillis = selectedDate,
            onDismissRequest = { showDatePicker = false },
            onDateSelected = { utcMidnightMillis ->
                val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    timeInMillis = utcMidnightMillis
                }
                val localCal = Calendar.getInstance().apply {
                    timeInMillis = selectedDate
                    set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                    set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                    set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                }
                selectedDate = localCal.timeInMillis
                showDatePicker = false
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
    val maxVal = readings.maxOfOrNull { it.adjustedConsumption.coerceAtLeast(0.0) }
        ?.takeIf { it > 0 } ?: 1.0
    val shortDate = SimpleDateFormat("dd.MM", Locale.getDefault())

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Динамика расхода ($unit)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
    isLatest: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
    val formattedValue = formatMeterValue(reading.value, digitLength)
    val isNegative = reading.adjustedConsumption < 0

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = if (isLatest) {
            CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            )
        } else {
            CardDefaults.elevatedCardColors()
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = dateFormat.format(Date(reading.date)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isLatest) {
                        Text(
                            text = "Последнее",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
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
private fun MeterDatePickerDialog(
    initialDateMillis: Long,
    onDismissRequest: () -> Unit,
    onDateSelected: (Long) -> Unit
) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialDateMillis)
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