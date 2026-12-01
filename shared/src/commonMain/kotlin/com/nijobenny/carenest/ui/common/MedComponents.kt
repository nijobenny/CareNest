package com.nijobenny.carenest.ui.common

import com.nijobenny.carenest.data.InstantFlow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.domain.Booking
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.domain.Level
import com.nijobenny.carenest.domain.LocalMoment
import com.nijobenny.carenest.domain.Money
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.Appointment
import com.nijobenny.carenest.model.AppointmentStatus
import com.nijobenny.carenest.model.ConsultType
import com.nijobenny.carenest.model.Doctor
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.model.Specialty
import com.nijobenny.carenest.ui.LocalNow
import com.nijobenny.carenest.ui.avatarColors
import com.nijobenny.carenest.ui.color
import com.nijobenny.carenest.ui.components.Avatar
import com.nijobenny.carenest.ui.components.ClockGlyph
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.HospitalGlyph
import com.nijobenny.carenest.ui.components.Pill
import com.nijobenny.carenest.ui.components.StarGlyph
import com.nijobenny.carenest.ui.components.VideoGlyph
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.countdown
import com.nijobenny.carenest.ui.main.BottomBarSpace
import com.nijobenny.carenest.ui.relativeDay
import com.nijobenny.carenest.ui.theme.LocalColors
import kotlinx.coroutines.flow.Flow

/** Collects a repository flow, re-subscribing only when [keys] change. null while loading. */
@Composable
fun <T> rememberFlow(vararg keys: Any?, factory: () -> Flow<T>): State<T?> {
    val flow = remember(*keys) { factory() }
    // Preview data is available instantly, so previews render real content in their first frame.
    @Suppress("UNCHECKED_CAST")
    val initial = (flow as? InstantFlow<T>)?.current
    return flow.collectAsState(initial = initial)
}

/** Scaffold for a tab: title row and a lazy list that scrolls under the floating bottom bar. */
@Composable
fun TabPage(
    title: String,
    subtitle: String? = null,
    trailing: @Composable () -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val colors = LocalColors.current
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = BottomBarSpace),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                }
                trailing()
            }
        }
        content()
    }
}

/** Gradient tile with the doctor's emoji, and a green dot when they take bookings. */
@Composable
fun DoctorAvatar(doctor: Doctor, size: Dp = 56.dp) {
    Box(Modifier.size(size)) {
        Avatar(doctor.name, size = size, emoji = if (doctor.gender == "F") "👩‍⚕️" else "👨‍⚕️")
        if (doctor.available) {
            Box(
                Modifier.align(Alignment.BottomEnd).size(size * 0.26f).clip(CircleShape).background(LocalColors.current.glass).padding(2.dp)
                    .clip(CircleShape).background(Color(0xFF10B981)),
            )
        }
    }
}

@Composable
fun RatingBadge(rating: Double, reviews: Int? = null) {
    val colors = LocalColors.current
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFF59E0B).copy(alpha = 0.15f)).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StarGlyph(Color(0xFFF59E0B), filled = true, size = 12.dp)
        Spacer(Modifier.width(3.dp))
        Text(rating.toString(), style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
        if (reviews != null) Text(" ($reviews)", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
    }
}

@Composable
fun DoctorCard(doctor: Doctor, onClick: () -> Unit, modifier: Modifier = Modifier, index: Int = 0) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    GlassPanel(modifier.fillMaxWidth().enterUp(index).bounceClick(onClick = onClick), elevation = 10.dp) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DoctorAvatar(doctor)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(doctor.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${doctor.specialty.emoji} ${s.label(doctor.specialty)} · ${s.yearsExp.fmt(doctor.experienceYears)}", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HospitalGlyph(colors.textMuted, size = 13.dp)
                        Spacer(Modifier.width(4.dp))
                        Text("${doctor.hospitalName}, ${doctor.city}", style = MaterialTheme.typography.labelMedium, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RatingBadge(doctor.rating, doctor.reviews)
                Spacer(Modifier.width(8.dp))
                Text(doctor.languages.take(3).joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text(Money.rupees(doctor.videoFee), style = MaterialTheme.typography.titleMedium, color = colors.accent)
                    Text(s.videoShort, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                }
            }
        }
    }
}

@Composable
fun StatusPill(status: AppointmentStatus, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    Pill(s.label(status), status.color(), modifier)
}

@Composable
fun LevelPill(level: Level, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    Pill(s.label(level), level.color(), modifier)
}

/** Calendar-leaf date block used on appointment cards. */
@Composable
fun DateBlock(day: Int, highlight: Boolean) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    val c = Dates.civil(day)
    Column(
        Modifier.width(56.dp).clip(RoundedCornerShape(16.dp))
            .background(if (highlight) colors.horizontalGradient else Brush.linearGradient(listOf(colors.surfaceHigh, colors.surfaceHigh)))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(s.months[c.month - 1].uppercase(), style = MaterialTheme.typography.labelSmall, color = if (highlight) Color.White.copy(alpha = 0.85f) else colors.textMuted, maxLines = 1)
        Text("${c.day}", style = MaterialTheme.typography.headlineSmall, color = if (highlight) Color.White else colors.textPrimary)
        Text(s.weekdays[Dates.weekday(day)], style = MaterialTheme.typography.labelMedium, color = if (highlight) Color.White.copy(alpha = 0.85f) else colors.textMuted, maxLines = 1)
    }
}

/** Appointment row; shows the doctor to patients and the patient to staff. */
@Composable
fun AppointmentCard(a: Appointment, viewer: Role, onClick: () -> Unit, modifier: Modifier = Modifier, index: Int = 0) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val upcoming = Booking.isUpcoming(a, now)
    GlassPanel(modifier.fillMaxWidth().enterUp(index).bounceClick(onClick = onClick), elevation = 10.dp) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            DateBlock(a.day, highlight = upcoming && a.day == now.day)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (viewer == Role.PATIENT) a.doctorName else a.patientName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (viewer == Role.PATIENT) "${a.specialty.emoji} ${s.label(a.specialty)}" else a.reason.ifBlank { s.label(a.specialty) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (a.type == ConsultType.VIDEO) VideoGlyph(colors.accent, size = 15.dp) else HospitalGlyph(colors.accent, size = 15.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(Dates.time12(a.minute), style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    if (viewer != Role.PATIENT && a.token > 0) {
                        Text("  ·  #${a.token}", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                    }
                    if (upcoming) {
                        Spacer(Modifier.width(8.dp))
                        ClockGlyph(colors.textMuted, size = 12.dp)
                        Spacer(Modifier.width(3.dp))
                        Text(s.countdown(LocalMoment(a.day, a.minute), now), style = MaterialTheme.typography.labelMedium, color = colors.textMuted, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(a.status)
        }
    }
}

/** Horizontal list of the next [count] days. */
@Composable
fun DateStrip(startDay: Int, count: Int, selected: Int, onSelect: (Int) -> Unit, disabled: (Int) -> Boolean = { false }) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 2.dp)) {
        items((startDay until startDay + count).toList()) { day ->
            val isSelected = day == selected
            val off = disabled(day)
            val bg by animateColorAsState(if (isSelected) colors.accent else colors.surfaceHigh, tween(220), label = "dateBg")
            Column(
                Modifier.width(58.dp).clip(RoundedCornerShape(18.dp)).background(bg)
                    .bounceClick(enabled = !off) { onSelect(day) }.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val fg = if (isSelected) Color.White else if (off) colors.textMuted.copy(alpha = 0.5f) else colors.textPrimary
                Text(s.weekdays[Dates.weekday(day)], style = MaterialTheme.typography.labelMedium, color = if (isSelected) Color.White.copy(alpha = 0.85f) else colors.textMuted, maxLines = 1)
                Text("${Dates.civil(day).day}", style = MaterialTheme.typography.titleLarge, color = fg)
                Box(Modifier.size(5.dp).clip(CircleShape).background(if (off) Color.Transparent else if (isSelected) Color.White else colors.accent.copy(alpha = 0.6f)))
            }
        }
    }
}

/** Time slots in rows of three. */
@Composable
fun SlotGrid(slots: List<Int>, selected: Int?, onSelect: (Int) -> Unit) {
    val colors = LocalColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        slots.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { minute ->
                    val isSelected = minute == selected
                    val bg by animateColorAsState(if (isSelected) colors.accent else colors.surfaceHigh, tween(200), label = "slotBg")
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(bg)
                            .border(1.dp, if (isSelected) Color.Transparent else colors.glassBorder, RoundedCornerShape(14.dp))
                            .bounceClick { onSelect(minute) }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(Dates.time12(minute), style = MaterialTheme.typography.labelLarge, color = if (isSelected) Color.White else colors.textPrimary, maxLines = 1)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Round specialty tile for the home and doctors screens. */
@Composable
fun SpecialtyTile(specialty: Specialty, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    val bg by animateColorAsState(if (selected) colors.accent.copy(alpha = 0.2f) else colors.surfaceHigh, tween(220), label = "spBg")
    Column(modifier.width(76.dp).bounceClick(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(60.dp).clip(RoundedCornerShape(20.dp)).background(bg)
                .border(1.5.dp, if (selected) colors.accent else Color.Transparent, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) { Text(specialty.emoji, fontSize = 26.sp) }
        Spacer(Modifier.height(6.dp))
        Text(s.label(specialty), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = if (selected) colors.textPrimary else colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Stat with a coloured emoji badge, used on dashboards. */
@Composable
fun KpiCard(emoji: String, value: String, label: String, tint: Color, modifier: Modifier = Modifier, index: Int = 0) {
    val colors = LocalColors.current
    GlassPanel(modifier.enterUp(index), elevation = 8.dp, shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.padding(14.dp)) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Text(emoji, fontSize = 17.sp)
            }
            Spacer(Modifier.height(10.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Patient initials avatar used in staff screens. */
@Composable
fun PatientAvatar(name: String, size: Dp = 44.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(Brush.linearGradient(avatarColors(name))), contentAlignment = Alignment.Center) {
        Text(com.nijobenny.carenest.ui.initials(name), color = Color.White, fontSize = (size.value * 0.36f).sp, style = MaterialTheme.typography.titleMedium)
    }
}

/** Day label used in list section headers: "Today · 3". */
@Composable
fun DayHeader(day: Int, count: Int) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    val now = LocalNow.current
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(s.relativeDay(day, now.day).uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.textMuted, modifier = Modifier.weight(1f))
        Text("$count", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
    }
}
