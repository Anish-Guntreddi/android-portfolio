package dev.anish.receiptiq.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.anish.receiptiq.ui.capture.CaptureRoute
import dev.anish.receiptiq.ui.expenses.ExpensesRoute
import dev.anish.receiptiq.ui.review.ReviewRoute
import dev.anish.receiptiq.ui.stats.StatsRoute

private sealed class TopLevelDest(
    val route: String,
    val label: String,
) {
    data object Expenses : TopLevelDest("expenses", "Expenses")
    data object Capture : TopLevelDest("capture", "Capture")
    data object Stats : TopLevelDest("stats", "Stats")
}

private val topLevelDests = listOf(
    TopLevelDest.Expenses,
    TopLevelDest.Capture,
    TopLevelDest.Stats,
)

@Composable
fun ReceiptIQApp() {
    @Suppress("UNUSED_VARIABLE")
    val appViewModel: AppViewModel = hiltViewModel()

    val navController = rememberNavController()

    Scaffold(
        bottomBar = { ReceiptIQBottomBar(navController = navController) },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDest.Expenses.route,
        ) {
            composable(TopLevelDest.Expenses.route) {
                ExpensesRoute(
                    innerPadding = innerPadding,
                    onNavigateToCapture = {
                        navController.navigate(TopLevelDest.Capture.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            composable(TopLevelDest.Capture.route) {
                CaptureRoute(
                    innerPadding = innerPadding,
                    onNavigateToReview = { encodedUri ->
                        navController.navigate("review?uri=$encodedUri")
                    },
                )
            }
            composable(TopLevelDest.Stats.route) {
                StatsRoute(innerPadding = innerPadding)
            }
            composable(
                route = "review?uri={uri}",
                arguments = listOf(
                    navArgument("uri") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) { backStackEntry ->
                val encodedUri = backStackEntry.arguments?.getString("uri") ?: ""
                ReviewRoute(
                    encodedUri = encodedUri,
                    onNavigateBack = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun ReceiptIQBottomBar(navController: NavController) {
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
                            TopLevelDest.Expenses -> Icons.AutoMirrored.Filled.List
                            TopLevelDest.Capture -> Icons.Filled.CameraAlt
                            TopLevelDest.Stats -> Icons.Filled.BarChart
                        },
                        contentDescription = dest.label,
                    )
                },
                label = { Text(dest.label) },
            )
        }
    }
}
