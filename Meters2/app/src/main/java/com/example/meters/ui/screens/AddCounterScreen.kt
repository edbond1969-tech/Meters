package com.example.meters.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.meters.ui.components.MeterTypes
import com.example.meters.ui.components.parseNumberInput
import com.example.meters.ui.viewmodel.PlacesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCounterScreen(
    viewModel: PlacesViewModel,
    navController: NavController,
    placeId: Int = 0
) {
    var name by remember { mutableStateOf("") }
    var serialNumber by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("electricity") }
    var unit by remember { mutableStateOf("кВт·ч") }
    var unitManuallyEdited by remember { mutableStateOf(false) }
    var correctionFactor by remember { mutableStateOf("1.0") }
    var digitLength by remember { mutableStateOf("7") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var factorError by remember { mutableStateOf<String?>(null) }
    var digitsError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Новый счётчик") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Тип ресурса", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MeterTypes.all.forEach { info ->
                    FilterChip(
                        selected = type == info.key,
                        onClick = {
                            type = info.key
                            if (!unitManuallyEdited) {
                                unit = info.defaultUnit
                            }
                        },
                        leadingIcon = {
                            Icon(info.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        label = { Text(info.label) }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    if (nameError != null) nameError = null
                },
                label = { Text("Название счётчика") },
                placeholder = { Text("Например: Ввод №1") },
                isError = nameError != null,
                supportingText = nameError?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = serialNumber,
                onValueChange = { serialNumber = it },
                label = { Text("Заводской номер") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = unit,
                onValueChange = {
                    unit = it
                    unitManuallyEdited = true
                },
                label = { Text("Единица измерения") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = correctionFactor,
                    onValueChange = {
                        correctionFactor = it
                        if (factorError != null) factorError = null
                    },
                    label = { Text("Коэффициент") },
                    isError = factorError != null,
                    supportingText = factorError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )

                OutlinedTextField(
                    value = digitLength,
                    onValueChange = {
                        digitLength = it
                        if (digitsError != null) digitsError = null
                    },
                    label = { Text("Разрядность") },
                    isError = digitsError != null,
                    supportingText = digitsError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    val factor = parseNumberInput(correctionFactor)
                    val digits = digitLength.trim().toIntOrNull()
                    var hasError = false
                    if (name.isBlank()) {
                        nameError = "Введите название"
                        hasError = true
                    }
                    if (factor == null || factor <= 0) {
                        factorError = "Число > 0"
                        hasError = true
                    }
                    if (digits == null || digits <= 0 || digits > 12) {
                        digitsError = "От 1 до 12"
                        hasError = true
                    }
                    if (hasError) return@Button

                    viewModel.addCounter(
                        name = name,
                        type = type,
                        unit = unit.ifBlank { MeterTypes.getInfo(type).defaultUnit },
                        correctionFactor = factor!!,
                        placeId = placeId,
                        digitLength = digits!!,
                        serialNumber = serialNumber
                    )
                    navController.popBackStack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Сохранить")
            }
        }
    }
}