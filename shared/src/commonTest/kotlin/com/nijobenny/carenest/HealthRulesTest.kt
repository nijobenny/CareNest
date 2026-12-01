package com.nijobenny.carenest

import com.nijobenny.carenest.domain.Booking
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.domain.HealthRules
import com.nijobenny.carenest.domain.Ids
import com.nijobenny.carenest.domain.Level
import com.nijobenny.carenest.domain.LocalMoment
import com.nijobenny.carenest.domain.Money
import com.nijobenny.carenest.domain.Prescribing
import com.nijobenny.carenest.domain.Schedule
import com.nijobenny.carenest.model.Doctor
import com.nijobenny.carenest.model.DoseLog
import com.nijobenny.carenest.model.DoseStatus
import com.nijobenny.carenest.model.Medicine
import com.nijobenny.carenest.model.SugarContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HealthRulesTest {

    @Test
    fun calendarRoundTrips() {
        val day = Dates.epochDay(2026, 12, 1)
        assertEquals(20_788, day)
        val c = Dates.civil(day)
        assertEquals(2026, c.year)
        assertEquals(12, c.month)
        assertEquals(1, c.day)
        // 1 Dec 2026 is a Tuesday.
        assertEquals(1, Dates.weekday(day))
        assertEquals(Dates.epochDay(2024, 3, 1), Dates.epochDay(2024, 2, 29) + 1)
    }

    @Test
    fun formatsTimes() {
        assertEquals("12:00 AM", Dates.time12(0))
        assertEquals("9:05 AM", Dates.time12(9 * 60 + 5))
        assertEquals("12:30 PM", Dates.time12(12 * 60 + 30))
        assertEquals("21:00", Dates.time24(21 * 60))
    }

    @Test
    fun bloodPressureCategories() {
        assertEquals(Level.NORMAL, HealthRules.bloodPressure(115, 75))
        assertEquals(Level.ELEVATED, HealthRules.bloodPressure(125, 78))
        assertEquals(Level.ELEVATED, HealthRules.bloodPressure(132, 84))
        assertEquals(Level.HIGH, HealthRules.bloodPressure(150, 95))
        assertEquals(Level.CRITICAL, HealthRules.bloodPressure(190, 110))
        assertEquals(Level.LOW, HealthRules.bloodPressure(85, 55))
    }

    @Test
    fun sugarDependsOnContext() {
        assertEquals(Level.NORMAL, HealthRules.sugar(92, SugarContext.FASTING))
        assertEquals(Level.ELEVATED, HealthRules.sugar(110, SugarContext.FASTING))
        assertEquals(Level.HIGH, HealthRules.sugar(130, SugarContext.FASTING))
        assertEquals(Level.NORMAL, HealthRules.sugar(130, SugarContext.AFTER_MEAL))
        assertEquals(Level.LOW, HealthRules.sugar(65, SugarContext.RANDOM))
    }

    @Test
    fun bmiUsesAsianCutOffs() {
        val bmi = HealthRules.bmi(70.0, 170)!!
        assertEquals(24.2, bmi)
        assertEquals(Level.ELEVATED, HealthRules.bmiLevel(bmi))
    }

    @Test
    fun rupeesUseIndianGrouping() {
        assertEquals("₹500", Money.rupees(500))
        assertEquals("₹1,500", Money.rupees(1500))
        assertEquals("₹1,23,456", Money.rupees(123_456))
        assertEquals("₹12,34,56,789", Money.rupees(123_456_789L))
        assertEquals("₹1.5L", Money.compact(150_000))
    }

    @Test
    fun prescriptionPattern() {
        assertEquals("1-0-1", Prescribing.pattern(morning = true, noon = false, night = true))
        assertEquals(listOf(480, 1260), Prescribing.times(morning = true, noon = false, night = true))
    }

    @Test
    fun scheduleAndAdherence() {
        val med = Medicine(id = "m1", times = listOf(480, 1260), startDay = 100, days = 5)
        assertTrue(Schedule.isActiveOn(med, 104))
        assertFalse(Schedule.isActiveOn(med, 105))
        val logs = listOf(
            DoseLog(medicineId = "m1", day = 101, minute = 480, status = DoseStatus.TAKEN),
            DoseLog(medicineId = "m1", day = 101, minute = 1260, status = DoseStatus.SKIPPED),
        )
        assertEquals(2, Schedule.dosesFor(101, listOf(med), logs).size)
        // Days 100 and 101 were due before day 102: 4 doses, 1 taken.
        assertEquals(25, Schedule.adherence(102, listOf(med), logs, days = 2))
    }

    @Test
    fun freeSlotsSkipTakenPastAndLunch() {
        val doctor = Doctor(startMinute = 12 * 60, endMinute = 15 * 60, slotMinutes = 30, offDays = emptyList())
        val day = 20_788
        val slots = Booking.freeSlots(doctor, day, taken = listOf(14 * 60), now = LocalMoment(day, 12 * 60 + 10))
        // 12:00 is too soon, 13:00–13:59 is lunch, 14:00 is taken.
        assertEquals(listOf(12 * 60 + 30, 14 * 60 + 30), slots)
        val sunday = Doctor(offDays = listOf(Dates.weekday(day)))
        assertTrue(Booking.freeSlots(sunday, day, emptyList(), LocalMoment(day - 1, 0)).isEmpty())
    }

    @Test
    fun indianIds() {
        assertEquals("12-3456-7890-1234", Ids.formatAbha("12345678901234"))
        assertTrue(Ids.validIndianMobile("+91 98470 12345"))
        assertFalse(Ids.validIndianMobile("12345 67890"))
    }
}
