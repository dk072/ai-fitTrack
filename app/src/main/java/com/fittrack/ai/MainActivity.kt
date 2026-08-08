package com.fittrack.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fittrack.ai.ui.components.UpdateDialog
import com.fittrack.ai.ui.screens.*
import com.fittrack.ai.ui.theme.FitTrackTheme
import com.fittrack.ai.ui.viewmodel.UpdateViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FitTrackTheme {
                MainAppHost()
            }
        }
    }
}

sealed class BottomNavItem(val route: String, val title: String, val icon: ImageVector) {
    object Home : BottomNavItem("home", "Home", Icons.Default.Home)
    object Food : BottomNavItem("add_food", "Food", Icons.Default.Restaurant)
    object Progress : BottomNavItem("progress", "Progress", Icons.AutoMirrored.Filled.ShowChart)
    object AICoach : BottomNavItem("ai_coach", "AI Coach", Icons.Default.Psychology)
    object Settings : BottomNavItem("settings", "Settings", Icons.Default.Settings)
}

@Composable
fun MainAppHost(
    updateViewModel: UpdateViewModel = viewModel()
) {
    val navController = rememberNavController()
    val updateState by updateViewModel.uiState.collectAsState()

    val items = listOf(
        BottomNavItem.Home,
        BottomNavItem.Food,
        BottomNavItem.Progress,
        BottomNavItem.AICoach,
        BottomNavItem.Settings
    )

    Scaffold(
        contentWindowInsets = WindowInsets.systemBars,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                items.forEach { item ->
                    val selected = currentRoute == item.route
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.title) },
                        label = { Text(item.title, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                        selected = selected,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") { HomeScreen(navController) }
            composable("profile_setup") { ProfileSetupScreen(navController) }
            composable("scan_food") { ScanFoodScreen(navController) }
            composable("add_food") { AddFoodScreen(navController) }
            composable("weight_tracking") { WeightTrackingScreen(navController) }
            composable("progress") { ProgressDashboardScreen(navController) }
            composable("ai_coach") { AICoachScreen(navController) }
            composable("settings") { SettingsScreen(navController, updateViewModel = updateViewModel) }
        }
    }

    // Modal Update Bottom Sheet Dialog (Triggers automatically if an update is detected or manually checked)
    if (updateState.showDialog) {
        UpdateDialog(
            releaseInfo = updateState.releaseInfo,
            downloadStatus = updateState.downloadStatus,
            errorMessage = updateState.errorMessage,
            onUpdateClick = { updateViewModel.startDownloadAndInstall() },
            onOpenSettingsClick = { updateViewModel.openSettingsForInstallPermission() },
            onDismiss = { updateViewModel.dismissDialog() }
        )
    }
}
