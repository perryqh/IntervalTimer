package com.perry.intervaltimer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.perry.intervaltimer.timer.TimerService
import com.perry.intervaltimer.ui.Routes
import com.perry.intervaltimer.ui.screens.HistoryScreen
import com.perry.intervaltimer.ui.screens.RunScreen
import com.perry.intervaltimer.ui.screens.SettingsScreen
import com.perry.intervaltimer.ui.screens.WorkoutEditScreen
import com.perry.intervaltimer.ui.screens.WorkoutListScreen
import com.perry.intervaltimer.ui.theme.IntervalTimerTheme

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* If denied, the workout still runs; the notification (and its controls) just won't show. */ }

    private var pendingRunWorkoutId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingRunWorkoutId = intent.getStringExtra(TimerService.EXTRA_WORKOUT_ID)
        val app = IntervalTimerApp.from(this)

        setContent {
            IntervalTimerTheme {
                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED
                    ) {
                        requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                val navController = rememberNavController()

                fun navigateToRun(workoutId: String) {
                    navController.navigate(Routes.runWorkout(workoutId)) {
                        launchSingleTop = true
                        popUpTo(Routes.WORKOUT_LIST)
                    }
                }

                // Activity is singleTask and NavHost always starts on the workout list.
                // Returning from another app (launcher / recents) often recreates the
                // Activity with a MAIN intent that has no EXTRA_WORKOUT_ID, even though
                // TimerEngine / TimerService still have a workout in progress. Deep-link
                // from the notification still wins via pendingRunWorkoutId.
                LaunchedEffect(Unit) {
                    if (pendingRunWorkoutId != null) return@LaunchedEffect
                    val state = app.timerEngine.uiState.value
                    if (state.isActive && !state.isFinished && state.workoutId.isNotBlank()) {
                        navigateToRun(state.workoutId)
                    }
                }
                LaunchedEffect(pendingRunWorkoutId) {
                    val id = pendingRunWorkoutId ?: return@LaunchedEffect
                    navigateToRun(id)
                    pendingRunWorkoutId = null
                }
                AppNavHost(navController, app)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingRunWorkoutId = intent.getStringExtra(TimerService.EXTRA_WORKOUT_ID)
    }
}

@Composable
private fun AppNavHost(navController: NavHostController, app: IntervalTimerApp) {
    NavHost(navController = navController, startDestination = Routes.WORKOUT_LIST) {
        composable(Routes.WORKOUT_LIST) {
            WorkoutListScreen(
                app = app,
                onStartWorkout = { id -> navController.navigate(Routes.runWorkout(id)) },
                onEditWorkout = { id -> navController.navigate(Routes.editWorkout(id)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenHistory = { navController.navigate(Routes.HISTORY) }
            )
        }
        composable(Routes.HISTORY) {
            HistoryScreen(app = app, onBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(app = app, onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.EDIT_WORKOUT_PATTERN,
            arguments = listOf(navArgument(Routes.ARG_WORKOUT_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val workoutId = backStackEntry.arguments?.getString(Routes.ARG_WORKOUT_ID)
            WorkoutEditScreen(
                app = app,
                workoutId = workoutId,
                onSaved = { navController.popBackStack() },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.RUN_WORKOUT_PATTERN,
            arguments = listOf(navArgument(Routes.ARG_WORKOUT_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val workoutId = backStackEntry.arguments?.getString(Routes.ARG_WORKOUT_ID) ?: return@composable
            RunScreen(
                app = app,
                workoutId = workoutId,
                onBack = { navController.popBackStack() },
                onFinishedDone = { navController.popBackStack(Routes.WORKOUT_LIST, inclusive = false) }
            )
        }
    }
}
