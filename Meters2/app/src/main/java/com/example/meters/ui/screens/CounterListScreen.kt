package com.example.meters.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.meters.data.database.Counter
import com.example.meters.ui.components.MeterTypes
import com.example.meters.ui.components.parseNumberInput
import com.example.meters.ui.navigation.Routes
import com.example.meters.ui.viewmodel.PlacesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounterListScreen(
    placeId: Int,
    viewModel: PlacesViewModel,
    navController: NavController
) {
    val allCounters by viewModel.counters.collectAsState()
    val placeCounters by viewModel.getCountersForPlace(placeId).collectAsState(initial = emptyList())
    val counters = if (placeId > 0) placeCounters else allCounters
    val places by viewModel.places.collectAsState()
    val currentPlace = places.find { it.id == placeId }

    var editingCounter by remember { mutableStateOf<Counter?>(null) }
    var editName by remember { mutableStateOf("") }
    var editType by remember { mutableStateOf("electricity") }
    var editUnit by remember { mutableStateOf("кВт·ч") }
    var editCorrectionFactor by remember { mutableStateOf("1.0") }
    var editDigitLength by remember { mutableStateOf("7") }
    var editSerialNumber by remember { mutableStateOf("") }
    var counterToDelete by remember { mutableStateOf<Counter?>(null) }

    val title = when {
        placeId > 0 && currentPlace != null -> currentPlace.name
        placeId > 0 -> "Помещение #$placeId"
        else -> "Все счётчики"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (currentPlace?.owner?.isNotBlank() == true) {
                            Text(
                                text = currentPlace.owner,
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
                onClick = { navController.navigate(Routes.addCounter(placeId)) },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Счётчик") }
            )
        }
    ) { padding ->
        if (counters.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    )
                    Text("Нет счётчиков", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Нажмите «+ Счётчик», чтобы добавить прибор учёта",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(counters, key = { it.id }) { counter ->
                    CounterItem(
                        counter = counter,
                        onClick = { navController.navigate(Routes.counterDetail(counter.id)) },
                        onEdit = {
                            editingCounter = counter
                            editName = counter.name
                            editType = counter.type
                            editUnit = counter.unit
                            editCorrectionFactor = counter.correctionFactor.toString()
                            editDigitLength = counter.digitLength.toString()
                            editSerialNumber = counter.serialNumber
                        },
                        onDelete = { counterToDelete = counter }
                    )
                }
            }
        }
    }

    editingCounter?.let { target ->
        AlertDialog(
            onDismissRequest = { editingCounter = null },
            title = { Text("Редактировать счётчик") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                    Text("Тип ресурса", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MeterTypes.all.forEach { info ->
                            FilterChip(
                                selected = editType == info.key,
                                onClick = {
                                    editType = info.key
                                    editUnit = info.defaultUnit
                                },
                                label = { Text(info.label) }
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
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                        val factor = parseNumberInput(editCorrectionFactor)
                        val digits = editDigitLength.trim().toIntOrNull()
                        if (editName.isNotBlank() && factor != null && factor > 0 && digits != null && digits > 0) {
                            viewModel.updateCounter(
                                target.id,
                                editName,
                                editType,
                                editUnit,
                                factor,
                                digits,
                                editSerialNumber
                            )
                            editingCounter = null
                        }
                    }
                ) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCounter = null }) {
                    Text("Отмена")
                }
            }
        )
    }

    counterToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { counterToDelete = null },
            title = { Text("Удалить счётчик?") },
            text = { Text("Счётчик «${target.name}» будет удалён вместе со всеми показаниями.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCounter(target.id)
                        counterToDelete = null
                    }
                ) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { counterToDelete = null }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun CounterItem(
    counter: Counter,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val typeInfo = MeterTypes.getInfo(counter.type)
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(typeInfo.accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = typeInfo.icon,
                    contentDescription = typeInfo.label,
                    tint = typeInfo.accentColor
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = counter.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${counter.unit} · Коэф.: ${counter.correctionFactor}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (counter.serialNumber.isNotBlank()) {
                    Text(
                        text = "Зав. № ${counter.serialNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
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