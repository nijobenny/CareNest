package com.nijobenny.carenest.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.data.DataMode
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.components.AuroraBackground
import com.nijobenny.carenest.ui.components.ChevronGlyph
import com.nijobenny.carenest.ui.components.FormField
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.GlobeGlyph
import com.nijobenny.carenest.ui.components.GradientButton
import com.nijobenny.carenest.ui.components.CareNestLogo
import com.nijobenny.carenest.ui.components.SegmentedSelector
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.theme.Feedback
import com.nijobenny.carenest.ui.theme.LocalColors
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.i18n.AppLanguage

@Composable
fun AuthScreen() {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val state by session.state.collectAsStateLifecycle()
    val colors = LocalColors.current
    val s = LocalStrings.current
    var signUp by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    AuroraBackground {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(colors.surfaceHigh).bounceClick { navigator.push(Route.Language) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlobeGlyph(colors.accent, size = 16.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(state.language?.nativeName ?: "English", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                }
            }
            Spacer(Modifier.height(18.dp))
            Hero()
            Spacer(Modifier.height(26.dp))

            GlassPanel(Modifier.fillMaxWidth().enterUp(1), shape = RoundedCornerShape(28.dp)) {
                Column(Modifier.padding(18.dp)) {
                    SegmentedSelector(
                        options = listOf(false, true),
                        selected = signUp,
                        label = { if (it) s.createAccount else s.signIn },
                        onSelect = {
                            signUp = it
                            session.clearError()
                        },
                    )
                    Spacer(Modifier.height(16.dp))
                    AnimatedVisibility(signUp, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                        Column {
                            FormField(s.fullName, name, { name = it }, placeholder = "Priya Nair", capitalization = KeyboardCapitalization.Words)
                            Spacer(Modifier.height(12.dp))
                            FormField(s.mobile, phone, { phone = it }, placeholder = "98950 43210", keyboardType = KeyboardType.Phone, prefix = "+91")
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                    FormField(s.email, email, { email = it }, placeholder = "you@example.com", keyboardType = KeyboardType.Email, capitalization = KeyboardCapitalization.None)
                    Spacer(Modifier.height(12.dp))
                    FormField(s.password, password, { password = it }, placeholder = "••••••", keyboardType = KeyboardType.Password, password = true, capitalization = KeyboardCapitalization.None)
                    AnimatedVisibility(state.error != null) {
                        Text(
                            state.error?.let { s.label(it) }.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Feedback.Error,
                            modifier = Modifier.padding(top = 10.dp, start = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    val canSubmit = email.isNotBlank() && password.isNotBlank() && (!signUp || name.isNotBlank())
                    GradientButton(
                        text = if (state.busy) s.pleaseWait else if (signUp) s.createAccount else s.signIn,
                        enabled = canSubmit && !state.busy,
                        onClick = {
                            if (signUp) session.signUp(name, email, password, if (phone.isBlank()) "" else "+91 $phone")
                            else session.signIn(email, password)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(26.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(1.dp).background(colors.glassBorder))
                Text(s.orTryDemo, style = MaterialTheme.typography.labelMedium, color = colors.textMuted, modifier = Modifier.padding(horizontal = 12.dp))
                Box(Modifier.weight(1f).height(1.dp).background(colors.glassBorder))
            }
            Spacer(Modifier.height(14.dp))
            DemoCard("🧑‍🦱", s.label(Role.PATIENT), s.demoPatientHint, Color(0xFFE11D48), 2) { session.demo(Role.PATIENT) }
            Spacer(Modifier.height(10.dp))
            DemoCard("🩺", s.label(Role.DOCTOR), s.demoDoctorHint, Color(0xFF0EA5E9), 3) { session.demo(Role.DOCTOR) }
            Spacer(Modifier.height(10.dp))
            DemoCard("🏥", s.label(Role.ADMIN), s.demoAdminHint, Color(0xFF8B5CF6), 4) { session.demo(Role.ADMIN) }
            Spacer(Modifier.height(18.dp))
            ModeBadge(repo.mode)
            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun Hero() {
    val colors = LocalColors.current
    val s = LocalStrings.current
    val transition = rememberInfiniteTransition(label = "hero")
    val t by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "beat")
    // Two quick beats then rest, like a real heartbeat.
    val beat = when {
        t < 0.1f -> 1f + t * 1.2f
        t < 0.2f -> 1.12f - (t - 0.1f) * 1.2f
        t < 0.3f -> 1f + (t - 0.2f) * 0.8f
        t < 0.4f -> 1.08f - (t - 0.3f) * 0.8f
        else -> 1f
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        CareNestLogo(Modifier.size(84.dp), beat = beat)
        Spacer(Modifier.height(14.dp))
        Text("CareNest", maxLines = 1, softWrap = false, textAlign = TextAlign.Center, style = MaterialTheme.typography.displaySmall, color = colors.textPrimary)
        Text(s.tagline, style = MaterialTheme.typography.bodyLarge, color = colors.textMuted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("🩺" to s.featureDoctors, "💊" to s.featureReminders, "📈" to s.featureVitals).forEachIndexed { i, (e, text) ->
                Row(
                    Modifier.enterUp(i).clip(RoundedCornerShape(50)).background(colors.surfaceHigh).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(e, fontSize = 12.sp)
                    Spacer(Modifier.width(4.dp))
                    Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DemoCard(emoji: String, title: String, subtitle: String, tint: Color, index: Int, onClick: () -> Unit) {
    val colors = LocalColors.current
    GlassPanel(Modifier.fillMaxWidth().enterUp(index).bounceClick(onClick = onClick), shape = RoundedCornerShape(22.dp), elevation = 8.dp) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Text(emoji, fontSize = 24.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted, maxLines = 2)
            }
            ChevronGlyph(colors.textMuted)
        }
    }
}

@Composable
private fun ModeBadge(mode: DataMode) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    val tint = if (mode == DataMode.FIREBASE) Color(0xFFF59E0B) else Feedback.Success
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(tint))
        Spacer(Modifier.width(8.dp))
        Text(
            if (mode == DataMode.FIREBASE) s.modeFirebase else s.modeOffline,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
        )
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun AuthPreview() {
    PreviewHost(role = null) { AuthScreen() }
}

@Preview
@Composable
private fun AuthHindiPreview() {
    PreviewHost(role = null, language = AppLanguage.HINDI) { AuthScreen() }
}
