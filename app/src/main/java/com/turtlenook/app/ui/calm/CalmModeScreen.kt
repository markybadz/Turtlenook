package com.turtlenook.app.ui.calm

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.db.CalmingActivityEntity
import com.turtlenook.app.data.db.PlanActivity
import com.turtlenook.app.data.db.SensoryPreferenceEntity
import com.turtlenook.app.domain.ActivityCategory
import com.turtlenook.app.domain.CalmPalette
import com.turtlenook.app.domain.Emotion
import com.turtlenook.app.domain.InteractiveKind
import com.turtlenook.app.domain.SelectedBy
import com.turtlenook.app.ui.components.BigTile
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.components.FeelingFace
import com.turtlenook.app.ui.navigation.AppState
import com.turtlenook.app.ui.theme.ChildTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Hides the status/navigation bars and keeps the screen on while Calm Mode is open. */
@Composable
fun ImmersiveCalmWindow() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        ImmersiveCounter.users++
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        view.keepScreenOn = true
        onDispose {
            ImmersiveCounter.users--
            // During a screen change the old screen is disposed after the new one starts, so only
            // restore once nobody needs the calm window any more, and only after the change settles.
            view.post {
                if (ImmersiveCounter.users <= 0) {
                    ImmersiveCounter.users = 0
                    controller?.show(WindowInsetsCompat.Type.systemBars())
                    view.keepScreenOn = false
                }
            }
        }
    }
}

/** How many on-screen calm screens currently want bars hidden and the screen kept on (main thread only). */
private object ImmersiveCounter {
    var users = 0
}

/** Activities this child can see right now, after applying sensory settings. */
fun visibleActivities(plan: List<PlanActivity>, s: SensoryPreferenceEntity): List<CalmingActivityEntity> =
    plan.filter { it.enabled }
        .map { it.activity }
        .filterNot { it.category == ActivityCategory.BREATHING.name && !s.breathingEnabled }
        .filterNot { it.interactiveKind == InteractiveKind.SOFT_SOUND.name && !s.soundsEnabled }

/**
 * The flagship one-tap Calm Mode: a quiet, distraction-free screen with the child's own
 * calming choices. Works fully offline. Exit is always one tap away.
 */
@Composable
fun CalmModeScreen(
    container: AppContainer,
    state: AppState.Ready,
    showAll: Boolean,
    onActivity: (activityId: Long, dim: Boolean) -> Unit,
    onExit: () -> Unit,
) {
    val sensory = state.sensory
    val child = state.child
    var dim by rememberSaveable { mutableStateOf(sensory.quietModeDefault) }
    var thanked by remember { mutableStateOf<Emotion?>(null) }
    var expanded by rememberSaveable { mutableStateOf(showAll) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(child.id) { container.activityRepository.syncPlan(state.parent.id, child.id) }
    val plan by remember(child.id) { container.activityRepository.observePlan(child.id) }
        .collectAsState(initial = null)

    LaunchedEffect(thanked) {
        if (thanked != null) {
            delay(2_500); thanked = null
        }
    }

    if (!showAll) ImmersiveCalmWindow()

    val palette = if (dim) CalmPalette.LOW_LIGHT else CalmPalette.fromKey(sensory.palette)
    ChildTheme(palette) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(16.dp)
            ) {
                // Top bar: exit is always visible and large. Dim toggle next to it.
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = { dim = !dim },
                        modifier = Modifier.heightIn(min = 56.dp),
                    ) { Text(if (dim) "☀️ Brighter" else "🌙 Dimmer") }
                    Box(Modifier.weight(1f))
                    FilledTonalButton(
                        onClick = onExit,
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .semantics { contentDescription = "I'm done. Leave Calm Mode." },
                    ) { Text("I'm done") }
                }

                val p = plan
                if (p == null) return@Column
                val activities = visibleActivities(p, sensory)
                val limit = if (dim) 4 else 6
                val shown = if (expanded) activities else activities.take(limit)

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    item(span = { GridItemSpan(2) }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                if (showAll) "My calm things" else "You are safe. Take your time.",
                                style = MaterialTheme.typography.headlineSmall,
                                textAlign = TextAlign.Center,
                            )
                            if (child.comfortObject.isNotBlank() && !dim) {
                                Text(
                                    "🧸 ${child.comfortObject} can help too.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                        }
                    }
                    if (sensory.showFeelingsInCalm && !dim && !showAll) {
                        item(span = { GridItemSpan(2) }) {
                            FeelingsStrip(thanked) { e ->
                                scope.launch {
                                    container.emotionRepository.record(child.id, e, null, SelectedBy.CHILD)
                                    thanked = e
                                }
                            }
                        }
                    }
                    if (activities.isEmpty()) {
                        item(span = { GridItemSpan(2) }) {
                            Text(
                                "No calming activities are switched on yet. A grown-up can add them in Parent Mode.",
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    items(shown, key = { it.id }) { a ->
                        BigTile(label = a.title, onClick = { onActivity(a.id, dim) }) { EmojiIcon(a.emoji, size = 48) }
                    }
                    if (!expanded && activities.size > limit) {
                        item(span = { GridItemSpan(2) }) {
                            OutlinedButton(
                                onClick = { expanded = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp),
                            ) { Text("More ideas") }
                        }
                    }
                }
            }
        }
    }
}

/** Optional one-row feelings picker inside Calm Mode. Choosing is never required. */
@Composable
private fun FeelingsStrip(thanked: Emotion?, onPick: (Emotion) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            if (thanked != null) "Thank you for telling me." else "How do you feel? (you can skip)",
            style = MaterialTheme.typography.bodyLarge,
        )
        // Upset-type feelings first: these are most likely in Calm Mode.
        val order = listOf(Emotion.OVERWHELMED, Emotion.ANGRY, Emotion.SCARED, Emotion.SAD, Emotion.FRUSTRATED, Emotion.TIRED)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            order.forEach { e ->
                Box(
                    Modifier
                        .size(48.dp)
                        .semantics { contentDescription = e.childPrompt },
                ) {
                    FilledTonalButton(
                        onClick = { onPick(e) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(2.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) { FeelingFace(e, Modifier.fillMaxSize()) }
                }
            }
        }
    }
}
