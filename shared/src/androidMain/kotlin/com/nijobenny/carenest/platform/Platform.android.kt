package com.nijobenny.carenest.platform

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.apps

/** Holds the application context (set once from MainActivity). */
object AndroidContextHolder {
    lateinit var context: Context
        private set

    val isReady: Boolean get() = ::context.isInitialized

    fun init(context: Context) {
        this.context = context.applicationContext
    }
}

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun dataStoreFilePath(): String =
    AndroidContextHolder.context.filesDir.resolve("carenest.preferences_pb").absolutePath

/** google-services.json makes FirebaseInitProvider create the default app at start-up. */
actual fun firebaseConfigured(): Boolean = try {
    Firebase.apps(AndroidContextHolder.context).isNotEmpty()
} catch (t: Throwable) {
    false
}

@Composable
actual fun SystemBarsEffect(useDarkIcons: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = view.context.findActivity()?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = useDarkIcons
            isAppearanceLightNavigationBars = useDarkIcons
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

@Composable
actual fun rememberNotificationPermission(onResult: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> onResult(granted) }
    return {
        if (Build.VERSION.SDK_INT < 33) {
            onResult(true)
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            onResult(true)
        } else {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
