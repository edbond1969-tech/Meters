package com.example.meters.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.meters.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPlaceScreen(
    viewModel: MainViewModel,
    navController: NavController,
    placeId: Int? = null
) {
    var place by remember { mutableStateOf<com.example.meters.data.database.Place?>(null) }
    var name by remember { mutableStateOf("") }
    var owner by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(placeId) {
        if (placeId != null && placeId > 0) {
            isLoading = true
            val allPlaces = viewModel.places.first()
            place = allPlaces.find { it.id == placeId }
            if (place != null) {
                name = place!!.name
                owner = place!!.owner
            }
            isLoading = false
        }
    }

    val isEditing = placeId != null && placeId > 0 && place != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Редактировать помещение" else "Добавить помещение") },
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
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название помещения") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = owner,
                    onValueChange = { owner = it },
                    label = { Text("Владелец") },
                    placeholder = { Text("Например: Иванов И.И.") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        if (name.isBlank()) {
                            error = "Введите название"
                            return@Button
                        }
                        if (isEditing && place != null) {
                            viewModel.updatePlace(place!!.id, name, owner)
                        } else {
                            viewModel.addPlace(name, owner)
                        }
                        navController.popBackStack()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEditing) "Обновить" else "Сохранить")
                }
            }
        }
    }
}