package com.nijobenny.carenest.data

import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.domain.Schedule
import com.nijobenny.carenest.model.Appointment
import com.nijobenny.carenest.model.AppointmentStatus
import com.nijobenny.carenest.model.Bed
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
import com.nijobenny.carenest.model.SlotDay
import com.nijobenny.carenest.model.Specialty
import com.nijobenny.carenest.model.SugarContext
import com.nijobenny.carenest.model.UserProfile
import com.nijobenny.carenest.model.VitalEntry
import com.nijobenny.carenest.model.VitalType
import com.nijobenny.carenest.model.Ward
import com.nijobenny.carenest.model.WardKind
import com.nijobenny.carenest.platform.currentTimeMillis
import com.nijobenny.carenest.platform.nowLocal
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Realistic sample data for India: hospitals in six cities, doctors who speak the local
 * languages, a demo patient with a month of readings, and a live queue for the demo doctor.
 */
object Seeder {
    private const val VERSION = 1

    /** Collects writes and runs them 40 at a time, so seeding Firestore takes seconds, not minutes. */
    private class Batch {
        private val jobs = mutableListOf<suspend () -> Unit>()
        fun add(job: suspend () -> Unit) {
            jobs += job
        }
        suspend fun run() = coroutineScope {
            jobs.chunked(40).forEach { chunk -> chunk.map { async { it() } }.awaitAll() }
            jobs.clear()
        }
    }

    internal val hospitals = listOf(
        Hospital("h1", "CareNest Multispeciality Hospital", "Kochi", "Edappally", "+91 484 270 0000", 4.8, 320, "🏥", 2004, nabh = true),
        Hospital("h2", "Neelgiri Care Hospital", "Bengaluru", "Indiranagar", "+91 80 4120 3300", 4.7, 260, "🏨", 2009, nabh = true),
        Hospital("h3", "Thamarai Health Centre", "Chennai", "Adyar", "+91 44 2440 1800", 4.6, 210, "🪷", 1998),
        Hospital("h4", "Sagar Lifeline Hospital", "Mumbai", "Andheri West", "+91 22 6650 2200", 4.5, 380, "🌊", 2001, nabh = true),
        Hospital("h5", "Yamuna Wellness Hospital", "New Delhi", "Dwarka", "+91 11 4567 8800", 4.6, 300, "🏛️", 2011),
        Hospital("h6", "Charminar City Hospital", "Hyderabad", "Banjara Hills", "+91 40 2335 9900", 4.7, 240, "🕌", 2006, nabh = true),
    )

    private fun doc(
        id: String, name: String, sp: Specialty, qual: String, exp: Int, rating: Double, reviews: Int,
        clinic: Int, video: Int, langs: List<String>, hospital: String, gender: String,
        start: Int = 9 * 60, end: Int = 17 * 60, off: List<Int> = listOf(6),
    ): Doctor {
        val h = hospitals.first { it.id == hospital }
        return Doctor(
            id = id, name = name, specialty = sp, qualification = qual, experienceYears = exp, rating = rating, reviews = reviews,
            clinicFee = clinic, videoFee = video, languages = langs, hospitalId = h.id, hospitalName = h.name, city = h.city,
            about = about(sp, exp), gender = gender, startMinute = start, endMinute = end, slotMinutes = 20, offDays = off,
            patients = reviews * 4 + exp * 37,
        )
    }

    internal val doctors = listOf(
        doc("d1", "Dr. Ananya Menon", Specialty.CARDIOLOGY, "MBBS, MD, DM (Cardiology)", 14, 4.9, 1284, 800, 600, listOf("English", "Malayalam", "Hindi"), "h1", "F"),
        doc("d2", "Dr. Arjun Nair", Specialty.GENERAL, "MBBS, MD (General Medicine)", 9, 4.7, 2210, 400, 300, listOf("English", "Malayalam", "Tamil"), "h1", "M", start = 8 * 60, end = 21 * 60, off = emptyList()),
        doc("d3", "Dr. Fathima Rahman", Specialty.GYNECOLOGY, "MBBS, MS (OBG)", 12, 4.8, 980, 700, 500, listOf("English", "Malayalam", "Urdu", "Hindi"), "h1", "F"),
        doc("d4", "Dr. Rohan Varghese", Specialty.ORTHOPEDICS, "MBBS, MS (Orthopaedics)", 11, 4.6, 640, 750, 550, listOf("English", "Malayalam"), "h1", "M", off = listOf(2, 6)),
        doc("d5", "Dr. Meera Krishnan", Specialty.PEDIATRICS, "MBBS, MD (Paediatrics)", 10, 4.9, 1530, 600, 450, listOf("English", "Malayalam", "Tamil"), "h1", "F"),
        doc("d17", "Dr. Gopika Warrier", Specialty.AYURVEDA, "BAMS, MD (Ayurveda)", 11, 4.8, 1150, 500, 350, listOf("English", "Malayalam", "Hindi"), "h1", "F", start = 10 * 60, end = 18 * 60),
        doc("d6", "Dr. Vivek Sharma", Specialty.NEUROLOGY, "MBBS, MD, DM (Neurology)", 16, 4.8, 870, 1000, 800, listOf("English", "Hindi", "Kannada"), "h2", "M"),
        doc("d7", "Dr. Kavya Reddy", Specialty.DERMATOLOGY, "MBBS, MD (Dermatology)", 8, 4.7, 1920, 600, 400, listOf("English", "Telugu", "Kannada", "Hindi"), "h2", "F", start = 11 * 60, end = 19 * 60),
        doc("d8", "Dr. Suresh Iyer", Specialty.DIABETOLOGY, "MBBS, MD, DM (Endocrinology)", 18, 4.9, 2650, 900, 700, listOf("English", "Tamil", "Hindi"), "h3", "M"),
        doc("d9", "Dr. Lakshmi Sundaram", Specialty.OPHTHALMOLOGY, "MBBS, MS (Ophthalmology)", 13, 4.6, 720, 650, 450, listOf("English", "Tamil"), "h3", "F"),
        doc("d10", "Dr. Aditya Kulkarni", Specialty.PSYCHIATRY, "MBBS, MD (Psychiatry)", 10, 4.8, 540, 1200, 1000, listOf("English", "Marathi", "Hindi"), "h4", "M", start = 12 * 60, end = 20 * 60),
        doc("d11", "Dr. Neha Desai", Specialty.ENT, "MBBS, MS (ENT)", 7, 4.5, 410, 600, 400, listOf("English", "Gujarati", "Hindi", "Marathi"), "h4", "F"),
        doc("d12", "Dr. Harpreet Kaur", Specialty.GENERAL, "MBBS, DNB (Family Medicine)", 12, 4.7, 1760, 500, 350, listOf("English", "Punjabi", "Hindi"), "h5", "F", start = 8 * 60, end = 20 * 60),
        doc("d13", "Dr. Imran Qureshi", Specialty.DENTAL, "BDS, MDS (Endodontics)", 9, 4.6, 860, 500, 300, listOf("English", "Urdu", "Hindi"), "h5", "M"),
        doc("d14", "Dr. Sneha Banerjee", Specialty.GYNECOLOGY, "MBBS, MD (OBG)", 15, 4.8, 1340, 900, 700, listOf("English", "Bengali", "Hindi"), "h5", "F"),
        doc("d15", "Dr. Ravi Teja", Specialty.CARDIOLOGY, "MBBS, MD, DM (Cardiology)", 20, 4.9, 3100, 1200, 900, listOf("English", "Telugu", "Hindi"), "h6", "M"),
        doc("d16", "Dr. Pradeep Mohanty", Specialty.ORTHOPEDICS, "MBBS, MS (Orthopaedics)", 17, 4.7, 990, 800, 600, listOf("English", "Odia", "Hindi"), "h6", "M"),
    )

    private fun about(sp: Specialty, exp: Int): String {
        val focus = when (sp) {
            Specialty.CARDIOLOGY -> "hypertension, heart failure, angiography follow-up and preventive cardiology"
            Specialty.GENERAL -> "fever, infections, lifestyle diseases and annual health check-ups"
            Specialty.GYNECOLOGY -> "pregnancy care, PCOS, menstrual health and menopause"
            Specialty.ORTHOPEDICS -> "joint pain, sports injuries, back pain and fracture care"
            Specialty.PEDIATRICS -> "newborn care, vaccinations, growth and childhood illnesses"
            Specialty.NEUROLOGY -> "migraine, epilepsy, stroke recovery and nerve disorders"
            Specialty.DERMATOLOGY -> "acne, eczema, hair loss and skin allergies"
            Specialty.DIABETOLOGY -> "type 1 and type 2 diabetes, thyroid and hormone disorders"
            Specialty.OPHTHALMOLOGY -> "cataract, glaucoma, diabetic eye checks and vision correction"
            Specialty.PSYCHIATRY -> "anxiety, depression, sleep problems and stress"
            Specialty.ENT -> "sinusitis, hearing loss, tonsils and voice problems"
            Specialty.DENTAL -> "root canals, gum care, braces and smile design"
            Specialty.AYURVEDA -> "Panchakarma, lifestyle disorders and holistic wellness"
        }
        return "$exp years of experience. Special interest in $focus. Explains things simply and takes time to listen."
    }

    internal val seedPatients = listOf(
        "Rahul Pillai" to "M", "Sneha Joseph" to "F", "Mohammed Ashiq" to "M", "Lakshmi Devi" to "F",
        "Anil Kumar" to "M", "Divya Thomas" to "F", "Gautam Rao" to "M", "Ayesha Siddiqui" to "F",
        "Biju Mathew" to "M", "Priyanka Das" to "F", "Karthik Subramanian" to "M", "Nisha Agarwal" to "F",
        "Joseph Kurian" to "M", "Revathi Nair" to "F", "Sanjay Patel" to "M", "Farhan Ali" to "M",
    )

    internal val reasons = listOf(
        "Chest discomfort while climbing stairs", "BP review and medicine refill", "Fever and body ache for 3 days",
        "Follow-up after ECG", "Breathlessness at night", "Routine check-up", "Palpitations", "Swelling in both feet",
        "Knee pain", "Child has cough and cold", "Skin rash", "Sugar levels high this week",
    )

    /** Hospitals, doctors, wards and two weeks of history. Runs once per database. */
    suspend fun ensureCatalog(repo: HealthRepository) {
        if (repo.seedVersion() >= VERSION && repo.hospitalCount() > 0) return
        hospitals.forEach { repo.saveHospital(it) }
        doctors.forEach { repo.saveDoctor(it) }
        wards().forEach { repo.saveWard(it) }
        history(repo)
        repo.setSeedVersion(VERSION)
    }

    internal fun wards(): List<Ward> {
        val random = Random(42)
        fun ward(id: String, name: String, kind: WardKind, floor: Int, prefix: String, count: Int, occupancy: Float) = Ward(
            id = id, hospitalId = "h1", name = name, kind = kind, floor = floor,
            beds = List(count) { i ->
                val occupied = random.nextFloat() < occupancy
                val p = seedPatients[random.nextInt(seedPatients.size)].first
                Bed("$prefix${(i + 1).toString().padStart(2, '0')}", if (occupied) p else "", if (occupied) nowLocal().day - random.nextInt(6) else 0)
            },
        )
        return listOf(
            ward("w1", "General Ward A", WardKind.GENERAL, 2, "GA", 16, 0.75f),
            ward("w2", "Intensive Care Unit", WardKind.ICU, 3, "IC", 8, 0.85f),
            ward("w3", "Private Rooms", WardKind.PRIVATE, 4, "PR", 10, 0.6f),
            ward("w4", "Paediatric Ward", WardKind.PEDIATRIC, 2, "PD", 8, 0.5f),
            ward("w5", "Maternity Ward", WardKind.MATERNITY, 5, "MT", 8, 0.65f),
            ward("w6", "Emergency", WardKind.EMERGENCY, 1, "ER", 6, 0.5f),
        )
    }

    /** Completed visits at the demo hospital over the last 14 days (for the admin dashboard). */
    private suspend fun history(repo: HealthRepository) {
        val batch = Batch()
        val random = Random(7)
        val today = nowLocal().day
        val staff = doctors.filter { it.hospitalId == "h1" }
        for (day in (today - 14) until today) {
            val count = 6 + random.nextInt(8)
            repeat(count) { i ->
                val d = staff[random.nextInt(staff.size)]
                val (name, gender) = seedPatients[random.nextInt(seedPatients.size)]
                val video = random.nextInt(4) == 0
                val cancelled = random.nextInt(12) == 0
                batch.add { repo.putAppointmentRaw(
                    Appointment(
                        id = "seed-h-$day-$i", patientUid = "seed-${name.lowercase().replace(' ', '-')}", patientName = name,
                        patientAge = 22 + random.nextInt(50), patientGender = gender, doctorId = d.id, doctorName = d.name,
                        specialty = d.specialty, hospitalId = d.hospitalId, hospitalName = d.hospitalName, day = day,
                        minute = d.startMinute + 20 * random.nextInt(18), type = if (video) ConsultType.VIDEO else ConsultType.CLINIC,
                        status = if (cancelled) AppointmentStatus.CANCELLED else AppointmentStatus.COMPLETED,
                        reason = reasons[random.nextInt(reasons.size)], fee = if (video) d.videoFee else d.clinicFee,
                        paid = !cancelled, payment = if (random.nextBoolean()) "UPI" else "Cash", token = i + 1,
                        createdAt = currentTimeMillis(),
                    ),
                ) }
            }
        }
        batch.run()
    }

    /** Fills today's queue for the demo hospital's doctors if it is empty (e.g. on a new day). */
    suspend fun ensureTodayQueue(repo: HealthRepository) {
        val now = nowLocal()
        val today = now.day
        val random = Random(today)
        for (d in doctors.filter { it.hospitalId == "h1" }) {
            val existing = repo.appointmentsOnce(d.id).filter { it.day == today && it.patientUid.startsWith("seed-") }
            if (existing.isNotEmpty()) continue
            val count = if (d.id == DemoAccounts.DEMO_DOCTOR) 7 else 3 + random.nextInt(3)
            val minutes = mutableListOf<Int>()
            repeat(count) { i ->
                val minute = d.startMinute + 40 * i + if (i >= 6) 60 else 0
                if (minute >= d.endMinute) return@repeat
                minutes += minute
                val (name, gender) = seedPatients[(i * 5 + d.id.length + today) % seedPatients.size]
                val past = minute + 30 < now.minute
                val status = when {
                    past && i % 5 == 4 -> AppointmentStatus.NO_SHOW
                    past -> AppointmentStatus.COMPLETED
                    minute <= now.minute + 10 && minute + 30 >= now.minute -> AppointmentStatus.CHECKED_IN
                    else -> AppointmentStatus.BOOKED
                }
                val video = i % 3 == 1
                repo.putAppointmentRaw(
                    Appointment(
                        id = "seed-q-${d.id}-$today-$i", patientUid = "seed-${name.lowercase().replace(' ', '-')}", patientName = name,
                        patientAge = 24 + (i * 9 + today) % 48, patientGender = gender, patientPhone = "+91 9${(400000000 + i * 1234567).toString().take(9)}",
                        doctorId = d.id, doctorName = d.name, specialty = d.specialty, hospitalId = d.hospitalId, hospitalName = d.hospitalName,
                        day = today, minute = minute, type = if (video) ConsultType.VIDEO else ConsultType.CLINIC, status = status,
                        reason = reasons[(i + today) % reasons.size], fee = if (video) d.videoFee else d.clinicFee,
                        paid = status == AppointmentStatus.COMPLETED || video, payment = if (video) "UPI" else "Pay at clinic",
                        token = i + 1, createdAt = currentTimeMillis(),
                    ),
                )
            }
            val slotId = "${d.id}_$today"
            repo.putSlots(SlotDay(slotId, d.id, today, (repo.takenSlots(d.id, today) + minutes).distinct().sorted()))
        }
    }

    /** A month of readings, medicines, reports and visits for a new demo patient. */
    suspend fun seedPatient(repo: HealthRepository, patient: UserProfile) {
        val uid = patient.uid
        val now = nowLocal()
        val today = now.day
        val random = Random(2024)
        val batch = Batch()
        val age = Dates.civil(today).year - patient.birthYear

        // Vitals: blood pressure and sugar improving after the cardiology visit.
        for (back in 30 downTo 0) {
            val day = today - back
            if (back == 0 && now.minute < 8 * 60) break
            val progress = (30 - back) / 30.0
            val sys = 141 - 15 * progress + random.nextInt(-4, 5)
            val dia = 90 - 9 * progress + random.nextInt(-3, 4)
            batch.add { repo.addVital(uid, VitalEntry(type = VitalType.BLOOD_PRESSURE, value = sys.roundToInt().toDouble(), value2 = dia.roundToInt().toDouble(), day = day, minute = 7 * 60 + 30, at = stamp(back, 7 * 60 + 30))) }
            batch.add { repo.addVital(uid, VitalEntry(type = VitalType.HEART_RATE, value = (78 - 4 * progress + random.nextInt(-5, 6)).roundToInt().toDouble(), day = day, minute = 7 * 60 + 31, at = stamp(back, 7 * 60 + 31))) }
            if (back % 2 == 0) {
                batch.add { repo.addVital(uid, VitalEntry(type = VitalType.SUGAR, value = (138 - 24 * progress + random.nextInt(-6, 7)).roundToInt().toDouble(), sugarContext = SugarContext.FASTING, day = day, minute = 7 * 60 + 15, at = stamp(back, 7 * 60 + 15))) }
            }
            if (back % 3 == 1) {
                batch.add { repo.addVital(uid, VitalEntry(type = VitalType.SUGAR, value = (176 - 22 * progress + random.nextInt(-8, 9)).roundToInt().toDouble(), sugarContext = SugarContext.AFTER_MEAL, day = day, minute = 14 * 60, at = stamp(back, 14 * 60))) }
                batch.add { repo.addVital(uid, VitalEntry(type = VitalType.SPO2, value = (97 + random.nextInt(0, 3)).toDouble(), day = day, minute = 7 * 60 + 32, at = stamp(back, 7 * 60 + 32))) }
            }
            if (back % 7 == 0) {
                batch.add { repo.addVital(uid, VitalEntry(type = VitalType.WEIGHT, value = ((68.6 - 1.4 * progress) * 10).roundToInt() / 10.0, day = day, minute = 7 * 60, at = stamp(back, 7 * 60))) }
            }
        }
        batch.add { repo.addVital(uid, VitalEntry(type = VitalType.TEMPERATURE, value = 99.1, day = today - 9, minute = 20 * 60, at = stamp(9, 20 * 60))) }
        batch.add { repo.addVital(uid, VitalEntry(type = VitalType.TEMPERATURE, value = 98.4, day = today - 8, minute = 8 * 60, at = stamp(8, 8 * 60))) }

        // Medicines.
        val meds = listOf(
            Medicine("m-metformin", "Metformin", "500 mg", MedForm.TABLET, listOf(8 * 60 + 30, 20 * 60 + 30), beforeFood = false, startDay = today - 45, days = 0, stock = 46, note = "Take with meals", color = 0),
            Medicine("m-telmisartan", "Telmisartan", "40 mg", MedForm.TABLET, listOf(8 * 60), beforeFood = true, startDay = today - 20, days = 0, stock = 6, note = "For blood pressure", prescriptionId = "rx-demo-cardio", color = 1),
            Medicine("m-atorvastatin", "Atorvastatin", "10 mg", MedForm.TABLET, listOf(21 * 60 + 30), startDay = today - 20, days = 0, stock = 25, note = "For cholesterol", prescriptionId = "rx-demo-cardio", color = 2),
            Medicine("m-vitd", "Vitamin D3", "1000 IU", MedForm.CAPSULE, listOf(13 * 60 + 30), startDay = today - 10, days = 30, stock = 20, note = "After lunch", color = 3),
        )
        meds.forEach { repo.saveMedicine(uid, it) }
        for (back in 7 downTo 0) {
            val day = today - back
            Schedule.dosesFor(day, meds, emptyList()).forEach { dose ->
                if (back == 0 && dose.minute > now.minute) return@forEach
                val skipped = random.nextInt(9) == 0
                batch.add { repo.putDoseRaw(uid, DoseLog(Schedule.logId(dose.medicine.id, day, dose.minute), dose.medicine.id, day, dose.minute, if (skipped) DoseStatus.SKIPPED else DoseStatus.TAKEN, stamp(back, dose.minute + 5))) }
            }
        }

        // Lab reports.
        val lab = "Nest Diagnostics, Kochi"
        batch.add { repo.saveReport(uid, LabReport("r-lipid", "Lipid Profile", lab, "Blood", today - 22, listOf(
            LabResult("Total cholesterol", 212.0, "mg/dL", 0.0, 200.0),
            LabResult("LDL cholesterol", 138.0, "mg/dL", 0.0, 100.0),
            LabResult("HDL cholesterol", 46.0, "mg/dL", 40.0, 60.0),
            LabResult("Triglycerides", 168.0, "mg/dL", 0.0, 150.0),
        ), "LDL is high. Started Atorvastatin 10 mg; repeat in 3 months.")) }
        batch.add { repo.saveReport(uid, LabReport("r-hba1c", "HbA1c & Fasting Glucose", lab, "Diabetes", today - 22, listOf(
            LabResult("HbA1c", 7.1, "%", 4.0, 5.6),
            LabResult("Fasting glucose", 126.0, "mg/dL", 70.0, 100.0),
            LabResult("Estimated average glucose", 157.0, "mg/dL", 70.0, 126.0),
        ), "Sugar control needs improvement. Continue Metformin and daily walks.")) }
        batch.add { repo.saveReport(uid, LabReport("r-cbc", "Complete Blood Count", lab, "Blood", today - 48, listOf(
            LabResult("Haemoglobin", 12.4, "g/dL", 12.0, 15.5),
            LabResult("WBC count", 7.2, "×10³/µL", 4.0, 11.0),
            LabResult("Platelets", 260.0, "×10³/µL", 150.0, 410.0),
            LabResult("ESR", 18.0, "mm/hr", 0.0, 20.0),
        ))) }
        batch.add { repo.saveReport(uid, LabReport("r-thyroid", "Thyroid Profile", lab, "Hormones", today - 48, listOf(
            LabResult("TSH", 3.2, "µIU/mL", 0.4, 4.0),
            LabResult("Free T4", 1.1, "ng/dL", 0.8, 1.8),
        ))) }

        batch.run()

        // Visits and prescriptions.
        val d1 = doctors.first { it.id == "d1" }
        val d8 = doctors.first { it.id == "d8" }
        val d2 = doctors.first { it.id == "d2" }
        val d7 = doctors.first { it.id == "d7" }
        val d17 = doctors.first { it.id == "d17" }
        fun visit(id: String, d: Doctor, day: Int, minute: Int, type: ConsultType, status: AppointmentStatus, reason: String, rx: String = "") = Appointment(
            id = id, patientUid = uid, patientName = patient.name, patientAge = age, patientGender = patient.gender, patientPhone = patient.phone,
            doctorId = d.id, doctorName = d.name, specialty = d.specialty, hospitalId = d.hospitalId, hospitalName = d.hospitalName,
            day = day, minute = minute, type = type, status = status, reason = reason,
            fee = if (type == ConsultType.VIDEO) d.videoFee else d.clinicFee, paid = status != AppointmentStatus.CANCELLED,
            payment = "UPI", token = 3, prescriptionId = rx, createdAt = currentTimeMillis(), rating = if (status == AppointmentStatus.COMPLETED) 5 else 0,
        )
        repo.putAppointmentRaw(visit("a-demo-cardio", d1, today - 20, 10 * 60, ConsultType.CLINIC, AppointmentStatus.COMPLETED, "High BP readings and occasional headache", "rx-demo-cardio"))
        repo.putPrescriptionRaw(Prescription(
            id = "rx-demo-cardio", appointmentId = "a-demo-cardio", patientUid = uid, patientName = patient.name, patientAge = age, patientGender = patient.gender,
            doctorId = d1.id, doctorName = d1.name, doctorQualification = d1.qualification, specialty = d1.specialty, hospitalName = d1.hospitalName,
            diagnosis = "Stage 1 hypertension, dyslipidaemia",
            items = listOf(
                RxItem("Telmisartan", "40 mg", morning = true, beforeFood = true, days = 30, note = "Same time every morning"),
                RxItem("Atorvastatin", "10 mg", night = true, days = 30, note = "At bedtime"),
            ),
            advice = "Low-salt diet (under 5 g a day). 30 minutes of brisk walking daily. Log BP every morning in CareNest. Review in 3 weeks.",
            followUpDays = 21, day = today - 20, createdAt = stamp(20, 10 * 60 + 25),
        ))
        repo.putAppointmentRaw(visit("a-demo-diab", d8, today - 45, 17 * 60, ConsultType.VIDEO, AppointmentStatus.COMPLETED, "Diabetes review", "rx-demo-diab"))
        repo.putPrescriptionRaw(Prescription(
            id = "rx-demo-diab", appointmentId = "a-demo-diab", patientUid = uid, patientName = patient.name, patientAge = age, patientGender = patient.gender,
            doctorId = d8.id, doctorName = d8.name, doctorQualification = d8.qualification, specialty = d8.specialty, hospitalName = d8.hospitalName,
            diagnosis = "Type 2 diabetes mellitus",
            items = listOf(RxItem("Metformin", "500 mg", morning = true, night = true, days = 90, note = "With breakfast and dinner")),
            advice = "Avoid sweets and sugary drinks. Prefer millets and brown rice. HbA1c after 3 months.",
            followUpDays = 90, day = today - 45, createdAt = stamp(45, 17 * 60 + 20),
        ))
        repo.putAppointmentRaw(visit("a-demo-derm", d7, today - 8, 12 * 60, ConsultType.VIDEO, AppointmentStatus.CANCELLED, "Itchy rash on arms"))

        // Upcoming: tomorrow's video follow-up, and a clinic visit next week.
        val followUp = visit("a-demo-follow", d1, today + 1, 11 * 60, ConsultType.VIDEO, AppointmentStatus.BOOKED, "Follow-up for blood pressure")
        repo.putAppointmentRaw(followUp)
        repo.putSlots(SlotDay("d1_${today + 1}", "d1", today + 1, (repo.takenSlots("d1", today + 1) + 11 * 60).distinct().sorted()))
        repo.putAppointmentRaw(visit("a-demo-ayur", d17, today + 5, 16 * 60, ConsultType.CLINIC, AppointmentStatus.BOOKED, "Knee stiffness and stress").copy(paid = false, payment = "Pay at clinic"))
        repo.putSlots(SlotDay("d17_${today + 5}", "d17", today + 5, (repo.takenSlots("d17", today + 5) + 16 * 60).distinct().sorted()))

        // A video consult that can be joined right now, so the call flow is easy to try.
        if (now.minute in (8 * 60)..(20 * 60 + 30)) {
            val slot = now.minute - now.minute % 20
            repo.putAppointmentRaw(visit("a-demo-now", d2, today, slot, ConsultType.VIDEO, AppointmentStatus.BOOKED, "Fever and sore throat since yesterday"))
            repo.putSlots(SlotDay("d2_$today", "d2", today, (repo.takenSlots("d2", today) + slot).distinct().sorted()))
        }

        repo.sendMessage("a-demo-follow", ChatMessage(senderUid = "doctor-d1", senderName = d1.name, text = "Hello Priya, please keep logging your BP every morning this week. I'll review the trend before our call.", at = stamp(2, 18 * 60), fromDoctor = true))
        repo.sendMessage("a-demo-follow", ChatMessage(senderUid = uid, senderName = patient.name, text = "Sure doctor. Readings are much better since I started Telmisartan 🙏", at = stamp(2, 18 * 60 + 12)))
        repo.sendMessage("a-demo-follow", ChatMessage(senderUid = "doctor-d1", senderName = d1.name, text = "Great to hear! Keep the salt low. See you tomorrow.", at = stamp(1, 9 * 60 + 5), fromDoctor = true))
    }

    /** Epoch millis for [daysAgo] days before now at [minute] of the day (approximate, for ordering). */
    private fun stamp(daysAgo: Int, minute: Int): Long {
        val now = nowLocal()
        val deltaMinutes = daysAgo * 1440L + (now.minute - minute)
        return currentTimeMillis() - deltaMinutes * 60_000L
    }
}
