package com.nijobenny.carenest.platform

import androidx.compose.runtime.Composable
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.domain.LocalMoment
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** Current time in epoch milliseconds. */
expect fun currentTimeMillis(): Long

/** Absolute path of the DataStore preferences file for this platform. */
expect fun dataStoreFilePath(): String

/** Makes status/navigation bar icons dark on light themes and light on dark themes. */
@Composable
expect fun SystemBarsEffect(useDarkIcons: Boolean)

/** System back button / gesture (Android). No-op on iOS. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

/**
 * Returns a function that asks for permission to show notifications (Android 13+, iOS).
 * The callback receives whether notifications are allowed.
 */
@Composable
expect fun rememberNotificationPermission(onResult: (Boolean) -> Unit): () -> Unit

/**
 * True when the app was built with Firebase config (google-services.json on Android,
 * GoogleService-Info.plist + FirebaseApp.configure() on iOS). Otherwise the app runs on
 * its built-in offline store.
 */
expect fun firebaseConfigured(): Boolean

/** The local day and minute right now. */
@OptIn(ExperimentalTime::class)
fun nowLocal(): LocalMoment {
    val t = Instant.fromEpochMilliseconds(currentTimeMillis()).toLocalDateTime(TimeZone.currentSystemDefault())
    val parts = t.date.toString().split('-').mapNotNull { it.toIntOrNull() }
    val day = if (parts.size == 3) Dates.epochDay(parts[0], parts[1], parts[2]) else (currentTimeMillis() / 86_400_000L).toInt()
    return LocalMoment(day, t.hour * 60 + t.minute)
}
