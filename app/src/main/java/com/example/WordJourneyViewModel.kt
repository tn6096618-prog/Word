package com.example

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AchievementRecord
import com.example.data.AiRepository
import com.example.data.AppOverlay
import com.example.data.AppTab
import com.example.data.AsyncState
import com.example.data.ChestClaim
import com.example.data.CosmeticItem
import com.example.data.Curriculum
import com.example.data.DetectiveCaseData
import com.example.data.DocumentParser
import com.example.data.DraftWord
import com.example.data.EnglishVoiceOption
import com.example.data.JourneyStage
import com.example.data.ParsedDocument
import com.example.data.RadioEpisodeData
import com.example.data.StoryScene
import com.example.data.SupportTicket
import com.example.data.TeacherMessage
import com.example.data.TreasureChestSpec
import com.example.data.UploadRecord
import com.example.data.UserProfile
import com.example.data.VocabWord
import com.example.data.VoiceManager
import com.example.data.WordJourneyCatalog
import com.example.data.WordJourneyRepository
import com.example.data.WritingEvaluation
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class WordJourneyViewModel(
    private val appContext: Context,
    private val repository: WordJourneyRepository,
    private val aiRepository: AiRepository,
    val voiceManager: VoiceManager
) : ViewModel() {

    val isAdmin: Boolean = repository.isVerifiedAdmin()

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _overlay = MutableStateFlow<AppOverlay>(AppOverlay.None)
    val overlay: StateFlow<AppOverlay> = _overlay.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    private val _errorNotice = MutableStateFlow<String?>(null)
    val errorNotice: StateFlow<String?> = _errorNotice.asStateFlow()

    private val _draftWords = MutableStateFlow<List<DraftWord>>(emptyList())
    val draftWords: StateFlow<List<DraftWord>> = _draftWords.asStateFlow()

    private val _activeUploadId = MutableStateFlow("")
    private val _activeUploadName = MutableStateFlow("")
    val activeUploadName: StateFlow<String> = _activeUploadName.asStateFlow()

    private val _uploadBusy = MutableStateFlow(false)
    val uploadBusy: StateFlow<Boolean> = _uploadBusy.asStateFlow()

    private val _uploadStatusText = MutableStateFlow("")
    val uploadStatusText: StateFlow<String> = _uploadStatusText.asStateFlow()

    private val _lastFailedUri = MutableStateFlow<Uri?>(null)
    val canRetryUpload: StateFlow<Boolean> = MutableStateFlow(false).apply {
        viewModelScope.launch { _lastFailedUri.collect { value = it != null } }
    }

    // AI Teacher streaming
    private val _teacherStreamingText = MutableStateFlow<String?>(null)
    val teacherStreamingText: StateFlow<String?> = _teacherStreamingText.asStateFlow()

    private val _teacherBusy = MutableStateFlow(false)
    val teacherBusy: StateFlow<Boolean> = _teacherBusy.asStateFlow()

    private val _proactiveChallenge = MutableStateFlow<String?>(null)
    val proactiveChallenge: StateFlow<String?> = _proactiveChallenge.asStateFlow()

    // Adventures
    private val _storyState = MutableStateFlow<AsyncState<StoryScene>>(AsyncState.Idle)
    val storyState: StateFlow<AsyncState<StoryScene>> = _storyState.asStateFlow()

    private val _detectiveState = MutableStateFlow<AsyncState<DetectiveCaseData>>(AsyncState.Idle)
    val detectiveState: StateFlow<AsyncState<DetectiveCaseData>> = _detectiveState.asStateFlow()

    private val _radioState = MutableStateFlow<AsyncState<RadioEpisodeData>>(AsyncState.Idle)
    val radioState: StateFlow<AsyncState<RadioEpisodeData>> = _radioState.asStateFlow()

    private val _writingEvalState = MutableStateFlow<AsyncState<WritingEvaluation>>(AsyncState.Idle)
    val writingEvalState: StateFlow<AsyncState<WritingEvaluation>> = _writingEvalState.asStateFlow()

    private fun <T> kotlinx.coroutines.flow.Flow<T>.safeCollect(fallback: T): StateFlow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            _errorNotice.value = (firestoreError ?: error).localizedMessage ?: "تعذّر مزامنة البيانات."
            emit(fallback)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), fallback)

    val profile: StateFlow<UserProfile?> = repository.observeProfile().safeCollect(null)
    val vocab: StateFlow<List<VocabWord>> = repository.observeVocab().safeCollect(emptyList())
    val uploads: StateFlow<List<UploadRecord>> = repository.observeUploads().safeCollect(emptyList())
    val stages: StateFlow<List<JourneyStage>> = repository.observeStages().safeCollect(emptyList())
    val achievements: StateFlow<List<AchievementRecord>> = repository.observeAchievements().safeCollect(emptyList())
    val teacherMessages: StateFlow<List<TeacherMessage>> = repository.observeTeacherMessages().safeCollect(emptyList())
    val chestClaims: StateFlow<List<ChestClaim>> = repository.observeChestClaims().safeCollect(emptyList())
    val myTickets: StateFlow<List<SupportTicket>> = repository.observeMySupportTickets().safeCollect(emptyList())
    val publishedCurricula: StateFlow<List<Curriculum>> = repository.observePublishedCurricula().safeCollect(emptyList())

    val adminTickets: StateFlow<List<SupportTicket>> =
        if (isAdmin) repository.observeAllSupportTicketsForAdmin().safeCollect(emptyList())
        else MutableStateFlow(emptyList())

    val adminCurricula: StateFlow<List<Curriculum>> =
        if (isAdmin) repository.observeAllCurriculaForAdmin().safeCollect(emptyList())
        else MutableStateFlow(emptyList())

    val availableVoices: StateFlow<List<EnglishVoiceOption>> = voiceManager.availableVoices

    init {
        viewModelScope.launch {
            repository.ensureUserProfileExists()
                .onFailure { _errorNotice.value = "تعذّر تهيئة حسابك، تحقق من الاتصال." }
        }
        viewModelScope.launch {
            profile.collect { p ->
                if (p != null) {
                    voiceManager.applyPreferences(p.voiceAccent, p.voiceSpeed.toFloat(), p.voiceName)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.stop()
    }

    // --- Navigation ---
    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun openOverlay(newOverlay: AppOverlay) {
        _overlay.value = newOverlay
    }

    fun closeOverlay() {
        val current = _overlay.value
        _overlay.value = when (current) {
            is AppOverlay.LessonPlayer -> AppOverlay.StageDetail(current.stageNumber)
            else -> AppOverlay.None
        }
    }

    fun clearNotices() {
        _notice.value = null
        _errorNotice.value = null
    }

    fun speakEnglish(text: String) {
        voiceManager.speak(text)
    }

    fun wordsForStage(stageNumber: Int): List<VocabWord> =
        vocab.value.filter { it.stageNumber.toInt() == stageNumber }

    fun currentStage(): JourneyStage? {
        val list = stages.value
        return list.firstOrNull { it.unlocked && !it.assessmentPassed } ?: list.lastOrNull { it.unlocked } ?: list.firstOrNull()
    }

    fun revisionDueWords(): List<VocabWord> {
        val now = System.currentTimeMillis()
        return vocab.value.filter {
            it.masteryLevel == "NEEDS_REVISION" || (it.nextReviewAtMs in 1..now && it.masteryLevel != "MASTERED") || it.incorrectCount > it.correctCount
        }
    }

    // --- Vocabulary Upload & Extraction Pipeline ---

    fun processUploadedFile(uri: Uri) {
        viewModelScope.launch {
            _lastFailedUri.value = null
            _uploadBusy.value = true
            _uploadStatusText.value = "جارٍ رفع وقراءة الملف..."
            val fileName = withContext(Dispatchers.IO) { DocumentParser.getFileName(appContext, uri) }
            val mime = appContext.contentResolver.getType(uri).orEmpty()
            val uploadId = repository.createUploadRecord(fileName, mime, "UPLOADING").getOrElse { "" }
            _activeUploadId.value = uploadId
            _activeUploadName.value = fileName

            if (uploadId.isNotBlank()) repository.updateUploadStatus(uploadId, "PROCESSING", 0L)
            _uploadStatusText.value = "جارٍ تحليل واستخراج المفردات بالذكاء الاصطناعي..."

            val parsedResult = withContext(Dispatchers.IO) { DocumentParser.parse(appContext, uri) }
            val parsed = parsedResult.getOrElse { err ->
                val msg = err.localizedMessage ?: "فشل قراءة الملف."
                if (uploadId.isNotBlank()) repository.updateUploadStatus(uploadId, "FAILED", 0L, msg)
                _uploadBusy.value = false
                _lastFailedUri.value = uri
                _errorNotice.value = msg
                return@launch
            }

            val existingLower = vocab.value.map { it.englishWord.trim().lowercase() }.toSet()
            val extractedResult = when (parsed) {
                is ParsedDocument.TextContent -> aiRepository.extractVocabularyFromText(parsed.text, existingLower)
                is ParsedDocument.ImageContent -> aiRepository.extractVocabularyFromImage(parsed.bitmap, existingLower)
                is ParsedDocument.PdfContent -> aiRepository.extractVocabularyFromPdf(parsed.bytes, existingLower)
            }

            _uploadBusy.value = false
            extractedResult
                .onSuccess { words ->
                    _draftWords.value = words
                    if (uploadId.isNotBlank()) repository.updateUploadStatus(uploadId, "REVIEW_REQUIRED", words.size.toLong())
                    _overlay.value = AppOverlay.UploadReview
                    _notice.value = "تم استخراج ${words.size} كلمة للمراجعة قبل الحفظ."
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "تعذّر استخراج المفردات."
                    if (uploadId.isNotBlank()) repository.updateUploadStatus(uploadId, "FAILED", 0L, msg)
                    _lastFailedUri.value = uri
                    _errorNotice.value = msg
                }
        }
    }

    fun retryLastUpload() {
        val uri = _lastFailedUri.value ?: return
        processUploadedFile(uri)
    }

    fun openOptionalStarterPackReview() {
        val existingLower = vocab.value.map { it.englishWord.trim().lowercase() }.toSet()
        _activeUploadId.value = ""
        _activeUploadName.value = "باقة تجريبية اختيارية (منفصلة عن منهجك)"
        _draftWords.value = WordJourneyCatalog.optionalStarterPack.map { w ->
            val dup = w.englishWord.lowercase() in existingLower
            w.copy(duplicateFlag = dup, selected = !dup)
        }
        _overlay.value = AppOverlay.UploadReview
    }

    fun updateDraftWord(tempId: String, updater: (DraftWord) -> DraftWord) {
        _draftWords.value = _draftWords.value.map { if (it.tempId == tempId) updater(it) else it }
    }

    fun removeDraftWord(tempId: String) {
        _draftWords.value = _draftWords.value.filterNot { it.tempId == tempId }
    }

    fun addManualDraftWord(en: String, ar: String, example: String) {
        val existingLower = vocab.value.map { it.englishWord.trim().lowercase() }.toSet()
        val draft = DraftWord(
            tempId = UUID.randomUUID().toString(),
            englishWord = en.trim(),
            arabicMeaning = ar.trim(),
            exampleSentence = example.trim(),
            duplicateFlag = en.trim().lowercase() in existingLower,
            needsReview = false,
            selected = true
        )
        viewModelScope.launch {
            repository.saveApprovedVocabularyAndBuildJourney(
                draftWords = listOf(draft),
                sourceFileId = "",
                sourceFileName = "إدخال يدوي",
                starterSample = false,
                existingVocab = vocab.value,
                existingStages = stages.value
            ).onSuccess {
                _notice.value = "تمت إضافة الكلمة وتحديث رحلتك بنجاح!"
            }.onFailure { err ->
                _errorNotice.value = err.localizedMessage ?: "تعذّر حفظ الكلمة."
            }
        }
    }

    fun approveDraftWordsAndBuildJourney(starterSample: Boolean = false) {
        viewModelScope.launch {
            _uploadBusy.value = true
            val isStarter = starterSample || _activeUploadName.value.contains("تجريبية")
            repository.saveApprovedVocabularyAndBuildJourney(
                draftWords = _draftWords.value,
                sourceFileId = _activeUploadId.value,
                sourceFileName = _activeUploadName.value.ifBlank { "ملف مرفوع" },
                starterSample = isStarter,
                existingVocab = vocab.value,
                existingStages = stages.value
            ).onSuccess { count ->
                _draftWords.value = emptyList()
                _overlay.value = AppOverlay.None
                _selectedTab.value = AppTab.JOURNEY
                _notice.value = "تم حفظ $count كلمة وتنظيم رحلتك تلقائياً!"
            }.onFailure { err ->
                _errorNotice.value = err.localizedMessage ?: "تعذّر حفظ المفردات."
            }
            _uploadBusy.value = false
        }
    }

    fun editExistingWord(wordId: String, en: String, ar: String, example: String) {
        viewModelScope.launch {
            repository.updateVocabDetails(wordId, en, ar, example)
                .onSuccess { _notice.value = "تم تحديث الكلمة." }
                .onFailure { _errorNotice.value = it.localizedMessage ?: "تعذّر التحديث." }
        }
    }

    fun deleteWord(wordId: String) {
        viewModelScope.launch {
            repository.deleteVocabWord(wordId)
                .onSuccess { _notice.value = "تم حذف الكلمة." }
                .onFailure { _errorNotice.value = it.localizedMessage ?: "تعذّر الحذف." }
        }
    }

    fun importOfficialCurriculum(curriculum: Curriculum) {
        viewModelScope.launch {
            repository.importCurriculumIntoStudentJourney(curriculum, vocab.value, stages.value)
                .onSuccess { count ->
                    _notice.value = "تم استيراد $count كلمة من منهج «${curriculum.title}» إلى رحلتك!"
                    _selectedTab.value = AppTab.JOURNEY
                }
                .onFailure { _errorNotice.value = it.localizedMessage ?: "تعذّر استيراد المنهج." }
        }
    }

    // --- Lessons & Assessment Progression ---

    fun recordPractice(word: VocabWord, correct: Boolean) {
        viewModelScope.launch {
            repository.recordWordPractice(word, correct)
        }
    }

    fun completeLesson(
        stage: JourneyStage,
        lessonIndex: Int,
        assessmentPassed: Boolean? = null,
        assessmentScore: Int? = null
    ) {
        val spec = WordJourneyCatalog.mandatoryLessons.getOrNull(lessonIndex) ?: return
        viewModelScope.launch {
            repository.completeLessonAndAwardXp(
                stage = stage,
                lessonIndex = lessonIndex,
                xpAmount = spec.xpReward,
                coinsAmount = spec.coinsReward,
                assessmentPassed = assessmentPassed,
                assessmentScore = assessmentScore
            ).onSuccess { unlockedNext ->
                if (lessonIndex == 11) {
                    if (assessmentPassed == true) {
                        _notice.value = if (unlockedNext) {
                            "مبروك! اجتزت المرحلة وفُتحت المرحلة التالية تلقائياً!"
                        } else {
                            "مبروك! اجتزت اختبار المرحلة بنجاح وحصدت مكافآتك!"
                        }
                        _overlay.value = AppOverlay.None
                    }
                } else {
                    _notice.value = "أحسنت! +${spec.xpReward} XP و +${spec.coinsReward} عملة."
                    _overlay.value = AppOverlay.StageDetail(stage.stageNumber.toInt())
                }
            }.onFailure { _errorNotice.value = it.localizedMessage ?: "تعذّر حفظ التقدم." }
        }
    }

    fun completeRevisionSession(reviewedCount: Int) {
        if (reviewedCount <= 0) return
        viewModelScope.launch {
            val dayKey = WordJourneyCatalog.todayDateKey()
            repository.awardBonusXp(
                eventKey = "rev_${dayKey}_${reviewedCount}_${System.currentTimeMillis() / 10000}",
                xp = (reviewedCount * 8L).coerceAtMost(80L),
                coins = (reviewedCount * 4L).coerceAtMost(40L),
                reason = "جلسة مراجعة ذكية ($reviewedCount كلمة)",
                category = "revision"
            )
            _notice.value = "رائع! أنهيت مراجعة $reviewedCount كلمة."
            _overlay.value = AppOverlay.None
        }
    }

    // --- AI Teacher ---

    fun sendTeacherMessage(message: String) {
        val clean = message.trim()
        if (clean.isEmpty() || _teacherBusy.value) return
        viewModelScope.launch {
            _teacherBusy.value = true
            _teacherStreamingText.value = ""
            val historySnapshot = teacherMessages.value
            repository.saveTeacherMessage("USER", clean)
            val stage = currentStage()
            val stageWords = stage?.let { wordsForStage(it.stageNumber.toInt()) } ?: vocab.value.take(10)
            val weakWords = revisionDueWords()
            val p = profile.value ?: UserProfile()

            aiRepository.sendTeacherChatStreaming(
                profile = p,
                currentStageTitle = stage?.titleAr ?: "بداية الرحلة",
                stageWords = stageWords,
                weakWords = weakWords,
                recentHistory = historySnapshot,
                userMessage = clean,
                onStreamingText = { partial -> _teacherStreamingText.value = partial }
            ).onSuccess { fullReply ->
                _teacherStreamingText.value = null
                repository.saveTeacherMessage("AI", fullReply)
                repository.awardBonusXp(
                    eventKey = "chat_${WordJourneyCatalog.todayDateKey()}_${historySnapshot.size / 4}",
                    xp = 15L,
                    coins = 8L,
                    reason = "محادثة تعليمية مع المعلم الذكي",
                    category = "teacher"
                )
            }.onFailure { err ->
                _teacherStreamingText.value = null
                _errorNotice.value = err.localizedMessage ?: "المعلم الذكي غير متاح مؤقتاً."
            }
            _teacherBusy.value = false
        }
    }

    fun requestProactiveChallenge() {
        viewModelScope.launch {
            _teacherBusy.value = true
            val stageWords = currentStage()?.let { wordsForStage(it.stageNumber.toInt()) } ?: vocab.value
            aiRepository.generateProactiveChallenge(stageWords, revisionDueWords())
                .onSuccess { challenge ->
                    _proactiveChallenge.value = challenge
                }
                .onFailure { err ->
                    _errorNotice.value = err.localizedMessage ?: "تعذّر توليد التحدي الآن."
                }
            _teacherBusy.value = false
        }
    }

    fun evaluateWriting(targetWord: String, meaningAr: String, sentence: String) {
        viewModelScope.launch {
            _writingEvalState.value = AsyncState.Loading
            aiRepository.evaluateWritingSentence(targetWord, meaningAr, sentence)
                .onSuccess { _writingEvalState.value = AsyncState.Success(it) }
                .onFailure { _writingEvalState.value = AsyncState.Error(it.localizedMessage ?: "تعذّر تقييم الجملة.") }
        }
    }

    fun resetWritingEval() {
        _writingEvalState.value = AsyncState.Idle
    }

    // --- Adventures: Story, Detective, Radio ---

    fun launchStoryMode(stageNumber: Int) {
        _overlay.value = AppOverlay.StoryMode(stageNumber)
        _storyState.value = AsyncState.Loading
        viewModelScope.launch {
            val words = wordsForStage(stageNumber).ifEmpty { vocab.value.take(6) }
            if (words.isEmpty()) {
                _storyState.value = AsyncState.Error("أضف مفردات أولاً لتبدأ قصة مخصصة من كلماتك.")
                return@launch
            }
            val title = stages.value.firstOrNull { it.stageNumber.toInt() == stageNumber }?.titleAr ?: "المغامرة"
            aiRepository.generateInteractiveStory(title, words)
                .onSuccess { _storyState.value = AsyncState.Success(it) }
                .onFailure { _storyState.value = AsyncState.Error(it.localizedMessage ?: "تعذّر توليد القصة.") }
        }
    }

    fun rewardStoryCompletion() {
        viewModelScope.launch {
            repository.awardBonusXp("story_${System.currentTimeMillis() / 60000}", 40, 20, "إكمال قصة تفاعلية", "story")
            _notice.value = "ممتاز! +40 XP و +20 عملة من القصة التفاعلية."
        }
    }

    fun launchDetectiveMode(stageNumber: Int) {
        _overlay.value = AppOverlay.DetectiveMode(stageNumber)
        _detectiveState.value = AsyncState.Loading
        viewModelScope.launch {
            val words = wordsForStage(stageNumber).ifEmpty { vocab.value.take(6) }
            if (words.isEmpty()) {
                _detectiveState.value = AsyncState.Error("أضف مفردات أولاً لبدء مهمة المحقق.")
                return@launch
            }
            aiRepository.generateDetectiveMission(words)
                .onSuccess { _detectiveState.value = AsyncState.Success(it) }
                .onFailure { _detectiveState.value = AsyncState.Error(it.localizedMessage ?: "تعذّر تجهيز القضية.") }
        }
    }

    fun rewardDetectiveCompletion() {
        viewModelScope.launch {
            repository.awardBonusXp("det_${System.currentTimeMillis() / 60000}", 45, 25, "حل مهمة محقق", "detective")
            _notice.value = "عبقري! حللت القضية وكسبت +45 XP."
        }
    }

    fun launchRadioMode(stageNumber: Int) {
        _overlay.value = AppOverlay.RadioMode(stageNumber)
        _radioState.value = AsyncState.Loading
        viewModelScope.launch {
            val words = wordsForStage(stageNumber).ifEmpty { vocab.value.take(6) }
            if (words.isEmpty()) {
                _radioState.value = AsyncState.Error("أضف مفردات أولاً لتشغيل راديو Word Journey.")
                return@launch
            }
            val title = stages.value.firstOrNull { it.stageNumber.toInt() == stageNumber }?.titleAr ?: "الحلقة الأولى"
            aiRepository.generateRadioEpisode(title, words)
                .onSuccess { _radioState.value = AsyncState.Success(it) }
                .onFailure { _radioState.value = AsyncState.Error(it.localizedMessage ?: "تعذّر إنشاء الحلقة الصوتية.") }
        }
    }

    fun rewardRadioCompletion() {
        viewModelScope.launch {
            repository.awardBonusXp("radio_${System.currentTimeMillis() / 60000}", 35, 18, "إكمال حلقة راديو", "radio")
            _notice.value = "رائع! أنهيت حلقة الراديو وكسبت +35 XP."
        }
    }

    // --- Gamification & Profile ---

    fun claimChest(chest: TreasureChestSpec) {
        viewModelScope.launch {
            repository.claimChest(chest)
                .onSuccess { _notice.value = "فتحت «${chest.titleAr}»: +${chest.coins} عملة و +${chest.xp} XP!" }
                .onFailure { _errorNotice.value = it.localizedMessage ?: "تعذّر فتح الصندوق." }
        }
    }

    fun buyOrEquipCosmetic(item: CosmeticItem) {
        val p = profile.value ?: return
        viewModelScope.launch {
            repository.buyOrEquipCosmetic(p, item)
                .onSuccess { _notice.value = "تم تجهيز «${item.nameAr}»!" }
                .onFailure { _errorNotice.value = it.localizedMessage ?: "تعذّر شراء العنصر." }
        }
    }

    fun saveDisplayName(name: String) {
        viewModelScope.launch {
            repository.updateDisplayName(name)
                .onSuccess { _notice.value = "تم تحديث اسمك بنجاح." }
                .onFailure { _errorNotice.value = it.localizedMessage ?: "تعذّر تحديث الاسم." }
        }
    }

    fun saveVoicePrefs(accent: String, speed: Float, voiceName: String) {
        voiceManager.applyPreferences(accent, speed, voiceName)
        viewModelScope.launch {
            repository.updateVoicePreferences(accent, speed.toDouble(), voiceName)
                .onSuccess { _notice.value = "تم حفظ إعدادات الصوت الطبيعي." }
                .onFailure { _errorNotice.value = it.localizedMessage ?: "تعذّر حفظ إعدادات الصوت." }
        }
    }

    // --- Support & Admin ---

    fun submitTicket(subject: String, message: String) {
        val studentName = profile.value?.displayName ?: repository.currentDisplayName()
        viewModelScope.launch {
            repository.submitSupportTicket(studentName, subject, message)
                .onSuccess { _notice.value = "تم إرسال رسالتك إلى فريق الدعم بنجاح." }
                .onFailure { _errorNotice.value = it.localizedMessage ?: "تعذّر إرسال الرسالة." }
        }
    }

    fun adminReplyTicket(ticketId: String, reply: String, resolve: Boolean) {
        viewModelScope.launch {
            repository.replySupportTicket(ticketId, reply, resolve)
                .onSuccess { _notice.value = "تم إرسال الرد للطالب." }
                .onFailure { _errorNotice.value = it.localizedMessage ?: "تعذّر إرسال الرد." }
        }
    }

    fun adminCreateCurriculum(title: String, desc: String, publish: Boolean) {
        viewModelScope.launch {
            repository.createCurriculum(title, desc, publish)
                .onSuccess { _notice.value = "تم إنشاء المنهج الجديد." }
                .onFailure { _errorNotice.value = it.localizedMessage ?: "تعذّر إنشاء المنهج." }
        }
    }

    fun adminToggleCurriculum(curriculum: Curriculum) {
        viewModelScope.launch {
            repository.toggleCurriculumPublished(curriculum)
                .onSuccess { _notice.value = if (curriculum.published) "تم إلغاء النشر." else "تم نشر المنهج للطلاب!" }
                .onFailure { _errorNotice.value = it.localizedMessage ?: "تعذّر تحديث الحالة." }
        }
    }

    fun adminAddCurriculumWord(curriculumId: String, en: String, ar: String, example: String) {
        viewModelScope.launch {
            repository.addWordToCurriculum(curriculumId, en, ar, example)
                .onSuccess { _notice.value = "تمت إضافة الكلمة للمنهج." }
                .onFailure { _errorNotice.value = it.localizedMessage ?: "تعذّر الإضافة." }
        }
    }

    fun adminDeleteCurriculum(curriculumId: String) {
        viewModelScope.launch {
            repository.deleteCurriculum(curriculumId)
                .onSuccess { _notice.value = "تم حذف المنهج." }
                .onFailure { _errorNotice.value = it.localizedMessage ?: "تعذّر الحذف." }
        }
    }
}
