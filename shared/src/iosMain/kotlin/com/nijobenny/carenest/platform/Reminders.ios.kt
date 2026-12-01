package com.nijobenny.carenest.platform

import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter

/** Daily repeating local notifications (UserNotifications framework). */
actual object Reminders {
    private const val PREFIX = "carenest-"

    actual fun sync(reminders: List<ReminderSpec>) {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.removeAllPendingNotificationRequests()
        reminders.forEach { r ->
            val content = UNMutableNotificationContent()
            content.setTitle(r.title)
            content.setBody(r.body)
            content.setSound(UNNotificationSound.defaultSound())
            val components = NSDateComponents()
            components.hour = (r.minute / 60).toLong()
            components.minute = (r.minute % 60).toLong()
            val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(components, true)
            val request = UNNotificationRequest.requestWithIdentifier(PREFIX + r.id, content, trigger)
            center.addNotificationRequest(request, null)
        }
    }

    actual fun cancelAll() {
        UNUserNotificationCenter.currentNotificationCenter().removeAllPendingNotificationRequests()
    }
}
