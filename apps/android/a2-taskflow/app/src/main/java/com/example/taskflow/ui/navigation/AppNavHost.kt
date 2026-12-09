package com.example.taskflow.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.example.taskflow.ui.detail.TaskDetailScreen
import com.example.taskflow.ui.settings.SettingsScreen
import com.example.taskflow.ui.tasks.TasksScreen

object Routes {
    const val TASKS = "tasks"
    const val SETTINGS = "settings"
    const val TASK = "task/{taskId}"
    const val DEEP_LINK = "taskflow://task/{taskId}"
    fun task(id: Long) = "task/$id"   // id 0 = new task
}

/**
 * CONCEPT: Navigation Compose - type-safe arguments, a back stack, and DEEP LINKS.
 * The task id argument reaches TaskDetailViewModel automatically through SavedStateHandle.
 * State hoisting: the greeting comes from the Activity, so screens stay reusable.
 */
@Composable
fun AppNavHost(
    userName: String,
    navController: NavHostController = rememberNavController()
) {
    NavHost(navController = navController, startDestination = Routes.TASKS) {

        composable(Routes.TASKS) {
            TasksScreen(
                greeting = if (userName.isBlank()) "TaskFlow 2.0" else "Hi, $userName",
                onAddTask = { navController.navigate(Routes.task(0)) },
                onOpenTask = { id -> navController.navigate(Routes.task(id)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }

        composable(
            route = Routes.TASK,
            arguments = listOf(navArgument("taskId") { type = NavType.LongType }),
            deepLinks = listOf(navDeepLink { uriPattern = Routes.DEEP_LINK })
        ) {
            TaskDetailScreen(onBack = { navController.navigateUp() })
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { navController.navigateUp() })
        }
    }
}
