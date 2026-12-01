package com.nijobenny.carenest.platform

/** One repeating daily notification for a medicine dose. */
data class ReminderSpec(
    val id: String,
    val minute: Int,
    val title: String,
    val body: String,
    /** First and last epoch day the reminder should fire (last = -1 for ongoing). */
    val firstDay: Int,
    val lastDay: Int,
)

/**
 * Schedules local notifications for medicine doses. [sync] replaces every reminder
 * previously booked by the app, so it can be called whenever the medicine list changes.
 */
expect object Reminders {
    fun sync(reminders: List<ReminderSpec>)
    fun cancelAll()
}
