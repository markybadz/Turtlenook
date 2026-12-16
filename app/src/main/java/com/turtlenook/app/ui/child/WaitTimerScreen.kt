package com.turtlenook.app.ui.child

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.turtlenook.app.domain.CalmPalette
import com.turtlenook.app.ui.calm.ImmersiveCalmWindow
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.navigation.AppState
import com.turtlenook.app.ui.theme.ChildTheme
import kotlinx.coroutines.delay

/**
 * A visual wait timer: a soft coloured disc that slowly gets smaller, so "wait" becomes something the
 * child can see. No ticking, no alarm, no flashing; when time is up the screen simply says so.
 */
@Composable
fun WaitTimerScreen(state: AppState.Ready, onExit: () -> Unit) {
    ImmersiveCalmWindow()
    val sensory = state.sensory
    var totalMs by rememberSaveable { mutableLongStateOf(0L) }
    var endsAt by rememberSaveable { mutableLongStateOf(0L) }
    var now by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var runs by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(runs) {
        while (totalMs > 0 && System.currentTimeMillis() < endsAt) {
            delay(500)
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
                    Text("Wait time", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    FilledTonalButton(onClick = onExit, modifier = Modifier.heightIn(min = 56.dp)) { Text("Close") }
                }
                if (totalMs == 0L) {
                    Text("How long is the wait?", style = MaterialTheme.typography.titleLarge)
                    listOf(1, 2, 5, 10, 15).forEach { m ->
                        Button(
                            onClick = {
                                totalMs = m * 60_000L
                                endsAt = System.currentTimeMillis() + totalMs
                                now = System.currentTimeMillis()
                                runs++
                            },
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .heightIn(min = 60.dp),
                        ) { Text(if (m == 1) "1 minute" else "$m minutes", style = MaterialTheme.typography.titleMedium) }
                    }
                    return@Column
                }
                val leftMs = (endsAt - now).coerceAtLeast(0)
                val fraction = (leftMs.toFloat() / totalMs).coerceIn(0f, 1f)
                val fill = MaterialTheme.colorScheme.primary
                val track = MaterialTheme.colorScheme.surfaceVariant
                if (leftMs == 0L) {
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                    ) {
                        EmojiIcon("🐢", size = 110)
                        Text("The wait is over.", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    }
                    Button(
                        onClick = { totalMs = 0L },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp),
                    ) { Text("OK") }
                    return@Column
                }
                val minsLeft = (leftMs + 59_999) / 60_000
                Canvas(
                    Modifier
                        .weight(1f)
                        .aspectRatio(1f, matchHeightConstraintsFirst = true)
                        .padding(8.dp)
                        .semantics { contentDescription = "Wait timer, about $minsLeft minute${if (minsLeft == 1L) "" else "s"} left" },
                ) {
                    val d = size.minDimension
                    val topLeft = Offset((size.width - d) / 2, (size.height - d) / 2)
                    drawCircle(track, radius = d / 2, center = center)
                    // The coloured part shrinks clockwise as time passes, like sand running out.
                    drawArc(fill, startAngle = -90f, sweepAngle = 360f * fraction, useCenter = true, topLeft = topLeft, size = Size(d, d))
                    drawCircle(fill.copy(alpha = 0.35f), radius = d / 2, center = center, style = Stroke(width = 6f))
                }
                Text(
                    if (minsLeft <= 1) "Almost there" else "About $minsLeft minutes",
                    style = MaterialTheme.typography.headlineSmall,
                )
                FilledTonalButton(
                    onClick = { totalMs = 0L },
                    modifier = Modifier.heightIn(min = 56.dp),
                ) { Text("Stop the timer") }
            }
        }
    }
}
