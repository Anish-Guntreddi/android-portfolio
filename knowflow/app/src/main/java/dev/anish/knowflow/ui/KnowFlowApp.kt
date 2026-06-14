package dev.anish.knowflow.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.anish.knowflow.ui.detail.DetailRoute
import dev.anish.knowflow.ui.editor.EditorRoute
import dev.anish.knowflow.ui.notelist.NoteListRoute

@Composable
fun KnowFlowApp() {
    @Suppress("UNUSED_VARIABLE")
    val appViewModel: AppViewModel = hiltViewModel()

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "notes",
    ) {
        composable("notes") {
            NoteListRoute(navController = navController)
        }

        composable(
            route = "editor/{noteId}?title={title}",
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.LongType
                    defaultValue = -1L
                },
                navArgument("title") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            EditorRoute(navController = navController)
        }

        composable(
            route = "detail/{noteId}",
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.LongType
                },
            ),
        ) {
            DetailRoute(navController = navController)
        }
    }
}
