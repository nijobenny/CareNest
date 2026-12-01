package com.nijobenny.carenest.domain

import com.nijobenny.carenest.model.Appointment
import com.nijobenny.carenest.model.AppointmentStatus
import com.nijobenny.carenest.model.Doctor
import com.nijobenny.carenest.model.DoseLog
import com.nijobenny.carenest.model.DoseStatus
import com.nijobenny.carenest.model.Medicine
import com.nijobenny.carenest.model.SugarContext
import com.nijobenny.carenest.model.VitalEntry
import com.nijobenny.carenest.model.VitalType
import kotlin.math.roundToInt

/** How a reading compares with the usual healthy range. */
enum class Level { LOW, NORMAL, ELEVATED, HIGH, CRITICAL }

object HealthRules {

    /**
     * Blood pressure categories (American Heart Association, also used by the
     * Indian Hypertension Guidelines). Very low pressure is flagged too.
     */
    fun bloodPressure(systolic: Int, diastolic: Int): Level = when {
        systolic > 180 || diastolic > 120 -> Level.CRITICAL
        systolic >= 140 || diastolic >= 90 -> Level.HIGH
        systolic >= 130 || diastolic >= 80 -> Level.ELEVATED
        systolic >= 120 -> Level.ELEVATED
        systolic < 90 || diastolic < 60 -> Level.LOW
        else -> Level.NORMAL
    }

    /** Blood glucose in mg/dL (ADA thresholds). */
    fun sugar(value: Int, context: SugarContext): Level = when {
        value < 54 -> Level.CRITICAL
        value < 70 -> Level.LOW
        context == SugarContext.FASTING -> when {
            value >= 126 -> Level.HIGH
            value >= 100 -> Level.ELEVATED
            else -> Level.NORMAL
        }
        else -> when {
            value >= 300 -> Level.CRITICAL
            value >= 200 -> Level.HIGH
            value >= 140 -> Level.ELEVATED
            else -> Level.NORMAL
        }
    }

    fun heartRate(bpm: Int): Level = when {
        bpm < 40 || bpm > 130 -> Level.CRITICAL
        bpm < 60 -> Level.LOW
        bpm > 100 -> Level.HIGH
        else -> Level.NORMAL
    }

    fun spo2(percent: Int): Level = when {
        percent < 90 -> Level.CRITICAL
        percent < 95 -> Level.LOW
        else -> Level.NORMAL
    }

    /** Body temperature in °F. */
    fun temperature(f: Double): Level = when {
        f >= 103.0 -> Level.CRITICAL
        f >= 100.4 -> Level.HIGH
        f > 99.0 -> Level.ELEVATED
        f < 95.0 -> Level.CRITICAL
        f < 97.0 -> Level.LOW
        else -> Level.NORMAL
    }

    /** BMI with the lower cut-offs recommended for Asian Indians (23 overweight, 25 obese). */
    fun bmi(weightKg: Double, heightCm: Int): Double? {
        if (heightCm <= 0 || weightKg <= 0) return null
        val m = heightCm / 100.0
        return ((weightKg / (m * m)) * 10).roundToInt() / 10.0
    }

    fun bmiLevel(bmi: Double): Level = when {
        bmi < 18.5 -> Level.LOW
        bmi < 23.0 -> Level.NORMAL
        bmi < 25.0 -> Level.ELEVATED
        else -> Level.HIGH
    }

    fun level(entry: VitalEntry, heightCm: Int = 0): Level = when (entry.type) {
        VitalType.BLOOD_PRESSURE -> bloodPressure(entry.value.roundToInt(), entry.value2.roundToInt())
        VitalType.SUGAR -> sugar(entry.value.roundToInt(), entry.sugarContext)
        VitalType.HEART_RATE -> heartRate(entry.value.roundToInt())
        VitalType.SPO2 -> spo2(entry.value.roundToInt())
        VitalType.TEMPERATURE -> temperature(entry.value)
        VitalType.WEIGHT -> bmi(entry.value, heightCm)?.let { bmiLevel(it) } ?: Level.NORMAL
    }

    /** Readings outside these bounds are almost certainly typing mistakes. */
    fun plausible(type: VitalType, value: Double, value2: Double = 0.0): Boolean = when (type) {
        VitalType.BLOOD_PRESSURE -> value in 50.0..260.0 && value2 in 30.0..160.0 && value > value2
        VitalType.SUGAR -> value in 20.0..600.0
        VitalType.HEART_RATE -> value in 25.0..250.0
        VitalType.SPO2 -> value in 50.0..100.0
        VitalType.WEIGHT -> value in 2.0..300.0
        VitalType.TEMPERATURE -> value in 90.0..110.0
    }

    fun format(entry: VitalEntry): String = when (entry.type) {
        VitalType.BLOOD_PRESSURE -> "${entry.value.roundToInt()}/${entry.value2.roundToInt()}"
        VitalType.WEIGHT, VitalType.TEMPERATURE -> oneDecimal(entry.value)
        else -> entry.value.roundToInt().toString()
    }

    fun oneDecimal(v: Double): String {
        val tenths = (v * 10).roundToInt()
        return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${kotlin.math.abs(tenths % 10)}"
    }
}

object Prescribing {
    /** Indian prescription shorthand: morning-noon-night, e.g. "1-0-1". */
    fun pattern(morning: Boolean, noon: Boolean, night: Boolean): String =
        listOf(morning, noon, night).joinToString("-") { if (it) "1" else "0" }

    /** Default reminder times for a pattern: 8 AM, 2 PM, 9 PM. */
    fun times(morning: Boolean, noon: Boolean, night: Boolean): List<Int> = buildList {
        if (morning) add(8 * 60)
        if (noon) add(14 * 60)
        if (night) add(21 * 60)
    }
}

/** One scheduled dose of a medicine on a given day. */
data class Dose(val medicine: Medicine, val minute: Int, val log: DoseLog?) {
    val key: String get() = "${medicine.id}_$minute"
}

object Schedule {
    fun isActiveOn(medicine: Medicine, day: Int): Boolean =
        medicine.active && day >= medicine.startDay && (medicine.days == 0 || day < medicine.startDay + medicine.days)

    /** Every dose for [day], in time order, with the log if one was recorded. */
    fun dosesFor(day: Int, medicines: List<Medicine>, logs: List<DoseLog>): List<Dose> {
        val byKey = logs.filter { it.day == day }.associateBy { "${it.medicineId}_${it.minute}" }
        return medicines
            .filter { isActiveOn(it, day) }
            .flatMap { m -> m.times.map { t -> Dose(m, t, byKey["${m.id}_$t"]) } }
            .sortedBy { it.minute }
    }

    /** Share of doses taken over the [days] days ending yesterday, 0..100 (null if nothing was due). */
    fun adherence(today: Int, medicines: List<Medicine>, logs: List<DoseLog>, days: Int = 7): Int? {
        var due = 0
        var taken = 0
        for (d in (today - days) until today) {
            dosesFor(d, medicines, logs).forEach { dose ->
                due++
                if (dose.log?.status == DoseStatus.TAKEN) taken++
            }
        }
        return if (due == 0) null else (taken * 100 / due)
    }

    fun logId(medicineId: String, day: Int, minute: Int) = "${medicineId}_${day}_$minute"
}

object Booking {
    /**
     * Free slots for [doctor] on [day]. Today's slots that are less than 15 minutes away are
     * dropped, and nothing is offered on the doctor's day off.
     */
    fun freeSlots(doctor: Doctor, day: Int, taken: Collection<Int>, now: LocalMoment): List<Int> {
        if (!doctor.available || Dates.weekday(day) in doctor.offDays || day < now.day) return emptyList()
        val step = doctor.slotMinutes.coerceAtLeast(5)
        return (doctor.startMinute until doctor.endMinute step step)
            .filter { it !in taken }
            .filter { day > now.day || it >= now.minute + 15 }
            // Lunch break.
            .filter { it !in (13 * 60) until (14 * 60) }
    }

    fun isUpcoming(a: Appointment, now: LocalMoment): Boolean =
        a.status in setOf(AppointmentStatus.BOOKED, AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_CONSULT) &&
            LocalMoment(a.day, a.minute + 30) >= now

    /** A video consult can be joined from 10 minutes before until an hour after its slot. */
    fun canJoin(a: Appointment, now: LocalMoment): Boolean {
        if (a.status == AppointmentStatus.CANCELLED || a.status == AppointmentStatus.COMPLETED) return false
        if (a.day != now.day) return false
        return now.minute in (a.minute - 10)..(a.minute + 60)
    }

    /** Patients can cancel until two hours before the slot. */
    fun canCancel(a: Appointment, now: LocalMoment): Boolean =
        a.status == AppointmentStatus.BOOKED && LocalMoment(a.day, a.minute - 120) > now

    /** GST does not apply to healthcare services in India; a small platform fee is added for video. */
    fun platformFee(videoConsult: Boolean): Int = if (videoConsult) 29 else 0
}

object Money {
    /** Indian digit grouping: ₹1,23,456. */
    fun rupees(amount: Long): String {
        val negative = amount < 0
        val digits = kotlin.math.abs(amount).toString()
        val grouped = if (digits.length <= 3) {
            digits
        } else {
            val last3 = digits.takeLast(3)
            val rest = digits.dropLast(3)
            rest.reversed().chunked(2).joinToString(",").reversed() + "," + last3
        }
        return (if (negative) "-₹" else "₹") + grouped
    }

    fun rupees(amount: Int): String = rupees(amount.toLong())

    /** "₹1.2L", "₹3.4Cr" for compact dashboard figures. */
    fun compact(amount: Long): String = when {
        amount >= 10_000_000 -> "₹" + HealthRules.oneDecimal(amount / 10_000_000.0) + "Cr"
        amount >= 100_000 -> "₹" + HealthRules.oneDecimal(amount / 100_000.0) + "L"
        amount >= 1_000 -> "₹" + HealthRules.oneDecimal(amount / 1_000.0) + "K"
        else -> rupees(amount)
    }
}

object Ids {
    /** 14-digit ABHA number shown as 12-3456-7890-1234. */
    fun formatAbha(raw: String): String {
        val d = raw.filter { it.isDigit() }.take(14)
        if (d.length < 14) return d
        return "${d.substring(0, 2)}-${d.substring(2, 6)}-${d.substring(6, 10)}-${d.substring(10, 14)}"
    }

    fun validIndianMobile(raw: String): Boolean {
        val d = raw.filter { it.isDigit() }.let { if (it.length == 12 && it.startsWith("91")) it.drop(2) else it }
        return d.length == 10 && d.first() in '6'..'9'
    }
}
