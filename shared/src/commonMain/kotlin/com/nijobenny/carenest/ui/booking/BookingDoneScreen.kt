package com.nijobenny.carenest.ui.booking

import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.domain.Money
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.ConfettiBurst
import com.nijobenny.carenest.ui.components.Divider
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.GradientButton
import com.nijobenny.carenest.ui.components.InfoRow
import com.nijobenny.carenest.ui.components.SoftButton
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.longDate
import com.nijobenny.carenest.ui.theme.LocalColors
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.ui.preview.PreviewIds

/** Animated tick, confetti and a ticket-style summary. */
@Composable
fun BookingDoneScreen(appointmentId: String) {
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val appointment by rememberFlow(appointmentId) { repo.appointment(appointmentId) }
    val preview = LocalInspectionMode.current
    val circle = remember { Animatable(if (preview) 1f else 0f) }
    val tick = remember { Animatable(if (preview) 1f else 0f) }
    var confetti by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        launch { circle.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow)) }
        tick.animateTo(1f, tween(500, delayMillis = 250, easing = FastOutSlowInEasing))
        confetti = 1
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(40.dp))
            Canvas(Modifier.size(120.dp).graphicsLayer { scaleX = circle.value; scaleY = circle.value }) {
                drawCircle(Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF059669))))
                drawCircle(Color.White.copy(alpha = 0.18f), radius = size.minDimension * 0.42f)
                val path = Path().apply {
                    moveTo(size.width * 0.28f, size.height * 0.52f)
                    lineTo(size.width * 0.44f, size.height * 0.67f)
                    lineTo(size.width * 0.73f, size.height * 0.37f)
                }
                val measure = androidx.compose.ui.graphics.PathMeasure().apply { setPath(path, false) }
                val partial = Path()
                measure.getSegment(0f, measure.length * tick.value, partial, true)
                drawPath(partial, Color.White, style = Stroke(width = size.minDimension * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            Spacer(Modifier.height(22.dp))
            Text(s.bookingConfirmed, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.enterUp(1))
            Spacer(Modifier.height(6.dp))
            Text(s.bookingConfirmedHint, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted, textAlign = TextAlign.Center, modifier = Modifier.enterUp(2))
            Spacer(Modifier.height(24.dp))
            val a = appointment
            if (a != null) {
                GlassPanel(Modifier.fillMaxWidth().enterUp(3), shape = RoundedCornerShape(26.dp)) {
                    Column(Modifier.padding(18.dp)) {
                        Text(a.doctorName, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        Text("${a.specialty.emoji} ${s.label(a.specialty)} · ${a.hospitalName}", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        Divider()
                        InfoRow(s.dateTime, "${s.longDate(a.day)}, ${Dates.time12(a.minute)}")
                        InfoRow(s.consultationType, s.label(a.type))
                        InfoRow(s.tokenNumber, "#${a.token}", bold = true)
                        InfoRow(if (a.paid) s.paid else s.toPay, "${Money.rupees(a.fee)} · ${a.payment}")
                        InfoRow(s.bookingId, a.id.take(8).uppercase())
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            GradientButton(s.viewAppointment, onClick = { navigator.replace(Route.AppointmentDetail(appointmentId)) }, modifier = Modifier.fillMaxWidth().enterUp(4))
            Spacer(Modifier.height(10.dp))
            SoftButton(s.done, onClick = { navigator.clear() }, modifier = Modifier.fillMaxWidth().enterUp(5))
            Spacer(Modifier.navigationBarsPadding())
        }
        ConfettiBurst(confetti)
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun BookingDonePreview() {
    PreviewHost(Role.PATIENT) { BookingDoneScreen(PreviewIds.FOLLOW_UP) }
}
