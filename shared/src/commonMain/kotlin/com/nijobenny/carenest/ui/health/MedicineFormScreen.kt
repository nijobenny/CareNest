package com.nijobenny.carenest.ui.health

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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nijobenny.carenest.domain.Dates
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.i18n.fmt
import com.nijobenny.carenest.i18n.label
import com.nijobenny.carenest.model.MedForm
import com.nijobenny.carenest.model.Medicine
import com.nijobenny.carenest.platform.nowLocal
import com.nijobenny.carenest.platform.rememberNotificationPermission
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.LocalToast
import com.nijobenny.carenest.ui.components.Chip
import com.nijobenny.carenest.ui.components.ConfirmDialog
import com.nijobenny.carenest.ui.components.FormField
import com.nijobenny.carenest.ui.components.GradientButton
import com.nijobenny.carenest.ui.components.IconBubble
import com.nijobenny.carenest.ui.components.MinusGlyph
import com.nijobenny.carenest.ui.components.PlusGlyph
import com.nijobenny.carenest.ui.components.ScreenHeader
import com.nijobenny.carenest.ui.components.SectionTitle
import com.nijobenny.carenest.ui.components.SegmentedSelector
import com.nijobenny.carenest.ui.components.SoftButton
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.medicineColor
import com.nijobenny.carenest.ui.theme.LocalColors
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.model.Role

/** Add or edit a medicine with its reminder times, food timing, course length and stock. */
@Composable
fun MedicineFormScreen(existing: Medicine?) {
    val session = LocalSession.current
    val repo = LocalRepo.current
    val navigator = LocalNavigator.current
    val toast = LocalToast.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val state by session.state.collectAsStateLifecycle()
    val user = state.user ?: return

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var dose by remember { mutableStateOf(existing?.dose ?: "") }
    var form by remember { mutableStateOf(existing?.form ?: MedForm.TABLET) }
    val times = remember { mutableStateListOf<Int>().apply { addAll(existing?.times ?: listOf(8 * 60, 21 * 60)) } }
    var beforeFood by remember { mutableStateOf(existing?.beforeFood ?: false) }
    var days by remember { mutableIntStateOf(existing?.days ?: 0) }
    var stock by remember { mutableStateOf(existing?.stock?.takeIf { it > 0 }?.toString() ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var color by remember { mutableIntStateOf(existing?.color ?: (0..5).random()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showErrors by remember { mutableStateOf(false) }
    val askPermission = rememberNotificationPermission { }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp)) {
            ScreenHeader(if (existing == null) s.addMedicine else s.editMedicine, s.medicineFormHint, onBack = { navigator.pop() })
            Spacer(Modifier.height(12.dp))
            FormField(s.medicineName, name, { name = it }, placeholder = "Paracetamol", capitalization = KeyboardCapitalization.Words, error = if (showErrors && name.isBlank()) s.required else null)
            Spacer(Modifier.height(12.dp))
            FormField(s.strength, dose, { dose = it }, placeholder = "500 mg")
            Spacer(Modifier.height(16.dp))
            SectionTitle(s.form)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MedForm.entries) { f -> Chip("${f.emoji} ${s.label(f)}", f == form, { form = f }) }
            }

            Spacer(Modifier.height(18.dp))
            SectionTitle(s.reminderTimes)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("🌅 " + s.morning to 8 * 60, "☀️ " + s.afternoon to 14 * 60, "🌙 " + s.night to 21 * 60).forEach { (label, minute) ->
                    Chip(label, minute in times, {
                        if (minute in times) times.remove(minute) else times.add(minute)
                        times.sort()
                    })
                }
            }
            Spacer(Modifier.height(10.dp))
            times.toList().forEachIndexed { index, minute ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(colors.surfaceHigh).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("⏰", modifier = Modifier.padding(horizontal = 8.dp))
                    Text(Dates.time12(minute), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                    IconBubble(onClick = { times[index] = (minute - 15 + 1440) % 1440; times.sort() }, size = 34.dp) { MinusGlyph(colors.textPrimary, size = 12.dp) }
                    Spacer(Modifier.width(8.dp))
                    IconBubble(onClick = { times[index] = (minute + 15) % 1440; times.sort() }, size = 34.dp) { PlusGlyph(colors.textPrimary, size = 12.dp) }
                    Spacer(Modifier.width(8.dp))
                    IconBubble(onClick = { times.removeAt(index) }, size = 34.dp) { Text("✕", color = colors.textMuted) }
                }
            }
            Text(
                "＋ " + s.addTime,
                style = MaterialTheme.typography.labelLarge,
                color = colors.accent,
                modifier = Modifier.padding(vertical = 8.dp).bounceClick { times.add(((times.maxOrNull() ?: (7 * 60)) + 60) % 1440); times.sort() },
            )
            if (showErrors && times.isEmpty()) Text(s.addAtLeastOneTime, style = MaterialTheme.typography.labelMedium, color = Color(0xFFEF4444))

            Spacer(Modifier.height(12.dp))
            SegmentedSelector(listOf(true, false), beforeFood, { if (it) s.beforeFood else s.afterFood }, { beforeFood = it })

            Spacer(Modifier.height(18.dp))
            SectionTitle(s.duration)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(0, 3, 5, 7, 10, 14, 30, 90)) { d ->
                    Chip(if (d == 0) s.ongoing else s.daysCourse.fmt(d), d == days, { days = d })
                }
            }
            Spacer(Modifier.height(14.dp))
            FormField(s.tabletsInStock, stock, { stock = it.filter { c -> c.isDigit() }.take(4) }, placeholder = "30", keyboardType = KeyboardType.Number)
            Spacer(Modifier.height(12.dp))
            FormField(s.noteOptional, note, { note = it }, placeholder = s.medicineNotePlaceholder)

            Spacer(Modifier.height(18.dp))
            SectionTitle(s.colour)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                (0..5).forEach { i ->
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(medicineColor(i))
                            .border(3.dp, if (i == color) colors.textPrimary else Color.Transparent, CircleShape)
                            .bounceClick { color = i },
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            GradientButton(s.save, onClick = {
                if (name.isBlank() || times.isEmpty()) {
                    showErrors = true
                    return@GradientButton
                }
                scope.launch {
                    repo.saveMedicine(
                        user.uid,
                        (existing ?: Medicine(startDay = nowLocal().day)).copy(
                            name = name.trim(),
                            dose = dose.trim(),
                            form = form,
                            times = times.toList().distinct().sorted(),
                            beforeFood = beforeFood,
                            days = days,
                            stock = stock.toIntOrNull() ?: 0,
                            note = note.trim(),
                            color = color,
                            active = true,
                        ),
                    )
                    askPermission()
                    toast.success(s.medicineSaved)
                    navigator.pop()
                }
            }, modifier = Modifier.fillMaxWidth())
            if (existing != null) {
                Spacer(Modifier.height(10.dp))
                SoftButton(s.delete, onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(30.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
        ConfirmDialog(
            visible = confirmDelete,
            emoji = "🗑️",
            title = s.deleteMedicineTitle.fmt(name),
            message = s.deleteMedicineMessage,
            confirmText = s.delete,
            destructive = true,
            onConfirm = {
                confirmDelete = false
                scope.launch {
                    existing?.let { repo.deleteMedicine(user.uid, it.id) }
                    navigator.pop()
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun AddMedicinePreview() {
    PreviewHost(Role.PATIENT) { MedicineFormScreen(null) }
}

@Preview
@Composable
private fun EditMedicinePreview() {
    PreviewHost(Role.PATIENT) { MedicineFormScreen(Medicine(id = "m-vitd", name = "Vitamin D3", dose = "1000 IU", times = listOf(810), stock = 20, color = 3)) }
}
