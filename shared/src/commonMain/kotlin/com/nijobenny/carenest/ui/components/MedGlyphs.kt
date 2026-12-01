package com.nijobenny.carenest.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Healthcare icons, hand-drawn on a Canvas in a 24-unit grid.

private fun DrawScope.u(v: Float) = size.minDimension * v / 24f
private fun DrawScope.p(x: Float, y: Float) = Offset(u(x), u(y))
private fun DrawScope.line(color: Color, a: Offset, b: Offset, w: Float = 2f) =
    drawLine(color, a, b, strokeWidth = u(w), cap = StrokeCap.Round)
private fun DrawScope.stroke(w: Float = 2f) = Stroke(width = u(w), cap = StrokeCap.Round, join = StrokeJoin.Round)

/** Doctors tab. */
@Composable
fun StethoscopeGlyph(color: Color, filled: Boolean = false, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Canvas(modifier.size(size)) {
        val path = Path().apply {
            moveTo(u(5f), u(3f)); lineTo(u(5f), u(9f))
            cubicTo(u(5f), u(13f), u(11f), u(13f), u(11f), u(9f)); lineTo(u(11f), u(3f))
            moveTo(u(8f), u(12.5f)); lineTo(u(8f), u(15f))
            cubicTo(u(8f), u(20f), u(16f), u(21f), u(17f), u(16f))
        }
        drawPath(path, color, style = stroke())
        if (filled) drawCircle(color, u(3f), p(18f, 13.5f)) else drawCircle(color, u(2.4f), p(18f, 13.5f), style = stroke())
        drawCircle(color, u(1.1f), p(5f, 3f))
        drawCircle(color, u(1.1f), p(11f, 3f))
    }
}

/** Appointments tab. */
@Composable
fun CalendarGlyph(color: Color, filled: Boolean = false, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Canvas(modifier.size(size)) {
        val r = CornerRadius(u(3f))
        if (filled) {
            drawRoundRect(color, topLeft = p(3f, 5f), size = Size(u(18f), u(16f)), cornerRadius = r)
            drawRect(Color.White.copy(alpha = 0.9f), topLeft = p(3f, 10f), size = Size(u(18f), u(1.4f)))
            listOf(7.5f, 12f, 16.5f).forEach { x -> drawCircle(Color.White, u(1.1f), p(x, 15.5f)) }
        } else {
            drawRoundRect(color, topLeft = p(3f, 5f), size = Size(u(18f), u(16f)), cornerRadius = r, style = stroke())
            line(color, p(3f, 10f), p(21f, 10f))
            drawCircle(color, u(1.1f), p(8f, 15f))
            drawCircle(color, u(1.1f), p(12f, 15f))
        }
        line(color, p(8f, 3f), p(8f, 7f))
        line(color, p(16f, 3f), p(16f, 7f))
    }
}

/** Health tab: heart with a heartbeat line. */
@Composable
fun HeartPulseGlyph(color: Color, filled: Boolean = false, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Canvas(modifier.size(size)) {
        val heart = Path().apply {
            moveTo(u(12f), u(20.5f))
            cubicTo(u(12f), u(20.5f), u(2.5f), u(15f), u(2.5f), u(8.6f))
            cubicTo(u(2.5f), u(5.5f), u(4.9f), u(3.5f), u(7.6f), u(3.5f))
            cubicTo(u(9.5f), u(3.5f), u(11.1f), u(4.5f), u(12f), u(6f))
            cubicTo(u(12.9f), u(4.5f), u(14.5f), u(3.5f), u(16.4f), u(3.5f))
            cubicTo(u(19.1f), u(3.5f), u(21.5f), u(5.5f), u(21.5f), u(8.6f))
            cubicTo(u(21.5f), u(15f), u(12f), u(20.5f), u(12f), u(20.5f))
            close()
        }
        if (filled) drawPath(heart, color) else drawPath(heart, color, style = stroke())
        val pulse = Path().apply {
            moveTo(u(5f), u(11.5f)); lineTo(u(9f), u(11.5f)); lineTo(u(10.5f), u(8.5f))
            lineTo(u(12.8f), u(14.5f)); lineTo(u(14.5f), u(10f)); lineTo(u(15.6f), u(11.5f)); lineTo(u(19f), u(11.5f))
        }
        drawPath(pulse, if (filled) Color.White else color, style = stroke(1.8f))
    }
}

/** Capsule split in two colours. */
@Composable
fun PillGlyph(color: Color, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    Canvas(modifier.size(size)) {
        rotate(-45f) {
            val r = CornerRadius(u(4.5f))
            drawRoundRect(color, topLeft = p(3f, 7.5f), size = Size(u(18f), u(9f)), cornerRadius = r, style = stroke())
            drawRoundRect(color, topLeft = p(3f, 7.5f), size = Size(u(9f), u(9f)), cornerRadius = CornerRadius(u(4.5f), u(4.5f)))
            drawRect(color, topLeft = p(8f, 7.5f), size = Size(u(4f), u(9f)))
        }
    }
}

@Composable
fun VideoGlyph(color: Color, modifier: Modifier = Modifier, size: Dp = 22.dp, filled: Boolean = false) {
    Canvas(modifier.size(size)) {
        val r = CornerRadius(u(2.5f))
        if (filled) drawRoundRect(color, topLeft = p(2f, 6f), size = Size(u(13f), u(12f)), cornerRadius = r)
        else drawRoundRect(color, topLeft = p(2f, 6f), size = Size(u(13f), u(12f)), cornerRadius = r, style = stroke())
        val cam = Path().apply { moveTo(u(16f), u(10.5f)); lineTo(u(22f), u(7f)); lineTo(u(22f), u(17f)); lineTo(u(16f), u(13.5f)); close() }
        drawPath(cam, color, style = stroke())
        if (filled) drawPath(cam, color)
    }
}

/** Camera with an optional slash for "camera off". */
@Composable
fun CameraGlyph(color: Color, off: Boolean, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    Box22(modifier, size) {
        drawRoundRect(color, topLeft = p(2f, 6f), size = Size(u(13f), u(12f)), cornerRadius = CornerRadius(u(2.5f)), style = stroke())
        val cam = Path().apply { moveTo(u(16f), u(10.5f)); lineTo(u(22f), u(7f)); lineTo(u(22f), u(17f)); lineTo(u(16f), u(13.5f)); close() }
        drawPath(cam, color, style = stroke())
        if (off) line(color, p(3f, 3f), p(21f, 21f), 2.2f)
    }
}

@Composable
fun MicGlyph(color: Color, muted: Boolean, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    Box22(modifier, size) {
        drawRoundRect(color, topLeft = p(9f, 2.5f), size = Size(u(6f), u(11.5f)), cornerRadius = CornerRadius(u(3f)), style = stroke())
        val arc = Path().apply { moveTo(u(5.5f), u(11f)); cubicTo(u(5.5f), u(19f), u(18.5f), u(19f), u(18.5f), u(11f)) }
        drawPath(arc, color, style = stroke())
        line(color, p(12f, 17f), p(12f, 21f))
        line(color, p(8.5f, 21f), p(15.5f, 21f))
        if (muted) line(color, p(3f, 3f), p(21f, 21f), 2.2f)
    }
}

/** Phone handset turned down: end call. */
@Composable
fun EndCallGlyph(color: Color, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Box22(modifier, size) {
        val path = Path().apply {
            moveTo(u(2.5f), u(14f))
            cubicTo(u(7f), u(8f), u(17f), u(8f), u(21.5f), u(14f))
            lineTo(u(18.5f), u(16.5f)); lineTo(u(15.5f), u(14f)); lineTo(u(15.5f), u(11.8f))
            cubicTo(u(13f), u(11f), u(11f), u(11f), u(8.5f), u(11.8f))
            lineTo(u(8.5f), u(14f)); lineTo(u(5.5f), u(16.5f)); close()
        }
        drawPath(path, color)
    }
}

/** Paper plane. */
@Composable
fun SendGlyph(color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Box22(modifier, size) {
        val path = Path().apply { moveTo(u(3f), u(11f)); lineTo(u(21f), u(3f)); lineTo(u(14f), u(21f)); lineTo(u(11f), u(13f)); close() }
        drawPath(path, color)
    }
}

@Composable
fun ClockGlyph(color: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Box22(modifier, size) {
        drawCircle(color, u(9f), p(12f, 12f), style = stroke())
        line(color, p(12f, 7f), p(12f, 12f))
        line(color, p(12f, 12f), p(15.5f, 14f))
    }
}

@Composable
fun PinGlyph(color: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Box22(modifier, size) {
        val path = Path().apply {
            moveTo(u(12f), u(22f))
            cubicTo(u(12f), u(22f), u(4f), u(14.5f), u(4f), u(9.5f))
            cubicTo(u(4f), u(5f), u(7.6f), u(2f), u(12f), u(2f))
            cubicTo(u(16.4f), u(2f), u(20f), u(5f), u(20f), u(9.5f))
            cubicTo(u(20f), u(14.5f), u(12f), u(22f), u(12f), u(22f)); close()
        }
        drawPath(path, color, style = stroke())
        drawCircle(color, u(2.6f), p(12f, 9.5f))
    }
}

@Composable
fun BellGlyph(color: Color, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    Box22(modifier, size) {
        val path = Path().apply {
            moveTo(u(6f), u(17f)); lineTo(u(6f), u(10.5f))
            cubicTo(u(6f), u(6.5f), u(8.7f), u(3.5f), u(12f), u(3.5f))
            cubicTo(u(15.3f), u(3.5f), u(18f), u(6.5f), u(18f), u(10.5f)); lineTo(u(18f), u(17f))
        }
        drawPath(path, color, style = stroke())
        line(color, p(4f, 17f), p(20f, 17f))
        drawArc(color, 0f, 180f, false, topLeft = p(9.5f, 17.5f), size = Size(u(5f), u(4f)), style = stroke())
    }
}

/** Language picker: speech bubble with "अ". Drawn as a globe-like circle. */
@Composable
fun GlobeGlyph(color: Color, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    Box22(modifier, size) {
        drawCircle(color, u(9.5f), p(12f, 12f), style = stroke())
        drawOval(color, topLeft = p(8f, 2.5f), size = Size(u(8f), u(19f)), style = stroke(1.6f))
        line(color, p(2.8f, 9f), p(21.2f, 9f), 1.6f)
        line(color, p(2.8f, 15f), p(21.2f, 15f), 1.6f)
    }
}

@Composable
fun ShieldGlyph(color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Box22(modifier, size) {
        val path = Path().apply {
            moveTo(u(12f), u(2.5f)); lineTo(u(20f), u(5.5f)); lineTo(u(20f), u(11f))
            cubicTo(u(20f), u(16f), u(16.5f), u(20f), u(12f), u(21.5f))
            cubicTo(u(7.5f), u(20f), u(4f), u(16f), u(4f), u(11f)); lineTo(u(4f), u(5.5f)); close()
        }
        drawPath(path, color, style = stroke())
        val tick = Path().apply { moveTo(u(8.5f), u(12f)); lineTo(u(11f), u(14.5f)); lineTo(u(15.5f), u(9.5f)) }
        drawPath(tick, color, style = stroke())
    }
}

/** Report / document with lines. */
@Composable
fun DocGlyph(color: Color, filled: Boolean = false, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    Box22(modifier, size) {
        val path = Path().apply {
            moveTo(u(6f), u(2.5f)); lineTo(u(14f), u(2.5f)); lineTo(u(19f), u(7.5f)); lineTo(u(19f), u(21.5f)); lineTo(u(6f), u(21.5f)); close()
        }
        if (filled) drawPath(path, color) else drawPath(path, color, style = stroke())
        val c = if (filled) Color.White else color
        line(c, p(9f, 12f), p(16f, 12f), 1.8f)
        line(c, p(9f, 16f), p(14f, 16f), 1.8f)
    }
}

/** Hospital building with a cross. */
@Composable
fun HospitalGlyph(color: Color, filled: Boolean = false, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Box22(modifier, size) {
        val r = CornerRadius(u(1.5f))
        if (filled) drawRoundRect(color, topLeft = p(4f, 4f), size = Size(u(16f), u(17f)), cornerRadius = r)
        else drawRoundRect(color, topLeft = p(4f, 4f), size = Size(u(16f), u(17f)), cornerRadius = r, style = stroke())
        val c = if (filled) Color.White else color
        line(c, p(12f, 7.5f), p(12f, 13.5f), 2.2f)
        line(c, p(9f, 10.5f), p(15f, 10.5f), 2.2f)
        drawRect(c, topLeft = p(10.2f, 16.5f), size = Size(u(3.6f), u(4.5f)))
    }
}

@Composable
fun BedGlyph(color: Color, filled: Boolean = false, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Box22(modifier, size) {
        line(color, p(3f, 5f), p(3f, 19f))
        line(color, p(3f, 15f), p(21f, 15f))
        line(color, p(21f, 15f), p(21f, 19f))
        drawCircle(color, u(2f), p(7f, 11f))
        val pillow = Rect(u(10f), u(9f), u(21f), u(13.5f))
        if (filled) drawRoundRect(color, topLeft = pillow.topLeft, size = pillow.size, cornerRadius = CornerRadius(u(2f)))
        else drawRoundRect(color, topLeft = pillow.topLeft, size = pillow.size, cornerRadius = CornerRadius(u(2f)), style = stroke())
    }
}

/** Emergency siren light. */
@Composable
fun SirenGlyph(color: Color, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    Box22(modifier, size) {
        val dome = Path().apply {
            moveTo(u(6f), u(18f)); lineTo(u(6f), u(13f))
            cubicTo(u(6f), u(9f), u(8.7f), u(7f), u(12f), u(7f))
            cubicTo(u(15.3f), u(7f), u(18f), u(9f), u(18f), u(13f)); lineTo(u(18f), u(18f)); close()
        }
        drawPath(dome, color)
        drawRoundRect(color, topLeft = p(4f, 18.5f), size = Size(u(16f), u(3f)), cornerRadius = CornerRadius(u(1f)))
        line(color, p(12f, 2f), p(12f, 4f))
        line(color, p(4.5f, 5f), p(6f, 6.5f))
        line(color, p(19.5f, 5f), p(18f, 6.5f))
    }
}

/** Funnel for filters. */
@Composable
fun FilterGlyph(color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Box22(modifier, size) {
        line(color, p(4f, 6f), p(20f, 6f))
        line(color, p(7f, 12f), p(17f, 12f))
        line(color, p(10f, 18f), p(14f, 18f))
    }
}

@Composable
private fun Box22(modifier: Modifier, size: Dp, draw: DrawScope.() -> Unit) {
    Canvas(modifier.size(size)) { draw() }
}
