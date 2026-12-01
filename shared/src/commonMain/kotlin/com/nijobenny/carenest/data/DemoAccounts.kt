package com.nijobenny.carenest.data

import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.model.UserProfile
import com.nijobenny.carenest.platform.currentTimeMillis

data class DemoAccount(val email: String, val role: Role, val profile: (uid: String) -> UserProfile)

/** One-tap demo logins for each role (password demo1234). */
object DemoAccounts {
    const val PASSWORD = "demo1234"
    const val DEMO_HOSPITAL = "h1"
    const val DEMO_DOCTOR = "d1"

    val patient = DemoAccount("priya@carenest.dev", Role.PATIENT) { uid ->
        UserProfile(
            uid = uid,
            name = "Priya Nair",
            email = "priya@carenest.dev",
            phone = "+91 98950 43210",
            role = Role.PATIENT,
            gender = "F",
            birthYear = 1988,
            bloodGroup = "B+",
            heightCm = 162,
            allergies = "Penicillin",
            conditions = "Type 2 diabetes, Hypertension",
            city = "Kochi",
            emergencyName = "Rajesh Nair",
            emergencyPhone = "+91 98470 12345",
            abhaId = "91234567890123",
            createdAt = currentTimeMillis(),
        )
    }

    val doctor = DemoAccount("ananya@carenest.dev", Role.DOCTOR) { uid ->
        UserProfile(
            uid = uid,
            name = "Dr. Ananya Menon",
            email = "ananya@carenest.dev",
            phone = "+91 94470 22110",
            role = Role.DOCTOR,
            gender = "F",
            birthYear = 1984,
            city = "Kochi",
            doctorId = DEMO_DOCTOR,
            hospitalId = DEMO_HOSPITAL,
            createdAt = currentTimeMillis(),
        )
    }

    val admin = DemoAccount("admin@carenest.dev", Role.ADMIN) { uid ->
        UserProfile(
            uid = uid,
            name = "Thomas Kurian",
            email = "admin@carenest.dev",
            phone = "+91 98460 77001",
            role = Role.ADMIN,
            gender = "M",
            birthYear = 1979,
            city = "Kochi",
            hospitalId = DEMO_HOSPITAL,
            createdAt = currentTimeMillis(),
        )
    }

    val all = listOf(patient, doctor, admin)

    fun isDemo(email: String) = all.any { it.email.equals(email.trim(), ignoreCase = true) }
}
