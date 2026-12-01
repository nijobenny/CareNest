package com.nijobenny.carenest.ui.patient

import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.domain.Booking
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.domain.HealthRules
import com.nijobenny.carenest.domain.LocalMoment
import com.nijobenny.carenest.domain.Schedule
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.ConsultType
import com.nijobenny.carenest.model.DoseStatus
import com.nijobenny.carenest.model.Specialty
import com.nijobenny.carenest.model.VitalType
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalNow
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.LocalToast
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.color
import com.nijobenny.carenest.ui.common.DoctorCard
import com.nijobenny.carenest.ui.common.SpecialtyTile
import com.nijobenny.carenest.ui.common.TabPage
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.ProgressRing
import com.nijobenny.carenest.ui.components.SectionTitle
import com.nijobenny.carenest.ui.components.Shimmer
import com.nijobenny.carenest.ui.components.SirenGlyph
import com.nijobenny.carenest.ui.components.VideoGlyph
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.components.floating
import com.nijobenny.carenest.ui.components.pulse
import com.nijobenny.carenest.ui.countdown
import com.nijobenny.carenest.ui.greetingFor
import com.nijobenny.carenest.ui.medicineColor
import com.nijobenny.carenest.ui.relativeDay
import com.nijobenny.carenest.ui.theme.LocalColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.i18n.AppLanguage

@Composable
fun HomeScreen(onOpenTab: (Int) -> Unit) {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val toast = LocalToast.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val scope = rememberCoroutineScope()
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val appointments by rememberFlow(user.uid) { repo.patientAppointments(user.uid) }
    val medicines by rememberFlow(user.uid) { repo.medicines(user.uid) }
    val logs by rememberFlow(user.uid) { repo.doseLogs(user.uid) }
    val vitals by rememberFlow(user.uid) { repo.vitals(user.uid) }
    val doctors by rememberFlow { repo.doctors() }

    TabPage(
        title = s.greetingFor(now.minute),
        subtitle = user.name.substringBefore(' ') + " 👋",
        trailing = { SosButton { navigator.push(Route.Emergency) } },
    ) {
        // Next appointment.
        item(key = "next") {
            val next = appointments?.firstOrNull { Booking.isUpcoming(it, now) }
            when {
                appointments == null -> Shimmer(Modifier.fillMaxWidth().height(170.dp), RoundedCornerShape(28.dp))
                next != null -> NextVisitCard(next)
                else -> BookCta { onOpenTab(1) }
            }
        }

        // Today's medicines.
        item(key = "meds") {
            val meds = medicines
            val doses = if (meds != null) Schedule.dosesFor(now.day, meds, logs.orEmpty()) else emptyList()
            if (meds == null) {
                Shimmer(Modifier.fillMaxWidth().height(120.dp), RoundedCornerShape(24.dp))
            } else if (doses.isNotEmpty()) {
                val taken = doses.count { it.log?.status == DoseStatus.TAKEN }
                val nextDose = doses.firstOrNull { it.log == null && it.minute >= now.minute - 60 } ?: doses.firstOrNull { it.log == null }
                GlassPanel(Modifier.fillMaxWidth().enterUp(1).bounceClick { onOpenTab(3) }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(taken / doses.size.toFloat(), size = 74.dp, stroke = 9.dp) {
                            Text("$taken/${doses.size}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.todaysMedicines, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            if (nextDose != null) {
                                Text(
                                    s.nextDose.fmt(nextDose.medicine.name, Dates.time12(nextDose.minute)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted,
                                    maxLines = 2,
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    Modifier.clip(RoundedCornerShape(50)).background(medicineColor(nextDose.medicine.color))
                                        .bounceClick {
                                            scope.launch {
                                                repo.logDose(user.uid, nextDose.medicine, now.day, nextDose.minute, DoseStatus.TAKEN)
                                                toast.success(s.doseTaken.fmt(nextDose.medicine.name))
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("✓ " + s.markTaken, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            } else {
                                Text(s.allDosesDone, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF10B981))
                            }
                        }
                    }
                }
            }
        }

        // Vitals snapshot.
        item(key = "vitals") {
            Column(Modifier.enterUp(2)) {
                SectionTitle(s.yourVitals, action = s.seeAll, onAction = { onOpenTab(3) })
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(listOf(VitalType.BLOOD_PRESSURE, VitalType.SUGAR, VitalType.HEART_RATE, VitalType.SPO2, VitalType.WEIGHT)) { type ->
                        val latest = vitals?.lastOrNull { it.type == type }
                        val level = latest?.let { HealthRules.level(it, user.heightCm) }
                        GlassPanel(Modifier.width(132.dp).bounceClick { navigator.push(Route.VitalDetail(type)) }, elevation = 8.dp, shape = RoundedCornerShape(22.dp)) {
                            Column(Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(type.emoji, fontSize = 18.sp)
                                    Spacer(Modifier.weight(1f))
                                    if (level != null) Box(Modifier.size(9.dp).clip(CircleShape).background(level.color()))
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(latest?.let { HealthRules.format(it) } ?: "—", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary, maxLines = 1)
                                Text(type.unit, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                                Spacer(Modifier.height(4.dp))
                                Text(s.label(type), style = MaterialTheme.typography.labelMedium, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // Specialties.
        item(key = "specialties") {
            Column(Modifier.enterUp(3)) {
                SectionTitle(s.findBySpecialty, action = s.seeAll, onAction = { onOpenTab(1) })
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(end = 8.dp)) {
                    items(Specialty.entries) { sp ->
                        SpecialtyTile(sp, selected = false, onClick = { navigator.push(Route.Doctors(sp.name)) })
                    }
                }
            }
        }

        // Quick actions.
        item(key = "actions") {
            Row(Modifier.enterUp(4), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction("🏥", s.hospitals, Color(0xFF8B5CF6), Modifier.weight(1f)) { navigator.push(Route.Hospitals) }
                QuickAction("📄", s.records, Color(0xFF0EA5E9), Modifier.weight(1f)) { navigator.push(Route.Records) }
                QuickAction("💊", s.addMedicine, Color(0xFFE11D48), Modifier.weight(1f)) { navigator.push(Route.MedicineForm()) }
            }
        }

        // Health tip.
        item(key = "tip") { TipCard(Modifier.enterUp(5)) }

        // Top doctors.
        item(key = "topTitle") { SectionTitle(s.topDoctors, Modifier.enterUp(6).padding(top = 4.dp), action = s.seeAll, onAction = { onOpenTab(1) }) }
        val top = doctors.orEmpty().sortedWith(compareByDescending<com.nijobenny.carenest.model.Doctor> { it.city == user.city }.thenByDescending { it.rating }).take(3)
        items(top.size, key = { "top-${top[it].id}" }) { i ->
            DoctorCard(top[i], onClick = { navigator.push(Route.DoctorDetail(top[i].id)) }, index = 7 + i)
        }
    }
}

@Composable
private fun SosButton(onClick: () -> Unit) {
    Row(
        Modifier.pulse(amount = 0.05f).shadow(12.dp, RoundedCornerShape(50), ambientColor = Color(0xFFEF4444), spotColor = Color(0xFFEF4444))
            .clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(Color(0xFFF87171), Color(0xFFDC2626))))
            .bounceClick(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SirenGlyph(Color.White, size = 16.dp)
        Spacer(Modifier.width(6.dp))
        Text("SOS", style = MaterialTheme.typography.titleMedium, color = Color.White)
    }
}

@Composable
private fun NextVisitCard(a: com.nijobenny.carenest.model.Appointment) {
    val navigator = LocalNavigator.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val colors = LocalColors.current
    val joinable = a.type == ConsultType.VIDEO && Booking.canJoin(a, now)
    val transition = rememberInfiniteTransition(label = "nextCard")
    val shift by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Reverse), label = "shift")
    Box(
        Modifier.fillMaxWidth().enterUp(0)
            .shadow(22.dp, RoundedCornerShape(28.dp), ambientColor = colors.accent, spotColor = colors.accent)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(colors.accent3, colors.accent, colors.accent2), start = Offset(0f, 0f), end = Offset(900f * (0.6f + shift), 600f)))
            .bounceClick { navigator.push(Route.AppointmentDetail(a.id)) },
    ) {
        // Soft decorative circles.
        Canvas(Modifier.matchParentSize()) {
            drawCircle(Color.White.copy(alpha = 0.10f), radius = size.height * 0.75f, center = Offset(size.width * (0.95f - 0.05f * shift), size.height * 0.05f))
            drawCircle(Color.White.copy(alpha = 0.07f), radius = size.height * 0.45f, center = Offset(size.width * 0.75f, size.height * 1.05f))
        }
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.nextAppointment.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.weight(1f))
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.2f)).padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (a.type == ConsultType.VIDEO) VideoGlyph(Color.White, size = 13.dp) else Text("🏥", fontSize = 11.sp)
                    Spacer(Modifier.width(5.dp))
                    Text(s.label(a.type), style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(54.dp).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                    Text(a.specialty.emoji, fontSize = 26.sp, modifier = Modifier.floating(distance = 3.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.doctorName, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.label(a.specialty), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${s.relativeDay(a.day, now.day)} · ${Dates.time12(a.minute)}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(s.countdown(LocalMoment(a.day, a.minute), now), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                }
                Box(
                    Modifier.then(if (joinable) Modifier.pulse() else Modifier)
                        .clip(RoundedCornerShape(16.dp)).background(Color.White)
                        .bounceClick { navigator.push(if (joinable) Route.ConsultRoom(a.id) else Route.AppointmentDetail(a.id)) }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                ) {
                    Text(if (joinable) s.joinCall else s.viewDetails, style = MaterialTheme.typography.labelLarge, color = colors.accent3)
                }
            }
        }
    }
}

@Composable
private fun BookCta(onClick: () -> Unit) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    GlassPanel(Modifier.fillMaxWidth().enterUp(0).bounceClick(onClick = onClick), shape = RoundedCornerShape(28.dp)) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.bookConsultTitle, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(s.bookConsultSubtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                Spacer(Modifier.height(12.dp))
                Box(Modifier.clip(RoundedCornerShape(14.dp)).background(colors.horizontalGradient).padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(s.findDoctor, style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
            Text("👩‍⚕️", fontSize = 56.sp, modifier = Modifier.floating())
        }
    }
}

@Composable
private fun QuickAction(emoji: String, label: String, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalColors.current
    GlassPanel(modifier.bounceClick(onClick = onClick), elevation = 8.dp, shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Text(emoji, fontSize = 20.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Rotating health tips (localised). */
@Composable
private fun TipCard(modifier: Modifier) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(s) {
        while (true) {
            delay(6000)
            index = (index + 1) % s.tips.size
        }
    }
    GlassPanel(modifier.fillMaxWidth(), elevation = 8.dp) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF10B981).copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Text("💡", fontSize = 20.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(s.healthTip.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color(0xFF10B981))
                Spacer(Modifier.height(4.dp))
                AnimatedContent(targetState = index % s.tips.size, transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(300)) }, label = "tip") { i ->
                    Text(s.tips[i], style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                }
            }
        }
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun HomePreview() {
    PreviewHost(Role.PATIENT) { HomeScreen(onOpenTab = {}) }
}

@Preview
@Composable
private fun HomeDarkPreview() {
    PreviewHost(Role.PATIENT, dark = true) { HomeScreen(onOpenTab = {}) }
}

@Preview
@Composable
private fun HomeMalayalamPreview() {
    PreviewHost(Role.PATIENT, language = AppLanguage.MALAYALAM) { HomeScreen(onOpenTab = {}) }
}

@Preview
@Composable
private fun HomeUrduPreview() {
    PreviewHost(Role.PATIENT, language = AppLanguage.URDU) { HomeScreen(onOpenTab = {}) }
}
