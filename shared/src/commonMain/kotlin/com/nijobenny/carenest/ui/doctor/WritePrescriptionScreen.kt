package com.nijobenny.carenest.ui.doctor

import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.model.Appointment
import com.nijobenny.carenest.model.Prescription
import com.nijobenny.carenest.model.RxItem
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.LocalToast
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.common.PatientAvatar
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.Chip
import com.nijobenny.carenest.ui.components.FormField
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.GradientButton
import com.nijobenny.carenest.ui.components.QuantityStepper
import com.nijobenny.carenest.ui.components.ScreenHeader
import com.nijobenny.carenest.ui.components.SectionTitle
import com.nijobenny.carenest.ui.components.SegmentedSelector
import com.nijobenny.carenest.ui.components.SkeletonList
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.theme.LocalColors
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.ui.preview.PreviewIds

/** Common Indian outpatient medicines, for one-tap entry. */
private val suggestions = listOf(
    RxItem("Paracetamol", "650 mg", morning = true, noon = true, night = true, days = 3, note = "If fever above 100°F"),
    RxItem("Pantoprazole", "40 mg", morning = true, beforeFood = true, days = 7),
    RxItem("Azithromycin", "500 mg", morning = true, days = 3),
    RxItem("Cetirizine", "10 mg", night = true, days = 5),
    RxItem("Amlodipine", "5 mg", morning = true, days = 30),
    RxItem("Telmisartan", "40 mg", morning = true, days = 30),
    RxItem("Metformin", "500 mg", morning = true, night = true, days = 30),
    RxItem("Atorvastatin", "10 mg", night = true, days = 30),
    RxItem("ORS sachet", "1 sachet in 1 L water", morning = true, noon = true, night = true, days = 3),
    RxItem("Vitamin D3", "60,000 IU", morning = true, days = 8, note = "Once a week"),
)

@Composable
fun WritePrescriptionScreen(appointmentId: String) {
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val s = LocalStrings.current
    val appointment by rememberFlow(appointmentId) { repo.appointment(appointmentId) }
    val a = appointment
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(s.writePrescription, a?.patientName, onBack = { navigator.pop() }, modifier = Modifier.padding(horizontal = 20.dp))
        if (a == null) SkeletonList() else Editor(a)
    }
}

@Composable
private fun Editor(a: Appointment) {
    val repo = LocalRepo.current
    val session = LocalSession.current
    val navigator = LocalNavigator.current
    val toast = LocalToast.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val state by session.state.collectAsStateLifecycle()
    val me = state.user
    val doctor by rememberFlow(a.doctorId) { repo.doctor(a.doctorId) }
    var diagnosis by remember { mutableStateOf("") }
    val items = remember { mutableStateListOf<RxItem>() }
    var advice by remember { mutableStateOf("") }
    var followUp by remember { mutableIntStateOf(7) }
    var saving by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp)) {
        GlassPanel(Modifier.fillMaxWidth().enterUp(0), elevation = 8.dp) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                PatientAvatar(a.patientName)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.patientName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(a.reason.ifBlank { "—" }, style = MaterialTheme.typography.labelMedium, color = colors.textMuted, maxLines = 2)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        FormField(s.diagnosis, diagnosis, { diagnosis = it }, placeholder = s.diagnosisPlaceholder, capitalization = KeyboardCapitalization.Sentences)

        Spacer(Modifier.height(18.dp))
        SectionTitle(s.medicinesCount.fmt(items.size))
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(suggestions) { sug -> Chip("＋ ${sug.name}", false, { if (items.none { it.name == sug.name }) items.add(sug) }) }
        }
        Spacer(Modifier.height(10.dp))
        items.forEachIndexed { index, item ->
            RxItemEditor(item, onChange = { items[index] = it }, onRemove = { items.removeAt(index) }, index = index)
            Spacer(Modifier.height(10.dp))
        }
        Text(
            "＋ " + s.addCustomMedicine,
            style = MaterialTheme.typography.labelLarge,
            color = colors.accent,
            modifier = Modifier.padding(vertical = 6.dp).bounceClick { items.add(RxItem(name = "", dose = "", morning = true, days = 5)) },
        )

        Spacer(Modifier.height(14.dp))
        FormField(s.advice, advice, { advice = it }, placeholder = s.advicePlaceholder, singleLine = false)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(s.adviceChips) { chip -> Chip(chip, false, { advice = if (advice.isBlank()) chip else "$advice. $chip" }) }
        }
        Spacer(Modifier.height(16.dp))
        SectionTitle(s.followUp)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf(0, 3, 7, 14, 30, 90)) { d -> Chip(if (d == 0) s.noFollowUp else s.inDaysShort.fmt(d), followUp == d, { followUp = d }) }
        }
        Spacer(Modifier.height(24.dp))
        GradientButton(
            if (saving) s.pleaseWait else s.issuePrescription,
            enabled = !saving && (diagnosis.isNotBlank() || items.isNotEmpty()) && items.all { it.name.isNotBlank() },
            onClick = {
                saving = true
                scope.launch {
                    val d = doctor
                    val rx = repo.issuePrescription(
                        Prescription(
                            appointmentId = a.id,
                            patientUid = a.patientUid,
                            patientName = a.patientName,
                            patientAge = a.patientAge,
                            patientGender = a.patientGender,
                            doctorId = a.doctorId,
                            doctorName = d?.name ?: me?.name ?: a.doctorName,
                            doctorQualification = d?.qualification.orEmpty(),
                            specialty = a.specialty,
                            hospitalName = a.hospitalName,
                            diagnosis = diagnosis.trim(),
                            items = items.toList(),
                            advice = advice.trim(),
                            followUpDays = followUp,
                        ),
                        a,
                    )
                    toast.success(s.prescriptionIssued)
                    navigator.replace(Route.PrescriptionDetail(rx.id))
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(30.dp))
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun RxItemEditor(item: RxItem, onChange: (RxItem) -> Unit, onRemove: () -> Unit, index: Int) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    GlassPanel(Modifier.fillMaxWidth().enterUp(index), elevation = 8.dp, shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.padding(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                FormField(s.medicineName, item.name, { onChange(item.copy(name = it)) }, Modifier.weight(1.3f), capitalization = KeyboardCapitalization.Words)
                FormField(s.strength, item.dose, { onChange(item.copy(dose = it)) }, Modifier.weight(1f))
                Box(
                    Modifier.padding(bottom = 6.dp).size(40.dp).clip(RoundedCornerShape(12.dp)).background(colors.surfaceHigh).bounceClick(onClick = onRemove),
                    contentAlignment = Alignment.Center,
                ) { Text("✕", color = colors.textMuted) }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DoseToggle("🌅 " + s.morning, item.morning, Modifier.weight(1f)) { onChange(item.copy(morning = !item.morning)) }
                DoseToggle("☀️ " + s.afternoon, item.noon, Modifier.weight(1f)) { onChange(item.copy(noon = !item.noon)) }
                DoseToggle("🌙 " + s.night, item.night, Modifier.weight(1f)) { onChange(item.copy(night = !item.night)) }
            }
            Spacer(Modifier.height(10.dp))
            SegmentedSelector(listOf(false, true), item.beforeFood, { if (it) s.beforeFood else s.afterFood }, { onChange(item.copy(beforeFood = it)) })
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.days, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                QuantityStepper(item.days, { onChange(item.copy(days = it.coerceAtLeast(1))) }, max = 180)
            }
        }
    }
}

@Composable
private fun DoseToggle(label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalColors.current
    val bg by animateColorAsState(if (on) colors.accent else colors.surfaceHigh, tween(200), label = "doseToggle")
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(bg).bounceClick(onClick = onClick).padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge, color = if (on) Color.White else colors.textMuted, maxLines = 1)
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun WritePrescriptionPreview() {
    PreviewHost(Role.DOCTOR) { WritePrescriptionScreen(PreviewIds.QUEUE_FIRST.replace("0", "2")) }
}
