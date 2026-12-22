package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class WordJourneyRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول أولاً بحساب Google.")

    fun currentEmail(): String = auth.currentUser?.email.orEmpty()
    fun currentDisplayName(): String = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "مغامر جديد"
    fun isVerifiedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(WordJourneyCatalog.ADMIN_EMAIL, ignoreCase = true)
    }

    private fun <T> safeSnapshotFlow(
        uid: String,
        path: String,
        source: Flow<T>
    ): Flow<T> = source.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.LIST, path)
        }
        throw error
    }

    // --- Profile ---

    suspend fun ensureUserProfileExists(): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            val today = WordJourneyCatalog.todayDateKey()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to currentDisplayName().take(80),
                    "email" to currentEmail().take(160),
                    "avatarIndex" to 0L,
                    "xp" to 0L,
                    "level" to 1L,
                    "coins" to 60L,
                    "streak" to 1L,
                    "longestStreak" to 1L,
                    "lastActiveDate" to today,
                    "streakFreezes" to 1L,
                    "voiceAccent" to "en-US",
                    "voiceSpeed" to 0.95,
                    "voiceName" to "",
                    "equippedHair" to "hair_default",
                    "equippedOutfit" to "outfit_explorer",
                    "equippedAccessory" to "acc_none",
                    "equippedAura" to "aura_none",
                    "unlockedItems" to listOf("hair_default", "outfit_explorer", "acc_none", "aura_none"),
                    "detectiveSolved" to 0L,
                    "storiesCompleted" to 0L,
                    "radioCompleted" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                // Daily streak check (gentle streak freeze recovery)
                val lastDate = snap.getString("lastActiveDate").orEmpty()
                if (lastDate != today) {
                    val currentStreak = snap.getLong("streak") ?: 1L
                    val longest = snap.getLong("longestStreak") ?: currentStreak
                    val freezes = snap.getLong("streakFreezes") ?: 0L
                    val daysGap = computeDaysGap(lastDate, today)
                    val (newStreak, newFreezes) = when {
                        daysGap == 1L -> (currentStreak + 1L) to freezes
                        daysGap == 2L && freezes > 0L -> (currentStreak + 1L) to (freezes - 1L)
                        daysGap <= 0L -> currentStreak to freezes
                        else -> 1L to freezes
                    }
                    ref.update(
                        mapOf(
                            "streak" to newStreak,
                            "longestStreak" to maxOf(longest, newStreak),
                            "streakFreezes" to newFreezes,
                            "lastActiveDate" to today,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun computeDaysGap(oldKey: String, newKey: String): Long {
        if (oldKey.isBlank()) return 1L
        return try {
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val d1 = sdf.parse(oldKey)?.time ?: return 1L
            val d2 = sdf.parse(newKey)?.time ?: return 1L
            ((d2 - d1) / (1000L * 60L * 60L * 24L)).coerceAtLeast(0L)
        } catch (_: Exception) {
            1L
        }
    }

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("users").document(uid).snapshots().map {
                    it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            )
        )
    }

    fun observeVocab(): Flow<List<VocabWord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/vocab"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("users").document(uid).collection("vocab")
                    .snapshots().map { snap ->
                        snap.toObjects(VocabWord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedWith(compareBy<VocabWord> { it.stageNumber }.thenBy { it.englishWord.lowercase() })
                    }
            )
        )
    }

    fun observeUploads(): Flow<List<UploadRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/uploads"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("users").document(uid).collection("uploads")
                    .snapshots().map { snap ->
                        snap.toObjects(UploadRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    }
            )
        )
    }

    fun observeStages(): Flow<List<JourneyStage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/stages"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("users").document(uid).collection("stages")
                    .snapshots().map { snap ->
                        snap.toObjects(JourneyStage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.stageNumber }
                    }
            )
        )
    }

    fun observeAchievements(): Flow<List<AchievementRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/achievements"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("users").document(uid).collection("achievements")
                    .snapshots().map { snap ->
                        snap.toObjects(AchievementRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    }
            )
        )
    }

    fun observeTeacherMessages(): Flow<List<TeacherMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/teacherMessages"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("users").document(uid).collection("teacherMessages")
                    .orderBy("createdAt", Query.Direction.ASCENDING)
                    .limitToLast(60)
                    .snapshots().map { snap ->
                        snap.toObjects(TeacherMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
            )
        )
    }

    fun observeChestClaims(): Flow<List<ChestClaim>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/chestClaims"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("users").document(uid).collection("chestClaims")
                    .snapshots().map { snap ->
                        snap.toObjects(ChestClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
            )
        )
    }

    fun observeMySupportTickets(): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        val path = "supportTickets"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("supportTickets")
                    .whereEqualTo("userId", uid)
                    .snapshots().map { snap ->
                        snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    }
            )
        )
    }

    fun observeAllSupportTicketsForAdmin(): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        val path = "supportTickets"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("supportTickets")
                    .snapshots().map { snap ->
                        snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    }
            )
        )
    }

    fun observePublishedCurricula(): Flow<List<Curriculum>> = flow {
        val uid = requireUserId()
        val path = "curricula"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("curricula")
                    .whereEqualTo("published", true)
                    .snapshots().map { snap ->
                        snap.toObjects(Curriculum::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    }
            )
        )
    }

    fun observeAllCurriculaForAdmin(): Flow<List<Curriculum>> = flow {
        val uid = requireUserId()
        val path = "curricula"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("curricula")
                    .snapshots().map { snap ->
                        snap.toObjects(Curriculum::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    }
            )
        )
    }

    // --- Uploads & Automatic Journey Generation ---

    suspend fun createUploadRecord(fileName: String, mimeType: String, status: String): Result<String> {
        var path = "users/unknown/uploads"
        return try {
            val uid = requireUserId()
            val id = "up_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = db.collection("users").document(uid).collection("uploads").document(id)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "fileName" to fileName.take(200).ifBlank { "file" },
                    "mimeType" to mimeType.take(120),
                    "status" to status,
                    "wordCount" to 0L,
                    "errorMessage" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUploadStatus(uploadId: String, status: String, wordCount: Long, errorMessage: String = ""): Result<Unit> {
        var path = "users/unknown/uploads/$uploadId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("uploads").document(uploadId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to status,
                    "wordCount" to wordCount.coerceAtLeast(0L),
                    "errorMessage" to errorMessage.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Saves approved vocabulary words AND automatically organizes them into sequential stages
     * where Stage 1 is unlocked and all future stages stay locked until the previous stage assessment passes.
     */
    suspend fun saveApprovedVocabularyAndBuildJourney(
        draftWords: List<DraftWord>,
        sourceFileId: String,
        sourceFileName: String,
        starterSample: Boolean,
        existingVocab: List<VocabWord>,
        existingStages: List<JourneyStage>
    ): Result<Int> {
        var path = "users/unknown/vocab"
        return try {
            val uid = requireUserId()
            val selected = draftWords.filter { it.selected && it.englishWord.isNotBlank() && it.arabicMeaning.isNotBlank() }
            if (selected.isEmpty()) return Result.failure(IllegalArgumentException("اختر كلمة واحدة على الأقل مع معناها العربي."))

            val existingLower = existingVocab.map { it.englishWord.trim().lowercase() }.toSet()
            val uniqueToSave = selected.filter { it.englishWord.trim().lowercase() !in existingLower }
                .distinctBy { it.englishWord.trim().lowercase() }

            if (uniqueToSave.isEmpty()) {
                return Result.failure(IllegalStateException("جميع الكلمات المختارة مضافة مسبقاً في مفرداتك."))
            }

            // Compute next stage assignment keeping balanced groups of WORDS_PER_STAGE
            val mutableStageMap = existingStages.associateBy { it.stageNumber.toInt() }.toMutableMap()
            var currentStageNum = if (existingStages.isEmpty()) 1 else existingStages.maxOf { it.stageNumber.toInt() }
            val stageWordIds = existingStages.associate {
                it.stageNumber.toInt() to it.wordIds.toMutableList()
            }.toMutableMap()

            val nowMs = System.currentTimeMillis()
            val userDoc = db.collection("users").document(uid)
            val createdWordEntries = mutableListOf<Pair<String, Int>>()

            // Write vocab in batches of 150 max
            uniqueToSave.chunked(100).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { dw ->
                    val existingIds = stageWordIds.getOrPut(currentStageNum) { mutableListOf() }
                    if (existingIds.size >= WordJourneyCatalog.WORDS_PER_STAGE) {
                        currentStageNum++
                        stageWordIds.getOrPut(currentStageNum) { mutableListOf() }
                    }
                    val wordId = "w_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                    val ref = userDoc.collection("vocab").document(wordId)
                    path = ref.path
                    batch.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "englishWord" to dw.englishWord.trim().take(100),
                            "arabicMeaning" to dw.arabicMeaning.trim().take(200),
                            "additionalMeaning" to dw.additionalMeaning.trim().take(200),
                            "exampleSentence" to dw.exampleSentence.trim().take(380),
                            "pronunciationHint" to dw.pronunciationHint.trim().take(120),
                            "sourceFileId" to sourceFileId.take(128),
                            "sourceFileName" to sourceFileName.take(200),
                            "stageNumber" to currentStageNum.toLong(),
                            "starterSample" to starterSample,
                            "correctCount" to 0L,
                            "incorrectCount" to 0L,
                            "masteryLevel" to "NEW",
                            "nextReviewAtMs" to nowMs,
                            "lastReviewedAtMs" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    stageWordIds.getOrPut(currentStageNum) { mutableListOf() }.add(wordId)
                    createdWordEntries.add(wordId to currentStageNum)
                }
                batch.commit().await()
            }

            // Update or create stage documents (ONLY Stage 1 unlocked initially; future unlock only via passing assessment!)
            val stageBatch = db.batch()
            stageWordIds.entries.sortedBy { it.key }.forEach { (stageNum, wordIds) ->
                val stageId = "stage_$stageNum"
                val ref = userDoc.collection("stages").document(stageId)
                val existing = mutableStageMap[stageNum]
                if (existing == null) {
                    val worldKey = WordJourneyCatalog.worldKeyForStage(stageNum)
                    val worldName = WordJourneyCatalog.worldFor(worldKey).nameAr
                    val prevPassed = mutableStageMap[stageNum - 1]?.assessmentPassed ?: false
                    stageBatch.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "stageNumber" to stageNum.toLong(),
                            "titleAr" to "المرحلة $stageNum: $worldName",
                            "worldKey" to worldKey,
                            "wordIds" to wordIds.take(50),
                            "completedLessons" to emptyList<Long>(),
                            "assessmentPassed" to false,
                            "assessmentScore" to 0L,
                            "unlocked" to (stageNum == 1 || prevPassed),
                            "rewardClaimed" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    stageBatch.update(
                        ref,
                        mapOf(
                            "wordIds" to wordIds.take(50),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            stageBatch.commit().await()

            if (sourceFileId.isNotBlank()) {
                updateUploadStatus(sourceFileId, "COMPLETED", uniqueToSave.size.toLong())
            }
            Result.success(uniqueToSave.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVocabWord(wordId: String): Result<Unit> {
        var path = "users/unknown/vocab/$wordId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("vocab").document(wordId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVocabDetails(wordId: String, en: String, ar: String, example: String): Result<Unit> {
        var path = "users/unknown/vocab/$wordId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("vocab").document(wordId)
            path = ref.path
            ref.update(
                mapOf(
                    "englishWord" to en.trim().take(100),
                    "arabicMeaning" to ar.trim().take(200),
                    "exampleSentence" to example.trim().take(380),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Spaced Repetition mastery tracking + Forgetting Detection.
     */
    suspend fun recordWordPractice(word: VocabWord, correct: Boolean): Result<Unit> {
        var path = "users/unknown/vocab/${word.id}"
        return try {
            val uid = requireUserId()
            if (word.id.isBlank()) return Result.success(Unit)
            val ref = db.collection("users").document(uid).collection("vocab").document(word.id)
            path = ref.path
            val newCorrect = word.correctCount + if (correct) 1L else 0L
            val newIncorrect = word.incorrectCount + if (correct) 0L else 1L
            val nowMs = System.currentTimeMillis()
            val dayMs = 24L * 60L * 60L * 1000L

            val (newMastery, nextIntervalMs) = if (!correct) {
                // Forgetting detection: return word to revision immediately
                "NEEDS_REVISION" to (4L * 60L * 60L * 1000L)
            } else {
                when {
                    newCorrect >= 4L && newCorrect >= newIncorrect * 2L -> "MASTERED" to (7L * dayMs)
                    newCorrect >= 2L -> "LEARNING" to (2L * dayMs)
                    else -> "LEARNING" to dayMs
                }
            }

            ref.update(
                mapOf(
                    "correctCount" to newCorrect,
                    "incorrectCount" to newIncorrect,
                    "masteryLevel" to newMastery,
                    "nextReviewAtMs" to (nowMs + nextIntervalMs),
                    "lastReviewedAtMs" to nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Sequential Lesson Completion & Stage Assessment Locking ---

    suspend fun completeLessonAndAwardXp(
        stage: JourneyStage,
        lessonIndex: Int,
        xpAmount: Long,
        coinsAmount: Long,
        assessmentPassed: Boolean? = null,
        assessmentScore: Int? = null
    ): Result<Boolean> {
        var path = "users/unknown/stages/${stage.id}"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val stageRef = userDoc.collection("stages").document("stage_${stage.stageNumber}")
            path = stageRef.path

            val alreadyCompleted = stage.completedLessons.contains(lessonIndex.toLong())
            val newLessons = (stage.completedLessons + lessonIndex.toLong()).distinct().sorted()
            val isAssessment = lessonIndex == 11
            val didPass = assessmentPassed == true

            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!isAssessment || didPass) {
                updates["completedLessons"] = newLessons
            }
            if (isAssessment && assessmentScore != null) {
                updates["assessmentScore"] = maxOf(stage.assessmentScore, assessmentScore.toLong())
            }
            if (isAssessment && didPass) {
                updates["assessmentPassed"] = true
                updates["rewardClaimed"] = true
            }
            stageRef.update(updates).await()

            var unlockedNext = false
            // Unlock next stage ONLY when assessment passed!
            if (isAssessment && didPass) {
                val nextStageNum = stage.stageNumber + 1L
                val nextRef = userDoc.collection("stages").document("stage_$nextStageNum")
                val nextSnap = nextRef.get().await()
                if (nextSnap.exists() && nextSnap.getBoolean("unlocked") != true) {
                    nextRef.update(
                        mapOf(
                            "unlocked" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    unlockedNext = true
                }
                unlockAchievementIfNew(uid, "stage_${stage.stageNumber}_done", "بطل المرحلة ${stage.stageNumber}", "أنهيت المرحلة واجتزت اختبارها بنجاح", "trophy")
            }

            // Deterministic XP event ID prevents duplicate claims for the same lesson
            val eventId = "ev_s${stage.stageNumber}_l$lessonIndex"
            if (!alreadyCompleted && (!isAssessment || didPass)) {
                awardXpInternal(uid, eventId, xpAmount, coinsAmount, "إكمال درس: ${WordJourneyCatalog.mandatoryLessons[lessonIndex].titleAr}", "lesson")
                unlockAchievementIfNew(uid, "first_lesson", "الخطوة الأولى", "أكملت أول درس في رحلتك", "star")
                if (lessonIndex == 3) {
                    unlockAchievementIfNew(uid, "pronunciation_progress", "صوت واثق", "أكملت تدريب النطق والتحدث", "mic")
                }
                if (isAssessment && (assessmentScore ?: 0) == 100) {
                    unlockAchievementIfNew(uid, "perfect_assessment", "العلامة الكاملة", "حصلت على 100% في اختبار المرحلة", "award")
                }
            } else if (isAssessment && didPass && !stage.rewardClaimed) {
                awardXpInternal(uid, eventId, xpAmount, coinsAmount, "اجتياز اختبار المرحلة ${stage.stageNumber}", "assessment")
            }

            Result.success(unlockedNext)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun awardBonusXp(eventKey: String, xp: Long, coins: Long, reason: String, category: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            awardXpInternal(uid, eventKey, xp, coins, reason, category)
            if (category == "detective") {
                db.collection("users").document(uid).update(
                    mapOf("detectiveSolved" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                unlockAchievementIfNew(uid, "detective_expert", "محقق الكلمات", "حللت لغزاً في مهمات المحقق", "search")
            } else if (category == "story") {
                db.collection("users").document(uid).update(
                    mapOf("storiesCompleted" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else if (category == "radio") {
                db.collection("users").document(uid).update(
                    mapOf("radioCompleted" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                unlockAchievementIfNew(uid, "listening_expert", "مستمع متميّز", "أنهيت حلقة من راديو Word Journey", "headphones")
            } else if (category == "revision") {
                unlockAchievementIfNew(uid, "revision_champ", "بطل المراجعة", "أتممت جلسة مراجعة ذكية", "psychology")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/xp")
            Result.failure(e)
        }
    }

    private suspend fun awardXpInternal(uid: String, eventId: String, xp: Long, coins: Long, reason: String, category: String) {
        val safeId = eventId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
        val userDoc = db.collection("users").document(uid)
        val eventRef = userDoc.collection("xpEvents").document(safeId)
        val eventSnap = eventRef.get().await()
        if (eventSnap.exists()) return // Prevent duplicate transactions!

        val profileSnap = userDoc.get().await()
        val curXp = profileSnap.getLong("xp") ?: 0L
        val curCoins = profileSnap.getLong("coins") ?: 0L
        val newXp = (curXp + xp.coerceIn(0L, 2000L))
        val newCoins = (curCoins + coins.coerceIn(0L, 2000L))
        val newLevel = WordJourneyCatalog.levelFromXp(newXp)

        val batch = db.batch()
        batch.set(
            eventRef,
            mapOf(
                "userId" to uid,
                "amount" to xp.coerceIn(0L, 2000L),
                "coinsAmount" to coins.coerceIn(0L, 2000L),
                "reason" to reason.take(200),
                "category" to category.take(60),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            userDoc,
            mapOf(
                "xp" to newXp,
                "level" to newLevel,
                "coins" to newCoins,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    private suspend fun unlockAchievementIfNew(uid: String, id: String, titleAr: String, descAr: String, iconKey: String) {
        val ref = db.collection("users").document(uid).collection("achievements").document(id)
        if (!ref.get().await().exists()) {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "titleAr" to titleAr.take(100),
                    "descriptionAr" to descAr.take(300),
                    "iconKey" to iconKey.take(60),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun claimChest(chest: TreasureChestSpec): Result<Unit> {
        var path = "users/unknown/chestClaims/${chest.id}"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val claimRef = userDoc.collection("chestClaims").document(chest.id)
            path = claimRef.path
            if (claimRef.get().await().exists()) return Result.success(Unit)
            val profileSnap = userDoc.get().await()
            val newXp = (profileSnap.getLong("xp") ?: 0L) + chest.xp
            val newCoins = (profileSnap.getLong("coins") ?: 0L) + chest.coins
            val batch = db.batch()
            batch.set(
                claimRef,
                mapOf(
                    "userId" to uid,
                    "chestType" to chest.titleAr.take(80),
                    "coinsAwarded" to chest.coins,
                    "xpAwarded" to chest.xp,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc,
                mapOf(
                    "xp" to newXp,
                    "level" to WordJourneyCatalog.levelFromXp(newXp),
                    "coins" to newCoins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Profile, Character Shop & Voice Preferences ---

    suspend fun updateDisplayName(name: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val clean = name.trim().take(80)
            require(clean.isNotEmpty()) { "الاسم لا يمكن أن يكون فارغاً." }
            db.collection("users").document(uid).update(
                mapOf("displayName" to clean, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/displayName")
            Result.failure(e)
        }
    }

    suspend fun updateVoicePreferences(accent: String, speed: Double, voiceName: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val safeAccent = if (accent == "en-GB") "en-GB" else "en-US"
            db.collection("users").document(uid).update(
                mapOf(
                    "voiceAccent" to safeAccent,
                    "voiceSpeed" to speed.coerceIn(0.5, 2.0),
                    "voiceName" to voiceName.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/voice")
            Result.failure(e)
        }
    }

    suspend fun buyOrEquipCosmetic(profile: UserProfile, item: CosmeticItem): Result<Unit> {
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val alreadyOwned = profile.unlockedItems.contains(item.id)
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!alreadyOwned) {
                if (profile.coins < item.costCoins) {
                    return Result.failure(IllegalStateException("عملاتك الحالية غير كافية. أكمل دروساً إضافية لربح العملات."))
                }
                updates["coins"] = profile.coins - item.costCoins
                updates["unlockedItems"] = (profile.unlockedItems + item.id).distinct().take(100)
            }
            when (item.category) {
                "hair" -> updates["equippedHair"] = item.id
                "outfit" -> updates["equippedOutfit"] = item.id
                "accessory" -> updates["equippedAccessory"] = item.id
                "aura" -> updates["equippedAura"] = item.id
            }
            userDoc.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/cosmetics")
            Result.failure(e)
        }
    }

    // --- AI Teacher Messages ---

    suspend fun saveTeacherMessage(sender: String, text: String, englishSnippet: String = "", challengeTag: String = ""): Result<Unit> {
        return try {
            val uid = requireUserId()
            val id = "m_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
            db.collection("users").document(uid).collection("teacherMessages").document(id).set(
                mapOf(
                    "userId" to uid,
                    "sender" to if (sender == "AI") "AI" else "USER",
                    "text" to text.take(5800).ifBlank { "..." },
                    "englishSnippet" to englishSnippet.take(900),
                    "challengeTag" to challengeTag.take(80),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/teacherMessages")
            Result.failure(e)
        }
    }

    // --- Support Tickets ---

    suspend fun submitSupportTicket(studentName: String, subject: String, message: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanSubj = subject.trim().take(120)
            val cleanMsg = message.trim().take(2000)
            require(cleanSubj.length >= 2) { "اكتب عنواناً مختصراً للمشكلة." }
            require(cleanMsg.length >= 4) { "اكتب وصفاً أوضح للمشكلة." }
            val id = "t_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            db.collection("supportTickets").document(id).set(
                mapOf(
                    "userId" to uid,
                    "studentName" to studentName.trim().take(100).ifBlank { "طالب" },
                    "subject" to cleanSubj,
                    "message" to cleanMsg,
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "supportTickets")
            Result.failure(e)
        }
    }

    suspend fun replySupportTicket(ticketId: String, reply: String, resolve: Boolean): Result<Unit> {
        return try {
            requireUserId()
            db.collection("supportTickets").document(ticketId).update(
                mapOf(
                    "status" to if (resolve) "RESOLVED" else "REPLIED",
                    "adminReply" to reply.trim().take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "supportTickets/$ticketId")
            Result.failure(e)
        }
    }

    // --- Admin Curricula ---

    suspend fun createCurriculum(title: String, description: String, published: Boolean): Result<String> {
        return try {
            val uid = requireUserId()
            val id = "curr_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            db.collection("curricula").document(id).set(
                mapOf(
                    "title" to title.trim().take(120),
                    "description" to description.trim().take(500),
                    "published" to published,
                    "wordsCount" to 0L,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "curricula")
            Result.failure(e)
        }
    }

    suspend fun toggleCurriculumPublished(curriculum: Curriculum): Result<Unit> {
        return try {
            requireUserId()
            db.collection("curricula").document(curriculum.id).update(
                mapOf(
                    "published" to !curriculum.published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "curricula/${curriculum.id}")
            Result.failure(e)
        }
    }

    suspend fun addWordToCurriculum(curriculumId: String, en: String, ar: String, example: String): Result<Unit> {
        return try {
            requireUserId()
            val wordId = "cw_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val currRef = db.collection("curricula").document(curriculumId)
            val batch = db.batch()
            batch.set(
                currRef.collection("words").document(wordId),
                mapOf(
                    "englishWord" to en.trim().take(100),
                    "arabicMeaning" to ar.trim().take(200),
                    "exampleSentence" to example.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                currRef,
                mapOf(
                    "wordsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "curricula/$curriculumId/words")
            Result.failure(e)
        }
    }

    suspend fun importCurriculumIntoStudentJourney(curriculum: Curriculum, existingVocab: List<VocabWord>, existingStages: List<JourneyStage>): Result<Int> {
        return try {
            requireUserId()
            val snap = db.collection("curricula").document(curriculum.id).collection("words").get().await()
            val drafts = snap.documents.mapNotNull { doc ->
                val en = doc.getString("englishWord").orEmpty()
                val ar = doc.getString("arabicMeaning").orEmpty()
                if (en.isBlank() || ar.isBlank()) null
                else DraftWord(
                    tempId = doc.id,
                    englishWord = en,
                    arabicMeaning = ar,
                    exampleSentence = doc.getString("exampleSentence").orEmpty(),
                    pronunciationHint = doc.getString("pronunciationHint").orEmpty(),
                    selected = true
                )
            }
            if (drafts.isEmpty()) return Result.failure(IllegalStateException("لا توجد كلمات منشورة داخل هذا المنهج بعد."))
            saveApprovedVocabularyAndBuildJourney(
                draftWords = drafts,
                sourceFileId = "",
                sourceFileName = "منهج: ${curriculum.title}",
                starterSample = false,
                existingVocab = existingVocab,
                existingStages = existingStages
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "curricula/${curriculum.id}/words")
            Result.failure(e)
        }
    }

    suspend fun deleteCurriculum(curriculumId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("curricula").document(curriculumId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "curricula/$curriculumId")
            Result.failure(e)
        }
    }
}
