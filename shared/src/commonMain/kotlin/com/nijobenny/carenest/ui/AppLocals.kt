package com.nijobenny.carenest.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.nijobenny.carenest.data.HealthRepository
import com.nijobenny.carenest.domain.LocalMoment
import com.nijobenny.carenest.model.Appointment
import com.nijobenny.carenest.model.Doctor
import com.nijobenny.carenest.model.Medicine
import com.nijobenny.carenest.model.VitalType
import com.nijobenny.carenest.platform.currentTimeMillis

/** Screens pushed above the tabs. */
sealed interface Route {
    data class DoctorDetail(val doctorId: String, val reschedule: Appointment? = null) : Route
    data class BookingDone(val appointmentId: String) : Route
    data class AppointmentDetail(val id: String) : Route
    data class ConsultRoom(val appointmentId: String) : Route
    data class Chat(val appointmentId: String) : Route
    data class PrescriptionDetail(val id: String) : Route
    data class WritePrescription(val appointmentId: String) : Route
    data class MedicineForm(val medicine: Medicine? = null) : Route
    data class VitalDetail(val type: VitalType) : Route
    data class ReportDetail(val id: String) : Route
    data class HospitalDetail(val id: String) : Route
    data class DoctorForm(val doctor: Doctor? = null) : Route
    data class Doctors(val specialty: String? = null) : Route
    data object Hospitals : Route
    data object Records : Route
    data object EditProfile : Route
    data object Settings : Route
    data object Language : Route
    data object Emergency : Route
}

/** A tiny back stack: no navigation library needed, and it works the same on Android and iOS. */
class Navigator {
    val stack = mutableStateListOf<Route>()

    val top: Route? get() = stack.lastOrNull()

    fun push(route: Route) {
        stack.add(route)
    }

    fun pop() {
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
    }

    /** Replaces the top screen, e.g. booking → confirmation. */
    fun replace(route: Route) {
        pop()
        push(route)
    }

    fun clear() {
        stack.clear()
    }
}

enum class ToastKind { Success, Error, Info, Reminder }

data class Toast(val id: Long, val message: String, val kind: ToastKind)

/** One banner at a time at the top of the screen. */
class ToastHost {
    var current by mutableStateOf<Toast?>(null)
        private set

    fun success(message: String) = show(message, ToastKind.Success)
    fun error(message: String) = show(message, ToastKind.Error)
    fun info(message: String) = show(message, ToastKind.Info)
    fun reminder(message: String) = show(message, ToastKind.Reminder)

    fun dismiss() {
        current = null
    }

    private fun show(message: String, kind: ToastKind) {
        current = Toast(currentTimeMillis(), message, kind)
    }
}

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("Navigator not provided") }
val LocalSession = staticCompositionLocalOf<SessionViewModel> { error("Session not provided") }
val LocalRepo = staticCompositionLocalOf<HealthRepository> { error("Repository not provided") }
val LocalToast = staticCompositionLocalOf<ToastHost> { error("Toast host not provided") }

/** The current local day and minute, refreshed every 30 seconds by the app root. */
val LocalNow = staticCompositionLocalOf { LocalMoment(0, 0) }
