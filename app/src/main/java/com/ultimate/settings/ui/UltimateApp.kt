package com.ultimate.settings.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.only
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ultimate.settings.AppViewModel

private data class TopDestination(val route: String, val label: String, val icon: ImageVector)

private val topDestinations = listOf(
    TopDestination("home", "Home", Icons.Rounded.Home),
    TopDestination("explore", "Explore", Icons.Rounded.Explore),
    TopDestination("tweaks", "Tweaks", Icons.Rounded.Tune),
    TopDestination("monitor", "Monitor", Icons.Rounded.MonitorHeart),
    TopDestination("more", "More", Icons.Rounded.Apps)
)

@Composable
fun UltimateApp(viewModel: AppViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: "home"
    val isTopLevel = topDestinations.any { route == it.route || route.startsWith(it.route + "?") }
    val wide = LocalConfiguration.current.screenWidthDp >= 640

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message.text)
        }
    }

    AppBackdrop {
        SystemBarsAppearance()
        if (wide) {
            androidx.compose.foundation.layout.Row(Modifier.fillMaxSize()) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f)) {
                    topDestinations.forEach { destination ->
                        NavigationRailItem(
                            selected = route == destination.route || route.startsWith(destination.route + "?"),
                            onClick = { navigateTop(navController, destination.route) },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) },
                            alwaysShowLabel = true
                        )
                    }
                }
                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding)) {
                        AppNavHost(navController, viewModel)
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (isTopLevel) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                            topDestinations.forEach { destination ->
                                NavigationBarItem(
                                    selected = route == destination.route,
                                    onClick = { navigateTop(navController, destination.route) },
                                    icon = { Icon(destination.icon, contentDescription = destination.label) },
                                    label = { Text(destination.label) },
                                    colors = NavigationBarItemDefaults.colors()
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    AppNavHost(navController, viewModel)
                }
            }
        }
    }
}

private fun navigateTop(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun AppNavHost(navController: NavHostController, viewModel: AppViewModel) {
    val navigate: (String) -> Unit = { navController.navigate(it) }
    NavHost(navController = navController, startDestination = "home") {
        composable("home") { HomeScreen(viewModel, navigate) }
        composable(
            "explore?category={category}&focus={focus}",
            arguments = listOf(
                androidx.navigation.navArgument("category") { defaultValue = "" },
                androidx.navigation.navArgument("focus") { defaultValue = "" }
            )
        ) { entry ->
            ExploreScreen(
                viewModel = viewModel,
                initialCategory = entry.arguments?.getString("category")?.takeIf { it.isNotBlank() },
                focusId = entry.arguments?.getString("focus")?.takeIf { it.isNotBlank() },
                onNavigate = navigate
            )
        }
        composable("more") { MoreScreen(viewModel, navigate) }
        composable("search") { SearchScreen(viewModel, { navController.popBackStack() }, navigate) }
        composable("shizuku") { ShizukuScreen(viewModel) { navController.popBackStack() } }
        composable("scanner") { ScannerScreen(viewModel) { navController.popBackStack() } }
        composable("about") { AboutScreen(viewModel) { navController.popBackStack() } }
        composable("tweaks") { TweaksScreen(viewModel, { navController.popBackStack() }, navigate, topLevel = true) }
        composable("monitor") { MonitorScreen(viewModel, {}, topLevel = true) }
        composable("presets") { PresetsScreen(viewModel, { navController.popBackStack() }, navigate) }
        composable("display") { DisplayLabScreen(viewModel) { navController.popBackStack() } }
        composable("animation") { AnimationStudioScreen(viewModel) { navController.popBackStack() } }
        composable("performance") { PerformanceScreen(viewModel, { navController.popBackStack() }, navigate) }
        composable("battery") { BatteryScreen(viewModel, { navController.popBackStack() }, navigate) }
        composable("network") { NetworkScreen(viewModel, { navController.popBackStack() }, navigate) }
        composable("audio") { AudioScreen(viewModel, { navController.popBackStack() }, navigate) }
        composable("notifications") { NotificationsScreen(viewModel, { navController.popBackStack() }, navigate) }
        composable("developer") { DeveloperScreen(viewModel, { navController.popBackStack() }, navigate) }
        composable("apps") { AppManagerScreen(viewModel) { navController.popBackStack() } }
        composable("privacy") { PrivacyScreen(viewModel) { navController.popBackStack() } }
        composable("automation") { AutomationScreen(viewModel, { navController.popBackStack() }, navigate) }
        composable("history") { HistoryBackupScreen(viewModel) { navController.popBackStack() } }
        composable("appearance") { AppearanceScreen(viewModel) { navController.popBackStack() } }
    }
}