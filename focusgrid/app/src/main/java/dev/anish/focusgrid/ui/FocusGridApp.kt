package dev.anish.focusgrid.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Timer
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.anish.focusgrid.ui.agenda.AgendaRoute
import dev.anish.focusgrid.ui.focus.FocusRoute
import dev.anish.focusgrid.ui.routines.RoutinesRoute
import dev.anish.focusgrid.ui.stats.StatsRoute

private sealed class TopLevelDest(
    val route: String,
    val label: String,
) {
    data object Agenda : TopLevelDest("agenda", "Agenda")
    data object Routines : TopLevelDest("routines", "Routines")
    data object Focus : TopLevelDest("focus", "Focus")
    data object Stats : TopLevelDest("stats", "Stats")
}

private val topLevelDests = listOf(
    TopLevelDest.Agenda,
    TopLevelDest.Routines,
    TopLevelDest.Focus,
    TopLevelDest.Stats,
)

@Composable
fun FocusGridApp() {
    @Suppress("UNUSED_VARIABLE")
    val appViewModel: AppViewModel = hiltViewModel()

    val navController = rememberNavController()

    Scaffold(
        bottomBar = { FocusGridBottomBar(navController = navController) },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDest.Agenda.route,
        ) {
            composable(TopLevelDest.Agenda.route) {
                AgendaRoute(innerPadding = innerPadding)
            }
            composable(TopLevelDest.Routines.route) {
                RoutinesRoute(innerPadding = innerPadding)
            }
            composable(TopLevelDest.Focus.route) {
                FocusRoute(innerPadding = innerPadding)
            }
            composable(TopLevelDest.Stats.route) {
                StatsRoute(innerPadding = innerPadding)
            }
        }
    }
}

@Composable
private fun FocusGridBottomBar(navController: NavController) {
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
                            TopLevelDest.Agenda -> Icons.Filled.CalendarToday
                            TopLevelDest.Routines -> Icons.Filled.Loop
                            TopLevelDest.Focus -> Icons.Filled.Timer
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
