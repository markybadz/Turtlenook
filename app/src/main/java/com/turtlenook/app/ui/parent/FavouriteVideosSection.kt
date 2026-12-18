package com.turtlenook.app.ui.parent

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.turtlenook.app.R
import androidx.compose.ui.res.stringResource
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.repository.Outcome
import com.turtlenook.app.domain.Validation
import com.turtlenook.app.ui.components.ChoiceRow
import com.turtlenook.app.ui.components.ErrorText
import com.turtlenook.app.ui.components.SectionCard
import kotlinx.coroutines.launch

/**
 * Lets a parent pick videos that are already saved on this phone for the "Watch a video" activity.
 * The app has no internet permission, so nothing is streamed. Uses the system file picker and keeps
 * a persisted read permission, so no storage permission is needed.
 */
@Composable
fun FavouriteVideosSection(
    container: AppContainer,
    childId: Long,
    minutes: Int,
    onMinutesChange: (Int) -> Unit,
) {
    val context = LocalContext.current
    val repo = container.childRepository
    val videos by remember(childId) { repo.observeVideos(childId) }.collectAsStateWithLifecycle(emptyList())
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        error = null
        val kept = runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }.isSuccess
        if (!kept) {
            error = context.getString(R.string.videos_add_failed)
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            when (val r = repo.addVideo(childId, uri.toString(), displayName(context, uri))) {
                is Outcome.Ok -> Unit
                is Outcome.Error -> {
                    error = r.message
                    releaseQuietly(context, uri)
                }
            }
        }
    }

    SectionCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.videos_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.videos_intro),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (videos.isEmpty()) {
                Text(stringResource(R.string.videos_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val removeCd = stringResource(R.string.videos_remove_cd)
            videos.forEach { v ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.videos_item, v.title), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton(onClick = {
                        scope.launch {
                            when (val r = repo.removeVideo(childId, v)) {
                                is Outcome.Ok -> if (r.value) releaseQuietly(context, Uri.parse(v.uri))
                                is Outcome.Error -> error = r.message
                            }
                        }
                    }, modifier = Modifier.semantics { contentDescription = removeCd.format(v.title) }) {
                        Text(stringResource(R.string.videos_remove))
                    }
                }
            }
            if (videos.size < Validation.VIDEOS_MAX) {
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("video/*")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.videos_add)) }
            }
            ErrorText(error)
            Text(stringResource(R.string.videos_time_limit), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
            Text(
                stringResource(R.string.videos_time_limit_sub),
                style = MaterialTheme.typography.bodyMedium,
            )
            ChoiceRow(Validation.VIDEO_MINUTE_CHOICES, minutes.takeIf { it in Validation.VIDEO_MINUTE_CHOICES } ?: 0, { minuteLabel(context, it) }) {
                onMinutesChange(it)
            }
        }
    }
}

fun minuteLabel(context: Context, minutes: Int): String =
    if (minutes == 0) context.getString(R.string.videos_no_limit) else context.getString(R.string.videos_minutes, minutes)

private fun displayName(context: Context, uri: Uri): String =
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()?.substringBeforeLast('.')?.ifBlank { null } ?: context.getString(R.string.videos_default_title)

private fun releaseQuietly(context: Context, uri: Uri) {
    runCatching { context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
}
