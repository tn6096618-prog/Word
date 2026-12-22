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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppOverlay
import com.example.data.AppTab
import com.example.data.ChestClaim
import com.example.data.JourneyStage
import com.example.data.UserProfile
import com.example.data.VocabWord
import com.example.data.WordJourneyCatalog
import com.example.ui.components.AdventureCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.GoldProgressBar
import com.example.ui.components.StudentAvatarCanvas
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoftContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WorldIslandAccent
import com.example.ui.theme.WorldSpeakingAccent

@Composable
fun HomeScreen(
    profile: UserProfile?,
    vocab: List<VocabWord>,
    stages: List<JourneyStage>,
    chestClaims: List<ChestClaim>,
    revisionDueCount: Int,
    onContinueStage: (Int) -> Unit,
    onNavigateTab: (AppTab) -> Unit,
    onOpenOverlay: (AppOverlay) -> Unit,
    onLaunchStory: (Int) -> Unit,
    onLaunchDetective: (Int) -> Unit,
    onLaunchRadio: (Int) -> Unit,
    onClaimChest: (com.example.data.TreasureChestSpec) -> Unit,
    onStartOptionalPack: () -> Unit
) {
    val p = profile ?: UserProfile()
    val currentStage = stages.firstOrNull { it.unlocked && !it.assessmentPassed } ?: stages.lastOrNull { it.unlocked }
    val completedStagesCount = stages.count { it.assessmentPassed }
    val masteredCount = vocab.count { it.masteryLevel == "MASTERED" }
    val claimedIds = chestClaims.map { it.id }.toSet()
    val xpInLevel = WordJourneyCatalog.xpIntoCurrentLevel(p.xp)
    val xpTarget = WordJourneyCatalog.xpRequiredForNextLevel()
    val levelProgress = xpInLevel.toFloat() / xpTarget.toFloat()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Greeting + Avatar + Live Pills
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudentAvatarCanvas(
                    profile = p,
                    size = 54.dp,
                    modifier = Modifier.clickable { onNavigateTab(AppTab.PROFILE) }
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "أهلاً بك، ${p.displayName}",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "المستوى ${p.level} • $xpInLevel / $xpTarget XP",
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldPrimary
                    )
                }
                StatPill(Icons.Default.LocalFireDepartment, "${p.streak}", WarningAmber)
                Spacer(Modifier.width(8.dp))
                StatPill(Icons.Default.MonetizationOn, "${p.coins}", GoldBright)
            }
            Spacer(Modifier.height(10.dp))
            GoldProgressBar(progress = levelProgress, height = 8.dp)
        }

        // Hero Current Stage Banner OR Upload Prompt
        item {
            if (currentStage != null) {
                val world = WordJourneyCatalog.worldFor(currentStage.worldKey)
                val doneLessons = currentStage.completedLessons.size
                val totalLessons = WordJourneyCatalog.mandatoryLessons.size
                val stageProgress = doneLessons.toFloat() / totalLessons.toFloat()

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                    color = CharcoalElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_continue_stage_card")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = world.bannerRes),
                            contentDescription = world.nameAr,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            ObsidianBg.copy(alpha = 0.25f),
                                            ObsidianBg.copy(alpha = 0.85f),
                                            ObsidianBg.copy(alpha = 0.96f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = world.bg.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, world.accent.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "مرحلتي الحالية • ${world.nameAr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = world.accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = currentStage.titleAr,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "أنجزت $doneLessons من $totalLessons دروس (${(stageProgress * 100).toInt()}%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            GoldProgressBar(progress = stageProgress, accent = world.accent)
                            Spacer(Modifier.height(14.dp))
                            GoldPrimaryButton(
                                text = if (doneLessons == 0) "ابدأ المرحلة الآن" else "واصل رحلتك",
                                icon = Icons.Default.PlayArrow,
                                onClick = { onContinueStage(currentStage.stageNumber.toInt()) },
                                modifier = Modifier.fillMaxWidth(),
                                tag = "continue_journey_button"
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                    color = CharcoalElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = com.example.R.drawable.img_world_forest),
                            contentDescription = "بداية الرحلة",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(ObsidianBg.copy(alpha = 0.35f), ObsidianBg.copy(alpha = 0.94f))
                                    )
                                )
                        )
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text("ابدأ مغامرتك الآن", style = MaterialTheme.typography.headlineMedium, color = GoldBright)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "ارفع ملف مفردات منهجك (PDF أو Word أو Excel أو صورة) لتنشئ رحلتك تلقائياً.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(14.dp))
                            GoldPrimaryButton(
                                text = "ارفع مفرداتك",
                                icon = Icons.Default.UploadFile,
                                onClick = { onNavigateTab(AppTab.VOCAB) },
                                modifier = Modifier.fillMaxWidth(),
                                tag = "home_upload_vocab_button"
                            )
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianBg.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onStartOptionalPack() }
                                    .testTag("home_optional_starter_button")
                            ) {
                                Text(
                                    text = "أو جرّب باقة اختيارية منفصلة عن منهجك (12 كلمة)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldBright,
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Learning Stats Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniCard("مفردات أتقنتها", "$masteredCount", Icons.Default.CheckCircle, SuccessEmerald, Modifier.weight(1f))
                MetricMiniCard("مراحل مكتملة", "$completedStagesCount", Icons.Default.Star, GoldPrimary, Modifier.weight(1f))
                MetricMiniCard("إجمالي XP", "${p.xp}", Icons.Default.AutoAwesome, WorldIslandAccent, Modifier.weight(1f))
            }
        }

        // Smart Revision Alert
        if (revisionDueCount > 0) {
            item {
                AdventureCard(
                    borderColor = WarningAmber.copy(alpha = 0.5f),
                    onClick = { onOpenOverlay(AppOverlay.SmartRevision) },
                    modifier = Modifier.fillMaxWidth().testTag("home_smart_revision_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(WarningAmber.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Psychology, contentDescription = null, tint = WarningAmber)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("لديك $revisionDueCount كلمات تحتاج مراجعة ذكية", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("راجعها الآن دون التأثير على ترتيب المراحل المقفلة.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Bonus Adventure Worlds (Optional, clearly separated from mandatory lessons)
        item {
            val activeStageNum = currentStage?.stageNumber?.toInt() ?: 1
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("مغامرات إضافية اختيارية", style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                Text("مكافآت XP", style = MaterialTheme.typography.labelSmall, color = GoldPrimary)
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BonusTile("القصة\nالتفاعلية", Icons.Default.AutoStories, WorldSpeakingAccent, Modifier.weight(1f)) {
                    onLaunchStory(activeStageNum)
                }
                BonusTile("مهمات\nالمحقق", Icons.Default.Search, WarningAmber, Modifier.weight(1f)) {
                    onLaunchDetective(activeStageNum)
                }
                BonusTile("راديو\nالرحلة", Icons.Default.GraphicEq, WorldIslandAccent, Modifier.weight(1f)) {
                    onLaunchRadio(activeStageNum)
                }
            }
        }

        // Treasure Chests Carousel
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("صناديق الكنوز والمكافآت", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(WordJourneyCatalog.chests) { chest ->
                    val claimed = chest.id in claimedIds
                    val eligible = chest.unlockPredicate(p, masteredCount, completedStagesCount)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = when {
                            claimed -> CharcoalElevated.copy(alpha = 0.6f)
                            eligible -> GoldSoftContainer
                            else -> CharcoalElevated
                        },
                        border = BorderStroke(
                            1.dp,
                            if (eligible && !claimed) GoldPrimary else Color(0xFF2B2B35)
                        ),
                        modifier = Modifier
                            .width(168.dp)
                            .clickable(enabled = eligible && !claimed) { onClaimChest(chest) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(
                                Icons.Default.CardGiftcard,
                                contentDescription = null,
                                tint = when {
                                    claimed -> SuccessEmerald
                                    eligible -> GoldBright
                                    else -> TextMuted
                                },
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(chest.titleAr, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(chest.requirementAr, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = when {
                                    claimed -> "تم الاستلام ✓"
                                    eligible -> "اضغط للفتح (+${chest.coins} عملة)"
                                    else -> "+${chest.coins} عملة • +${chest.xp} XP"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (eligible && !claimed) GoldBright else if (claimed) SuccessEmerald else TextMuted,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Daily Side Quests Reminder
        item {
            AdventureCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onNavigateTab(AppTab.TEACHER) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MenuBook, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("مهمة اليوم الجانبية", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("اطلب من معلمك الذكي تحدياً باستخدام 3 كلمات من مرحلتك الحالية.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun StatPill(icon: ImageVector, text: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        }
    }
}

@Composable
private fun MetricMiniCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, Color(0xFF2B2B35)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
private fun BonusTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
            .height(108.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
