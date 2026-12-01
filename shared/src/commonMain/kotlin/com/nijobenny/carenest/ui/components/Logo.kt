package com.nijobenny.carenest.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * The CareNest mark: a white heart with a heartbeat line on a rose squircle.
 * [progress] (0..1) draws the heartbeat in, for the splash animation; [beat] scales the heart.
 */
@Composable
fun CareNestLogo(modifier: Modifier = Modifier, progress: Float = 1f, beat: Float = 1f, showBackground: Boolean = true) {
    Canvas(modifier) {
        val s = size.minDimension
        fun u(v: Float) = s * v / 108f
        if (showBackground) {
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFFFB7185), Color(0xFFE11D48), Color(0xFF9D174D)), start = Offset.Zero, end = Offset(s, s)),
                cornerRadius = CornerRadius(s * 0.28f),
                size = Size(s, s),
            )
            drawCircle(
                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.38f), Color.Transparent), center = Offset(s * 0.2f, s * 0.15f), radius = s * 0.65f),
                radius = s * 0.65f,
                center = Offset(s * 0.2f, s * 0.15f),
            )
        }
        val cx = u(54f)
        val cy = u(56f)
        fun hx(x: Float) = cx + (u(x) - cx) * beat
        fun hy(y: Float) = cy + (u(y) - cy) * beat
        val heart = Path().apply {
            moveTo(hx(54f), hy(77f))
            cubicTo(hx(54f), hy(77f), hx(31f), hy(63.5f), hx(31f), hy(47.5f))
            cubicTo(hx(31f), hy(39.8f), hx(36.8f), hy(34.5f), hx(43.6f), hy(34.5f))
            cubicTo(hx(48.2f), hy(34.5f), hx(51.9f), hy(37f), hx(54f), hy(40.6f))
            cubicTo(hx(56.1f), hy(37f), hx(59.8f), hy(34.5f), hx(64.4f), hy(34.5f))
            cubicTo(hx(71.2f), hy(34.5f), hx(77f), hy(39.8f), hx(77f), hy(47.5f))
            cubicTo(hx(77f), hy(63.5f), hx(54f), hy(77f), hx(54f), hy(77f))
            close()
        }
        drawPath(heart, Color.White)
        val pulse = Path().apply {
            moveTo(u(35f), u(55f)); lineTo(u(44.5f), u(55f)); lineTo(u(48.5f), u(47f)); lineTo(u(53.5f), u(63f))
            lineTo(u(58f), u(50f)); lineTo(u(61f), u(55f)); lineTo(u(73f), u(55f))
        }
        val p = progress.coerceIn(0f, 1f)
        if (p > 0f) {
            val drawn = if (p >= 1f) pulse else Path().also { out ->
                val measure = PathMeasure()
                measure.setPath(pulse, false)
                measure.getSegment(0f, measure.length * p, out, true)
            }
            drawPath(drawn, Color(0xFFE11D48), style = Stroke(width = u(3.6f), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
