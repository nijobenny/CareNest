package com.nijobenny.carenest.ui.booking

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.model.Hospital
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.Route
import com.nijobenny.carenest.ui.avatarColors
import com.nijobenny.carenest.ui.common.DoctorCard
import com.nijobenny.carenest.ui.common.RatingBadge
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.Chip
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.GradientButton
import com.nijobenny.carenest.ui.components.Pill
import com.nijobenny.carenest.ui.components.PinGlyph
import com.nijobenny.carenest.ui.components.ScreenHeader
import com.nijobenny.carenest.ui.components.SectionTitle
import com.nijobenny.carenest.ui.components.Shimmer
import com.nijobenny.carenest.ui.components.SkeletonList
import com.nijobenny.carenest.ui.components.StatTile
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.components.floating
import com.nijobenny.carenest.ui.theme.LocalColors
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.ui.preview.PreviewIds

@Composable
fun HospitalsScreen() {
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val s = LocalStrings.current
    val hospitals by rememberFlow { repo.hospitals() }
    var city by rememberSaveable { mutableStateOf<String?>(null) }
    val list = hospitals.orEmpty().filter { city == null || it.city == city }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader(s.hospitals, s.hospitalsHint, onBack = { navigator.pop() }) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Chip("📍 ${s.allCities}", city == null, { city = null }) }
                items(hospitals.orEmpty().map { it.city }.distinct()) { c -> Chip(c, city == c, { city = if (city == c) null else c }) }
            }
        }
        if (hospitals == null) items(4) { Shimmer(Modifier.fillMaxWidth().height(110.dp), RoundedCornerShape(24.dp)) }
        items(list.size, key = { list[it].id }) { i -> HospitalCard(list[i], i) { navigator.push(Route.HospitalDetail(list[i].id)) } }
    }
}

@Composable
private fun HospitalCard(h: Hospital, index: Int, onClick: () -> Unit) {
    val colors = LocalColors.current
    val s = LocalStrings.current
    GlassPanel(Modifier.fillMaxWidth().enterUp(index).bounceClick(onClick = onClick), elevation = 10.dp) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(58.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(avatarColors(h.name))), contentAlignment = Alignment.Center) {
                Text(h.emoji, fontSize = 28.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(h.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 2)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PinGlyph(colors.textMuted, size = 12.dp)
                    Spacer(Modifier.width(4.dp))
                    Text("${h.area}, ${h.city}", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    RatingBadge(h.rating)
                    if (h.nabh) Pill("NABH", Color(0xFF10B981))
                    if (h.emergency) Pill("24×7", Color(0xFFEF4444))
                }
            }
        }
    }
}

@Composable
fun HospitalDetailScreen(id: String) {
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val uri = LocalUriHandler.current
    val hospital by rememberFlow(id) { repo.hospital(id) }
    val doctors by rememberFlow(id) { repo.hospitalDoctors(id) }
    val h = hospital
    if (h == null) {
        Column { ScreenHeader("", onBack = { navigator.pop() }, modifier = Modifier.padding(horizontal = 20.dp)); SkeletonList() }
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader(h.name, "${h.area}, ${h.city}", onBack = { navigator.pop() }) }
        item {
            GlassPanel(Modifier.fillMaxWidth().enterUp(0), shape = RoundedCornerShape(28.dp)) {
                Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(84.dp).clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(avatarColors(h.name))), contentAlignment = Alignment.Center) {
                        Text(h.emoji, fontSize = 40.sp, modifier = Modifier.floating())
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RatingBadge(h.rating)
                        if (h.nabh) Pill(s.nabhAccredited, Color(0xFF10B981))
                        if (h.emergency) Pill(s.emergency247, Color(0xFFEF4444))
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("${h.beds}", s.beds)
                        StatTile("${doctors?.size ?: 0}", s.tabDoctors)
                        StatTile("${h.since}", s.since)
                    }
                    Spacer(Modifier.height(14.dp))
                    GradientButton("📞 " + s.callHospital, onClick = { uri.openUri("tel:" + h.phone.filter { it.isDigit() || it == '+' }) }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item { SectionTitle(s.doctorsHere.fmt(doctors?.size ?: 0), Modifier.padding(top = 6.dp)) }
        val list = doctors.orEmpty()
        items(list.size, key = { list[it].id }) { i -> DoctorCard(list[i], onClick = { navigator.push(Route.DoctorDetail(list[i].id)) }, index = i + 1) }
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun HospitalsPreview() {
    PreviewHost(Role.PATIENT) { HospitalsScreen() }
}

@Preview
@Composable
private fun HospitalDetailPreview() {
    PreviewHost(Role.PATIENT) { HospitalDetailScreen(PreviewIds.HOSPITAL) }
}
