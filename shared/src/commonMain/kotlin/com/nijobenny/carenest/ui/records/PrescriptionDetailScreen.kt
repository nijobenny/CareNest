package com.nijobenny.carenest.ui.records

import androidx.compose.foundation.Canvas
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.domain.Prescribing
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.Prescription
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.LocalToast
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.Divider
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.GradientButton
import com.nijobenny.carenest.ui.components.ScreenHeader
import com.nijobenny.carenest.ui.components.SkeletonList
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.longDate
import com.nijobenny.carenest.ui.theme.LocalColors
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.ui.preview.PreviewIds

/** Digital prescription laid out like an Indian clinic's Rx pad. */
@Composable
fun PrescriptionDetailScreen(id: String) {
    val repo = LocalRepo.current
    val session = LocalSession.current
    val navigator = LocalNavigator.current
    val toast = LocalToast.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val state by session.state.collectAsStateLifecycle()
    val prescription by rememberFlow(id) { repo.prescription(id) }
    val rx = prescription
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        ScreenHeader(s.prescription, rx?.let { s.longDate(it.day) }, onBack = { navigator.pop() })
        if (rx == null) {
            SkeletonList()
            return@Column
        }
        Spacer(Modifier.height(12.dp))
        RxPad(rx)
        Spacer(Modifier.height(16.dp))
        val user = state.user
        if (user != null && user.role == Role.PATIENT && rx.items.isNotEmpty()) {
            GradientButton("⏰ " + s.addToReminders, onClick = {
                scope.launch {
                    val added = repo.addPrescriptionToReminders(user.uid, rx)
                    toast.success(if (added > 0) s.remindersAdded.fmt(added) else s.alreadyInReminders)
                }
            }, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(30.dp))
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
fun RxPad(rx: Prescription) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    GlassPanel(Modifier.fillMaxWidth().enterUp(0), shape = RoundedCornerShape(24.dp)) {
        Column {
            // Letterhead.
            Box(Modifier.fillMaxWidth().background(colors.horizontalGradient).padding(18.dp)) {
                Column {
                    Text(rx.hospitalName, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                    Text(rx.doctorName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text("${rx.doctorQualification} · ${s.label(rx.specialty)}", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                }
            }
            Column(Modifier.padding(18.dp)) {
                Row {
                    Column(Modifier.weight(1f)) {
                        Text(s.patient.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        Text(rx.patientName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            listOfNotNull(
                                if (rx.patientAge > 0) "${rx.patientAge} ${s.yearsShort}" else null,
                                when (rx.patientGender) { "F" -> s.female; "M" -> s.male; else -> null },
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(s.date.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        Text(s.longDate(rx.day), style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    }
                }
                Divider()
                if (rx.diagnosis.isNotBlank()) {
                    Text(s.diagnosis.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Text(rx.diagnosis, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(12.dp))
                }
                Text("℞", fontSize = 34.sp, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, color = colors.accent)
                rx.items.forEachIndexed { i, item ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
                        Text("${i + 1}.", style = MaterialTheme.typography.titleMedium, color = colors.textMuted, modifier = Modifier.width(24.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${item.name} ${item.dose}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                listOf(if (item.beforeFood) s.beforeFood else s.afterFood, s.daysCourse.fmt(item.days)).joinToString(" · ") +
                                    if (item.note.isNotBlank()) " · ${item.note}" else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted,
                            )
                        }
                        PatternBadge(Prescribing.pattern(item.morning, item.noon, item.night))
                    }
                }
                if (rx.advice.isNotBlank()) {
                    Divider()
                    Text(s.advice.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Spacer(Modifier.height(4.dp))
                    Text(rx.advice, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                }
                if (rx.followUpDays > 0) {
                    Spacer(Modifier.height(12.dp))
                    Text("📅 " + s.followUpOn.fmt(s.longDate(rx.day + rx.followUpDays)), style = MaterialTheme.typography.titleMedium, color = colors.accent)
                }
                Spacer(Modifier.height(18.dp))
                // Signature.
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(s.digitallySigned, style = MaterialTheme.typography.labelMedium, color = colors.textMuted, modifier = Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.width(110.dp).height(34.dp)) {
                            val p = Path().apply {
                                moveTo(4f, size.height * 0.7f)
                                cubicTo(size.width * 0.15f, 0f, size.width * 0.25f, size.height, size.width * 0.38f, size.height * 0.45f)
                                cubicTo(size.width * 0.5f, 0f, size.width * 0.55f, size.height * 0.9f, size.width * 0.7f, size.height * 0.5f)
                                cubicTo(size.width * 0.8f, size.height * 0.2f, size.width * 0.9f, size.height * 0.8f, size.width - 4f, size.height * 0.35f)
                            }
                            drawPath(p, Brush.horizontalGradient(listOf(colors.accent3, colors.accent)), style = Stroke(2.5f * density, cap = StrokeCap.Round))
                        }
                        Box(Modifier.width(120.dp).height(1.dp).background(colors.glassBorder))
                        Text(rx.doctorName, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    }
                }
            }
        }
    }
}

/** "1-0-1" with each dose lit up. */
@Composable
private fun PatternBadge(pattern: String) {
    val colors = LocalColors.current
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).background(colors.surfaceHigh).padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        pattern.split('-').forEachIndexed { i, part ->
            if (i > 0) Text("-", color = colors.textMuted, style = MaterialTheme.typography.labelLarge)
            Text(part, style = MaterialTheme.typography.titleMedium, color = if (part == "1") colors.accent else colors.textMuted)
        }
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun PrescriptionPreview() {
    PreviewHost(Role.PATIENT) { PrescriptionDetailScreen(PreviewIds.PRESCRIPTION) }
}
