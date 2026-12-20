package com.turtlenook.app.ui.calm

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import com.turtlenook.app.R
import com.turtlenook.app.ui.components.CalmToolkitGrid
import com.turtlenook.app.ui.components.DimOverlay
import com.turtlenook.app.ui.components.promptRes
import com.turtlenook.app.ui.components.safeTopAndSidesPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
import com.turtlenook.app.ui.components.FeelingFace
import com.turtlenook.app.ui.navigation.AppState
import com.turtlenook.app.ui.theme.ChildTheme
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
 *
 * With [autoStartFirst], the child's first calm thing (the top of the grown-up's list) opens
 * straight away, so a big moment needs no choosing. "Something else" there comes back to this
 * screen to swap tools; it does not start the first one again.
 */
@Composable
fun CalmModeScreen(
    container: AppContainer,
    state: AppState.Ready,
    showAll: Boolean,
    onActivity: (activityId: Long, dim: Boolean) -> Unit,
    onExit: () -> Unit,
    autoStartFirst: Boolean = false,
) {
    val sensory = state.sensory
    val child = state.child
    var dim by rememberSaveable { mutableStateOf(sensory.quietModeDefault) }
    var picked by rememberSaveable { mutableStateOf<Emotion?>(null) }
    var skippedFeelings by rememberSaveable { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf(showAll) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(child.id) { container.activityRepository.syncPlan(state.parent.id, child.id) }
    val plan by remember(child.id) { container.activityRepository.observePlan(child.id) }
        .collectAsState(initial = null)

    if (!showAll) ImmersiveCalmWindow()

    // Saveable, so coming back from the activity via "Something else" shows the choices instead.
    var autoStarted by rememberSaveable { mutableStateOf(!autoStartFirst) }
    val firstActivity = plan?.let { visibleActivities(it, sensory).firstOrNull() }
    LaunchedEffect(plan != null, autoStarted) {
        if (!autoStarted && plan != null) {
            autoStarted = true
            firstActivity?.let { onActivity(it.id, dim) }
        }
    }
    // Hide the choices for the moment before the first tool opens, so nothing flashes.
    val waitingForAutoStart = !autoStarted && (plan == null || firstActivity != null)

    val palette = if (dim) CalmPalette.LOW_LIGHT else CalmPalette.fromKey(sensory.palette)
    ChildTheme(palette) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .safeTopAndSidesPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp)
            ) {
                // Top bar: exit is always visible and large. Dim toggle next to it.
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    DimmerToggle(dim) { dim = it }
                    Box(Modifier.weight(1f))
                    val exitCd = stringResource(R.string.calm_exit_cd)
                    FilledTonalButton(
                        onClick = onExit,
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .semantics { contentDescription = exitCd },
                    ) { Text(stringResource(R.string.action_im_done)) }
                }

                val p = plan
                if (p == null || waitingForAutoStart) return@Column
                val activities = visibleActivities(p, sensory)
                val limit = if (dim) 4 else 6
                val shown = if (expanded) activities else activities.take(limit)

                CalmToolkitGrid(
                    activities = shown,
                    onPick = { onActivity(it.id, dim) },
                    modifier = Modifier.weight(1f),
                    header = {
                        item(span = { GridItemSpan(2) }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    stringResource(if (showAll) R.string.calm_title_my_things else R.string.calm_title_safe),
                                    style = MaterialTheme.typography.headlineSmall,
                                    textAlign = TextAlign.Center,
                                )
                                if (child.comfortObject.isNotBlank() && !dim) {
                                    Text(
                                        stringResource(R.string.calm_comfort_hint, child.comfortObject),
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                            }
                        }
                        if (sensory.showFeelingsInCalm && !dim && !showAll && !skippedFeelings) {
                            item(span = { GridItemSpan(2) }) {
                                FeelingsStrip(
                                    picked = picked,
                                    onPick = { e ->
                                        if (e != picked) {
                                            picked = e
                                            scope.launch { container.emotionRepository.record(child.id, e, null, SelectedBy.CHILD) }
                                        }
                                    },
                                    onClear = { picked = null },
                                    onSkip = { skippedFeelings = true },
                                )
                            }
                        }
                        if (activities.isEmpty()) {
                            item(span = { GridItemSpan(2) }) {
                                Text(
                                    stringResource(R.string.calm_empty),
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    },
                    footer = {
                        if (!expanded && activities.size > limit) {
                            item(span = { GridItemSpan(2) }) {
                                OutlinedButton(
                                    onClick = { expanded = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp),
                                ) { Text(stringResource(R.string.calm_more_ideas)) }
                            }
                        }
                    },
                )
            }
            DimOverlay(dim)
          }
        }
    }
}

/**
 * "Dimmer" switch. Off: moon + "Dimmer". On: tick + "Dimmer on", filled, so the state is shown by
 * an icon and words as well as colour. Tapping again turns it off.
 */
@Composable
internal fun DimmerToggle(dim: Boolean, onChange: (Boolean) -> Unit) {
    val stateText = stringResource(if (dim) R.string.state_on else R.string.state_off)
    val toggleModifier = Modifier
        .heightIn(min = 56.dp)
        .semantics {
            role = Role.Switch
            stateDescription = stateText
        }
    if (dim) {
        FilledTonalButton(onClick = { onChange(false) }, modifier = toggleModifier) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(stringResource(R.string.calm_dimmer_on), modifier = Modifier.padding(start = 6.dp))
        }
    } else {
        val dimmerCd = stringResource(R.string.calm_dimmer_cd)
        TextButton(onClick = { onChange(true) }, modifier = toggleModifier.semantics { contentDescription = dimmerCd }) {
            // The moon emoji is decorative; TalkBack reads "Dimmer" without "crescent moon".
            Text(stringResource(R.string.calm_dimmer))
        }
    }
}

/** Calm Mode's feelings strip, in this order: upset-type feelings first, then calm. */
private val CalmFeelings = listOf(
    Emotion.OVERWHELMED, Emotion.ANGRY, Emotion.SCARED, Emotion.SAD, Emotion.FRUSTRATED, Emotion.TIRED, Emotion.CALM,
)

/**
 * Optional feelings picker inside Calm Mode. Choosing is never required: "Skip" hides it, "Clear"
 * un-picks. Each face is at least 52dp, and the chosen one gets a ring plus a tick badge.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeelingsStrip(picked: Emotion?, onPick: (Emotion) -> Unit, onClear: () -> Unit, onSkip: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(if (picked != null) R.string.calm_feelings_thanks else R.string.calm_feelings_question),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CalmFeelings.forEach { e ->
                val selected = e == picked
                val label = stringResource(e.promptRes())
                Box(
                    Modifier
                        .size(52.dp)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onPick(e) })
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) {
                    FeelingFace(
                        e,
                        Modifier
                            .fillMaxSize()
                            .padding(if (selected) 0.dp else 4.dp)
                            .then(
                                if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                else Modifier
                            ),
                    )
                    if (selected) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(20.dp)
                                .background(MaterialTheme.colorScheme.surface, CircleShape),
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (picked != null) {
                TextButton(onClick = onClear, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.calm_feelings_clear))
                }
            }
            TextButton(onClick = onSkip, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.calm_feelings_skip))
            }
        }
    }
}
