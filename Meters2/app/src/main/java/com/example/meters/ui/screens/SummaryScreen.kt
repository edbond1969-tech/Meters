package com.example.meters.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.meters.data.database.Place
import com.example.meters.ui.components.MeterTypes
import com.example.meters.ui.components.formatMeterValue
import com.example.meters.ui.model.CounterWithReading
import com.example.meters.ui.navigation.Routes
import com.example.meters.ui.viewmodel.ReportsViewModel
import com.example.meters.ui.viewmodel.SummaryViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    summaryViewModel: SummaryViewModel,
    reportsViewModel: ReportsViewModel,
    navController: NavController
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val state by summaryViewModel.uiState.collectAsState()
    var isExporting by remember { mutableStateOf(false) }

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExporting = true
                try {
                    val file = reportsViewModel.exportAllReadingsToCsv(context)
                    if (file != null) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            file.inputStream().use { input -> input.copyTo(out) }
                        }
                        file.delete()
                        snackbarHostState.showSnackbar("CSV сохранён")
                    } else {
                        snackbarHostState.showSnackbar("Нет данных для экспорта")
                    }
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Ошибка экспорта: ${e.message}")
                } finally {
                    isExporting = false
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        summaryViewModel.loadSummary()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Сводка показаний") },
                actions = {
                    IconButton(
                        onClick = { saveLauncher.launch("export_${System.currentTimeMillis()}.csv") },
                        enabled = !state.isLoading && !isExporting
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Save, contentDescription = "Экспорт CSV")
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.error != null -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text(state.error!!, color = MaterialTheme.colorScheme.error)
                }
            }
            state.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("Нет данных", style = MaterialTheme.typography.titleMedium)
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.items, key = { it.place.id }) { item ->
                        SummaryPlaceCard(
                            place = item.place,
                            countersWithReadings = item.countersWithReadings,
                            onCounterClick = { counterId ->
                                navController.navigate(Routes.counterDetail(counterId))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryPlaceCard(
    place: Place,
    countersWithReadings: List<CounterWithReading>,
    onCounterClick: (Int) -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Apartment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(text = place.name, style = MaterialTheme.typography.titleMedium)
                    if (place.owner.isNotBlank()) {
                        Text(
                            text = place.owner,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (countersWithReadings.isEmpty()) {
                Text(
                    text = "Нет счётчиков",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                countersWithReadings.forEach { item ->
                    CounterSummaryItem(item = item, onClick = { onCounterClick(item.counter.id) })
                }
            }
        }
    }
}

@Composable
private fun CounterSummaryItem(
    item: CounterWithReading,
    onClick: () -> Unit
) {
    val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
    val typeInfo = MeterTypes.getInfo(item.counter.type)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(typeInfo.accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = typeInfo.icon,
                    contentDescription = null,
                    tint = typeInfo.accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.counter.name, style = MaterialTheme.typography.bodyLarge)
                if (item.lastReading != null) {
                    Text(
                        text = "${formatMeterValue(item.lastReading.value, item.counter.digitLength)} ${item.counter.unit} · ${dateFormat.format(Date(item.lastReading.date))}",
                        style = MaterialTheme.typography.bodySmall.merge(TextStyle(fontFeatureSettings = "tnum")),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Нет показаний",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (item.lastReading != null) {
                Text(
                    text = "+${String.format(Locale.getDefault(), "%.2f", item.consumption)} ${item.counter.unit}",
                    style = MaterialTheme.typography.labelLarge.merge(TextStyle(fontFeatureSettings = "tnum")),
                    color = if (item.consumption >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}