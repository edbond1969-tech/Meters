package com.example.meters.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.meters.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceListScreen(
    viewModel: MainViewModel,
    navController: NavController
) {
    val places by viewModel.places.collectAsState(initial = emptyList())
    var showDeleteDialog by remember { mutableStateOf(false) }
    var placeToDelete by remember { mutableStateOf<com.example.meters.data.database.Place?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Помещения") },
                actions = {
                    IconButton(onClick = { navController.navigate("add_place") }) {
                        Icon(Icons.Default.Add, contentDescription = "Добавить помещение")
                    }
                }
            )
        }
    ) { padding ->
        if (places.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Нет помещений", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(places) { place ->
                    PlaceItem(
                        place = place,
                        onEdit = {
                            navController.navigate("add_place?placeId=${place.id}")
                        },
                        onDelete = {
                            placeToDelete = place
                            showDeleteDialog = true
                        },
                        onClick = {
                            // Переход к списку счётчиков помещения
                            navController.navigate("place_detail/${place.id}")
                        }
                    )
                }
            }
        }
    }

    // Диалог подтверждения удаления помещения
    if (showDeleteDialog && placeToDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Удалить помещение?") },
            text = { Text("Вы уверены, что хотите удалить помещение '${placeToDelete?.name}' вместе со всеми счётчиками и показаниями?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePlace(placeToDelete!!.id)
                        showDeleteDialog = false
                        placeToDelete = null
                    }
                ) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    placeToDelete = null
                }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
fun PlaceItem(
    place: com.example.meters.data.database.Place,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clickable { onClick() }  // переход на счётчики
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = place.name, style = MaterialTheme.typography.titleMedium)
                if (place.owner.isNotBlank()) {
                    Text(
                        text = "Владелец: ${place.owner}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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