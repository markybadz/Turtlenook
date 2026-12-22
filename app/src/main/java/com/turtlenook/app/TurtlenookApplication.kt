package com.turtlenook.app

import android.app.Application
import com.turtlenook.app.data.db.AppDatabase
import com.turtlenook.app.data.repository.ActivityRepository
import com.turtlenook.app.data.repository.CalmEventRepository
import com.turtlenook.app.data.repository.ChildRepository
import com.turtlenook.app.data.repository.DataEraser
import com.turtlenook.app.data.repository.EmotionRepository
import com.turtlenook.app.data.repository.ParentRepository
import com.turtlenook.app.data.repository.PinLockoutStore
import com.turtlenook.app.data.repository.RoutineRepository
import com.turtlenook.app.data.repository.NeedRepository
import com.turtlenook.app.data.repository.FirstThenRepository
import com.turtlenook.app.data.repository.EpisodeRepository
import com.turtlenook.app.ui.components.Speaker
import com.turtlenook.app.ui.calm.CalmSoundPlayer
import com.turtlenook.app.data.repository.SessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Simple manual dependency container: no DI framework needed for an app this size. */
class AppContainer(app: Application) {
    val database: AppDatabase = AppDatabase.build(app)
    val session = SessionStore(app)
    val pinLockoutStore = PinLockoutStore(app)
    val bedtimeProgress = com.turtlenook.app.data.repository.BedtimeProgressStore(app)
    val activityRepository = ActivityRepository(database)
    val parentRepository = ParentRepository(database)
    val childRepository = ChildRepository(database, activityRepository)
    val emotionRepository = EmotionRepository(database)
    val calmEventRepository = CalmEventRepository(database)
    val routineRepository = RoutineRepository(database)
    val needRepository = NeedRepository(database)
    val firstThenRepository = FirstThenRepository(database)
    val episodeRepository = EpisodeRepository(database)

    /** Created on first use, so the voice engine only starts if a feature needs it. */
    val speaker by lazy { Speaker(app) }

    /** Calming sounds (rain, waves...). One player for the whole app so sounds never overlap. */
    val calmSounds by lazy { CalmSoundPlayer(app) }

    /** Set when the app is opened from the "Calm now" shortcut; the nav host consumes it. */
    val openCalmRequest = kotlinx.coroutines.flow.MutableStateFlow(false)
    val dataEraser = DataEraser(database, session, pinLockoutStore, bedtimeProgress)

    /** Outlives screens, for small writes (like the Calm Mode log) that should finish after navigating away. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}

class TurtlenookApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.activityRepository.ensureSeeded()
            container.emotionRepository.applyRetention()
            container.calmEventRepository.applyRetention()
            container.episodeRepository.applyRetention()
            com.turtlenook.app.ui.share.CalmPlanPdf.clearOldExports(this@TurtlenookApplication)
        }
    }
}
