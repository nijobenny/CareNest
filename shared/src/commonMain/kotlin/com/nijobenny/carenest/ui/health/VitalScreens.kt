package com.nijobenny.carenest.ui.health

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.domain.HealthRules
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.SugarContext
import com.nijobenny.carenest.model.VitalEntry
import com.nijobenny.carenest.model.VitalType
import com.nijobenny.carenest.platform.nowLocal
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.LocalToast
import com.nijobenny.carenest.ui.color
import com.nijobenny.carenest.ui.common.LevelPill
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.BottomSheet
import com.nijobenny.carenest.ui.components.Chip
import com.nijobenny.carenest.ui.components.EmptyView
import com.nijobenny.carenest.ui.components.FormField
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.GradientButton
import com.nijobenny.carenest.ui.components.ScreenHeader
import com.nijobenny.carenest.ui.components.SectionTitle
import com.nijobenny.carenest.ui.components.SegmentedSelector
import com.nijobenny.carenest.ui.components.StatTile
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.components.shake
import com.nijobenny.carenest.ui.relativeDay
import com.nijobenny.carenest.ui.theme.Feedback
import com.nijobenny.carenest.ui.theme.LocalColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.model.Role

private enum class Range(val days: Int) { Week(7), Month(30), All(100_000) }

@Composable
fun VitalDetailScreen(type: VitalType) {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val vitals by rememberFlow(user.uid) { repo.vitals(user.uid) }
    var range by remember { mutableStateOf(Range.Month) }
    var context by remember { mutableStateOf(SugarContext.FASTING) }
    var showAdd by remember { mutableStateOf(false) }
    val today = nowLocal().day
    val list = vitals.orEmpty()
        .filter { it.type == type && it.day > today - range.days }
        .filter { type != VitalType.SUGAR || it.sugarContext == context }
    val latest = list.lastOrNull()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { ScreenHeader("${type.emoji} ${s.label(type)}", type.unit, onBack = { navigator.pop() }) }
            if (type == VitalType.SUGAR) {
                item {
                    SegmentedSelector(SugarContext.entries, context, { s.label(it) }, { context = it })
                }
            }
            item {
                SegmentedSelector(Range.entries, range, {
                    when (it) {
                        Range.Week -> s.range7d
                        Range.Month -> s.range30d
                        Range.All -> s.all
                    }
                }, { range = it })
            }
            item {
                GlassPanel(Modifier.fillMaxWidth().enterUp(0), shape = RoundedCornerShape(28.dp)) {
                    Column(Modifier.padding(18.dp)) {
                        if (latest != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(s.latest.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.textMuted, modifier = Modifier.weight(1f))
                                LevelPill(HealthRules.level(latest, user.heightCm))
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        if (list.size >= 2) {
                            VitalChart(list, type)
                        } else if (latest != null) {
                            Text(HealthRules.format(latest), style = MaterialTheme.typography.displaySmall, color = colors.textPrimary)
                            Text(s.addMoreForChart, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        } else {
                            EmptyView(type.emoji, s.noReadings, s.noReadingsHint)
                        }
                    }
                }
            }
            if (list.isNotEmpty()) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.enterUp(1)) {
                        fun num(v: Double) = if (type == VitalType.WEIGHT || type == VitalType.TEMPERATURE) HealthRules.oneDecimal(v) else v.roundToInt().toString()
                        if (type == VitalType.BLOOD_PRESSURE) {
                            StatTile("${list.map { it.value }.average().roundToInt()}/${list.map { it.value2 }.average().roundToInt()}", s.average)
                        } else {
                            StatTile(num(list.map { it.value }.average()), s.average)
                        }
                        StatTile(num(list.minOf { it.value }), s.lowest)
                        StatTile(num(list.maxOf { it.value }), s.highest)
                    }
                }
                item { SectionTitle(s.history, Modifier.padding(top = 6.dp)) }
                val rows = list.reversed()
                items(rows.size, key = { rows[it].id }) { i ->
                    val e = rows[i]
                    val level = HealthRules.level(e, user.heightCm)
                    GlassPanel(Modifier.fillMaxWidth().enterUp(i + 2), elevation = 4.dp, shape = RoundedCornerShape(20.dp)) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(level.color()))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${HealthRules.format(e)} ${type.unit}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("${s.relativeDay(e.day, today)} · ${Dates.time12(e.minute)}" + if (e.note.isNotBlank()) " · ${e.note}" else "", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                            }
                            Text(
                                "✕",
                                color = colors.textMuted,
                                modifier = Modifier.clip(CircleShape).bounceClick { scope.launch { repo.deleteVital(user.uid, e.id) } }.padding(8.dp),
                            )
                        }
                    }
                }
            }
        }
        GradientButton(
            "＋ " + s.logReading,
            onClick = { showAdd = true },
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(20.dp),
        )
        AddVitalSheet(visible = showAdd, initialType = type, onDismiss = { showAdd = false })
    }
}

/** Bottom sheet to log a reading, with live classification and a sanity check. */
@Composable
fun AddVitalSheet(visible: Boolean, initialType: VitalType, onDismiss: () -> Unit) {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val toast = LocalToast.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val state by session.state.collectAsStateLifecycle()
    var type by remember { mutableStateOf(initialType) }
    var v1 by remember { mutableStateOf("") }
    var v2 by remember { mutableStateOf("") }
    var context by remember { mutableStateOf(SugarContext.FASTING) }
    var note by remember { mutableStateOf("") }
    var shakeKey by remember { mutableStateOf(0) }
    LaunchedEffect(visible) {
        if (visible) {
            type = initialType
            v1 = ""
            v2 = ""
            note = ""
        }
    }
    val value = v1.replace(',', '.').toDoubleOrNull()
    val value2 = v2.replace(',', '.').toDoubleOrNull() ?: 0.0
    val preview = value?.let { VitalEntry(type = type, value = it, value2 = value2, sugarContext = context) }
    val valid = value != null && HealthRules.plausible(type, value, value2) && (type != VitalType.BLOOD_PRESSURE || v2.isNotBlank())

    BottomSheet(visible = visible, onDismiss = onDismiss) {
        Text(s.logReading, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(VitalType.entries) { t -> Chip("${t.emoji} ${s.label(t)}", t == type, { type = t; v1 = ""; v2 = "" }) }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.shake(shakeKey)) {
            if (type == VitalType.BLOOD_PRESSURE) {
                FormField(s.systolic, v1, { v1 = it.filter { c -> c.isDigit() }.take(3) }, Modifier.weight(1f), placeholder = "120", keyboardType = KeyboardType.Number)
                FormField(s.diastolic, v2, { v2 = it.filter { c -> c.isDigit() }.take(3) }, Modifier.weight(1f), placeholder = "80", keyboardType = KeyboardType.Number)
            } else {
                val hint = when (type) {
                    VitalType.SUGAR -> "95"
                    VitalType.HEART_RATE -> "72"
                    VitalType.SPO2 -> "98"
                    VitalType.WEIGHT -> "65.5"
                    VitalType.TEMPERATURE -> "98.6"
                    else -> ""
                }
                FormField("${s.label(type)} (${type.unit})", v1, { v1 = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(5) }, Modifier.weight(1f), placeholder = hint, keyboardType = KeyboardType.Decimal)
            }
        }
        if (type == VitalType.SUGAR) {
            Spacer(Modifier.height(12.dp))
            SegmentedSelector(SugarContext.entries, context, { s.label(it) }, { context = it })
        }
        Spacer(Modifier.height(12.dp))
        FormField(s.noteOptional, note, { note = it }, placeholder = s.notePlaceholder)
        Spacer(Modifier.height(12.dp))
        if (preview != null && valid) {
            val level = HealthRules.level(preview, state.user?.heightCm ?: 0)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(level.color().copy(alpha = 0.12f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(type.emoji, fontSize = 18.sp)
                Spacer(Modifier.width(10.dp))
                Text(s.readingIs.fmt(s.label(level)), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                LevelPill(level)
            }
            Spacer(Modifier.height(12.dp))
        } else if (value != null && !valid) {
            Text(s.checkValue, style = MaterialTheme.typography.labelMedium, color = Feedback.Error)
            Spacer(Modifier.height(12.dp))
        }
        GradientButton(s.save, enabled = v1.isNotBlank(), onClick = {
            val user = state.user ?: return@GradientButton
            if (!valid || value == null) {
                shakeKey++
                return@GradientButton
            }
            val now = nowLocal()
            scope.launch {
                repo.addVital(user.uid, VitalEntry(type = type, value = value, value2 = value2, sugarContext = context, day = now.day, minute = now.minute, note = note.trim()))
                toast.success(s.readingSaved)
                onDismiss()
            }
        }, modifier = Modifier.fillMaxWidth())
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun VitalBloodPressurePreview() {
    PreviewHost(Role.PATIENT) { VitalDetailScreen(VitalType.BLOOD_PRESSURE) }
}

@Preview
@Composable
private fun VitalSugarPreview() {
    PreviewHost(Role.PATIENT, dark = true) { VitalDetailScreen(VitalType.SUGAR) }
}

@Preview
@Composable
private fun AddVitalSheetPreview() {
    PreviewHost(Role.PATIENT) { AddVitalSheet(visible = true, initialType = VitalType.BLOOD_PRESSURE, onDismiss = {}) }
}
