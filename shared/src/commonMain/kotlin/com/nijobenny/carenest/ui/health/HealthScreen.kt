package com.nijobenny.carenest.ui.health

import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.domain.Dose
import com.nijobenny.carenest.domain.HealthRules
import com.nijobenny.carenest.domain.Schedule
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.DoseStatus
import com.nijobenny.carenest.model.Medicine
import com.nijobenny.carenest.model.VitalType
import com.nijobenny.carenest.platform.rememberNotificationPermission
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalNow
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.LocalToast
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.color
import com.nijobenny.carenest.ui.common.DateStrip
import com.nijobenny.carenest.ui.common.LevelPill
import com.nijobenny.carenest.ui.common.TabPage
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.BellGlyph
import com.nijobenny.carenest.ui.components.ConfettiBurst
import com.nijobenny.carenest.ui.components.EmptyView
import com.nijobenny.carenest.ui.components.Fab
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.GradientButton
import com.nijobenny.carenest.ui.components.ProgressRing
import com.nijobenny.carenest.ui.components.SectionTitle
import com.nijobenny.carenest.ui.components.SegmentedSelector
import com.nijobenny.carenest.ui.components.Shimmer
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.main.BottomBarSpace
import com.nijobenny.carenest.ui.medicineColor
import com.nijobenny.carenest.ui.relativeDay
import com.nijobenny.carenest.ui.theme.Feedback
import com.nijobenny.carenest.ui.theme.LocalColors
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.i18n.AppLanguage

private enum class HealthTab { Medicines, Vitals, Records }

@Composable
fun HealthScreen() {
    val s = LocalStrings.current
    val navigator = LocalNavigator.current
    var tab by rememberSaveable { mutableStateOf(HealthTab.Medicines) }
    var showAddVital by remember { mutableStateOf(false) }
    var confetti by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize()) {
        TabPage(s.myHealth, s.myHealthHint) {
            item(key = "seg") {
                SegmentedSelector(
                    HealthTab.entries,
                    tab,
                    {
                        when (it) {
                            HealthTab.Medicines -> s.medicines
                            HealthTab.Vitals -> s.vitals
                            HealthTab.Records -> s.records
                        }
                    },
                    { tab = it },
                )
            }
            item(key = "content") {
                AnimatedContent(targetState = tab, transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) }, label = "healthTab") { t ->
                    when (t) {
                        HealthTab.Medicines -> MedicinesSection(onAllDone = { confetti++ })
                        HealthTab.Vitals -> VitalsSection()
                        HealthTab.Records -> RecordsList()
                    }
                }
            }
        }
        if (tab != HealthTab.Records) {
            Fab(
                if (tab == HealthTab.Medicines) s.addMedicine else s.logReading,
                onClick = { if (tab == HealthTab.Medicines) navigator.push(Route.MedicineForm()) else showAddVital = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = BottomBarSpace),
            )
        }
        AddVitalSheet(visible = showAddVital, initialType = VitalType.BLOOD_PRESSURE, onDismiss = { showAddVital = false })
        ConfettiBurst(confetti)
    }
}

@Composable
private fun MedicinesSection(onAllDone: () -> Unit) {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val toast = LocalToast.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val scope = rememberCoroutineScope()
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val medicines by rememberFlow(user.uid) { repo.medicines(user.uid) }
    val logs by rememberFlow(user.uid) { repo.doseLogs(user.uid) }
    var day by remember { mutableIntStateOf(now.day) }
    val askPermission = rememberNotificationPermission { granted -> if (!granted) toast.info(s.notificationsOff) }

    val meds = medicines
    if (meds == null) {
        Shimmer(Modifier.fillMaxWidth().height(240.dp), RoundedCornerShape(24.dp))
        return
    }
    val doses = Schedule.dosesFor(day, meds, logs.orEmpty())
    val taken = doses.count { it.log?.status == DoseStatus.TAKEN }
    val adherence = Schedule.adherence(now.day, meds, logs.orEmpty())

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DateStrip(now.day - 3, 7, day, onSelect = { day = it })

        GlassPanel(Modifier.fillMaxWidth().enterUp(0)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(if (doses.isEmpty()) 0f else taken / doses.size.toFloat(), size = 84.dp, stroke = 10.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$taken/${doses.size}", textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        Text(s.doses, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.relativeDay(day, now.day), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    if (adherence != null) {
                        Text(s.adherence.fmt(adherence), style = MaterialTheme.typography.bodyMedium, color = if (adherence >= 80) Feedback.Success else Feedback.Warning)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(colors.surfaceHigh).bounceClick { askPermission() }.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BellGlyph(colors.accent, size = 14.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.remindersOn) s.remindersOn else s.remindersOff, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    }
                }
            }
        }

        if (doses.isEmpty()) {
            EmptyView("💊", s.noMedicines, s.noMedicinesHint)
        } else {
            doses.forEachIndexed { i, dose ->
                DoseRow(
                    dose = dose,
                    day = day,
                    index = i,
                    onStatus = { status ->
                        scope.launch {
                            repo.logDose(user.uid, dose.medicine, day, dose.minute, status)
                            if (status == DoseStatus.TAKEN) {
                                val remaining = doses.count { it.log == null && it.key != dose.key }
                                if (remaining == 0 && day == now.day) {
                                    onAllDone()
                                    toast.success(s.allDosesDone)
                                } else {
                                    toast.success(s.doseTaken.fmt(dose.medicine.name))
                                }
                            }
                        }
                    },
                )
            }
        }

        SectionTitle(s.myMedicines, Modifier.padding(top = 8.dp))
        meds.forEachIndexed { i, m -> MedicineRow(m, i) { navigator.push(Route.MedicineForm(m)) } }
        Spacer(Modifier.height(70.dp))
    }
}

@Composable
private fun DoseRow(dose: Dose, day: Int, index: Int, onStatus: (DoseStatus?) -> Unit) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val m = dose.medicine
    val tint = medicineColor(m.color)
    val status = dose.log?.status
    val overdue = status == null && (day < now.day || (day == now.day && dose.minute + 60 < now.minute))
    val bg by animateColorAsState(
        when (status) {
            DoseStatus.TAKEN -> Feedback.Success.copy(alpha = 0.12f)
            DoseStatus.SKIPPED -> colors.surfaceHigh
            null -> colors.glass
        },
        tween(300),
        label = "doseBg",
    )
    Row(
        Modifier.fillMaxWidth().enterUp(index).clip(RoundedCornerShape(22.dp)).background(bg).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(62.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Dates.time12(dose.minute).substringBeforeLast(' '), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium, color = if (overdue) Feedback.Error else colors.textPrimary)
            Text(Dates.time12(dose.minute).substringAfterLast(' '), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
        }
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Text(m.form.emoji, fontSize = 20.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${m.name} ${m.dose}",
                style = MaterialTheme.typography.titleMedium,
                color = if (status == DoseStatus.SKIPPED) colors.textMuted else colors.textPrimary,
                textDecoration = if (status == DoseStatus.SKIPPED) TextDecoration.LineThrough else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                when {
                    status == DoseStatus.TAKEN -> "✓ " + s.taken
                    status == DoseStatus.SKIPPED -> s.skipped
                    overdue -> s.missedDose
                    else -> (if (m.beforeFood) s.beforeFood else s.afterFood) + if (m.note.isNotBlank()) " · ${m.note}" else ""
                },
                style = MaterialTheme.typography.labelMedium,
                color = when {
                    status == DoseStatus.TAKEN -> Feedback.Success
                    overdue -> Feedback.Error
                    else -> colors.textMuted
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (status == null) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(colors.surfaceHigh).bounceClick { onStatus(DoseStatus.SKIPPED) }, contentAlignment = Alignment.Center) {
                Text("✕", color = colors.textMuted, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(38.dp).clip(CircleShape).background(tint).bounceClick { onStatus(DoseStatus.TAKEN) }, contentAlignment = Alignment.Center) {
                Text("✓", color = Color.White, style = MaterialTheme.typography.titleMedium)
            }
        } else {
            Text(
                s.undo,
                style = MaterialTheme.typography.labelLarge,
                color = colors.accent,
                modifier = Modifier.clip(RoundedCornerShape(50)).bounceClick { onStatus(null) }.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun MedicineRow(m: Medicine, index: Int, onClick: () -> Unit) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val tint = medicineColor(m.color)
    val perDay = m.times.size.coerceAtLeast(1)
    val daysLeft = m.stock / perDay
    val lowStock = m.stock in 1..(perDay * 7) && m.active
    GlassPanel(Modifier.fillMaxWidth().enterUp(index).bounceClick(onClick = onClick).graphicsLayer { alpha = if (Schedule.isActiveOn(m, now.day)) 1f else 0.55f }, elevation = 6.dp) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(5.dp).height(42.dp).clip(RoundedCornerShape(50)).background(tint))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${m.name} · ${m.dose}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${s.label(m.form)} · ${m.times.joinToString(", ") { Dates.time12(it) }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (lowStock) {
                    Text("⚠️ " + s.refillSoon.fmt(m.stock, daysLeft), style = MaterialTheme.typography.labelMedium, color = Feedback.Warning)
                }
            }
            Text(
                if (m.days == 0) s.ongoing else s.daysCourse.fmt(m.days),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
            )
        }
    }
}

@Composable
private fun VitalsSection() {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val vitals by rememberFlow(user.uid) { repo.vitals(user.uid) }
    val all = vitals
    if (all == null) {
        Shimmer(Modifier.fillMaxWidth().height(300.dp), RoundedCornerShape(24.dp))
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VitalType.entries.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEachIndexed { col, type ->
                    val list = all.filter { it.type == type }
                    val latest = list.lastOrNull()
                    val level = latest?.let { HealthRules.level(it, user.heightCm) }
                    GlassPanel(Modifier.weight(1f).enterUp(row * 2 + col).bounceClick { navigator.push(Route.VitalDetail(type)) }, elevation = 8.dp, shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(type.emoji, fontSize = 20.sp)
                                Spacer(Modifier.width(6.dp))
                                Text(s.label(type), style = MaterialTheme.typography.labelLarge, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(latest?.let { HealthRules.format(it) } ?: "—", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary, maxLines = 1)
                                Spacer(Modifier.width(4.dp))
                                Text(type.unit, style = MaterialTheme.typography.labelMedium, color = colors.textMuted, modifier = Modifier.padding(bottom = 3.dp))
                            }
                            Spacer(Modifier.height(8.dp))
                            Sparkline(list.takeLast(10).map { it.value }, level?.color() ?: colors.accent, Modifier.fillMaxWidth().height(28.dp))
                            Spacer(Modifier.height(8.dp))
                            if (level != null) LevelPill(level) else Text(s.noReadings, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                        }
                    }
                }
            }
        }
        // BMI card.
        val weight = all.lastOrNull { it.type == VitalType.WEIGHT }
        val bmi = weight?.let { HealthRules.bmi(it.value, user.heightCm) }
        if (bmi != null) {
            val level = HealthRules.bmiLevel(bmi)
            GlassPanel(Modifier.fillMaxWidth().enterUp(6), elevation = 8.dp) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.bmi, style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                        Text(bmi.toString(), style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                        Text(s.bmiHint, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    }
                    LevelPill(level)
                }
            }
        } else if (user.heightCm == 0) {
            GlassPanel(Modifier.fillMaxWidth().bounceClick { navigator.push(Route.EditProfile) }, elevation = 6.dp) {
                Text("📏 " + s.addHeightForBmi, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.padding(16.dp))
            }
        }
        Spacer(Modifier.height(70.dp))
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun HealthPreview() {
    PreviewHost(Role.PATIENT) { HealthScreen() }
}

@Preview
@Composable
private fun HealthTamilPreview() {
    PreviewHost(Role.PATIENT, language = AppLanguage.TAMIL, dark = true) { HealthScreen() }
}
