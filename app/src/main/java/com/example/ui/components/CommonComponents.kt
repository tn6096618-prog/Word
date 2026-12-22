package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile
import com.example.data.WordJourneyCatalog
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalStroke
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoftContainer
import com.example.ui.theme.OnGold
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun LtrBlock(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        content()
    }
}

@Composable
fun AdventureCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CharcoalStroke,
    containerColor: Color = CharcoalElevated,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardMod = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    } else {
        modifier
    }
    Surface(
        modifier = cardMod,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun GoldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tag: String = "gold_button"
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(52.dp)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = GoldPrimary,
            contentColor = OnGold,
            disabledContainerColor = CharcoalStroke,
            disabledContentColor = TextMuted
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SpeakerIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = GoldPrimary,
    containerColor: Color = GoldSoftContainer
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .testTag("speak_button")
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = "استمع إلى النطق الإنجليزي",
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun OverlayTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("overlay_back_button")
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(CharcoalElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun StatusBadge(status: String) {
    val (bg, fg, label, icon) = when (status) {
        "COMPLETED", "MASTERED", "RESOLVED" -> Quad(SuccessContainer, SuccessEmerald, "مكتمل", Icons.Default.CheckCircle)
        "IN_PROGRESS", "LEARNING", "REPLIED" -> Quad(GoldSoftContainer, GoldPrimary, "قيد التقدم", Icons.Default.AutoAwesome)
        "NEEDS_REVISION", "REVIEW_REQUIRED", "OPEN" -> Quad(WarningContainer, WarningAmber, "تحتاج مراجعة", Icons.Default.Schedule)
        "FAILED" -> Quad(ErrorContainer, ErrorCoral, "فشل", Icons.Default.Lock)
        else -> Quad(CharcoalElevated, TextMuted, "مقفل", Icons.Default.Lock)
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = fg)
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
fun GoldProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
    accent: Color = GoldPrimary
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height))
            .background(Color(0xFF23232D))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(height)
                .clip(RoundedCornerShape(height))
                .background(Brush.horizontalGradient(listOf(GoldDeep, accent, GoldBright)))
        )
    }
}

@Composable
fun EmptyAdventureState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    AdventureCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = GoldPrimary.copy(alpha = 0.28f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(GoldSoftContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, textAlign = TextAlign.Center)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                GoldPrimaryButton(text = actionLabel, onClick = onAction, tag = "empty_state_action")
            }
        }
    }
}

@Composable
fun EnglishWordText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = TextPrimary,
    fontWeight: FontWeight = FontWeight.Bold
) {
    LtrBlock {
        Text(
            text = text,
            modifier = modifier,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = fontWeight
            ),
            color = color
        )
    }
}

/**
 * Lightweight customizable adventure character avatar driven by equipped cosmetic items.
 */
@Composable
fun StudentAvatarCanvas(
    profile: UserProfile?,
    size: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    val hairColor = Color(WordJourneyCatalog.cosmetics.firstOrNull { it.id == profile?.equippedHair }?.colorHex ?: 0xFF3E2D24)
    val outfitColor = Color(WordJourneyCatalog.cosmetics.firstOrNull { it.id == profile?.equippedOutfit }?.colorHex ?: 0xFF1F4E46)
    val auraColor = Color(WordJourneyCatalog.cosmetics.firstOrNull { it.id == profile?.equippedAura }?.colorHex ?: 0xFF2A2A35)
    val accId = profile?.equippedAccessory ?: "acc_none"
    val showAura = profile?.equippedAura != null && profile.equippedAura != "aura_none"

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            // Background orb & aura glow
            if (showAura) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(auraColor.copy(alpha = 0.5f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = w * 0.5f
                    )
                )
            }
            drawCircle(
                color = Color(0xFF191922),
                radius = w * 0.44f
            )
            drawCircle(
                color = if (showAura) auraColor else GoldPrimary.copy(alpha = 0.55f),
                radius = w * 0.44f,
                style = Stroke(width = w * 0.03f)
            )

            // Outfit / Shoulders
            drawRoundRect(
                color = outfitColor,
                topLeft = Offset(cx - w * 0.27f, cy + h * 0.14f),
                size = Size(w * 0.54f, h * 0.28f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
            )
            // Gold scarf trim
            drawRoundRect(
                color = GoldPrimary,
                topLeft = Offset(cx - w * 0.12f, cy + h * 0.14f),
                size = Size(w * 0.24f, h * 0.06f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )

            // Head
            drawCircle(
                color = Color(0xFFEBC9A4),
                radius = w * 0.19f,
                center = Offset(cx, cy - h * 0.03f)
            )

            // Hair cap
            val hairPath = Path().apply {
                moveTo(cx - w * 0.2f, cy - h * 0.05f)
                cubicTo(cx - w * 0.21f, cy - h * 0.29f, cx + w * 0.21f, cy - h * 0.29f, cx + w * 0.2f, cy - h * 0.05f)
                quadraticTo(cx, cy - h * 0.16f, cx - w * 0.2f, cy - h * 0.05f)
                close()
            }
            drawPath(hairPath, color = hairColor)

            // Eyes
            drawCircle(Color(0xFF1F1D1B), radius = w * 0.025f, center = Offset(cx - w * 0.07f, cy - h * 0.02f))
            drawCircle(Color(0xFF1F1D1B), radius = w * 0.025f, center = Offset(cx + w * 0.07f, cy - h * 0.02f))

            // Smile
            drawArc(
                color = Color(0xFF7B4A2D),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.06f, cy + h * 0.01f),
                size = Size(w * 0.12f, h * 0.08f),
                style = Stroke(width = w * 0.022f)
            )

            // Accessories
            when (accId) {
                "acc_glasses" -> {
                    drawCircle(Color(0xFF44C7E8), radius = w * 0.055f, center = Offset(cx - w * 0.07f, cy - h * 0.02f), style = Stroke(w * 0.018f))
                    drawCircle(Color(0xFF44C7E8), radius = w * 0.055f, center = Offset(cx + w * 0.07f, cy - h * 0.02f), style = Stroke(w * 0.018f))
                }
                "acc_crown" -> {
                    val crown = Path().apply {
                        moveTo(cx - w * 0.14f, cy - h * 0.20f)
                        lineTo(cx - w * 0.11f, cy - h * 0.31f)
                        lineTo(cx, cy - h * 0.24f)
                        lineTo(cx + w * 0.11f, cy - h * 0.31f)
                        lineTo(cx + w * 0.14f, cy - h * 0.20f)
                        close()
                    }
                    drawPath(crown, color = GoldPrimary)
                }
                "acc_compass" -> {
                    drawCircle(GoldPrimary, radius = w * 0.055f, center = Offset(cx, cy + h * 0.27f))
                    drawCircle(Color(0xFF191922), radius = w * 0.03f, center = Offset(cx, cy + h * 0.27f))
                }
            }
        }
    }
}
