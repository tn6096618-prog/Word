package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.data.AsyncState
import com.example.data.DetectiveCaseData
import com.example.data.RadioEpisodeData
import com.example.data.StoryScene
import com.example.ui.components.AdventureCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LtrBlock
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.SpeakerIconButton
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalStroke
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WorldIslandAccent
import com.example.ui.theme.WorldSpeakingAccent

@Composable
fun StoryModeScreen(
    state: AsyncState<StoryScene>,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onRetry: () -> Unit,
    onReward: () -> Unit
) {
    BackHandler(onBack = onBack)
    var chosenIndex by remember(state) { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        OverlayTopBar("القصة التفاعلية", "نشاط إضافي اختياري من كلماتك", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state) {
                AsyncState.Idle, AsyncState.Loading -> AdventureLoading("ينسج لك المعلم الذكي قصة من مفرداتك...")
                is AsyncState.Error -> AdventureError(state.message, onRetry)
                is AsyncState.Success -> {
                    val s = state.data
                    AdventureCard(borderColor = WorldSpeakingAccent.copy(alpha = 0.6f)) {
                        Text(s.titleAr, style = MaterialTheme.typography.headlineMedium, color = GoldBright)
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("استمع إلى القصة", style = MaterialTheme.typography.labelMedium, color = WorldSpeakingAccent)
                            SpeakerIconButton(onClick = { onSpeak(s.storyEnglish) })
                        }
                        LtrBlock {
                            Text(s.storyEnglish, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("تلميح: ${s.storyArabicHint}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }

                    Text(s.questionAr, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    s.options.forEachIndexed { idx, opt ->
                        val picked = chosenIndex == idx
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                chosenIndex != null && opt.correct -> SuccessContainer
                                picked && !opt.correct -> ErrorContainer
                                else -> CharcoalElevated
                            },
                            border = BorderStroke(1.dp, if (chosenIndex != null && opt.correct) SuccessEmerald else CharcoalStroke),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = chosenIndex == null) {
                                    chosenIndex = idx
                                    if (opt.correct) onReward()
                                }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                LtrBlock { Text(opt.textEnglish, style = MaterialTheme.typography.titleSmall, color = GoldBright) }
                                Text(opt.textArabic, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                if (picked) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(opt.outcomeArabic, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                }
                            }
                        }
                    }

                    if (chosenIndex != null) {
                        GoldPrimaryButton("قصة جديدة", onClick = onRetry, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
fun DetectiveModeScreen(
    state: AsyncState<DetectiveCaseData>,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onRetry: () -> Unit,
    onReward: () -> Unit
) {
    BackHandler(onBack = onBack)
    var picked by remember(state) { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        OverlayTopBar("مهمات المحقق", "حلّ الألغاز باستخدام مفرداتك", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state) {
                AsyncState.Idle, AsyncState.Loading -> AdventureLoading("جارٍ تجهيز ملف القضية والأدلة...")
                is AsyncState.Error -> AdventureError(state.message, onRetry)
                is AsyncState.Success -> {
                    val d = state.data
                    AdventureCard(borderColor = WarningAmber.copy(alpha = 0.6f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Search, contentDescription = null, tint = WarningAmber)
                            Spacer(Modifier.width(8.dp))
                            Text(d.titleAr, style = MaterialTheme.typography.headlineMedium, color = WarningAmber)
                        }
                        Spacer(Modifier.height(8.dp))
                        LtrBlock { Text(d.introEnglish, style = MaterialTheme.typography.bodyLarge, color = TextPrimary) }
                        Spacer(Modifier.height(4.dp))
                        Text(d.introArabic, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    AdventureCard {
                        Text("الدليل المكتوب:", style = MaterialTheme.typography.labelLarge, color = GoldBright)
                        LtrBlock { Text(d.writtenClueEnglish, style = MaterialTheme.typography.bodyMedium, color = TextPrimary) }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SpeakerIconButton(onClick = { onSpeak(d.audioClueEnglish) })
                            Spacer(Modifier.width(8.dp))
                            Text("استمع للدليل الصوتي", style = MaterialTheme.typography.labelLarge, color = WorldIslandAccent)
                        }
                    }
                    Text(d.questionAr, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    d.options.forEachIndexed { idx, opt ->
                        val ok = idx == d.correctIndex
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (picked != null && ok) SuccessContainer else if (picked == idx) ErrorContainer else CharcoalElevated,
                            border = BorderStroke(1.dp, if (picked != null && ok) SuccessEmerald else CharcoalStroke),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(enabled = picked == null) {
                                picked = idx
                                if (ok) onReward()
                            }
                        ) {
                            Text(opt, color = TextPrimary, modifier = Modifier.padding(14.dp))
                        }
                    }
                    if (picked != null) {
                        AdventureCard(borderColor = SuccessEmerald.copy(alpha = 0.5f)) {
                            Text("الحل: ${d.solutionArabic}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                        GoldPrimaryButton("قضية جديدة", onClick = onRetry, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
fun RadioModeScreen(
    state: AsyncState<RadioEpisodeData>,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onRetry: () -> Unit,
    onReward: () -> Unit
) {
    BackHandler(onBack = onBack)
    var picked by remember(state) { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        OverlayTopBar("WORD JOURNEY RADIO", "حلقات صوتية طبيعية بمفرداتك", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state) {
                AsyncState.Idle, AsyncState.Loading -> AdventureLoading("جارٍ تحضير حلقة راديو Word Journey...")
                is AsyncState.Error -> AdventureError(state.message, onRetry)
                is AsyncState.Success -> {
                    val r = state.data
                    val fullScript = r.transcriptLines.joinToString(". ") { it.english }
                    AdventureCard(borderColor = WorldIslandAccent.copy(alpha = 0.6f)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.titleAr, style = MaterialTheme.typography.headlineMedium, color = GoldBright)
                                Text("المستوى: ${r.difficultyAr}", style = MaterialTheme.typography.labelSmall, color = WorldIslandAccent)
                            }
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = WorldIslandAccent, modifier = Modifier.size(32.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        GoldPrimaryButton(
                            text = "تشغيل الحلقة كاملة",
                            icon = Icons.Default.PlayArrow,
                            onClick = { onSpeak(fullScript) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    r.transcriptLines.forEach { line ->
                        AdventureCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(line.speaker, style = MaterialTheme.typography.labelSmall, color = GoldPrimary)
                                    LtrBlock { Text(line.english, style = MaterialTheme.typography.bodyLarge, color = TextPrimary) }
                                    Text(line.arabic, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                SpeakerIconButton(onClick = { onSpeak(line.english) })
                            }
                        }
                    }

                    Text(r.questionAr, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    r.options.forEachIndexed { idx, opt ->
                        val ok = idx == r.correctIndex
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (picked != null && ok) SuccessContainer else if (picked == idx) ErrorContainer else CharcoalElevated,
                            border = BorderStroke(1.dp, if (picked != null && ok) SuccessEmerald else CharcoalStroke),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(enabled = picked == null) {
                                picked = idx
                                if (ok) onReward()
                            }
                        ) {
                            Text(opt, color = TextPrimary, modifier = Modifier.padding(14.dp))
                        }
                    }
                    if (picked != null) {
                        Text(r.explanationArabic, color = GoldBright, style = MaterialTheme.typography.bodyMedium)
                        GoldPrimaryButton("حلقة جديدة", onClick = onRetry, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun AdventureLoading(message: String) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = GoldPrimary)
            Spacer(Modifier.height(14.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun AdventureError(message: String, onRetry: () -> Unit) {
    AdventureCard(borderColor = ErrorCoral.copy(alpha = 0.5f)) {
        Text(message, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        GoldPrimaryButton("إعادة المحاولة", onClick = onRetry, modifier = Modifier.fillMaxWidth())
    }
}
