package com.turtlenook.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.Composable
import com.turtlenook.app.domain.Emotion
import com.turtlenook.app.domain.FaceMood
import com.turtlenook.app.ui.theme.FeelingColors

fun Emotion.tint(): Color = when (this) {
    Emotion.HAPPY -> FeelingColors.happy
    Emotion.CALM -> FeelingColors.calm
    Emotion.SAD -> FeelingColors.sad
    Emotion.ANGRY -> FeelingColors.angry
    Emotion.SCARED -> FeelingColors.scared
    Emotion.FRUSTRATED -> FeelingColors.frustrated
    Emotion.TIRED -> FeelingColors.tired
    Emotion.OVERWHELMED -> FeelingColors.overwhelmed
}

/**
 * Simple line-drawn faces. Drawn in code (no image assets) so they look identical on every
 * device, stay crisp at any size and never animate or flash.
 */
@Composable
fun FeelingFace(emotion: Emotion, modifier: Modifier = Modifier, stroke: Color = FeelingColors.faceStroke) {
    Canvas(modifier) {
        val r = size.minDimension / 2f
        val c = center
        val w = r * 0.08f
        drawCircle(emotion.tint(), radius = r * 0.96f, center = c)
        drawCircle(stroke, radius = r * 0.96f, center = c, style = Stroke(width = w * 0.7f))
        val eyeY = c.y - r * 0.18f
        val eyeDx = r * 0.32f
        val line = Stroke(width = w, cap = StrokeCap.Round)
        drawEyes(emotion.mood, c, eyeDx, eyeY, r, stroke, line)
        drawMouth(emotion.mood, c, r, stroke, line)
    }
}

private fun DrawScope.drawEyes(mood: FaceMood, c: Offset, dx: Float, y: Float, r: Float, color: Color, line: Stroke) {
    val left = Offset(c.x - dx, y)
    val right = Offset(c.x + dx, y)
    when (mood) {
        FaceMood.SLEEPY, FaceMood.SOFT_SMILE -> {
            // Closed, relaxed eyes.
            listOf(left, right).forEach { e ->
                drawArc(color, 0f, 180f, false, Offset(e.x - r * 0.12f, e.y - r * 0.08f), Size(r * 0.24f, r * 0.16f), style = line)
            }
        }
        FaceMood.SCARED -> listOf(left, right).forEach { drawCircle(color, r * 0.09f, it, style = line) }
        else -> listOf(left, right).forEach { drawCircle(color, r * 0.07f, it) }
    }
    if (mood == FaceMood.ANGRY) {
        drawLine(color, Offset(left.x - r * 0.14f, y - r * 0.2f), Offset(left.x + r * 0.12f, y - r * 0.1f), line.width, StrokeCap.Round)
        drawLine(color, Offset(right.x + r * 0.14f, y - r * 0.2f), Offset(right.x - r * 0.12f, y - r * 0.1f), line.width, StrokeCap.Round)
    }
    if (mood == FaceMood.FROWN) {
        drawLine(color, Offset(left.x - r * 0.12f, y - r * 0.12f), Offset(left.x + r * 0.1f, y - r * 0.2f), line.width, StrokeCap.Round)
        drawLine(color, Offset(right.x + r * 0.12f, y - r * 0.12f), Offset(right.x - r * 0.1f, y - r * 0.2f), line.width, StrokeCap.Round)
    }
}

private fun DrawScope.drawMouth(mood: FaceMood, c: Offset, r: Float, color: Color, line: Stroke) {
    val y = c.y + r * 0.3f
    val half = r * 0.3f
    when (mood) {
        FaceMood.SMILE -> drawArc(color, 20f, 140f, false, Offset(c.x - half, y - r * 0.32f), Size(half * 2, r * 0.42f), style = line)
        FaceMood.SOFT_SMILE -> drawArc(color, 30f, 120f, false, Offset(c.x - half * 0.8f, y - r * 0.2f), Size(half * 1.6f, r * 0.26f), style = line)
        FaceMood.FROWN, FaceMood.ANGRY -> drawArc(color, 200f, 140f, false, Offset(c.x - half, y - r * 0.02f), Size(half * 2, r * 0.36f), style = line)
        FaceMood.SCARED -> drawOval(color, Offset(c.x - r * 0.12f, y - r * 0.12f), Size(r * 0.24f, r * 0.3f), style = line)
        FaceMood.FLAT, FaceMood.SLEEPY -> drawLine(color, Offset(c.x - half * 0.8f, y), Offset(c.x + half * 0.8f, y), line.width, StrokeCap.Round)
        FaceMood.WAVY -> {
            val p = Path().apply {
                moveTo(c.x - half, y)
                val step = half / 2
                var x = c.x - half
                var up = true
                while (x < c.x + half - 1f) {
                    quadraticBezierTo(x + step / 2, if (up) y - r * 0.1f else y + r * 0.1f, x + step, y)
                    x += step
                    up = !up
                }
            }
            drawPath(p, color, style = line)
        }
    }
}
