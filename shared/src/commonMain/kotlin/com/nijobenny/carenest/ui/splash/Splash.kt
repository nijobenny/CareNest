package com.nijobenny.carenest.ui.splash

import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.ui.components.CareNestLogo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost

/** Logo springs in, the heartbeat draws itself, the heart beats twice with ripples, then the name fades up. */
@Composable
fun SplashIntro(onFinished: () -> Unit) {
    val s = LocalStrings.current
    // In a preview the intro is shown fully drawn.
    val done = if (LocalInspectionMode.current) 1f else 0f
    val scale = remember { Animatable(if (done == 1f) 1f else 0.4f) }
    val alpha = remember { Animatable(done) }
    val pulse = remember { Animatable(done) }
    val beat = remember { Animatable(1f) }
    val text = remember { Animatable(done) }
    val transition = rememberInfiniteTransition(label = "splash")
    val ripple by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "ripple")

    LaunchedEffect(Unit) {
        launch { alpha.animateTo(1f, tween(350)) }
        launch { scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow)) }
        delay(300)
        pulse.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        repeat(2) {
            beat.animateTo(1.12f, tween(120))
            beat.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
        }
        text.animateTo(1f, tween(450))
        delay(500)
        onFinished()
    }

    Box(
        Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF2A0A18), Color(0xFF120A0E), Color(0xFF3B0A1E)))),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2 - 40.dp.toPx())
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFE11D48).copy(alpha = 0.45f), Color.Transparent), center = c, radius = size.width * 0.7f),
                radius = size.width * 0.7f,
                center = c,
            )
            repeat(3) { i ->
                val t = (ripple + i / 3f) % 1f
                drawCircle(Color(0xFFFB7185).copy(alpha = (1f - t) * 0.35f * alpha.value), radius = 70.dp.toPx() + t * 160.dp.toPx(), center = c, style = Stroke(2.dp.toPx()))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CareNestLogo(
                Modifier.size(120.dp).graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                },
                progress = pulse.value,
                beat = beat.value,
            )
            Spacer(Modifier.height(26.dp))
            Text(
                "CareNest",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.graphicsLayer { this.alpha = text.value; translationY = (1f - text.value) * 30f },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                s.tagline,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { this.alpha = text.value; translationY = (1f - text.value) * 40f },
            )
        }
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun SplashPreview() {
    PreviewHost(role = null) { SplashIntro(onFinished = {}) }
}
