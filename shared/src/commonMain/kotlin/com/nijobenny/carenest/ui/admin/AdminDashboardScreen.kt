package com.nijobenny.carenest.ui.admin

import androidx.compose.foundation.background
import androidx.compose.ui.text.style.TextAlign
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.domain.Money
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.AppointmentStatus
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalNow
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.color
import com.nijobenny.carenest.ui.common.AppointmentCard
import com.nijobenny.carenest.ui.common.KpiCard
import com.nijobenny.carenest.ui.common.TabPage
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.AreaChart
import com.nijobenny.carenest.ui.components.ChartPoint
import com.nijobenny.carenest.ui.components.DonutChart
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.RankBar
import com.nijobenny.carenest.ui.components.SectionCard
import com.nijobenny.carenest.ui.components.SectionTitle
import com.nijobenny.carenest.ui.components.Shimmer
import com.nijobenny.carenest.ui.components.Slice
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.longDate
import com.nijobenny.carenest.ui.theme.LocalColors
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost

private val sliceColors = listOf(
    Color(0xFFE11D48), Color(0xFF0EA5E9), Color(0xFF8B5CF6), Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFFEC4899), Color(0xFF64748B),
)

@Composable
fun AdminDashboardScreen(onOpenTab: (Int) -> Unit) {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val hid = user.hospitalId
    val hospital by rememberFlow(hid) { repo.hospital(hid) }
    val appointments by rememberFlow(hid) { repo.hospitalAppointments(hid) }
    val doctors by rememberFlow(hid) { repo.hospitalDoctors(hid) }
    val wards by rememberFlow(hid) { repo.wards(hid) }
    val all = appointments.orEmpty()
    val today = all.filter { it.day == now.day && it.status != AppointmentStatus.CANCELLED }
    val revenueToday = all.filter { it.day == now.day && it.paid && it.status != AppointmentStatus.CANCELLED }.sumOf { it.fee }
    val beds = wards.orEmpty().flatMap { it.beds }
    val occupied = beds.count { it.occupied }
    val onDuty = doctors.orEmpty().count { it.available && Dates.weekday(now.day) !in it.offDays }

    TabPage(hospital?.name ?: s.tabOverview, s.longDate(now.day)) {
        item(key = "kpi") {
            if (appointments == null) {
                Shimmer(Modifier.fillMaxWidth().height(200.dp), RoundedCornerShape(24.dp))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard("📅", "${today.size}", s.appointmentsToday, Color(0xFF0EA5E9), Modifier.weight(1f), 0)
                        KpiCard("💰", Money.compact(revenueToday.toLong()), s.revenueToday, colors.accent, Modifier.weight(1f), 1)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard("🛏️", if (beds.isEmpty()) "—" else "${occupied * 100 / beds.size}%", s.bedOccupancy, Color(0xFF8B5CF6), Modifier.weight(1f), 2)
                        KpiCard("🩺", "$onDuty/${doctors.orEmpty().size}", s.doctorsOnDuty, Color(0xFF10B981), Modifier.weight(1f), 3)
                    }
                }
            }
        }
        item(key = "revenue") {
            val points = (13 downTo 0).map { back ->
                val day = now.day - back
                val total = all.filter { it.day == day && it.paid && it.status != AppointmentStatus.CANCELLED }.sumOf { it.fee }
                ChartPoint("${Dates.civil(day).day} ${s.months[Dates.civil(day).month - 1]}", total.toLong())
            }
            GlassPanel(Modifier.fillMaxWidth().enterUp(4)) {
                Column(Modifier.padding(16.dp)) {
                    Text(s.revenue14d, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    if (appointments != null) AreaChart(points, latestLabel = s.today, format = { Money.rupees(it) })
                }
            }
        }
        item(key = "specialties") {
            val recent = all.filter { it.day > now.day - 14 && it.status != AppointmentStatus.CANCELLED }
            val groups = recent.groupBy { it.specialty }.mapValues { it.value.size }.entries.sortedByDescending { it.value }
            val slices = groups.mapIndexed { i, e -> Slice(s.label(e.key), e.value.toFloat(), sliceColors[i % sliceColors.size]) }
            SectionCard(s.bySpecialty, Modifier.enterUp(5)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DonutChart(slices, size = 130.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${recent.size}", textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                            Text(s.visits, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        slices.take(6).forEach { sl ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(9.dp).clip(CircleShape).background(sl.color))
                                Spacer(Modifier.width(8.dp))
                                Text(sl.label, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${sl.value.toInt()}", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                            }
                        }
                    }
                }
            }
        }
        item(key = "wards") {
            SectionCard(s.wardOccupancy, Modifier.enterUp(6), action = s.manage, onAction = { onOpenTab(3) }) {
                wards.orEmpty().forEachIndexed { i, w ->
                    val occ = w.beds.count { it.occupied }
                    RankBar(w.kind.emoji, w.name, s.bedsFree.fmt(w.beds.size - occ), "$occ/${w.beds.size}", if (w.beds.isEmpty()) 0f else occ / w.beds.size.toFloat(), color = w.kind.color(), index = i)
                }
            }
        }
        item(key = "top") {
            val recent = all.filter { it.day > now.day - 14 && it.status == AppointmentStatus.COMPLETED }
            val byDoctor = recent.groupBy { it.doctorName }.mapValues { it.value.size }.entries.sortedByDescending { it.value }.take(5)
            val max = byDoctor.firstOrNull()?.value ?: 1
            SectionCard(s.topDoctors14d, Modifier.enterUp(7), action = s.seeAll, onAction = { onOpenTab(1) }) {
                byDoctor.forEachIndexed { i, e ->
                    val d = doctors.orEmpty().firstOrNull { it.name == e.key }
                    RankBar(d?.specialty?.emoji ?: "🩺", e.key, d?.let { s.label(it.specialty) } ?: "", s.consultsCount.fmt(e.value), e.value / max.toFloat(), index = i)
                }
            }
        }
        item(key = "recentTitle") { SectionTitle(s.latestBookings, Modifier.padding(top = 4.dp), action = s.seeAll, onAction = { onOpenTab(2) }) }
        val latest = all.sortedByDescending { it.createdAt }.take(4)
        items(latest.size, key = { "latest-" + latest[it].id }) { i ->
            AppointmentCard(latest[i], Role.ADMIN, onClick = { navigator.push(Route.AppointmentDetail(latest[i].id)) }, index = i + 8)
        }
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun AdminDashboardPreview() {
    PreviewHost(Role.ADMIN) { AdminDashboardScreen(onOpenTab = {}) }
}

@Preview
@Composable
private fun AdminDashboardDarkPreview() {
    PreviewHost(Role.ADMIN, dark = true) { AdminDashboardScreen(onOpenTab = {}) }
}
