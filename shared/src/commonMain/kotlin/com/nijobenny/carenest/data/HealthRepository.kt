package com.nijobenny.carenest.data

import com.nijobenny.carenest.domain.Prescribing
import com.nijobenny.carenest.domain.Schedule
import com.nijobenny.carenest.model.Appointment
import com.nijobenny.carenest.model.AppointmentStatus
import com.nijobenny.carenest.model.ChatMessage
import com.nijobenny.carenest.model.Doctor
import com.nijobenny.carenest.model.DoseLog
import com.nijobenny.carenest.model.DoseStatus
import com.nijobenny.carenest.model.Hospital
import com.nijobenny.carenest.model.LabReport
import com.nijobenny.carenest.model.MedForm
import com.nijobenny.carenest.model.Medicine
import com.nijobenny.carenest.model.Prescription
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.model.SlotDay
import com.nijobenny.carenest.model.UserProfile
import com.nijobenny.carenest.model.VitalEntry
import com.nijobenny.carenest.model.Ward
import com.nijobenny.carenest.platform.currentTimeMillis
import com.nijobenny.carenest.platform.nowLocal
import kotlinx.coroutines.flow.Flow

enum class DataMode { FIREBASE, OFFLINE }

class SlotTakenException : Exception("slot taken")

/**
 * Everything the screens read and write. Works on top of any [DocStore], so the same code
 * runs on Cloud Firestore and on the offline demo store.
 */
class HealthRepository(
    private val store: DocStore,
    val auth: AuthService,
    val mode: DataMode,
) {
    private object Paths {
        const val USERS = "users"
        const val HOSPITALS = "hospitals"
        const val DOCTORS = "doctors"
        const val APPOINTMENTS = "appointments"
        const val SLOTS = "slots"
        const val PRESCRIPTIONS = "prescriptions"
        const val WARDS = "wards"
        const val META = "meta"
        fun messages(appointmentId: String) = "appointments/$appointmentId/messages"
        fun medicines(uid: String) = "users/$uid/medicines"
        fun doses(uid: String) = "users/$uid/doses"
        fun vitals(uid: String) = "users/$uid/vitals"
        fun reports(uid: String) = "users/$uid/reports"
    }

    // ---------- Accounts ----------

    suspend fun profile(uid: String): UserProfile? = store.get(Paths.USERS, uid, UserProfile.serializer())

    fun observeProfile(uid: String): Flow<UserProfile?> = store.observeDoc(Paths.USERS, uid, UserProfile.serializer())

    suspend fun saveProfile(profile: UserProfile) = store.put(Paths.USERS, profile.uid, UserProfile.serializer(), profile)

    suspend fun signIn(email: String, password: String): UserProfile {
        val uid = auth.signIn(email, password)
        return profile(uid) ?: UserProfile(uid = uid, email = email.trim(), name = email.substringBefore('@'), createdAt = currentTimeMillis())
            .also { saveProfile(it) }
    }

    suspend fun signUp(name: String, email: String, password: String, phone: String): UserProfile {
        validate(email, password)
        val uid = auth.signUp(email, password)
        val profile = UserProfile(uid = uid, name = name.trim(), email = email.trim(), phone = phone.trim(), role = Role.PATIENT, createdAt = currentTimeMillis())
        saveProfile(profile)
        return profile
    }

    /** Signs in to one of the demo accounts, creating it the first time. Sample data is added by [prepare]. */
    suspend fun demoSignIn(account: DemoAccount): UserProfile {
        val uid = try {
            auth.signIn(account.email, DemoAccounts.PASSWORD)
        } catch (e: AuthException) {
            if (e.reason == AuthError.INVALID_CREDENTIALS) auth.signUp(account.email, DemoAccounts.PASSWORD) else throw e
        }
        return profile(uid) ?: account.profile(uid).also { saveProfile(it) }
    }

    /**
     * Runs after every sign-in, in the background: seeds the shared catalogue once, gives a new
     * demo patient a month of history, and refreshes today's queue for the demo staff accounts.
     */
    suspend fun prepare(user: UserProfile) {
        Seeder.ensureCatalog(this)
        if (!DemoAccounts.isDemo(user.email)) return
        if (user.role == Role.PATIENT) {
            val fresh = store.list(Paths.medicines(user.uid), Medicine.serializer()).isEmpty() &&
                store.list(Paths.vitals(user.uid), VitalEntry.serializer()).isEmpty()
            if (fresh) Seeder.seedPatient(this, user)
        } else {
            Seeder.ensureTodayQueue(this)
        }
    }

    suspend fun signOut() = auth.signOut()

    // ---------- Catalogue ----------

    fun hospitals(): Flow<List<Hospital>> = store.observe(Paths.HOSPITALS, Hospital.serializer()).mapNow { list -> list.sortedByDescending { it.rating } }

    fun doctors(): Flow<List<Doctor>> = store.observe(Paths.DOCTORS, Doctor.serializer()).mapNow { list -> list.sortedByDescending { it.rating } }

    fun hospitalDoctors(hospitalId: String): Flow<List<Doctor>> =
        store.observe(Paths.DOCTORS, Doctor.serializer(), Where("hospitalId", hospitalId)).mapNow { list -> list.sortedBy { it.name } }

    fun doctor(id: String): Flow<Doctor?> = store.observeDoc(Paths.DOCTORS, id, Doctor.serializer())

    suspend fun saveDoctor(doctor: Doctor) = store.put(Paths.DOCTORS, doctor.id, Doctor.serializer(), doctor)

    suspend fun saveHospital(hospital: Hospital) = store.put(Paths.HOSPITALS, hospital.id, Hospital.serializer(), hospital)

    fun hospital(id: String): Flow<Hospital?> = store.observeDoc(Paths.HOSPITALS, id, Hospital.serializer())

    suspend fun hospitalCount(): Int = store.list(Paths.HOSPITALS, Hospital.serializer()).size

    // ---------- Appointments ----------

    fun patientAppointments(uid: String): Flow<List<Appointment>> =
        store.observe(Paths.APPOINTMENTS, Appointment.serializer(), Where("patientUid", uid)).mapNow { it.sortedWith(compareBy<Appointment>({ it.day }, { it.minute })) }

    fun doctorAppointments(doctorId: String): Flow<List<Appointment>> =
        store.observe(Paths.APPOINTMENTS, Appointment.serializer(), Where("doctorId", doctorId)).mapNow { it.sortedWith(compareBy<Appointment>({ it.day }, { it.minute })) }

    fun hospitalAppointments(hospitalId: String): Flow<List<Appointment>> =
        store.observe(Paths.APPOINTMENTS, Appointment.serializer(), Where("hospitalId", hospitalId)).mapNow { it.sortedWith(compareBy<Appointment>({ it.day }, { it.minute })) }

    fun appointment(id: String): Flow<Appointment?> = store.observeDoc(Paths.APPOINTMENTS, id, Appointment.serializer())

    suspend fun takenSlots(doctorId: String, day: Int): List<Int> =
        store.get(Paths.SLOTS, slotId(doctorId, day), SlotDay.serializer())?.taken.orEmpty()

    fun observeTakenSlots(doctorId: String, day: Int): Flow<List<Int>> =
        store.observeDoc(Paths.SLOTS, slotId(doctorId, day), SlotDay.serializer()).mapNow { it?.taken.orEmpty() }

    /** Books a slot. Throws [SlotTakenException] if someone else got it first. */
    suspend fun book(appointment: Appointment): Appointment {
        val id = slotId(appointment.doctorId, appointment.day)
        val slots = store.get(Paths.SLOTS, id, SlotDay.serializer()) ?: SlotDay(id, appointment.doctorId, appointment.day)
        if (appointment.minute in slots.taken) throw SlotTakenException()
        val booked = appointment.copy(
            id = appointment.id.ifBlank { newId() },
            token = slots.taken.size + 1,
            createdAt = currentTimeMillis(),
        )
        store.put(Paths.SLOTS, id, SlotDay.serializer(), slots.copy(taken = (slots.taken + booked.minute).sorted()))
        store.put(Paths.APPOINTMENTS, booked.id, Appointment.serializer(), booked)
        return booked
    }

    suspend fun updateAppointment(appointment: Appointment) {
        store.put(Paths.APPOINTMENTS, appointment.id, Appointment.serializer(), appointment)
        if (appointment.status == AppointmentStatus.CANCELLED) releaseSlot(appointment)
    }

    /** Moves a booking to a new slot, freeing the old one. */
    suspend fun reschedule(appointment: Appointment, day: Int, minute: Int): Appointment {
        val newSlotId = slotId(appointment.doctorId, day)
        val slots = store.get(Paths.SLOTS, newSlotId, SlotDay.serializer()) ?: SlotDay(newSlotId, appointment.doctorId, day)
        if (minute in slots.taken) throw SlotTakenException()
        releaseSlot(appointment)
        store.put(Paths.SLOTS, newSlotId, SlotDay.serializer(), slots.copy(taken = (slots.taken + minute).sorted()))
        val moved = appointment.copy(day = day, minute = minute, status = AppointmentStatus.BOOKED)
        store.put(Paths.APPOINTMENTS, moved.id, Appointment.serializer(), moved)
        return moved
    }

    private suspend fun releaseSlot(appointment: Appointment) {
        val id = slotId(appointment.doctorId, appointment.day)
        val slots = store.get(Paths.SLOTS, id, SlotDay.serializer()) ?: return
        store.put(Paths.SLOTS, id, SlotDay.serializer(), slots.copy(taken = slots.taken - appointment.minute))
    }

    private fun slotId(doctorId: String, day: Int) = "${doctorId}_$day"

    // ---------- Consult chat ----------

    fun messages(appointmentId: String): Flow<List<ChatMessage>> =
        store.observe(Paths.messages(appointmentId), ChatMessage.serializer()).mapNow { it.sortedBy { m -> m.at } }

    suspend fun sendMessage(appointmentId: String, message: ChatMessage) {
        val m = message.copy(id = message.id.ifBlank { newId() }, at = if (message.at == 0L) currentTimeMillis() else message.at)
        store.put(Paths.messages(appointmentId), m.id, ChatMessage.serializer(), m)
    }

    // ---------- Prescriptions ----------

    fun patientPrescriptions(uid: String): Flow<List<Prescription>> =
        store.observe(Paths.PRESCRIPTIONS, Prescription.serializer(), Where("patientUid", uid)).mapNow { it.sortedByDescending { p -> p.createdAt } }

    fun prescription(id: String): Flow<Prescription?> = store.observeDoc(Paths.PRESCRIPTIONS, id, Prescription.serializer())

    /** Saves the prescription and closes the appointment it belongs to. */
    suspend fun issuePrescription(prescription: Prescription, appointment: Appointment): Prescription {
        val rx = prescription.copy(id = prescription.id.ifBlank { newId() }, createdAt = currentTimeMillis(), day = nowLocal().day)
        store.put(Paths.PRESCRIPTIONS, rx.id, Prescription.serializer(), rx)
        store.put(
            Paths.APPOINTMENTS,
            appointment.id,
            Appointment.serializer(),
            appointment.copy(status = AppointmentStatus.COMPLETED, prescriptionId = rx.id, paid = true),
        )
        return rx
    }

    /** Turns every line of a prescription into a medicine with reminders. Returns how many were added. */
    suspend fun addPrescriptionToReminders(uid: String, rx: Prescription): Int {
        val existing = store.list(Paths.medicines(uid), Medicine.serializer()).filter { it.prescriptionId == rx.id }.map { it.name }.toSet()
        var added = 0
        rx.items.forEachIndexed { index, item ->
            if (item.name in existing) return@forEachIndexed
            val times = Prescribing.times(item.morning, item.noon, item.night).ifEmpty { listOf(9 * 60) }
            saveMedicine(
                uid,
                Medicine(
                    name = item.name,
                    dose = item.dose,
                    form = if (item.name.contains("syrup", ignoreCase = true)) MedForm.SYRUP else MedForm.TABLET,
                    times = times,
                    beforeFood = item.beforeFood,
                    startDay = nowLocal().day,
                    days = item.days,
                    stock = item.days * times.size,
                    note = item.note,
                    prescriptionId = rx.id,
                    color = index % 6,
                ),
            )
            added++
        }
        return added
    }

    // ---------- Medicines & doses ----------

    fun medicines(uid: String): Flow<List<Medicine>> = store.observe(Paths.medicines(uid), Medicine.serializer()).mapNow { list -> list.sortedBy { it.times.minOrNull() ?: 0 } }

    suspend fun saveMedicine(uid: String, medicine: Medicine): Medicine {
        val m = medicine.copy(id = medicine.id.ifBlank { newId() })
        store.put(Paths.medicines(uid), m.id, Medicine.serializer(), m)
        return m
    }

    suspend fun deleteMedicine(uid: String, id: String) = store.delete(Paths.medicines(uid), id)

    /** Dose logs from [fromDay] onwards (all of them for the offline store, which is small). */
    fun doseLogs(uid: String): Flow<List<DoseLog>> = store.observe(Paths.doses(uid), DoseLog.serializer())

    suspend fun logDose(uid: String, medicine: Medicine, day: Int, minute: Int, status: DoseStatus?) {
        val id = Schedule.logId(medicine.id, day, minute)
        if (status == null) {
            store.delete(Paths.doses(uid), id)
            return
        }
        store.put(Paths.doses(uid), id, DoseLog.serializer(), DoseLog(id, medicine.id, day, minute, status, currentTimeMillis()))
        // Taking a dose uses one from the strip.
        if (status == DoseStatus.TAKEN && medicine.stock > 0) saveMedicine(uid, medicine.copy(stock = medicine.stock - 1))
    }

    // ---------- Vitals & reports ----------

    fun vitals(uid: String): Flow<List<VitalEntry>> = store.observe(Paths.vitals(uid), VitalEntry.serializer()).mapNow { list -> list.sortedBy { it.at } }

    suspend fun addVital(uid: String, entry: VitalEntry) {
        val e = entry.copy(id = entry.id.ifBlank { newId() }, at = if (entry.at == 0L) currentTimeMillis() else entry.at)
        store.put(Paths.vitals(uid), e.id, VitalEntry.serializer(), e)
    }

    suspend fun deleteVital(uid: String, id: String) = store.delete(Paths.vitals(uid), id)

    fun reports(uid: String): Flow<List<LabReport>> = store.observe(Paths.reports(uid), LabReport.serializer()).mapNow { list -> list.sortedByDescending { it.day } }

    fun report(uid: String, id: String): Flow<LabReport?> = store.observeDoc(Paths.reports(uid), id, LabReport.serializer())

    suspend fun saveReport(uid: String, report: LabReport) = store.put(Paths.reports(uid), report.id.ifBlank { newId() }, LabReport.serializer(), report)

    // ---------- Wards ----------

    fun wards(hospitalId: String): Flow<List<Ward>> = store.observe(Paths.WARDS, Ward.serializer(), Where("hospitalId", hospitalId)).mapNow { list -> list.sortedBy { it.floor * 100 + it.kind.ordinal } }

    suspend fun saveWard(ward: Ward) = store.put(Paths.WARDS, ward.id, Ward.serializer(), ward)

    // ---------- Seeding helpers ----------

    internal suspend fun seedVersion(): Int = store.get(Paths.META, "seed", SeedMeta.serializer())?.version ?: 0

    internal suspend fun setSeedVersion(version: Int) = store.put(Paths.META, "seed", SeedMeta.serializer(), SeedMeta(version))

    internal suspend fun putAppointmentRaw(a: Appointment) = store.put(Paths.APPOINTMENTS, a.id, Appointment.serializer(), a)

    internal suspend fun putSlots(slots: SlotDay) = store.put(Paths.SLOTS, slots.id, SlotDay.serializer(), slots)

    internal suspend fun putPrescriptionRaw(p: Prescription) = store.put(Paths.PRESCRIPTIONS, p.id, Prescription.serializer(), p)

    internal suspend fun putDoseRaw(uid: String, log: DoseLog) = store.put(Paths.doses(uid), log.id, DoseLog.serializer(), log)

    internal suspend fun appointmentsOnce(doctorId: String): List<Appointment> =
        store.list(Paths.APPOINTMENTS, Appointment.serializer(), Where("doctorId", doctorId))
}

@kotlinx.serialization.Serializable
internal data class SeedMeta(val version: Int = 0)
