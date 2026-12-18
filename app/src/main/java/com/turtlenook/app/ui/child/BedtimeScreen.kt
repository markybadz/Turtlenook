package com.turtlenook.app.ui.child

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.turtlenook.app.ui.calm.CalmSoundPlayer
import com.turtlenook.app.ui.calm.CalmSoundsPanel
import com.turtlenook.app.ui.components.navBarsBottomPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import com.turtlenook.app.R
import com.turtlenook.app.domain.BedtimeProgress
import com.turtlenook.app.domain.displayName
import com.turtlenook.app.ui.components.ListBreathingRoom
import com.turtlenook.app.ui.components.rememberReduceMotion
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.domain.CalmPalette
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.navigation.AppState
import com.turtlenook.app.ui.theme.ChildTheme

/**
 * A picture bedtime routine: the same short steps in the same order every night.
 * Always in the dim palette. No stars, points or praise: a step is simply done.
 * Each step carries a badge (tick + "Done", "Now", or its number), so state never relies on colour.
 * Ticks are saved on the device for tonight only, so leaving and coming back keeps the child's
 * place, and the next evening starts from the first step. "Start again" resets tonight.
 */
@Composable
fun BedtimeScreen(container: AppContainer, state: AppState.Ready, onExit: () -> Unit) {
    val child = state.child
    LaunchedEffect(child.id) { container.routineRepository.ensureDefaults(child.id) }
    val all by remember(child.id) { container.routineRepository.observe(child.id) }.collectAsState(initial = null)
    val steps = all?.filter { it.enabled }
    val progressStore = container.bedtimeProgress
    var done by remember(child.id) { mutableStateOf(progressStore.load(child.id)) }
    fun updateDone(next: Set<Long>) {
        done = next
        progressStore.save(child.id, next)
    }
    val stepIds = steps?.map { it.id }.orEmpty()
    val current = BedtimeProgress.currentIndex(stepIds, done)
    val reduceMotion = rememberReduceMotion(state.sensory.reduceMotion)
    val listState = rememberLazyListState()
    val sounds = container.calmSounds
    var showSounds by rememberSaveable { mutableStateOf(false) }
    var timerPreset by rememberSaveable { mutableStateOf(false) }
    // Leaving bedtime ends any sleep sound (it also stops by itself when the sleep timer ends).
    DisposableEffect(sounds) { onDispose { sounds.stop() } }

    // Keep the current step in view as the child moves through the routine.
    LaunchedEffect(current, steps?.size) {
        val n = steps?.size ?: 0
        if (current in 0 until n) {
            if (reduceMotion) listState.scrollToItem(current) else listState.animateScrollToItem(current)
        }
    }

    ChildTheme(CalmPalette.LOW_LIGHT) {
        if (showSounds) SleepSoundsSheet(sounds, onDismiss = { showSounds = false })
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.bedtime_title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    if (done.isNotEmpty()) {
                        TextButton(
                            onClick = { updateDone(emptySet()) },
                            modifier = Modifier.heightIn(min = 56.dp),
                        ) { Text(stringResource(R.string.bedtime_start_again)) }
                    }
                    FilledTonalButton(onClick = onExit, modifier = Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.action_close)) }
                }
                if (state.sensory.soundsEnabled) {
                    val playingNow = sounds.current
                    OutlinedButton(
                        onClick = {
                            // Bedtime sounds default to stopping by themselves after 30 minutes; a grown-up can change it.
                            if (!timerPreset && sounds.timerMinutes == 0) sounds.setSleepTimer(30)
                            timerPreset = true
                            showSounds = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                    ) {
                        Text(
                            if (playingNow == null) stringResource(R.string.sleep_sounds_open)
                            else stringResource(R.string.sleep_sounds_open_playing, stringResource(playingNow.labelRes)),
                        )
                    }
                }
                if (steps == null) return@Column
                if (steps.isEmpty()) {
                    Text(stringResource(R.string.bedtime_empty), style = MaterialTheme.typography.titleMedium)
                    return@Column
                }
                val finished = current >= steps.size
                if (finished) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    ) {
                        EmojiIcon("🌙", size = 120)
                        StepBadge(StepState.DONE, 0)
                        Text(
                            stringResource(R.string.bedtime_goodnight, displayName(child.nickname)),
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center,
                        )
                        Text(stringResource(R.string.bedtime_all_done), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FilledTonalButton(
                            onClick = { updateDone(BedtimeProgress.backOne(stepIds, done)) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 64.dp),
                        ) { Text(stringResource(R.string.bedtime_back_step)) }
                        Button(
                            onClick = onExit,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 64.dp),
                        ) { Text(stringResource(R.string.action_close)) }
                    }
                    return@Column
                }
                LazyColumn(
                    Modifier.weight(1f),
                    state = listState,
                    // Breathing room after the last step so it is never sliced by the buttons below.
                    contentPadding = PaddingValues(bottom = ListBreathingRoom),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(steps, key = { _, s -> s.id }) { i, s ->
                        val stepState = when {
                            i < current -> StepState.DONE
                            i == current -> StepState.NOW
                            else -> StepState.NEXT
                        }
                        val isNow = stepState == StepState.NOW
                        val cd = stringResource(
                            when (stepState) {
                                StepState.DONE -> R.string.bedtime_step_cd_done
                                StepState.NOW -> R.string.bedtime_step_cd_now
                                StepState.NEXT -> R.string.bedtime_step_cd
                            },
                            i + 1,
                            s.title,
                        )
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isNow) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                            ),
                            border = if (isNow) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (stepState == StepState.DONE) 0.7f else 1f)
                                .clearAndSetSemantics { contentDescription = cd },
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                EmojiIcon(s.emoji, size = if (isNow) 56 else 34)
                                Text(
                                    s.title,
                                    style = if (isNow) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 16.dp),
                                )
                                StepBadge(stepState, i + 1)
                            }
                        }
                    }
                }
                val isLast = current == steps.size - 1
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (current > 0) {
                        FilledTonalButton(
                            onClick = { updateDone(BedtimeProgress.backOne(stepIds, done)) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 64.dp),
                        ) { Text(stringResource(R.string.bedtime_back_step)) }
                    }
                    Button(
                        onClick = { updateDone(BedtimeProgress.markCurrentDone(stepIds, done)) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(22.dp))
                        Text(
                            stringResource(if (isLast) R.string.bedtime_done_last else R.string.bedtime_done_step, steps[current].title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
                if (state.sensory.readAloud && !container.speaker.quiet) {
                    OutlinedButton(
                        onClick = { container.speaker.speak(steps[current].title) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.action_read_to_me)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepSoundsSheet(player: CalmSoundPlayer, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = navBarsBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.sleep_sounds_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            CalmSoundsPanel(player = player, soundsEnabled = true, modifier = Modifier.fillMaxWidth())
            FilledTonalButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) { Text(stringResource(R.string.action_close)) }
        }
    }
}

private enum class StepState { DONE, NOW, NEXT }

/** Icon + word badge for a step: tick "Done", arrow "Now", or the step number. */
@Composable
private fun StepBadge(state: StepState, number: Int) {
    val (bg, fg) = when (state) {
        StepState.DONE -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.onSecondary
        StepState.NOW -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
        StepState.NEXT -> MaterialTheme.colorScheme.surface to MaterialTheme.colorScheme.onSurface
    }
    Surface(shape = RoundedCornerShape(50), color = bg, contentColor = fg) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (state) {
                StepState.DONE -> {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(stringResource(R.string.bedtime_badge_done), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 4.dp))
                }
                StepState.NOW -> {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(stringResource(R.string.bedtime_badge_now), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 2.dp))
                }
                StepState.NEXT -> Text(number.toString(), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
