package com.perry.intervaltimer.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import java.util.UUID

@Entity(tableName = "workouts")
@TypeConverters(Converters::class)
data class WorkoutEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    /** Optional single warm-up phase before the repeating rounds begin. 0 = skip. */
    val warmupSeconds: Int = 0,
    /** The steps that repeat every round, e.g. [Work 40s, Rest 20s]. */
    val steps: List<IntervalStep>,
    val rounds: Int = 1,
    /** Optional single cool-down phase after the repeating rounds end. 0 = skip. */
    val cooldownSeconds: Int = 0,
    /**
     * Drop the rest step(s) at the end of the final round, e.g. Tabata's last 10s rest, which is
     * otherwise dead time before the cool-down or the finish.
     */
    @ColumnInfo(defaultValue = "0")
    val skipLastRest: Boolean = false,
    /** How many times the whole block of [rounds] repeats, e.g. Tabata x3. */
    @ColumnInfo(defaultValue = "1")
    val sets: Int = 1,
    /** A rest inserted between sets (not after the last one). 0 = none. */
    @ColumnInfo(defaultValue = "0")
    val restBetweenSetsSeconds: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val lastUsedAtMillis: Long? = null
) {
    /**
     * The steps to run in [round] (1-based, within a set). Same as [steps] except that, with
     * [skipLastRest], the final round of each set drops its trailing REST steps.
     */
    fun stepsForRound(round: Int): List<IntervalStep> =
        if (skipLastRest && round == rounds) steps.dropLastWhile { it.type == IntervalType.REST } else steps

    /** Total workout length in seconds, not counting the pre-workout "get ready" countdown (a global setting). */
    fun totalDurationSeconds(): Int {
        val oneSet = (1..rounds).sumOf { round -> stepsForRound(round).sumOf { it.durationSeconds } }
        val setRests = if (sets > 1) (sets - 1) * restBetweenSetsSeconds else 0
        return warmupSeconds + oneSet * sets + setRests + cooldownSeconds
    }
}
