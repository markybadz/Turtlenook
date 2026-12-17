package com.turtlenook.app.ui.calm

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import com.turtlenook.app.R
import com.turtlenook.app.ui.components.DimOverlay
import com.turtlenook.app.ui.components.rememberReduceMotion
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.turtlenook.app.data.db.CalmVideoEntity
import com.turtlenook.app.data.db.CalmingActivityEntity
import com.turtlenook.app.data.db.ChildProfileEntity
import com.turtlenook.app.data.db.SensoryPreferenceEntity
import com.turtlenook.app.domain.BreathingPace
import com.turtlenook.app.domain.CalmPalette
import com.turtlenook.app.domain.InteractiveKind
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.theme.ChildTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Shows one calming activity. Two always-visible ways out: "I'm done" and "Something else". */
@Composable
fun ActivityScreen(
    activity: CalmingActivityEntity?,
    child: ChildProfileEntity,
    sensory: SensoryPreferenceEntity,
    onDone: () -> Unit,
    onSomethingElse: () -> Unit,
    videos: List<CalmVideoEntity> = emptyList(),
    /** True until the activity has been read; nothing is shown so no error text flashes. */
    loading: Boolean = false,
    /** Carries the child's Dimmer choice from Calm Mode, so brightness never jumps. */
    dim: Boolean = false,
    /** Set when read-aloud is on: speaks the given text with the phone's voice. */
    onSpeak: ((String) -> Unit)? = null,
    /** "Make it quieter" state: true while the app's own voice is silenced. */
    quiet: Boolean = false,
    onQuietChange: ((Boolean) -> Unit)? = null,
) {
    ImmersiveCalmWindow()
    val reduceMotion = rememberReduceMotion(sensory.reduceMotion)
    val couldNotPlay = stringResource(R.string.activity_video_error)
    val resources = LocalContext.current.resources
    // "Watch a video" state lives here so the player can cover the whole screen.
    val videoLimitMs = sensory.videoMinutes * 60_000L
    var playing by remember { mutableStateOf<CalmVideoEntity?>(null) }
    var videoUsedMs by remember { mutableLongStateOf(0L) }
    var videoNotice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(videoUsedMs >= videoLimitMs && videoLimitMs > 0) {
        if (videoLimitMs > 0 && videoUsedMs >= videoLimitMs) playing = null
    }
    ChildTheme(if (dim) CalmPalette.LOW_LIGHT else CalmPalette.fromKey(sensory.palette)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (activity == null) {
                    if (loading) {
                        Box(Modifier.weight(1f))
                    } else {
                        Text(stringResource(R.string.activity_unavailable), style = MaterialTheme.typography.titleLarge)
                        Box(Modifier.weight(1f))
                    }
                } else {
                    Text(activity.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (InteractiveKind.entries.firstOrNull { it.name == activity.interactiveKind } ?: InteractiveKind.NONE) {
                            InteractiveKind.BREATHING_BUBBLE -> BreathingBubble(BreathingPace.fromKey(sensory.breathingPace), reduceMotion)
                            InteractiveKind.GLITTER_JAR -> GlitterJar(reduceMotion)
                            InteractiveKind.TRACE_EIGHT -> TraceEight(reduceMotion)
                            InteractiveKind.SOFT_SOUND -> SoftSound(sensory.soundsEnabled)
                            InteractiveKind.VIDEO -> VideoChooser(videos, videoLimitMs, videoUsedMs, videoNotice) {
                                videoNotice = null
                                playing = it
                            }
                            InteractiveKind.NONE -> PictureCard(activity, child, quiet, onQuietChange)
                        }
                    }
                    if (activity.interactiveKind != InteractiveKind.NONE.name) {
                        Text(activity.childText, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                    }
                    if (onSpeak != null && !quiet) {
                        OutlinedButton(
                            onClick = { onSpeak(childTextFor(activity, child, resources)) },
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .heightIn(min = 56.dp),
                        ) { Text(stringResource(R.string.action_read_to_me)) }
                    }
                }
                // Ways out stay together at the bottom, above the system bars when they are shown.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onSomethingElse,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp),
                    ) { Text(stringResource(R.string.activity_something_else)) }
                    Button(
                        onClick = onDone,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp),
                    ) { Text(stringResource(R.string.action_im_done)) }
                }
            }
            DimOverlay(dim)
            playing?.let { v ->
                VideoPlayerOverlay(
                    video = v,
                    limitMs = videoLimitMs,
                    usedMs = videoUsedMs,
                    onTick = { videoUsedMs += it },
                    onClose = { playing = null },
                    onError = {
                        playing = null
                        videoNotice = couldNotPlay
                    },
                )
            }
          }
        }
    }
}

/** The child-facing words for an activity, personalised where the profile allows. */
internal fun childTextFor(activity: CalmingActivityEntity, child: ChildProfileEntity, res: Resources): String =
    if (activity.seedKey == "comfort_object" && child.comfortObject.isNotBlank()) {
        res.getString(R.string.activity_comfort_object, child.comfortObject)
    } else if (activity.seedKey == "comfort_snack" && child.comfortSnack.isNotBlank()) {
        res.getString(R.string.activity_comfort_snack, child.comfortSnack)
    } else activity.childText

@Composable
private fun PictureCard(
    activity: CalmingActivityEntity,
    child: ChildProfileEntity,
    quiet: Boolean,
    onQuietChange: ((Boolean) -> Unit)?,
) {
    val text = childTextFor(activity, child, LocalContext.current.resources)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        EmojiIcon(activity.emoji, size = 120)
        Text(text, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        if (activity.seedKey == MAKE_IT_QUIETER_KEY && onQuietChange != null) {
            QuietToggle(quiet, onQuietChange)
        }
        Text(stringResource(R.string.activity_take_your_time), style = MaterialTheme.typography.bodyLarge)
    }
}

/** Seed key of the "Make it quieter" card. */
private const val MAKE_IT_QUIETER_KEY = "headphones"

/**
 * "Make it quieter" switch: silences the app's own voice everywhere until switched back.
 * The state is shown with an icon and words ("Quiet is on"), not colour alone.
 */
@Composable
private fun QuietToggle(quiet: Boolean, onChange: (Boolean) -> Unit) {
    val stateText = stringResource(if (quiet) R.string.state_on else R.string.state_off)
    val m = Modifier
        .heightIn(min = 64.dp)
        .semantics {
            role = Role.Switch
            stateDescription = stateText
        }
    if (quiet) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.activity_quiet_is_on), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 6.dp))
            }
            OutlinedButton(onClick = { onChange(false) }, modifier = m) { Text(stringResource(R.string.activity_quiet_turn_off)) }
        }
    } else {
        Button(onClick = { onChange(true) }, modifier = m) { Text(stringResource(R.string.activity_quiet_turn_on)) }
    }
}

private enum class BreathPhase(@StringRes val label: Int) {
    IN(R.string.breathe_in), HOLD(R.string.breathe_hold), OUT(R.string.breathe_out)
}

/** A short, gentle pause between breathing in and out. */
private const val HOLD_MS = 1_500L

/**
 * A soft circle that slowly grows (breathe in), rests (hold), and shrinks (breathe out), with the
 * words changing in step. There is no counting, no score and no "wrong" way: the child can simply
 * watch. With reduced motion the circle stays still and only the words change. The loop runs in a
 * LaunchedEffect, so it stops as soon as the screen is left.
 */
@Composable
private fun BreathingBubble(pace: BreathingPace, reduceMotion: Boolean) {
    val color = MaterialTheme.colorScheme.primaryContainer
    val ring = MaterialTheme.colorScheme.primary
    val halfMs = pace.seconds * 1000
    val scale = remember { Animatable(0.45f) }
    var phase by remember { mutableStateOf(BreathPhase.IN) }
    LaunchedEffect(halfMs, reduceMotion) {
        while (true) {
            phase = BreathPhase.IN
            if (reduceMotion) delay(halfMs.toLong()) else scale.animateTo(1f, tween(halfMs, easing = FastOutSlowInEasing))
            phase = BreathPhase.HOLD
            delay(HOLD_MS)
            phase = BreathPhase.OUT
            if (reduceMotion) delay(halfMs.toLong()) else scale.animateTo(0.45f, tween(halfMs, easing = FastOutSlowInEasing))
        }
    }
    val bubbleCd = stringResource(if (reduceMotion) R.string.breathe_bubble_still_cd else R.string.breathe_bubble_cd)
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Leave room for the two lines of words under the bubble.
        val side = minOf(maxWidth * 0.85f, maxHeight - 96.dp).coerceAtLeast(120.dp)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(
                Modifier
                    .size(side)
                    .semantics { contentDescription = bubbleCd }
            ) {
                val maxR = size.minDimension / 2f
                drawCircle(ring.copy(alpha = 0.25f), radius = maxR, style = Stroke(width = 4f))
                drawCircle(color, radius = maxR * (if (reduceMotion) 0.75f else scale.value))
            }
            Text(
                stringResource(phase.label),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(stringResource(R.string.breathe_or_watch), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private class Flake(var x: Float, var y: Float, var vx: Float, var vy: Float, val r: Float, val color: Color)

/**
 * A digital sensory bottle. Tap to "shake"; sparkles then drift slowly to the bottom.
 * Colours are soft and nothing flashes or twinkles.
 */
@Composable
private fun GlitterJar(reduceMotion: Boolean) {
    val palette = listOf(Color(0xFFB9D7E3), Color(0xFFD9C9EA), Color(0xFFF1DDB0), Color(0xFFC7E3CF), Color(0xFFF0CFD8))
    val rnd = remember { Random(42) }
    val flakes = remember {
        List(140) { Flake(rnd.nextFloat(), rnd.nextFloat(), 0f, 0f, 3f + rnd.nextFloat() * 5f, palette[it % palette.size]) }
    }
    var frame by remember { mutableLongStateOf(0L) }
    var shakes by remember { mutableIntStateOf(0) }
    val jarColor = MaterialTheme.colorScheme.surfaceVariant
    val outline = MaterialTheme.colorScheme.primary

    val glitterCd = stringResource(R.string.glitter_cd)

    fun shake() {
        flakes.forEach {
            it.vx = (rnd.nextFloat() - 0.5f) * 0.02f
            it.vy = -0.01f - rnd.nextFloat() * 0.02f
            if (reduceMotion) { it.y = 0.85f + rnd.nextFloat() * 0.15f; it.vx = 0f; it.vy = 0f }
        }
        shakes++
    }

    LaunchedEffect(Unit) { shake() }
    if (!reduceMotion) {
        LaunchedEffect(Unit) {
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceAtMost(0.05f)
                    last = now
                    flakes.forEach { f ->
                        f.vy += 0.004f * dt          // very gentle "gravity"
                        f.vx *= 0.985f; f.vy *= 0.985f // thick liquid drag
                        f.x = (f.x + f.vx * dt * 30f).coerceIn(0f, 1f)
                        f.y = (f.y + f.vy * dt * 30f).coerceIn(0f, 1f)
                        if (f.x <= 0f || f.x >= 1f) f.vx = -f.vx * 0.5f
                        if (f.y >= 1f) { f.vy = 0f; f.vx *= 0.8f }
                    }
                    frame = now
                }
            }
        }
    }
    Canvas(
        Modifier
            .fillMaxWidth(0.7f)
            .heightIn(min = 320.dp)
            .pointerInput(Unit) { detectTapGestures { shake() } }
            .semantics {
                contentDescription = glitterCd
                // TalkBack users can "shake" with a double tap too.
                onClick(label = "Shake the jar") { shake(); true }
            }
    ) {
        if (frame < 0L || shakes < 0) return@Canvas // reading state makes the Canvas redraw each frame
        val pad = size.width * 0.08f
        val jarTop = size.height * 0.08f
        val w = size.width - pad * 2
        val h = size.height - jarTop - pad
        drawRoundRect(jarColor, Offset(pad, jarTop), Size(w, h), CornerRadius(48f, 48f))
        drawRoundRect(outline.copy(alpha = 0.35f), Offset(pad, jarTop), Size(w, h), CornerRadius(48f, 48f), style = Stroke(6f))
        drawRoundRect(outline.copy(alpha = 0.45f), Offset(size.width * 0.3f, 0f), Size(size.width * 0.4f, jarTop + 8f), CornerRadius(16f, 16f))
        val inner = 14f
        flakes.forEach { f ->
            drawCircle(
                f.color,
                radius = f.r,
                center = Offset(pad + inner + f.x * (w - inner * 2), jarTop + inner + f.y * (h - inner * 2)),
            )
        }
    }
}

/** A sideways figure-8 loop with a slowly moving dot to follow with a finger. */
@Composable
private fun TraceEight(reduceMotion: Boolean) {
    val lineColor = MaterialTheme.colorScheme.primary
    val dotColor = MaterialTheme.colorScheme.tertiary
    val traceCd = stringResource(R.string.trace_eight_cd)
    val t = if (reduceMotion) {
        0f
    } else {
        val tr = rememberInfiniteTransition(label = "trace")
        val v by tr.animateFloat(0f, 1f, infiniteRepeatable(tween(12_000, easing = LinearEasing)), label = "t")
        v
    }
    Canvas(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 240.dp)
            .semantics { contentDescription = traceCd }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val a = size.width * 0.42f
        fun point(theta: Double): Offset {
            // Lemniscate of Gerono, stretched to a friendly sideways 8.
            val x = cos(theta)
            val y = sin(theta) * cos(theta)
            return Offset(cx + (a * x).toFloat(), cy + (a * 0.9 * y).toFloat())
        }
        val path = Path()
        val steps = 200
        for (i in 0..steps) {
            val p = point(2 * PI * i / steps)
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        drawPath(path, lineColor.copy(alpha = 0.8f), style = Stroke(width = 18f, cap = StrokeCap.Round))
        drawCircle(dotColor, radius = 26f, center = point(2 * PI * t))
    }
}

@Composable
private fun SoftSound(enabled: Boolean) {
    if (!enabled) {
        Text(stringResource(R.string.sound_off), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        return
    }
    val appContext = LocalContext.current.applicationContext
    val player = remember { SoftSoundPlayer(appContext) }
    val scope = rememberCoroutineScope()
    var playing by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { player.stop() } }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        EmojiIcon("🌊", size = 110)
        Button(
            onClick = {
                if (player.isPlaying) player.stop() else player.start(scope)
                playing = player.isPlaying
            },
            modifier = Modifier.heightIn(min = 64.dp),
        ) { Text(stringResource(if (playing) R.string.sound_stop else R.string.sound_play)) }
        Text(stringResource(R.string.sound_starts_quiet), style = MaterialTheme.typography.bodyMedium)
    }
}
