package com.example.meters.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController
) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    var email by remember { mutableStateOf(prefs.getString("backup_email", "") ?: "") }
    var landlord by remember { mutableStateOf(prefs.getString("landlord", "") ?: "") }
    var landlordRepresentative by remember {
        mutableStateOf(prefs.getString("landlord_representative", "") ?: "")
    }
    var savedMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки") },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Email для отправки бэкапа",
                style = MaterialTheme.typography.titleMedium
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Адрес электронной почты") },
                placeholder = { Text("example@mail.ru") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Divider()

            Text(
                "Данные для акта",
                style = MaterialTheme.typography.titleMedium
            )

            OutlinedTextField(
                value = landlord,
                onValueChange = { landlord = it },
                label = { Text("Арендодатель") },
                placeholder = { Text("ИП Иванов И.И.") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = landlordRepresentative,
                onValueChange = { landlordRepresentative = it },
                label = { Text("Представитель арендодателя") },
                placeholder = { Text("Петров П.П.") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Button(
                onClick = {
                    prefs.edit()
                        .putString("backup_email", email)
                        .putString("landlord", landlord)
                        .putString("landlord_representative", landlordRepresentative)
                        .apply()
                    savedMessage = "Настройки сохранены"
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Сохранить")
            }

            savedMessage?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Настройки используются для формирования актов и отправки бэкапов.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}