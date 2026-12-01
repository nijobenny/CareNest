package com.nijobenny.carenest.i18n

import com.nijobenny.carenest.data.AuthError
import com.nijobenny.carenest.domain.Level
import com.nijobenny.carenest.model.AppointmentStatus
import com.nijobenny.carenest.model.ConsultType
import com.nijobenny.carenest.model.MedForm
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.model.Specialty
import com.nijobenny.carenest.model.SugarContext
import com.nijobenny.carenest.model.VitalType
import com.nijobenny.carenest.model.WardKind
import com.nijobenny.carenest.ui.theme.ThemeMode

fun Strings.label(sp: Specialty): String = when (sp) {
    Specialty.GENERAL -> spGeneral
    Specialty.CARDIOLOGY -> spCardiology
    Specialty.DERMATOLOGY -> spDermatology
    Specialty.PEDIATRICS -> spPediatrics
    Specialty.GYNECOLOGY -> spGynecology
    Specialty.ORTHOPEDICS -> spOrthopedics
    Specialty.NEUROLOGY -> spNeurology
    Specialty.ENT -> spEnt
    Specialty.OPHTHALMOLOGY -> spOphthalmology
    Specialty.PSYCHIATRY -> spPsychiatry
    Specialty.DENTAL -> spDental
    Specialty.DIABETOLOGY -> spDiabetology
    Specialty.AYURVEDA -> spAyurveda
}

fun Strings.label(status: AppointmentStatus): String = when (status) {
    AppointmentStatus.BOOKED -> stBooked
    AppointmentStatus.CHECKED_IN -> stCheckedIn
    AppointmentStatus.IN_CONSULT -> stInConsult
    AppointmentStatus.COMPLETED -> stCompleted
    AppointmentStatus.CANCELLED -> stCancelled
    AppointmentStatus.NO_SHOW -> stNoShow
}

fun Strings.label(type: ConsultType): String = when (type) {
    ConsultType.VIDEO -> videoConsult
    ConsultType.CLINIC -> clinicVisit
}

fun Strings.label(type: VitalType): String = when (type) {
    VitalType.BLOOD_PRESSURE -> bloodPressure
    VitalType.SUGAR -> bloodSugar
    VitalType.HEART_RATE -> heartRate
    VitalType.SPO2 -> oxygen
    VitalType.WEIGHT -> weight
    VitalType.TEMPERATURE -> temperature
}

fun Strings.label(level: Level): String = when (level) {
    Level.LOW -> lvLow
    Level.NORMAL -> lvNormal
    Level.ELEVATED -> lvElevated
    Level.HIGH -> lvHigh
    Level.CRITICAL -> lvCritical
}

fun Strings.label(context: SugarContext): String = when (context) {
    SugarContext.FASTING -> fasting
    SugarContext.AFTER_MEAL -> afterMeal
    SugarContext.RANDOM -> randomTest
}

fun Strings.label(form: MedForm): String = when (form) {
    MedForm.TABLET -> fTablet
    MedForm.CAPSULE -> fCapsule
    MedForm.SYRUP -> fSyrup
    MedForm.DROPS -> fDrops
    MedForm.INJECTION -> fInjection
    MedForm.INHALER -> fInhaler
    MedForm.CREAM -> fCream
}

fun Strings.label(kind: WardKind): String = when (kind) {
    WardKind.GENERAL -> wGeneral
    WardKind.ICU -> wIcu
    WardKind.PRIVATE -> wPrivate
    WardKind.PEDIATRIC -> wPediatric
    WardKind.MATERNITY -> wMaternity
    WardKind.EMERGENCY -> wEmergency
}

fun Strings.label(role: Role): String = when (role) {
    Role.PATIENT -> rolePatient
    Role.DOCTOR -> roleDoctor
    Role.ADMIN -> roleAdmin
}

fun Strings.label(error: AuthError): String = when (error) {
    AuthError.INVALID_CREDENTIALS -> errCredentials
    AuthError.EMAIL_IN_USE -> errEmailInUse
    AuthError.WEAK_PASSWORD -> errWeakPassword
    AuthError.INVALID_EMAIL -> errInvalidEmail
    AuthError.NETWORK -> errNetwork
    AuthError.UNKNOWN -> errUnknown
}

fun Strings.label(mode: ThemeMode): String = when (mode) {
    ThemeMode.System -> themeSystem
    ThemeMode.Light -> themeLight
    ThemeMode.Dark -> themeDark
}
