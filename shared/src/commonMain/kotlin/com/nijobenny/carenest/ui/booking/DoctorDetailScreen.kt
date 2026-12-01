package com.nijobenny.carenest.ui.booking

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.data.SlotTakenException
import com.nijobenny.carenest.domain.Booking
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.domain.Money
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.Appointment
import com.nijobenny.carenest.model.ConsultType
import com.nijobenny.carenest.model.Doctor
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalNow
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.LocalToast
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.common.DateStrip
import com.nijobenny.carenest.ui.common.DoctorAvatar
import com.nijobenny.carenest.ui.common.RatingBadge
import com.nijobenny.carenest.ui.common.SlotGrid
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.BottomSheet
import com.nijobenny.carenest.ui.components.ChevronGlyph
import com.nijobenny.carenest.ui.components.Divider
import com.nijobenny.carenest.ui.components.EmptyView
import com.nijobenny.carenest.ui.components.FormField
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.GradientButton
import com.nijobenny.carenest.ui.components.HospitalGlyph
import com.nijobenny.carenest.ui.components.InfoRow
import com.nijobenny.carenest.ui.components.ScreenHeader
import com.nijobenny.carenest.ui.components.SectionTitle
import com.nijobenny.carenest.ui.components.ShieldGlyph
import com.nijobenny.carenest.ui.components.SkeletonList
import com.nijobenny.carenest.ui.components.StatTile
import com.nijobenny.carenest.ui.components.VideoGlyph
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.longDate
import com.nijobenny.carenest.ui.theme.LocalColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.ui.preview.PreviewIds

private enum class PayMethod { UPI, CARD, CLINIC }

@Composable
fun DoctorDetailScreen(doctorId: String, reschedule: Appointment?) {
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val s = LocalStrings.current
    val doctor by rememberFlow(doctorId) { repo.doctor(doctorId) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            if (reschedule != null) s.reschedule else s.bookAppointment,
            doctor?.hospitalName,
            onBack = { navigator.pop() },
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        val d = doctor
        if (d == null) SkeletonList() else DoctorBooking(d, reschedule)
    }
}

@Composable
private fun DoctorBooking(doctor: Doctor, reschedule: Appointment?) {
    val repo = LocalRepo.current
    val session = LocalSession.current
    val navigator = LocalNavigator.current
    val toast = LocalToast.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val scope = rememberCoroutineScope()
    val state by session.state.collectAsStateLifecycle()
    val user = state.user

    val firstOpenDay = remember(doctor.id) {
        (now.day until now.day + 14).firstOrNull { Booking.freeSlots(doctor, it, emptyList(), now).isNotEmpty() } ?: now.day
    }
    var day by remember { mutableIntStateOf(firstOpenDay) }
    var slot by remember { mutableStateOf<Int?>(null) }
    var type by remember { mutableStateOf(reschedule?.type ?: ConsultType.VIDEO) }
    var reason by remember { mutableStateOf("") }
    var showPay by remember { mutableStateOf(false) }
    var paying by remember { mutableStateOf(false) }
    var method by remember { mutableStateOf(PayMethod.UPI) }
    val taken by rememberFlow(doctor.id, day) { repo.observeTakenSlots(doctor.id, day) }
    val slots = Booking.freeSlots(doctor, day, taken.orEmpty(), now)
    val fee = if (type == ConsultType.VIDEO) doctor.videoFee else doctor.clinicFee
    val platformFee = Booking.platformFee(type == ConsultType.VIDEO)

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp)) {
            // Profile.
            GlassPanel(Modifier.fillMaxWidth().enterUp(0), shape = RoundedCornerShape(28.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DoctorAvatar(doctor, size = 76.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(doctor.name, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            Text("${doctor.specialty.emoji} ${s.label(doctor.specialty)}", style = MaterialTheme.typography.bodyMedium, color = colors.accent)
                            Text(doctor.qualification, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                            Spacer(Modifier.height(6.dp))
                            RatingBadge(doctor.rating, doctor.reviews)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("${doctor.patients / 1000}.${(doctor.patients % 1000) / 100}K+", s.patients)
                        StatTile("${doctor.experienceYears}+", s.yearsShort)
                        StatTile("${doctor.reviews}", s.reviews)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(doctor.about, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        doctor.languages.forEach { lang ->
                            Text(
                                lang,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(colors.surfaceHigh).padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            GlassPanel(Modifier.fillMaxWidth().enterUp(1).bounceClick { navigator.push(Route.HospitalDetail(doctor.hospitalId)) }, elevation = 8.dp) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(colors.accent.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                        HospitalGlyph(colors.accent, size = 20.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(doctor.hospitalName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(doctor.city, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    }
                    ChevronGlyph(colors.textMuted)
                }
            }

            if (!doctor.available) {
                Spacer(Modifier.height(20.dp))
                EmptyView("🌴", s.doctorAway, s.doctorAwayHint)
            } else {
                // Consultation type.
                Spacer(Modifier.height(20.dp))
                SectionTitle(s.consultationType)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TypeCard(ConsultType.VIDEO, doctor.videoFee, type == ConsultType.VIDEO, enabled = reschedule == null || reschedule.type == ConsultType.VIDEO, Modifier.weight(1f)) { type = ConsultType.VIDEO }
                    TypeCard(ConsultType.CLINIC, doctor.clinicFee, type == ConsultType.CLINIC, enabled = reschedule == null || reschedule.type == ConsultType.CLINIC, Modifier.weight(1f)) { type = ConsultType.CLINIC }
                }

                // Date & time.
                Spacer(Modifier.height(20.dp))
                SectionTitle(s.chooseDate)
                Spacer(Modifier.height(10.dp))
                DateStrip(now.day, 14, day, onSelect = { day = it; slot = null }, disabled = { Booking.freeSlots(doctor, it, emptyList(), now).isEmpty() })
                Spacer(Modifier.height(18.dp))
                SectionTitle(s.availableSlots.fmt(slots.size))
                Spacer(Modifier.height(10.dp))
                AnimatedContent(targetState = day, transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) }, label = "slots") { _ ->
                    if (slots.isEmpty()) {
                        Text(s.noSlots, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted, modifier = Modifier.padding(vertical = 12.dp))
                    } else {
                        Column {
                            val groups = listOf(
                                "🌅 " + s.morning to slots.filter { it < 12 * 60 },
                                "☀️ " + s.afternoon to slots.filter { it in (12 * 60) until (17 * 60) },
                                "🌙 " + s.evening to slots.filter { it >= 17 * 60 },
                            ).filter { it.second.isNotEmpty() }
                            groups.forEach { (title, list) ->
                                Text(title, style = MaterialTheme.typography.labelLarge, color = colors.textMuted, modifier = Modifier.padding(bottom = 8.dp, top = 4.dp))
                                SlotGrid(list, slot, onSelect = { slot = it })
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }
                if (reschedule == null) {
                    Spacer(Modifier.height(14.dp))
                    FormField(s.reasonForVisit, reason, { reason = it }, placeholder = s.reasonPlaceholder, singleLine = false)
                }
            }
            Spacer(Modifier.height(130.dp))
        }

        // Sticky action bar.
        if (doctor.available) {
            GlassPanel(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(14.dp),
                shape = RoundedCornerShape(26.dp),
                elevation = 26.dp,
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(start = 6.dp)) {
                        Text(Money.rupees(fee + platformFee), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        Text(
                            slot?.let { "${s.longDate(day)} · ${Dates.time12(it)}" } ?: s.pickSlot,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                            maxLines = 1,
                        )
                    }
                    GradientButton(
                        if (reschedule != null) s.confirmNewTime else s.continueText,
                        enabled = slot != null && user != null,
                        onClick = {
                            val chosen = slot ?: return@GradientButton
                            if (reschedule != null) {
                                scope.launch {
                                    try {
                                        repo.reschedule(reschedule, day, chosen)
                                        toast.success(s.rescheduled)
                                        navigator.pop()
                                    } catch (e: SlotTakenException) {
                                        toast.error(s.slotTaken)
                                        slot = null
                                    }
                                }
                            } else {
                                method = if (type == ConsultType.VIDEO) PayMethod.UPI else PayMethod.CLINIC
                                showPay = true
                            }
                        },
                        modifier = Modifier.width(170.dp),
                    )
                }
            }
        }

        BottomSheet(visible = showPay, onDismiss = { if (!paying) showPay = false }) {
            Text(s.confirmAndPay, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Spacer(Modifier.height(12.dp))
            InfoRow(s.doctor, doctor.name)
            InfoRow(s.dateTime, slot?.let { "${s.longDate(day)}, ${Dates.time12(it)}" } ?: "")
            InfoRow(s.consultationType, s.label(type))
            Divider()
            InfoRow(s.consultationFee, Money.rupees(fee))
            if (platformFee > 0) InfoRow(s.platformFee, Money.rupees(platformFee))
            InfoRow(s.total, Money.rupees(fee + platformFee), bold = true)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PayOption("📱", "UPI", method == PayMethod.UPI, Modifier.weight(1f)) { method = PayMethod.UPI }
                PayOption("💳", s.card, method == PayMethod.CARD, Modifier.weight(1f)) { method = PayMethod.CARD }
                if (type == ConsultType.CLINIC) PayOption("🏥", s.payAtClinic, method == PayMethod.CLINIC, Modifier.weight(1f)) { method = PayMethod.CLINIC }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShieldGlyph(colors.textMuted, size = 14.dp)
                Spacer(Modifier.width(6.dp))
                Text(s.demoPaymentNote, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            }
            Spacer(Modifier.height(14.dp))
            if (paying) {
                PayingIndicator()
            } else {
                GradientButton(
                    if (method == PayMethod.CLINIC) s.confirmBooking else s.payAmount.fmt(Money.rupees(fee + platformFee)),
                    onClick = {
                        val chosen = slot ?: return@GradientButton
                        val u = user ?: return@GradientButton
                        paying = true
                        scope.launch {
                            if (method != PayMethod.CLINIC) delay(1400)
                            try {
                                val booked = repo.book(
                                    Appointment(
                                        patientUid = u.uid,
                                        patientName = u.name,
                                        patientAge = if (u.birthYear > 0) Dates.civil(now.day).year - u.birthYear else 0,
                                        patientGender = u.gender,
                                        patientPhone = u.phone,
                                        doctorId = doctor.id,
                                        doctorName = doctor.name,
                                        specialty = doctor.specialty,
                                        hospitalId = doctor.hospitalId,
                                        hospitalName = doctor.hospitalName,
                                        day = day,
                                        minute = chosen,
                                        type = type,
                                        reason = reason.trim(),
                                        fee = fee + platformFee,
                                        paid = method != PayMethod.CLINIC,
                                        payment = when (method) {
                                            PayMethod.UPI -> "UPI"
                                            PayMethod.CARD -> "Card"
                                            PayMethod.CLINIC -> "Pay at clinic"
                                        },
                                    ),
                                )
                                showPay = false
                                navigator.replace(Route.BookingDone(booked.id))
                            } catch (e: SlotTakenException) {
                                toast.error(s.slotTaken)
                                showPay = false
                                slot = null
                            } catch (e: Throwable) {
                                toast.error(s.errUnknown)
                            } finally {
                                paying = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun TypeCard(type: ConsultType, fee: Int, selected: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    val border by animateColorAsState(if (selected) colors.accent else Color.Transparent, tween(200), label = "typeBorder")
    GlassPanel(
        modifier.graphicsLayer { alpha = if (enabled) 1f else 0.4f }.border(2.dp, border, RoundedCornerShape(22.dp)).bounceClick(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        elevation = if (selected) 14.dp else 6.dp,
    ) {
        Column(Modifier.padding(14.dp)) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(if (selected) colors.accent else colors.surfaceHigh), contentAlignment = Alignment.Center) {
                if (type == ConsultType.VIDEO) VideoGlyph(if (selected) Color.White else colors.textMuted, size = 18.dp)
                else HospitalGlyph(if (selected) Color.White else colors.textMuted, size = 18.dp)
            }
            Spacer(Modifier.height(10.dp))
            Text(s.label(type), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(Money.rupees(fee), style = MaterialTheme.typography.labelLarge, color = colors.accent)
        }
    }
}

@Composable
private fun PayOption(emoji: String, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalColors.current
    val bg by animateColorAsState(if (selected) colors.accent.copy(alpha = 0.16f) else colors.surfaceHigh, tween(200), label = "payBg")
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(bg)
            .border(1.5.dp, if (selected) colors.accent else Color.Transparent, RoundedCornerShape(16.dp))
            .bounceClick(onClick = onClick).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(emoji, fontSize = 20.sp)
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary, maxLines = 1, textAlign = TextAlign.Center)
    }
}

/** Three dots that bounce while the (demo) payment is processed. */
@Composable
private fun PayingIndicator() {
    val colors = LocalColors.current
    val s = LocalStrings.current
    val transition = rememberInfiniteTransition(label = "paying")
    val t by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "dots")
    Row(
        Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(18.dp)).background(colors.surfaceHigh),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { i ->
            val phase = ((t + i * 0.2f) % 1f)
            val lift = if (phase < 0.5f) phase * 2 else (1 - phase) * 2
            Box(Modifier.padding(horizontal = 4.dp).graphicsLayer { translationY = -lift * 10f }.size(10.dp).clip(CircleShape).background(colors.accent))
        }
        Spacer(Modifier.width(12.dp))
        Text(s.processingPayment, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun DoctorDetailPreview() {
    PreviewHost(Role.PATIENT) { DoctorDetailScreen(PreviewIds.DOCTOR, reschedule = null) }
}
