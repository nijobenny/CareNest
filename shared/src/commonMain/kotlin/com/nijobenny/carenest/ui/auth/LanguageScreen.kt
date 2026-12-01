package com.nijobenny.carenest.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nijobenny.carenest.i18n.AppLanguage
import com.nijobenny.carenest.i18n.LocalStrings
import com.nijobenny.carenest.ui.LocalNavigator
import com.nijobenny.carenest.ui.LocalSession
import com.nijobenny.carenest.ui.components.AuroraBackground
import com.nijobenny.carenest.ui.components.CheckGlyph
import com.nijobenny.carenest.ui.components.GlassPanel
import com.nijobenny.carenest.ui.components.GradientButton
import com.nijobenny.carenest.ui.components.CareNestLogo
import com.nijobenny.carenest.ui.components.ScreenHeader
import com.nijobenny.carenest.ui.components.bounceClick
import com.nijobenny.carenest.ui.components.collectAsStateLifecycle
import com.nijobenny.carenest.ui.components.enterUp
import com.nijobenny.carenest.ui.components.floating
import com.nijobenny.carenest.ui.theme.LocalColors
import kotlinx.coroutines.delay
import androidx.compose.ui.tooling.preview.Preview
import com.nijobenny.carenest.ui.preview.PreviewHost

private val welcomes = listOf(
    "Welcome", "स्वागत है", "স্বাগতম", "स्वागत आहे", "స్వాగతం", "வரவேற்கிறோம்",
    "સ્વાગત છે", "خوش آمدید", "ಸ್ವಾಗತ", "ସ୍ୱାଗତ", "സ്വാഗതം", "ਜੀ ਆਇਆਂ ਨੂੰ",
)

/** First-launch language picker (and Settings → Language). */
@Composable
fun LanguageScreen(onboarding: Boolean) {
    val session = LocalSession.current
    val navigator = LocalNavigator.current
    val state by session.state.collectAsStateLifecycle()
    val colors = LocalColors.current
    val s = LocalStrings.current
    var selected by remember { mutableStateOf(state.language ?: AppLanguage.ENGLISH) }
    var welcomeIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1300)
            welcomeIndex = (welcomeIndex + 1) % welcomes.size
        }
    }

    val content: @Composable () -> Unit = {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            ) {
                if (onboarding) {
                    Spacer(Modifier.height(28.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CareNestLogo(Modifier.size(76.dp).floating())
                    }
                    Spacer(Modifier.height(18.dp))
                    AnimatedContent(
                        targetState = welcomeIndex,
                        transitionSpec = { (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut()) },
                        modifier = Modifier.fillMaxWidth(),
                        label = "welcome",
                    ) { i ->
                        Text(
                            welcomes[i],
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Choose your language · अपनी भाषा चुनें",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(20.dp))
                } else {
                    ScreenHeader(s.language, s.languageHint, onBack = { navigator.pop() })
                    Spacer(Modifier.height(12.dp))
                }
                AppLanguage.entries.chunked(2).forEachIndexed { row, pair ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEachIndexed { col, language ->
                            LanguageCard(
                                language = language,
                                selected = language == selected,
                                modifier = Modifier.weight(1f).enterUp(row * 2 + col),
                                onClick = {
                                    selected = language
                                    if (!onboarding) {
                                        session.setLanguage(language)
                                    }
                                },
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            if (onboarding) {
                GradientButton(
                    selected.strings.continueText,
                    onClick = { session.setLanguage(selected) },
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
                )
            }
        }
    }
    if (onboarding) {
        AuroraBackground { Box(Modifier.statusBarsPadding()) { content() } }
    } else {
        content()
    }
}

@Composable
private fun LanguageCard(language: AppLanguage, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalColors.current
    val border by animateColorAsState(if (selected) colors.accent else Color.Transparent, tween(220), label = "langBorder")
    val scale by animateFloatAsState(if (selected) 1.03f else 1f, spring(dampingRatio = 0.5f), label = "langScale")
    GlassPanel(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .border(2.dp, border, RoundedCornerShape(22.dp))
            .bounceClick(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        elevation = if (selected) 14.dp else 6.dp,
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (selected) colors.horizontalGradient else Brush.linearGradient(listOf(colors.surfaceHigh, colors.surfaceHigh))),
                contentAlignment = Alignment.Center,
            ) {
                Text(language.glyph, fontSize = 20.sp, color = if (selected) Color.White else colors.textPrimary)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(language.nativeName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1)
                Text(language.englishName, style = MaterialTheme.typography.labelMedium, color = colors.textMuted, maxLines = 1)
            }
            if (selected) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(colors.accent), contentAlignment = Alignment.Center) {
                    CheckGlyph(Color.White, size = 12.dp)
                }
            }
        }
    }
}

// ---------- Previews ----------

@Preview
@Composable
private fun LanguageOnboardingPreview() {
    PreviewHost(role = null) { LanguageScreen(onboarding = true) }
}

@Preview
@Composable
private fun LanguageSettingsPreview() {
    PreviewHost(role = null, dark = true) { LanguageScreen(onboarding = false) }
}
