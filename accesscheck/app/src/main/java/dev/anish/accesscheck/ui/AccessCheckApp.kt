package dev.anish.accesscheck.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.TouchApp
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
import dev.anish.accesscheck.ui.audits.AuditsRoute
import dev.anish.accesscheck.ui.contrast.ContrastRoute
import dev.anish.accesscheck.ui.detail.DetailRoute
import dev.anish.accesscheck.ui.guide.GuideRoute
import dev.anish.accesscheck.ui.taptarget.TapTargetRoute

private sealed class TopLevelDest(
    val route: String,
    val label: String,
) {
    data object Audits : TopLevelDest("audits", "Audits")
    data object Contrast : TopLevelDest("contrast", "Contrast")
    data object TapTarget : TopLevelDest("taptarget", "Tap Target")
    data object Guide : TopLevelDest("guide", "Guide")
}

private val topLevelDests = listOf(
    TopLevelDest.Audits,
    TopLevelDest.Contrast,
    TopLevelDest.TapTarget,
    TopLevelDest.Guide,
)

@Composable
fun AccessCheckApp() {
    @Suppress("UNUSED_VARIABLE")
    val appViewModel: AppViewModel = hiltViewModel()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val showBottomBar = navBackStackEntry?.destination?.route?.startsWith("audit/") == false

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                AccessCheckBottomBar(navController = navController)
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDest.Audits.route,
        ) {
            composable(TopLevelDest.Audits.route) {
                AuditsRoute(
                    innerPadding = innerPadding,
                    onAuditClick = { auditId ->
                        navController.navigate("audit/$auditId")
                    },
                )
            }
            composable(TopLevelDest.Contrast.route) {
                ContrastRoute(innerPadding = innerPadding)
            }
            composable(TopLevelDest.TapTarget.route) {
                TapTargetRoute(innerPadding = innerPadding)
            }
            composable(TopLevelDest.Guide.route) {
                GuideRoute(innerPadding = innerPadding)
            }
            composable("audit/{auditId}") {
                DetailRoute(
                    innerPadding = innerPadding,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun AccessCheckBottomBar(navController: NavController) {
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
                            TopLevelDest.Audits -> Icons.AutoMirrored.Filled.List
                            TopLevelDest.Contrast -> Icons.Filled.Contrast
                            TopLevelDest.TapTarget -> Icons.Filled.TouchApp
                            TopLevelDest.Guide -> Icons.Filled.Bookmarks
                        },
                        contentDescription = dest.label,
                    )
                },
                label = { Text(dest.label) },
            )
        }
    }
}
