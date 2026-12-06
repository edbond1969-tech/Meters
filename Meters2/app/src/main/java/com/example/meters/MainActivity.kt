package com.example.meters

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.meters.data.database.AppDatabase
import com.example.meters.data.repository.MeterRepository
import com.example.meters.data.repository.SettingsRepository
import com.example.meters.ui.navigation.Routes
import com.example.meters.ui.screens.*
import com.example.meters.ui.theme.MetersTheme
import com.example.meters.ui.viewmodel.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = AppDatabase.getInstance(this)
        val repository = MeterRepository(db.counterDao(), db.readingDao(), db.placeDao())
        val settingsRepository = SettingsRepository(this)
        val factory = AppViewModelFactory(repository, settingsRepository)

        setContent {
            MetersTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MetersRootApp(
                        factory = factory,
                        onExit = { finishAffinity() }
                    )
                }
            }
        }
    }
}

@Composable
private fun MetersRootApp(
    factory: AppViewModelFactory,
    onExit: () -> Unit
) {
    val navController = rememberNavController()
    val placesViewModel: PlacesViewModel = viewModel(factory = factory)
    val counterDetailViewModel: CounterDetailViewModel = viewModel(factory = factory)
    val summaryViewModel: SummaryViewModel = viewModel(factory = factory)
    val reportsViewModel: ReportsViewModel = viewModel(factory = factory)
    val settingsViewModel: SettingsViewModel = viewModel(factory = factory)

    var showExitDialog by remember { mutableStateOf(false) }

    val topLevelTabs = listOf(
        Triple(Routes.PLACES, "Помещения", Icons.Rounded.Apartment),
        Triple(Routes.SUMMARY, "Сводка", Icons.Rounded.Analytics),
        Triple(Routes.REPORTS, "Отчёты", Icons.Rounded.Description)
    )
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = topLevelTabs.any { it.first == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    topLevelTabs.forEach { (route, label, icon) ->
                        NavigationBarItem(
                            selected = currentRoute == route,
                            onClick = {
                                navController.navigate(route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) }
                        )
                    }
                    NavigationBarItem(
                        selected = false,
                        onClick = { showExitDialog = true },
                        icon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                                contentDescription = "Выход"
                            )
                        },
                        label = { Text("Выход") }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.PLACES,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.PLACES) {
                PlaceListScreen(viewModel = placesViewModel, navController = navController)
            }
            composable(
                Routes.ADD_PLACE_PATTERN,
                arguments = listOf(navArgument("placeId") { type = NavType.IntType; defaultValue = 0 })
            ) { entry ->
                val placeId = entry.arguments?.getInt("placeId") ?: 0
                AddPlaceScreen(placesViewModel, navController, placeId)
            }
            composable(
                Routes.PLACE_DETAIL_PATTERN,
                arguments = listOf(navArgument("placeId") { type = NavType.IntType })
            ) { entry ->
                val placeId = entry.arguments?.getInt("placeId") ?: 0
                CounterListScreen(placeId, placesViewModel, navController)
            }
            composable(
                Routes.ADD_COUNTER_PATTERN,
                arguments = listOf(navArgument("placeId") { type = NavType.IntType; defaultValue = 0 })
            ) { entry ->
                val placeId = entry.arguments?.getInt("placeId") ?: 0
                AddCounterScreen(placesViewModel, navController, placeId)
            }
            composable(
                Routes.COUNTER_DETAIL_PATTERN,
                arguments = listOf(navArgument("counterId") { type = NavType.IntType })
            ) { entry ->
                val counterId = entry.arguments?.getInt("counterId") ?: 0
                CounterDetailScreen(counterId, counterDetailViewModel, navController)
            }
            composable(Routes.SUMMARY) {
                SummaryScreen(summaryViewModel, reportsViewModel, navController)
            }
            composable(Routes.REPORTS) {
                ReportsArchiveScreen(reportsViewModel, navController)
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(settingsViewModel, navController)
            }
            composable(Routes.EXPORT_PDF) {
                ExportPdfScreen(reportsViewModel, navController)
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Выйти из приложения?") },
            text = { Text("Все внесённые данные уже сохранены.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        onExit()
                    }
                ) {
                    Text("Выйти", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}