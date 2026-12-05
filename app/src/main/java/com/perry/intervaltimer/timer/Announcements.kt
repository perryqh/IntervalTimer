package com.perry.intervaltimer.timer

import com.perry.intervaltimer.data.IntervalType

/** What text-to-speech says for each cue. Pure so it can be unit tested. */
object Announcements {

    fun phaseChange(event: CueEvent.PhaseChange): String {
        if (event.isSetRest) {
            val next = event.setNumber + 1
            return if (event.totalSets > 1 && next <= event.totalSets) {
                "Set rest. Set $next of ${event.totalSets} next."
            } else {
                "Set rest."
            }
        }
        return when (event.newType) {
            IntervalType.PREPARE -> "Get ready."
            IntervalType.WARMUP -> "Warm up."
            IntervalType.COOLDOWN -> "Cool down."
            IntervalType.WORK, IntervalType.REST -> {
                val name = event.label.trim().ifBlank { event.newType.label }
                val parts = mutableListOf<String>()
                if (event.startsRound) {
                    if (event.totalSets > 1 && event.roundNumber == 1) {
                        parts += "Set ${event.setNumber} of ${event.totalSets}."
                    }
                    if (event.totalRounds > 1) {
                        parts += if (event.roundNumber == event.totalRounds) {
                            "Last round."
                        } else {
                            "Round ${event.roundNumber} of ${event.totalRounds}."
                        }
                    }
                }
                parts += "$name."
                parts.joinToString(" ")
            }
        }
    }

    const val FINISHED = "Workout complete."
}
