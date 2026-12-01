package com.nijobenny.carenest.ui.appointments

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.domain.Booking
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.domain.Money
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.Appointment
import com.nijobenny.carenest.model.AppointmentStatus
import com.nijobenny.carenest.model.ConsultType
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalNow
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.LocalToast
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.color
import com.nijobenny.carenest.ui.common.PatientAvatar
import com.nijobenny.carenest.ui.common.StatusPill
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.ChatGlyph
import com.nijobenny.carenest.ui.components.ConfirmDialog
import com.nijobenny.carenest.ui.components.Divider
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.GradientButton
import com.nijobenny.carenest.ui.components.InfoRow
import com.nijobenny.carenest.ui.components.ScreenHeader
import com.nijobenny.carenest.ui.components.SectionTitle
import com.nijobenny.carenest.ui.components.SkeletonList
import com.nijobenny.carenest.ui.components.SoftButton
import com.nijobenny.carenest.ui.components.StarGlyph
import com.nijobenny.carenest.ui.components.VideoGlyph
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.components.pulse
import com.nijobenny.carenest.ui.longDate
import com.nijobenny.carenest.ui.theme.Feedback
import com.nijobenny.carenest.ui.theme.LocalColors
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.ui.preview.PreviewIds

/** One appointment, with actions that depend on who is looking (patient, doctor or admin). */
@Composable
fun AppointmentDetailScreen(id: String) {
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val s = LocalStrings.current
    val appointment by rememberFlow(id) { repo.appointment(id) }
    val a = appointment
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            s.appointment,
            a?.let { "${s.longDate(it.day)} · ${Dates.time12(it.minute)}" },
            onBack = { navigator.pop() },
            modifier = Modifier.padding(horizontal = 20.dp),
            trailing = { if (a != null) StatusPill(a.status) },
        )
        if (a == null) SkeletonList() else Detail(a)
    }
}

@Composable
private fun Detail(a: Appointment) {
    val repo = LocalRepo.current
    val session = LocalSession.current
    val navigator = LocalNavigator.current
    val toast = LocalToast.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val state by session.state.collectAsStateLifecycle()
    val role = state.user?.role ?: Role.PATIENT
    var confirmCancel by remember { mutableStateOf(false) }

    fun update(change: Appointment, message: String) {
        scope.launch {
            repo.updateAppointment(change)
            toast.success(message)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            // Who.
            GlassPanel(Modifier.fillMaxWidth().enterUp(0), shape = RoundedCornerShape(28.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (role == Role.PATIENT) {
                            Box(Modifier.size(58.dp).clip(RoundedCornerShape(18.dp)).background(colors.accent.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                Text(a.specialty.emoji, fontSize = 28.sp)
                            }
                        } else {
                            PatientAvatar(a.patientName, 58.dp)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (role == Role.PATIENT) a.doctorName else a.patientName, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            Text(
                                if (role == Role.PATIENT) "${s.label(a.specialty)} · ${a.hospitalName}"
                                else listOfNotNull(
                                    if (a.patientAge > 0) "${a.patientAge} ${s.yearsShort}" else null,
                                    when (a.patientGender) { "F" -> s.female; "M" -> s.male; else -> null },
                                    a.patientPhone.ifBlank { null },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                            )
                        }
                    }
                    if (role != Role.PATIENT && a.patientPhone.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        SoftButton("📞 " + s.callPatient, onClick = { uri.openUri("tel:" + a.patientPhone.filter { it.isDigit() || it == '+' }) }, modifier = Modifier.fillMaxWidth())
                    }
                    Divider()
                    InfoRow(s.dateTime, "${s.longDate(a.day)}, ${Dates.time12(a.minute)}")
                    InfoRow(s.consultationType, s.label(a.type))
                    InfoRow(s.tokenNumber, "#${a.token}", bold = true)
                    if (role == Role.PATIENT) InfoRow(s.hospital, a.hospitalName)
                    InfoRow(if (a.paid) s.paid else s.toPay, "${Money.rupees(a.fee)} · ${a.payment}", valueColor = if (a.paid) Feedback.Success else null)
                    if (a.reason.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(s.reasonForVisit.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        Spacer(Modifier.height(4.dp))
                        Text(a.reason, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    }
                }
            }

            // Progress.
            Spacer(Modifier.height(16.dp))
            SectionTitle(s.progress)
            Spacer(Modifier.height(10.dp))
            Timeline(a)

            // Actions.
            Spacer(Modifier.height(18.dp))
            val active = a.status !in setOf(AppointmentStatus.CANCELLED, AppointmentStatus.COMPLETED, AppointmentStatus.NO_SHOW)
            val joinable = a.type == ConsultType.VIDEO && active && (Booking.canJoin(a, now) || role != Role.PATIENT)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (joinable) {
                    GradientButton(
                        if (role == Role.PATIENT) s.joinCall else s.startVideoCall,
                        onClick = { navigator.push(Route.ConsultRoom(a.id)) },
                        modifier = Modifier.fillMaxWidth().pulse(amount = 0.03f),
                        leading = { VideoGlyph(Color.White, size = 18.dp) },
                    )
                } else if (a.type == ConsultType.VIDEO && active && role == Role.PATIENT) {
                    Text(s.joinOpensSoon, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp))
                }
                if (a.status != AppointmentStatus.CANCELLED) {
                    SoftButton(
                        if (role == Role.PATIENT) s.messageDoctor else s.messagePatient,
                        onClick = { navigator.push(Route.Chat(a.id)) },
                        modifier = Modifier.fillMaxWidth(),
                        leading = { ChatGlyph(colors.textPrimary, filled = false, size = 18.dp) },
                    )
                }
                if (a.prescriptionId.isNotBlank()) {
                    GradientButton("📝 " + s.viewPrescription, onClick = { navigator.push(Route.PrescriptionDetail(a.prescriptionId)) }, modifier = Modifier.fillMaxWidth())
                }

                when (role) {
                    Role.PATIENT -> {
                        if (Booking.canCancel(a, now)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SoftButton(s.reschedule, onClick = { navigator.push(Route.DoctorDetail(a.doctorId, a)) }, modifier = Modifier.weight(1f))
                                SoftButton(s.cancel, onClick = { confirmCancel = true }, modifier = Modifier.weight(1f))
                            }
                        }
                        if (a.status == AppointmentStatus.COMPLETED) RateVisit(a)
                    }
                    Role.DOCTOR, Role.ADMIN -> {
                        if (active) {
                            if (a.status == AppointmentStatus.BOOKED) {
                                GradientButton("✅ " + s.checkIn, onClick = { update(a.copy(status = AppointmentStatus.CHECKED_IN), s.checkedInToast) }, modifier = Modifier.fillMaxWidth())
                            }
                            if (role == Role.DOCTOR) {
                                if (a.status != AppointmentStatus.IN_CONSULT) {
                                    SoftButton("🩺 " + s.startConsult, onClick = { update(a.copy(status = AppointmentStatus.IN_CONSULT), s.consultStarted) }, modifier = Modifier.fillMaxWidth())
                                }
                                GradientButton("📝 " + s.writePrescription, onClick = { navigator.push(Route.WritePrescription(a.id)) }, modifier = Modifier.fillMaxWidth())
                            }
                            if (!a.paid) {
                                SoftButton("💰 " + s.markPaid, onClick = { update(a.copy(paid = true, payment = if (a.payment.isBlank() || a.payment == "Pay at clinic") "Cash" else a.payment), s.markedPaid) }, modifier = Modifier.fillMaxWidth())
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SoftButton(s.stNoShow, onClick = { update(a.copy(status = AppointmentStatus.NO_SHOW), s.markedNoShow) }, modifier = Modifier.weight(1f))
                                SoftButton(s.cancel, onClick = { confirmCancel = true }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(40.dp))
            Spacer(Modifier.navigationBarsPadding())
        }

        ConfirmDialog(
            visible = confirmCancel,
            emoji = "🗓️",
            title = s.cancelTitle,
            message = s.cancelMessage,
            confirmText = s.cancelAppointment,
            destructive = true,
            onConfirm = {
                confirmCancel = false
                update(a.copy(status = AppointmentStatus.CANCELLED), s.cancelledToast)
            },
            onDismiss = { confirmCancel = false },
        )
    }
}

/** Booked → Checked in → In consultation → Completed, with the current step glowing. */
@Composable
private fun Timeline(a: Appointment) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    val steps = listOf(AppointmentStatus.BOOKED, AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_CONSULT, AppointmentStatus.COMPLETED)
    val stopped = a.status == AppointmentStatus.CANCELLED || a.status == AppointmentStatus.NO_SHOW
    val reached = if (stopped) 0 else steps.indexOf(a.status).coerceAtLeast(0)
    GlassPanel(Modifier.fillMaxWidth().enterUp(1), elevation = 8.dp) {
        Column(Modifier.padding(16.dp)) {
            steps.forEachIndexed { i, step ->
                val done = i <= reached && !stopped
                val fill by animateFloatAsState(if (done) 1f else 0f, tween(500, delayMillis = i * 150), label = "step$i")
                Row(verticalAlignment = Alignment.Top) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(22.dp).then(if (i == reached && !stopped && a.status != AppointmentStatus.COMPLETED) Modifier.pulse() else Modifier)
                                .clip(CircleShape).background(if (done) step.color() else colors.surfaceHigh),
                            contentAlignment = Alignment.Center,
                        ) { if (done) Text("✓", color = Color.White, style = MaterialTheme.typography.labelMedium) }
                        if (i < steps.lastIndex) {
                            Box(Modifier.width(3.dp).height(26.dp).background(colors.surfaceHigh)) {
                                Box(Modifier.width(3.dp).fillMaxHeight(if (i < reached && !stopped) fill else 0f).background(step.color()))
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        s.label(step),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (done) colors.textPrimary else colors.textMuted,
                        modifier = Modifier.padding(top = 1.dp),
                    )
                }
            }
            if (stopped) {
                Spacer(Modifier.height(6.dp))
                Text("⛔ " + s.label(a.status), style = MaterialTheme.typography.titleMedium, color = a.status.color())
            }
        }
    }
}

@Composable
private fun RateVisit(a: Appointment) {
    val repo = LocalRepo.current
    val toast = LocalToast.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    GlassPanel(Modifier.fillMaxWidth(), elevation = 8.dp) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (a.rating == 0) s.rateVisit else s.thanksForRating, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..5).forEach { star ->
                    val scale by animateFloatAsState(if (star <= a.rating) 1.15f else 1f, label = "star$star")
                    Box(Modifier.bounceClick {
                        scope.launch {
                            repo.updateAppointment(a.copy(rating = star))
                            toast.success(s.thanksForRating)
                        }
                    }) {
                        StarGlyph(if (star <= a.rating) Color(0xFFF59E0B) else colors.textMuted.copy(alpha = 0.4f), filled = star <= a.rating, size = (30 * scale).dp)
                    }
                }
            }
        }
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun AppointmentDetailPatientPreview() {
    PreviewHost(Role.PATIENT) { AppointmentDetailScreen(PreviewIds.VIDEO_NOW) }
}

@Preview
@Composable
private fun AppointmentDetailDoctorPreview() {
    PreviewHost(Role.DOCTOR) { AppointmentDetailScreen(PreviewIds.QUEUE_FIRST.replace("0", "3")) }
}
