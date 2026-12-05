package com.perry.intervaltimer.data

import com.perry.intervaltimer.timer.RunSummary
import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val dao: HistoryDao) {

    fun observeHistory(): Flow<List<CompletedWorkoutEntity>> = dao.observeAll()

    suspend fun record(run: RunSummary) = dao.insert(
        CompletedWorkoutEntity(
            workoutId = run.workoutId,
            workoutName = run.workoutName,
            startedAtMillis = run.startedAtMillis,
            endedAtMillis = run.endedAtMillis,
            plannedSeconds = run.plannedSeconds,
            elapsedSeconds = run.elapsedSeconds,
            completed = run.completed
        )
    )

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun clear() = dao.clear()
}
