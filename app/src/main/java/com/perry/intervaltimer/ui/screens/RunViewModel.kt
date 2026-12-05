package com.perry.intervaltimer.ui.screens

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.perry.intervaltimer.timer.TimerEngine
import com.perry.intervaltimer.timer.TimerService
import com.perry.intervaltimer.timer.TimerUiState
import kotlinx.coroutines.flow.StateFlow

class RunViewModel(
    private val appContext: Context,
    engine: TimerEngine,
    workoutId: String,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val uiState: StateFlow<TimerUiState> = engine.uiState

    /**
     * True when this screen was restored after Android killed the app (for example, left on
     * "Workout complete" and reopened hours later) and the run it belonged to is gone. The screen
     * should just close then; starting the workout again would surprise the user.
     */
    val sessionEnded: Boolean

    init {
        val state = engine.uiState.value
        val alreadyThisWorkout = state.isActive && !state.isFinished && state.workoutId == workoutId
        // The saved state survives process death, so after a restore this is already true and
        // the workout is not started a second time.
        val startAlreadyRequested = savedStateHandle.get<Boolean>(KEY_START_REQUESTED) == true
        sessionEnded = startAlreadyRequested && !state.isActive
        if (!alreadyThisWorkout && !startAlreadyRequested) {
            sendAction(TimerService.ACTION_START, workoutId)
        }
        savedStateHandle[KEY_START_REQUESTED] = true
    }

    fun pause() = sendAction(TimerService.ACTION_PAUSE)
    fun resume() = sendAction(TimerService.ACTION_RESUME)
    fun skip() = sendAction(TimerService.ACTION_SKIP)
    fun stop() = sendAction(TimerService.ACTION_STOP)

    private fun sendAction(action: String, workoutId: String? = null) {
        val intent = Intent(appContext, TimerService::class.java).setAction(action)
        if (workoutId != null) intent.putExtra(TimerService.EXTRA_WORKOUT_ID, workoutId)
        ContextCompat.startForegroundService(appContext, intent)
    }

    private companion object {
        const val KEY_START_REQUESTED = "start_requested"
    }
}
