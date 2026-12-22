package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AsyncState
import com.example.data.JourneyStage
import com.example.data.VocabWord
import com.example.data.WordJourneyCatalog
import com.example.data.WritingEvaluation
import com.example.ui.components.AdventureCard
import com.example.ui.components.EnglishWordText
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.GoldProgressBar
import com.example.ui.components.LtrBlock
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.SpeakerIconButton
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalStroke
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoftContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun LessonPlayerScreen(
    stage: JourneyStage,
    lessonIndex: Int,
    stageWords: List<VocabWord>,
    allWords: List<VocabWord>,
    writingEvalState: AsyncState<WritingEvaluation>,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onRecordPractice: (VocabWord, Boolean) -> Unit,
    onEvaluateWriting: (String, String, String) -> Unit,
    onResetWritingEval: () -> Unit,
    onCompleteLesson: (Boolean?, Int?) -> Unit,
    onOpenTeacherTab: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lesson = WordJourneyCatalog.mandatoryLessons[lessonIndex.coerceIn(0, 11)]
    val words = stageWords.ifEmpty { allWords.take(4) }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        OverlayTopBar(
            title = lesson.titleAr,
            subtitle = "${stage.titleAr} • ${lesson.skillAr}",
            onBack = onBack
        )

        if (words.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("أضف مفردات أولاً لبدء هذا الدرس.", color = TextSecondary)
            }
            return
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (lessonIndex) {
                0 -> VocabCardsLesson(words, onSpeak) { onCompleteLesson(null, null) }
                1 -> MultipleChoiceLesson(words, allWords, mode = "LISTENING", onSpeak, onRecordPractice) {
                    onCompleteLesson(null, null)
                }
                2 -> ReadingLesson(words, onSpeak, onRecordPractice) { onCompleteLesson(null, null) }
                3 -> SpeakingLesson(words, onSpeak, onRecordPractice) { onCompleteLesson(null, null) }
                4 -> WritingLesson(words, writingEvalState, onSpeak, onEvaluateWriting, onResetWritingEval, onRecordPractice) {
                    onCompleteLesson(null, null)
                }
                5 -> MatchingLesson(words, onSpeak, onRecordPractice) { onCompleteLesson(null, null) }
                6 -> SentenceBuilderLesson(words, onSpeak, onRecordPractice) { onCompleteLesson(null, null) }
                7 -> FindMistakeLesson(words, onRecordPractice) { onCompleteLesson(null, null) }
                8 -> MultipleChoiceLesson(words, allWords, mode = "MEMORY", onSpeak, onRecordPractice) {
                    onCompleteLesson(null, null)
                }
                9 -> InteractiveMixedLesson(words, allWords, onRecordPractice) { onCompleteLesson(null, null) }
                10 -> TeacherMiniConversationLesson(words, onOpenTeacherTab) { onCompleteLesson(null, null) }
                else -> FinalAssessmentLesson(words, allWords, onSpeak, onRecordPractice) { passed, score ->
                    onCompleteLesson(passed, score)
                }
            }
        }
    }
}

// 1. Vocabulary Learning Flashcards
@Composable
private fun VocabCardsLesson(words: List<VocabWord>, onSpeak: (String) -> Unit, onFinish: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    val word = words[index.coerceIn(0, words.lastIndex)]
    GoldProgressBar((index + 1).toFloat() / words.size.toFloat())
    Text("بطاقة ${index + 1} من ${words.size}", style = MaterialTheme.typography.labelMedium, color = GoldPrimary)

    AdventureCard(borderColor = GoldPrimary.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("اضغط للاستماع إلى النطق", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            SpeakerIconButton(onClick = { onSpeak(word.englishWord) })
        }
        Spacer(Modifier.height(10.dp))
        EnglishWordText(word.englishWord, color = GoldBright)
        if (word.pronunciationHint.isNotBlank()) {
            Text("النطق: ${word.pronunciationHint}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(Modifier.height(10.dp))
        Text(word.arabicMeaning, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        if (word.additionalMeaning.isNotBlank()) {
            Text("معنى إضافي: ${word.additionalMeaning}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        if (word.exampleSentence.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Surface(color = CharcoalElevated, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, CharcoalStroke), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        LtrBlock {
                            Text(word.exampleSentence, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                    SpeakerIconButton(onClick = { onSpeak(word.exampleSentence) })
                }
            }
        }
    }

    GoldPrimaryButton(
        text = if (index < words.lastIndex) "الكلمة التالية" else "إكمال الدرس الأول",
        onClick = { if (index < words.lastIndex) index++ else onFinish() },
        modifier = Modifier.fillMaxWidth(),
        tag = "lesson_next_button"
    )
}

// 2 & 9. Listening / Memory Multiple Choice
@Composable
private fun MultipleChoiceLesson(
    words: List<VocabWord>,
    allWords: List<VocabWord>,
    mode: String,
    onSpeak: (String) -> Unit,
    onRecordPractice: (VocabWord, Boolean) -> Unit,
    onFinish: () -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var selected by remember(index) { mutableStateOf<String?>(null) }
    val word = words[index.coerceIn(0, words.lastIndex)]
    val options = remember(index, words, allWords) {
        val distractors = (allWords + words).map { it.arabicMeaning }.filter { it != word.arabicMeaning }.distinct().shuffled().take(3)
        (distractors + word.arabicMeaning).shuffled()
    }

    LaunchedEffect(index, mode) {
        if (mode == "LISTENING") onSpeak(word.englishWord)
    }

    GoldProgressBar((index + 1).toFloat() / words.size.toFloat())
    Text(
        if (mode == "LISTENING") "استمع إلى الكلمة واختر المعنى الصحيح:" else "اختبر ذاكرتك: ما معنى هذه الكلمة؟",
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary
    )

    AdventureCard(borderColor = GoldPrimary.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
        if (mode == "LISTENING") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                SpeakerIconButton(onClick = { onSpeak(word.englishWord) })
                Spacer(Modifier.width(8.dp))
                Text("أعد الاستماع", style = MaterialTheme.typography.titleSmall, color = GoldBright)
            }
        } else {
            EnglishWordText(word.englishWord, color = GoldBright, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }

    options.forEach { opt ->
        val isCorrect = opt == word.arabicMeaning
        val isPicked = selected == opt
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = when {
                selected != null && isCorrect -> SuccessContainer
                isPicked && !isCorrect -> ErrorContainer
                else -> CharcoalElevated
            },
            border = BorderStroke(
                1.dp,
                when {
                    selected != null && isCorrect -> SuccessEmerald
                    isPicked && !isCorrect -> ErrorCoral
                    else -> CharcoalStroke
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = selected == null) {
                    selected = opt
                    onRecordPractice(word, isCorrect)
                }
        ) {
            Text(opt, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.padding(16.dp))
        }
    }

    if (selected != null) {
        FeedbackBanner(
            correct = selected == word.arabicMeaning,
            explanation = if (selected == word.arabicMeaning) "إجابة رائعة! (${word.englishWord} = ${word.arabicMeaning})"
            else "الإجابة الصحيحة هي: ${word.arabicMeaning}"
        )
        GoldPrimaryButton(
            text = if (index < words.lastIndex) "السؤال التالي" else "إكمال الدرس",
            onClick = { if (index < words.lastIndex) index++ else onFinish() },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// 3. Reading Comprehension
@Composable
private fun ReadingLesson(words: List<VocabWord>, onSpeak: (String) -> Unit, onRecordPractice: (VocabWord, Boolean) -> Unit, onFinish: () -> Unit) {
    val passage = remember(words) {
        words.take(4).joinToString(" ") { w ->
            w.exampleSentence.ifBlank { "I learned the word ${w.englishWord} today." }
        }
    }
    val target = words.first()
    var picked by remember { mutableStateOf<String?>(null) }
    val options = remember(words) {
        val other = words.drop(1).map { it.arabicMeaning }.distinct().take(2)
        (other + target.arabicMeaning).ifEmpty { listOf(target.arabicMeaning) }.shuffled()
    }

    AdventureCard(borderColor = GoldPrimary.copy(alpha = 0.45f)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("اقرأ النص القصير:", style = MaterialTheme.typography.titleSmall, color = GoldBright)
            SpeakerIconButton(onClick = { onSpeak(passage) })
        }
        Spacer(Modifier.height(8.dp))
        LtrBlock {
            Text(passage, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        }
    }

    Text("ما المعنى المقصود بكلمة «${target.englishWord}» في النص؟", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
    options.forEach { opt ->
        val ok = opt == target.arabicMeaning
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = when {
                picked != null && ok -> SuccessContainer
                picked == opt && !ok -> ErrorContainer
                else -> CharcoalElevated
            },
            border = BorderStroke(1.dp, if (picked != null && ok) SuccessEmerald else CharcoalStroke),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(enabled = picked == null) {
                picked = opt
                onRecordPractice(target, ok)
            }
        ) {
            Text(opt, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.padding(14.dp))
        }
    }

    if (picked != null) {
        GoldPrimaryButton(text = "إكمال درس القراءة", onClick = onFinish, modifier = Modifier.fillMaxWidth())
    }
}

// 4. Speaking & Pronunciation (real SpeechRecognizer + honest capability disclosure)
@Composable
private fun SpeakingLesson(
    words: List<VocabWord>,
    onSpeak: (String) -> Unit,
    onRecordPractice: (VocabWord, Boolean) -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    var index by remember { mutableIntStateOf(0) }
    val word = words[index.coerceIn(0, words.lastIndex)]
    var heardText by remember(index) { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }
    var statusMsg by remember(index) { mutableStateOf("") }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    DisposableEffect(recognizer) {
        onDispose { recognizer?.destroy() }
    }

    fun startListening() {
        val r = recognizer ?: run {
            statusMsg = "خدمة التعرف على الصوت غير متوفرة على هذا الجهاز، يمكنك الاستماع والتدرب ثم المتابعة."
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { listening = true; statusMsg = "استمع إليك الآن..." }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false }
            override fun onError(error: Int) {
                listening = false
                statusMsg = "لم أتمكن من التقاط الصوت بوضوح. حاول التحدث بالقرب من الميكروفون."
            }
            override fun onResults(results: Bundle?) {
                listening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                heardText = matches.firstOrNull().orEmpty()
                val matched = matches.any { it.contains(word.englishWord, ignoreCase = true) }
                onRecordPractice(word, matched)
                statusMsg = if (matched) "نطق واضح ومطابق للكلمة! أحسنت." else "سمعت: \"$heardText\" — استمع للنطق وحاول مرة أخرى."
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        r.startListening(intent)
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            permissionDenied = false
            startListening()
        } else {
            permissionDenied = true
        }
    }

    GoldProgressBar((index + 1).toFloat() / words.size.toFloat())
    AdventureCard(borderColor = GoldPrimary.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("استمع ثم انطق الكلمة:", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
            SpeakerIconButton(onClick = { onSpeak(word.englishWord) })
        }
        Spacer(Modifier.height(8.dp))
        EnglishWordText(word.englishWord, color = GoldBright)
        Text(word.arabicMeaning, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(if (listening) ErrorCoral else GoldPrimary)
                .align(Alignment.CenterHorizontally)
                .clickable {
                    val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) startListening() else permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Mic, contentDescription = "ابدأ النطق", tint = ObsidianBg, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(8.dp))
        if (permissionDenied) {
            Text("تم رفض إذن الميكروفون. يمكنك تفعيله من الإعدادات أو المتابعة بعد الاستماع.", style = MaterialTheme.typography.bodySmall, color = WarningAmber, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        if (statusMsg.isNotBlank()) {
            Text(statusMsg, style = MaterialTheme.typography.bodyMedium, color = GoldBright, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "ملاحظة: يعتمد هذا التدريب على التعرف على الكلام لمطابقة الكلمة المنطوقة، وليس تحليلاً صوتياً للفونيمات عبر خدمة مدفوعة خارجية.",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
    }

    GoldPrimaryButton(
        text = if (index < words.lastIndex) "الكلمة التالية" else "إكمال درس التحدث",
        onClick = { if (index < words.lastIndex) index++ else onFinish() },
        modifier = Modifier.fillMaxWidth()
    )
}

// 5. Writing & AI Sentence Evaluation
@Composable
private fun WritingLesson(
    words: List<VocabWord>,
    evalState: AsyncState<WritingEvaluation>,
    onSpeak: (String) -> Unit,
    onEvaluate: (String, String, String) -> Unit,
    onResetEval: () -> Unit,
    onRecordPractice: (VocabWord, Boolean) -> Unit,
    onFinish: () -> Unit
) {
    val target = words.first()
    var spelling by remember { mutableStateOf("") }
    var spellingChecked by remember { mutableStateOf(false) }
    var sentence by remember { mutableStateOf("") }

    AdventureCard {
        Text("أولاً: اكتب الكلمة الإنجليزية التي تعني «${target.arabicMeaning}»", style = MaterialTheme.typography.titleSmall, color = GoldBright)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = spelling,
                onValueChange = { spelling = it; spellingChecked = false },
                placeholder = { Text("اكتب الكلمة هنا...") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = darkFieldColors()
            )
            SpeakerIconButton(onClick = { onSpeak(target.englishWord) })
        }
        Spacer(Modifier.height(8.dp))
        GoldPrimaryButton(
            text = "تحقق من الإملاء",
            onClick = {
                spellingChecked = true
                onRecordPractice(target, spelling.trim().equals(target.englishWord.trim(), ignoreCase = true))
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (spellingChecked) {
            Spacer(Modifier.height(8.dp))
            val ok = spelling.trim().equals(target.englishWord.trim(), ignoreCase = true)
            FeedbackBanner(ok, if (ok) "إملاء صحيح 100%!" else "الإملاء الصحيح: ${target.englishWord}")
        }
    }

    AdventureCard {
        Text("ثانياً: اكتب جملة إنجليزية تستخدم فيها «${target.englishWord}»", style = MaterialTheme.typography.titleSmall, color = GoldBright)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = sentence,
            onValueChange = { sentence = it; if (evalState !is AsyncState.Idle) onResetEval() },
            placeholder = { Text("Example: I love this...") },
            modifier = Modifier.fillMaxWidth(),
            colors = darkFieldColors()
        )
        Spacer(Modifier.height(8.dp))
        GoldPrimaryButton(
            text = if (evalState is AsyncState.Loading) "جارٍ التقييم..." else "قيّم جملتي بالذكاء الاصطناعي",
            enabled = sentence.trim().length >= 5 && evalState !is AsyncState.Loading,
            onClick = { onEvaluate(target.englishWord, target.arabicMeaning, sentence.trim()) },
            modifier = Modifier.fillMaxWidth()
        )
        when (evalState) {
            is AsyncState.Loading -> CircularProgressIndicator(color = GoldPrimary, modifier = Modifier.padding(top = 8.dp))
            is AsyncState.Success -> {
                Spacer(Modifier.height(8.dp))
                FeedbackBanner(evalState.data.accepted, "الدرجة: ${evalState.data.scoreOutOf100}%\n${evalState.data.feedbackAr}\nجملة مقترحة: ${evalState.data.improvedSentence}")
            }
            is AsyncState.Error -> {
                Spacer(Modifier.height(8.dp))
                Text(evalState.message, color = ErrorCoral, style = MaterialTheme.typography.bodySmall)
            }
            AsyncState.Idle -> {}
        }
    }

    GoldPrimaryButton(
        text = "إكمال درس الكتابة",
        enabled = spellingChecked || evalState is AsyncState.Success,
        onClick = { onResetEval(); onFinish() },
        modifier = Modifier.fillMaxWidth()
    )
}

// 6. Two-Column English-Arabic Matching
@Composable
private fun MatchingLesson(words: List<VocabWord>, onSpeak: (String) -> Unit, onRecordPractice: (VocabWord, Boolean) -> Unit, onFinish: () -> Unit) {
    val subset = remember(words) { words.take(5) }
    val shuffledArabic = remember(subset) { subset.map { it.arabicMeaning }.shuffled() }
    var selectedEn by remember { mutableStateOf<VocabWord?>(null) }
    val matchedIds = remember { mutableStateListOf<String>() }
    var wrongHint by remember { mutableStateOf<String?>(null) }

    Text("طابق كل كلمة إنجليزية بمعناها العربي الصحيح:", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
    if (wrongHint != null) Text(wrongHint.orEmpty(), color = ErrorCoral, style = MaterialTheme.typography.bodySmall)

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            subset.forEach { w ->
                val done = w.id in matchedIds || w.englishWord in matchedIds
                val active = selectedEn?.englishWord == w.englishWord
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        done -> SuccessContainer
                        active -> GoldSoftContainer
                        else -> CharcoalElevated
                    },
                    border = BorderStroke(1.dp, if (done) SuccessEmerald else if (active) GoldPrimary else CharcoalStroke),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(enabled = !done) {
                        selectedEn = w
                        wrongHint = null
                        onSpeak(w.englishWord)
                    }
                ) {
                    LtrBlock {
                        Text(w.englishWord, color = TextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(14.dp))
                    }
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            shuffledArabic.forEach { ar ->
                val done = subset.any { it.arabicMeaning == ar && (it.id in matchedIds || it.englishWord in matchedIds) }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (done) SuccessContainer else CharcoalElevated,
                    border = BorderStroke(1.dp, if (done) SuccessEmerald else CharcoalStroke),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(enabled = !done && selectedEn != null) {
                        val pick = selectedEn ?: return@clickable
                        if (pick.arabicMeaning == ar) {
                            matchedIds.add(pick.id.ifBlank { pick.englishWord })
                            onRecordPractice(pick, true)
                            selectedEn = null
                            wrongHint = null
                        } else {
                            onRecordPractice(pick, false)
                            wrongHint = "ليست مطابقة! جرّب معنى آخر لكلمة ${pick.englishWord}."
                        }
                    }
                ) {
                    Text(ar, color = TextPrimary, modifier = Modifier.padding(14.dp))
                }
            }
        }
    }

    if (matchedIds.size >= subset.size) {
        GoldPrimaryButton(text = "أحسنت! إكمال درس المطابقة", onClick = onFinish, modifier = Modifier.fillMaxWidth())
    }
}

// 7. Sentence Building
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SentenceBuilderLesson(words: List<VocabWord>, onSpeak: (String) -> Unit, onRecordPractice: (VocabWord, Boolean) -> Unit, onFinish: () -> Unit) {
    val target = words.first()
    val correctSentence = remember(target) {
        target.exampleSentence.ifBlank { "I remember the word ${target.englishWord}." }.trim()
    }
    val tokens = remember(correctSentence) { correctSentence.split(Regex("\\s+")).filter { it.isNotBlank() } }
    val bank = remember(tokens) { tokens.shuffled() }
    val chosen = remember { mutableStateListOf<Int>() }
    var checked by remember { mutableStateOf(false) }

    Text("رتّب الكلمات لتكوين الجملة الإنجليزية الصحيحة:", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
    Text("المعنى/الكلمة: ${target.englishWord} — ${target.arabicMeaning}", style = MaterialTheme.typography.bodySmall, color = GoldBright)

    AdventureCard(borderColor = GoldPrimary.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
        LtrBlock {
            Text(
                if (chosen.isEmpty()) "اضغط على الكلمات بالأسفل لبناء الجملة..." else chosen.joinToString(" ") { bank[it] },
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }
    }

    LtrBlock {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            bank.forEachIndexed { idx, tok ->
                val used = idx in chosen
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (used) CharcoalStroke else CharcoalElevated,
                    border = BorderStroke(1.dp, if (used) CharcoalStroke else GoldPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(enabled = !used && !checked) { chosen.add(idx) }
                ) {
                    Text(tok, color = if (used) TextMuted else TextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CharcoalElevated,
            modifier = Modifier.height(52.dp).clip(RoundedCornerShape(14.dp)).clickable { chosen.clear(); checked = false }
        ) {
            Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Refresh, contentDescription = "إعادة", tint = TextPrimary)
                Spacer(Modifier.width(4.dp))
                Text("إعادة", color = TextPrimary)
            }
        }
        GoldPrimaryButton(
            text = "تحقق",
            enabled = chosen.size == bank.size,
            onClick = {
                val built = chosen.joinToString(" ") { bank[it] }
                val ok = built.equals(tokens.joinToString(" "), ignoreCase = true)
                onRecordPractice(target, ok)
                if (ok) onSpeak(correctSentence)
                checked = true
            },
            modifier = Modifier.weight(1f)
        )
    }

    if (checked) {
        val ok = chosen.joinToString(" ") { bank[it] }.equals(tokens.joinToString(" "), ignoreCase = true)
        FeedbackBanner(ok, if (ok) "ترتيب ممتاز!" else "الترتيب الصحيح: $correctSentence")
        GoldPrimaryButton(text = "إكمال درس بناء الجمل", onClick = onFinish, modifier = Modifier.fillMaxWidth())
    }
}

// 8. Find the Mistake
@Composable
private fun FindMistakeLesson(words: List<VocabWord>, onRecordPractice: (VocabWord, Boolean) -> Unit, onFinish: () -> Unit) {
    val target = words.first()
    val misspelled = remember(target) {
        val w = target.englishWord
        if (w.length > 3) w.substring(0, 1) + w.substring(2, 3) + w.substring(1, 2) + w.substring(3) else w + "z"
    }
    var picked by remember { mutableStateOf<Int?>(null) }
    val options = listOf(
        "استبدال «$misspelled» بـ «${target.englishWord}»",
        "حذف آخر حرف من الجملة",
        "لا يوجد خطأ في الجملة"
    )

    AdventureCard(borderColor = WarningAmber.copy(alpha = 0.5f)) {
        Text("اكتشف الخطأ الإملائي في الجملة:", style = MaterialTheme.typography.titleSmall, color = WarningAmber)
        Spacer(Modifier.height(8.dp))
        LtrBlock {
            Text("The student wrote: \"$misspelled\" in the notebook.", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
    }

    options.forEachIndexed { idx, opt ->
        val ok = idx == 0
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (picked != null && ok) SuccessContainer else if (picked == idx) ErrorContainer else CharcoalElevated,
            border = BorderStroke(1.dp, if (picked != null && ok) SuccessEmerald else CharcoalStroke),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(enabled = picked == null) {
                picked = idx
                onRecordPractice(target, ok)
            }
        ) {
            Text(opt, color = TextPrimary, modifier = Modifier.padding(14.dp))
        }
    }

    if (picked != null) {
        GoldPrimaryButton(text = "إكمال الدرس", onClick = onFinish, modifier = Modifier.fillMaxWidth())
    }
}

// 10. Interactive Mixed (Missing letters + True/False)
@Composable
private fun InteractiveMixedLesson(words: List<VocabWord>, allWords: List<VocabWord>, onRecordPractice: (VocabWord, Boolean) -> Unit, onFinish: () -> Unit) {
    val target = words.first()
    val masked = remember(target) {
        target.englishWord.mapIndexed { i, c -> if (i % 2 == 1 && c.isLetter()) '_' else c }.joinToString(" ")
    }
    var picked by remember { mutableStateOf<String?>(null) }
    val choices = remember(target, allWords) {
        val wrong = (allWords + words).map { it.englishWord }.filter { it != target.englishWord }.distinct().take(2)
        (wrong + target.englishWord).shuffled()
    }

    Text("أكمل الحروف الناقصة لاكتشاف الكلمة الصحيحة:", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
    AdventureCard {
        LtrBlock {
            Text(masked, style = MaterialTheme.typography.headlineMedium, color = GoldBright, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        Spacer(Modifier.height(6.dp))
        Text("المعنى: ${target.arabicMeaning}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.align(Alignment.CenterHorizontally))
    }

    choices.forEach { c ->
        val ok = c == target.englishWord
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (picked != null && ok) SuccessContainer else if (picked == c) ErrorContainer else CharcoalElevated,
            border = BorderStroke(1.dp, if (picked != null && ok) SuccessEmerald else CharcoalStroke),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(enabled = picked == null) {
                picked = c
                onRecordPractice(target, ok)
            }
        ) {
            LtrBlock { Text(c, color = TextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(14.dp)) }
        }
    }

    if (picked != null) {
        GoldPrimaryButton(text = "إكمال التمارين التفاعلية", onClick = onFinish, modifier = Modifier.fillMaxWidth())
    }
}

// 11. AI Teacher Mini Conversation
@Composable
private fun TeacherMiniConversationLesson(words: List<VocabWord>, onOpenTeacher: () -> Unit, onFinish: () -> Unit) {
    AdventureCard(borderColor = GoldPrimary.copy(alpha = 0.5f)) {
        Text("حوار تطبيقي مع المعلم الذكي", style = MaterialTheme.typography.titleMedium, color = GoldBright)
        Spacer(Modifier.height(8.dp))
        Text(
            "حاول استخدام هذه الكلمات في جملة أو محادثة قصيرة مع معلمك الذكي:\n${words.take(4).joinToString(" • ") { it.englishWord }}",
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
        )
        Spacer(Modifier.height(14.dp))
        GoldPrimaryButton(text = "افتح المعلم الذكي للتدرب", onClick = onOpenTeacher, modifier = Modifier.fillMaxWidth())
    }
    GoldPrimaryButton(text = "أتممت المحادثة — افتح الاختبار النهائي", onClick = onFinish, modifier = Modifier.fillMaxWidth())
}

// 12. Comprehensive Final Stage Assessment (70% pass gate!)
@Composable
private fun FinalAssessmentLesson(
    words: List<VocabWord>,
    allWords: List<VocabWord>,
    onSpeak: (String) -> Unit,
    onRecordPractice: (VocabWord, Boolean) -> Unit,
    onResult: (Boolean, Int) -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var picked by remember(index) { mutableStateOf<String?>(null) }
    val weakWords = remember { mutableStateListOf<VocabWord>() }
    var finished by remember { mutableStateOf(false) }

    if (finished) {
        val score = ((correctCount.toFloat() / words.size.toFloat()) * 100f).toInt()
        val passed = score >= WordJourneyCatalog.PASS_THRESHOLD_PERCENT
        AdventureCard(borderColor = if (passed) SuccessEmerald else ErrorCoral) {
            Text(
                if (passed) "مبروك! اجتزت الاختبار النهائي" else "تحتاج مراجعة إضافية",
                style = MaterialTheme.typography.headlineMedium,
                color = if (passed) SuccessEmerald else ErrorCoral
            )
            Spacer(Modifier.height(6.dp))
            Text("نتيجتك: $score% (المطلوب: ${WordJourneyCatalog.PASS_THRESHOLD_PERCENT}%)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            if (!passed && weakWords.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("راجع هذه الكلمات قبل إعادة المحاولة:", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
                Text(weakWords.distinctBy { it.englishWord }.joinToString(" • ") { "${it.englishWord} (${it.arabicMeaning})" }, color = TextSecondary)
            }
        }
        GoldPrimaryButton(
            text = if (passed) "فتح المرحلة التالية واستلام المكافأة" else "إعادة الاختبار",
            onClick = {
                if (passed) onResult(true, score)
                else {
                    onResult(false, score)
                    index = 0; correctCount = 0; weakWords.clear(); finished = false; picked = null
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        return
    }

    val word = words[index.coerceIn(0, words.lastIndex)]
    val options = remember(index, words, allWords) {
        val distractors = (allWords + words).map { it.arabicMeaning }.filter { it != word.arabicMeaning }.distinct().shuffled().take(3)
        (distractors + word.arabicMeaning).shuffled()
    }

    GoldProgressBar((index + 1).toFloat() / words.size.toFloat())
    Text("الاختبار النهائي • سؤال ${index + 1} من ${words.size}", style = MaterialTheme.typography.labelLarge, color = GoldBright)
    AdventureCard(borderColor = GoldPrimary) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            EnglishWordText(word.englishWord, color = TextPrimary)
            SpeakerIconButton(onClick = { onSpeak(word.englishWord) })
        }
    }
    options.forEach { opt ->
        val ok = opt == word.arabicMeaning
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (picked != null && ok) SuccessContainer else if (picked == opt) ErrorContainer else CharcoalElevated,
            border = BorderStroke(1.dp, if (picked != null && ok) SuccessEmerald else CharcoalStroke),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(enabled = picked == null) {
                picked = opt
                if (ok) correctCount++ else weakWords.add(word)
                onRecordPractice(word, ok)
            }
        ) {
            Text(opt, color = TextPrimary, modifier = Modifier.padding(14.dp))
        }
    }
    if (picked != null) {
        GoldPrimaryButton(
            text = if (index < words.lastIndex) "التالي" else "عرض النتيجة",
            onClick = { if (index < words.lastIndex) index++ else finished = true },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun SmartRevisionScreen(
    dueWords: List<VocabWord>,
    allWords: List<VocabWord>,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onRecordPractice: (VocabWord, Boolean) -> Unit,
    onComplete: (Int) -> Unit
) {
    BackHandler(onBack = onBack)
    val pool = remember(dueWords, allWords) { dueWords.ifEmpty { allWords.take(8) } }
    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        OverlayTopBar(
            title = "المراجعة الذكية المتباعدة",
            subtitle = "لا تفتح مراحل مقفلة، لكنها تقوّي ذاكرتك",
            onBack = onBack
        )
        if (pool.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("لا توجد كلمات للمراجعة حالياً.", color = TextSecondary)
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MultipleChoiceLesson(pool, allWords, mode = "MEMORY", onSpeak = onSpeak, onRecordPractice = onRecordPractice) {
                    onComplete(pool.size)
                }
            }
        }
    }
}

@Composable
private fun FeedbackBanner(correct: Boolean, explanation: String) {
    Surface(
        color = if (correct) SuccessContainer else ErrorContainer,
        border = BorderStroke(1.dp, if (correct) SuccessEmerald else ErrorCoral),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (correct) Icons.Default.CheckCircle else Icons.Default.Error,
                contentDescription = null,
                tint = if (correct) SuccessEmerald else ErrorCoral,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(explanation, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        }
    }
}
