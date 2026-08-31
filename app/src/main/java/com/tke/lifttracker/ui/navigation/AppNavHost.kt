package com.tke.lifttracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tke.lifttracker.di.ViewModelFactory
import com.tke.lifttracker.ui.home.HomeScreen
import com.tke.lifttracker.ui.lift.LiftScreen
import com.tke.lifttracker.ui.newjob.NewJobScreen
import com.tke.lifttracker.ui.settings.BackupScreen

/**
 * Single NavHost for the app. Route arguments are extracted here and passed
 * to the screens as plain data + callbacks, keeping the screens ignorant of
 * navigation details.
 */
@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.HOME) {

        composable(Routes.HOME) {
            HomeScreen(
                onAddJob = { navController.navigate(Routes.NEW_JOB) },
                onOpenLift = { jobId, liftId -> navController.navigate(Routes.lift(jobId, liftId)) },
                onOpenBackup = { navController.navigate(Routes.BACKUP) }
            )
        }

        composable(Routes.NEW_JOB) {
            NewJobScreen(
                onCancel = { navController.popBackStack() },
                onCreated = { navController.popBackStack() }
            )
        }

        composable(Routes.BACKUP) {
            BackupScreen(onClose = { navController.popBackStack() })
        }

        composable(
            route = Routes.LIFT,
            arguments = listOf(
                navArgument(Routes.ARG_JOB_ID) { type = NavType.LongType },
                navArgument(Routes.ARG_LIFT_ID) { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val jobId = backStackEntry.arguments!!.getLong(Routes.ARG_JOB_ID)
            val liftId = backStackEntry.arguments!!.getLong(Routes.ARG_LIFT_ID)

            // Build CreationExtras so LiftViewModel can be instantiated with scoped args.
            val extras: CreationExtras = MutableCreationExtras().apply {
                set(ViewModelFactory.KEY_JOB_ID, jobId)
                set(ViewModelFactory.KEY_LIFT_ID, liftId)
            }
            LiftScreen(
                jobId = jobId,
                liftId = liftId,
                extras = extras,
                onBack = { navController.popBackStack() },
                onNavigateToLift = { newJob, newLift ->
                    navController.navigate(Routes.lift(newJob, newLift)) {
                        popUpTo(Routes.HOME)
                    }
                }
            )
        }
    }
}
