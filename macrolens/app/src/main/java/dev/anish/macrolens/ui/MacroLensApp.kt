package dev.anish.macrolens.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.anish.macrolens.ui.foods.FoodsRoute
import dev.anish.macrolens.ui.scan.ScanRoute
import dev.anish.macrolens.ui.today.TodayRoute
import dev.anish.macrolens.ui.trends.TrendsRoute

private sealed class TopLevelDest(
    val route: String,
    val label: String,
) {
    data object Today : TopLevelDest("today", "Today")
    data object Scan : TopLevelDest("scan", "Scan")
    data object Foods : TopLevelDest("foods", "Foods")
    data object Trends : TopLevelDest("trends", "Trends")
}

private val topLevelDests = listOf(
    TopLevelDest.Today,
    TopLevelDest.Scan,
    TopLevelDest.Foods,
    TopLevelDest.Trends,
)

@Composable
fun MacroLensApp() {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = { MacroLensBottomBar(navController = navController) },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDest.Today.route,
        ) {
            composable(TopLevelDest.Today.route) {
                TodayRoute(
                    innerPadding = innerPadding,
                    onNavigateToScan = {
                        navController.navigate(TopLevelDest.Scan.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            composable(TopLevelDest.Scan.route) {
                ScanRoute(
                    innerPadding = innerPadding,
                    onNavigateToToday = {
                        navController.navigate(TopLevelDest.Today.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            composable(TopLevelDest.Foods.route) {
                FoodsRoute(innerPadding = innerPadding)
            }
            composable(TopLevelDest.Trends.route) {
                TrendsRoute(innerPadding = innerPadding)
            }
        }
    }
}

@Composable
private fun MacroLensBottomBar(navController: NavController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar {
        topLevelDests.forEach { dest ->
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
                        imageVector = when (dest) {
                            TopLevelDest.Today -> Icons.AutoMirrored.Filled.List
                            TopLevelDest.Scan -> Icons.Filled.CameraAlt
                            TopLevelDest.Foods -> Icons.Filled.Restaurant
                            TopLevelDest.Trends -> Icons.Filled.BarChart
                        },
                        contentDescription = dest.label,
                    )
                },
                label = { Text(dest.label) },
            )
        }
    }
}
