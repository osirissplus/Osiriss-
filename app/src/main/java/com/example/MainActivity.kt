package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.db.VpnDatabase
import com.example.data.repository.VpnRepository
import com.example.ui.screens.*
import com.example.ui.theme.OsirissVpnTheme
import com.example.ui.viewmodels.VpnViewModel
import com.example.ui.viewmodels.VpnViewModelFactory

sealed class NavigationItem(
    val route: String,
    val titleKey: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    object Home : NavigationItem("home", "tab_home", Icons.Filled.Shield, Icons.Outlined.Shield)
    object Servers : NavigationItem("servers", "tab_servers", Icons.Filled.Public, Icons.Outlined.Public)
    object Speed : NavigationItem("speed", "tab_speed", Icons.Filled.Speed, Icons.Outlined.Speed)
    object Split : NavigationItem("split", "tab_split", Icons.Filled.AltRoute, Icons.Outlined.AltRoute)
    object Settings : NavigationItem("settings", "tab_settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = VpnDatabase.getInstance(applicationContext)
        val repository = VpnRepository(database.vpnDao())
        val factory = VpnViewModelFactory(repository)

        setContent {
            val viewModel: VpnViewModel = viewModel(factory = factory)
            val settings by viewModel.settings.collectAsState()
            val context = LocalContext.current

            // System VPN consent dialog: the engine asks for it on first
            // connect; the result comes back here.
            val permissionIntent by viewModel.permissionIntent.collectAsState()
            val vpnPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == android.app.Activity.RESULT_OK) {
                    viewModel.onVpnPermissionGranted(context)
                } else {
                    viewModel.clearPermissionRequest()
                }
            }
            LaunchedEffect(permissionIntent) {
                permissionIntent?.let { vpnPermissionLauncher.launch(it) }
            }

            OsirissVpnTheme(darkTheme = settings.isDarkMode) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                val items = listOf(
                    NavigationItem.Home,
                    NavigationItem.Servers,
                    NavigationItem.Speed,
                    NavigationItem.Split,
                    NavigationItem.Settings
                )

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar(
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 8.dp
                        ) {
                            items.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (currentRoute != item.route) {
                                            navController.navigate(item.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = viewModel.getString(item.titleKey)
                                        )
                                    },
                                    label = {
                                        Text(text = viewModel.getString(item.titleKey))
                                    }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = NavigationItem.Home.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(NavigationItem.Home.route) {
                            HomeScreen(
                                viewModel = viewModel,
                                onNavigateToServers = {
                                    navController.navigate(NavigationItem.Servers.route)
                                },
                                onNavigateToProtocol = {
                                    navController.navigate("protocol")
                                }
                            )
                        }
                        composable(NavigationItem.Servers.route) {
                            ServerListScreen(
                                viewModel = viewModel,
                                onServerSelected = {
                                    navController.navigate(NavigationItem.Home.route) {
                                        popUpTo(NavigationItem.Home.route) { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable(NavigationItem.Speed.route) {
                            SpeedTestScreen(viewModel = viewModel)
                        }
                        composable(NavigationItem.Split.route) {
                            SplitTunnelScreen(viewModel = viewModel)
                        }
                        composable("protocol") {
                            SecurityProtocolScreen(viewModel = viewModel)
                        }
                        composable(NavigationItem.Settings.route) {
                            SettingsAndWidgetScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}
