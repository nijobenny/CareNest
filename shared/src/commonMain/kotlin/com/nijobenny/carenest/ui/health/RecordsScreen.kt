package com.nijobenny.carenest.ui.health

import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.domain.HealthRules
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.LabResult
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.DocGlyph
import com.nijobenny.carenest.ui.components.EmptyView
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.Pill
import com.nijobenny.carenest.ui.components.ScreenHeader
import com.nijobenny.carenest.ui.components.SectionTitle
import com.nijobenny.carenest.ui.components.SkeletonList
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.longDate
import com.nijobenny.carenest.ui.shortDate
import com.nijobenny.carenest.ui.theme.Feedback
import com.nijobenny.carenest.ui.theme.LocalColors
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.ui.preview.PreviewIds

/** Prescriptions and lab reports for the signed-in patient. */
@Composable
fun RecordsList() {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val prescriptions by rememberFlow(user.uid) { repo.patientPrescriptions(user.uid) }
    val reports by rememberFlow(user.uid) { repo.reports(user.uid) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(s.prescriptions)
        val rx = prescriptions.orEmpty()
        if (prescriptions != null && rx.isEmpty()) EmptyView("📝", s.noPrescriptions, s.noPrescriptionsHint)
        rx.forEachIndexed { i, p ->
            RecordRow(
                emoji = "📝",
                tint = colors.accent,
                title = p.diagnosis.ifBlank { s.label(p.specialty) },
                subtitle = "${p.doctorName} · ${s.shortDate(p.day)}",
                trailing = s.medicinesCount.fmt(p.items.size),
                index = i,
            ) { navigator.push(Route.PrescriptionDetail(p.id)) }
        }
        SectionTitle(s.labReports, Modifier.padding(top = 8.dp))
        val list = reports.orEmpty()
        if (reports != null && list.isEmpty()) EmptyView("🧪", s.noReports, s.noReportsHint)
        list.forEachIndexed { i, r ->
            val flagged = r.results.count { it.value < it.low || it.value > it.high }
            RecordRow(
                emoji = "🧪",
                tint = Color(0xFF0EA5E9),
                title = r.title,
                subtitle = "${r.lab} · ${s.shortDate(r.day)}",
                trailing = if (flagged > 0) s.outOfRange.fmt(flagged) else s.allNormal,
                trailingColor = if (flagged > 0) Feedback.Warning else Feedback.Success,
                index = i + rx.size,
            ) { navigator.push(Route.ReportDetail(r.id)) }
        }
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun RecordRow(
    emoji: String,
    tint: Color,
    title: String,
    subtitle: String,
    trailing: String,
    index: Int,
    trailingColor: Color? = null,
    onClick: () -> Unit,
) {
    val colors = LocalColors.current
    GlassPanel(Modifier.fillMaxWidth().enterUp(index).bounceClick(onClick = onClick), elevation = 8.dp) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(tint.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Text(emoji, fontSize = 22.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Text(trailing, style = MaterialTheme.typography.labelMedium, color = trailingColor ?: colors.textMuted)
        }
    }
}

@Composable
fun RecordsScreen(pushed: Boolean) {
    val navigator = LocalNavigator.current
    val s = LocalStrings.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        ScreenHeader(s.records, s.recordsHint, onBack = if (pushed) ({ navigator.pop() }) else null)
        Spacer(Modifier.height(12.dp))
        RecordsList()
    }
}

/** Lab report with a range bar for every result. */
@Composable
fun ReportDetailScreen(id: String) {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val report by rememberFlow(user.uid, id) { repo.report(user.uid, id) }
    val r = report
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        ScreenHeader(r?.title ?: "", r?.let { "${it.lab} · ${s.longDate(it.day)}" }, onBack = { navigator.pop() })
        if (r == null) {
            SkeletonList()
            return@Column
        }
        Spacer(Modifier.height(12.dp))
        GlassPanel(Modifier.fillMaxWidth().enterUp(0), shape = RoundedCornerShape(26.dp)) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DocGlyph(colors.accent, filled = true, size = 26.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(r.category, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                    Pill(s.resultsCount.fmt(r.results.size), colors.accent)
                }
                Spacer(Modifier.height(10.dp))
                r.results.forEachIndexed { i, result -> ResultRow(result, i) }
            }
        }
        if (r.doctorNote.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            GlassPanel(Modifier.fillMaxWidth().enterUp(2), elevation = 8.dp) {
                Row(Modifier.padding(16.dp)) {
                    Text("🩺", fontSize = 20.sp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(s.doctorsNote.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        Spacer(Modifier.height(4.dp))
                        Text(r.doctorNote, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(s.reportDisclaimer, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun ResultRow(r: LabResult, index: Int) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    val high = r.value > r.high
    val low = r.value < r.low
    val tint = if (high || low) Feedback.Warning else Feedback.Success
    val inPreview = LocalInspectionMode.current
    var started by remember { mutableStateOf(inPreview) }
    LaunchedEffect(Unit) { started = true }
    Column(Modifier.padding(vertical = 10.dp).enterUp(index + 1)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
            Text("${HealthRules.oneDecimal(r.value)} ${r.unit}", style = MaterialTheme.typography.titleMedium, color = tint)
        }
        Spacer(Modifier.height(8.dp))
        // Range bar: the healthy band sits in the middle third.
        val span = (r.high - r.low).takeIf { it > 0 } ?: 1.0
        val min = r.low - span
        val max = r.high + span
        val pos = ((r.value - min) / (max - min)).coerceIn(0.02, 0.98).toFloat()
        BoxWithConstraints(Modifier.fillMaxWidth().height(14.dp)) {
            Row(Modifier.fillMaxWidth().height(8.dp).align(Alignment.Center).clip(RoundedCornerShape(50))) {
                Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF0EA5E9).copy(alpha = 0.35f)))
                Box(Modifier.weight(1f).fillMaxHeight().background(Brush.horizontalGradient(listOf(Color(0xFF34D399), Color(0xFF10B981)))))
                Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFF97316).copy(alpha = 0.4f)))
            }
            val animated by animateFloatAsState(if (started) pos else 0f, tween(900, delayMillis = 120 * index), label = "marker")
            val x = maxWidth * animated - 7.dp
            Box(Modifier.offset(x = x).size(14.dp).clip(CircleShape).background(Color.White).padding(3.dp).clip(CircleShape).background(tint))
        }
        Spacer(Modifier.height(4.dp))
        Row {
            Text(s.normalRange.fmt("${HealthRules.oneDecimal(r.low)}–${HealthRules.oneDecimal(r.high)} ${r.unit}"), style = MaterialTheme.typography.labelMedium, color = colors.textMuted, modifier = Modifier.weight(1f))
            Text(if (high) s.lvHigh else if (low) s.lvLow else s.lvNormal, style = MaterialTheme.typography.labelMedium, color = tint)
        }
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun RecordsPreview() {
    PreviewHost(Role.PATIENT) { RecordsScreen(pushed = true) }
}

@Preview
@Composable
private fun ReportDetailPreview() {
    PreviewHost(Role.PATIENT) { ReportDetailScreen(PreviewIds.REPORT) }
}
