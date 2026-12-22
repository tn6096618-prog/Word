package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiRepository {

    private fun teacherSystemInstruction(): Content = content {
        text(
            "You are the AI Personal English Teacher inside the 'Word Journey' adventure app for Arabic-speaking students. " +
                "Always explain concepts clearly in simple, warm, natural Arabic while keeping English words and example sentences in accurate English. " +
                "Focus strictly on the student's actual curriculum vocabulary, weak words, and current stage when provided. " +
                "Keep answers structured, encouraging, and concise for mobile reading."
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel, system: Content? = null): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = system
        )

    private fun createJsonModel(modelName: String, level: ThinkingLevel, schema: Schema, maxTokens: Int = 8192): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryTeacherModel by lazy { createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, teacherSystemInstruction()) }
    private val fallbackTeacherModel by lazy { createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, teacherSystemInstruction()) }

    private val vocabSchema = Schema.obj(
        properties = mapOf(
            "words" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "englishWord" to Schema.string(description = "The English vocabulary word or short phrase"),
                        "arabicMeaning" to Schema.string(description = "Clear Arabic meaning extracted or translated if missing"),
                        "additionalMeaning" to Schema.string(description = "Optional extra meaning in Arabic", nullable = true),
                        "exampleSentence" to Schema.string(description = "Short natural English example sentence"),
                        "pronunciationHint" to Schema.string(description = "Simple Arabic phonetic hint", nullable = true),
                        "needsReview" to Schema.boolean(description = "True if the translation was unclear, guessed, or missing in source")
                    ),
                    optionalProperties = listOf("additionalMeaning", "pronunciationHint")
                ),
                description = "Extracted vocabulary items strictly from the provided source"
            )
        )
    )

    private val primaryVocabModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, vocabSchema, 8192) }
    private val fallbackVocabModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, vocabSchema, 8192) }

    private val writingEvalSchema = Schema.obj(
        properties = mapOf(
            "scoreOutOf100" to Schema.integer(description = "Score between 0 and 100"),
            "accepted" to Schema.boolean(description = "True if score >= 60 and word is used reasonably"),
            "feedbackAr" to Schema.string(description = "Encouraging short explanation and mistake fix in Arabic"),
            "improvedSentence" to Schema.string(description = "Natural corrected English sentence")
        )
    )
    private val primaryEvalModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, writingEvalSchema, 2048) }
    private val fallbackEvalModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, writingEvalSchema, 2048) }

    private val storySchema = Schema.obj(
        properties = mapOf(
            "titleAr" to Schema.string(description = "Short Arabic story title"),
            "storyEnglish" to Schema.string(description = "Short engaging English story paragraph (4-6 sentences) using the provided words"),
            "storyArabicHint" to Schema.string(description = "Brief Arabic summary hint"),
            "questionAr" to Schema.string(description = "Arabic comprehension/decision question about the story"),
            "options" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "textEnglish" to Schema.string(),
                        "textArabic" to Schema.string(),
                        "correct" to Schema.boolean(),
                        "outcomeArabic" to Schema.string()
                    )
                )
            ),
            "usedWords" to Schema.array(items = Schema.string())
        )
    )
    private val primaryStoryModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, storySchema, 4096) }
    private val fallbackStoryModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, storySchema, 4096) }

    private val detectiveSchema = Schema.obj(
        properties = mapOf(
            "titleAr" to Schema.string(),
            "introEnglish" to Schema.string(),
            "introArabic" to Schema.string(),
            "writtenClueEnglish" to Schema.string(),
            "audioClueEnglish" to Schema.string(),
            "questionAr" to Schema.string(),
            "options" to Schema.array(items = Schema.string()),
            "correctIndex" to Schema.integer(),
            "solutionArabic" to Schema.string(),
            "targetWords" to Schema.array(items = Schema.string())
        )
    )
    private val primaryDetectiveModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, detectiveSchema, 4096) }
    private val fallbackDetectiveModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, detectiveSchema, 4096) }

    private val radioSchema = Schema.obj(
        properties = mapOf(
            "titleAr" to Schema.string(),
            "difficultyAr" to Schema.string(),
            "transcriptLines" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "speaker" to Schema.string(),
                        "english" to Schema.string(),
                        "arabic" to Schema.string()
                    )
                )
            ),
            "questionAr" to Schema.string(),
            "options" to Schema.array(items = Schema.string()),
            "correctIndex" to Schema.integer(),
            "explanationArabic" to Schema.string(),
            "targetWords" to Schema.array(items = Schema.string())
        )
    )
    private val primaryRadioModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, radioSchema, 4096) }
    private val fallbackRadioModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, radioSchema, 4096) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamText(model: GenerativeModel, prompt: Content, onChunk: ((String) -> Unit)? = null): String {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                sb.append(delta)
                onChunk?.invoke(sb.toString())
            }
        }
        return sb.toString()
    }

    // --- 1. Document Vocabulary Extraction ---

    suspend fun extractVocabularyFromText(rawText: String, existingWordsLower: Set<String>): Result<List<DraftWord>> =
        extractVocabInternal(
            prompt = content {
                text(
                    "Extract ONLY the English vocabulary words that actually appear in the following curriculum material. " +
                        "Recognize tables, columns, numbered lists, and pairs. Do NOT invent unrelated words. " +
                        "If an Arabic meaning is missing or unclear in the source, mark needsReview=true. " +
                        "Provide a short example sentence when missing.\n\nSOURCE:\n$rawText"
                )
            },
            existingWordsLower = existingWordsLower
        )

    suspend fun extractVocabularyFromImage(bitmap: Bitmap, existingWordsLower: Set<String>): Result<List<DraftWord>> =
        extractVocabInternal(
            prompt = content {
                text(
                    "Perform OCR on this vocabulary page image. Extract ONLY the English vocabulary words and Arabic meanings visible in the image. " +
                        "Recognize tables accurately. Do NOT invent extra words. Mark needsReview=true if handwriting or text is unclear."
                )
                image(bitmap)
            },
            existingWordsLower = existingWordsLower
        )

    suspend fun extractVocabularyFromPdf(pdfBytes: ByteArray, existingWordsLower: Set<String>): Result<List<DraftWord>> =
        extractVocabInternal(
            prompt = content {
                text(
                    "Extract ONLY the English vocabulary words and Arabic meanings visible in this PDF document. " +
                        "Recognize tables and scanned pages. Do NOT invent unrelated words. Mark needsReview=true for any unclear entry."
                )
                inlineData(pdfBytes, "application/pdf")
            },
            existingWordsLower = existingWordsLower
        )

    private suspend fun extractVocabInternal(prompt: Content, existingWordsLower: Set<String>): Result<List<DraftWord>> {
        return try {
            val jsonStr = runWithFallback(primaryVocabModel, fallbackVocabModel) { model ->
                streamText(model, prompt)
            }
            if (jsonStr.isBlank()) return Result.failure(IllegalStateException("لم يُرجع الذكاء الاصطناعي أي مفردات."))
            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("words") ?: JSONArray()
            val seen = mutableSetOf<String>()
            val result = mutableListOf<DraftWord>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val en = obj.optString("englishWord", "").trim()
                val ar = obj.optString("arabicMeaning", "").trim()
                if (en.isEmpty()) continue
                val lower = en.lowercase()
                val isDuplicate = lower in existingWordsLower || lower in seen
                seen.add(lower)
                val needsReview = obj.optBoolean("needsReview", false) || ar.isBlank()
                result.add(
                    DraftWord(
                        tempId = UUID.randomUUID().toString(),
                        englishWord = en.take(100),
                        arabicMeaning = if (ar.isNotBlank()) ar.take(200) else "تحتاج ترجمة",
                        additionalMeaning = obj.optString("additionalMeaning", "").trim().take(200),
                        exampleSentence = obj.optString("exampleSentence", "").trim().take(380),
                        pronunciationHint = obj.optString("pronunciationHint", "").trim().take(120),
                        duplicateFlag = isDuplicate,
                        needsReview = needsReview,
                        selected = !isDuplicate
                    )
                )
            }
            if (result.isEmpty()) {
                Result.failure(IllegalStateException("لم يتم العثور على مفردات إنجليزية واضحة داخل الملف."))
            } else {
                Result.success(result)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Vocab extraction timeout", e)
            Result.failure(IllegalStateException("استغرق استخراج المفردات وقتاً أطول من المعتاد. حاول مجدداً."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Vocab extraction failed", e)
            Result.failure(e)
        }
    }

    // --- 2. AI Personal Teacher Streaming Chat ---

    suspend fun sendTeacherChatStreaming(
        profile: UserProfile,
        currentStageTitle: String,
        stageWords: List<VocabWord>,
        weakWords: List<VocabWord>,
        recentHistory: List<TeacherMessage>,
        userMessage: String,
        onStreamingText: (String) -> Unit
    ): Result<String> {
        return try {
            val contextHeader = buildString {
                append("Student: ${profile.displayName}, Level ${profile.level}, XP ${profile.xp}, Streak ${profile.streak} days.\n")
                append("Current stage: $currentStageTitle.\n")
                if (stageWords.isNotEmpty()) {
                    append("Stage vocabulary: ")
                    append(stageWords.take(16).joinToString(", ") { "${it.englishWord} (${it.arabicMeaning})" })
                    append("\n")
                }
                if (weakWords.isNotEmpty()) {
                    append("Difficult/Needs revision words: ")
                    append(weakWords.take(10).joinToString(", ") { "${it.englishWord} (${it.arabicMeaning})" })
                    append("\n")
                }
            }

            val historyContents = mutableListOf<Content>()
            recentHistory.takeLast(8).forEach { msg ->
                val role = if (msg.sender == "AI") "model" else "user"
                historyContents.add(content(role) { text(msg.text) })
            }

            val fullUserPrompt = "$contextHeader\nStudent message: $userMessage"

            val reply = runWithFallback(primaryTeacherModel, fallbackTeacherModel) { model ->
                val chat = model.startChat(history = historyContents)
                val sb = StringBuilder()
                chat.sendMessageStream(fullUserPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onStreamingText(sb.toString())
                    }
                }
                sb.toString()
            }
            if (reply.isBlank()) Result.failure(IllegalStateException("لم يصل رد من المعلم الذكي."))
            else Result.success(reply)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Teacher chat timeout", e)
            Result.failure(IllegalStateException("انتهى وقت الانتظار. حاول إرسال رسالتك مرة أخرى."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Teacher chat failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateProactiveChallenge(
        stageWords: List<VocabWord>,
        weakWords: List<VocabWord>
    ): Result<String> {
        val pool = (weakWords.ifEmpty { stageWords }).take(5)
        if (pool.isEmpty()) return Result.failure(IllegalStateException("أضف بعض الكلمات أولاً لتفعيل تحديات المعلم الذكي."))
        val wordList = pool.joinToString(", ") { "${it.englishWord} (${it.arabicMeaning})" }
        return try {
            val text = runWithFallback(primaryTeacherModel, fallbackTeacherModel) { model ->
                streamText(
                    model,
                    content {
                        text(
                            "Create ONE short, fun proactive challenge in Arabic for a student using ONLY these vocabulary words: $wordList. " +
                                "For example, ask them to write one sentence using 2-3 words, or explain one word in simple English, or fix a mini clue. Keep it under 4 lines."
                        )
                    }
                )
            }
            if (text.isBlank()) Result.failure(IllegalStateException("تعذّر توليد التحدي الآن."))
            else Result.success(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Proactive challenge failed", e)
            Result.failure(e)
        }
    }

    // --- 3. Writing Evaluation ---

    suspend fun evaluateWritingSentence(
        targetWord: String,
        meaningAr: String,
        userSentence: String
    ): Result<WritingEvaluation> {
        return try {
            val jsonStr = runWithFallback(primaryEvalModel, fallbackEvalModel) { model ->
                streamText(
                    model,
                    content {
                        text(
                            "Evaluate this student's English sentence using the target word '$targetWord' (Arabic meaning: $meaningAr). " +
                                "Student sentence: \"$userSentence\". Give a fair score 0-100, accepted=true if >=60 and meaningful, concise Arabic feedback, and a natural improved sentence."
                        )
                    }
                )
            }
            val obj = JSONObject(jsonStr)
            Result.success(
                WritingEvaluation(
                    scoreOutOf100 = obj.optInt("scoreOutOf100", 70).coerceIn(0, 100),
                    accepted = obj.optBoolean("accepted", false),
                    feedbackAr = obj.optString("feedbackAr", "أحسنت المحاولة!"),
                    improvedSentence = obj.optString("improvedSentence", userSentence)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Writing eval failed", e)
            Result.failure(e)
        }
    }

    // --- 4. Interactive Story Mode ---

    suspend fun generateInteractiveStory(stageTitle: String, words: List<VocabWord>): Result<StoryScene> {
        val sample = words.take(6).joinToString(", ") { "${it.englishWord} (${it.arabicMeaning})" }
        return try {
            val jsonStr = runWithFallback(primaryStoryModel, fallbackStoryModel) { model ->
                streamText(
                    model,
                    content {
                        text(
                            "Create a short interactive adventure story scene for an Arabic-speaking English learner. " +
                                "Stage theme: $stageTitle. MUST naturally include these vocabulary words: $sample. " +
                                "Provide 3 decision options (exactly 1 correct option reflecting accurate comprehension)."
                        )
                    }
                )
            }
            val obj = JSONObject(jsonStr)
            val optionsArr = obj.optJSONArray("options") ?: JSONArray()
            val options = (0 until optionsArr.length()).mapNotNull { idx ->
                val o = optionsArr.optJSONObject(idx) ?: return@mapNotNull null
                StoryOption(
                    textEnglish = o.optString("textEnglish"),
                    textArabic = o.optString("textArabic"),
                    correct = o.optBoolean("correct", false),
                    outcomeArabic = o.optString("outcomeArabic")
                )
            }
            val usedArr = obj.optJSONArray("usedWords") ?: JSONArray()
            val used = (0 until usedArr.length()).map { usedArr.optString(it) }.filter { it.isNotBlank() }
            Result.success(
                StoryScene(
                    titleAr = obj.optString("titleAr", "مغامرة جديدة"),
                    storyEnglish = obj.optString("storyEnglish"),
                    storyArabicHint = obj.optString("storyArabicHint"),
                    questionAr = obj.optString("questionAr"),
                    options = options,
                    usedWords = used
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Story generation failed", e)
            Result.failure(e)
        }
    }

    // --- 5. Detective Mission ---

    suspend fun generateDetectiveMission(words: List<VocabWord>): Result<DetectiveCaseData> {
        val sample = words.take(6).joinToString(", ") { "${it.englishWord} (${it.arabicMeaning})" }
        return try {
            val jsonStr = runWithFallback(primaryDetectiveModel, fallbackDetectiveModel) { model ->
                streamText(
                    model,
                    content {
                        text(
                            "Create a fun short English Detective Mystery mission for an Arabic-speaking student using these learned vocabulary words: $sample. " +
                                "Include introEnglish, introArabic, writtenClueEnglish, audioClueEnglish (spoken clue), questionAr, 3 Arabic/English options, correctIndex (0-2), and solutionArabic."
                        )
                    }
                )
            }
            val obj = JSONObject(jsonStr)
            val optsArr = obj.optJSONArray("options") ?: JSONArray()
            val opts = (0 until optsArr.length()).map { optsArr.optString(it) }
            val targetArr = obj.optJSONArray("targetWords") ?: JSONArray()
            val targets = (0 until targetArr.length()).map { targetArr.optString(it) }
            Result.success(
                DetectiveCaseData(
                    titleAr = obj.optString("titleAr", "لغز غامض"),
                    introEnglish = obj.optString("introEnglish"),
                    introArabic = obj.optString("introArabic"),
                    writtenClueEnglish = obj.optString("writtenClueEnglish"),
                    audioClueEnglish = obj.optString("audioClueEnglish"),
                    questionAr = obj.optString("questionAr"),
                    options = opts,
                    correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                    solutionArabic = obj.optString("solutionArabic"),
                    targetWords = targets
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Detective generation failed", e)
            Result.failure(e)
        }
    }

    // --- 6. Word Journey Radio ---

    suspend fun generateRadioEpisode(stageTitle: String, words: List<VocabWord>): Result<RadioEpisodeData> {
        val sample = words.take(6).joinToString(", ") { "${it.englishWord} (${it.arabicMeaning})" }
        return try {
            val jsonStr = runWithFallback(primaryRadioModel, fallbackRadioModel) { model ->
                streamText(
                    model,
                    content {
                        text(
                            "Create a short engaging 'Word Journey Radio' dialogue episode (4-6 short lines between Host Alex and Guest Maya) " +
                                "for stage '$stageTitle' using these vocabulary words naturally: $sample. " +
                                "Include Arabic translation per line, plus 1 comprehension questionAr with 3 options and correctIndex (0-2)."
                        )
                    }
                )
            }
            val obj = JSONObject(jsonStr)
            val linesArr = obj.optJSONArray("transcriptLines") ?: JSONArray()
            val lines = (0 until linesArr.length()).mapNotNull { i ->
                val l = linesArr.optJSONObject(i) ?: return@mapNotNull null
                RadioLine(l.optString("speaker"), l.optString("english"), l.optString("arabic"))
            }
            val optsArr = obj.optJSONArray("options") ?: JSONArray()
            val opts = (0 until optsArr.length()).map { optsArr.optString(it) }
            val targetArr = obj.optJSONArray("targetWords") ?: JSONArray()
            val targets = (0 until targetArr.length()).map { targetArr.optString(it) }
            Result.success(
                RadioEpisodeData(
                    titleAr = obj.optString("titleAr", "حلقة راديو جديدة"),
                    difficultyAr = obj.optString("difficultyAr", "متوسط"),
                    transcriptLines = lines,
                    questionAr = obj.optString("questionAr"),
                    options = opts,
                    correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                    explanationArabic = obj.optString("explanationArabic"),
                    targetWords = targets
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Radio generation failed", e)
            Result.failure(e)
        }
    }
}
