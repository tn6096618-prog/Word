package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TeacherMessage
import com.example.ui.components.AdventureCard
import com.example.ui.components.SpeakerIconButton
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalStroke
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoftContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AiTeacherScreen(
    messages: List<TeacherMessage>,
    streamingText: String?,
    busy: Boolean,
    proactiveChallenge: String?,
    currentStageLabel: String,
    weakWordsCount: Int,
    onSendMessage: (String) -> Unit,
    onRequestChallenge: () -> Unit,
    onSpeak: (String) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickPrompts = listOf(
        "اشرح لي كلمات مرحلتي الحالية بأمثلة",
        "اختبرني في الكلمات الصعبة",
        "ما الفرق بين كلمتين متشابهتين في منهجي؟",
        "ابدأ محادثة إنجليزية قصيرة معي"
    )

    LaunchedEffect(messages.size, streamingText?.length) {
        val total = messages.size + (if (streamingText != null) 1 else 0)
        if (total > 0) listState.animateScrollToItem(total)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Header with Owl Scholar Portrait
        Surface(
            color = CharcoalElevated,
            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ai_teacher),
                    contentDescription = "المعلم الذكي",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("المعلم الذكي الشخصي", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                    Text(
                        "$currentStageLabel • $weakWordsCount كلمات للمراجعة",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldSoftContainer,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !busy) { onRequestChallenge() }
                        .testTag("teacher_challenge_button")
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تحدّيني", style = MaterialTheme.typography.labelMedium, color = GoldBright)
                    }
                }
            }
        }

        // Proactive Teacher Challenge Banner
        if (!proactiveChallenge.isNullOrBlank()) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                AdventureCard(borderColor = GoldPrimary.copy(alpha = 0.6f), containerColor = GoldSoftContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تحدّي المعلم المفاجئ", style = MaterialTheme.typography.labelLarge, color = GoldBright)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(proactiveChallenge, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
            }
        }

        // Message List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && streamingText == null) {
                item {
                    AdventureCard(borderColor = GoldPrimary.copy(alpha = 0.3f)) {
                        Text("مرحباً أيها المستكشف! أنا معلمك الشخصي في Word Journey.", style = MaterialTheme.typography.titleSmall, color = GoldBright)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "أعرف مرحلتك الحالية وكلماتك الصعبة. اسألني عن أي معنى، أخطاء الجمل، أو اضغط «تحدّيني» لبدء تحدٍ ذكي!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            items(messages, key = { it.id.ifBlank { "${it.hashCode()}" } }) { msg ->
                ChatBubble(
                    text = msg.text,
                    fromAi = msg.sender == "AI",
                    onSpeak = onSpeak
                )
            }

            if (streamingText != null) {
                item {
                    ChatBubble(
                        text = streamingText.ifBlank { "يفكّر المعلم الآن..." },
                        fromAi = true,
                        onSpeak = onSpeak
                    )
                }
            }
        }

        // Quick Prompts
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickPrompts) { prompt ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CharcoalElevated,
                    border = BorderStroke(1.dp, CharcoalStroke),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !busy) { onSendMessage(prompt) }
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalElevated)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("اكتب سؤالك أو جملتك الإنجليزية...", color = TextMuted) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("teacher_input_field"),
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldPrimary,
                    unfocusedBorderColor = CharcoalStroke,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = GoldPrimary
                )
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val text = inputText.trim()
                    if (text.isNotEmpty()) {
                        inputText = ""
                        onSendMessage(text)
                    }
                },
                enabled = !busy && inputText.isNotBlank(),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (!busy && inputText.isNotBlank()) GoldPrimary else CharcoalStroke)
                    .testTag("teacher_send_button")
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = OnGold, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال", tint = OnGold)
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(text: String, fromAi: Boolean, onSpeak: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromAi) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (fromAi) 4.dp else 18.dp,
                bottomEnd = if (fromAi) 18.dp else 4.dp
            ),
            color = if (fromAi) CharcoalElevated else GoldSoftContainer,
            border = BorderStroke(1.dp, if (fromAi) CharcoalStroke else GoldPrimary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                if (fromAi) {
                    val englishLines = remember(text) {
                        Regex("[A-Za-z][A-Za-z0-9 ',.?!-]{2,}").findAll(text).map { it.value }.take(2).joinToString(". ")
                    }
                    if (englishLines.isNotBlank()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            SpeakerIconButton(onClick = { onSpeak(englishLines) })
                        }
                    }
                }
            }
        }
    }
}
