package com.nijobenny.carenest.ui.health

import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nijobenny.carenest.domain.HealthRules
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.model.VitalEntry
import com.nijobenny.carenest.model.VitalType
import com.nijobenny.carenest.ui.shortDate
import com.nijobenny.carenest.ui.theme.LocalColors

/** Healthy range shaded behind the line, per vital (null when it depends on height, like weight). */
fun normalBand(type: VitalType): Pair<Double, Double>? = when (type) {
    VitalType.BLOOD_PRESSURE -> 90.0 to 120.0
    VitalType.SUGAR -> 70.0 to 140.0
    VitalType.HEART_RATE -> 60.0 to 100.0
    VitalType.SPO2 -> 95.0 to 100.0
    VitalType.TEMPERATURE -> 97.0 to 99.0
    VitalType.WEIGHT -> null
}

/**
 * Line chart for one vital: draws in from the left, shades the healthy range, and shows the
 * exact reading while you touch or drag. Blood pressure gets a second (diastolic) line.
 */
@Composable
fun VitalChart(entries: List<VitalEntry>, type: VitalType, modifier: Modifier = Modifier, height: Dp = 200.dp) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    if (entries.size < 2) return
    val preview = LocalInspectionMode.current
    val reveal = remember(entries) { Animatable(if (preview) 1f else 0f) }
    LaunchedEffect(entries) { reveal.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    var selected by remember(entries) { mutableStateOf<Int?>(null) }
    val dual = type == VitalType.BLOOD_PRESSURE
    val band = normalBand(type)
    val values = entries.flatMap { if (dual) listOf(it.value, it.value2) else listOf(it.value) } + listOfNotNull(band?.first, band?.second)
    val lo = values.min()
    val hi = values.max()
    val pad = ((hi - lo) * 0.12).coerceAtLeast(1.0)
    val minV = lo - pad
    val maxV = hi + pad
    val index = selected ?: entries.lastIndex
    val shown = entries[index]

    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(HealthRules.format(shown), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
            Spacer(Modifier.width(6.dp))
            Text("${type.unit} · ${s.shortDate(shown.day)}", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
        }
        Spacer(Modifier.height(10.dp))
        Canvas(
            Modifier.fillMaxWidth().height(height)
                .pointerInput(entries) {
                    detectTapGestures(onPress = { o ->
                        selected = ((o.x / size.width) * (entries.size - 1) + 0.5f).toInt().coerceIn(0, entries.lastIndex)
                        tryAwaitRelease()
                        selected = null
                    })
                }
                .pointerInput(entries) {
                    detectHorizontalDragGestures(onDragEnd = { selected = null }, onDragCancel = { selected = null }) { change, _ ->
                        selected = ((change.position.x / size.width) * (entries.size - 1) + 0.5f).toInt().coerceIn(0, entries.lastIndex)
                    }
                },
        ) {
            val w = size.width
            val h = size.height
            fun y(v: Double) = (h - ((v - minV) / (maxV - minV)) * h).toFloat()
            val step = w / (entries.size - 1)

            if (band != null) {
                drawRect(Color(0xFF10B981).copy(alpha = 0.10f), topLeft = Offset(0f, y(band.second)), size = Size(w, y(band.first) - y(band.second)))
                listOf(band.first, band.second).forEach { b ->
                    drawLine(Color(0xFF10B981).copy(alpha = 0.45f), Offset(0f, y(b)), Offset(w, y(b)), strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
                }
            }

            fun series(pick: (VitalEntry) -> Double): Path = Path().apply {
                entries.forEachIndexed { i, e ->
                    val x = i * step
                    val py = y(pick(e))
                    if (i == 0) moveTo(x, py) else {
                        val px = (i - 1) * step
                        val prev = y(pick(entries[i - 1]))
                        cubicTo((px + x) / 2, prev, (px + x) / 2, py, x, py)
                    }
                }
            }
            val main = series { it.value }
            clipRect(right = w * reveal.value) {
                val area = Path().apply {
                    addPath(main)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(area, Brush.verticalGradient(listOf(colors.accent.copy(alpha = 0.32f), Color.Transparent)))
                drawPath(main, Brush.horizontalGradient(listOf(colors.accent2, colors.accent)), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                if (dual) drawPath(series { it.value2 }, colors.accent3.copy(alpha = 0.8f), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f))))
            }
            val x = index * step
            drawLine(colors.textPrimary.copy(alpha = if (selected != null) 0.3f else 0f), Offset(x, 0f), Offset(x, h), strokeWidth = 1.5.dp.toPx())
            if (reveal.value >= 1f || selected != null) {
                drawCircle(colors.background, 8.dp.toPx(), Offset(x, y(shown.value)))
                drawCircle(colors.accent, 5.dp.toPx(), Offset(x, y(shown.value)))
                if (dual) {
                    drawCircle(colors.background, 7.dp.toPx(), Offset(x, y(shown.value2)))
                    drawCircle(colors.accent3, 4.dp.toPx(), Offset(x, y(shown.value2)))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(s.shortDate(entries.first().day), style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            Spacer(Modifier.weight(1f))
            Text(s.shortDate(entries.last().day), style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
        }
    }
}

/** Tiny trend line for vital cards. */
@Composable
fun Sparkline(values: List<Double>, color: Color, modifier: Modifier = Modifier) {
    if (values.size < 2) return
    Canvas(modifier) {
        val lo = values.min()
        val hi = values.max()
        val range = (hi - lo).takeIf { it > 0 } ?: 1.0
        val step = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * step
            val y = (size.height - ((v - lo) / range) * size.height).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        val last = values.last()
        drawCircle(color, 3.dp.toPx(), Offset(size.width, (size.height - ((last - lo) / range) * size.height).toFloat()))
    }
}
