package com.turtlenook.app.ui.needs

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import com.turtlenook.app.R
import com.turtlenook.app.ui.components.navBarsBottomPadding
import com.turtlenook.app.ui.components.safeTopAndSidesPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.db.NeedButtonEntity
import com.turtlenook.app.domain.CalmPalette
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.components.UriImage
import com.turtlenook.app.ui.navigation.AppState
import com.turtlenook.app.ui.theme.ChildTheme

/**
 * "I need..." board: big picture buttons. Tapping one shows the phrase large, so a grown-up can see it,
 * and says it aloud if the parent allowed that. Nothing flashes or animates.
 */
@Composable
fun NeedsBoardScreen(container: AppContainer, state: AppState.Ready, onExit: () -> Unit) {
    val child = state.child
    val sensory = state.sensory
    LaunchedEffect(child.id) { container.needRepository.ensureDefaults(child.id) }
    val all by remember(child.id) { container.needRepository.observe(child.id) }.collectAsState(initial = null)
    val buttons = all?.filter { it.enabled }
    var shown by remember { mutableStateOf<NeedButtonEntity?>(null) }
    val haptics = LocalHapticFeedback.current
    val voiceOn = sensory.needVoice && !container.speaker.quiet

    fun choose(b: NeedButtonEntity) {
        // Tap confirmation: a light buzz, the chosen picture large with a tick, and the voice if allowed.
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        shown = b
        if (voiceOn) container.speaker.speak(b.phrase)
    }

    ChildTheme(if (sensory.quietModeDefault) CalmPalette.LOW_LIGHT else CalmPalette.fromKey(sensory.palette)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier
                    .fillMaxSize()
                    .safeTopAndSidesPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.needs_title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    FilledTonalButton(onClick = onExit, modifier = Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.action_close)) }
                }
                val s = shown
                if (s != null) {
                    BackHandler { shown = null }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
                    ) {
                        NeedPicture(s, Modifier.size(200.dp), emojiSize = 140)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(22.dp))
                                Text(stringResource(R.string.needs_chosen), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                        Text(s.phrase, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
                        if (voiceOn) {
                            FilledTonalButton(
                                onClick = { container.speaker.speak(s.phrase) },
                                modifier = Modifier.heightIn(min = 56.dp),
                            ) { Text(stringResource(R.string.needs_say_again)) }
                        }
                    }
                    Button(
                        onClick = { shown = null },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = navBarsBottomPadding(16.dp))
                            .heightIn(min = 64.dp),
                    ) { Text(stringResource(R.string.needs_back)) }
                    return@Column
                }
                if (buttons == null) return@Column
                if (buttons.isEmpty()) {
                    Text(stringResource(R.string.needs_empty), style = MaterialTheme.typography.titleMedium)
                    return@Column
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 150.dp),
                    contentPadding = PaddingValues(bottom = navBarsBottomPadding()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(buttons, key = { it.id }) { b ->
                        Card(
                            onClick = { choose(b) },
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier
                                .aspectRatio(1f)
                                .semantics { contentDescription = b.phrase },
                        ) {
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                NeedPicture(b, Modifier.size(84.dp), emojiSize = 64)
                                Text(b.label, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun NeedPicture(b: NeedButtonEntity, modifier: Modifier, emojiSize: Int) {
    val photo = b.photoUri
    if (photo != null) {
        UriImage(photo, modifier.clip(RoundedCornerShape(16.dp))) { Box(modifier, contentAlignment = Alignment.Center) { EmojiIcon(b.emoji, emojiSize) } }
    } else {
        Box(modifier, contentAlignment = Alignment.Center) { EmojiIcon(b.emoji, emojiSize) }
    }
}
