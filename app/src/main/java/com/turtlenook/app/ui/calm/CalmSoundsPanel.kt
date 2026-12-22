package com.turtlenook.app.ui.calm

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.turtlenook.app.R
import com.turtlenook.app.ui.components.EmojiIcon
import kotlinx.coroutines.delay

/**
 * Pick a calming sound, how loud it is, and (optionally) when it stops by itself.
 * Sounds are always optional: nothing plays until a tile is tapped.
 * The playing sound shows a tick and the word "Playing", never colour alone.
 * Not scrollable itself; the caller decides where it scrolls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalmSoundsPanel(
    player: CalmSoundPlayer,
    soundsEnabled: Boolean,
    modifier: Modifier = Modifier,
    showTimer: Boolean = true,
) {
    if (!soundsEnabled) {
        Text(
            stringResource(R.string.sound_off),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = modifier,
        )
        return
    }
    val current = player.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.sound_starts_quiet), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)

        // Two groups: calming music first, then nature sounds.
        listOf(
            R.string.sound_group_music to CalmSound.entries.filter { it.isMusic },
            R.string.sound_group_sounds to CalmSound.entries.filterNot { it.isMusic },
        ).forEach { (titleRes, group) ->
            SectionLabel(stringResource(titleRes))
            if (group.firstOrNull()?.isMusic == true) PlayAllTile(player)
            group.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { sound ->
                        SoundTile(
                            sound = sound,
                            playing = current == sound,
                            onToggle = { on -> if (on) player.play(sound) else player.stop() },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    // Keep a lone last tile half-width, like the others.
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        if (current != null) {
            Button(
                onClick = { player.stop() },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp),
            ) {
                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(22.dp))
                Text(stringResource(R.string.sound_stop), modifier = Modifier.padding(start = 6.dp))
            }
        }

        SectionLabel(stringResource(R.string.sound_how_loud))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), modifier = Modifier.fillMaxWidth()) {
            SoundLevel.entries.forEach { lvl ->
                ChoiceChip(stringResource(lvl.labelRes), selected = player.level == lvl) { player.changeLevel(lvl) }
            }
        }

        if (showTimer) {
            SectionLabel(stringResource(R.string.sound_timer_title))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), modifier = Modifier.fillMaxWidth()) {
                CalmSoundPlayer.TIMER_CHOICES.forEach { min ->
                    val label = if (min == 0) stringResource(R.string.sound_timer_off) else stringResource(R.string.sound_timer_minutes, min)
                    ChoiceChip(label, selected = player.timerMinutes == min) { player.setSleepTimer(min) }
                }
            }
            player.timerEndsAt?.let { endsAt ->
                var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
                LaunchedEffect(endsAt) {
                    while (true) {
                        now = System.currentTimeMillis()
                        delay(15_000)
                    }
                }
                val minutesLeft = (((endsAt - now).coerceAtLeast(0) + 59_999) / 60_000).toInt().coerceAtLeast(1)
                Text(
                    pluralStringResource(R.plurals.sound_timer_left, minutesLeft, minutesLeft),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SoundTile(sound: CalmSound, playing: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(sound.labelRes)
    val cd = stringResource(if (playing) R.string.sound_tile_cd_playing else R.string.sound_tile_cd, label)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (playing) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = if (playing) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier
            .heightIn(min = 112.dp)
            .toggleable(value = playing, role = Role.Switch, onValueChange = onToggle)
            .clearAndSetSemantics { contentDescription = cd },
    ) {
        Column(
            Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            EmojiIcon(sound.emoji, size = 44)
            Text(label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            if (playing) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.sound_playing), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 4.dp))
                }
            }
        }
    }
}

/** "Play all music": the calm tunes one after another. State shown with an icon and words, not colour alone. */
@Composable
private fun PlayAllTile(player: CalmSoundPlayer) {
    val on = player.playlistOn
    val playingName = player.current?.let { stringResource(it.labelRes) }
    val cd = if (on) stringResource(R.string.music_play_all_cd_on) else stringResource(R.string.music_play_all_cd)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (on) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = if (on) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .toggleable(value = on, role = Role.Switch, onValueChange = { if (it) player.playAllMusic() else player.stop() })
            .clearAndSetSemantics { contentDescription = cd },
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            EmojiIcon("🎵", size = 36)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(stringResource(R.string.music_play_all), style = MaterialTheme.typography.titleMedium)
                Text(
                    if (on && playingName != null) stringResource(R.string.music_play_all_now, playingName)
                    else stringResource(R.string.music_play_all_sub),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (on) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(22.dp))
                Text(stringResource(R.string.sound_playing), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 4.dp))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { heading() },
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.titleSmall) },
        leadingIcon = if (selected) {
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
        } else null,
        modifier = Modifier.heightIn(min = 48.dp),
    )
}
