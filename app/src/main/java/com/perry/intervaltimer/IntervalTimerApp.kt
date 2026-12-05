package com.perry.intervaltimer

import android.app.Application
import com.perry.intervaltimer.data.AppDatabase
import com.perry.intervaltimer.data.HistoryRepository
import com.perry.intervaltimer.data.SettingsRepository
import com.perry.intervaltimer.data.WorkoutRepository
import com.perry.intervaltimer.timer.TimerEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * Small hand-rolled service locator instead of a DI framework — the object graph here is
 * tiny (one DB, two repositories, one timer engine) so Hilt would be pure ceremony.
 */
class IntervalTimerApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * The timer engine's tick loop runs here, on the main thread — the same thread that
     * [com.perry.intervaltimer.timer.TimerService] calls pause/resume/skip/stop from. Keeping every
     * engine call on one thread means a Stop can never land halfway through a tick.
     */
    private val timerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var workoutRepository: WorkoutRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var historyRepository: HistoryRepository
        private set
    lateinit var timerEngine: TimerEngine
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        workoutRepository = WorkoutRepository(db.workoutDao())
        settingsRepository = SettingsRepository(this)
        historyRepository = HistoryRepository(db.historyDao())
        timerEngine = TimerEngine(timerScope)

        // Log every finished (or stopped-early) run. Collected here rather than in TimerService so
        // a run is recorded even if the service is already on its way down.
        timerEngine.completedRuns
            .onEach { run -> runCatching { historyRepository.record(run) } }
            .launchIn(applicationScope)

        applicationScope.launch {
            workoutRepository.seedIfEmpty()
        }
    }

    companion object {
        fun from(context: android.content.Context): IntervalTimerApp =
            context.applicationContext as IntervalTimerApp
    }
}
