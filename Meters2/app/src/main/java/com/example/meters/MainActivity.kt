package com.example.meters

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.meters.data.database.AppDatabase
import com.example.meters.data.repository.MeterRepository
import com.example.meters.ui.screens.*
import com.example.meters.ui.theme.MetersTheme
import com.example.meters.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = AppDatabase.getInstance(this)
        val repository = MeterRepository(
            db.counterDao(),
            db.readingDao(),
            db.placeDao()
        )

        setContent {
            MetersTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val viewModel: MainViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                                @Suppress("UNCHECKED_CAST")
                                return MainViewModel(repository) as T
                            }
                        }
                    )
                    MeterAppNavHost(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun MeterAppNavHost(viewModel: MainViewModel) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "main_menu") {
        composable("main_menu") {
            MainMenuScreen(navController = navController, viewModel = viewModel)
        }
        composable("place_list") {
            PlaceListScreen(viewModel = viewModel, navController = navController)
        }
        composable(
            "add_place?placeId={placeId}",
            arguments = listOf(navArgument("placeId") { defaultValue = 0 })
        ) { backStackEntry ->
            val placeId = backStackEntry.arguments?.getInt("placeId") ?: 0
            AddPlaceScreen(viewModel, navController, placeId)
        }
        composable(
            "place_detail/{placeId}",
            arguments = listOf(navArgument("placeId") { type = NavType.IntType })
        ) { backStackEntry ->
            val placeId = backStackEntry.arguments?.getInt("placeId") ?: 0
            CounterListScreen(placeId, viewModel, navController)
        }
        composable(
            "add_counter?placeId={placeId}",
            arguments = listOf(navArgument("placeId") { defaultValue = 0 })
        ) { backStackEntry ->
            val placeId = backStackEntry.arguments?.getInt("placeId") ?: 0
            AddCounterScreen(viewModel, navController, placeId)
        }
        composable(
            "counter_detail/{counterId}",
            arguments = listOf(navArgument("counterId") { type = NavType.IntType })
        ) { backStackEntry ->
            val counterId = backStackEntry.arguments?.getInt("counterId") ?: 0
            CounterDetailScreen(counterId, viewModel, navController)
        }
        composable("summary") {
            SummaryScreen(viewModel, navController)
        }
        composable("reports_archive") {
            ReportsArchiveScreen(viewModel, navController)
        }
        composable("settings") {
            SettingsScreen(navController)
        }
        composable("export_pdf") {
            ExportPdfScreen(viewModel, navController)
        }
    }
}