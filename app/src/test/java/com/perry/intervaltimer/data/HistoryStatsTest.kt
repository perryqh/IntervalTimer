package com.perry.intervaltimer.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class HistoryStatsTest {

    private val zone = ZoneId.of("America/Chicago")

    private fun at(y: Int, m: Int, d: Int, h: Int = 12): Long =
        LocalDateTime.of(y, m, d, h, 0).atZone(zone).toInstant().toEpochMilli()

    private fun entry(ended: Long, seconds: Int = 600) = CompletedWorkoutEntity(
        workoutId = "w", workoutName = "W", startedAtMillis = ended - seconds * 1000L, endedAtMillis = ended,
        plannedSeconds = seconds, elapsedSeconds = seconds, completed = true
    )

    // 2026-12-05 is a Saturday; the week (Monday start) began 2026-11-30.
    private val now = at(2026, 12, 5, 18)

    @Test
    fun `empty history is all zeros`() {
        assertEquals(HistoryStats(0, 0, 0, 0), HistoryStats.from(emptyList(), now, zone))
    }

    @Test
    fun `this week counts from Monday and sums time`() {
        val entries = listOf(
            entry(at(2026, 12, 5), 600),
            entry(at(2026, 11, 30, 7), 300), // Monday morning, in
            entry(at(2026, 11, 29), 900) // Sunday before, out
        )
        val stats = HistoryStats.from(entries, now, zone)
        assertEquals(2, stats.workoutsThisWeek)
        assertEquals(900, stats.secondsThisWeek)
        assertEquals(3, stats.totalWorkouts)
    }

    @Test
    fun `streak counts consecutive days ending today`() {
        val entries = listOf(
            entry(at(2026, 12, 5)), entry(at(2026, 12, 5, 8)),
            entry(at(2026, 12, 4)), entry(at(2026, 12, 3)),
            entry(at(2026, 12, 1)) // gap on the 2nd
        )
        assertEquals(3, HistoryStats.from(entries, now, zone).streakDays)
    }

    @Test
    fun `streak still counts if the last workout was yesterday`() {
        val entries = listOf(entry(at(2026, 12, 4)), entry(at(2026, 12, 3)))
        assertEquals(2, HistoryStats.from(entries, now, zone).streakDays)
    }

    @Test
    fun `streak is zero if nothing yesterday or today`() {
        assertEquals(0, HistoryStats.from(listOf(entry(at(2026, 12, 2))), now, zone).streakDays)
    }
}
