package com.nijobenny.carenest.ui.appointments

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.model.ChatMessage
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalRepo
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.common.rememberFlow
import com.nijobenny.carenest.ui.components.Chip
import com.nijobenny.carenest.ui.components.EmptyView
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.ScreenHeader
import com.nijobenny.carenest.ui.components.SendGlyph
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.theme.LocalColors
import com.nijobenny.carenest.ui.timeOfDay
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost
import com.nijobenny.carenest.ui.preview.PreviewIds

/** Real-time chat between patient and doctor for one appointment (Firestore listener). */
@Composable
fun ChatScreen(appointmentId: String) {
    val repo = LocalRepo.current
    val session = LocalSession.current
    val navigator = LocalNavigator.current
    val colors = LocalColors.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val state by session.state.collectAsStateLifecycle()
    val me = state.user ?: return
    val appointment by rememberFlow(appointmentId) { repo.appointment(appointmentId) }
    val messages by rememberFlow(appointmentId) { repo.messages(appointmentId) }
    val listState = rememberLazyListState()
    var text by remember { mutableStateOf("") }
    val isStaff = me.role != Role.PATIENT
    val list = messages.orEmpty()

    LaunchedEffect(list.size) { if (list.isNotEmpty()) listState.animateScrollToItem(list.lastIndex) }

    fun send(body: String) {
        val t = body.trim()
        if (t.isEmpty()) return
        text = ""
        scope.launch {
            repo.sendMessage(appointmentId, ChatMessage(senderUid = me.uid, senderName = me.name, text = t, fromDoctor = isStaff))
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(
            appointment?.let { if (isStaff) it.patientName else it.doctorName } ?: s.chat,
            s.chatSubtitle,
            onBack = { navigator.pop() },
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (messages != null && list.isEmpty()) item { EmptyView("💬", s.noMessages, s.noMessagesHint) }
            items(list, key = { it.id }) { m -> Bubble(m, mine = m.senderUid == me.uid) }
        }
        val quick = if (isStaff) s.quickRepliesDoctor else s.quickRepliesPatient
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quick) { q -> Chip(q, false, { send(q) }) }
        }
        GlassPanel(Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp), shape = RoundedCornerShape(26.dp), elevation = 16.dp) {
            Row(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    maxLines = 4,
                    modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                    decorationBox = { inner ->
                        if (text.isEmpty()) Text(s.typeMessage, style = MaterialTheme.typography.bodyLarge, color = colors.textMuted)
                        inner()
                    },
                )
                val ready = text.isNotBlank()
                val scale by animateFloatAsState(if (ready) 1f else 0.8f, spring(dampingRatio = 0.5f), label = "send")
                Box(
                    Modifier.size(44.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape)
                        .background(if (ready) colors.horizontalGradient else SolidColor(colors.surfaceHigh))
                        .bounceClick(enabled = ready) { send(text) },
                    contentAlignment = Alignment.Center,
                ) { SendGlyph(if (ready) Color.White else colors.textMuted, size = 18.dp) }
            }
        }
    }
}

@Composable
private fun Bubble(m: ChatMessage, mine: Boolean) {
    val colors = LocalColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier.widthIn(max = 290.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = if (mine) 20.dp else 6.dp, bottomEnd = if (mine) 6.dp else 20.dp))
                .background(if (mine) colors.horizontalGradient else SolidColor(colors.glass))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            if (!mine) Text(m.senderName, style = MaterialTheme.typography.labelMedium, color = colors.accent)
            Text(m.text, style = MaterialTheme.typography.bodyLarge, color = if (mine) Color.White else colors.textPrimary)
            Spacer(Modifier.size(2.dp))
            Text(timeOfDay(m.at), style = MaterialTheme.typography.labelMedium, color = if (mine) Color.White.copy(alpha = 0.75f) else colors.textMuted, modifier = Modifier.align(Alignment.End))
        }
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun ChatPreview() {
    PreviewHost(Role.PATIENT) { ChatScreen(PreviewIds.FOLLOW_UP) }
}
