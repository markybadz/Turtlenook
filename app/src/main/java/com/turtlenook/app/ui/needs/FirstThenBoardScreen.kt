package com.turtlenook.app.ui.needs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.R
import com.turtlenook.app.domain.CalmPalette
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.components.UriImage
import com.turtlenook.app.ui.components.navBarsBottomPadding
import com.turtlenook.app.ui.components.safeTopAndSidesPadding
import com.turtlenook.app.ui.navigation.AppState
import com.turtlenook.app.ui.theme.ChildTheme
import kotlinx.coroutines.launch

/**
 * "First, then" board: two big pictures. A tap on "First is done" ticks the first card and marks the
 * second as "Now". No praise or rewards, just the order of things. Nothing animates.
 */
@Composable
fun FirstThenBoardScreen(container: AppContainer, state: AppState.Ready, onExit: () -> Unit) {
    val child = state.child
    val sensory = state.sensory
    val board by remember(child.id) { container.firstThenRepository.observe(child.id) }.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val voiceOn = sensory.needVoice && !container.speaker.quiet

    ChildTheme(if (sensory.quietModeDefault) CalmPalette.LOW_LIGHT else CalmPalette.fromKey(sensory.palette)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier
                    .fillMaxSize()
                    .safeTopAndSidesPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarsBottomPadding(16.dp)),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.firstthen_title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    FilledTonalButton(onClick = onExit, modifier = Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.action_close)) }
                }
                val b = board
                if (b == null || !b.isSet) {
                    Text(stringResource(R.string.firstthen_empty), style = MaterialTheme.typography.titleMedium)
                    return@Column
                }
                StepCard(
                    heading = stringResource(R.string.firstthen_first),
                    label = b.firstLabel,
                    emoji = b.firstEmoji,
                    photo = b.firstPhoto,
                    done = b.firstDone,
                    current = !b.firstDone,
                )
                StepCard(
                    heading = stringResource(R.string.firstthen_then),
                    label = b.thenLabel,
                    emoji = b.thenEmoji,
                    photo = b.thenPhoto,
                    done = false,
                    current = b.firstDone,
                )
                if (voiceOn) {
                    val spoken = stringResource(R.string.firstthen_say, b.firstLabel, b.thenLabel)
                    FilledTonalButton(
                        onClick = { container.speaker.speak(spoken) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.firstthen_say_button)) }
                }
                if (!b.firstDone) {
                    Button(
                        onClick = { scope.launch { container.firstThenRepository.setDone(child.id, true) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp),
                    ) { Text(stringResource(R.string.firstthen_done)) }
                } else {
                    FilledTonalButton(
                        onClick = { scope.launch { container.firstThenRepository.setDone(child.id, false) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp),
                    ) { Text(stringResource(R.string.firstthen_again)) }
                }
            }
        }
    }
}

@Composable
private fun StepCard(heading: String, label: String, emoji: String, photo: String?, done: Boolean, current: Boolean) {
    val stateText = when {
        done -> stringResource(R.string.firstthen_state_done)
        current -> stringResource(R.string.firstthen_state_now)
        else -> stringResource(R.string.firstthen_state_next)
    }
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = if (current) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (current) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        border = if (current) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = "$heading: $label. $stateText" },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(heading, style = MaterialTheme.typography.headlineSmall)
            Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
                if (photo != null) {
                    UriImage(photo, Modifier.size(140.dp).clip(RoundedCornerShape(20.dp))) { EmojiIcon(emoji, 100) }
                } else {
                    EmojiIcon(emoji, 100)
                }
            }
            Text(label, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            // Words and a tick, never colour alone.
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (done) Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(22.dp))
                Text(stateText, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = if (done) 6.dp else 0.dp))
            }
        }
    }
}
