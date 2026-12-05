package com.perry.intervaltimer.timer

import com.perry.intervaltimer.data.IntervalStep
import com.perry.intervaltimer.data.IntervalType
import com.perry.intervaltimer.data.TimerSettings
import com.perry.intervaltimer.data.WorkoutEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers TimerEngine's cue-emission rules — the lead-in/milestone/suppression logic in tick()
 * is intricate enough now to be worth pinning down with tests. Runs entirely on virtual time:
 * elapsedRealtimeMs is wired to the TestCoroutineScheduler's clock, which stays in lockstep with
 * the tick loop's delay() calls, so a multi-minute workout "runs" instantly and deterministically.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TimerEngineTest {

    private fun TestScope.newEngine(): TimerEngine =
        TimerEngine(scope = backgroundScope, elapsedRealtimeMs = { testScheduler.currentTime })

    private fun TestScope.collectEvents(engine: TimerEngine): List<CueEvent> {
        val events = mutableListOf<CueEvent>()
        backgroundScope.launch { engine.cueEvents.collect { events += it } }
        // engine.start() emits its first PhaseChange synchronously; without this the launched
        // collector wouldn't actually be subscribed yet (launch() only schedules it) and that
        // first event would be lost.
        runCurrent()
        return events
    }

    private fun workout(vararg steps: IntervalStep, rounds: Int = 1, skipLastRest: Boolean = false) =
        WorkoutEntity(name = "Test", steps = steps.toList(), rounds = rounds, skipLastRest = skipLastRest)

    private fun step(type: IntervalType, seconds: Int) =
        IntervalStep(label = type.label, type = type, durationSeconds = seconds)

    private fun TestScope.run(ms: Long) {
        advanceTimeBy(ms)
        runCurrent()
    }

    @Test
    fun `short phase caps the countdown lead-in at 3 seconds`() = runTest {
        val engine = newEngine()
        val events = collectEvents(engine)
        // Work=8s is <=10s, so even the default 5s lead-in should be capped to 3s.
        engine.start(workout(step(IntervalType.WORK, 8)), TimerSettings(countdownLeadSeconds = 5, prepareSeconds = 0))
        run(8_500)

        val ticks = events.filterIsInstance<CueEvent.Tick>().map { it.secondsRemaining }
        assertEquals(listOf(3, 2, 1), ticks)
    }

    @Test
    fun `explicit lead-in below the 3s cap is still respected on a short phase`() = runTest {
        val engine = newEngine()
        val events = collectEvents(engine)
        engine.start(workout(step(IntervalType.WORK, 8)), TimerSettings(countdownLeadSeconds = 2, prepareSeconds = 0))
        run(8_500)

        val ticks = events.filterIsInstance<CueEvent.Tick>().map { it.secondsRemaining }
        assertEquals(listOf(2, 1), ticks)
    }

    @Test
    fun `long phase announces milestones and the full lead-in, in descending order`() = runTest {
        val engine = newEngine()
        val events = collectEvents(engine)
        // 25s passes through the 20s and 10s milestones plus the full 5s lead-in.
        engine.start(workout(step(IntervalType.WORK, 25)), TimerSettings(countdownLeadSeconds = 5, prepareSeconds = 0))
        run(25_500)

        val ticks = events.filterIsInstance<CueEvent.Tick>().map { it.secondsRemaining }
        assertEquals(listOf(20, 10, 5, 4, 3, 2, 1), ticks)
    }

    @Test
    fun `a milestone equal to the phase's own duration is suppressed`() = runTest {
        val engine = newEngine()
        val events = collectEvents(engine)
        // 30s duration exactly matches a milestone, so "thirty" would double up with the
        // phase-change announcement and must be skipped; 20 and 10 still fire normally.
        engine.start(workout(step(IntervalType.WORK, 30)), TimerSettings(countdownLeadSeconds = 5, prepareSeconds = 0))
        run(30_500)

        val ticks = events.filterIsInstance<CueEvent.Tick>().map { it.secondsRemaining }
        assertEquals(listOf(20, 10, 5, 4, 3, 2, 1), ticks)
    }

    @Test
    fun `phase changes and finish fire once each, in step order`() = runTest {
        val engine = newEngine()
        val events = collectEvents(engine)
        engine.start(
            workout(step(IntervalType.WORK, 5), step(IntervalType.REST, 4)),
            TimerSettings(countdownLeadSeconds = 0, prepareSeconds = 3)
        )
        run(12_500)

        val phaseTypes = events.filterIsInstance<CueEvent.PhaseChange>().map { it.newType }
        assertEquals(listOf(IntervalType.PREPARE, IntervalType.WORK, IntervalType.REST), phaseTypes)
        assertEquals(1, events.count { it == CueEvent.Finished })
        assertTrue(engine.uiState.value.isFinished)
        assertFalse(engine.uiState.value.isRunning)
    }

    @Test
    fun `pause freezes the countdown and resume continues from where it left off`() = runTest {
        val engine = newEngine()
        engine.start(workout(step(IntervalType.WORK, 10)), TimerSettings(countdownLeadSeconds = 0, prepareSeconds = 0))

        run(4_000) // 4s elapsed -> 6s remaining
        assertEquals(6, engine.uiState.value.remainingSeconds)

        engine.pause()
        run(5_000) // time passes, but the countdown must not move while paused
        assertEquals(6, engine.uiState.value.remainingSeconds)
        assertFalse(engine.uiState.value.isRunning)

        engine.resume()
        run(1_000) // 1s after resuming -> 5s remaining, not 9s
        assertEquals(5, engine.uiState.value.remainingSeconds)
    }

    @Test
    fun `skipToNext jumps straight to the next step`() = runTest {
        val engine = newEngine()
        val events = collectEvents(engine)
        engine.start(
            workout(step(IntervalType.WORK, 30), step(IntervalType.REST, 20)),
            TimerSettings(countdownLeadSeconds = 0, prepareSeconds = 0)
        )
        run(2_000)

        engine.skipToNext()
        runCurrent()

        assertEquals(IntervalType.REST, engine.uiState.value.currentStepType)
        assertEquals(20, engine.uiState.value.remainingSeconds)
        val phaseTypes = events.filterIsInstance<CueEvent.PhaseChange>().map { it.newType }
        assertEquals(listOf(IntervalType.WORK, IntervalType.REST), phaseTypes)
    }

    @Test
    fun `skip while paused stays paused on the next step`() = runTest {
        val engine = newEngine()
        engine.start(
            workout(step(IntervalType.WORK, 30), step(IntervalType.REST, 20)),
            TimerSettings(countdownLeadSeconds = 0, prepareSeconds = 0)
        )
        run(2_000)
        engine.pause()

        engine.skipToNext()
        runCurrent()

        assertEquals(IntervalType.REST, engine.uiState.value.currentStepType)
        assertEquals(20, engine.uiState.value.remainingSeconds)
        assertFalse(engine.uiState.value.isRunning)

        run(5_000)
        assertEquals(20, engine.uiState.value.remainingSeconds)
        assertFalse(engine.uiState.value.isRunning)
    }

    @Test
    fun `empty step list does not start`() = runTest {
        val engine = newEngine()
        engine.start(
            WorkoutEntity(name = "Empty", steps = emptyList()),
            TimerSettings(countdownLeadSeconds = 0, prepareSeconds = 0)
        )
        assertFalse(engine.uiState.value.isActive)
        assertEquals("", engine.uiState.value.workoutId)
    }

    @Test
    fun `warmup rounds and cooldown flatten in order`() = runTest {
        val engine = newEngine()
        val events = collectEvents(engine)
        val workout = WorkoutEntity(
            name = "Flatten",
            warmupSeconds = 2,
            steps = listOf(step(IntervalType.WORK, 2)),
            rounds = 2,
            cooldownSeconds = 2
        )
        engine.start(workout, TimerSettings(countdownLeadSeconds = 0, prepareSeconds = 0))
        assertEquals(workout.id, engine.uiState.value.workoutId)

        run(10_000)

        val phaseTypes = events.filterIsInstance<CueEvent.PhaseChange>().map { it.newType }
        assertEquals(
            listOf(IntervalType.WARMUP, IntervalType.WORK, IntervalType.WORK, IntervalType.COOLDOWN),
            phaseTypes
        )
        assertTrue(engine.uiState.value.isFinished)
        assertEquals(workout.id, engine.uiState.value.workoutId)
    }

    @Test
    fun `pause and skip are no-ops after finish`() = runTest {
        val engine = newEngine()
        engine.start(workout(step(IntervalType.WORK, 2)), TimerSettings(countdownLeadSeconds = 0, prepareSeconds = 0))
        run(3_000)
        assertTrue(engine.uiState.value.isFinished)

        engine.pause()
        engine.skipToNext()
        engine.resume()
        assertTrue(engine.uiState.value.isFinished)
        assertFalse(engine.uiState.value.isRunning)
    }

    @Test
    fun `stop mid-workout ends the run and emits nothing further`() = runTest {
        val engine = newEngine()
        val events = collectEvents(engine)
        engine.start(workout(step(IntervalType.WORK, 20)), TimerSettings(countdownLeadSeconds = 5, prepareSeconds = 0))
        run(4_500)
        engine.stop()
        val countAtStop = events.size

        run(30_000)
        assertEquals(countAtStop, events.size)
        assertFalse(engine.uiState.value.isActive)
        assertFalse(engine.uiState.value.isRunning)
    }

    @Test
    fun `skipLastRest drops only the final round's trailing rest`() = runTest {
        val engine = newEngine()
        val events = collectEvents(engine)
        val w = workout(step(IntervalType.WORK, 2), step(IntervalType.REST, 1), rounds = 3, skipLastRest = true)
        assertEquals(2 * 3 + 1 * 2, w.totalDurationSeconds())

        engine.start(w, TimerSettings(countdownLeadSeconds = 0, prepareSeconds = 0))
        run(20_000)

        val phaseTypes = events.filterIsInstance<CueEvent.PhaseChange>().map { it.newType }
        assertEquals(
            listOf(
                IntervalType.WORK, IntervalType.REST,
                IntervalType.WORK, IntervalType.REST,
                IntervalType.WORK
            ),
            phaseTypes
        )
        assertTrue(engine.uiState.value.isFinished)
    }

    @Test
    fun `skipLastRest off keeps every rest`() = runTest {
        val w = workout(step(IntervalType.WORK, 2), step(IntervalType.REST, 1), rounds = 3)
        assertEquals(9, w.totalDurationSeconds())
        assertEquals(2, w.stepsForRound(3).size)
    }

    @Test
    fun `sets repeat the rounds with a set rest between them, not after the last`() = runTest {
        val engine = newEngine()
        val events = collectEvents(engine)
        val w = WorkoutEntity(
            name = "Sets",
            steps = listOf(step(IntervalType.WORK, 2), step(IntervalType.REST, 1)),
            rounds = 2,
            skipLastRest = true,
            sets = 2,
            restBetweenSetsSeconds = 3
        )
        // Per set: W2 R1 W2 = 5s; two sets + one 3s set rest.
        assertEquals(5 * 2 + 3, w.totalDurationSeconds())

        engine.start(w, TimerSettings(countdownLeadSeconds = 0, prepareSeconds = 0))
        runCurrent()
        assertEquals(1, engine.uiState.value.setNumber)
        assertEquals(2, engine.uiState.value.totalSets)
        run(30_000)

        val phaseTypes = events.filterIsInstance<CueEvent.PhaseChange>().map { it.newType }
        assertEquals(
            listOf(
                IntervalType.WORK, IntervalType.REST, IntervalType.WORK,
                IntervalType.REST, // set rest
                IntervalType.WORK, IntervalType.REST, IntervalType.WORK
            ),
            phaseTypes
        )
        assertTrue(engine.uiState.value.isFinished)
    }

    @Test
    fun `phase change events carry label, round and round-start info for announcements`() = runTest {
        val engine = newEngine()
        val events = collectEvents(engine)
        val w = workout(
            IntervalStep(label = "Burpees", type = IntervalType.WORK, durationSeconds = 2),
            step(IntervalType.REST, 1),
            rounds = 2
        )
        engine.start(w, TimerSettings(countdownLeadSeconds = 0, prepareSeconds = 0))
        run(10_000)

        val changes = events.filterIsInstance<CueEvent.PhaseChange>()
        assertEquals(listOf("Burpees", "Rest", "Burpees", "Rest"), changes.map { it.label })
        assertEquals(listOf(1, 1, 2, 2), changes.map { it.roundNumber })
        assertEquals(listOf(true, false, true, false), changes.map { it.startsRound })
        assertEquals("Last round. Burpees.", Announcements.phaseChange(changes[2]))
    }

    private fun TestScope.collectRuns(engine: TimerEngine): List<RunSummary> {
        val runs = mutableListOf<RunSummary>()
        backgroundScope.launch { engine.completedRuns.collect { runs += it } }
        runCurrent()
        return runs
    }

    @Test
    fun `a finished run is recorded once, without the get-ready time`() = runTest {
        val engine = newEngine()
        val runs = collectRuns(engine)
        engine.start(workout(step(IntervalType.WORK, 3), rounds = 2), TimerSettings(countdownLeadSeconds = 0, prepareSeconds = 5))
        run(20_000)
        engine.stop() // the "Done" tap must not log it again
        runCurrent()

        assertEquals(1, runs.size)
        assertTrue(runs[0].completed)
        assertEquals(6, runs[0].plannedSeconds)
        assertEquals(6, runs[0].elapsedSeconds)
    }

    @Test
    fun `a run stopped after 30s is recorded as partial`() = runTest {
        val engine = newEngine()
        val runs = collectRuns(engine)
        engine.start(workout(step(IntervalType.WORK, 60)), TimerSettings(countdownLeadSeconds = 0, prepareSeconds = 0))
        run(40_000)
        engine.stop()
        runCurrent() // let the collector receive the summary emitted by stop()

        assertEquals(1, runs.size)
        assertFalse(runs[0].completed)
        assertEquals(60, runs[0].plannedSeconds)
        assertEquals(40, runs[0].elapsedSeconds)
    }

    @Test
    fun `a run stopped in the first 30s is not recorded`() = runTest {
        val engine = newEngine()
        val runs = collectRuns(engine)
        engine.start(workout(step(IntervalType.WORK, 60)), TimerSettings(countdownLeadSeconds = 0, prepareSeconds = 10))
        run(25_000) // 10s get-ready + 15s of work
        engine.stop()
        runCurrent()

        assertTrue(runs.isEmpty())
    }
}
