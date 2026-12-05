package com.perry.intervaltimer.timer

import com.perry.intervaltimer.data.IntervalType

data class TimerUiState(
    val isActive: Boolean = false,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val workoutId: String = "",
    val workoutName: String = "",
    val currentStepLabel: String = "",
    val currentStepType: IntervalType = IntervalType.WORK,
    val remainingSeconds: Int = 0,
    val currentStepTotalSeconds: Int = 0,
    val stepIndex: Int = 0,
    val totalSteps: Int = 0,
    val roundNumber: Int = 1,
    val totalRounds: Int = 1,
    val setNumber: Int = 1,
    val totalSets: Int = 1,
    val nextStepLabel: String? = null,
    val nextStepType: IntervalType? = null,
    val isCountdownWindow: Boolean = false,
    val elapsedTotalSeconds: Int = 0,
    val totalWorkoutSeconds: Int = 0
) {
    /** 0f..1f progress through the current phase, for a ring/bar. */
    val stepProgress: Float
        get() = if (currentStepTotalSeconds <= 0) 0f else
            1f - (remainingSeconds.toFloat() / currentStepTotalSeconds.toFloat()).coerceIn(0f, 1f)

    val workoutProgress: Float
        get() = if (totalWorkoutSeconds <= 0) 0f else
            (elapsedTotalSeconds.toFloat() / totalWorkoutSeconds.toFloat()).coerceIn(0f, 1f)
}

/** One-shot side-effect events; consumed by [com.perry.intervaltimer.timer.CueController]. */
sealed interface CueEvent {
    data class Tick(val secondsRemaining: Int, val phaseType: IntervalType) : CueEvent
    data class PhaseChange(
        val newType: IntervalType,
        val label: String = newType.label,
        /** 1-based; 0 for prepare/warmup/cooldown/set rest. */
        val roundNumber: Int = 0,
        val totalRounds: Int = 0,
        /** 1-based; 0 for prepare/warmup/cooldown. */
        val setNumber: Int = 0,
        val totalSets: Int = 0,
        /** True for the first step of a round, where a round callout belongs. */
        val startsRound: Boolean = false,
        val isSetRest: Boolean = false
    ) : CueEvent
    data object Finished : CueEvent
}

/** A finished (or stopped-early) run, emitted by [TimerEngine.completedRuns] for the history log. */
data class RunSummary(
    val workoutId: String,
    val workoutName: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    /** Planned length, not counting the "get ready" lead-in. */
    val plannedSeconds: Int,
    /** How much was actually done, not counting the "get ready" lead-in. */
    val elapsedSeconds: Int,
    val completed: Boolean
)
