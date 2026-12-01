package com.nijobenny.carenest.ui.appointments

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nijobenny.carenest.domain.Booking
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalNow
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.common.AppointmentCard
import com.nijobenny.carenest.ui.common.TabPage
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.EmptyView
import com.nijobenny.carenest.ui.components.GradientButton
import com.nijobenny.carenest.ui.components.SegmentedSelector
import com.nijobenny.carenest.ui.components.Shimmer
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost

/** Patient's visits: upcoming first, then history. */
@Composable
fun AppointmentsScreen() {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val s = LocalStrings.current
    val now = LocalNow.current
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return
    val all by rememberFlow(user.uid) { repo.patientAppointments(user.uid) }
    var upcomingTab by rememberSaveable { mutableStateOf(true) }
    val upcoming = all.orEmpty().filter { Booking.isUpcoming(it, now) }
    val past = all.orEmpty().filterNot { Booking.isUpcoming(it, now) }.reversed()
    val list = if (upcomingTab) upcoming else past

    TabPage(s.myAppointments, if (all != null) s.upcomingCount.fmt(upcoming.size) else null) {
        item(key = "seg") {
            SegmentedSelector(listOf(true, false), upcomingTab, { if (it) s.upcoming else s.past }, { upcomingTab = it })
        }
        when {
            all == null -> items(3) { Shimmer(Modifier.fillMaxWidth().height(100.dp), RoundedCornerShape(24.dp)) }
            list.isEmpty() -> item(key = "empty") {
                androidx.compose.foundation.layout.Column {
                    EmptyView(if (upcomingTab) "📅" else "🗂️", if (upcomingTab) s.noUpcoming else s.noPast, s.noUpcomingHint)
                    if (upcomingTab) GradientButton(s.findDoctor, onClick = { navigator.push(Route.Doctors()) }, modifier = Modifier.fillMaxWidth())
                }
            }
            else -> items(list.size, key = { list[it].id }) { i ->
                AppointmentCard(list[i], Role.PATIENT, onClick = { navigator.push(Route.AppointmentDetail(list[i].id)) }, index = i)
            }
        }
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun AppointmentsPreview() {
    PreviewHost(Role.PATIENT) { AppointmentsScreen() }
}
