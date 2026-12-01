package com.nijobenny.carenest.ui.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.nijobenny.carenest.data.AppPrefs
import com.nijobenny.carenest.data.DataMode
import com.nijobenny.carenest.data.HealthRepository
import com.nijobenny.carenest.i18n.AppLanguage
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.platform.nowLocal
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalNow
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.LocalToast
import com.nijobenny.carenest.ui.Navigator
import com.nijobenny.carenest.ui.SessionState
import com.nijobenny.carenest.ui.SessionViewModel
import com.nijobenny.carenest.ui.ToastHost
import com.nijobenny.carenest.ui.components.AuroraBackground
import com.nijobenny.carenest.ui.theme.AccentTheme
import com.nijobenny.carenest.ui.theme.CareNestTheme
import com.nijobenny.carenest.ui.theme.ThemeMode

/**
 * Wraps a screen for a Compose preview: theme, language, sample data and a signed-in user
 * of the given [role] (or nobody, for the sign-in screens).
 */
@Composable
fun PreviewHost(
    role: Role? = Role.PATIENT,
    language: AppLanguage = AppLanguage.ENGLISH,
    dark: Boolean = false,
    content: @Composable () -> Unit,
) {
    val user = when (role) {
        Role.PATIENT -> PreviewData.patient
        Role.DOCTOR -> PreviewData.doctor
        Role.ADMIN -> PreviewData.admin
        null -> null
    }
    val repo = remember { HealthRepository(PreviewData.store(), PreviewAuth, DataMode.OFFLINE) }
    val session = remember(role, language, dark) {
        SessionViewModel(
            repo,
            AppPrefs(MemoryDataStore()),
            previewState = SessionState(
                ready = true,
                language = language,
                user = user,
                themeMode = if (dark) ThemeMode.Dark else ThemeMode.Light,
                accent = AccentTheme.Rose,
            ),
        )
    }
    CompositionLocalProvider(
        LocalSession provides session,
        LocalRepo provides repo,
        LocalNavigator provides remember { Navigator() },
        LocalToast provides remember { ToastHost() },
        LocalStrings provides language.strings,
        LocalNow provides nowLocal(),
        LocalLayoutDirection provides if (language.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        CareNestTheme(darkTheme = dark, accent = AccentTheme.Rose) {
            AuroraBackground {
                Box(Modifier.fillMaxSize()) { content() }
            }
        }
    }
}
