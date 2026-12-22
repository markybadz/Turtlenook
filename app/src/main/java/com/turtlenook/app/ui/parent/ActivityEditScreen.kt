package com.turtlenook.app.ui.parent

import com.turtlenook.app.ui.components.labelRes
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.draw.clip
import com.turtlenook.app.ui.components.UriImage
import com.turtlenook.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.db.CalmingActivityEntity
import com.turtlenook.app.data.repository.Outcome
import com.turtlenook.app.domain.ActivityCategory
import com.turtlenook.app.domain.Validation
import com.turtlenook.app.ui.components.ActivityEmojis
import com.turtlenook.app.ui.components.CalmTopBar
import com.turtlenook.app.ui.components.ChoiceRow
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.components.ErrorText
import kotlinx.coroutines.launch

/** Add or edit a parent's own calming activity, e.g. "Look at the fish tank" or "Sing our song". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityEditScreen(
    container: AppContainer,
    parentId: Long,
    childId: Long,
    activityId: Long?,
    onDone: () -> Unit,
    onBack: () -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var text by rememberSaveable { mutableStateOf("") }
    var emoji by rememberSaveable { mutableStateOf(ActivityEmojis.first()) }
    var category by rememberSaveable { mutableStateOf(ActivityCategory.COMFORT) }
    var existing by remember { mutableStateOf<CalmingActivityEntity?>(null) }
    var titleError by rememberSaveable { mutableStateOf<String?>(null) }
    var textError by rememberSaveable { mutableStateOf<String?>(null) }
    var formError by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by rememberSaveable { mutableStateOf(false) }
    // Set when an existing activity could not be loaded: Save must not quietly create a copy.
    var loadFailed by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val res = LocalContext.current.resources
    val repo = container.activityRepository
    var photo by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val photoFailedMsg = stringResource(R.string.needs_photo_failed)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }.isSuccess
            if (ok) photo = uri.toString() else formError = photoFailedMsg
        }
    }
    fun releaseIfUnused(uri: String?) {
        if (uri == null) return
        // appScope, so it still finishes after this screen closes.
        container.appScope.launch {
            if (!repo.photoStillUsed(uri)) {
                runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            }
        }
    }

    LaunchedEffect(activityId) {
        if (activityId != null) {
            val a = repo.getActivity(activityId)
            if (a == null || a.ownerParentId != parentId) {
                formError = res.getString(R.string.act_edit_cant)
                loadFailed = true
            } else {
                existing = a
                title = a.title
                text = a.childText
                emoji = a.emoji
                photo = a.photoUri
                category = ActivityCategory.fromKey(a.category)
            }
        }
    }

    Scaffold(topBar = { CalmTopBar(stringResource(if (activityId == null) R.string.act_add_title else R.string.act_edit_title), onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.act_edit_intro),
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(Validation.ACTIVITY_TITLE_MAX + 5); titleError = null },
                label = { Text(stringResource(R.string.act_name_label)) },
                singleLine = true,
                isError = titleError != null,
                modifier = Modifier.fillMaxWidth(),
            )
            ErrorText(titleError)
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(Validation.ACTIVITY_DESC_MAX + 5); textError = null },
                label = { Text(stringResource(R.string.act_text_label)) },
                placeholder = { Text(stringResource(R.string.act_text_placeholder)) },
                isError = textError != null,
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            ErrorText(textError)
            Text(stringResource(R.string.act_picture), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val pictureCd = stringResource(R.string.act_picture_cd)
                ActivityEmojis.forEach { e ->
                    val sel = e == emoji && photo == null
                    Surface(
                        onClick = { emoji = e; photo = null },
                        shape = RoundedCornerShape(14.dp),
                        color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (sel) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .size(56.dp)
                            .semantics { contentDescription = pictureCd.format(e); selected = sel },
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            EmojiIcon(e, size = 28)
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { picker.launch(arrayOf("image/*")) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(if (photo == null) R.string.needs_use_photo else R.string.needs_change_photo))
                }
                val shown = photo
                if (shown != null) {
                    UriImage(shown, Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))) { EmojiIcon(emoji, size = 28) }
                    val removeCd = stringResource(R.string.needs_remove_photo_cd)
                    TextButton(onClick = { photo = null }, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = removeCd }) {
                        Text(stringResource(R.string.needs_remove_photo))
                    }
                }
            }
            Text(stringResource(R.string.act_type), style = MaterialTheme.typography.titleMedium)
            ChoiceRow(ActivityCategory.entries, category, { res.getString(it.labelRes()) }) { category = it }
            ErrorText(formError)
            Button(
                enabled = !saving && !loadFailed,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                onClick = {
                    titleError = Validation.activityTitleError(title)
                    textError = Validation.activityDescriptionError(text)
                    if (titleError != null || textError != null) return@Button
                    saving = true
                    scope.launch {
                        val e = existing
                        val r = if (e == null) {
                            repo.createCustom(parentId, childId, title, text.ifBlank { title }, emoji, category.name, photo)
                        } else {
                            repo.updateCustom(
                                parentId,
                                e.copy(title = title, childText = text.ifBlank { title }, emoji = emoji, category = category.name, photoUri = photo),
                            )
                        }
                        when (r) {
                            is Outcome.Ok -> {
                                if (e?.photoUri != photo) releaseIfUnused(e?.photoUri)
                                onDone()
                            }
                            is Outcome.Error -> formError = r.message
                        }
                        saving = false
                    }
                },
            ) { Text(stringResource(R.string.action_save)) }
            val e = existing
            if (e != null) {
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { confirmDelete = true },
                ) { Text(stringResource(R.string.act_delete), color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    val toDelete = existing
    if (confirmDelete && toDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.act_delete_confirm_title, toDelete.title)) },
            text = { Text(stringResource(R.string.act_delete_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch {
                        when (val r = repo.deleteCustom(parentId, toDelete)) {
                            is Outcome.Ok -> { releaseIfUnused(toDelete.photoUri); onDone() }
                            is Outcome.Error -> formError = r.message
                        }
                    }
                }) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}
