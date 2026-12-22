package com.chargescope.app

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.chargescope.app.di.AppContainer
import com.chargescope.app.ui.dashboard.DashboardScreen
import com.chargescope.app.ui.dashboard.DashboardViewModel
import com.chargescope.app.ui.history.HistoryScreen
import com.chargescope.app.ui.history.HistoryViewModel
import com.chargescope.app.ui.settings.SettingsScreen
import com.chargescope.app.ui.settings.SettingsViewModel

private enum class ChargeScopeRoute(
    val route: String,
    val label: String,
    @DrawableRes val iconRes: Int
) {
    DASHBOARD("dashboard", "Dashboard", R.drawable.ic_bolt),
    HISTORY("history", "History", R.drawable.ic_history),
    SETTINGS("settings", "Settings", R.drawable.ic_settings)
}

@Composable
fun ChargeScopeApp(
    appContainer: AppContainer,
    onRequestNotificationPermission: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                ChargeScopeRoute.entries.forEach { dest ->
                    val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                painter = painterResource(dest.iconRes),
                                contentDescription = dest.label
                            )
                        },
                        label = {
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ChargeScopeRoute.DASHBOARD.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(ChargeScopeRoute.DASHBOARD.route) {
                val vm: DashboardViewModel = viewModel(
                    factory = DashboardViewModel.Factory(
                        batteryRepository = appContainer.batteryRepository,
                        historyRepository = appContainer.historyRepository,
                        preferencesRepository = appContainer.preferencesRepository,
                        notificationManager = appContainer.notificationManager
                    )
                )
                DashboardScreen(viewModel = vm)
            }
            composable(ChargeScopeRoute.HISTORY.route) {
                val vm: HistoryViewModel = viewModel(
                    factory = HistoryViewModel.Factory(
                        historyRepository = appContainer.historyRepository,
                        preferencesRepository = appContainer.preferencesRepository
                    )
                )
                HistoryScreen(viewModel = vm)
            }
            composable(ChargeScopeRoute.SETTINGS.route) {
                val vm: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.Factory(
                        preferencesRepository = appContainer.preferencesRepository,
                        historyRepository = appContainer.historyRepository,
                        batteryRepository = appContainer.batteryRepository,
                        notificationManager = appContainer.notificationManager
                    )
                )
                SettingsScreen(
                    viewModel = vm,
                    onRequestNotificationPermission = onRequestNotificationPermission
                )
            }
        }
    }
}
