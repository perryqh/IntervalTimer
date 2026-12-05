package com.perry.intervaltimer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM completed_workouts ORDER BY endedAtMillis DESC")
    fun observeAll(): Flow<List<CompletedWorkoutEntity>>

    @Insert
    suspend fun insert(entry: CompletedWorkoutEntity)

    @Query("DELETE FROM completed_workouts WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM completed_workouts")
    suspend fun clear()
}
