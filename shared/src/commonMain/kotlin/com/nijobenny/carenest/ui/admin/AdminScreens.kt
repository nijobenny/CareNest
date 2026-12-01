package com.nijobenny.carenest.ui.admin

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.data.newId
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.domain.Money
import com.nijobenny.carenest.i18n.AppLanguage
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.AppointmentStatus
import com.nijobenny.carenest.model.Bed
import com.nijobenny.carenest.model.Doctor
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.model.Specialty
import com.nijobenny.carenest.model.Ward
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalNow
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.LocalToast
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.color
import com.nijobenny.carenest.ui.common.AppointmentCard
import com.nijobenny.carenest.ui.common.DateStrip
import com.nijobenny.carenest.ui.common.DoctorAvatar
import com.nijobenny.carenest.ui.common.TabPage
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.BottomSheet
import com.nijobenny.carenest.ui.components.Chip
import com.nijobenny.carenest.ui.components.EmptyView
import com.nijobenny.carenest.ui.components.Fab
import com.nijobenny.carenest.ui.components.FormField
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.GradientButton
import com.nijobenny.carenest.ui.components.ProgressRing
import com.nijobenny.carenest.ui.components.ScreenHeader
import com.nijobenny.carenest.ui.components.SectionTitle
import com.nijobenny.carenest.ui.components.SegmentedSelector
import com.nijobenny.carenest.ui.components.Shimmer
import com.nijobenny.carenest.ui.components.SoftButton
import com.nijobenny.carenest.ui.components.ToggleSwitch
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.main.BottomBarSpace
import com.nijobenny.carenest.ui.relativeDay
import com.nijobenny.carenest.ui.theme.LocalColors
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost

@Composable
fun AdminDoctorsScreen() {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val scope = rememberCoroutineScope()
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val doctors by rememberFlow(user.hospitalId) { repo.hospitalDoctors(user.hospitalId) }
    val appointments by rememberFlow(user.hospitalId) { repo.hospitalAppointments(user.hospitalId) }
    Box(Modifier.fillMaxSize()) {
        TabPage(s.tabDoctors, s.doctorsCount.fmt(doctors?.size ?: 0)) {
            if (doctors == null) items(4) { Shimmer(Modifier.fillMaxWidth().height(100.dp), RoundedCornerShape(24.dp)) }
            val list = doctors.orEmpty()
            items(list.size, key = { list[it].id }) { i ->
                val d = list[i]
                val todayCount = appointments.orEmpty().count { it.doctorId == d.id && it.day == now.day && it.status != AppointmentStatus.CANCELLED }
                val offToday = Dates.weekday(now.day) in d.offDays
                GlassPanel(Modifier.fillMaxWidth().enterUp(i).bounceClick { navigator.push(Route.DoctorForm(d)) }, elevation = 8.dp) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        DoctorAvatar(d, 52.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${d.specialty.emoji} ${s.label(d.specialty)}", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                            Text(
                                if (offToday) s.offToday else "${Dates.time12(d.startMinute)} – ${Dates.time12(d.endMinute)} · " + s.todayCount.fmt(todayCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (offToday) colors.textMuted else colors.accent,
                            )
                        }
                        ToggleSwitch(d.available) { on -> scope.launch { repo.saveDoctor(d.copy(available = on)) } }
                    }
                }
            }
            item(key = "space") { Spacer(Modifier.height(60.dp)) }
        }
        Fab(s.addDoctor, onClick = { navigator.push(Route.DoctorForm(null)) }, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = BottomBarSpace))
    }
}

@Composable
fun AdminAppointmentsScreen() {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val appointments by rememberFlow(user.hospitalId) { repo.hospitalAppointments(user.hospitalId) }
    var day by rememberSaveable { mutableIntStateOf(now.day) }
    var status by rememberSaveable { mutableStateOf<AppointmentStatus?>(null) }
    val dayList = appointments.orEmpty().filter { it.day == day }
    val list = dayList.filter { status == null || it.status == status }
    TabPage(s.tabVisits, "${s.relativeDay(day, now.day)} · ${s.appointmentsCountShort.fmt(dayList.size)}") {
        item(key = "dates") { DateStrip(now.day - 7, 15, day, onSelect = { day = it }) }
        item(key = "status") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Chip(s.all, status == null, { status = null }) }
                items(AppointmentStatus.entries) { st ->
                    val count = dayList.count { it.status == st }
                    Chip("${s.label(st)} · $count", status == st, { status = if (status == st) null else st })
                }
            }
        }
        if (appointments == null) items(4) { Shimmer(Modifier.fillMaxWidth().height(100.dp), RoundedCornerShape(24.dp)) }
        else if (list.isEmpty()) item(key = "empty") { EmptyView("🗓️", s.noAppointmentsDay, s.noAppointmentsDayHint) }
        items(list.size, key = { list[it].id }) { i ->
            AppointmentCard(list[i], Role.ADMIN, onClick = { navigator.push(Route.AppointmentDetail(list[i].id)) }, index = i)
        }
    }
}

/** Bed map for every ward. Tap a bed to admit or discharge. */
@Composable
fun WardsScreen() {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val toast = LocalToast.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val scope = rememberCoroutineScope()
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val wards by rememberFlow(user.hospitalId) { repo.wards(user.hospitalId) }
    var selected by remember { mutableStateOf<Pair<Ward, Int>?>(null) }
    var patientName by remember { mutableStateOf("") }
    val beds = wards.orEmpty().flatMap { it.beds }
    val occupied = beds.count { it.occupied }

    Box(Modifier.fillMaxSize()) {
        TabPage(s.tabWards, s.bedsFree.fmt(beds.size - occupied)) {
            item(key = "summary") {
                GlassPanel(Modifier.fillMaxWidth().enterUp(0)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(if (beds.isEmpty()) 0f else occupied / beds.size.toFloat(), size = 86.dp, stroke = 10.dp) {
                            Text(if (beds.isEmpty()) "—" else "${occupied * 100 / beds.size}%", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(s.bedOccupancy, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(s.occupiedOf.fmt(occupied, beds.size), style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Legend(colors.accent, s.occupied)
                                Spacer(Modifier.width(12.dp))
                                Legend(Color(0xFF10B981), s.free)
                            }
                        }
                    }
                }
            }
            if (wards == null) items(3) { Shimmer(Modifier.fillMaxWidth().height(160.dp), RoundedCornerShape(24.dp)) }
            val list = wards.orEmpty()
            items(list.size, key = { list[it].id }) { i ->
                val w = list[i]
                val occ = w.beds.count { it.occupied }
                GlassPanel(Modifier.fillMaxWidth().enterUp(i + 1), elevation = 8.dp) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(w.kind.color().copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                                Text(w.kind.emoji, fontSize = 19.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(w.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("${s.label(w.kind)} · ${s.floor.fmt(w.floor)}", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                            }
                            Text("$occ/${w.beds.size}", style = MaterialTheme.typography.titleMedium, color = w.kind.color())
                        }
                        Spacer(Modifier.height(12.dp))
                        w.beds.chunked(6).forEachIndexed { r, row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                                row.forEachIndexed { c, bed ->
                                    val index = r * 6 + c
                                    val bg by animateColorAsState(if (bed.occupied) colors.accent else Color(0xFF10B981).copy(alpha = 0.18f), tween(300), label = "bed")
                                    Box(
                                        Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(bg)
                                            .bounceClick {
                                                selected = w to index
                                                patientName = ""
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(bed.number.takeLast(2), style = MaterialTheme.typography.labelMedium, color = if (bed.occupied) Color.White else Color(0xFF059669))
                                    }
                                }
                                repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }

        val sel = selected
        BottomSheet(visible = sel != null, onDismiss = { selected = null }) {
            if (sel != null) {
                val (ward, index) = sel
                val bed = ward.beds.getOrNull(index) ?: return@BottomSheet
                Text("${ward.name} · ${s.bed} ${bed.number}", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Spacer(Modifier.height(12.dp))
                if (bed.occupied) {
                    Text(bed.patientName, style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                    Text(s.admittedOn.fmt(s.relativeDay(bed.since, now.day)), style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                    Spacer(Modifier.height(16.dp))
                    GradientButton("🏠 " + s.discharge, onClick = {
                        scope.launch {
                            repo.saveWard(ward.copy(beds = ward.beds.mapIndexed { i, b -> if (i == index) Bed(b.number) else b }))
                            toast.success(s.dischargedToast.fmt(bed.patientName))
                            selected = null
                        }
                    }, modifier = Modifier.fillMaxWidth())
                } else {
                    FormField(s.patientName, patientName, { patientName = it }, placeholder = "Anil Kumar", capitalization = KeyboardCapitalization.Words)
                    Spacer(Modifier.height(16.dp))
                    GradientButton("🛏️ " + s.admit, enabled = patientName.isNotBlank(), onClick = {
                        scope.launch {
                            repo.saveWard(ward.copy(beds = ward.beds.mapIndexed { i, b -> if (i == index) b.copy(patientName = patientName.trim(), since = now.day) else b }))
                            toast.success(s.admittedToast.fmt(patientName.trim(), bed.number))
                            selected = null
                        }
                    }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    val colors = LocalColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
    }
}

/** Add or edit a doctor at the admin's hospital. */
@Composable
fun DoctorFormScreen(existing: Doctor?) {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val toast = LocalToast.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val hospital by rememberFlow(user.hospitalId) { repo.hospital(user.hospitalId) }
    var name by remember { mutableStateOf(existing?.name ?: "Dr. ") }
    var specialty by remember { mutableStateOf(existing?.specialty ?: Specialty.GENERAL) }
    var qualification by remember { mutableStateOf(existing?.qualification ?: "MBBS") }
    var experience by remember { mutableStateOf(existing?.experienceYears?.toString() ?: "") }
    var clinicFee by remember { mutableStateOf(existing?.clinicFee?.toString() ?: "500") }
    var videoFee by remember { mutableStateOf(existing?.videoFee?.toString() ?: "400") }
    var gender by remember { mutableStateOf(existing?.gender ?: "F") }
    var start by remember { mutableIntStateOf(existing?.startMinute ?: (9 * 60)) }
    var end by remember { mutableIntStateOf(existing?.endMinute ?: (17 * 60)) }
    val languages = remember { mutableStateListOf<String>().apply { addAll(existing?.languages ?: listOf("English", "Hindi")) } }
    val offDays = remember { mutableStateListOf<Int>().apply { addAll(existing?.offDays ?: listOf(6)) } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp)) {
        ScreenHeader(if (existing == null) s.addDoctor else s.editDoctor, hospital?.name, onBack = { navigator.pop() })
        Spacer(Modifier.height(12.dp))
        FormField(s.fullName, name, { name = it }, capitalization = KeyboardCapitalization.Words)
        Spacer(Modifier.height(12.dp))
        FormField(s.qualification, qualification, { qualification = it }, placeholder = "MBBS, MD")
        Spacer(Modifier.height(16.dp))
        SectionTitle(s.specialty)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Specialty.entries) { sp -> Chip("${sp.emoji} ${s.label(sp)}", sp == specialty, { specialty = sp }) }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormField(s.experienceYears, experience, { experience = it.filter { c -> c.isDigit() }.take(2) }, Modifier.weight(1f), keyboardType = KeyboardType.Number)
            FormField(s.clinicFee, clinicFee, { clinicFee = it.filter { c -> c.isDigit() }.take(5) }, Modifier.weight(1f), prefix = "₹", keyboardType = KeyboardType.Number)
            FormField(s.videoFee, videoFee, { videoFee = it.filter { c -> c.isDigit() }.take(5) }, Modifier.weight(1f), prefix = "₹", keyboardType = KeyboardType.Number)
        }
        Spacer(Modifier.height(14.dp))
        SegmentedSelector(listOf("F", "M"), gender, { if (it == "F") s.female else s.male }, { gender = it })
        Spacer(Modifier.height(16.dp))
        SectionTitle(s.languagesSpoken)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AppLanguage.entries) { lang ->
                val on = lang.englishName in languages
                Chip(lang.nativeName, on, { if (on) languages.remove(lang.englishName) else languages.add(lang.englishName) })
            }
        }
        Spacer(Modifier.height(16.dp))
        SectionTitle(s.consultingHours)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            TimeAdjuster(start, { start = it.coerceIn(6 * 60, end - 60) }, Modifier.weight(1f))
            Text("→", color = colors.textMuted)
            TimeAdjuster(end, { end = it.coerceIn(start + 60, 23 * 60) }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        SectionTitle(s.weeklyOff)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (0..6).forEach { d ->
                val on = d in offDays
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (on) colors.accent else colors.surfaceHigh)
                        .bounceClick { if (on) offDays.remove(d) else offDays.add(d) }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(s.weekdays[d], style = MaterialTheme.typography.labelMedium, color = if (on) Color.White else colors.textMuted, maxLines = 1, textAlign = TextAlign.Center) }
            }
        }
        Spacer(Modifier.height(24.dp))
        GradientButton(s.save, enabled = name.length > 4 && languages.isNotEmpty(), onClick = {
            val h = hospital ?: return@GradientButton
            scope.launch {
                repo.saveDoctor(
                    (existing ?: Doctor(id = "doc-" + newId().take(8), rating = 5.0, available = true)).copy(
                        name = name.trim(), specialty = specialty, qualification = qualification.trim(),
                        experienceYears = experience.toIntOrNull() ?: 0, clinicFee = clinicFee.toIntOrNull() ?: 0, videoFee = videoFee.toIntOrNull() ?: 0,
                        languages = languages.toList(), hospitalId = h.id, hospitalName = h.name, city = h.city, gender = gender,
                        startMinute = start, endMinute = end, offDays = offDays.sorted(),
                        about = existing?.about ?: s.newDoctorAbout,
                    ),
                )
                toast.success(s.doctorSaved)
                navigator.pop()
            }
        }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(30.dp))
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun TimeAdjuster(minute: Int, onChange: (Int) -> Unit, modifier: Modifier) {
    val colors = LocalColors.current
    Row(modifier.clip(RoundedCornerShape(16.dp)).background(colors.surfaceHigh).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(colors.glass).bounceClick { onChange(minute - 30) }, contentAlignment = Alignment.Center) { Text("−", color = colors.textPrimary) }
        Text(Dates.time12(minute), style = MaterialTheme.typography.labelLarge, color = colors.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        Box(Modifier.size(32.dp).clip(CircleShape).background(colors.glass).bounceClick { onChange(minute + 30) }, contentAlignment = Alignment.Center) { Text("+", color = colors.textPrimary) }
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun AdminDoctorsPreview() {
    PreviewHost(Role.ADMIN) { AdminDoctorsScreen() }
}

@Preview
@Composable
private fun AdminAppointmentsPreview() {
    PreviewHost(Role.ADMIN) { AdminAppointmentsScreen() }
}

@Preview
@Composable
private fun WardsPreview() {
    PreviewHost(Role.ADMIN) { WardsScreen() }
}

@Preview
@Composable
private fun AddDoctorPreview() {
    PreviewHost(Role.ADMIN) { DoctorFormScreen(null) }
}
