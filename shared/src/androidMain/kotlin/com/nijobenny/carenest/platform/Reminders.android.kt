package com.nijobenny.carenest.platform

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.util.Calendar

@Serializable
internal data class StoredReminder(
    val id: String,
    val minute: Int,
    val title: String,
    val body: String,
    val firstDay: Int,
    val lastDay: Int,
)

/**
 * Medicine reminders with AlarmManager. Each reminder fires once; the receiver shows the
 * notification and books the next day's alarm. The list is saved so alarms survive reboots.
 */
actual object Reminders {
    private const val PREFS = "carenest_reminders"
    private const val KEY = "list"
    const val CHANNEL = "medicine_reminders"
    internal const val EXTRA_ID = "reminder_id"
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(StoredReminder.serializer())

    private val context: Context? get() = if (AndroidContextHolder.isReady) AndroidContextHolder.context else null

    actual fun sync(reminders: List<ReminderSpec>) {
        val ctx = context ?: return
        cancelAll()
        val stored = reminders.map { StoredReminder(it.id, it.minute, it.title, it.body, it.firstDay, it.lastDay) }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, json.encodeToString(serializer, stored)).apply()
        stored.forEach { schedule(ctx, it) }
    }

    actual fun cancelAll() {
        val ctx = context ?: return
        load(ctx).forEach { r -> alarmManager(ctx).cancel(pendingIntent(ctx, r.id)) }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }

    internal fun load(ctx: Context): List<StoredReminder> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
        return runCatching { json.decodeFromString(serializer, raw) }.getOrDefault(emptyList())
    }

    internal fun rescheduleAll(ctx: Context) {
        load(ctx).forEach { schedule(ctx, it) }
    }

    internal fun fire(ctx: Context, id: String) {
        val reminder = load(ctx).firstOrNull { it.id == id } ?: return
        val today = todayEpochDay()
        if (today >= reminder.firstDay && (reminder.lastDay == -1 || today <= reminder.lastDay)) {
            showNotification(ctx, reminder)
        }
        schedule(ctx, reminder)
    }

    private fun schedule(ctx: Context, r: StoredReminder) {
        val now = Calendar.getInstance()
        val at = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, r.minute / 60)
            set(Calendar.MINUTE, r.minute % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        if (r.lastDay != -1 && epochDay(at) > r.lastDay) return
        val manager = alarmManager(ctx)
        val pi = pendingIntent(ctx, r.id)
        val exact = Build.VERSION.SDK_INT < 31 || manager.canScheduleExactAlarms()
        if (exact) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.timeInMillis, pi)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.timeInMillis, pi)
        }
    }

    private fun showNotification(ctx: Context, r: StoredReminder) {
        val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26 && manager.getNotificationChannel(CHANNEL) == null) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Medicine reminders", NotificationManager.IMPORTANCE_HIGH))
        }
        val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)
        val contentIntent = launch?.let { PendingIntent.getActivity(ctx, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) }
        val icon = ctx.resources.getIdentifier("ic_stat_carenest", "drawable", ctx.packageName).takeIf { it != 0 } ?: ctx.applicationInfo.icon
        val notification = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(icon)
            .setContentTitle(r.title)
            .setContentText(r.body)
            .setColor(0xFFE11D48.toInt())
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .apply { if (contentIntent != null) setContentIntent(contentIntent) }
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(r.id.hashCode(), notification) }
    }

    private fun alarmManager(ctx: Context) = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun pendingIntent(ctx: Context, id: String): PendingIntent {
        val intent = Intent(ctx, ReminderReceiver::class.java).putExtra(EXTRA_ID, id).setAction("carenest.reminder.$id")
        return PendingIntent.getBroadcast(ctx, id.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun epochDay(c: Calendar): Int {
        val utc = c.timeInMillis + c.get(Calendar.ZONE_OFFSET) + c.get(Calendar.DST_OFFSET)
        return Math.floorDiv(utc, 86_400_000L).toInt()
    }

    private fun todayEpochDay(): Int = epochDay(Calendar.getInstance())
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(Reminders.EXTRA_ID) ?: return
        Reminders.fire(context.applicationContext, id)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.rescheduleAll(context.applicationContext)
    }
}
