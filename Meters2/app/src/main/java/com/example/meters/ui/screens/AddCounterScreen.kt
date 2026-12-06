package com.example.meters.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.meters.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCounterScreen(
    viewModel: MainViewModel,
    navController: NavController,
    placeId: Int? = null
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("electricity") }
    var unit by remember { mutableStateOf("кВт·ч") }
    var correctionFactor by remember { mutableStateOf("1.0") }
    var digitLength by remember { mutableStateOf("7") }
    var serialNumber by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Добавить счётчик") },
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Название счётчика") },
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
            Text("Тип", style = MaterialTheme.typography.bodySmall)
            Row {
                listOf("electricity" to "Свет", "water" to "Вода", "gas" to "Газ").forEach { (typeOption, label) ->
                    FilterChip(
                        selected = type == typeOption,
                        onClick = { type = typeOption },
                        label = { Text(label) },
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
            }
            OutlinedTextField(
                value = unit,
                onValueChange = { unit = it },
                label = { Text("Единица измерения") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = correctionFactor,
                onValueChange = { correctionFactor = it },
                label = { Text("Поправочный коэффициент") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = digitLength,
                onValueChange = { digitLength = it },
                label = { Text("Разрядность") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    val factor = correctionFactor.toDoubleOrNull()
                    val digits = digitLength.toIntOrNull()
                    if (name.isBlank()) {
                        error = "Введите название"
                        return@Button
                    }
                    if (factor == null || factor <= 0) {
                        error = "Введите корректный коэффициент"
                        return@Button
                    }
                    if (digits == null || digits <= 0) {
                        error = "Введите корректную разрядность"
                        return@Button
                    }
                    viewModel.addCounter(
                        name = name,
                        type = type,
                        unit = unit,
                        correctionFactor = factor,
                        placeId = placeId ?: 0,
                        digitLength = digits,
                        serialNumber = serialNumber
                    )
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Сохранить")
            }
        }
    }
}