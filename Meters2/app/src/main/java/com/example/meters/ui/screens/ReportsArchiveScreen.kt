package com.example.meters.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.meters.ui.navigation.Routes
import com.example.meters.ui.viewmodel.ReportsViewModel
import com.example.meters.utils.ShareHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsArchiveScreen(
    viewModel: ReportsViewModel,
    navController: NavController
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val settings by viewModel.settingsRepository.settings.collectAsState()

    var isBusy by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                try {
                    val tempFile = viewModel.exportAllReadingsToCsv(context)
                    if (tempFile != null) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            tempFile.inputStream().use { input -> input.copyTo(out) }
                        }
                        tempFile.delete()
                        snackbarHostState.showSnackbar("CSV сохранён")
                    } else {
                        snackbarHostState.showSnackbar("Нет данных для экспорта")
                    }
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Ошибка: ${e.message}")
                } finally {
                    isBusy = false
                }
            }
        }
    }

    val saveExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.ms-excel")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                try {
                    val tempFile = viewModel.exportAllReadingsToExcel(context)
                    if (tempFile != null) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            tempFile.inputStream().use { input -> input.copyTo(out) }
                        }
                        tempFile.delete()
                        snackbarHostState.showSnackbar("Excel (.xls) сохранён")
                    } else {
                        snackbarHostState.showSnackbar("Нет данных для экспорта")
                    }
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Ошибка: ${e.message}")
                } finally {
                    isBusy = false
                }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("Восстановление из бэкапа") },
            text = { Text("Все текущие данные будут заменены данными из файла. Продолжить?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            isBusy = true
                            val success = viewModel.restoreBackupFromUri(context, uri)
                            isBusy = false
                            pendingRestoreUri = null
                            if (success) {
                                val restartIntent = context.packageManager
                                    .getLaunchIntentForPackage(context.packageName)
                                    ?.apply {
                                        addFlags(
                                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                                        )
                                    }
                                if (restartIntent != null) {
                                    context.startActivity(restartIntent)
                                    (context as? Activity)?.finishAffinity()
                                } else {
                                    snackbarHostState.showSnackbar("Бэкап восстановлен. Перезапустите приложение.")
                                }
                            } else {
                                snackbarHostState.showSnackbar("Ошибка восстановления")
                            }
                        }
                    }
                ) {
                    Text("Восстановить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) { Text("Отмена") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Отчёты и архив") },
                actions = {
                    IconButton(onClick = { navController.navigate(Routes.SETTINGS) }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Настройки")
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Text("Отчёты и экспорт", style = MaterialTheme.typography.titleMedium)

            ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                Column {
                    ReportActionRow(
                        icon = Icons.Rounded.PictureAsPdf,
                        title = "Сформировать акт в PDF",
                        subtitle = "По выбранному помещению или всем сразу",
                        onClick = { navController.navigate(Routes.EXPORT_PDF) }
                    )
                    HorizontalDivider()
                    ReportActionRow(
                        icon = Icons.Rounded.TableView,
                        title = "Экспорт в CSV",
                        subtitle = "Таблица показаний для любых редакторов",
                        onClick = { if (!isBusy) saveCsvLauncher.launch("export_${System.currentTimeMillis()}.csv") }
                    )
                    HorizontalDivider()
                    ReportActionRow(
                        icon = Icons.Rounded.TableChart,
                        title = "Экспорт в Excel (.xls)",
                        subtitle = "Сводная таблица по датам и помещениям",
                        onClick = { if (!isBusy) saveExcelLauncher.launch("export_${System.currentTimeMillis()}.xls") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text("Резервное копирование", style = MaterialTheme.typography.titleMedium)

            ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                Column {
                    ReportActionRow(
                        icon = Icons.Rounded.Backup,
                        title = "Отправить резервную копию",
                        subtitle = if (settings.backupEmail.isNotBlank()) "На ${settings.backupEmail}" else "Email можно указать в настройках",
                        onClick = {
                            if (!isBusy) {
                                scope.launch {
                                    isBusy = true
                                    val file = viewModel.createBackupFile(context)
                                    isBusy = false
                                    if (file != null) {
                                        ShareHelper.shareBackupFile(context, file, settings.backupEmail)
                                    } else {
                                        snackbarHostState.showSnackbar("База данных ещё пуста")
                                    }
                                }
                            }
                        }
                    )
                    HorizontalDivider()
                    ReportActionRow(
                        icon = Icons.Rounded.Restore,
                        title = "Восстановить из файла",
                        subtitle = "Заменить текущую базу данных из бэкапа",
                        onClick = { if (!isBusy) restoreBackupLauncher.launch(arrayOf("*/*")) }
                    )
                }
            }

            Text(
                text = "Все данные хранятся локально на устройстве.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun ReportActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}