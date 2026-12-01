package com.nijobenny.carenest.ui

import androidx.compose.ui.graphics.Color
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.domain.Level
import com.nijobenny.carenest.domain.LocalMoment
import com.nijobenny.carenest.i18n.Strings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.model.AppointmentStatus
import com.nijobenny.carenest.model.WardKind
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

fun initials(name: String): String =
    name.removePrefix("Dr. ").split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }

private val avatarPalettes = listOf(
    listOf(Color(0xFFFB7185), Color(0xFFE11D48)),
    listOf(Color(0xFF34D399), Color(0xFF059669)),
    listOf(Color(0xFFFBBF24), Color(0xFFEA580C)),
    listOf(Color(0xFFA78BFA), Color(0xFF7C3AED)),
    listOf(Color(0xFF38BDF8), Color(0xFF0284C7)),
    listOf(Color(0xFFF472B6), Color(0xFFDB2777)),
    listOf(Color(0xFF2DD4BF), Color(0xFF0F766E)),
)

fun avatarColors(name: String): List<Color> = avatarPalettes[(name.hashCode() and 0x7fffffff) % avatarPalettes.size]

/** Colour for a medicine card (index stored on the medicine). */
fun medicineColor(index: Int): Color = listOf(
    Color(0xFFE11D48), Color(0xFF0EA5E9), Color(0xFF8B5CF6), Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFFEC4899),
)[((index % 6) + 6) % 6]

/** "2 Dec" */
fun Strings.shortDate(day: Int): String {
    val c = Dates.civil(day)
    return "${c.day} ${months[c.month - 1]}"
}

/** "Tue, 2 Dec 2026" */
fun Strings.longDate(day: Int): String {
    val c = Dates.civil(day)
    return "${weekdays[Dates.weekday(day)]}, ${c.day} ${months[c.month - 1]} ${c.year}"
}

/** "Today", "Tomorrow", "Yesterday" or "Tue, 2 Dec". */
fun Strings.relativeDay(day: Int, today: Int): String = when (day - today) {
    0 -> this.today
    1 -> tomorrow
    -1 -> yesterday
    else -> "${weekdays[Dates.weekday(day)]}, ${shortDate(day)}"
}

/** "in 2 h 10 min", "in 3 days", "now". */
fun Strings.countdown(target: LocalMoment, now: LocalMoment): String {
    val minutes = (target.day - now.day) * 1440 + (target.minute - now.minute)
    return when {
        minutes <= 0 -> startsNow
        minutes < 60 -> inMinutes.fmt(minutes)
        minutes < 1440 -> inHours.fmt(minutes / 60, minutes % 60)
        else -> inDays.fmt(minutes / 1440)
    }
}

fun Strings.greetingFor(minute: Int): String = when (minute / 60) {
    in 4..11 -> goodMorning
    in 12..16 -> goodAfternoon
    else -> goodEvening
}

fun Level.color(): Color = when (this) {
    Level.LOW -> Color(0xFF0EA5E9)
    Level.NORMAL -> Color(0xFF10B981)
    Level.ELEVATED -> Color(0xFFF59E0B)
    Level.HIGH -> Color(0xFFF97316)
    Level.CRITICAL -> Color(0xFFEF4444)
}

fun AppointmentStatus.color(): Color = when (this) {
    AppointmentStatus.BOOKED -> Color(0xFF3B82F6)
    AppointmentStatus.CHECKED_IN -> Color(0xFF8B5CF6)
    AppointmentStatus.IN_CONSULT -> Color(0xFFF59E0B)
    AppointmentStatus.COMPLETED -> Color(0xFF10B981)
    AppointmentStatus.CANCELLED -> Color(0xFFEF4444)
    AppointmentStatus.NO_SHOW -> Color(0xFF94A3B8)
}

fun WardKind.color(): Color = when (this) {
    WardKind.GENERAL -> Color(0xFF0EA5E9)
    WardKind.ICU -> Color(0xFFEF4444)
    WardKind.PRIVATE -> Color(0xFF8B5CF6)
    WardKind.PEDIATRIC -> Color(0xFFF59E0B)
    WardKind.MATERNITY -> Color(0xFFEC4899)
    WardKind.EMERGENCY -> Color(0xFFF97316)
}

/** "9:05 PM" for an epoch-millis timestamp, in the device's time zone. */
@OptIn(ExperimentalTime::class)
fun timeOfDay(epochMillis: Long): String {
    val t = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault())
    return Dates.time12(t.hour * 60 + t.minute)
}
