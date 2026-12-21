package com.turtlenook.app.ui.components

import androidx.compose.ui.graphics.graphicsLayer
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.turtlenook.app.R
import com.turtlenook.app.domain.Emotion

/**
 * True when movement should be replaced by still pictures: either the grown-up switched on
 * "Reduce motion" in the app, or the phone's own "Remove animations" setting is on
 * (Settings.Global.ANIMATOR_DURATION_SCALE == 0).
 */
@Composable
fun rememberReduceMotion(appSetting: Boolean): Boolean {
    val context = LocalContext.current
    val system = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    return appSetting || system
}

/** Extra space under the last item of a scrolling list or grid, so nothing looks cut off. */
val ListBreathingRoom: Dp = 24.dp

/** Bottom content padding for scrolling lists/grids: the navigation bar plus breathing room. */
@Composable
fun navBarsBottomPadding(extra: Dp = ListBreathingRoom): Dp =
    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + extra

/**
 * Safe-area padding for the top and sides only. Use on screens whose scrolling content draws
 * under the navigation bar and adds [navBarsBottomPadding] itself.
 */
@Composable
fun Modifier.safeTopAndSidesPadding(): Modifier =
    windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))

/** A soft dark layer over the whole screen for the "Dimmer" toggle. It never blocks touches. */
@Composable
fun DimOverlay(on: Boolean) {
    if (on) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
}

@StringRes
fun Emotion.labelRes(): Int = when (this) {
    Emotion.HAPPY -> R.string.feeling_happy
    Emotion.CALM -> R.string.feeling_calm
    Emotion.SAD -> R.string.feeling_sad
    Emotion.ANGRY -> R.string.feeling_angry
    Emotion.SCARED -> R.string.feeling_scared
    Emotion.FRUSTRATED -> R.string.feeling_frustrated
    Emotion.TIRED -> R.string.feeling_tired
    Emotion.OVERWHELMED -> R.string.feeling_overwhelmed
}

@StringRes
fun Emotion.promptRes(): Int = when (this) {
    Emotion.HAPPY -> R.string.feeling_prompt_happy
    Emotion.CALM -> R.string.feeling_prompt_calm
    Emotion.SAD -> R.string.feeling_prompt_sad
    Emotion.ANGRY -> R.string.feeling_prompt_angry
    Emotion.SCARED -> R.string.feeling_prompt_scared
    Emotion.FRUSTRATED -> R.string.feeling_prompt_frustrated
    Emotion.TIRED -> R.string.feeling_prompt_tired
    Emotion.OVERWHELMED -> R.string.feeling_prompt_overwhelmed
}

/**
 * Soft entrance: fades in while drifting up a few dp, staggered by [index]. Does nothing (shows
 * immediately) when reduced motion is on. Slow and small on purpose, so it never startles.
 */
@Composable
fun Modifier.gentleAppear(index: Int, reduceMotion: Boolean): Modifier {
    if (reduceMotion) return this
    val progress = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(index * 70L)
        progress.animateTo(1f, androidx.compose.animation.core.tween(450, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }
    val lift = with(androidx.compose.ui.platform.LocalDensity.current) { 16.dp.toPx() }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * lift
    }
}
