package com.turtlenook.app.ui.parent

import com.turtlenook.app.ui.components.labelRes
import com.turtlenook.app.domain.displayName
import androidx.compose.ui.platform.LocalContext
import com.turtlenook.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.db.SensoryPreferenceEntity
import com.turtlenook.app.data.repository.Outcome
import com.turtlenook.app.domain.BreathingPace
import com.turtlenook.app.domain.CalmPalette
import com.turtlenook.app.domain.SensitivityLevel
import com.turtlenook.app.domain.Validation
import com.turtlenook.app.ui.components.CalmTopBar
import com.turtlenook.app.ui.components.ChoiceRow
import com.turtlenook.app.ui.components.ErrorText
import com.turtlenook.app.ui.components.SectionCard
import kotlinx.coroutines.launch

/**
 * Sensory profile. These settings change how Child Mode looks and behaves, so each child
 * gets a calming experience shaped around them rather than one approach for everyone.
 */
@Composable
fun SensorySettingsScreen(
    container: AppContainer,
    childId: Long,
    childName: String,
    isFirstSetup: Boolean,
    onDone: () -> Unit,
    onBack: (() -> Unit)?,
) {
    var pref by remember { mutableStateOf<SensoryPreferenceEntity?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    // What was last saved, so leaving with unsaved changes can ask first instead of dropping them.
    var original by remember { mutableStateOf<SensoryPreferenceEntity?>(null) }
    var askLeave by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val res = LocalContext.current.resources

    LaunchedEffect(childId) {
        val loaded = container.childRepository.getSensory(childId)
        original = loaded
        pref = loaded
    }

    val dirty = pref != null && pref != original
    fun save(then: () -> Unit) {
        val p = pref ?: return
        saving = true
        scope.launch {
            when (val r = container.childRepository.saveSensory(p)) {
                is Outcome.Ok -> { original = p; then() }
                is Outcome.Error -> error = r.message
            }
            saving = false
        }
    }
    BackHandler(enabled = dirty && onBack != null) { askLeave = true }
    val topBack: (() -> Unit)? = onBack?.let { back -> { if (dirty) askLeave = true else back() } }

    if (askLeave && onBack != null) {
        AlertDialog(
            onDismissRequest = { askLeave = false },
            title = { Text(stringResource(R.string.sensory_keep_title)) },
            text = { Text(stringResource(R.string.sensory_keep_body, displayName(childName))) },
            confirmButton = { TextButton(onClick = { askLeave = false; save(onDone) }) { Text(stringResource(R.string.action_save)) } },
            dismissButton = { TextButton(onClick = { askLeave = false; onBack() }) { Text(stringResource(R.string.sensory_keep_discard)) } },
        )
    }

    Scaffold(topBar = { CalmTopBar(stringResource(R.string.sensory_title, displayName(childName)), topBack) }) { padding ->
        val p = pref
        if (p == null) return@Scaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isFirstSetup) {
                Text(
                    stringResource(R.string.sensory_intro, displayName(childName)),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            SectionCard {
                Column {
                    Text(stringResource(R.string.sensory_sounds), style = MaterialTheme.typography.titleMedium)
                    ChoiceRow(SensitivityLevel.entries, SensitivityLevel.fromKey(p.soundSensitivity), { res.getString(it.labelRes()) }) {
                        pref = p.copy(
                            soundSensitivity = it.name,
                            // Very sound-sensitive children: switch app sounds off automatically.
                            soundsEnabled = if (it == SensitivityLevel.HIGH) false else p.soundsEnabled,
                        )
                    }
                    ToggleRow(
                        stringResource(R.string.sensory_allow_sounds),
                        stringResource(R.string.sensory_allow_sounds_sub),
                        p.soundsEnabled,
                    ) { pref = p.copy(soundsEnabled = it) }
                }
            }
            SectionCard {
                Column {
                    Text(stringResource(R.string.sensory_light), style = MaterialTheme.typography.titleMedium)
                    ChoiceRow(SensitivityLevel.entries, SensitivityLevel.fromKey(p.lightSensitivity), { res.getString(it.labelRes()) }) {
                        pref = p.copy(
                            lightSensitivity = it.name,
                            palette = if (it == SensitivityLevel.HIGH) CalmPalette.LOW_LIGHT.name else p.palette,
                        )
                    }
                    Text(stringResource(R.string.sensory_colours), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                    ChoiceRow(CalmPalette.entries, CalmPalette.fromKey(p.palette), { res.getString(it.labelRes()) }) {
                        pref = p.copy(palette = it.name)
                    }
                }
            }
            SectionCard {
                Column {
                    Text(stringResource(R.string.sensory_touch), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.sensory_touch_sub),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    ChoiceRow(SensitivityLevel.entries, SensitivityLevel.fromKey(p.touchSensitivity), { res.getString(it.labelRes()) }) {
                        pref = p.copy(touchSensitivity = it.name)
                    }
                }
            }
            SectionCard {
                Column {
                    Text(stringResource(R.string.sensory_movement), style = MaterialTheme.typography.titleMedium)
                    ToggleRow(stringResource(R.string.sensory_reduce_motion), stringResource(R.string.sensory_reduce_motion_sub), p.reduceMotion) {
                        pref = p.copy(reduceMotion = it)
                    }
                    ToggleRow(stringResource(R.string.sensory_quiet), stringResource(R.string.sensory_quiet_sub), p.quietModeDefault) {
                        pref = p.copy(quietModeDefault = it)
                    }
                    ToggleRow(stringResource(R.string.sensory_ask_feelings), stringResource(R.string.sensory_ask_feelings_sub), p.showFeelingsInCalm) {
                        pref = p.copy(showFeelingsInCalm = it)
                    }
                }
            }
            SectionCard {
                Column {
                    Text(stringResource(R.string.sensory_breathing), style = MaterialTheme.typography.titleMedium)
                    ToggleRow(
                        stringResource(R.string.sensory_offer_breathing),
                        stringResource(R.string.sensory_offer_breathing_sub),
                        p.breathingEnabled,
                    ) { pref = p.copy(breathingEnabled = it) }
                    if (p.breathingEnabled) {
                        Text(stringResource(R.string.sensory_pace), style = MaterialTheme.typography.titleSmall)
                        ChoiceRow(BreathingPace.entries, BreathingPace.fromKey(p.breathingPace), { res.getString(it.labelRes()) }) {
                            pref = p.copy(breathingPace = it.name)
                        }
                    }
                }
            }
            SectionCard {
                Column {
                    Text(stringResource(R.string.sensory_voice), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.sensory_voice_sub),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    ToggleRow(
                        stringResource(R.string.sensory_read_aloud),
                        stringResource(R.string.sensory_read_aloud_sub),
                        p.readAloud,
                    ) { pref = p.copy(readAloud = it) }
                    ToggleRow(
                        stringResource(R.string.sensory_needs_talk),
                        stringResource(R.string.sensory_needs_talk_sub),
                        p.needVoice,
                    ) { pref = p.copy(needVoice = it) }
                }
            }
            if (!isFirstSetup) {
                FavouriteVideosSection(container, childId, p.videoMinutes) { pref = p.copy(videoMinutes = it) }
            }
            OutlinedTextField(
                value = p.parentNotes,
                onValueChange = { pref = p.copy(parentNotes = it.take(Validation.NOTE_MAX)) },
                label = { Text(stringResource(R.string.sensory_notes_label)) },
                placeholder = { Text(stringResource(R.string.sensory_notes_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )
            ErrorText(error)
            Button(
                enabled = !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                onClick = { save(onDone) },
            ) { Text(stringResource(if (isFirstSetup) R.string.sensory_finish else R.string.action_save)) }
        }
    }
}

@Composable
fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
