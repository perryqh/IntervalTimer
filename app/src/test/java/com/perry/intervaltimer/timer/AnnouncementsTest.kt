package com.perry.intervaltimer.timer

import com.perry.intervaltimer.data.IntervalType
import org.junit.Assert.assertEquals
import org.junit.Test

class AnnouncementsTest {

    @Test
    fun `custom label is spoken with the round on the first step of a round`() {
        val event = CueEvent.PhaseChange(
            IntervalType.WORK, label = "Burpees", roundNumber = 3, totalRounds = 8, startsRound = true
        )
        assertEquals("Round 3 of 8. Burpees.", Announcements.phaseChange(event))
    }

    @Test
    fun `later steps in a round only say their name`() {
        val event = CueEvent.PhaseChange(IntervalType.REST, label = "Rest", roundNumber = 3, totalRounds = 8)
        assertEquals("Rest.", Announcements.phaseChange(event))
    }

    @Test
    fun `final round says last round`() {
        val event = CueEvent.PhaseChange(
            IntervalType.WORK, label = "Sprint", roundNumber = 8, totalRounds = 8, startsRound = true
        )
        assertEquals("Last round. Sprint.", Announcements.phaseChange(event))
    }

    @Test
    fun `first round of a set also says the set`() {
        val event = CueEvent.PhaseChange(
            IntervalType.WORK, label = "Work", roundNumber = 1, totalRounds = 8,
            setNumber = 2, totalSets = 3, startsRound = true
        )
        assertEquals("Set 2 of 3. Round 1 of 8. Work.", Announcements.phaseChange(event))
    }

    @Test
    fun `single-round workout just says the name`() {
        val event = CueEvent.PhaseChange(
            IntervalType.WORK, label = "Plank", roundNumber = 1, totalRounds = 1, startsRound = true
        )
        assertEquals("Plank.", Announcements.phaseChange(event))
    }

    @Test
    fun `blank label falls back to the type`() {
        val event = CueEvent.PhaseChange(IntervalType.WORK, label = "  ")
        assertEquals("Work.", Announcements.phaseChange(event))
    }

    @Test
    fun `set rest announces the next set`() {
        val event = CueEvent.PhaseChange(
            IntervalType.REST, label = TimerEngine.SET_REST_LABEL, setNumber = 1, totalSets = 3, isSetRest = true
        )
        assertEquals("Set rest. Set 2 of 3 next.", Announcements.phaseChange(event))
    }

    @Test
    fun `warm up cool down and get ready use fixed phrases`() {
        assertEquals("Warm up.", Announcements.phaseChange(CueEvent.PhaseChange(IntervalType.WARMUP)))
        assertEquals("Cool down.", Announcements.phaseChange(CueEvent.PhaseChange(IntervalType.COOLDOWN)))
        assertEquals("Get ready.", Announcements.phaseChange(CueEvent.PhaseChange(IntervalType.PREPARE)))
    }
}
