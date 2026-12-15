package com.opsdeck.core.navigation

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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.opsdeck.core.designsystem.Accent
import com.opsdeck.core.designsystem.AccentDim
import com.opsdeck.core.designsystem.Background
import com.opsdeck.core.designsystem.Surface
import com.opsdeck.core.designsystem.TextSecondary
import com.opsdeck.feature.connections.AddConnectionScreen
import com.opsdeck.feature.connections.SettingsScreen
import com.opsdeck.feature.logs.LogsScreen
import com.opsdeck.feature.overview.OverviewScreen
import com.opsdeck.feature.render.RenderScreen
import com.opsdeck.feature.render.RenderServiceScreen
import com.opsdeck.feature.supabase.SupabaseProjectScreen
import com.opsdeck.feature.supabase.SupabaseScreen

@Composable
fun OpsDeckNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentTop = TopDestination.entries.firstOrNull { it.route == currentRoute }
    val showBottomBar = currentTop != null

    Scaffold(
        containerColor = Background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = Surface, tonalElevation = 0.dp) {
                    TopDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentTop == destination,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Accent,
                                selectedTextColor = Accent,
                                indicatorColor = AccentDim,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopDestination.Overview.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(TopDestination.Overview.route) {
                OverviewScreen(
                    onAddConnection = { navController.navigate(addConnectionRoute()) },
                    onOpenSettings = {
                        navController.navigate(TopDestination.Settings.route) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(TopDestination.Supabase.route) {
                SupabaseScreen(
                    onAddConnection = { navController.navigate(addConnectionRoute("SUPABASE")) },
                    onOpenProject = { project ->
                        navController.navigate(supabaseProjectRoute(project.connectionId, project.ref))
                    },
                )
            }
            composable(TopDestination.Render.route) {
                RenderScreen(
                    onAddConnection = { navController.navigate(addConnectionRoute("RENDER")) },
                    onOpenService = { service ->
                        navController.navigate(renderServiceRoute(service.connectionId, service.id))
                    },
                )
            }
            composable(TopDestination.Logs.route) {
                LogsScreen()
            }
            composable(TopDestination.Settings.route) {
                SettingsScreen(
                    onAddConnection = { provider -> navController.navigate(addConnectionRoute(provider)) },
                )
            }
            composable(
                route = ROUTE_SUPABASE_PROJECT,
                arguments = listOf(
                    navArgument("connectionId") { type = NavType.StringType },
                    navArgument("ref") { type = NavType.StringType },
                ),
            ) {
                SupabaseProjectScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = ROUTE_RENDER_SERVICE,
                arguments = listOf(
                    navArgument("connectionId") { type = NavType.StringType },
                    navArgument("serviceId") { type = NavType.StringType },
                ),
            ) {
                RenderServiceScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = ROUTE_ADD_CONNECTION,
                arguments = listOf(
                    navArgument("provider") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) {
                AddConnectionScreen(
                    onBack = { navController.popBackStack() },
                    onConnected = { navController.popBackStack() },
                )
            }
        }
    }
}
