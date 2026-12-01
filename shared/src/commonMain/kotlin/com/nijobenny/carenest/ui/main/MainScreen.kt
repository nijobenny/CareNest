package com.nijobenny.carenest.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.admin.AdminAppointmentsScreen
import com.nijobenny.carenest.ui.admin.AdminDashboardScreen
import com.nijobenny.carenest.ui.admin.AdminDoctorsScreen
import com.nijobenny.carenest.ui.admin.WardsScreen
import com.nijobenny.carenest.ui.appointments.AppointmentsScreen
import com.nijobenny.carenest.ui.booking.DoctorsScreen
import com.nijobenny.carenest.ui.components.AuroraBackground
import com.nijobenny.carenest.ui.components.BedGlyph
import com.nijobenny.carenest.ui.components.CalendarGlyph
import com.nijobenny.carenest.ui.components.ChartGlyph
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.HeartPulseGlyph
import com.nijobenny.carenest.ui.components.HomeGlyph
import com.nijobenny.carenest.ui.components.StethoscopeGlyph
import com.nijobenny.carenest.ui.components.UserGlyph
import com.nijobenny.carenest.ui.components.UsersGlyph
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.doctor.DoctorPatientsScreen
import com.nijobenny.carenest.ui.doctor.DoctorScheduleScreen
import com.nijobenny.carenest.ui.doctor.DoctorTodayScreen
import com.nijobenny.carenest.ui.health.HealthScreen
import com.nijobenny.carenest.ui.patient.HomeScreen
import com.nijobenny.carenest.ui.profile.ProfileScreen
import com.nijobenny.carenest.ui.theme.LocalColors
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost

/** Space each tab leaves at the bottom so content can scroll above the floating bar. */
val BottomBarSpace = 112.dp

enum class TabIcon { Home, Doctors, Calendar, Health, Profile, Chart, Users, Beds }

data class TabSpec(val label: String, val icon: TabIcon, val content: @Composable (openTab: (Int) -> Unit) -> Unit)

@Composable
fun MainScreen() {
    val session = LocalSession.current
    val state by session.state.collectAsStateLifecycle()
    val s = LocalStrings.current
    val role = state.user?.role ?: Role.PATIENT
    var tab by rememberSaveable(role) { mutableIntStateOf(0) }

    val tabs: List<TabSpec> = when (role) {
        Role.PATIENT -> listOf(
            TabSpec(s.tabHome, TabIcon.Home) { open -> HomeScreen(onOpenTab = open) },
            TabSpec(s.tabDoctors, TabIcon.Doctors) { DoctorsScreen(null, pushed = false) },
            TabSpec(s.tabVisits, TabIcon.Calendar) { AppointmentsScreen() },
            TabSpec(s.tabHealth, TabIcon.Health) { HealthScreen() },
            TabSpec(s.tabProfile, TabIcon.Profile) { ProfileScreen() },
        )
        Role.DOCTOR -> listOf(
            TabSpec(s.tabToday, TabIcon.Home) { open -> DoctorTodayScreen(onOpenTab = open) },
            TabSpec(s.tabSchedule, TabIcon.Calendar) { DoctorScheduleScreen() },
            TabSpec(s.tabPatients, TabIcon.Users) { DoctorPatientsScreen() },
            TabSpec(s.tabProfile, TabIcon.Profile) { ProfileScreen() },
        )
        Role.ADMIN -> listOf(
            TabSpec(s.tabOverview, TabIcon.Chart) { open -> AdminDashboardScreen(onOpenTab = open) },
            TabSpec(s.tabDoctors, TabIcon.Doctors) { AdminDoctorsScreen() },
            TabSpec(s.tabVisits, TabIcon.Calendar) { AdminAppointmentsScreen() },
            TabSpec(s.tabWards, TabIcon.Beds) { WardsScreen() },
            TabSpec(s.tabProfile, TabIcon.Profile) { ProfileScreen() },
        )
    }
    val current = tab.coerceIn(0, tabs.lastIndex)

    AuroraBackground {
        AnimatedContent(
            targetState = current,
            transitionSpec = {
                (fadeIn(tween(320)) + scaleIn(tween(380, easing = FastOutSlowInEasing), initialScale = 0.97f)) togetherWith fadeOut(tween(160))
            },
            label = "tabs",
        ) { index ->
            tabs[index].content { tab = it }
        }
        BottomBar(tabs, selected = current, onSelect = { tab = it }, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun BottomBar(tabs: List<TabSpec>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalColors.current
    GlassPanel(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .fillMaxWidth()
            .height(70.dp),
        shape = RoundedCornerShape(26.dp),
        elevation = 24.dp,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(6.dp)) {
            val itemWidth = maxWidth / tabs.size
            val offset by animateDpAsState(itemWidth * selected, spring(dampingRatio = 0.7f, stiffness = 380f), label = "tabPill")
            Box(
                Modifier
                    // offset() and Row both follow the layout direction, so this also works right-to-left.
                    .offset(x = offset)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 3.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.13f)),
            )
            Row(Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = index == selected
                    val tint by animateColorAsState(if (isSelected) colors.accent else colors.textMuted, tween(220), label = "tabTint")
                    val scale by animateFloatAsState(if (isSelected) 1.12f else 1f, spring(dampingRatio = 0.45f, stiffness = 500f), label = "tabScale")
                    Column(
                        Modifier.weight(1f).fillMaxHeight().bounceClick { onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) { TabIconView(tab.icon, tint, isSelected) }
                        Spacer(Modifier.height(3.dp))
                        Text(tab.label, style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconView(icon: TabIcon, tint: Color, selected: Boolean) {
    when (icon) {
        TabIcon.Home -> HomeGlyph(tint, selected)
        TabIcon.Doctors -> StethoscopeGlyph(tint, selected)
        TabIcon.Calendar -> CalendarGlyph(tint, selected)
        TabIcon.Health -> HeartPulseGlyph(tint, selected)
        TabIcon.Profile -> UserGlyph(tint, selected)
        TabIcon.Chart -> ChartGlyph(tint, selected)
        TabIcon.Users -> UsersGlyph(tint, selected)
        TabIcon.Beds -> BedGlyph(tint, selected)
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun MainPatientPreview() {
    PreviewHost(Role.PATIENT) { MainScreen() }
}

@Preview
@Composable
private fun MainDoctorPreview() {
    PreviewHost(Role.DOCTOR) { MainScreen() }
}

@Preview
@Composable
private fun MainAdminPreview() {
    PreviewHost(Role.ADMIN, dark = true) { MainScreen() }
}
