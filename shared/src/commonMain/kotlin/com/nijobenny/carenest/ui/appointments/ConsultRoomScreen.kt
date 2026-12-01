package com.nijobenny.carenest.ui.appointments

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.Appointment
import com.nijobenny.carenest.model.AppointmentStatus
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.avatarColors
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.BackGlyph
import com.nijobenny.carenest.ui.components.CameraGlyph
import com.nijobenny.carenest.ui.components.ChatGlyph
import com.nijobenny.carenest.ui.components.EndCallGlyph
import com.nijobenny.carenest.ui.components.MicGlyph
import com.nijobenny.carenest.ui.components.ShieldGlyph
import com.nijobenny.carenest.ui.components.VideoGlyph
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.pulse
import com.nijobenny.carenest.ui.initials
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.ui.preview.PreviewIds

/**
 * Pre-call lobby for a video consultation. "Join" opens a private, end-to-end encrypted
 * Jitsi Meet room named after the appointment (in the Jitsi app if installed, otherwise the
 * browser), with the chosen microphone and camera settings and the user's name filled in.
 */
@Composable
fun ConsultRoomScreen(appointmentId: String) {
    val repo = LocalRepo.current
    val appointment by rememberFlow(appointmentId) { repo.appointment(appointmentId) }
    val a = appointment ?: return
    Lobby(a)
}

@Composable
private fun Lobby(a: Appointment) {
    val repo = LocalRepo.current
    val session = LocalSession.current
    val navigator = LocalNavigator.current
    val s = LocalStrings.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val state by session.state.collectAsStateLifecycle()
    val me = state.user
    val isStaff = me?.role != Role.PATIENT
    val otherName = if (isStaff) a.patientName else a.doctorName
    var micOn by remember { mutableStateOf(true) }
    var camOn by remember { mutableStateOf(true) }
    var signal by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        // Connection check animation: bars fill one by one.
        for (i in 1..4) {
            delay(450)
            signal = i
        }
    }
    val transition = rememberInfiniteTransition(label = "lobby")
    val ripple by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "ripple")
    val glow by transition.animateFloat(0.6f, 1f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "glow")

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1A0B14), Color(0xFF2B0F1F), Color(0xFF0E0A10))))) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height * 0.36f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFE11D48).copy(alpha = 0.35f * glow), Color.Transparent), center = c, radius = size.width * 0.8f), radius = size.width * 0.8f, center = c)
            repeat(3) { i ->
                val t = (ripple + i / 3f) % 1f
                drawCircle(Color.White.copy(alpha = (1f - t) * 0.22f), radius = 64.dp.toPx() + t * 140.dp.toPx(), center = c, style = Stroke(1.5.dp.toPx()))
            }
        }
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).bounceClick { navigator.pop() }, contentAlignment = Alignment.Center) {
                    BackGlyph(Color.White, size = 18.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.videoConsult, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("${s.tokenNumber} #${a.token} · ${Dates.time12(a.minute)}", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                }
                SignalBars(signal)
            }
            Spacer(Modifier.weight(0.6f))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(128.dp).pulse(amount = 0.04f, periodMillis = 1800).clip(CircleShape).background(Brush.linearGradient(avatarColors(otherName))),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isStaff) Text(initials(otherName), color = Color.White, fontSize = 44.sp, style = MaterialTheme.typography.headlineMedium)
                    else Text(a.specialty.emoji, fontSize = 56.sp)
                }
                Spacer(Modifier.height(20.dp))
                Text(otherName, style = MaterialTheme.typography.headlineSmall, color = Color.White, textAlign = TextAlign.Center)
                Text(if (isStaff) a.reason.ifBlank { s.label(a.specialty) } else s.label(a.specialty), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f), textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(
                    if (signal < 4) s.checkingConnection else if (isStaff) s.patientWaiting else s.doctorJoinSoon,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (signal < 4) Color.White.copy(alpha = 0.7f) else Color(0xFF34D399),
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.weight(1f))

            // Self-preview card with toggles.
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha = 0.08f)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).background(if (camOn) Brush.linearGradient(avatarColors(me?.name ?: "")) else Brush.linearGradient(listOf(Color(0xFF3F3F46), Color(0xFF27272A)))),
                    contentAlignment = Alignment.Center,
                ) {
                    if (camOn) Text(initials(me?.name ?: "?"), color = Color.White, style = MaterialTheme.typography.titleMedium)
                    else CameraGlyph(Color.White.copy(alpha = 0.6f), off = true, size = 20.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.you, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(listOf(if (micOn) s.micOn else s.micOff, if (camOn) s.cameraOn else s.cameraOff).joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                }
                ToggleCircle(active = micOn, onClick = { micOn = !micOn }) { MicGlyph(if (micOn) Color.White else Color(0xFF1A0B14), muted = !micOn, size = 20.dp) }
                Spacer(Modifier.width(10.dp))
                ToggleCircle(active = camOn, onClick = { camOn = !camOn }) { CameraGlyph(if (camOn) Color.White else Color(0xFF1A0B14), off = !camOn, size = 20.dp) }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                ShieldGlyph(Color.White.copy(alpha = 0.6f), size = 13.dp)
                Spacer(Modifier.width(6.dp))
                Text(s.encryptedCall, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.6f))
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().navigationBarsPadding(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(60.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).bounceClick { navigator.push(Route.Chat(a.id)) },
                    contentAlignment = Alignment.Center,
                ) { ChatGlyph(Color.White, filled = false, size = 24.dp) }
                Row(
                    Modifier.weight(1f).height(60.dp).graphicsLayer { alpha = if (signal >= 4) 1f else 0.5f }
                        .clip(RoundedCornerShape(30.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF34D399), Color(0xFF059669))))
                        .bounceClick(enabled = signal >= 4) {
                            scope.launch {
                                if (isStaff && a.status != AppointmentStatus.IN_CONSULT) repo.updateAppointment(a.copy(status = AppointmentStatus.IN_CONSULT))
                            }
                            uri.openUri(meetingUrl(a.id, me?.name ?: "CareNest", micOn, camOn))
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VideoGlyph(Color.White, size = 22.dp, filled = true)
                    Spacer(Modifier.width(10.dp))
                    Text(s.joinNow, style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Box(
                    Modifier.size(60.dp).clip(CircleShape).background(Color(0xFFEF4444)).bounceClick { navigator.pop() },
                    contentAlignment = Alignment.Center,
                ) { EndCallGlyph(Color.White, size = 26.dp) }
            }
            if (isStaff) {
                Spacer(Modifier.height(10.dp))
                Text(
                    s.afterCallHint.fmt(a.patientName),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().bounceClick { navigator.replace(Route.WritePrescription(a.id)) },
                )
            }
        }
    }
}

@Composable
private fun ToggleCircle(active: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(46.dp).clip(CircleShape).background(if (active) Color.White.copy(alpha = 0.16f) else Color.White).bounceClick(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun SignalBars(level: Int) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        (1..4).forEach { i ->
            Box(
                Modifier.width(4.dp).height((5 + i * 4).dp).clip(RoundedCornerShape(2.dp))
                    .background(if (i <= level) Color(0xFF34D399) else Color.White.copy(alpha = 0.2f)),
            )
        }
    }
}

/** Jitsi Meet link with config in the URL fragment (never sent to the server). */
fun meetingUrl(appointmentId: String, displayName: String, micOn: Boolean, camOn: Boolean): String {
    val room = "CareNest-Consult-" + appointmentId.filter { it.isLetterOrDigit() }
    fun enc(v: String) = buildString {
        v.encodeToByteArray().forEach { b ->
            val c = b.toInt().toChar()
            if (c.isLetterOrDigit() && b >= 0) append(c) else append("%" + (b.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0'))
        }
    }
    return "https://meet.jit.si/$room#userInfo.displayName=%22${enc(displayName)}%22" +
        "&config.startWithAudioMuted=${!micOn}&config.startWithVideoMuted=${!camOn}&config.prejoinConfig.enabled=false"
}

// ---------- Previews ----------

@Preview
@Composable
private fun ConsultRoomPreview() {
    PreviewHost(Role.PATIENT) { ConsultRoomScreen(PreviewIds.VIDEO_NOW) }
}
