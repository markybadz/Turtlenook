package com.turtlenook.app.ui.needs

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.R
import com.turtlenook.app.data.db.FirstThenEntity
import com.turtlenook.app.data.repository.FirstThenRepository
import com.turtlenook.app.data.repository.Outcome
import com.turtlenook.app.domain.Validation
import com.turtlenook.app.domain.displayName
import com.turtlenook.app.ui.components.CalmTopBar
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.components.ErrorText
import com.turtlenook.app.ui.components.SectionCard
import com.turtlenook.app.ui.components.UriImage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Parents/Guardian set-up for the "First, then" board: two pictures with short words, photos optional. */
@Composable
fun FirstThenSetupScreen(container: AppContainer, childId: Long, childName: String, onBack: () -> Unit) {
    val repo = container.firstThenRepository
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loaded by remember(childId) { mutableStateOf(false) }
    var firstLabel by remember(childId) { mutableStateOf("") }
    var firstEmoji by remember(childId) { mutableStateOf("🪥") }
    var firstPhoto by remember(childId) { mutableStateOf<String?>(null) }
    var thenLabel by remember(childId) { mutableStateOf("") }
    var thenEmoji by remember(childId) { mutableStateOf("📖") }
    var thenPhoto by remember(childId) { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }
    val saved0 by remember(childId) { repo.observe(childId) }.collectAsState(initial = null)

    LaunchedEffect(childId) {
        repo.observe(childId).first()?.let {
            firstLabel = it.firstLabel; firstEmoji = it.firstEmoji; firstPhoto = it.firstPhoto
            thenLabel = it.thenLabel; thenEmoji = it.thenEmoji; thenPhoto = it.thenPhoto
        }
        loaded = true
    }

    fun release(uri: String) {
        runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }
    val photoFailed = stringResource(R.string.needs_photo_failed)
    val missing = stringResource(R.string.firstthen_err_missing)
    val tooLong = stringResource(R.string.firstthen_err_long, Validation.NEED_LABEL_MAX)

    Scaffold(topBar = { CalmTopBar(stringResource(R.string.firstthen_setup_title, displayName(childName)), onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.firstthen_setup_intro, displayName(childName)), style = MaterialTheme.typography.bodyMedium)
            if (loaded) {
                StepEditor(
                    heading = stringResource(R.string.firstthen_first),
                    label = firstLabel, onLabel = { firstLabel = it.take(Validation.NEED_LABEL_MAX + 5); error = null; saved = false },
                    emoji = firstEmoji, photo = firstPhoto,
                    onEmoji = { firstEmoji = it; firstPhoto = null; saved = false },
                    onPhoto = { firstPhoto = it; saved = false },
                    onRemovePhoto = { firstPhoto = null; saved = false },
                    onPhotoFailed = { error = photoFailed },
                )
                StepEditor(
                    heading = stringResource(R.string.firstthen_then),
                    label = thenLabel, onLabel = { thenLabel = it.take(Validation.NEED_LABEL_MAX + 5); error = null; saved = false },
                    emoji = thenEmoji, photo = thenPhoto,
                    onEmoji = { thenEmoji = it; thenPhoto = null; saved = false },
                    onPhoto = { thenPhoto = it; saved = false },
                    onRemovePhoto = { thenPhoto = null; saved = false },
                    onPhotoFailed = { error = photoFailed },
                )
                ErrorText(error)
                Button(
                    onClick = {
                        val problem = repo.validate(firstLabel, thenLabel)
                        if (problem != null) {
                            error = if (problem == FirstThenRepository.Problem.MISSING) missing else tooLong
                            return@Button
                        }
                        scope.launch {
                            val item = FirstThenEntity(childId, firstLabel, firstEmoji, firstPhoto, thenLabel, thenEmoji, thenPhoto)
                            when (val r = repo.save(item)) {
                                is Outcome.Ok -> {
                                    saved = true; error = null
                                    // Let go of pictures the board no longer uses.
                                    listOfNotNull(saved0?.firstPhoto, saved0?.thenPhoto).distinct().forEach { old ->
                                        if (!repo.photoStillUsed(old)) release(old)
                                    }
                                }
                                is Outcome.Error -> error = r.message
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.action_save)) }
                if (saved) Text(stringResource(R.string.firstthen_saved), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepEditor(
    heading: String,
    label: String,
    onLabel: (String) -> Unit,
    emoji: String,
    photo: String?,
    onEmoji: (String) -> Unit,
    onPhoto: (String) -> Unit,
    onRemovePhoto: () -> Unit,
    onPhotoFailed: () -> Unit,
) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val ok = runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }.isSuccess
            if (ok) onPhoto(uri.toString()) else onPhotoFailed()
        }
    }
    SectionCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(heading, style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = label,
                onValueChange = onLabel,
                label = { Text(stringResource(R.string.firstthen_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(stringResource(R.string.act_picture), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val pictureCd = stringResource(R.string.act_picture_cd)
                FirstThenRepository.EMOJI_CHOICES.forEach { c ->
                    val sel = c == emoji && photo == null
                    Surface(
                        onClick = { onEmoji(c) },
                        shape = CircleShape,
                        color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = if (sel) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = pictureCd.format(c); selected = sel },
                    ) { Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { EmojiIcon(c, 22) } }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { picker.launch(arrayOf("image/*")) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(if (photo == null) R.string.needs_use_photo else R.string.needs_change_photo))
                }
                if (photo != null) {
                    Box(Modifier.size(48.dp)) { UriImage(photo, Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))) { EmojiIcon(emoji, 28) } }
                    val removeCd = stringResource(R.string.needs_remove_photo_cd)
                    TextButton(onClick = onRemovePhoto, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = removeCd }) {
                        Text(stringResource(R.string.needs_remove_photo))
                    }
                }
            }
        }
    }
}
