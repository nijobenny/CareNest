<div align="center">

<img src="screenshots/banner.png" alt="CareNest — doctor booking, video consults, reminders and hospital management"/>

# CareNest

**Your family's health companion — built for India, in 12 Indian languages.**

A full healthcare platform in **Kotlin Multiplatform + Compose Multiplatform** with a **Firebase** backend:
doctor booking, video consultations, e-prescriptions, medicine reminders, vitals tracking and a hospital
management console — with separate experiences for **patients**, **doctors** and **hospital admins**.

![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-1.12-4285F4?logo=jetpackcompose&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore-FFCA28?logo=firebase&logoColor=black)
![Platforms](https://img.shields.io/badge/Platforms-Android%20%7C%20iOS-34A853)
![Languages](https://img.shields.io/badge/UI%20languages-12-E11D48)
![Koin](https://img.shields.io/badge/DI-Koin-F88909)

</div>

---

## ✨ Highlights

- **Three apps in one** — the UI, navigation and permissions change with the signed-in role.
- **12 Indian languages, switchable instantly** — English, हिन्दी, বাংলা, मराठी, తెలుగు, தமிழ், ગુજરાતી, اردو (right-to-left), ಕನ್ನಡ, ଓଡ଼ିଆ, മലയാളം, ਪੰਜਾਬੀ. Every screen, notification, month and weekday name is translated.
- **Real-time** — bookings, queue changes, chat messages and prescriptions appear on other devices instantly via Firestore listeners.
- **Works with or without Firebase** — drop in a `google-services.json` for the cloud; without one, the same code runs on a built-in offline store with rich Indian sample data, so the app is usable straight after cloning.
- **Made for India** — ₹ with Indian digit grouping (₹1,23,456), ABHA health ID, NABH hospitals, doctors who speak your language, Asian BMI cut-offs, 108/112 emergency calling, Ayurveda as a specialty.

## 📱 Screenshots

### Getting started

<p align="center">
  <img src="screenshots/splash.jpg" width="200" alt="Splash"/>
  <img src="screenshots/language.jpg" width="200" alt="Choose your language"/>
  <img src="screenshots/login.jpg" width="200" alt="Sign in"/>
  <img src="screenshots/login-hindi.jpg" width="200" alt="Sign in in Hindi"/>
</p>

### 🧑 Patient

<p align="center">
  <img src="screenshots/home.jpg" width="200" alt="Home"/>
  <img src="screenshots/find-doctor.jpg" width="200" alt="Find a doctor"/>
  <img src="screenshots/hospitals.jpg" width="200" alt="Hospitals"/>
  <img src="screenshots/hospital.jpg" width="200" alt="Hospital detail"/>
</p>
<p align="center">
  <img src="screenshots/book.jpg" width="200" alt="Book appointment"/>
  <img src="screenshots/booked.jpg" width="200" alt="Booking confirmed"/>
  <img src="screenshots/appointments.jpg" width="200" alt="My appointments"/>
  <img src="screenshots/appointment.jpg" width="200" alt="Appointment detail"/>
</p>
<p align="center">
  <img src="screenshots/video.jpg" width="200" alt="Video consult"/>
  <img src="screenshots/chat.jpg" width="200" alt="Chat with doctor"/>
  <img src="screenshots/emergency.jpg" width="200" alt="Emergency SOS"/>
  <img src="screenshots/profile.jpg" width="200" alt="Profile with ABHA ID"/>
</p>

### 💊 Medicines, vitals and records

<p align="center">
  <img src="screenshots/health.jpg" width="200" alt="Medicine reminders"/>
  <img src="screenshots/add-medicine.jpg" width="200" alt="Add medicine"/>
  <img src="screenshots/edit-medicine.jpg" width="200" alt="Edit medicine"/>
  <img src="screenshots/log-reading.jpg" width="200" alt="Log a reading"/>
</p>
<p align="center">
  <img src="screenshots/blood-pressure.jpg" width="200" alt="Blood pressure trend"/>
  <img src="screenshots/records.jpg" width="200" alt="Records"/>
  <img src="screenshots/lab-report.jpg" width="200" alt="Lab report"/>
  <img src="screenshots/prescription.jpg" width="200" alt="E-prescription"/>
</p>

### 🩺 Doctor

<p align="center">
  <img src="screenshots/doctor-home.jpg" width="200" alt="Today"/>
  <img src="screenshots/doctor-schedule.jpg" width="200" alt="Schedule"/>
  <img src="screenshots/doctor-appointment.jpg" width="200" alt="Patient visit"/>
  <img src="screenshots/write-prescription.jpg" width="200" alt="Write prescription"/>
</p>

### 🏥 Hospital admin

<p align="center">
  <img src="screenshots/admin-dashboard.jpg" width="200" alt="Dashboard"/>
  <img src="screenshots/admin-doctors.jpg" width="200" alt="Doctors"/>
  <img src="screenshots/admin-visits.jpg" width="200" alt="Visits"/>
  <img src="screenshots/admin-wards.jpg" width="200" alt="Wards"/>
</p>
<p align="center">
  <img src="screenshots/admin-add-doctor.jpg" width="200" alt="Add doctor"/>
  <img src="screenshots/admin-profile.jpg" width="200" alt="Admin profile"/>
  <img src="screenshots/doctor-profile.jpg" width="200" alt="Doctor profile"/>
  <img src="screenshots/edit-profile.jpg" width="200" alt="Edit profile"/>
</p>

### 🌐 12 Indian languages

<p align="center">
  <img src="screenshots/home-malayalam.jpg" width="200" alt="Malayalam"/>
  <img src="screenshots/home-urdu.jpg" width="200" alt="Urdu, right-to-left"/>
  <img src="screenshots/health-tamil.jpg" width="200" alt="Tamil"/>
  <img src="screenshots/login-hindi.jpg" width="200" alt="Hindi"/>
</p>

### 🌙 Dark theme and accents

<p align="center">
  <img src="screenshots/home-dark.jpg" width="200" alt="Home, dark"/>
  <img src="screenshots/admin-dashboard-dark.jpg" width="200" alt="Dashboard, dark"/>
  <img src="screenshots/blood-sugar.jpg" width="200" alt="Blood sugar, dark"/>
  <img src="screenshots/doctor-patients.jpg" width="200" alt="Patients, dark"/>
</p>
<p align="center">
  <img src="screenshots/find-doctor-dark.jpg" width="200" alt="Find a doctor, dark"/>
  <img src="screenshots/language-dark.jpg" width="200" alt="Language, dark"/>
  <img src="screenshots/settings.jpg" width="200" alt="Theme and accent settings"/>
</p>

## 👥 What each role can do

### 🧑 Patient
- **Find doctors** by specialty, city, language spoken, fee or rating; browse hospitals across six cities.
- **Book** a video consult or clinic visit: 14-day date strip, live slot availability, morning / afternoon / evening slots, UPI / card / pay-at-clinic (demo payment), token number and animated confirmation.
- **Video consultation** — pre-call lobby with connection check and mic/camera toggles, then a private, encrypted Jitsi Meet room.
- **Chat** with the doctor in real time, with quick replies.
- **Medicine reminders** — schedule doses (1-0-1 style), log taken/skipped, 7-day adherence, low-stock refill warnings, and real notifications (AlarmManager on Android, UserNotifications on iOS) that survive reboots.
- **Vitals** — blood pressure, sugar (fasting / after meal), heart rate, SpO₂, weight, temperature; interactive charts with the healthy range shaded, level classification (AHA, ADA and Asian BMI thresholds) and sanity checks on input.
- **Records** — digital prescriptions laid out like an Indian Rx pad (add all medicines to reminders in one tap) and lab reports with range bars.
- **ABHA health ID card**, emergency contact, and an **SOS** screen with one-tap 108 and national helplines.
- Reschedule / cancel (up to 2 h before), rate the visit.

### 🩺 Doctor
- **Today** — "Now seeing" card, live queue, patients waiting, earnings, consultations this week.
- Check patients in, start consultations, mark no-shows and payments.
- Start the **video call** and **chat** with patients.
- **Write e-prescriptions** — one-tap common medicines, morning/afternoon/night toggles, food timing, duration, advice chips and follow-up date. The patient receives it instantly.
- Schedule by day and a searchable patient list; toggle "Accepting bookings".

### 🏥 Hospital admin
- **Dashboard** — today's appointments, revenue, bed occupancy, doctors on duty; 14-day revenue chart, visits by specialty (donut), ward occupancy and top doctors.
- **Doctors** — add/edit doctors (specialty, fees, languages, hours, weekly off), toggle availability.
- **Visits** — all hospital appointments by date and status, with front-desk actions.
- **Wards** — live bed map per ward; tap a bed to admit or discharge a patient.

## 🎨 Design

Rose & plum palette (with Emerald, Saffron, Lavender and Ocean accents), light / dark / system themes that cross-fade, glassmorphism cards, a drifting aurora background and motion everywhere: a beating-heart splash with ripples, spring press effects, staggered entrances, a sliding tab pill, gradient hero cards, animated progress rings, charts that draw themselves in, confetti on booking and when all doses are taken, and a pulsing SOS button. All icons are drawn in code.

## 🚀 Try it

1. Open the project in **Android Studio** and run **androidApp**.
2. Pick a language, then tap a demo account (password `demo1234`):

| Role | Email |
|---|---|
| Patient | `priya@carenest.dev` |
| Doctor | `ananya@carenest.dev` |
| Hospital admin | `admin@carenest.dev` |

The demo patient has a month of readings, medicines, lab reports, past prescriptions, an upcoming follow-up and a video consult you can join right away. The demo doctor and admin get a fresh patient queue every day.

## ☁️ Connect your own Firebase (optional)

1. Create a project in the [Firebase console](https://console.firebase.google.com).
2. Add an Android app with package `com.nijobenny.carenest` and download **google-services.json** into `androidApp/`.
3. Enable **Authentication → Email/Password** and create a **Cloud Firestore** database.
4. Deploy the security rules in [`firestore.rules`](firestore.rules) (`firebase deploy --only firestore:rules`).
5. Run the app. The first sign-in seeds hospitals, doctors and wards; the badge on the login screen shows "Connected to Firebase".

The Gradle build applies the Google Services plugin only when `google-services.json` exists, so the project always builds.

## 🏗️ Architecture

```
shared/src/commonMain/kotlin/com/nijobenny/carenest/
├── model/        Firestore documents (@Serializable, every field defaulted)
├── domain/       Pure rules: calendar maths, BP/sugar/SpO₂/BMI levels, slot generation,
│                 dose schedules & adherence, ₹ formatting, ABHA — unit tested
├── data/
│   ├── DocStore            One interface for collections and documents…
│   ├── FirestoreDocStore   …implemented with Cloud Firestore (real-time snapshots)
│   ├── LocalDocStore       …and with an on-device JSON store (DataStore)
│   ├── Auth                Firebase Authentication / offline sign-in
│   ├── HealthRepository    Every read and write the screens need
│   └── Seeder              Indian sample data and daily demo queues
├── i18n/         Strings for 12 languages (generated from i18n/*.txt)
├── platform/     expect/actual: reminders, notification permission, Firebase detection
└── ui/           Compose screens per role, shared components and theme
```

- **Single source of truth**: screens observe repository `Flow`s, so any change — on this device or another — re-renders automatically.
- **Privacy by design**: patients never read other people's appointments; booked times live in a separate `slots` collection that only stores minutes.
- **Navigation**: a tiny back-stack navigator with animated transitions, shared by Android and iOS.
- **DI**: Koin picks the Firebase or offline implementation at start-up.

### Translations

UI text lives in `i18n/<language>.txt` (one `key=value` per line). Run

```bash
python3 tools/gen_strings.py
```

to regenerate the Kotlin `Strings*` objects; the script checks every placeholder (`{0}`) and list length. A key a language doesn't translate falls back to English.

## 👀 Compose previews

Every screen has `@Preview`s in its own file (49 in total), including dark mode and Hindi, Malayalam, Tamil and right-to-left Urdu variants. `PreviewHost` gives each preview a signed-in patient, doctor or admin and an in-memory store filled with sample data, so previews show real content — not empty loading states — and entrance animations start finished.

## 🧰 Tech stack

Kotlin 2.4 · Compose Multiplatform 1.12 · Material 3 · GitLive Firebase Kotlin SDK (Auth, Firestore) · kotlinx.serialization · kotlinx.coroutines/Flow · kotlinx-datetime · Koin · DataStore · AlarmManager & NotificationCompat · UserNotifications (iOS) · Jitsi Meet (video) · GitHub Actions CI

## 🧪 Tests

```bash
./gradlew :shared:testAndroidHostTest
```

Covers the calendar, blood pressure and sugar classification, Asian BMI cut-offs, Indian number formatting, prescription patterns, dose schedules and adherence, slot availability (past times, lunch break, days off) and Indian ID validation.

---

> CareNest is a portfolio project. Doctors, hospitals and patients in the demo data are fictional, payments are simulated, and the app does not replace professional medical advice. In an emergency in India, call **112** or **108**.
