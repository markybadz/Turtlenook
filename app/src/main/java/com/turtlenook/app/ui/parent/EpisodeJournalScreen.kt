package com.turtlenook.app.ui.parent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.R
import com.turtlenook.app.data.db.EpisodeEntity
import com.turtlenook.app.domain.EpisodeCodec
import com.turtlenook.app.domain.EpisodeHelp
import com.turtlenook.app.domain.EpisodeSummary
import com.turtlenook.app.domain.EpisodeTrigger
import com.turtlenook.app.domain.displayName
import com.turtlenook.app.ui.components.CalmTopBar
import com.turtlenook.app.ui.components.SectionCard
import com.turtlenook.app.ui.components.labelRes
import com.turtlenook.app.ui.components.navBarsBottomPadding
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/**
 * Journal of hard moments for parents and guardians: what may have set it off, what helped, how long
 * it took. It only ever shows what was written, never a score, streak or judgement about the child.
 */
@Composable
fun EpisodeJournalScreen(container: AppContainer, childId: Long, childName: String, onBack: () -> Unit) {
    val repo = container.episodeRepository
    val entries by remember(childId) { repo.observe(childId) }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val deletedMsg = stringResource(R.string.history_deleted)
    val undoLabel = stringResource(R.string.history_undo)
    var adding by remember { mutableStateOf(false) }
    val triggerLabels = EpisodeTrigger.entries.associateWith { stringResource(it.labelRes()) }
    val helpLabels = EpisodeHelp.entries.associateWith { stringResource(it.labelRes()) }
    val parsed = remember(entries) {
        entries.map { EpisodeCodec.decode<EpisodeTrigger>(it.triggers) to EpisodeCodec.decode<EpisodeHelp>(it.helped) }
    }

    Scaffold(
        topBar = { CalmTopBar(stringResource(R.string.ep_title, displayName(childName)), onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            Modifier.padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarsBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text(stringResource(R.string.ep_intro, displayName(childName)), style = MaterialTheme.typography.bodyMedium) }
            item {
                Button(
                    onClick = { adding = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.ep_add)) }
            }
            if (entries.size >= 2) {
                item {
                    SectionCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.ep_patterns), style = MaterialTheme.typography.titleMedium)
                            val triggers = EpisodeSummary.top(parsed.map { it.first })
                            val helps = EpisodeSummary.top(parsed.map { it.second })
                            if (triggers.isNotEmpty()) {
                                Text(
                                    stringResource(R.string.ep_top_triggers, triggers.joinToString(", ") { (t, n) -> "${triggerLabels.getValue(t)} ($n)" }),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            if (helps.isNotEmpty()) {
                                Text(
                                    stringResource(R.string.ep_top_helps, helps.joinToString(", ") { (h, n) -> "${helpLabels.getValue(h)} ($n)" }),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
            if (entries.isEmpty()) item { SectionCard { Text(stringResource(R.string.ep_empty)) } }
            items(entries, key = { it.id }) { e ->
                SectionCard {
                    EntryCard(e, triggerLabels, helpLabels) {
                        scope.launch {
                            repo.delete(childId, e.id)
                            val r = snackbar.showSnackbar(deletedMsg, actionLabel = undoLabel, withDismissAction = true)
                            if (r == SnackbarResult.ActionPerformed) repo.restore(e)
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        EpisodeDialog(childId, onDismiss = { adding = false }) { entry ->
            scope.launch { repo.save(entry) }
            adding = false
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EntryCard(e: EpisodeEntity, triggerLabels: Map<EpisodeTrigger, String>, helpLabels: Map<EpisodeHelp, String>, onDelete: () -> Unit) {
    val whenText = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(e.createdAt))
    val triggers = EpisodeCodec.decode<EpisodeTrigger>(e.triggers)
    val helps = EpisodeCodec.decode<EpisodeHelp>(e.helped)
    Row(Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(whenText, style = MaterialTheme.typography.titleSmall)
            if (triggers.isNotEmpty()) {
                Text(stringResource(R.string.ep_top_triggers, triggers.joinToString(", ") { triggerLabels.getValue(it) }), style = MaterialTheme.typography.bodyMedium)
            }
            if (helps.isNotEmpty()) {
                Text(stringResource(R.string.ep_top_helps, helps.joinToString(", ") { helpLabels.getValue(it) }), style = MaterialTheme.typography.bodyMedium)
            }
            if (e.calmMinutes > 0) Text(stringResource(R.string.ep_minutes_line, e.calmMinutes), style = MaterialTheme.typography.bodyMedium)
            if (e.note.isNotBlank()) Text(e.note, style = MaterialTheme.typography.bodyMedium)
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.ep_delete_cd))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EpisodeDialog(childId: Long, onDismiss: () -> Unit, onSave: (EpisodeEntity) -> Unit) {
    var triggers by remember { mutableStateOf(setOf<EpisodeTrigger>()) }
    var helps by remember { mutableStateOf(setOf<EpisodeHelp>()) }
    var minutes by remember { mutableStateOf(0) }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ep_add)) },
        text = {
            Column(Modifier.imePadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.ep_q_triggers), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EpisodeTrigger.entries.forEach { t ->
                        PickChip(stringResource(t.labelRes()), t in triggers) { triggers = if (t in triggers) triggers - t else triggers + t }
                    }
                }
                Text(stringResource(R.string.ep_q_helps), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EpisodeHelp.entries.forEach { h ->
                        PickChip(stringResource(h.labelRes()), h in helps) { helps = if (h in helps) helps - h else helps + h }
                    }
                }
                Text(stringResource(R.string.ep_q_minutes), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EpisodeSummary.MINUTE_CHOICES.forEach { m ->
                        val label = if (m == EpisodeSummary.MINUTE_CHOICES.last()) stringResource(R.string.ep_minutes_more, m) else stringResource(R.string.ep_minutes_chip, m)
                        PickChip(label, minutes == m) { minutes = if (minutes == m) 0 else m }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(EpisodeSummary.NOTE_MAX) },
                    label = { Text(stringResource(R.string.ep_note)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    EpisodeEntity(
                        childId = childId,
                        createdAt = System.currentTimeMillis(),
                        triggers = EpisodeCodec.encode(triggers.sortedBy { it.ordinal }),
                        helped = EpisodeCodec.encode(helps.sortedBy { it.ordinal }),
                        calmMinutes = minutes,
                        note = note,
                    )
                )
            }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** A choice chip that shows a tick as well as colour when picked. */
@Composable
private fun PickChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = if (selected) ({ Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }) else null,
        modifier = Modifier.heightIn(min = 48.dp),
    )
}
