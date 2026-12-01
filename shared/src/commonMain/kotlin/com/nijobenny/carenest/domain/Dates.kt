package com.nijobenny.carenest.domain

/**
 * Calendar maths on epoch days (days since 1970-01-01) and minutes of the day.
 * Pure Kotlin, so it behaves the same on Android and iOS and is easy to unit-test.
 */
data class CivilDate(val year: Int, val month: Int, val day: Int)

object Dates {
    /** Howard Hinnant's days-from-civil algorithm. */
    fun civil(epochDay: Int): CivilDate {
        val z = epochDay + 719_468
        val era = (if (z >= 0) z else z - 146_096) / 146_097
        val doe = z - era * 146_097
        val yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365
        val y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = if (mp < 10) mp + 3 else mp - 9
        return CivilDate(if (m <= 2) y + 1 else y, m, d)
    }

    fun epochDay(year: Int, month: Int, day: Int): Int {
        val y = if (month <= 2) year - 1 else year
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val mp = if (month > 2) month - 3 else month + 9
        val doy = (153 * mp + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146_097 + doe - 719_468
    }

    /** 0 = Monday … 6 = Sunday. 1970-01-01 was a Thursday. */
    fun weekday(epochDay: Int): Int = ((epochDay + 3) % 7 + 7) % 7

    /** "9:40 AM" */
    fun time12(minute: Int): String {
        val h = (minute / 60) % 24
        val m = minute % 60
        val hour12 = if (h % 12 == 0) 12 else h % 12
        return "$hour12:${m.toString().padStart(2, '0')} ${if (h < 12) "AM" else "PM"}"
    }

    /** "08:00" for alarms and inputs. */
    fun time24(minute: Int): String =
        "${(minute / 60).toString().padStart(2, '0')}:${(minute % 60).toString().padStart(2, '0')}"
}

/** A moment as the app sees it: the local day and minute. */
data class LocalMoment(val day: Int, val minute: Int) : Comparable<LocalMoment> {
    override fun compareTo(other: LocalMoment): Int =
        compareValuesBy(this, other, { it.day }, { it.minute })
}
