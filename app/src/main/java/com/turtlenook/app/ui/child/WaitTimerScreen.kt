package com.turtlenook.app.ui.child

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.turtlenook.app.R
import com.turtlenook.app.domain.CalmPalette
import com.turtlenook.app.ui.calm.ImmersiveCalmWindow
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.components.ListBreathingRoom
import com.turtlenook.app.ui.navigation.AppState
import com.turtlenook.app.ui.theme.ChildTheme
import kotlinx.coroutines.delay

/** Minutes a child can pick. */
private val WaitChoices = listOf(1, 2, 5, 10, 15)

/** "MM:SS" for a number of milliseconds left, rounding up so it never shows 00:00 while running. */
internal fun formatMmSs(leftMs: Long): String {
    val totalSec = (leftMs + 999) / 1000
    return "%02d:%02d".format(totalSec / 60, totalSec % 60)
}

/**
 * A visual wait timer: a soft coloured disc that slowly gets smaller with an MM:SS countdown in
 * the middle, so "wait" becomes something the child can see. It can be paused, resumed or set to
 * a new length. No ticking, no alarm, no flashing; when time is up the screen simply says so.
 */
@Composable
fun WaitTimerScreen(state: AppState.Ready, onExit: () -> Unit) {
    ImmersiveCalmWindow()
    val sensory = state.sensory
    var totalMs by rememberSaveable { mutableLongStateOf(0L) }
    var endsAt by rememberSaveable { mutableLongStateOf(0L) }
    /** Time left when paused; -1 while running. */
    var pausedLeftMs by rememberSaveable { mutableLongStateOf(-1L) }
    var now by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var runs by rememberSaveable { mutableIntStateOf(0) }

    fun start(minutes: Int) {
        now = System.currentTimeMillis()
        totalMs = minutes * 60_000L
        endsAt = now + totalMs
        pausedLeftMs = -1L
        runs++
    }

    LaunchedEffect(runs) {
        while (totalMs > 0 && pausedLeftMs < 0 && System.currentTimeMillis() < endsAt) {
            delay(250)
            now = System.currentTimeMillis()
        }
        now = System.currentTimeMillis()
    }

    ChildTheme(if (sensory.quietModeDefault) CalmPalette.LOW_LIGHT else CalmPalette.fromKey(sensory.palette)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.wait_title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    FilledTonalButton(onClick = onExit, modifier = Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.action_close)) }
                }
                if (totalMs == 0L) {
                    DurationPicker(Modifier.weight(1f), onPick = ::start)
                    return@Column
                }
                val paused = pausedLeftMs >= 0
                val leftMs = if (paused) pausedLeftMs else (endsAt - now).coerceAtLeast(0)
                if (leftMs == 0L) {
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                    ) {
                        EmojiIcon("🐢", size = 110)
                        Text(stringResource(R.string.wait_over), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    }
                    Button(
                        onClick = { totalMs = 0L },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp),
                    ) { Text(stringResource(R.string.action_ok)) }
                    return@Column
                }
                val fraction = (leftMs.toFloat() / totalMs).coerceIn(0f, 1f)
                val fill = MaterialTheme.colorScheme.primary
                val track = MaterialTheme.colorScheme.surfaceVariant
                val mmss = formatMmSs(leftMs)
                val timerCd = stringResource(
                    if (paused) R.string.wait_timer_cd_paused else R.string.wait_timer_cd,
                    mmss,
                )
                Box(
                    Modifier
                        .weight(1f)
                        .aspectRatio(1f, matchHeightConstraintsFirst = true)
                        .padding(8.dp)
                        .semantics { contentDescription = timerCd },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val d = size.minDimension
                        val topLeft = Offset((size.width - d) / 2, (size.height - d) / 2)
                        drawCircle(track, radius = d / 2, center = center)
                        // The coloured part shrinks clockwise as time passes, like sand running out.
                        drawArc(fill, startAngle = -90f, sweepAngle = 360f * fraction, useCenter = true, topLeft = topLeft, size = Size(d, d))
                        drawCircle(fill.copy(alpha = 0.35f), radius = d / 2, center = center, style = Stroke(width = 6f))
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        Text(
                            mmss,
                            style = MaterialTheme.typography.displaySmall,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    }
                }
                // Words, not just the shrinking colour, say what is happening.
                Text(
                    when {
                        paused -> stringResource(R.string.wait_paused)
                        leftMs <= 60_000 -> stringResource(R.string.wait_almost)
                        else -> {
                            val mins = ((leftMs + 59_999) / 60_000).toInt()
                            pluralStringResource(R.plurals.wait_about_minutes, mins, mins)
                        }
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = {
                            val t = System.currentTimeMillis()
                            if (paused) {
                                endsAt = t + pausedLeftMs
                                pausedLeftMs = -1L
                            } else {
                                pausedLeftMs = (endsAt - t).coerceAtLeast(1L)
                            }
                            now = t
                            runs++
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp),
                    ) { Text(stringResource(if (paused) R.string.wait_resume else R.string.wait_pause)) }
                    OutlinedButton(
                        onClick = { totalMs = 0L; pausedLeftMs = -1L },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp),
                    ) { Text(stringResource(R.string.wait_change)) }
                }
            }
        }
    }
}

/** Uniform, flat pill buttons for the wait length. Scrolls on small or landscape screens. */
@Composable
private fun DurationPicker(modifier: Modifier, onPick: (Int) -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = ListBreathingRoom),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.wait_question), style = MaterialTheme.typography.titleLarge)
        WaitChoices.forEach { m ->
            Button(
                onClick = { onPick(m) },
                shape = RoundedCornerShape(50),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .heightIn(min = 60.dp),
            ) { Text(pluralStringResource(R.plurals.wait_minutes, m, m), style = MaterialTheme.typography.titleMedium) }
        }
    }
}
