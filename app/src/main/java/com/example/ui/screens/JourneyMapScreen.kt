package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.JourneyStage
import com.example.data.VocabWord
import com.example.data.WordJourneyCatalog
import com.example.ui.components.AdventureCard
import com.example.ui.components.EmptyAdventureState
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.GoldProgressBar
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalStroke
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoftContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun JourneyMapScreen(
    stages: List<JourneyStage>,
    vocab: List<VocabWord>,
    onOpenStage: (Int) -> Unit,
    onGoToUpload: () -> Unit,
    onStartOptionalPack: () -> Unit
) {
    var lockedAlertStage by remember { mutableStateOf<JourneyStage?>(null) }

    if (lockedAlertStage != null) {
        AlertDialog(
            onDismissRequest = { lockedAlertStage = null },
            containerColor = CharcoalElevated,
            title = { Text("المرحلة مقفلة 🔒", color = TextPrimary) },
            text = {
                Text(
                    "لفتح «${lockedAlertStage?.titleAr}» يجب إكمال جميع الدروس الـ 12 واجتياز الاختبار النهائي للمرحلة السابقة بنسبة ${WordJourneyCatalog.PASS_THRESHOLD_PERCENT}% على الأقل.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { lockedAlertStage = null }) {
                    Text("حسناً", color = GoldPrimary)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Text("خريطة رحلتك التعليمية", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "أكمل كل مرحلة بالتسلسل واجتز اختبارها النهائي لفتح العالم التالي تلقائياً.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(14.dp))
        }

        if (stages.isEmpty()) {
            item {
                EmptyAdventureState(
                    icon = Icons.Default.UploadFile,
                    title = "خريطتك جاهزة للبناء",
                    subtitle = "ارفع مفردات منهجك من تبويب «مفرداتي» وسينظمها التطبيق تلقائياً إلى مراحل ودروس متدرجة.",
                    actionLabel = "ارفع ملف مفرداتك",
                    onAction = onGoToUpload
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CharcoalElevated,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStartOptionalPack() }
                ) {
                    Text(
                        "أو ابدأ بباقة تجريبية اختيارية (منفصلة عن منهجك)",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldBright,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            itemsIndexed(stages) { idx, stage ->
                val world = WordJourneyCatalog.worldFor(stage.worldKey)
                val wordCount = vocab.count { it.stageNumber == stage.stageNumber }
                val doneCount = stage.completedLessons.size
                val totalCount = WordJourneyCatalog.mandatoryLessons.size
                val progress = doneCount.toFloat() / totalCount.toFloat()
                val statusKey = when {
                    stage.assessmentPassed -> "COMPLETED"
                    stage.unlocked -> "IN_PROGRESS"
                    else -> "LOCKED"
                }

                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    // Winding path node card
                    val nodeBorder = when {
                        stage.assessmentPassed -> SuccessEmerald.copy(alpha = 0.6f)
                        stage.unlocked -> GoldPrimary
                        else -> CharcoalStroke
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = CharcoalElevated,
                        border = BorderStroke(if (stage.unlocked && !stage.assessmentPassed) 2.dp else 1.dp, nodeBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable {
                                if (stage.unlocked) onOpenStage(stage.stageNumber.toInt())
                                else lockedAlertStage = stage
                            }
                            .testTag("stage_node_${stage.stageNumber}")
                    ) {
                        Column {
                            Box(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                                Image(
                                    painter = painterResource(id = world.bannerRes),
                                    contentDescription = world.nameAr,
                                    contentScale = ContentScale.Crop,
                                    alpha = if (stage.unlocked) 0.85f else 0.25f,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(ObsidianBg.copy(alpha = 0.88f), ObsidianBg.copy(alpha = 0.35f))
                                            )
                                        )
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    stage.assessmentPassed -> SuccessContainer
                                                    stage.unlocked -> GoldSoftContainer
                                                    else -> Color(0xFF1F1F28)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            stage.assessmentPassed -> Icon(Icons.Default.Check, contentDescription = "مكتمل", tint = SuccessEmerald, modifier = Modifier.size(26.dp))
                                            stage.unlocked -> Icon(Icons.Default.Explore, contentDescription = "المرحلة الحالية", tint = GoldPrimary, modifier = Modifier.size(26.dp))
                                            else -> Icon(Icons.Default.Lock, contentDescription = "مقفل", tint = TextMuted, modifier = Modifier.size(24.dp))
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stage.titleAr,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (stage.unlocked) TextPrimary else TextMuted
                                        )
                                        Text(
                                            text = "$wordCount مفردات • $doneCount من $totalCount دروس",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (stage.unlocked) TextSecondary else TextMuted
                                        )
                                    }
                                    StatusBadge(statusKey)
                                }
                            }
                            if (stage.unlocked) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    GoldProgressBar(
                                        progress = progress,
                                        accent = if (stage.assessmentPassed) SuccessEmerald else world.accent
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (stage.assessmentPassed) "الاختبار النهائي: ${stage.assessmentScore}%"
                                            else if (doneCount >= 11) "الاختبار النهائي متاح الآن!"
                                            else "التقدم: ${(progress * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (stage.assessmentPassed) SuccessEmerald else GoldBright
                                        )
                                        Text(
                                            text = if (stage.assessmentPassed) "إعادة المراجعة ←" else "متابعة ←",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GoldPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Golden path connector between stages
                    if (idx < stages.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (stage.assessmentPassed) GoldPrimary
                                    else CharcoalStroke
                                )
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun StageDetailScreen(
    stage: JourneyStage,
    stageWords: List<VocabWord>,
    onBack: () -> Unit,
    onStartLesson: (Int) -> Unit
) {
    BackHandler(onBack = onBack)
    val world = WordJourneyCatalog.worldFor(stage.worldKey)
    val completedSet = stage.completedLessons.map { it.toInt() }.toSet()
    val allMandatoryDone = (0..10).all { it in completedSet }
    var lockedLessonMessage by remember { mutableStateOf<String?>(null) }

    if (lockedLessonMessage != null) {
        AlertDialog(
            onDismissRequest = { lockedLessonMessage = null },
            containerColor = CharcoalElevated,
            title = { Text("الدرس مقفل 🔒", color = TextPrimary) },
            text = { Text(lockedLessonMessage.orEmpty(), color = TextSecondary) },
            confirmButton = { TextButton(onClick = { lockedLessonMessage = null }) { Text("فهمت", color = GoldPrimary) } }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        OverlayTopBar(
            title = stage.titleAr,
            subtitle = "${world.nameAr} • ${completedSet.size} من 12 مكتمل",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                AdventureCard(borderColor = world.accent.copy(alpha = 0.5f)) {
                    Text(
                        text = "كلمات هذه المرحلة (${stageWords.size}):",
                        style = MaterialTheme.typography.titleSmall,
                        color = GoldBright
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stageWords.joinToString(" • ") { it.englishWord },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    GoldProgressBar(
                        progress = completedSet.size.toFloat() / 12f,
                        accent = world.accent
                    )
                }
            }

            itemsIndexed(WordJourneyCatalog.mandatoryLessons) { _, lesson ->
                val done = lesson.index in completedSet
                val unlocked = when {
                    lesson.index == 0 -> true
                    lesson.assessmentGate -> allMandatoryDone
                    else -> (lesson.index - 1) in completedSet
                }
                val isCurrent = unlocked && !done

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = when {
                        isCurrent -> GoldSoftContainer
                        else -> CharcoalElevated
                    },
                    border = BorderStroke(
                        if (isCurrent) 1.5.dp else 1.dp,
                        when {
                            done -> SuccessEmerald.copy(alpha = 0.5f)
                            isCurrent -> GoldPrimary
                            else -> CharcoalStroke
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            if (unlocked) onStartLesson(lesson.index)
                            else lockedLessonMessage = if (lesson.assessmentGate) {
                                "الاختبار النهائي مقفل حتى تُكمل جميع الدروس الإلزامية الـ 11 في هذه المرحلة."
                            } else {
                                "أكمل الدرس السابق «${WordJourneyCatalog.mandatoryLessons[lesson.index - 1].titleAr}» أولاً لفتح هذا الدرس."
                            }
                        }
                        .testTag("lesson_item_${lesson.index}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        done -> SuccessContainer
                                        isCurrent -> GoldPrimary.copy(alpha = 0.22f)
                                        else -> Color(0xFF1F1F28)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                done -> Icon(Icons.Default.CheckCircle, contentDescription = "مكتمل", tint = SuccessEmerald)
                                lesson.assessmentGate && unlocked -> Icon(Icons.Default.EmojiEvents, contentDescription = "الاختبار", tint = GoldBright)
                                unlocked -> Icon(Icons.Default.PlayArrow, contentDescription = "ابدأ", tint = GoldPrimary)
                                else -> Icon(Icons.Default.Lock, contentDescription = "مقفل", tint = TextMuted)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${lesson.index + 1}. ${lesson.titleAr}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (unlocked) TextPrimary else TextMuted
                            )
                            Text(
                                text = "${lesson.skillAr} • +${lesson.xpReward} XP",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (unlocked) TextSecondary else TextMuted
                            )
                        }
                        StatusBadge(if (done) "COMPLETED" else if (unlocked) "IN_PROGRESS" else "LOCKED")
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
