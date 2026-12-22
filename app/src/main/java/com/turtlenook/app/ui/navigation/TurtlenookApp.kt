package com.turtlenook.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import com.turtlenook.app.data.db.CalmEventEntity
import com.turtlenook.app.domain.ActivityOutcome
import com.turtlenook.app.domain.CalmEventKind
import com.turtlenook.app.ui.share.TherapistReportScreen
import com.turtlenook.app.ui.child.BedtimeScreen
import com.turtlenook.app.ui.child.WaitTimerScreen
import com.turtlenook.app.ui.needs.NeedsBoardScreen
import com.turtlenook.app.ui.needs.FirstThenBoardScreen
import com.turtlenook.app.ui.parent.EpisodeJournalScreen
import com.turtlenook.app.ui.needs.FirstThenSetupScreen
import com.turtlenook.app.ui.needs.NeedsSetupScreen
import com.turtlenook.app.ui.parent.BedtimeRoutineScreen
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.db.CalmingActivityEntity
import com.turtlenook.app.domain.CalmPalette
import com.turtlenook.app.ui.calm.ActivityScreen
import com.turtlenook.app.ui.calm.CalmModeScreen
import com.turtlenook.app.ui.child.ChildHomeScreen
import com.turtlenook.app.ui.child.EmotionCheckInScreen
import com.turtlenook.app.ui.onboarding.ParentSetupScreen
import com.turtlenook.app.ui.onboarding.WelcomeScreen
import com.turtlenook.app.ui.parent.AboutScreen
import com.turtlenook.app.ui.parent.ActivityEditScreen
import com.turtlenook.app.ui.parent.ActivityManagerScreen
import com.turtlenook.app.ui.parent.ChildEditScreen
import com.turtlenook.app.ui.parent.FeelingsHistoryScreen
import com.turtlenook.app.ui.parent.ParentHomeScreen
import com.turtlenook.app.ui.parent.ParentSettingsScreen
import com.turtlenook.app.ui.parent.PinGateScreen
import com.turtlenook.app.ui.parent.SafetyScreen
import com.turtlenook.app.ui.parent.SensorySettingsScreen
import com.turtlenook.app.ui.share.TeacherShareScreen
import com.turtlenook.app.ui.theme.ChildTheme
import com.turtlenook.app.ui.theme.ParentTheme

object Routes {
    const val WELCOME = "welcome"
    const val PARENT_SETUP = "parent_setup"
    const val FIRST_CHILD = "first_child"
    const val FIRST_SENSORY = "first_sensory/{childId}"
    const val CHILD_HOME = "child_home"
    const val CALM = "calm"
    const val MY_CALM = "my_calm"
    const val ACTIVITY = "activity/{activityId}?dim={dim}"
    const val FEELINGS = "feelings?assisted={assisted}"
    const val PIN = "pin"
    const val PARENT_HOME = "parent_home"
    const val CHILD_EDIT = "child_edit/{childId}"
    const val SENSORY = "sensory"
    const val ACTIVITIES = "activities"
    const val ACTIVITY_EDIT = "activity_edit/{activityId}"
    const val HISTORY = "history"
    const val SAFETY = "safety"
    const val ABOUT = "about"
    const val PARENT_SETTINGS = "parent_settings"
    const val SHARE = "share"
    const val REPORT = "therapist_report"
    const val BEDTIME = "bedtime"
    const val BEDTIME_SETUP = "bedtime_setup"
    const val NEEDS = "needs"
    const val NEEDS_SETUP = "needs_setup"
    const val FIRST_THEN = "first_then"
    const val EPISODES = "episodes"
    const val FIRST_THEN_SETUP = "first_then_setup"
    const val WAIT = "wait"

    fun firstSensory(childId: Long) = "first_sensory/$childId"
    fun activity(id: Long, dim: Boolean = false) = "activity/$id?dim=$dim"
    fun feelings(assisted: Boolean) = "feelings?assisted=$assisted"
    fun childEdit(id: Long?) = "child_edit/${id ?: -1}"
    fun activityEdit(id: Long?) = "activity_edit/${id ?: -1}"

    val onboarding = setOf(WELCOME, PARENT_SETUP)
}

private const val NEW_ID = -1L

@Composable
fun TurtlenookApp(container: AppContainer) {
    val appViewModel = containerViewModel(container) { AppViewModel(it) }
    val state by appViewModel.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    // Decide the first screen once, from the first real state.
    val start = remember(state is AppState.Loading) {
        when (state) {
            AppState.Loading -> null
            AppState.NeedsOnboarding -> Routes.WELCOME
            is AppState.NeedsChild -> Routes.FIRST_CHILD
            is AppState.Ready -> Routes.CHILD_HOME
        }
    }
    if (start == null) {
        ParentTheme { Box(Modifier.fillMaxSize()) }
        return
    }

    // "Calm now" home-screen shortcut: go straight to Calm Mode once a child profile is ready.
    val calmRequested by container.openCalmRequest.collectAsStateWithLifecycle()
    LaunchedEffect(calmRequested, state) {
        if (calmRequested && state is AppState.Ready) {
            container.openCalmRequest.value = false
            if (navController.currentDestination?.route != Routes.CALM) {
                navController.navigate(Routes.CALM) { popUpTo(Routes.CHILD_HOME) { inclusive = false } }
            }
        }
    }

    // Keep navigation consistent if data changes underneath (e.g. "erase all", last child deleted).
    LaunchedEffect(state) {
        val route = navController.currentDestination?.route
        when (state) {
            AppState.NeedsOnboarding -> if (route != null && route !in Routes.onboarding) navController.resetTo(Routes.WELCOME)
            is AppState.NeedsChild -> if (route != null && route !in Routes.onboarding && route != Routes.FIRST_CHILD) {
                navController.resetTo(Routes.FIRST_CHILD)
            }
            else -> Unit
        }
    }

    val ready = state as? AppState.Ready
    val childPalette = ready?.let { CalmPalette.fromKey(it.sensory.palette) } ?: CalmPalette.SOFT_SKY

    // Soft cross-fades between screens; instant when reduced motion is on.
    val stillNav = com.turtlenook.app.ui.components.rememberReduceMotion(ready?.sensory?.reduceMotion ?: false)
    val fadeIn = if (stillNav) androidx.compose.animation.EnterTransition.None
        else androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(300))
    val fadeOut = if (stillNav) androidx.compose.animation.ExitTransition.None
        else androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200))
    NavHost(
        navController,
        startDestination = start,
        enterTransition = { fadeIn },
        exitTransition = { fadeOut },
        popEnterTransition = { fadeIn },
        popExitTransition = { fadeOut },
    ) {
        // ---------- Onboarding ----------
        composable(Routes.WELCOME) {
            ParentTheme { WelcomeScreen(onContinue = { navController.navigate(Routes.PARENT_SETUP) }) }
        }
        composable(Routes.PARENT_SETUP) {
            ParentTheme {
                ParentSetupScreen(
                    container = container,
                    onDone = { navController.resetTo(Routes.FIRST_CHILD) },
                    onBack = { navController.popBackStack() },
                )
            }
        }
        composable(Routes.FIRST_CHILD) {
            val parentId = when (val s = state) {
                is AppState.NeedsChild -> s.parent.id
                is AppState.Ready -> s.parent.id
                else -> null
            }
            if (parentId != null) ParentTheme {
                ChildEditScreen(
                    container = container,
                    parentId = parentId,
                    childId = null,
                    onSaved = { id -> navController.resetTo(Routes.firstSensory(id)) },
                    onDeleted = {},
                    onBack = null,
                )
            }
        }
        composable(
            Routes.FIRST_SENSORY,
            arguments = listOf(navArgument("childId") { type = NavType.LongType }),
        ) { entry ->
            val childId = entry.arguments?.getLong("childId") ?: return@composable
            val name = ready?.children?.firstOrNull { it.id == childId }?.nickname ?: "your child"
            ParentTheme {
                SensorySettingsScreen(
                    container = container,
                    childId = childId,
                    childName = name,
                    isFirstSetup = true,
                    onDone = { navController.resetTo(Routes.CHILD_HOME) },
                    onBack = null,
                )
            }
        }

        // ---------- Child Mode ----------
        composable(Routes.CHILD_HOME) {
            val s = ready ?: return@composable
            ChildTheme(childPalette) {
                ChildHomeScreen(
                    state = s,
                    onCalm = { navController.navigate(Routes.CALM) },
                    onFeelings = { navController.navigate(Routes.feelings(false)) },
                    onMyCalmThings = { navController.navigate(Routes.MY_CALM) },
                    onParent = { navController.navigate(Routes.PIN) },
                    onMeltdownGuide = { navController.navigate(Routes.SAFETY) },
                    onBedtime = { navController.navigate(Routes.BEDTIME) },
                    onNeeds = { navController.navigate(Routes.NEEDS) },
                    onWait = { navController.navigate(Routes.WAIT) },
                    onFirstThen = { navController.navigate(Routes.FIRST_THEN) },
                )
            }
        }
        composable(Routes.CALM) {
            val s = ready ?: return@composable
            // Saveable, so returning from an activity doesn't count as a new opening.
            var logged by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                if (!logged) {
                    logged = true
                    container.calmEventRepository.record(CalmEventEntity(childId = s.child.id, kind = CalmEventKind.CALM_OPENED.name))
                }
            }
            CalmModeScreen(
                container = container,
                state = s,
                showAll = false,
                onActivity = { id, dim -> navController.navigate(Routes.activity(id, dim)) },
                onExit = { navController.popBackStack(Routes.CHILD_HOME, inclusive = false) },
                // One tap on CALM goes straight into the child's first calm thing.
                autoStartFirst = true,
            )
        }
        composable(Routes.MY_CALM) {
            val s = ready ?: return@composable
            CalmModeScreen(
                container = container,
                state = s,
                showAll = true,
                onActivity = { id, dim -> navController.navigate(Routes.activity(id, dim)) },
                onExit = { navController.popBackStack() },
            )
        }
        composable(
            Routes.ACTIVITY,
            arguments = listOf(
                navArgument("activityId") { type = NavType.LongType },
                navArgument("dim") { type = NavType.BoolType; defaultValue = false },
            ),
        ) { entry ->
            val s = ready ?: return@composable
            val id = entry.arguments?.getLong("activityId") ?: return@composable
            val dim = entry.arguments?.getBoolean("dim") ?: false
            var loaded by remember(id) { mutableStateOf(false) }
            val activity by produceState<CalmingActivityEntity?>(null, id) {
                value = container.activityRepository.getActivity(id)
                loaded = true
            }
            val videos by remember(s.child.id) { container.childRepository.observeVideos(s.child.id) }
                .collectAsStateWithLifecycle(emptyList())
            val startedAt = rememberSaveable(id) { System.currentTimeMillis() }
            fun logUse(outcome: ActivityOutcome) {
                val a = activity ?: return
                val childId = s.child.id
                container.appScope.launch {
                    container.calmEventRepository.record(
                        CalmEventEntity(
                            childId = childId,
                            kind = CalmEventKind.ACTIVITY.name,
                            activityTitle = a.title,
                            outcome = outcome.name,
                            durationMs = System.currentTimeMillis() - startedAt,
                        )
                    )
                }
            }
            DisposableEffect(Unit) { onDispose { if (s.sensory.readAloud) container.speaker.stop() } }
            ActivityScreen(
                onSpeak = if (s.sensory.readAloud) { text -> container.speaker.speak(text) } else null,
                quiet = container.speaker.quiet,
                onQuietChange = {
                    container.speaker.setQuiet(it)
                    // "Make it quieter" hushes everything: a calming sound fades out too (it can be picked again).
                    if (it) container.calmSounds.stop()
                },
                soundPlayer = container.calmSounds,
                videos = videos,
                loading = !loaded,
                dim = dim,
                activity = activity,
                child = s.child,
                sensory = s.sensory,
                onDone = {
                    logUse(ActivityOutcome.DONE)
                    // Back to wherever the child started (Calm Mode returns home; My calm things returns to its list).
                    if (!navController.popBackStack(Routes.CALM, inclusive = true)) navController.popBackStack()
                },
                onSomethingElse = {
                    logUse(ActivityOutcome.SOMETHING_ELSE)
                    navController.popBackStack()
                },
            )
        }
        composable(
            Routes.FEELINGS,
            arguments = listOf(navArgument("assisted") { type = NavType.BoolType; defaultValue = false }),
        ) { entry ->
            val s = ready ?: return@composable
            val assisted = entry.arguments?.getBoolean("assisted") ?: false
            ChildTheme(childPalette) {
                EmotionCheckInScreen(
                    container = container,
                    childId = s.child.id,
                    childName = s.child.nickname,
                    parentAssisted = assisted,
                    onCalm = {
                        navController.navigate(Routes.CALM) {
                            popUpTo(Routes.CHILD_HOME)
                        }
                    },
                    onClose = { navController.popBackStack() },
                )
            }
        }

        // ---------- Parent Mode (behind PIN) ----------
        composable(Routes.PIN) {
            ParentTheme {
                PinGateScreen(
                    container = container,
                    onUnlocked = {
                        navController.navigate(Routes.PARENT_HOME) { popUpTo(Routes.CHILD_HOME) }
                    },
                    onBack = { navController.popBackStack() },
                    onErased = { navController.resetTo(Routes.WELCOME) },
                )
            }
        }
        composable(Routes.PARENT_HOME) {
            val s = ready ?: return@composable
            ParentTheme {
                ParentHomeScreen(
                    state = s,
                    onSelectChild = appViewModel::selectChild,
                    onAddChild = { navController.navigate(Routes.childEdit(null)) },
                    onEditChild = { navController.navigate(Routes.childEdit(s.child.id)) },
                    onSensory = { navController.navigate(Routes.SENSORY) },
                    onActivities = { navController.navigate(Routes.ACTIVITIES) },
                    onCheckInForChild = { navController.navigate(Routes.feelings(true)) },
                    onHistory = { navController.navigate(Routes.HISTORY) },
                    onSafety = { navController.navigate(Routes.SAFETY) },
                    onShare = { navController.navigate(Routes.SHARE) },
                    onReport = { navController.navigate(Routes.REPORT) },
                    onBedtime = { navController.navigate(Routes.BEDTIME_SETUP) },
                    onNeeds = { navController.navigate(Routes.NEEDS_SETUP) },
                    onFirstThen = { navController.navigate(Routes.FIRST_THEN_SETUP) },
                    onEpisodes = { navController.navigate(Routes.EPISODES) },
                    onAbout = { navController.navigate(Routes.ABOUT) },
                    onSettings = { navController.navigate(Routes.PARENT_SETTINGS) },
                    // Leaving Parent Mode always locks it again: the PIN is asked for next time.
                    onExit = { navController.popBackStack(Routes.CHILD_HOME, inclusive = false) },
                )
            }
        }
        composable(
            Routes.CHILD_EDIT,
            arguments = listOf(navArgument("childId") { type = NavType.LongType }),
        ) { entry ->
            val s = ready ?: return@composable
            val raw = entry.arguments?.getLong("childId") ?: NEW_ID
            val childId = raw.takeIf { it != NEW_ID }
            ParentTheme {
                ChildEditScreen(
                    container = container,
                    parentId = s.parent.id,
                    childId = childId,
                    onSaved = { id ->
                        if (childId == null) {
                            appViewModel.selectChild(id)
                            navController.navigate(Routes.SENSORY) { popUpTo(Routes.PARENT_HOME) }
                        } else {
                            navController.popBackStack()
                        }
                    },
                    onDeleted = { navController.popBackStack(Routes.PARENT_HOME, inclusive = false) },
                    onBack = { navController.popBackStack() },
                )
            }
        }
        composable(Routes.SENSORY) {
            val s = ready ?: return@composable
            ParentTheme {
                SensorySettingsScreen(
                    container = container,
                    childId = s.child.id,
                    childName = s.child.nickname,
                    isFirstSetup = false,
                    onDone = { navController.popBackStack() },
                    onBack = { navController.popBackStack() },
                )
            }
        }
        composable(Routes.ACTIVITIES) {
            val s = ready ?: return@composable
            ParentTheme {
                ActivityManagerScreen(
                    container = container,
                    parentId = s.parent.id,
                    childId = s.child.id,
                    childName = s.child.nickname,
                    sensory = s.sensory,
                    onAddCustom = { navController.navigate(Routes.activityEdit(null)) },
                    onEditCustom = { navController.navigate(Routes.activityEdit(it)) },
                    onBack = { navController.popBackStack() },
                )
            }
        }
        composable(
            Routes.ACTIVITY_EDIT,
            arguments = listOf(navArgument("activityId") { type = NavType.LongType }),
        ) { entry ->
            val s = ready ?: return@composable
            val raw = entry.arguments?.getLong("activityId") ?: NEW_ID
            ParentTheme {
                ActivityEditScreen(
                    container = container,
                    parentId = s.parent.id,
                    childId = s.child.id,
                    activityId = raw.takeIf { it != NEW_ID },
                    onDone = { navController.popBackStack() },
                    onBack = { navController.popBackStack() },
                )
            }
        }
        composable(Routes.HISTORY) {
            val s = ready ?: return@composable
            ParentTheme { FeelingsHistoryScreen(container, s.child.id, s.child.nickname, onBack = { navController.popBackStack() }) }
        }
        composable(Routes.NEEDS) {
            val s = ready ?: return@composable
            NeedsBoardScreen(container, s, onExit = { navController.popBackStack() })
        }
        composable(Routes.NEEDS_SETUP) {
            val s = ready ?: return@composable
            ParentTheme { NeedsSetupScreen(container, s.child.id, s.child.nickname, onBack = { navController.popBackStack() }) }
        }
        composable(Routes.EPISODES) {
            val s = ready ?: return@composable
            ParentTheme { EpisodeJournalScreen(container, s.child.id, s.child.nickname, onBack = { navController.popBackStack() }) }
        }
        composable(Routes.FIRST_THEN) {
            val s = ready ?: return@composable
            FirstThenBoardScreen(container, s, onExit = { navController.popBackStack() })
        }
        composable(Routes.FIRST_THEN_SETUP) {
            val s = ready ?: return@composable
            ParentTheme { FirstThenSetupScreen(container, s.child.id, s.child.nickname, onBack = { navController.popBackStack() }) }
        }
        composable(Routes.WAIT) {
            val s = ready ?: return@composable
            WaitTimerScreen(s, onExit = { navController.popBackStack() })
        }
        composable(Routes.BEDTIME) {
            val s = ready ?: return@composable
            BedtimeScreen(container, s, onExit = { navController.popBackStack() })
        }
        composable(Routes.BEDTIME_SETUP) {
            val s = ready ?: return@composable
            ParentTheme { BedtimeRoutineScreen(container, s.child.id, s.child.nickname, onBack = { navController.popBackStack() }) }
        }
        composable(Routes.REPORT) {
            val s = ready ?: return@composable
            ParentTheme { TherapistReportScreen(container, s, onBack = { navController.popBackStack() }) }
        }
        composable(Routes.SHARE) {
            val s = ready ?: return@composable
            ParentTheme { TeacherShareScreen(container, s, onBack = { navController.popBackStack() }) }
        }
        composable(Routes.SAFETY) { ParentTheme { SafetyScreen(onBack = { navController.popBackStack() }) } }
        composable(Routes.ABOUT) { ParentTheme { AboutScreen(onBack = { navController.popBackStack() }) } }
        composable(Routes.PARENT_SETTINGS) {
            ParentTheme {
                ParentSettingsScreen(
                    container = container,
                    onBack = { navController.popBackStack() },
                    onErased = { navController.resetTo(Routes.WELCOME) },
                )
            }
        }
    }
}

/** Navigate to [route] and clear the whole back stack, so Back can't return to old screens. */
fun NavHostController.resetTo(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
