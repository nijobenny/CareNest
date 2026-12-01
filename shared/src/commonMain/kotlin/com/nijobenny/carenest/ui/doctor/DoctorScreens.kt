package com.nijobenny.carenest.ui.doctor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.domain.Money
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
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
import com.nijobenny.carenest.ui.common.AppointmentCard
import com.nijobenny.carenest.ui.common.DateStrip
import com.nijobenny.carenest.ui.common.KpiCard
import com.nijobenny.carenest.ui.common.PatientAvatar
import com.nijobenny.carenest.ui.common.TabPage
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.ChartPoint
import com.nijobenny.carenest.ui.components.EmptyView
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.MiniBars
import com.nijobenny.carenest.ui.components.SearchField
import com.nijobenny.carenest.ui.components.SectionTitle
import com.nijobenny.carenest.ui.components.Shimmer
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.components.pulse
import com.nijobenny.carenest.ui.greetingFor
import com.nijobenny.carenest.ui.longDate
import com.nijobenny.carenest.ui.relativeDay
import com.nijobenny.carenest.ui.theme.LocalColors
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost

private val waiting = setOf(AppointmentStatus.BOOKED, AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_CONSULT)

@Composable
fun DoctorTodayScreen(onOpenTab: (Int) -> Unit) {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val appointments by rememberFlow(user.doctorId) { repo.doctorAppointments(user.doctorId) }
    val all = appointments
    val today = all.orEmpty().filter { it.day == now.day && it.status != AppointmentStatus.CANCELLED }
    val done = today.count { it.status == AppointmentStatus.COMPLETED }
    val queue = today.filter { it.status in waiting }
    val current = today.firstOrNull { it.status == AppointmentStatus.IN_CONSULT } ?: queue.firstOrNull { it.status == AppointmentStatus.CHECKED_IN } ?: queue.firstOrNull()
    val earnings = today.filter { it.status == AppointmentStatus.COMPLETED }.sumOf { it.fee }

    TabPage(
        title = s.greetingFor(now.minute),
        subtitle = "${user.name} · ${s.longDate(now.day)}",
    ) {
        item(key = "current") {
            when {
                all == null -> Shimmer(Modifier.fillMaxWidth().height(160.dp), RoundedCornerShape(28.dp))
                current != null -> NowSeeingCard(current)
                else -> GlassPanel(Modifier.fillMaxWidth()) { EmptyView("☕", s.queueClear, s.queueClearHint) }
            }
        }
        item(key = "kpis") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("👥", "${today.size}", s.patientsToday, Color(0xFF0EA5E9), Modifier.weight(1f), 1)
                    KpiCard("⏳", "${queue.size}", s.waiting, Color(0xFFF59E0B), Modifier.weight(1f), 2)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("✅", "$done", s.stCompleted, Color(0xFF10B981), Modifier.weight(1f), 3)
                    KpiCard("💰", Money.rupees(earnings), s.earnedToday, colors.accent, Modifier.weight(1f), 4)
                }
            }
        }
        item(key = "week") {
            val points = (6 downTo 0).map { back ->
                val day = now.day - back
                ChartPoint(s.weekdays[Dates.weekday(day)], all.orEmpty().count { it.day == day && it.status == AppointmentStatus.COMPLETED }.toLong())
            }
            GlassPanel(Modifier.fillMaxWidth().enterUp(5), elevation = 8.dp) {
                Column(Modifier.padding(16.dp)) {
                    Text(s.consultsThisWeek, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(12.dp))
                    MiniBars(points)
                }
            }
        }
        item(key = "queueTitle") { SectionTitle(s.todaysQueue.fmt(queue.size), Modifier.padding(top = 4.dp), action = s.schedule, onAction = { onOpenTab(1) }) }
        if (all != null && today.isEmpty()) item(key = "empty") { EmptyView("📭", s.noAppointmentsToday, s.noAppointmentsTodayHint) }
        items(today.size, key = { today[it].id }) { i ->
            AppointmentCard(today[i], Role.DOCTOR, onClick = { navigator.push(Route.AppointmentDetail(today[i].id)) }, index = i + 6)
        }
    }
}

@Composable
private fun NowSeeingCard(a: Appointment) {
    val navigator = LocalNavigator.current
    val repo = LocalRepo.current
    val toast = LocalToast.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val inConsult = a.status == AppointmentStatus.IN_CONSULT
    Box(
        Modifier.fillMaxWidth().enterUp(0).shadow(22.dp, RoundedCornerShape(28.dp), ambientColor = colors.accent, spotColor = colors.accent)
            .clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(colors.accent3, colors.accent, colors.accent2)))
            .bounceClick { navigator.push(Route.AppointmentDetail(a.id)) },
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).pulse(amount = 0.5f).clip(RoundedCornerShape(50)).background(Color.White))
                Spacer(Modifier.width(8.dp))
                Text((if (inConsult) s.nowSeeing else s.nextPatient).uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.weight(1f))
                Text("#${a.token} · ${Dates.time12(a.minute)}", style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PatientAvatar(a.patientName, 54.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.patientName, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(if (a.patientAge > 0) "${a.patientAge} ${s.yearsShort}" else null, s.label(a.type)).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
            if (a.reason.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text("“${a.reason}”", style = MaterialTheme.typography.bodyLarge, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Color.White).bounceClick {
                        if (a.type == ConsultType.VIDEO) {
                            navigator.push(Route.ConsultRoom(a.id))
                        } else if (!inConsult) {
                            scope.launch {
                                repo.updateAppointment(a.copy(status = AppointmentStatus.IN_CONSULT))
                                toast.success(s.consultStarted)
                            }
                        } else {
                            navigator.push(Route.WritePrescription(a.id))
                        }
                    }.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        when {
                            a.type == ConsultType.VIDEO -> "🎥 " + s.startVideoCall
                            inConsult -> "📝 " + s.writePrescription
                            else -> "🩺 " + s.startConsult
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accent3,
                    )
                }
                Box(
                    Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.2f)).bounceClick { navigator.push(Route.Chat(a.id)) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("💬", fontSize = 16.sp) }
            }
        }
    }
}

@Composable
fun DoctorScheduleScreen() {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val appointments by rememberFlow(user.doctorId) { repo.doctorAppointments(user.doctorId) }
    var day by rememberSaveable { mutableIntStateOf(now.day) }
    val list = appointments.orEmpty().filter { it.day == day }
    val revenue = list.filter { it.paid && it.status != AppointmentStatus.CANCELLED }.sumOf { it.fee }

    TabPage(s.schedule, s.relativeDay(day, now.day)) {
        item(key = "dates") {
            DateStrip(now.day - 3, 17, day, onSelect = { day = it }, disabled = { d -> false })
        }
        item(key = "summary") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("📅", "${list.count { it.status != AppointmentStatus.CANCELLED }}", s.appointments, Color(0xFF0EA5E9), Modifier.weight(1f))
                KpiCard("🎥", "${list.count { it.type == ConsultType.VIDEO && it.status != AppointmentStatus.CANCELLED }}", s.videoShort, Color(0xFF8B5CF6), Modifier.weight(1f), 1)
                KpiCard("💰", Money.compact(revenue.toLong()), s.collected, colors.accent, Modifier.weight(1f), 2)
            }
        }
        if (appointments != null && list.isEmpty()) item(key = "empty") { EmptyView("🗓️", s.noAppointmentsDay, s.noAppointmentsDayHint) }
        items(list.size, key = { list[it].id }) { i ->
            AppointmentCard(list[i], Role.DOCTOR, onClick = { navigator.push(Route.AppointmentDetail(list[i].id)) }, index = i)
        }
    }
}

@Composable
fun DoctorPatientsScreen() {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val appointments by rememberFlow(user.doctorId) { repo.doctorAppointments(user.doctorId) }
    var query by remember { mutableStateOf("") }
    val patients = appointments.orEmpty()
        .groupBy { it.patientUid }
        .map { (_, visits) -> visits.maxBy { it.day * 1440 + it.minute } to visits.size }
        .filter { (a, _) -> query.isBlank() || a.patientName.contains(query.trim(), ignoreCase = true) || a.reason.contains(query.trim(), ignoreCase = true) }
        .sortedByDescending { (a, _) -> a.day * 1440 + a.minute }

    TabPage(s.tabPatients, s.patientsCount.fmt(patients.size)) {
        item(key = "search") { SearchField(query, { query = it }, s.searchPatients) }
        if (appointments == null) items(4) { Shimmer(Modifier.fillMaxWidth().height(80.dp), RoundedCornerShape(24.dp)) }
        items(patients.size, key = { patients[it].first.patientUid }) { i ->
            val (last, visits) = patients[i]
            GlassPanel(Modifier.fillMaxWidth().enterUp(i).bounceClick { navigator.push(Route.AppointmentDetail(last.id)) }, elevation = 8.dp) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    PatientAvatar(last.patientName)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(last.patientName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1)
                        Text(
                            listOfNotNull(
                                if (last.patientAge > 0) "${last.patientAge} ${s.yearsShort}" else null,
                                when (last.patientGender) { "F" -> s.female; "M" -> s.male; else -> null },
                                last.reason.ifBlank { null },
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(s.visitsCount.fmt(visits), style = MaterialTheme.typography.labelLarge, color = colors.accent)
                        Text(s.relativeDay(last.day, now.day), style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    }
                }
            }
        }
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun DoctorTodayPreview() {
    PreviewHost(Role.DOCTOR) { DoctorTodayScreen(onOpenTab = {}) }
}

@Preview
@Composable
private fun DoctorSchedulePreview() {
    PreviewHost(Role.DOCTOR) { DoctorScheduleScreen() }
}

@Preview
@Composable
private fun DoctorPatientsPreview() {
    PreviewHost(Role.DOCTOR, dark = true) { DoctorPatientsScreen() }
}
