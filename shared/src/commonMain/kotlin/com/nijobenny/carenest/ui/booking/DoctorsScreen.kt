package com.nijobenny.carenest.ui.booking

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.Specialty
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.common.DoctorCard
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.Chip
import com.nijobenny.carenest.ui.components.EmptyView
import com.nijobenny.carenest.ui.components.ScreenHeader
import com.nijobenny.carenest.ui.components.SearchField
import com.nijobenny.carenest.ui.components.SegmentedSelector
import com.nijobenny.carenest.ui.components.Shimmer
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.main.BottomBarSpace
import com.nijobenny.carenest.ui.theme.LocalColors
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.model.Role

private enum class SortBy { Rating, Fee, Experience }

/** Doctor search: text, specialty, city, "speaks my language" and sorting. */
@Composable
fun DoctorsScreen(initialSpecialty: String?, pushed: Boolean) {
    val repo = LocalRepo.current
    val session = LocalSession.current
    val navigator = LocalNavigator.current
    val s = LocalStrings.current
    val colors = LocalColors.current
    val state by session.state.collectAsStateLifecycle()
    val doctors by rememberFlow { repo.doctors() }
    var query by rememberSaveable { mutableStateOf("") }
    var specialty by rememberSaveable { mutableStateOf(initialSpecialty) }
    var city by rememberSaveable { mutableStateOf<String?>(null) }
    var myLanguage by rememberSaveable { mutableStateOf(false) }
    var sort by rememberSaveable { mutableStateOf(SortBy.Rating) }
    val languageName = state.language?.englishName ?: "English"

    val all = doctors
    val filtered = all.orEmpty()
        .filter { specialty == null || it.specialty.name == specialty }
        .filter { city == null || it.city == city }
        .filter { !myLanguage || languageName in it.languages }
        .filter { d ->
            val q = query.trim().lowercase()
            q.isEmpty() || listOf(d.name, s.label(d.specialty), d.specialty.name, d.hospitalName, d.city, d.languages.joinToString(" "))
                .any { it.lowercase().contains(q) }
        }
        .let { list ->
            when (sort) {
                SortBy.Rating -> list.sortedByDescending { it.rating * 1000 + it.reviews / 100.0 }
                SortBy.Fee -> list.sortedBy { it.videoFee }
                SortBy.Experience -> list.sortedByDescending { it.experienceYears }
            }
        }
    val cities = all.orEmpty().map { it.city }.distinct().sorted()

    LazyColumn(
        Modifier.fillMaxSize().then(if (pushed) Modifier else Modifier.statusBarsPadding()),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = if (pushed) 30.dp else BottomBarSpace),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                s.findDoctor,
                if (all != null) s.doctorsCount.fmt(filtered.size) else null,
                onBack = if (pushed) ({ navigator.pop() }) else null,
            )
        }
        item(key = "search") { SearchField(query, { query = it }, s.searchDoctors) }
        item(key = "specialties") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Chip(s.all, specialty == null, { specialty = null }) }
                items(Specialty.entries) { sp ->
                    Chip("${sp.emoji} ${s.label(sp)}", specialty == sp.name, { specialty = if (specialty == sp.name) null else sp.name })
                }
            }
        }
        item(key = "filters") {
            Column {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Chip("🗣️ ${s.speaksLanguage.fmt(state.language?.nativeName ?: "English")}", myLanguage, { myLanguage = !myLanguage }) }
                    item { Chip("📍 ${s.allCities}", city == null, { city = null }) }
                    items(cities) { c -> Chip(c, city == c, { city = if (city == c) null else c }) }
                }
                Spacer(Modifier.height(10.dp))
                SegmentedSelector(
                    options = SortBy.entries,
                    selected = sort,
                    label = {
                        when (it) {
                            SortBy.Rating -> s.sortRating
                            SortBy.Fee -> s.sortFee
                            SortBy.Experience -> s.sortExperience
                        }
                    },
                    onSelect = { sort = it },
                )
            }
        }
        when {
            all == null -> items(4) { Shimmer(Modifier.fillMaxWidth().height(150.dp), RoundedCornerShape(24.dp)) }
            filtered.isEmpty() -> item(key = "empty") { EmptyView("🔍", s.noDoctors, s.noDoctorsHint) }
            else -> items(filtered.size, key = { filtered[it].id }) { i ->
                DoctorCard(filtered[i], onClick = { navigator.push(Route.DoctorDetail(filtered[i].id)) }, index = i)
            }
        }
        item(key = "end") { Box(Modifier.padding(4.dp)) }
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun DoctorsPreview() {
    PreviewHost(Role.PATIENT) { DoctorsScreen(null, pushed = false) }
}

@Preview
@Composable
private fun DoctorsCardiologyPreview() {
    PreviewHost(Role.PATIENT, dark = true) { DoctorsScreen("CARDIOLOGY", pushed = true) }
}
