package com.nijobenny.carenest.ui.preview

import com.nijobenny.carenest.data.DemoAccounts
import com.nijobenny.carenest.data.Seeder
import com.nijobenny.carenest.domain.Schedule
import com.nijobenny.carenest.model.Appointment
import com.nijobenny.carenest.model.AppointmentStatus
import com.nijobenny.carenest.model.ChatMessage
import com.nijobenny.carenest.model.ConsultType
import com.nijobenny.carenest.model.Doctor
import com.nijobenny.carenest.model.DoseLog
import com.nijobenny.carenest.model.DoseStatus
import com.nijobenny.carenest.model.Hospital
import com.nijobenny.carenest.model.LabReport
import com.nijobenny.carenest.model.LabResult
import com.nijobenny.carenest.model.MedForm
import com.nijobenny.carenest.model.Medicine
import com.nijobenny.carenest.model.Prescription
import com.nijobenny.carenest.model.RxItem
import com.nijobenny.carenest.model.SugarContext
import com.nijobenny.carenest.model.UserProfile
import com.nijobenny.carenest.model.VitalEntry
import com.nijobenny.carenest.model.VitalType
import com.nijobenny.carenest.model.Ward
import com.nijobenny.carenest.platform.nowLocal

/** Ids of the sample documents, for previews of detail screens. */
object PreviewIds {
    const val PATIENT = "preview-patient"
    const val DOCTOR_USER = "preview-doctor"
    const val ADMIN_USER = "preview-admin"
    const val DOCTOR = "d1"
    const val HOSPITAL = "h1"
    const val FOLLOW_UP = "a-follow"
    const val VIDEO_NOW = "a-now"
    const val QUEUE_FIRST = "a-q-0"
    const val PRESCRIPTION = "rx-cardio"
    const val REPORT = "r-lipid"
}

/** A small, realistic data set built synchronously for Compose previews. */
object PreviewData {
    val patient: UserProfile = DemoAccounts.patient.profile(PreviewIds.PATIENT)
    val doctor: UserProfile = DemoAccounts.doctor.profile(PreviewIds.DOCTOR_USER)
    val admin: UserProfile = DemoAccounts.admin.profile(PreviewIds.ADMIN_USER)

    fun store(): PreviewDocStore {
        val store = PreviewDocStore()
        val now = nowLocal()
        val today = now.day
        val uid = PreviewIds.PATIENT
        listOf(patient, doctor, admin).forEach { store.putNow("users", it.uid, UserProfile.serializer(), it) }
        Seeder.hospitals.forEach { store.putNow("hospitals", it.id, Hospital.serializer(), it) }
        Seeder.doctors.forEach { store.putNow("doctors", it.id, Doctor.serializer(), it) }
        Seeder.wards().forEach { store.putNow("wards", it.id, Ward.serializer(), it) }

        fun doctor(id: String) = Seeder.doctors.first { it.id == id }
        fun visit(id: String, d: Doctor, day: Int, minute: Int, type: ConsultType, status: AppointmentStatus, reason: String, patientName: String = patient.name, patientUid: String = uid, token: Int = 3, rx: String = "") =
            Appointment(
                id = id, patientUid = patientUid, patientName = patientName, patientAge = 38, patientGender = "F", patientPhone = patient.phone,
                doctorId = d.id, doctorName = d.name, specialty = d.specialty, hospitalId = d.hospitalId, hospitalName = d.hospitalName,
                day = day, minute = minute, type = type, status = status, reason = reason,
                fee = if (type == ConsultType.VIDEO) d.videoFee else d.clinicFee, paid = status != AppointmentStatus.CANCELLED,
                payment = "UPI", token = token, prescriptionId = rx, createdAt = (today * 1440L + minute) * 60_000L,
            )

        val appointments = mutableListOf(
            visit(PreviewIds.FOLLOW_UP, doctor("d1"), today + 1, 11 * 60, ConsultType.VIDEO, AppointmentStatus.BOOKED, "Follow-up for blood pressure"),
            visit(PreviewIds.VIDEO_NOW, doctor("d2"), today, now.minute - now.minute % 20, ConsultType.VIDEO, AppointmentStatus.BOOKED, "Fever and sore throat since yesterday"),
            visit("a-cardio", doctor("d1"), today - 20, 10 * 60, ConsultType.CLINIC, AppointmentStatus.COMPLETED, "High BP readings", rx = PreviewIds.PRESCRIPTION),
            visit("a-derm", doctor("d7"), today - 8, 12 * 60, ConsultType.VIDEO, AppointmentStatus.CANCELLED, "Itchy rash on arms"),
        )
        // Today's queue for the demo doctor.
        val statuses = listOf(AppointmentStatus.COMPLETED, AppointmentStatus.COMPLETED, AppointmentStatus.IN_CONSULT, AppointmentStatus.CHECKED_IN, AppointmentStatus.BOOKED, AppointmentStatus.BOOKED)
        statuses.forEachIndexed { i, st ->
            val (name, _) = Seeder.seedPatients[i]
            appointments += visit("a-q-$i", doctor("d1"), today, 9 * 60 + 40 * i, if (i % 3 == 1) ConsultType.VIDEO else ConsultType.CLINIC, st,
                Seeder.reasons[i], patientName = name, patientUid = "seed-$i", token = i + 1)
        }
        // Two weeks of visits at the demo hospital for the admin dashboard.
        val staff = Seeder.doctors.filter { it.hospitalId == PreviewIds.HOSPITAL }
        for (back in 1..14) {
            repeat(6 + back % 5) { i ->
                val d = staff[(i + back) % staff.size]
                val (name, _) = Seeder.seedPatients[(i * 3 + back) % Seeder.seedPatients.size]
                appointments += visit("h-$back-$i", d, today - back, d.startMinute + 20 * i, if (i % 4 == 0) ConsultType.VIDEO else ConsultType.CLINIC,
                    AppointmentStatus.COMPLETED, Seeder.reasons[i % Seeder.reasons.size], patientName = name, patientUid = "seed-h-$i", token = i + 1)
            }
        }
        appointments.forEach { store.putNow("appointments", it.id, Appointment.serializer(), it) }

        listOf(
            ChatMessage("m1", "doctor-d1", "Dr. Ananya Menon", "Hello Priya, please keep logging your BP every morning this week.", 1, fromDoctor = true),
            ChatMessage("m2", uid, patient.name, "Sure doctor. Readings are much better since I started Telmisartan 🙏", 2),
            ChatMessage("m3", "doctor-d1", "Dr. Ananya Menon", "Great to hear! Keep the salt low. See you tomorrow.", 3, fromDoctor = true),
        ).forEach { store.putNow("appointments/${PreviewIds.FOLLOW_UP}/messages", it.id, ChatMessage.serializer(), it) }

        val d1 = doctor("d1")
        store.putNow("prescriptions", PreviewIds.PRESCRIPTION, Prescription.serializer(), Prescription(
            id = PreviewIds.PRESCRIPTION, appointmentId = "a-cardio", patientUid = uid, patientName = patient.name, patientAge = 38, patientGender = "F",
            doctorId = d1.id, doctorName = d1.name, doctorQualification = d1.qualification, specialty = d1.specialty, hospitalName = d1.hospitalName,
            diagnosis = "Stage 1 hypertension, dyslipidaemia",
            items = listOf(
                RxItem("Telmisartan", "40 mg", morning = true, beforeFood = true, days = 30, note = "Same time every morning"),
                RxItem("Atorvastatin", "10 mg", night = true, days = 30, note = "At bedtime"),
            ),
            advice = "Low-salt diet (under 5 g a day). 30 minutes of brisk walking daily. Review in 3 weeks.",
            followUpDays = 21, day = today - 20, createdAt = 1,
        ))

        val meds = listOf(
            Medicine("m-metformin", "Metformin", "500 mg", MedForm.TABLET, listOf(8 * 60 + 30, 20 * 60 + 30), startDay = today - 45, stock = 46, note = "Take with meals", color = 0),
            Medicine("m-telmisartan", "Telmisartan", "40 mg", MedForm.TABLET, listOf(8 * 60), beforeFood = true, startDay = today - 20, stock = 6, color = 1),
            Medicine("m-atorvastatin", "Atorvastatin", "10 mg", MedForm.TABLET, listOf(21 * 60 + 30), startDay = today - 20, stock = 25, color = 2),
            Medicine("m-vitd", "Vitamin D3", "1000 IU", MedForm.CAPSULE, listOf(13 * 60 + 30), startDay = today - 10, days = 30, stock = 20, color = 3),
        )
        meds.forEach { store.putNow("users/$uid/medicines", it.id, Medicine.serializer(), it) }
        for (back in 7 downTo 0) {
            Schedule.dosesFor(today - back, meds, emptyList()).forEachIndexed { i, dose ->
                if (back == 0 && dose.minute > 9 * 60) return@forEachIndexed
                val id = Schedule.logId(dose.medicine.id, today - back, dose.minute)
                store.putNow("users/$uid/doses", id, DoseLog.serializer(), DoseLog(id, dose.medicine.id, today - back, dose.minute, if ((i + back) % 7 == 3) DoseStatus.SKIPPED else DoseStatus.TAKEN, 1))
            }
        }

        var n = 0
        fun vital(type: VitalType, back: Int, value: Double, value2: Double = 0.0, context: SugarContext = SugarContext.FASTING) {
            n++
            store.putNow("users/$uid/vitals", "v$n", VitalEntry.serializer(), VitalEntry("v$n", type, value, value2, context, today - back, 7 * 60 + 30, (today - back) * 86_400_000L + n))
        }
        for (back in 30 downTo 0) {
            val p = (30 - back) / 30.0
            vital(VitalType.BLOOD_PRESSURE, back, (141 - 15 * p + (back % 5) - 2).toInt().toDouble(), (90 - 9 * p + (back % 3) - 1).toInt().toDouble())
            vital(VitalType.HEART_RATE, back, (78 - 4 * p + (back % 7) - 3).toInt().toDouble())
            if (back % 2 == 0) vital(VitalType.SUGAR, back, (138 - 24 * p + (back % 4)).toInt().toDouble())
            if (back % 3 == 0) vital(VitalType.SPO2, back, 97.0 + back % 3)
            if (back % 7 == 0) vital(VitalType.WEIGHT, back, ((68.6 - 1.4 * p) * 10).toInt() / 10.0)
        }
        vital(VitalType.TEMPERATURE, 8, 99.1)
        vital(VitalType.TEMPERATURE, 2, 98.4)

        listOf(
            LabReport(PreviewIds.REPORT, "Lipid Profile", "Nest Diagnostics, Kochi", "Blood", today - 22, listOf(
                LabResult("Total cholesterol", 212.0, "mg/dL", 0.0, 200.0),
                LabResult("LDL cholesterol", 138.0, "mg/dL", 0.0, 100.0),
                LabResult("HDL cholesterol", 46.0, "mg/dL", 40.0, 60.0),
                LabResult("Triglycerides", 168.0, "mg/dL", 0.0, 150.0),
            ), "LDL is high. Started Atorvastatin 10 mg; repeat in 3 months."),
            LabReport("r-cbc", "Complete Blood Count", "Nest Diagnostics, Kochi", "Blood", today - 48, listOf(
                LabResult("Haemoglobin", 12.4, "g/dL", 12.0, 15.5),
                LabResult("WBC count", 7.2, "×10³/µL", 4.0, 11.0),
                LabResult("Platelets", 260.0, "×10³/µL", 150.0, 410.0),
            )),
        ).forEach { store.putNow("users/$uid/reports", it.id, LabReport.serializer(), it) }
        return store
    }
}
