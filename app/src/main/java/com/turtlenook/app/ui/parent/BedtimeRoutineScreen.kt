package com.turtlenook.app.ui.parent

import androidx.compose.material3.AlertDialog
import androidx.compose.ui.res.stringResource
import com.turtlenook.app.R
import com.turtlenook.app.data.db.RoutineStepEntity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.repository.Outcome
import com.turtlenook.app.data.repository.RoutineRepository
import com.turtlenook.app.domain.Validation
import com.turtlenook.app.ui.components.CalmTopBar
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.components.ErrorText
import com.turtlenook.app.ui.components.SectionCard
import kotlinx.coroutines.launch

/** Parent set-up for the picture bedtime routine, plus short sleep tips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BedtimeRoutineScreen(container: AppContainer, childId: Long, childName: String, onBack: () -> Unit) {
    val repo = container.routineRepository
    LaunchedEffect(childId) { repo.ensureDefaults(childId) }
    val steps by remember(childId) { repo.observe(childId) }.collectAsState(initial = emptyList())
    var newTitle by rememberSaveable { mutableStateOf("") }
    var newEmoji by rememberSaveable { mutableStateOf(RoutineRepository.EMOJI_CHOICES.first()) }
    var error by remember { mutableStateOf<String?>(null) }
    var renaming by remember { mutableStateOf<RoutineStepEntity?>(null) }
    var renameError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Scaffold(topBar = { CalmTopBar("$childName's bedtime routine", onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "$childName opens this from the Bedtime button and goes through the switched-on steps, one at a time, " +
                    "in a dim screen. Keep it short and in the same order every night.",
                style = MaterialTheme.typography.bodyMedium,
            )
            steps.forEachIndexed { i, s ->
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier
                                .weight(1f)
                                .toggleable(value = s.enabled, role = Role.Switch) { on ->
                                    scope.launch { repo.setEnabled(s, on) }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            EmojiIcon(s.emoji, size = 28)
                            Text(s.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp))
                            Switch(checked = s.enabled, onCheckedChange = null)
                        }
                        val renameCd = stringResource(R.string.routine_rename_cd, s.title)
                        TextButton(onClick = { renaming = s },
                            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = renameCd }) {
                            Text(stringResource(R.string.routine_rename))
                        }
                        TextButton(enabled = i > 0, onClick = { scope.launch { repo.move(childId, s.id, -1) } },
                            modifier = Modifier.semantics { contentDescription = "Move ${s.title} up" }) { Text("↑") }
                        TextButton(enabled = i < steps.size - 1, onClick = { scope.launch { repo.move(childId, s.id, 1) } },
                            modifier = Modifier.semantics { contentDescription = "Move ${s.title} down" }) { Text("↓") }
                        TextButton(onClick = { scope.launch { repo.delete(childId, s.id) } },
                            modifier = Modifier.semantics { contentDescription = "Delete ${s.title}" }) { Text("✕") }
                    }
                }
            }

            Text("Add a step", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            OutlinedTextField(
                value = newTitle,
                onValueChange = { newTitle = it.take(Validation.ACTIVITY_TITLE_MAX + 5); error = null },
                label = { Text("Step name") },
                placeholder = { Text("e.g. Glass of water, Say goodnight to Bunny") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RoutineRepository.EMOJI_CHOICES.forEach { e ->
                    val sel = e == newEmoji
                    Surface(
                        onClick = { newEmoji = e },
                        shape = CircleShape,
                        color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (sel) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "Picture $e"; selected = sel },
                    ) { Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { EmojiIcon(e, size = 24) } }
                }
            }
            ErrorText(error)
            OutlinedButton(
                onClick = {
                    scope.launch {
                        when (val r = repo.add(childId, newTitle, newEmoji)) {
                            is Outcome.Ok -> newTitle = ""
                            is Outcome.Error -> error = r.message
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) { Text("Add step") }

            SectionCard(Modifier.padding(top = 8.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Sleep tips", style = MaterialTheme.typography.titleMedium)
                    SLEEP_TIPS.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }

    renaming?.let { step ->
        RenameStepDialog(
            step = step,
            error = renameError,
            onDismiss = { renaming = null; renameError = null },
            onSave = { title ->
                scope.launch {
                    when (val r = repo.rename(step, title)) {
                        is Outcome.Ok -> { renaming = null; renameError = null }
                        is Outcome.Error -> renameError = r.message
                    }
                }
            },
        )
    }
}

/** Lets a grown-up change a step's words to what the family really says. The picture stays. */
@Composable
private fun RenameStepDialog(step: RoutineStepEntity, error: String?, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var title by rememberSaveable(step.id) { mutableStateOf(step.title) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.routine_rename_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(Validation.ACTIVITY_TITLE_MAX + 5) },
                    label = { Text(stringResource(R.string.routine_rename_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title) }, enabled = title.isNotBlank(), modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** General sleep-routine guidance in our own words. Not medical advice. */
private val SLEEP_TIPS = listOf(
    "Start the routine 15 to 30 minutes before bed and keep it under an hour.",
    "Same steps, same order, every night, with every grown-up who does bedtime.",
    "Do the steps in the bedroom where you can, apart from bath and teeth. If a bath winds your child up, move it earlier.",
    "A cool, quiet, dark room helps. A dim night light is fine. Steady white noise suits some children.",
    "Check pyjama and bedding textures, and whether your child prefers light or heavy covers.",
    "Avoid screens, exciting shows, loud music and rough play in the last hour.",
    "Keep bedtime and wake time about the same every day, with weekends no more than an hour later.",
    "Change one thing at a time and give it about two weeks.",
    "If your child snores, gasps in sleep, or sleep doesn't improve, talk to your child's doctor.",
)
