package com.perry.intervaltimer.timer

import com.perry.intervaltimer.data.IntervalType

/** What text-to-speech says for each cue. Pure so it can be unit tested. */
object Announcements {

    /**
     * Says only what the new step is. Round and set progress ("Round 3 of 8", "Last round",
     * "Set 2 of 3") is deliberately not spoken: it was distracting mid-workout, and the screen
     * already shows it.
     */
    fun phaseChange(event: CueEvent.PhaseChange): String {
        if (event.isSetRest) return "Set rest."
        return when (event.newType) {
            IntervalType.PREPARE -> "Get ready."
            IntervalType.WARMUP -> "Warm up."
            IntervalType.COOLDOWN -> "Cool down."
            IntervalType.WORK, IntervalType.REST -> "${event.label.trim().ifBlank { event.newType.label }}."
        }
    }

    const val FINISHED = "Workout complete."
}
