package com.perry.intervaltimer.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One logged run. Name and planned length are copied in (not joined) so history still reads
 * correctly after the workout is edited or deleted.
 */
@Entity(tableName = "completed_workouts")
data class CompletedWorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: String,
    val workoutName: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    /** Planned length in seconds, not counting the "get ready" lead-in. */
    val plannedSeconds: Int,
    /** Seconds actually done, not counting the "get ready" lead-in. */
    val elapsedSeconds: Int,
    /** False when the run was stopped early. */
    val completed: Boolean
)
