package com.turtlenook.app.ui.calm

import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.turtlenook.app.R
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.turtlenook.app.data.db.CalmVideoEntity
import com.turtlenook.app.ui.components.EmojiIcon
import kotlinx.coroutines.delay

/** The list of the child's favourite videos, shown inside the activity screen. */
@Composable
internal fun VideoChooser(
    videos: List<CalmVideoEntity>,
    limitMs: Long,
    usedMs: Long,
    notice: String?,
    onPlay: (CalmVideoEntity) -> Unit,
) {
    val timeUp = limitMs > 0 && usedMs >= limitMs
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when {
            videos.isEmpty() -> {
                EmojiIcon("📺", size = 110)
                Text(
                    "There are no videos here yet. A parent or guardian can add some.",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
            }
            timeUp -> {
                EmojiIcon("🌙", size = 110)
                Text(stringResource(R.string.video_time_finished), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Text(stringResource(R.string.video_pick_else), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            }
            else -> {
                EmojiIcon("📺", size = 90)
                if (notice != null) {
                    Text(notice, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                }
                if (limitMs > 0) {
                    val minsLeft = ((limitMs - usedMs + 59_999) / 60_000).coerceAtLeast(1)
                    Text(
                        if (minsLeft == 1L) "About 1 minute of video time" else "About $minsLeft minutes of video time",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                videos.forEach { v ->
                    Button(
                        onClick = { onPlay(v) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp),
                    ) { Text(stringResource(R.string.video_play_title, v.title), maxLines = 2, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

/**
 * Full-screen video with one big, always-visible way out. When a time limit is set, a thin soft bar
 * shrinks slowly; nothing flashes or beeps, and the video simply stops when time is up.
 */
@Composable
internal fun VideoPlayerOverlay(
    video: CalmVideoEntity,
    limitMs: Long,
    usedMs: Long,
    onTick: (Long) -> Unit,
    onClose: () -> Unit,
    onError: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val view = remember(video.id) {
        VideoView(context).apply {
            keepScreenOn = true
            setOnPreparedListener { start() }
            setOnCompletionListener { onClose() }
            setOnErrorListener { _, _, _ -> onError(); true }
            setVideoURI(Uri.parse(video.uri))
        }
    }
    DisposableEffect(view) { onDispose { view.stopPlayback() } }
    if (limitMs > 0) {
        LaunchedEffect(video.id) {
            while (true) {
                delay(1_000)
                if (view.isPlaying) onTick(1_000)
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val playingCd = stringResource(R.string.video_playing_cd, video.title)
        val timeLeftCd = stringResource(R.string.video_time_left_cd)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AndroidView(
                factory = { view },
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = playingCd },
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (limitMs > 0) {
                val left = (1f - usedMs.toFloat() / limitMs).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { left },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .semantics { contentDescription = timeLeftCd },
                    color = Color(0xFFB9D7E3),
                    trackColor = Color.White.copy(alpha = 0.15f),
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
                if (limitMs - usedMs <= 60_000) {
                    Text(stringResource(R.string.video_almost_finish), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyLarge)
                }
            }
            FilledTonalButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = 64.dp),
                shape = RoundedCornerShape(32.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color.White.copy(alpha = 0.85f),
                    contentColor = Color.Black,
                ),
            ) { Text(stringResource(R.string.video_close), style = MaterialTheme.typography.titleMedium) }
        }
    }
}
