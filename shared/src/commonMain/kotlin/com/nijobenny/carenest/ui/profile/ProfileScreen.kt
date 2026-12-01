package com.nijobenny.carenest.ui.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.data.DataMode
import com.nijobenny.carenest.domain.Ids
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.model.UserProfile
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.common.PatientAvatar
import com.nijobenny.carenest.ui.common.TabPage
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.ChevronGlyph
import com.nijobenny.carenest.ui.components.ConfirmDialog
import com.nijobenny.carenest.ui.components.GearGlyph
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.GlobeGlyph
import com.nijobenny.carenest.ui.components.HospitalGlyph
import com.nijobenny.carenest.ui.components.LogoutGlyph
import com.nijobenny.carenest.ui.components.Pill
import com.nijobenny.carenest.ui.components.SirenGlyph
import com.nijobenny.carenest.ui.components.ToggleSwitch
import com.nijobenny.carenest.ui.components.UserGlyph
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.theme.Feedback
import com.nijobenny.carenest.ui.theme.LocalColors
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost

@Composable
fun ProfileScreen() {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    var confirmLogout by remember { mutableStateOf(false) }

    Box {
        TabPage(s.tabProfile) {
            item(key = "card") {
                GlassPanel(Modifier.fillMaxWidth().enterUp(0), shape = RoundedCornerShape(28.dp)) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        PatientAvatar(user.name, 64.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(user.name, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(user.email, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(6.dp))
                            Pill(s.label(user.role), when (user.role) { Role.PATIENT -> colors.accent; Role.DOCTOR -> Color(0xFF0EA5E9); Role.ADMIN -> Color(0xFF8B5CF6) })
                        }
                    }
                }
            }
            when (user.role) {
                Role.PATIENT -> {
                    item(key = "abha") { HealthIdCard(user) }
                    item(key = "medical") { MedicalInfo(user) }
                }
                Role.DOCTOR -> item(key = "doctor") { DoctorAvailability(user) }
                Role.ADMIN -> item(key = "hospital") { AdminHospital(user) }
            }
            item(key = "menu") {
                GlassPanel(Modifier.fillMaxWidth().enterUp(3), elevation = 8.dp) {
                    Column(Modifier.padding(vertical = 6.dp)) {
                        MenuRow({ UserGlyph(colors.accent, filled = false, size = 20.dp) }, s.editProfile) { navigator.push(Route.EditProfile) }
                        MenuRow({ GlobeGlyph(colors.accent, size = 20.dp) }, s.language, state.language?.nativeName) { navigator.push(Route.Language) }
                        MenuRow({ GearGlyph(colors.accent, size = 20.dp) }, s.settings) { navigator.push(Route.Settings) }
                        if (user.role == Role.PATIENT) {
                            MenuRow({ HospitalGlyph(colors.accent, size = 20.dp) }, s.hospitals) { navigator.push(Route.Hospitals) }
                            MenuRow({ SirenGlyph(Feedback.Error, size = 20.dp) }, s.emergency) { navigator.push(Route.Emergency) }
                        }
                        MenuRow({ LogoutGlyph(Feedback.Error, size = 20.dp) }, s.signOut, danger = true) { confirmLogout = true }
                    }
                }
            }
            item(key = "footer") {
                Text(
                    "CareNest 1.0 · " + if (repo.mode == DataMode.FIREBASE) s.modeFirebase else s.modeOffline,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
            }
        }
        ConfirmDialog(
            visible = confirmLogout,
            emoji = "👋",
            title = s.signOutTitle,
            message = s.signOutMessage,
            confirmText = s.signOut,
            destructive = true,
            onConfirm = {
                confirmLogout = false
                session.signOut()
            },
            onDismiss = { confirmLogout = false },
        )
    }
}

/** ABHA (Ayushman Bharat Health Account) card with a decorative code pattern. */
@Composable
private fun HealthIdCard(user: UserProfile) {
    val navigator = LocalNavigator.current
    val s = LocalStrings.current
    val colors = LocalColors.current
    Box(
        Modifier.fillMaxWidth().enterUp(1).shadow(18.dp, RoundedCornerShape(26.dp), ambientColor = colors.accent, spotColor = colors.accent)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF0F766E), Color(0xFF0E7490), Color(0xFF1E3A8A))))
            .bounceClick { navigator.push(Route.EditProfile) },
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(Color.White.copy(alpha = 0.08f), radius = size.height * 0.8f, center = Offset(size.width * 0.95f, 0f))
            drawCircle(Color.White.copy(alpha = 0.06f), radius = size.height * 0.5f, center = Offset(size.width * 0.1f, size.height * 1.1f))
        }
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.healthId.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                Spacer(Modifier.height(6.dp))
                Text(
                    if (user.abhaId.isBlank()) s.addAbha else Ids.formatAbha(user.abhaId),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                Spacer(Modifier.height(4.dp))
                Text(user.name, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                Text(
                    listOfNotNull(user.bloodGroup.ifBlank { null }?.let { "🩸 $it" }, user.city.ifBlank { null }).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.75f),
                )
            }
            // A deterministic grid derived from the ID, so each card looks unique.
            val seed = (user.abhaId.ifBlank { user.uid }).hashCode()
            Canvas(Modifier.size(74.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(6.dp)) {
                val n = 9
                val cell = size.minDimension / n
                for (y in 0 until n) for (x in 0 until n) {
                    val corner = (x < 3 && y < 3) || (x > 5 && y < 3) || (x < 3 && y > 5)
                    val on = if (corner) (x % 3 != 1 || y % 3 != 1) && !(x in 3..5) else ((seed shr ((x * 7 + y * 3) % 31)) and 1) == 1
                    if (on) drawRect(Color(0xFF0F172A), topLeft = Offset(x * cell, y * cell), size = Size(cell, cell))
                }
            }
        }
    }
}

@Composable
private fun MedicalInfo(user: UserProfile) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    GlassPanel(Modifier.fillMaxWidth().enterUp(2), elevation = 8.dp) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoTile("🩸", s.bloodGroup, user.bloodGroup.ifBlank { "—" }, Modifier.weight(1f))
                InfoTile("📏", s.height, if (user.heightCm > 0) "${user.heightCm} cm" else "—", Modifier.weight(1f))
                InfoTile("🎂", s.age, if (user.birthYear > 0) "${com.nijobenny.carenest.domain.Dates.civil(com.nijobenny.carenest.platform.nowLocal().day).year - user.birthYear}" else "—", Modifier.weight(1f))
            }
            if (user.allergies.isNotBlank()) LabeledLine("⚠️", s.allergies, user.allergies, Feedback.Warning)
            if (user.conditions.isNotBlank()) LabeledLine("🩺", s.conditions, user.conditions, colors.accent)
            if (user.emergencyPhone.isNotBlank()) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Feedback.Error.copy(alpha = 0.1f))
                        .bounceClick { uri.openUri("tel:" + user.emergencyPhone.filter { it.isDigit() || it == '+' }) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("🆘", fontSize = 18.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.emergencyContact, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                        Text("${user.emergencyName} · ${user.emergencyPhone}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Text("📞", fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun InfoTile(emoji: String, label: String, value: String, modifier: Modifier) {
    val colors = LocalColors.current
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(colors.surfaceHigh).padding(12.dp)) {
        Text(emoji, fontSize = 16.sp)
        Spacer(Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textMuted, maxLines = 1)
    }
}

@Composable
private fun LabeledLine(emoji: String, label: String, value: String, tint: Color) {
    val colors = LocalColors.current
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) { Text(emoji, fontSize = 14.sp) }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            Text(value, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
        }
    }
}

@Composable
private fun DoctorAvailability(user: UserProfile) {
    val repo = LocalRepo.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val doctor by rememberFlow(user.doctorId) { repo.doctor(user.doctorId) }
    val d = doctor ?: return
    GlassPanel(Modifier.fillMaxWidth().enterUp(1), elevation = 8.dp) {
        Column(Modifier.padding(16.dp)) {
            Text("${d.specialty.emoji} ${s.label(d.specialty)} · ${d.hospitalName}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(d.qualification, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.acceptingBookings, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(if (d.available) s.visibleToPatients else s.hiddenFromPatients, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                }
                ToggleSwitch(d.available) { on -> scope.launch { repo.saveDoctor(d.copy(available = on)) } }
            }
        }
    }
}

@Composable
private fun AdminHospital(user: UserProfile) {
    val repo = LocalRepo.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val hospital by rememberFlow(user.hospitalId) { repo.hospital(user.hospitalId) }
    val h = hospital ?: return
    GlassPanel(Modifier.fillMaxWidth().enterUp(1), elevation = 8.dp) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(h.emoji, fontSize = 30.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(h.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text("${h.area}, ${h.city} · ${h.beds} ${s.beds}", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            }
        }
    }
}

@Composable
private fun MenuRow(icon: @Composable () -> Unit, title: String, value: String? = null, danger: Boolean = false, onClick: () -> Unit) {
    val colors = LocalColors.current
    Row(Modifier.fillMaxWidth().bounceClick(onClick = onClick).padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(if (danger) Feedback.Error.copy(alpha = 0.12f) else colors.accent.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = if (danger) Feedback.Error else colors.textPrimary, modifier = Modifier.weight(1f))
        if (value != null) {
            Text(value, style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
            Spacer(Modifier.width(6.dp))
        }
        if (!danger) ChevronGlyph(colors.textMuted)
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun ProfilePatientPreview() {
    PreviewHost(Role.PATIENT) { ProfileScreen() }
}

@Preview
@Composable
private fun ProfileDoctorPreview() {
    PreviewHost(Role.DOCTOR) { ProfileScreen() }
}

@Preview
@Composable
private fun ProfileAdminPreview() {
    PreviewHost(Role.ADMIN) { ProfileScreen() }
}
