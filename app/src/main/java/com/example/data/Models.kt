package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// --- Firestore Persisted Models (1:1 parity with firestore.rules) ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "مغامر",
    val email: String = "",
    val avatarIndex: Long = 0L,
    val xp: Long = 0L,
    val level: Long = 1L,
    val coins: Long = 60L,
    val streak: Long = 1L,
    val longestStreak: Long = 1L,
    val lastActiveDate: String = "",
    val streakFreezes: Long = 1L,
    val voiceAccent: String = "en-US",
    val voiceSpeed: Double = 0.95,
    val voiceName: String = "",
    val equippedHair: String = "hair_default",
    val equippedOutfit: String = "outfit_explorer",
    val equippedAccessory: String = "acc_none",
    val equippedAura: String = "aura_none",
    val unlockedItems: List<String> = listOf("hair_default", "outfit_explorer", "acc_none", "aura_none"),
    val detectiveSolved: Long = 0L,
    val storiesCompleted: Long = 0L,
    val radioCompleted: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VocabWord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val englishWord: String = "",
    val arabicMeaning: String = "",
    val additionalMeaning: String = "",
    val exampleSentence: String = "",
    val pronunciationHint: String = "",
    val sourceFileId: String = "",
    val sourceFileName: String = "",
    val stageNumber: Long = 1L,
    val starterSample: Boolean = false,
    val correctCount: Long = 0L,
    val incorrectCount: Long = 0L,
    val masteryLevel: String = "NEW",
    val nextReviewAtMs: Long = 0L,
    val lastReviewedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UploadRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val status: String = "UPLOADING",
    val wordCount: Long = 0L,
    val errorMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JourneyStage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val stageNumber: Long = 1L,
    val titleAr: String = "",
    val worldKey: String = "FOREST",
    val wordIds: List<String> = emptyList(),
    val completedLessons: List<Long> = emptyList(),
    val assessmentPassed: Boolean = false,
    val assessmentScore: Long = 0L,
    val unlocked: Boolean = false,
    val rewardClaimed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class XpEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amount: Long = 0L,
    val coinsAmount: Long = 0L,
    val reason: String = "",
    val category: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AchievementRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titleAr: String = "",
    val descriptionAr: String = "",
    val iconKey: String = "star",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TeacherMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "USER",
    val text: String = "",
    val englishSnippet: String = "",
    val challengeTag: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChestClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chestType: String = "",
    val coinsAwarded: Long = 0L,
    val xpAwarded: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Curriculum(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val published: Boolean = false,
    val wordsCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CurriculumWord(
    @DocumentId val id: String = "",
    val englishWord: String = "",
    val arabicMeaning: String = "",
    val additionalMeaning: String = "",
    val exampleSentence: String = "",
    val pronunciationHint: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// --- UI & Domain State Models ---

enum class AppTab(val labelAr: String) {
    HOME("الرئيسية"),
    JOURNEY("الرحلة"),
    TEACHER("المعلم"),
    VOCAB("مفرداتي"),
    PROFILE("حسابي")
}

sealed interface AppOverlay {
    data object None : AppOverlay
    data class StageDetail(val stageNumber: Int) : AppOverlay
    data class LessonPlayer(val stageNumber: Int, val lessonIndex: Int) : AppOverlay
    data object SmartRevision : AppOverlay
    data object UploadReview : AppOverlay
    data class StoryMode(val stageNumber: Int) : AppOverlay
    data class DetectiveMode(val stageNumber: Int) : AppOverlay
    data class RadioMode(val stageNumber: Int) : AppOverlay
    data object Support : AppOverlay
    data object Admin : AppOverlay
    data object VoiceSettings : AppOverlay
    data object CharacterShop : AppOverlay
}

sealed interface AsyncState<out T> {
    data object Idle : AsyncState<Nothing>
    data object Loading : AsyncState<Nothing>
    data class Success<T>(val data: T) : AsyncState<T>
    data class Error(val message: String) : AsyncState<Nothing>
}

data class DraftWord(
    val tempId: String,
    val englishWord: String,
    val arabicMeaning: String,
    val additionalMeaning: String = "",
    val exampleSentence: String = "",
    val pronunciationHint: String = "",
    val duplicateFlag: Boolean = false,
    val needsReview: Boolean = false,
    val selected: Boolean = true
)

data class LessonSpec(
    val index: Int,
    val titleAr: String,
    val skillAr: String,
    val descriptionAr: String,
    val xpReward: Long,
    val coinsReward: Long,
    val iconKey: String,
    val assessmentGate: Boolean = false
)

data class CosmeticItem(
    val id: String,
    val category: String, // "hair", "outfit", "accessory", "aura"
    val nameAr: String,
    val costCoins: Long,
    val colorHex: Long
)

data class StoryScene(
    val titleAr: String,
    val storyEnglish: String,
    val storyArabicHint: String,
    val questionAr: String,
    val options: List<StoryOption>,
    val usedWords: List<String>
)

data class StoryOption(
    val textEnglish: String,
    val textArabic: String,
    val correct: Boolean,
    val outcomeArabic: String
)

data class DetectiveCaseData(
    val titleAr: String,
    val introEnglish: String,
    val introArabic: String,
    val writtenClueEnglish: String,
    val audioClueEnglish: String,
    val questionAr: String,
    val options: List<String>,
    val correctIndex: Int,
    val solutionArabic: String,
    val targetWords: List<String>
)

data class RadioEpisodeData(
    val titleAr: String,
    val difficultyAr: String,
    val transcriptLines: List<RadioLine>,
    val questionAr: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationArabic: String,
    val targetWords: List<String>
)

data class RadioLine(
    val speaker: String,
    val english: String,
    val arabic: String
)

data class WritingEvaluation(
    val scoreOutOf100: Int,
    val accepted: Boolean,
    val feedbackAr: String,
    val improvedSentence: String
)

data class TreasureChestSpec(
    val id: String,
    val titleAr: String,
    val requirementAr: String,
    val coins: Long,
    val xp: Long,
    val unlockPredicate: (UserProfile, Int, Int) -> Boolean
)
