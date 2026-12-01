package com.nijobenny.carenest.model

import kotlinx.serialization.Serializable

/*
 * Firestore documents. Every field has a default so older documents (or documents written by
 * another app version) still decode. Dates are stored as epoch days and minutes of the day,
 * which keeps queries simple and avoids time-zone surprises.
 */

@Serializable
enum class Role { PATIENT, DOCTOR, ADMIN }

@Serializable
enum class Specialty(val emoji: String) {
    GENERAL("🩺"),
    CARDIOLOGY("❤️"),
    DERMATOLOGY("🧴"),
    PEDIATRICS("🧸"),
    GYNECOLOGY("🤰"),
    ORTHOPEDICS("🦴"),
    NEUROLOGY("🧠"),
    ENT("👂"),
    OPHTHALMOLOGY("👁️"),
    PSYCHIATRY("🧘"),
    DENTAL("🦷"),
    DIABETOLOGY("🩸"),
    AYURVEDA("🌿"),
}

@Serializable
data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: Role = Role.PATIENT,
    val gender: String = "",
    val birthYear: Int = 0,
    val bloodGroup: String = "",
    val heightCm: Int = 0,
    val allergies: String = "",
    val conditions: String = "",
    val city: String = "",
    val emergencyName: String = "",
    val emergencyPhone: String = "",
    /** Ayushman Bharat Health Account number (14 digits). */
    val abhaId: String = "",
    /** For doctors: their entry in the doctors collection. */
    val doctorId: String = "",
    /** For doctors and hospital admins. */
    val hospitalId: String = "",
    val createdAt: Long = 0,
)

@Serializable
data class Hospital(
    val id: String = "",
    val name: String = "",
    val city: String = "",
    val area: String = "",
    val phone: String = "",
    val rating: Double = 0.0,
    val beds: Int = 0,
    val emoji: String = "🏥",
    val since: Int = 0,
    val nabh: Boolean = false,
    val emergency: Boolean = true,
)

@Serializable
data class Doctor(
    val id: String = "",
    val name: String = "",
    val specialty: Specialty = Specialty.GENERAL,
    val qualification: String = "",
    val experienceYears: Int = 0,
    val rating: Double = 0.0,
    val reviews: Int = 0,
    val clinicFee: Int = 0,
    val videoFee: Int = 0,
    val languages: List<String> = emptyList(),
    val hospitalId: String = "",
    val hospitalName: String = "",
    val city: String = "",
    val about: String = "",
    val available: Boolean = true,
    val gender: String = "F",
    val startMinute: Int = 9 * 60,
    val endMinute: Int = 17 * 60,
    val slotMinutes: Int = 20,
    /** 0 = Monday … 6 = Sunday. */
    val offDays: List<Int> = listOf(6),
    val patients: Int = 0,
)

@Serializable
enum class ConsultType { VIDEO, CLINIC }

@Serializable
enum class AppointmentStatus { BOOKED, CHECKED_IN, IN_CONSULT, COMPLETED, CANCELLED, NO_SHOW }

@Serializable
data class Appointment(
    val id: String = "",
    val patientUid: String = "",
    val patientName: String = "",
    val patientAge: Int = 0,
    val patientGender: String = "",
    val patientPhone: String = "",
    val doctorId: String = "",
    val doctorName: String = "",
    val specialty: Specialty = Specialty.GENERAL,
    val hospitalId: String = "",
    val hospitalName: String = "",
    val day: Int = 0,
    val minute: Int = 0,
    val type: ConsultType = ConsultType.CLINIC,
    val status: AppointmentStatus = AppointmentStatus.BOOKED,
    val reason: String = "",
    val fee: Int = 0,
    val paid: Boolean = false,
    val payment: String = "",
    val token: Int = 0,
    val prescriptionId: String = "",
    val createdAt: Long = 0,
    val rating: Int = 0,
)

/** Booked minutes for one doctor on one day; public, so patients never read others' appointments. */
@Serializable
data class SlotDay(
    val id: String = "",
    val doctorId: String = "",
    val day: Int = 0,
    val taken: List<Int> = emptyList(),
)

@Serializable
data class ChatMessage(
    val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val at: Long = 0,
    val fromDoctor: Boolean = false,
)

@Serializable
data class RxItem(
    val name: String = "",
    val dose: String = "",
    val morning: Boolean = false,
    val noon: Boolean = false,
    val night: Boolean = false,
    val beforeFood: Boolean = false,
    val days: Int = 5,
    val note: String = "",
)

@Serializable
data class Prescription(
    val id: String = "",
    val appointmentId: String = "",
    val patientUid: String = "",
    val patientName: String = "",
    val patientAge: Int = 0,
    val patientGender: String = "",
    val doctorId: String = "",
    val doctorName: String = "",
    val doctorQualification: String = "",
    val specialty: Specialty = Specialty.GENERAL,
    val hospitalName: String = "",
    val diagnosis: String = "",
    val items: List<RxItem> = emptyList(),
    val advice: String = "",
    val followUpDays: Int = 0,
    val day: Int = 0,
    val createdAt: Long = 0,
)

@Serializable
enum class MedForm(val emoji: String) {
    TABLET("💊"), CAPSULE("💊"), SYRUP("🧪"), DROPS("💧"), INJECTION("💉"), INHALER("🌬️"), CREAM("🧴"),
}

@Serializable
data class Medicine(
    val id: String = "",
    val name: String = "",
    val dose: String = "",
    val form: MedForm = MedForm.TABLET,
    /** Minutes of the day, e.g. 8:00 → 480. */
    val times: List<Int> = emptyList(),
    val beforeFood: Boolean = false,
    val startDay: Int = 0,
    /** 0 means "ongoing". */
    val days: Int = 0,
    val stock: Int = 0,
    val note: String = "",
    val active: Boolean = true,
    val prescriptionId: String = "",
    val color: Int = 0,
)

@Serializable
enum class DoseStatus { TAKEN, SKIPPED }

@Serializable
data class DoseLog(
    val id: String = "",
    val medicineId: String = "",
    val day: Int = 0,
    val minute: Int = 0,
    val status: DoseStatus = DoseStatus.TAKEN,
    val at: Long = 0,
)

@Serializable
enum class VitalType(val emoji: String, val unit: String) {
    BLOOD_PRESSURE("🩺", "mmHg"),
    SUGAR("🩸", "mg/dL"),
    HEART_RATE("💓", "bpm"),
    SPO2("🫁", "%"),
    WEIGHT("⚖️", "kg"),
    TEMPERATURE("🌡️", "°F"),
}

@Serializable
enum class SugarContext { FASTING, AFTER_MEAL, RANDOM }

@Serializable
data class VitalEntry(
    val id: String = "",
    val type: VitalType = VitalType.BLOOD_PRESSURE,
    val value: Double = 0.0,
    /** Diastolic pressure for blood pressure; unused otherwise. */
    val value2: Double = 0.0,
    val sugarContext: SugarContext = SugarContext.FASTING,
    val day: Int = 0,
    val minute: Int = 0,
    val at: Long = 0,
    val note: String = "",
)

@Serializable
data class LabResult(
    val name: String = "",
    val value: Double = 0.0,
    val unit: String = "",
    val low: Double = 0.0,
    val high: Double = 0.0,
)

@Serializable
data class LabReport(
    val id: String = "",
    val title: String = "",
    val lab: String = "",
    val category: String = "",
    val day: Int = 0,
    val results: List<LabResult> = emptyList(),
    val doctorNote: String = "",
)

@Serializable
enum class WardKind(val emoji: String) { GENERAL("🛏️"), ICU("🫀"), PRIVATE("🚪"), PEDIATRIC("🧸"), MATERNITY("🤱"), EMERGENCY("🚑") }

@Serializable
data class Bed(
    val number: String = "",
    val patientName: String = "",
    val since: Int = 0,
    val note: String = "",
) {
    val occupied: Boolean get() = patientName.isNotBlank()
}

@Serializable
data class Ward(
    val id: String = "",
    val hospitalId: String = "",
    val name: String = "",
    val kind: WardKind = WardKind.GENERAL,
    val floor: Int = 1,
    val beds: List<Bed> = emptyList(),
)
