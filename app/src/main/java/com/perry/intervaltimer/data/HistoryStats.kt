package com.perry.intervaltimer.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Summary numbers for the top of the history screen. Pure, so it can be unit tested. */
data class HistoryStats(
    val workoutsThisWeek: Int,
    val secondsThisWeek: Int,
    /** Consecutive days, ending today or yesterday, with at least one logged run. */
    val streakDays: Int,
    val totalWorkouts: Int
) {
    companion object {
        fun from(
            entries: List<CompletedWorkoutEntity>,
            nowMillis: Long,
            zone: ZoneId = ZoneId.systemDefault(),
            firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY
        ): HistoryStats {
            val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
            val weekStart = today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
            fun dayOf(e: CompletedWorkoutEntity): LocalDate =
                Instant.ofEpochMilli(e.endedAtMillis).atZone(zone).toLocalDate()

            val thisWeek = entries.filter { val d = dayOf(it); !d.isBefore(weekStart) && !d.isAfter(today) }
            val days = entries.map(::dayOf).toSet()

            var streak = 0
            var day = if (today in days) today else today.minusDays(1)
            while (day in days) {
                streak++
                day = day.minusDays(1)
            }

            return HistoryStats(
                workoutsThisWeek = thisWeek.size,
                secondsThisWeek = thisWeek.sumOf { it.elapsedSeconds },
                streakDays = streak,
                totalWorkouts = entries.size
            )
        }
    }
}
