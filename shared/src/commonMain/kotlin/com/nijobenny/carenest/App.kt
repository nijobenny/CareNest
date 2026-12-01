package com.nijobenny.carenest

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.i18n.AppLanguage
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.platform.PlatformBackHandler
import com.nijobenny.carenest.platform.ReminderSpec
import com.nijobenny.carenest.platform.Reminders
import com.nijobenny.carenest.platform.SystemBarsEffect
import com.nijobenny.carenest.platform.nowLocal
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalNow
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.LocalToast
import com.nijobenny.carenest.ui.Navigator
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.SessionViewModel
import com.nijobenny.carenest.ui.ToastHost
import com.nijobenny.carenest.ui.admin.DoctorFormScreen
import com.nijobenny.carenest.ui.appointments.AppointmentDetailScreen
import com.nijobenny.carenest.ui.appointments.ChatScreen
import com.nijobenny.carenest.ui.appointments.ConsultRoomScreen
import com.nijobenny.carenest.ui.auth.AuthScreen
import com.nijobenny.carenest.ui.auth.LanguageScreen
import com.nijobenny.carenest.ui.booking.BookingDoneScreen
import com.nijobenny.carenest.ui.booking.DoctorDetailScreen
import com.nijobenny.carenest.ui.booking.DoctorsScreen
import com.nijobenny.carenest.ui.booking.HospitalDetailScreen
import com.nijobenny.carenest.ui.booking.HospitalsScreen
import com.nijobenny.carenest.ui.components.RouteSurface
import com.nijobenny.carenest.ui.components.ToastBanner
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.doctor.WritePrescriptionScreen
import com.nijobenny.carenest.ui.health.MedicineFormScreen
import com.nijobenny.carenest.ui.health.RecordsScreen
import com.nijobenny.carenest.ui.health.ReportDetailScreen
import com.nijobenny.carenest.ui.health.VitalDetailScreen
import com.nijobenny.carenest.ui.main.MainScreen
import com.nijobenny.carenest.ui.profile.EditProfileScreen
import com.nijobenny.carenest.ui.profile.EmergencyScreen
import com.nijobenny.carenest.ui.profile.SettingsScreen
import com.nijobenny.carenest.ui.records.PrescriptionDetailScreen
import com.nijobenny.carenest.ui.splash.SplashIntro
import com.nijobenny.carenest.ui.theme.CareNestTheme
import com.nijobenny.carenest.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App() {
    val session: SessionViewModel = koinViewModel()
    val state by session.state.collectAsStateLifecycle()
    val navigator = remember { Navigator() }
    val toast = remember { ToastHost() }
    var showIntro by rememberSaveable { mutableStateOf(true) }
    var now by remember { mutableStateOf(nowLocal()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = nowLocal()
        }
    }

    val darkTheme = when (state.themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    SystemBarsEffect(useDarkIcons = !darkTheme && !showIntro)

    val user = state.user
    LaunchedEffect(user?.uid) { if (user == null) navigator.clear() }

    val language = state.language ?: AppLanguage.ENGLISH
    val strings = language.strings

    // Medicine reminders follow the patient's list, in their language.
    LaunchedEffect(user?.uid, user?.role, state.remindersOn, language) {
        if (user == null || user.role != Role.PATIENT || !state.remindersOn) {
            Reminders.cancelAll()
            return@LaunchedEffect
        }
        session.repo.medicines(user.uid).collect { meds ->
            val specs = meds.filter { it.active }.flatMap { m ->
                m.times.map { t ->
                    ReminderSpec(
                        id = "${m.id}_$t",
                        minute = t,
                        title = strings.reminderTitle.fmt(m.name),
                        body = strings.reminderBody.fmt(m.dose, Dates.time12(t)) + if (m.beforeFood) " · " + strings.beforeFood else "",
                        firstDay = m.startDay,
                        lastDay = if (m.days == 0) -1 else m.startDay + m.days - 1,
                    )
                }
            }
            Reminders.sync(specs.filter { s -> s.lastDay == -1 || s.lastDay >= nowLocal().day })
        }
    }

    PlatformBackHandler(enabled = navigator.stack.isNotEmpty()) { navigator.pop() }

    CompositionLocalProvider(
        LocalSession provides session,
        LocalRepo provides session.repo,
        LocalNavigator provides navigator,
        LocalToast provides toast,
        LocalStrings provides strings,
        LocalNow provides now,
        LocalLayoutDirection provides if (language.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        CareNestTheme(darkTheme = darkTheme, accent = state.accent) {
            Box(Modifier.fillMaxSize()) {
                if (state.ready) {
                    val stage = when {
                        state.language == null -> 0
                        user == null -> 1
                        else -> 2 + (user.role.ordinal)
                    }
                    AnimatedContent(
                        targetState = stage,
                        transitionSpec = {
                            (fadeIn(tween(500)) + scaleIn(tween(500, easing = FastOutSlowInEasing), initialScale = 0.94f)) togetherWith
                                (fadeOut(tween(250)) + scaleOut(tween(250), targetScale = 1.04f))
                        },
                        label = "root",
                    ) { s ->
                        when (s) {
                            0 -> LanguageScreen(onboarding = true)
                            1 -> AuthScreen()
                            else -> MainScreen()
                        }
                    }
                }

                // Pushed screens slide over the tabs.
                AnimatedContent(
                    targetState = navigator.stack.toList(),
                    transitionSpec = {
                        val forward = targetState.size >= initialState.size
                        (slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { if (forward) it else -it / 3 } + fadeIn(tween(250))) togetherWith
                            (slideOutHorizontally(tween(330, easing = FastOutSlowInEasing)) { if (forward) -it / 3 else it } + fadeOut(tween(250)))
                    },
                    label = "routes",
                ) { stack ->
                    val route = stack.lastOrNull()
                    if (route != null) {
                        RouteSurface { RouteContent(route) }
                    }
                }

                ToastBanner(
                    toast = toast.current,
                    onDismiss = { toast.dismiss() },
                    onOpen = { toast.dismiss() },
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                AnimatedVisibility(
                    visible = showIntro,
                    enter = fadeIn(tween(0)),
                    exit = fadeOut(tween(500)) + scaleOut(targetScale = 1.08f, animationSpec = tween(500)),
                ) {
                    SplashIntro(onFinished = { showIntro = false })
                }
            }
        }
    }
}

@Composable
private fun RouteContent(route: Route) {
    when (route) {
        is Route.DoctorDetail -> DoctorDetailScreen(route.doctorId, route.reschedule)
        is Route.BookingDone -> BookingDoneScreen(route.appointmentId)
        is Route.AppointmentDetail -> AppointmentDetailScreen(route.id)
        is Route.ConsultRoom -> ConsultRoomScreen(route.appointmentId)
        is Route.Chat -> ChatScreen(route.appointmentId)
        is Route.PrescriptionDetail -> PrescriptionDetailScreen(route.id)
        is Route.WritePrescription -> WritePrescriptionScreen(route.appointmentId)
        is Route.MedicineForm -> MedicineFormScreen(route.medicine)
        is Route.VitalDetail -> VitalDetailScreen(route.type)
        is Route.ReportDetail -> ReportDetailScreen(route.id)
        is Route.HospitalDetail -> HospitalDetailScreen(route.id)
        is Route.DoctorForm -> DoctorFormScreen(route.doctor)
        is Route.Doctors -> DoctorsScreen(route.specialty, pushed = true)
        Route.Hospitals -> HospitalsScreen()
        Route.Records -> RecordsScreen(pushed = true)
        Route.EditProfile -> EditProfileScreen()
        Route.Settings -> SettingsScreen()
        Route.Language -> LanguageScreen(onboarding = false)
        Route.Emergency -> EmergencyScreen()
    }
}
