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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AchievementRecord
import com.example.data.AppOverlay
import com.example.data.CosmeticItem
import com.example.data.EnglishVoiceOption
import com.example.data.UserProfile
import com.example.data.WordJourneyCatalog
import com.example.ui.components.AdventureCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.StudentAvatarCanvas
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalStroke
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoftContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    achievements: List<AchievementRecord>,
    masteredCount: Int,
    completedStagesCount: Int,
    isAdmin: Boolean,
    onEditName: (String) -> Unit,
    onOpenOverlay: (AppOverlay) -> Unit,
    onSignOut: () -> Unit
) {
    val p = profile ?: UserProfile()
    var showNameDialog by remember { mutableStateOf(false) }
    var nameInput by remember(p.displayName) { mutableStateOf(p.displayName) }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = CharcoalElevated,
            title = { Text("تعديل اسم العرض", color = TextPrimary) },
            text = {
                OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, singleLine = true, colors = darkFieldColors())
            },
            dismissButton = { TextButton(onClick = { showNameDialog = false }) { Text("إلغاء", color = TextSecondary) } },
            confirmButton = {
                TextButton(onClick = { if (nameInput.isNotBlank()) { onEditName(nameInput); showNameDialog = false } }) {
                    Text("حفظ", color = GoldPrimary)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Personal Virtual World + Character Header
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                color = CharcoalElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box {
                    Image(
                        painter = painterResource(id = if (completedStagesCount >= 1) R.drawable.img_world_citadel else R.drawable.img_world_forest),
                        contentDescription = "عالمك الافتراضي",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(185.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(185.dp)
                            .background(Brush.verticalGradient(listOf(ObsidianBg.copy(alpha = 0.35f), ObsidianBg.copy(alpha = 0.96f))))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudentAvatarCanvas(profile = p, size = 86.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(p.displayName, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                                IconButton(onClick = { showNameDialog = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = "تعديل الاسم", tint = GoldPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                "المستوى ${p.level} • عالمك يتطوّر (${completedStagesCount} مرحلة)",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldBright
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${p.coins} عملة ذهبية • ${p.xp} XP", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Stats Summary
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileStatBox("أتقنت", "$masteredCount", Modifier.weight(1f))
                ProfileStatBox("السلسلة", "${p.streak} يوم", Modifier.weight(1f))
                ProfileStatBox("الألغاز", "${p.detectiveSolved}", Modifier.weight(1f))
                ProfileStatBox("القصص", "${p.storiesCompleted}", Modifier.weight(1f))
            }
        }

        // Quick Settings / Shop / Support / Admin Actions
        item {
            ProfileActionRow("تخصيص الشخصية ومتجر الأزياء", "اشترِ وجهّز الملابس والهالات بعملاتك", Icons.Default.Palette, GoldPrimary) {
                onOpenOverlay(AppOverlay.CharacterShop)
            }
            Spacer(Modifier.height(8.dp))
            ProfileActionRow("إعدادات الصوت الطبيعي", "الأمريكي/البريطاني وسرعة النطق", Icons.Default.RecordVoiceOver, Color(0xFF44C7E8)) {
                onOpenOverlay(AppOverlay.VoiceSettings)
            }
            Spacer(Modifier.height(8.dp))
            ProfileActionRow("الدعم والمساعدة", "أرسل استفسارك وتابع الردود", Icons.Default.SupportAgent, SuccessEmerald) {
                onOpenOverlay(AppOverlay.Support)
            }
            if (isAdmin) {
                Spacer(Modifier.height(8.dp))
                ProfileActionRow("لوحة الإدارة", "إدارة المناهج والرد على الدعم", Icons.Default.AdminPanelSettings, Color(0xFFD08BFF)) {
                    onOpenOverlay(AppOverlay.Admin)
                }
            }
        }

        // Earned Achievements
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("الإنجازات والأوسمة (${achievements.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
        }
        if (achievements.isEmpty()) {
            item {
                AdventureCard {
                    Text("أكمل أول درس لفتح وسام «الخطوة الأولى»!", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        } else {
            items(achievements, key = { it.id }) { a ->
                AdventureCard(borderColor = GoldPrimary.copy(alpha = 0.35f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = GoldBright, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(a.titleAr, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(a.descriptionAr, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Logout
        item {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CharcoalElevated,
                border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onSignOut)
                    .testTag("sign_out_button")
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "تسجيل الخروج", tint = ErrorCoral)
                    Spacer(Modifier.width(8.dp))
                    Text("تسجيل الخروج", style = MaterialTheme.typography.titleSmall, color = ErrorCoral)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
fun CharacterShopScreen(
    profile: UserProfile?,
    onBack: () -> Unit,
    onSelectCosmetic: (CosmeticItem) -> Unit
) {
    BackHandler(onBack = onBack)
    val p = profile ?: UserProfile()
    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        OverlayTopBar(
            title = "تخصيص شخصيتك",
            subtitle = "رصيدك: ${p.coins} عملة ذهبية",
            onBack = onBack
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                AdventureCard(borderColor = GoldPrimary.copy(alpha = 0.45f)) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        StudentAvatarCanvas(profile = p, size = 120.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(p.displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                }
            }
            items(WordJourneyCatalog.cosmetics, key = { it.id }) { item ->
                val owned = item.id in p.unlockedItems
                val equipped = item.id == p.equippedHair || item.id == p.equippedOutfit || item.id == p.equippedAccessory || item.id == p.equippedAura
                AdventureCard(
                    borderColor = if (equipped) GoldPrimary else CharcoalStroke,
                    onClick = { onSelectCosmetic(item) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(item.colorHex))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.nameAr, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                when (item.category) {
                                    "hair" -> "تسريحة"
                                    "outfit" -> "ملابس"
                                    "accessory" -> "إكسسوار"
                                    else -> "هالة"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = when {
                                equipped -> "مجهّز ✓"
                                owned -> "تجهيز"
                                else -> "${item.costCoins} عملة"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (equipped) SuccessEmerald else if (owned) GoldBright else GoldPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceSettingsScreen(
    profile: UserProfile?,
    availableVoices: List<EnglishVoiceOption>,
    onBack: () -> Unit,
    onPreview: (String) -> Unit,
    onSave: (String, Float, String) -> Unit
) {
    BackHandler(onBack = onBack)
    var accent by remember(profile?.voiceAccent) { mutableStateOf(profile?.voiceAccent ?: "en-US") }
    var speed by remember(profile?.voiceSpeed) { mutableFloatStateOf((profile?.voiceSpeed ?: 0.95).toFloat()) }
    var voiceName by remember(profile?.voiceName) { mutableStateOf(profile?.voiceName ?: "") }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        OverlayTopBar("إعدادات الصوت الطبيعي", "الأمريكي الافتراضي أو البريطاني", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                AdventureCard {
                    Text("اللهجة المفضلة:", style = MaterialTheme.typography.titleSmall, color = GoldBright)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("en-US" to "الأمريكية (افتراضي)", "en-GB" to "البريطانية").forEach { (code, label) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (accent == code) GoldSoftContainer else CharcoalElevated,
                                border = BorderStroke(1.dp, if (accent == code) GoldPrimary else CharcoalStroke),
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { accent = code; voiceName = "" }
                            ) {
                                Text(label, color = if (accent == code) GoldBright else TextPrimary, modifier = Modifier.padding(14.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("سرعة النطق: ${String.format("%.2f", speed)}x", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Slider(
                        value = speed,
                        onValueChange = { speed = it },
                        valueRange = 0.6f..1.4f,
                        colors = SliderDefaults.colors(thumbColor = GoldPrimary, activeTrackColor = GoldPrimary)
                    )
                    Spacer(Modifier.height(6.dp))
                    GoldPrimaryButton("معاينة النطق الآن", onClick = {
                        onSave(accent, speed, voiceName)
                        onPreview("Welcome to Word Journey. Every new word unlocks a new adventure.")
                    }, modifier = Modifier.fillMaxWidth())
                }
            }
            if (availableVoices.isNotEmpty()) {
                item { Text("الأصوات المثبّتة على جهازك:", style = MaterialTheme.typography.titleSmall, color = TextSecondary) }
                items(availableVoices, key = { it.id }) { v ->
                    AdventureCard(
                        borderColor = if (voiceName == v.id) GoldPrimary else CharcoalStroke,
                        onClick = { voiceName = v.id; accent = v.localeTag; onSave(accent, speed, voiceName) }
                    ) {
                        Text(v.labelAr, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            item {
                AdventureCard(borderColor = CharcoalStroke) {
                    Text(
                        "ملاحظة تقنية: يستخدم التطبيق محرك النطق المدمج بأعلى جودة متوفرة على جهازك مجاناً وبدون مفاتيح خارجية. يمكن لاحقاً ربط خدمات صوت سحابية مدفوعة (مثل Cloud TTS) إن لزم الأمر.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStatBox(label: String, value: String, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(14.dp), color = CharcoalElevated, border = BorderStroke(1.dp, CharcoalStroke), modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = GoldBright)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
private fun ProfileActionRow(title: String, subtitle: String, icon: ImageVector, accent: Color, onClick: () -> Unit) {
    AdventureCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}
