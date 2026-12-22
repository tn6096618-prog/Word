package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.Curriculum
import com.example.data.DraftWord
import com.example.data.UploadRecord
import com.example.data.VocabWord
import com.example.ui.components.AdventureCard
import com.example.ui.components.EmptyAdventureState
import com.example.ui.components.EnglishWordText
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.SpeakerIconButton
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalStroke
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoftContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun VocabularyScreen(
    vocab: List<VocabWord>,
    uploads: List<UploadRecord>,
    publishedCurricula: List<Curriculum>,
    uploadBusy: Boolean,
    uploadStatusText: String,
    canRetryUpload: Boolean,
    revisionDueCount: Int,
    onUploadFile: (Uri) -> Unit,
    onRetryUpload: () -> Unit,
    onAddManualWord: (String, String, String) -> Unit,
    onEditWord: (String, String, String, String) -> Unit,
    onDeleteWord: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onStartSmartRevision: () -> Unit,
    onStartOptionalPack: () -> Unit,
    onImportCurriculum: (Curriculum) -> Unit
) {
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onUploadFile(uri)
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUploadFile(uri)
    }

    var selectedFilter by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingWord by remember { mutableStateOf<VocabWord?>(null) }

    val nowMs = remember(vocab.size) { System.currentTimeMillis() }
    val filteredWords = remember(vocab, selectedFilter, nowMs) {
        when (selectedFilter) {
            "MASTERED" -> vocab.filter { it.masteryLevel == "MASTERED" }
            "NEEDS_REVISION" -> vocab.filter { it.masteryLevel == "NEEDS_REVISION" || (it.nextReviewAtMs in 1..nowMs && it.masteryLevel != "MASTERED") }
            "DIFFICULT" -> vocab.filter { it.incorrectCount > 0L }
            "LEARNING" -> vocab.filter { it.masteryLevel == "LEARNING" }
            else -> vocab
        }
    }

    if (showAddDialog) {
        WordEditDialog(
            title = "إضافة مفردة يدوياً",
            initialEn = "",
            initialAr = "",
            initialExample = "",
            onDismiss = { showAddDialog = false },
            onSave = { en, ar, ex ->
                onAddManualWord(en, ar, ex)
                showAddDialog = false
            }
        )
    }
    editingWord?.let { w ->
        WordEditDialog(
            title = "تعديل المفردة",
            initialEn = w.englishWord,
            initialAr = w.arabicMeaning,
            initialExample = w.exampleSentence,
            onDismiss = { editingWord = null },
            onSave = { en, ar, ex ->
                onEditWord(w.id, en, ar, ex)
                editingWord = null
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("مفرداتي ومناهجي", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text(
                "ارفع ملفات منهجك (PDF، DOCX، XLSX، TXT أو صورة) وسنستخرجها للمراجعة قبل بناء رحلتك.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(12.dp))

            // Primary Upload & Action Buttons
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GoldPrimaryButton(
                    text = "رفع ملف",
                    icon = Icons.Default.UploadFile,
                    onClick = {
                        docPicker.launch(
                            arrayOf(
                                "application/pdf",
                                "text/plain",
                                "text/csv",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                            )
                        )
                    },
                    enabled = !uploadBusy,
                    modifier = Modifier.weight(1f),
                    tag = "upload_curriculum_file_button"
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CharcoalElevated,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !uploadBusy) {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("upload_vocab_image_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "صورة صفحة مفردات", tint = GoldPrimary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("صورة OCR", style = MaterialTheme.typography.labelLarge, color = GoldPrimary)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CharcoalElevated,
                    border = BorderStroke(1.dp, CharcoalStroke),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showAddDialog = true }
                        .testTag("manual_add_word_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة كلمة يدوياً", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GoldSoftContainer,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = vocab.isNotEmpty()) { onStartSmartRevision() }
                        .testTag("smart_revision_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.Psychology, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مراجعة ذكية ($revisionDueCount)", style = MaterialTheme.typography.labelMedium, color = GoldBright)
                    }
                }
            }
        }

        // Active upload status banner
        if (uploadBusy) {
            item {
                AdventureCard(borderColor = GoldPrimary.copy(alpha = 0.6f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = GoldPrimary, strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(uploadStatusText, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }
        } else if (canRetryUpload) {
            item {
                AdventureCard(borderColor = ErrorCoral.copy(alpha = 0.5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("فشلت المعالجة الأخيرة.", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                        TextButton(onClick = onRetryUpload) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = GoldPrimary)
                            Spacer(Modifier.width(4.dp))
                            Text("إعادة المحاولة", color = GoldPrimary)
                        }
                    }
                }
            }
        }

        // Official Published Curricula (Admin-managed)
        if (publishedCurricula.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LibraryBooks, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("مناهج رسمية منشورة", style = MaterialTheme.typography.titleSmall, color = GoldBright)
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(publishedCurricula, key = { it.id }) { curr ->
                        AdventureCard(
                            modifier = Modifier.width(220.dp),
                            borderColor = GoldPrimary.copy(alpha = 0.35f),
                            onClick = { onImportCurriculum(curr) }
                        ) {
                            Text(curr.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${curr.wordsCount} مفردات • اضغط للإضافة", style = MaterialTheme.typography.bodySmall, color = GoldPrimary)
                        }
                    }
                }
            }
        }

        // Filter Chips
        item {
            val filters = listOf(
                "ALL" to "الكل (${vocab.size})",
                "MASTERED" to "أتقنتها",
                "NEEDS_REVISION" to "تحتاج مراجعة",
                "DIFFICULT" to "صعبة",
                "LEARNING" to "قيد التعلم"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldSoftContainer,
                            selectedLabelColor = GoldBright,
                            containerColor = CharcoalElevated,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
        }

        if (vocab.isEmpty()) {
            item {
                EmptyAdventureState(
                    icon = Icons.Default.AutoAwesome,
                    title = "لا توجد مفردات بعد",
                    subtitle = "ارفع ملف منهجك أو أضف كلماتك يدوياً. لا يضيف التطبيق كلمات غير مرتبطة بمنهجك تلقائياً.",
                    actionLabel = "تجربة باقة اختيارية منفصلة",
                    onAction = onStartOptionalPack
                )
            }
        } else {
            items(filteredWords, key = { it.id.ifBlank { it.englishWord } }) { word ->
                AdventureCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            EnglishWordText(word.englishWord, color = TextPrimary)
                            Text(word.arabicMeaning, style = MaterialTheme.typography.titleSmall, color = GoldBright)
                            if (word.exampleSentence.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(word.exampleSentence, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusBadge(word.masteryLevel)
                                Text(
                                    "المرحلة ${word.stageNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                if (word.starterSample) {
                                    Text("• اختيارية", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            SpeakerIconButton(onClick = { onSpeak(word.englishWord) })
                            Row {
                                IconButton(onClick = { editingWord = word }) {
                                    Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteWord(word.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = ErrorCoral, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Upload history section
        if (uploads.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text("سجل الملفات المرفوعة", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
            }
            items(uploads.take(5), key = { it.id }) { up ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CharcoalElevated,
                    border = BorderStroke(1.dp, CharcoalStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(up.fileName, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text("${up.wordCount} كلمة", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            if (up.errorMessage.isNotBlank()) {
                                Text(up.errorMessage, style = MaterialTheme.typography.labelSmall, color = ErrorCoral)
                            }
                        }
                        StatusBadge(up.status)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun UploadReviewScreen(
    sourceFileName: String,
    draftWords: List<DraftWord>,
    busy: Boolean,
    onBack: () -> Unit,
    onUpdateWord: (String, (DraftWord) -> DraftWord) -> Unit,
    onRemoveWord: (String) -> Unit,
    onApprove: () -> Unit
) {
    BackHandler(onBack = onBack)
    val selectedCount = draftWords.count { it.selected }
    val reviewCount = draftWords.count { it.needsReview }
    val dupCount = draftWords.count { it.duplicateFlag }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        OverlayTopBar(
            title = "مراجعة المفردات المستخرجة",
            subtitle = sourceFileName,
            onBack = onBack
        )

        if (reviewCount > 0 || dupCount > 0) {
            Surface(
                color = WarningContainer,
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "تم اكتشاف $dupCount مكررة و $reviewCount تحتاج مراجعة. يمكنك تعديل أي كلمة قبل الحفظ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(draftWords, key = { it.tempId }) { dw ->
                AdventureCard(
                    borderColor = when {
                        dw.needsReview -> WarningAmber.copy(alpha = 0.7f)
                        dw.duplicateFlag -> ErrorCoral.copy(alpha = 0.5f)
                        dw.selected -> GoldPrimary.copy(alpha = 0.45f)
                        else -> CharcoalStroke
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = dw.selected,
                            onCheckedChange = { checked -> onUpdateWord(dw.tempId) { it.copy(selected = checked) } },
                            colors = CheckboxDefaults.colors(checkedColor = GoldPrimary, checkmarkColor = OnGold)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            if (dw.duplicateFlag) {
                                Text("مكررة", style = MaterialTheme.typography.labelSmall, color = ErrorCoral)
                            }
                            if (dw.needsReview) {
                                Text("تحتاج مراجعة الترجمة", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                            }
                        }
                        IconButton(onClick = { onRemoveWord(dw.tempId) }) {
                            Icon(Icons.Default.Delete, contentDescription = "إزالة", tint = ErrorCoral, modifier = Modifier.size(20.dp))
                        }
                    }
                    OutlinedTextField(
                        value = dw.englishWord,
                        onValueChange = { v -> onUpdateWord(dw.tempId) { it.copy(englishWord = v) } },
                        label = { Text("الكلمة الإنجليزية") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = darkFieldColors()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = dw.arabicMeaning,
                        onValueChange = { v -> onUpdateWord(dw.tempId) { it.copy(arabicMeaning = v, needsReview = v.isBlank()) } },
                        label = { Text("المعنى بالعربية") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = darkFieldColors()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = dw.exampleSentence,
                        onValueChange = { v -> onUpdateWord(dw.tempId) { it.copy(exampleSentence = v) } },
                        label = { Text("جملة المثال (اختياري)") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = darkFieldColors()
                    )
                }
            }
        }

        Surface(color = CharcoalElevated, border = BorderStroke(1.dp, CharcoalStroke), modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.padding(16.dp)) {
                GoldPrimaryButton(
                    text = if (busy) "جارٍ إنشاء الرحلة..." else "اعتماد ($selectedCount) وبناء الرحلة تلقائياً",
                    enabled = !busy && selectedCount > 0,
                    onClick = onApprove,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "approve_draft_words_button"
                )
            }
        }
    }
}

@Composable
private fun WordEditDialog(
    title: String,
    initialEn: String,
    initialAr: String,
    initialExample: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var en by remember { mutableStateOf(initialEn) }
    var ar by remember { mutableStateOf(initialAr) }
    var ex by remember { mutableStateOf(initialExample) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalElevated,
        title = { Text(title, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = en, onValueChange = { en = it }, label = { Text("English Word") }, singleLine = true, colors = darkFieldColors())
                OutlinedTextField(value = ar, onValueChange = { ar = it }, label = { Text("المعنى العربي") }, singleLine = true, colors = darkFieldColors())
                OutlinedTextField(value = ex, onValueChange = { ex = it }, label = { Text("مثال بالإنجليزية (اختياري)") }, colors = darkFieldColors())
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء", color = TextSecondary) } },
        confirmButton = {
            TextButton(
                onClick = { if (en.isNotBlank() && ar.isNotBlank()) onSave(en, ar, ex) },
                enabled = en.isNotBlank() && ar.isNotBlank()
            ) {
                Text("حفظ", color = GoldPrimary)
            }
        }
    )
}

@Composable
fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GoldPrimary,
    unfocusedBorderColor = CharcoalStroke,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = GoldPrimary,
    unfocusedLabelColor = TextSecondary,
    cursorColor = GoldPrimary
)
