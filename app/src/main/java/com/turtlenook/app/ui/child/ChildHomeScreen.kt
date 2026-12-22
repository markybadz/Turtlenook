package com.turtlenook.app.ui.child

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.turtlenook.app.R
import com.turtlenook.app.domain.Emotion
import com.turtlenook.app.domain.displayName
import com.turtlenook.app.ui.components.BigTile
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.components.FeelingFace
import com.turtlenook.app.ui.components.gentleAppear
import com.turtlenook.app.ui.components.navBarsBottomPadding
import com.turtlenook.app.ui.components.rememberReduceMotion
import com.turtlenook.app.ui.components.safeTopAndSidesPadding
import com.turtlenook.app.ui.navigation.AppState

/**
 * Child Mode home. One prominent CALM button, picture tiles, and a small grown-ups button
 * (PIN-protected) in the corner. The page scrolls and ends with navigation-bar padding, so the
 * last tile is never left as a clipped sliver at the screen edge.
 */
@Composable
fun ChildHomeScreen(
    state: AppState.Ready,
    onCalm: () -> Unit,
    onFeelings: () -> Unit,
    onMyCalmThings: () -> Unit,
    onParent: () -> Unit,
    onMeltdownGuide: () -> Unit,
    onBedtime: () -> Unit,
    onNeeds: () -> Unit,
    onWait: () -> Unit,
    onFirstThen: () -> Unit,
) {
    val reduceMotion = rememberReduceMotion(state.sensory.reduceMotion)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .safeTopAndSidesPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = navBarsBottomPadding()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // At large font sizes the greeting and the two grown-up buttons don't fit on one line,
            // so the buttons move to their own row instead of squashing the child's name.
            val largeText = LocalDensity.current.fontScale >= 1.3f
            val grownUpButtons: @Composable () -> Unit = {
                // Read-only guidance, so no PIN: a parent needs it fast during a hard moment.
                TextButton(
                    onClick = onMeltdownGuide,
                    modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp),
                ) { Text(stringResource(R.string.home_help), style = MaterialTheme.typography.labelLarge) }
                // Parents/Guardian always goes through the PIN gate (see Routes.PIN).
                TextButton(
                    onClick = onParent,
                    modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.home_grown_ups), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 4.dp))
                }
            }
            if (largeText) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { grownUpButtons() }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                EmojiIcon(state.child.avatarKey, size = 40)
                Text(
                    stringResource(R.string.home_greeting, displayName(state.child.nickname)),
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = if (largeText) 2 else 1,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp),
                )
                if (!largeText) grownUpButtons()
            }

            Spacer(Modifier.size(4.dp))
            CalmButton(onClick = onCalm, reduceMotion = reduceMotion)
            Text(
                stringResource(R.string.home_calm_hint),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BigTile(
                    label = stringResource(R.string.home_tile_feelings),
                    modifier = Modifier.weight(1f).gentleAppear(1, reduceMotion),
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onFeelings,
                ) {
                    Box(Modifier.size(52.dp)) { FeelingFace(Emotion.HAPPY, Modifier.fillMaxSize()) }
                }
                BigTile(
                    label = stringResource(R.string.home_tile_calm_things),
                    modifier = Modifier.weight(1f).gentleAppear(2, reduceMotion),
                    container = MaterialTheme.colorScheme.tertiaryContainer,
                    content = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = onMyCalmThings,
                ) { EmojiIcon("🧸", size = 44) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BigTile(
                    label = stringResource(R.string.home_tile_needs),
                    modifier = Modifier.weight(1f).gentleAppear(3, reduceMotion),
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onNeeds,
                ) { EmojiIcon("🙋", size = 44) }
                BigTile(
                    label = stringResource(R.string.home_tile_wait),
                    modifier = Modifier.weight(1f).gentleAppear(4, reduceMotion),
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onWait,
                ) { EmojiIcon("⏳", size = 44) }
            }
            BigTile(
                label = stringResource(R.string.home_tile_firstthen),
                modifier = Modifier.fillMaxWidth().gentleAppear(5, reduceMotion),
                container = MaterialTheme.colorScheme.tertiaryContainer,
                content = MaterialTheme.colorScheme.onTertiaryContainer,
                onClick = onFirstThen,
            ) { EmojiIcon("➡️", size = 44) }
            BigTile(
                label = stringResource(R.string.home_tile_bedtime),
                modifier = Modifier.fillMaxWidth().gentleAppear(6, reduceMotion),
                container = MaterialTheme.colorScheme.surfaceVariant,
                content = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = onBedtime,
            ) { EmojiIcon("🌙", size = 44) }
        }
    }
}

/**
 * The flagship one-tap button: centred, with a clear press-in response. Unless reduced motion is
 * on, it very slowly "breathes" (a 3% size change over 4 s), never fast enough to distract.
 */
@Composable
private fun CalmButton(onClick: () -> Unit, reduceMotion: Boolean) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = if (reduceMotion) snap() else tween(120),
        label = "calmPress",
    )
    val breathe = if (reduceMotion) {
        1f
    } else {
        val t = rememberInfiniteTransition(label = "calmBreath")
        val v by t.animateFloat(
            initialValue = 1f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(tween(4_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "calmBreathScale",
        )
        v
    }
    val description = stringResource(R.string.home_calm_cd)
    Button(
        onClick = onClick,
        shape = CircleShape,
        interactionSource = interaction,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth(0.62f)
            .widthIn(max = 280.dp)
            .aspectRatio(1f)
            .graphicsLayer {
                val s = pressScale * breathe
                scaleX = s
                scaleY = s
            }
            .semantics { contentDescription = description },
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            EmojiIcon("🌿", size = 52)
            Text(stringResource(R.string.home_calm), fontSize = 40.sp, style = MaterialTheme.typography.displaySmall)
        }
    }
}
