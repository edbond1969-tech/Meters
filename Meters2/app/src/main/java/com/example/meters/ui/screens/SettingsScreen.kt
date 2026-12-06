package com.example.meters.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.meters.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    navController: NavController
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val saved by viewModel.settings.collectAsState()

    var email by remember(saved.backupEmail) { mutableStateOf(saved.backupEmail) }
    var landlord by remember(saved.landlord) { mutableStateOf(saved.landlord) }
    var representative by remember(saved.landlordRepresentative) { mutableStateOf(saved.landlordRepresentative) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки") },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Резервное копирование", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email по умолчанию") },
                placeholder = { Text("example@mail.ru") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            HorizontalDivider()
            Text("Реквизиты для акта", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = landlord,
                onValueChange = { landlord = it },
                label = { Text("Арендодатель") },
                placeholder = { Text("ИП Иванов И.И.") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = representative,
                onValueChange = { representative = it },
                label = { Text("Представитель арендодателя") },
                placeholder = { Text("Петров П.П.") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Button(
                onClick = {
                    viewModel.saveSettings(email, landlord, representative)
                    scope.launch { snackbarHostState.showSnackbar("Настройки сохранены") }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Сохранить")
            }

            Text(
                text = "Реквизиты автоматически подставляются при создании PDF-актов.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}