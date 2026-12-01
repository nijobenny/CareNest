package com.nijobenny.carenest.ui.profile

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.data.DataMode
import com.nijobenny.carenest.domain.Ids
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.LocalToast
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.components.AutoThemeGlyph
import com.nijobenny.carenest.ui.components.ChevronGlyph
import com.nijobenny.carenest.ui.components.Chip
import com.nijobenny.carenest.ui.components.FormField
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.GradientButton
import com.nijobenny.carenest.ui.components.MoonGlyph
import com.nijobenny.carenest.ui.components.ScreenHeader
import com.nijobenny.carenest.ui.components.SectionTitle
import com.nijobenny.carenest.ui.components.SegmentedSelector
import com.nijobenny.carenest.ui.components.SirenGlyph
import com.nijobenny.carenest.ui.components.SunGlyph
import com.nijobenny.carenest.ui.components.ToggleSwitch
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.components.pulse
import com.nijobenny.carenest.ui.theme.AccentTheme
import com.nijobenny.carenest.ui.theme.Feedback
import com.nijobenny.carenest.ui.theme.LocalColors
import com.nijobenny.carenest.ui.theme.ThemeMode
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost

private val bloodGroups = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

@Composable
fun EditProfileScreen() {
    val session = LocalSession.current
    val navigator = LocalNavigator.current
    val toast = LocalToast.current
    val s = LocalStrings.current
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    var name by remember { mutableStateOf(user.name) }
    var phone by remember { mutableStateOf(user.phone) }
    var city by remember { mutableStateOf(user.city) }
    var gender by remember { mutableStateOf(user.gender) }
    var birthYear by remember { mutableStateOf(if (user.birthYear > 0) user.birthYear.toString() else "") }
    var blood by remember { mutableStateOf(user.bloodGroup) }
    var height by remember { mutableStateOf(if (user.heightCm > 0) user.heightCm.toString() else "") }
    var allergies by remember { mutableStateOf(user.allergies) }
    var conditions by remember { mutableStateOf(user.conditions) }
    var emergencyName by remember { mutableStateOf(user.emergencyName) }
    var emergencyPhone by remember { mutableStateOf(user.emergencyPhone) }
    var abha by remember { mutableStateOf(user.abhaId) }
    val phoneError = phone.isNotBlank() && !Ids.validIndianMobile(phone)
    val abhaError = abha.isNotBlank() && abha.filter { it.isDigit() }.length != 14

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp)) {
        ScreenHeader(s.editProfile, null, onBack = { navigator.pop() })
        Spacer(Modifier.height(12.dp))
        FormField(s.fullName, name, { name = it }, capitalization = KeyboardCapitalization.Words)
        Spacer(Modifier.height(12.dp))
        FormField(s.mobile, phone, { phone = it }, placeholder = "+91 98950 43210", keyboardType = KeyboardType.Phone, error = if (phoneError) s.invalidMobile else null)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormField(s.city, city, { city = it }, Modifier.weight(1f), placeholder = "Kochi", capitalization = KeyboardCapitalization.Words)
            FormField(s.birthYear, birthYear, { birthYear = it.filter { c -> c.isDigit() }.take(4) }, Modifier.weight(1f), placeholder = "1990", keyboardType = KeyboardType.Number)
        }
        Spacer(Modifier.height(14.dp))
        SegmentedSelector(listOf("F", "M", "O"), gender.ifBlank { "O" }, { when (it) { "F" -> s.female; "M" -> s.male; else -> s.other } }, { gender = it })
        if (user.role == Role.PATIENT) {
            Spacer(Modifier.height(18.dp))
            SectionTitle(s.bloodGroup)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(bloodGroups) { g -> Chip(g, g == blood, { blood = g }) }
            }
            Spacer(Modifier.height(12.dp))
            FormField(s.heightCm, height, { height = it.filter { c -> c.isDigit() }.take(3) }, placeholder = "165", keyboardType = KeyboardType.Number)
            Spacer(Modifier.height(12.dp))
            FormField(s.allergies, allergies, { allergies = it }, placeholder = s.allergiesPlaceholder)
            Spacer(Modifier.height(12.dp))
            FormField(s.conditions, conditions, { conditions = it }, placeholder = s.conditionsPlaceholder)
            Spacer(Modifier.height(12.dp))
            FormField(s.healthId, abha, { abha = it.filter { c -> c.isDigit() }.take(14) }, placeholder = "14-digit ABHA number", keyboardType = KeyboardType.Number, error = if (abhaError) s.invalidAbha else null)
            Spacer(Modifier.height(18.dp))
            SectionTitle(s.emergencyContact)
            Spacer(Modifier.height(8.dp))
            FormField(s.contactName, emergencyName, { emergencyName = it }, capitalization = KeyboardCapitalization.Words)
            Spacer(Modifier.height(12.dp))
            FormField(s.contactPhone, emergencyPhone, { emergencyPhone = it }, keyboardType = KeyboardType.Phone)
        }
        Spacer(Modifier.height(22.dp))
        GradientButton(s.save, enabled = name.isNotBlank() && !phoneError && !abhaError, onClick = {
            session.updateProfile(
                user.copy(
                    name = name.trim(), phone = phone.trim(), city = city.trim(), gender = gender,
                    birthYear = birthYear.toIntOrNull() ?: 0, bloodGroup = blood, heightCm = height.toIntOrNull() ?: 0,
                    allergies = allergies.trim(), conditions = conditions.trim(), emergencyName = emergencyName.trim(),
                    emergencyPhone = emergencyPhone.trim(), abhaId = abha,
                ),
            )
            toast.success(s.profileSaved)
            navigator.pop()
        }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(30.dp))
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
fun SettingsScreen() {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val state by session.state.collectAsStateLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        ScreenHeader(s.settings, null, onBack = { navigator.pop() })
        Spacer(Modifier.height(12.dp))
        SectionTitle(s.appearance)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ThemeMode.entries.forEach { mode ->
                val selected = state.themeMode == mode
                GlassPanel(
                    Modifier.weight(1f).border(2.dp, if (selected) colors.accent else Color.Transparent, RoundedCornerShape(22.dp)).bounceClick { session.setTheme(mode) },
                    shape = RoundedCornerShape(22.dp),
                    elevation = if (selected) 12.dp else 4.dp,
                ) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        when (mode) {
                            ThemeMode.System -> AutoThemeGlyph(if (selected) colors.accent else colors.textMuted)
                            ThemeMode.Light -> SunGlyph(if (selected) colors.accent else colors.textMuted)
                            ThemeMode.Dark -> MoonGlyph(if (selected) colors.accent else colors.textMuted)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(s.label(mode), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        SectionTitle(s.accentColour)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            AccentTheme.entries.forEach { accent ->
                val selected = state.accent == accent
                Box(
                    Modifier.size(46.dp).shadow(if (selected) 10.dp else 0.dp, CircleShape).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(accent.secondary), Color(accent.primary), Color(accent.tertiary))))
                        .border(3.dp, if (selected) colors.textPrimary else Color.Transparent, CircleShape)
                        .bounceClick { session.setAccent(accent) },
                    contentAlignment = Alignment.Center,
                ) { if (selected) Text("✓", color = Color.White, style = MaterialTheme.typography.titleMedium) }
            }
        }
        Spacer(Modifier.height(22.dp))
        GlassPanel(Modifier.fillMaxWidth(), elevation = 8.dp) {
            Column {
                Row(Modifier.fillMaxWidth().bounceClick { navigator.push(Route.Language) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🌐", fontSize = 20.sp)
                    Spacer(Modifier.width(12.dp))
                    Text(s.language, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                    Text(state.language?.nativeName ?: "English", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                    Spacer(Modifier.width(6.dp))
                    ChevronGlyph(colors.textMuted)
                }
                if (state.user?.role == Role.PATIENT) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("⏰", fontSize = 20.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.medicineReminders, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(s.medicineRemindersHint, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                        }
                        ToggleSwitch(state.remindersOn) { session.setReminders(it) }
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        GlassPanel(Modifier.fillMaxWidth(), elevation = 6.dp) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                Text(if (repo.mode == DataMode.FIREBASE) "☁️" else "📱", fontSize = 22.sp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(if (repo.mode == DataMode.FIREBASE) s.modeFirebase else s.modeOffline, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(if (repo.mode == DataMode.FIREBASE) s.modeFirebaseHint else s.modeOfflineHint, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(s.medicalDisclaimer, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
        Spacer(Modifier.height(40.dp))
    }
}

private data class Helpline(val number: String, val emoji: String, val title: String, val subtitle: String, val tint: Color)

/** One-tap emergency calling with India's national helplines. */
@Composable
fun EmergencyScreen() {
    val session = LocalSession.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val uri = LocalUriHandler.current
    val state by session.state.collectAsStateLifecycle()
    val user = state.user
    val transition = rememberInfiniteTransition(label = "sos")
    val ripple by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "sosRipple")
    val lines = listOf(
        Helpline("112", "🚨", s.helpline112, s.helpline112Hint, Color(0xFFEF4444)),
        Helpline("102", "🚑", s.helpline102, s.helpline102Hint, Color(0xFFF97316)),
        Helpline("14416", "🧠", s.helplineMental, s.helplineMentalHint, Color(0xFF8B5CF6)),
        Helpline("1098", "🧒", s.helplineChild, s.helplineChildHint, Color(0xFF0EA5E9)),
        Helpline("181", "👩", s.helplineWomen, s.helplineWomenHint, Color(0xFFEC4899)),
        Helpline("14567", "👴", s.helplineElder, s.helplineElderHint, Color(0xFF10B981)),
    )
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        ScreenHeader(s.emergency, s.emergencyHint, onBack = { navigator.pop() })
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(250.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                repeat(3) { i ->
                    val t = (ripple + i / 3f) % 1f
                    drawCircle(Color(0xFFEF4444).copy(alpha = (1f - t) * 0.4f), radius = 80.dp.toPx() + t * 50.dp.toPx(), center = Offset(size.width / 2, size.height / 2), style = Stroke(3.dp.toPx()))
                }
            }
            Column(
                Modifier.size(170.dp).pulse(amount = 0.04f).shadow(30.dp, CircleShape, ambientColor = Color(0xFFEF4444), spotColor = Color(0xFFEF4444))
                    .clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFFF87171), Color(0xFFDC2626))))
                    .bounceClick { uri.openUri("tel:108") },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                SirenGlyph(Color.White, size = 38.dp)
                Spacer(Modifier.height(6.dp))
                Text("108", style = MaterialTheme.typography.displaySmall, color = Color.White)
                Text(s.callAmbulance, style = MaterialTheme.typography.labelLarge, color = Color.White, textAlign = TextAlign.Center)
            }
        }
        if (user != null && user.emergencyPhone.isNotBlank()) {
            GradientButton(
                "📞 " + s.callContact.replace("{0}", user.emergencyName.ifBlank { user.emergencyPhone }),
                onClick = { uri.openUri("tel:" + user.emergencyPhone.filter { it.isDigit() || it == '+' }) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
        }
        SectionTitle(s.nationalHelplines)
        Spacer(Modifier.height(10.dp))
        lines.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                pair.forEachIndexed { col, h ->
                    GlassPanel(Modifier.weight(1f).enterUp(row * 2 + col).bounceClick { uri.openUri("tel:${h.number}") }, elevation = 8.dp, shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(h.tint.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) { Text(h.emoji, fontSize = 17.sp) }
                                Spacer(Modifier.weight(1f))
                                Text(h.number, style = MaterialTheme.typography.titleLarge, color = h.tint)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(h.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1)
                            Text(h.subtitle, style = MaterialTheme.typography.labelMedium, color = colors.textMuted, maxLines = 2)
                        }
                    }
                }
            }
        }
        if (user != null && (user.bloodGroup.isNotBlank() || user.allergies.isNotBlank())) {
            Spacer(Modifier.height(6.dp))
            GlassPanel(Modifier.fillMaxWidth(), elevation = 6.dp) {
                Column(Modifier.padding(16.dp)) {
                    Text(s.forResponders.uppercase(), style = MaterialTheme.typography.labelSmall, color = Feedback.Error)
                    Spacer(Modifier.height(6.dp))
                    Text("${user.name} · ${s.bloodGroup}: ${user.bloodGroup.ifBlank { "—" }}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    if (user.allergies.isNotBlank()) Text("${s.allergies}: ${user.allergies}", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    if (user.conditions.isNotBlank()) Text("${s.conditions}: ${user.conditions}", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                }
            }
        }
        Spacer(Modifier.height(40.dp))
        Spacer(Modifier.navigationBarsPadding())
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun EditProfilePreview() {
    PreviewHost(Role.PATIENT) { EditProfileScreen() }
}

@Preview
@Composable
private fun SettingsPreview() {
    PreviewHost(Role.PATIENT) { SettingsScreen() }
}

@Preview
@Composable
private fun EmergencyPreview() {
    PreviewHost(Role.PATIENT) { EmergencyScreen() }
}
