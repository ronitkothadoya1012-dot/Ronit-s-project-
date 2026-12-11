package com.example.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MainScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.state.VoxViewModel
import kotlinx.serialization.Serializable

@Serializable
object MainRoute

@Serializable
object HistoryRoute

@Serializable
object SettingsRoute

@Composable
fun VoxNavGraph(
    viewModel: VoxViewModel,
    isDarkTheme: Boolean,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = MainRoute
    ) {
        composable<MainRoute> {
            MainScreen(
                viewModel = viewModel,
                isDarkTheme = isDarkTheme,
                onNavigateToHistory = {
                    navController.navigate(HistoryRoute) {
                        launchSingleTop = true
                    }
                },
                onNavigateToSettings = {
                    navController.navigate(SettingsRoute) {
                        launchSingleTop = true
                    }
                }
            )
        }
        composable<HistoryRoute> {
            HistoryScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<SettingsRoute> {
            SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
