package com.turtlenook.app.ui.parent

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
            title = { Text("Keep your changes?") },
            text = { Text("You changed $childName's sensory settings but have not saved them yet.") },
            confirmButton = { TextButton(onClick = { askLeave = false; save(onDone) }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { askLeave = false; onBack() }) { Text("Don't save") } },
        )
    }

    Scaffold(topBar = { CalmTopBar("$childName's sensory settings", topBack) }) { padding ->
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
                    "Every child is different. Tell us a little about $childName so Calm Mode fits them. " +
                        "You can change this any time.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            SectionCard {
                Column {
                    Text("Sounds", style = MaterialTheme.typography.titleMedium)
                    ChoiceRow(SensitivityLevel.entries, SensitivityLevel.fromKey(p.soundSensitivity), { it.label }) {
                        pref = p.copy(
                            soundSensitivity = it.name,
                            // Very sound-sensitive children: switch app sounds off automatically.
                            soundsEnabled = if (it == SensitivityLevel.HIGH) false else p.soundsEnabled,
                        )
                    }
                    ToggleRow(
                        "Allow soft sounds in Calm Mode",
                        "Off by default. Nothing plays unless you turn this on.",
                        p.soundsEnabled,
                    ) { pref = p.copy(soundsEnabled = it) }
                }
            }
            SectionCard {
                Column {
                    Text("Light & colour", style = MaterialTheme.typography.titleMedium)
                    ChoiceRow(SensitivityLevel.entries, SensitivityLevel.fromKey(p.lightSensitivity), { it.label }) {
                        pref = p.copy(
                            lightSensitivity = it.name,
                            palette = if (it == SensitivityLevel.HIGH) CalmPalette.LOW_LIGHT.name else p.palette,
                        )
                    }
                    Text("Colours", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                    ChoiceRow(CalmPalette.entries, CalmPalette.fromKey(p.palette), { it.label }) {
                        pref = p.copy(palette = it.name)
                    }
                }
            }
            SectionCard {
                Column {
                    Text("Touch", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Used to remind you which pressure activities may or may not suit your child.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    ChoiceRow(SensitivityLevel.entries, SensitivityLevel.fromKey(p.touchSensitivity), { it.label }) {
                        pref = p.copy(touchSensitivity = it.name)
                    }
                }
            }
            SectionCard {
                Column {
                    Text("Movement & screen", style = MaterialTheme.typography.titleMedium)
                    ToggleRow("Reduce motion", "Show still pictures instead of moving animations.", p.reduceMotion) {
                        pref = p.copy(reduceMotion = it)
                    }
                    ToggleRow("Extra-quiet Calm Mode", "Opens Calm Mode dim, with fewer choices and no extra words.", p.quietModeDefault) {
                        pref = p.copy(quietModeDefault = it)
                    }
                    ToggleRow("Ask 'How do you feel?' in Calm Mode", "Some children prefer not to be asked while upset.", p.showFeelingsInCalm) {
                        pref = p.copy(showFeelingsInCalm = it)
                    }
                }
            }
            SectionCard {
                Column {
                    Text("Breathing", style = MaterialTheme.typography.titleMedium)
                    ToggleRow(
                        "Offer breathing activities",
                        "Breathing is always optional. Turn off if it makes your child more upset.",
                        p.breathingEnabled,
                    ) { pref = p.copy(breathingEnabled = it) }
                    if (p.breathingEnabled) {
                        Text("Pace", style = MaterialTheme.typography.titleSmall)
                        ChoiceRow(BreathingPace.entries, BreathingPace.fromKey(p.breathingPace), { it.label }) {
                            pref = p.copy(breathingPace = it.name)
                        }
                    }
                }
            }
            SectionCard {
                Column {
                    Text("Voice", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Uses this phone's own text-to-speech voice. Nothing is recorded or sent anywhere.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    ToggleRow(
                        "Read to me",
                        "Shows a button on activity and bedtime cards that reads the words aloud.",
                        p.readAloud,
                    ) { pref = p.copy(readAloud = it) }
                    ToggleRow(
                        "\"I need\" buttons talk",
                        "Each button says its phrase aloud. Turn off for pictures and words only.",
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
                label = { Text("Notes for yourself (optional)") },
                placeholder = { Text("e.g. loud hand dryers are hard; likes tight hugs") },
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
            ) { Text(if (isFirstSetup) "Finish setup" else "Save") }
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
