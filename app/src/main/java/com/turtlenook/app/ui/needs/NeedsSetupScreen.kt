package com.turtlenook.app.ui.needs

import com.turtlenook.app.domain.displayName
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.ui.res.stringResource
import com.turtlenook.app.R
import com.turtlenook.app.domain.NeedGroup
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.db.NeedButtonEntity
import com.turtlenook.app.data.repository.NeedRepository
import com.turtlenook.app.data.repository.Outcome
import com.turtlenook.app.domain.Validation
import com.turtlenook.app.ui.components.CalmTopBar
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.components.ErrorText
import com.turtlenook.app.ui.components.SectionCard
import kotlinx.coroutines.launch

/** Parent set-up for the "I need..." buttons: edit, hide, reorder, add, and use your own photos. */
@Composable
fun NeedsSetupScreen(container: AppContainer, childId: Long, childName: String, onBack: () -> Unit) {
    val repo = container.needRepository
    val context = LocalContext.current
    LaunchedEffect(childId) { repo.ensureDefaults(childId) }
    val items by remember(childId) { repo.observe(childId) }.collectAsState(initial = emptyList())
    var editing by remember { mutableStateOf<NeedButtonEntity?>(null) }
    val scope = rememberCoroutineScope()

    fun release(uri: String) {
        runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    Scaffold(topBar = { CalmTopBar(stringResource(R.string.needs_setup_title, displayName(childName)), onBack) }) { padding ->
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
                stringResource(R.string.needs_setup_intro, displayName(childName)),
                style = MaterialTheme.typography.bodyMedium,
            )
            val editCd = stringResource(R.string.acts_edit_cd)
            val upCd = stringResource(R.string.move_up_cd)
            val downCd = stringResource(R.string.move_down_cd)
            items.forEachIndexed { i, b ->
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier
                                .weight(1f)
                                .toggleable(value = b.enabled, role = Role.Switch) { on -> scope.launch { repo.setEnabled(b, on) } },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NeedPicture(b, Modifier.size(40.dp), emojiSize = 28)
                            Column(Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp)) {
                                Text(b.label, style = MaterialTheme.typography.titleMedium)
                                Text(b.phrase, style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(checked = b.enabled, onCheckedChange = null)
                        }
                        TextButton(onClick = { editing = b }, modifier = Modifier.semantics { contentDescription = editCd.format(b.label) }) {
                            Text(stringResource(R.string.action_edit))
                        }
                        Column {
                            TextButton(enabled = i > 0, onClick = { scope.launch { repo.move(childId, b.id, -1) } },
                                modifier = Modifier.semantics { contentDescription = upCd.format(b.label) }) { Text("↑") }
                            TextButton(enabled = i < items.size - 1, onClick = { scope.launch { repo.move(childId, b.id, 1) } },
                                modifier = Modifier.semantics { contentDescription = downCd.format(b.label) }) { Text("↓") }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = { editing = NeedButtonEntity(childId = childId, label = "", phrase = "", emoji = "❓", sortOrder = 0) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.needs_add)) }
        }
    }

    editing?.let { e ->
        NeedEditDialog(
            initial = e,
            repo = repo,
            onDismiss = { editing = null },
            onSaved = { old, new ->
                editing = null
                val oldPhoto = old.photoUri
                if (oldPhoto != null && oldPhoto != new.photoUri) scope.launch { if (!repo.photoStillUsed(oldPhoto)) release(oldPhoto) }
            },
            onDelete = if (e.id != 0L) {
                {
                    editing = null
                    scope.launch {
                        val r = repo.delete(e)
                        if (r is Outcome.Ok && r.value) e.photoUri?.let { release(it) }
                    }
                }
            } else null,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NeedEditDialog(
    initial: NeedButtonEntity,
    repo: NeedRepository,
    onDismiss: () -> Unit,
    onSaved: (old: NeedButtonEntity, new: NeedButtonEntity) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val context = LocalContext.current
    var label by remember { mutableStateOf(initial.label) }
    var phrase by remember { mutableStateOf(initial.phrase) }
    var emoji by remember { mutableStateOf(initial.emoji) }
    var photo by remember { mutableStateOf(initial.photoUri) }
    var group by remember { mutableStateOf(NeedGroup.fromKey(initial.group)) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }.isSuccess
            if (ok) photo = uri.toString() else error = context.getString(R.string.needs_photo_failed)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial.id == 0L) R.string.needs_new_title else R.string.needs_edit_title)) },
        text = {
            Column(
                Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(Validation.NEED_LABEL_MAX + 5); error = null },
                    label = { Text(stringResource(R.string.needs_label_label)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = phrase,
                    onValueChange = { phrase = it.take(Validation.NEED_PHRASE_MAX + 5); error = null },
                    label = { Text(stringResource(R.string.needs_phrase_label)) },
                    placeholder = { Text(stringResource(R.string.needs_phrase_placeholder)) },
                )
                Text(stringResource(R.string.needs_setup_group), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    NeedGroup.entries.forEach { g ->
                        val sel = g == group
                        FilterChip(
                            selected = sel,
                            onClick = { group = g },
                            label = { Text(stringResource(g.titleRes())) },
                            leadingIcon = {
                                if (sel) Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                else EmojiIcon(g.emoji, 16)
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                Text(stringResource(R.string.act_picture), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val pictureCd = stringResource(R.string.act_picture_cd)
                    NeedRepository.EMOJI_CHOICES.forEach { c ->
                        val sel = c == emoji && photo == null
                        Surface(
                            onClick = { emoji = c; photo = null },
                            shape = CircleShape,
                            color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (sel) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .size(48.dp)
                                .semantics { contentDescription = pictureCd.format(c); selected = sel },
                        ) { Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { EmojiIcon(c, 22) } }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { picker.launch(arrayOf("image/*")) }) {
                        Text(stringResource(if (photo == null) R.string.needs_use_photo else R.string.needs_change_photo))
                    }
                    if (photo != null) {
                        NeedPicture(initial.copy(photoUri = photo, emoji = emoji), Modifier.size(48.dp), emojiSize = 28)
                        val removeCd = stringResource(R.string.needs_remove_photo_cd)
                        TextButton(onClick = { photo = null }, modifier = Modifier.semantics { contentDescription = removeCd }) {
                            Text(stringResource(R.string.needs_remove_photo))
                        }
                    }
                }
                ErrorText(error)
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text(stringResource(R.string.needs_delete), color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val updated = initial.copy(label = label, phrase = phrase, emoji = emoji, photoUri = photo, group = group.name)
                scope.launch {
                    when (val r = repo.save(updated)) {
                        is Outcome.Ok -> onSaved(initial, updated)
                        is Outcome.Error -> error = r.message
                    }
                }
            }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
