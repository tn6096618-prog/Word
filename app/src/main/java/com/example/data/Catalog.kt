package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.WorldCastleAccent
import com.example.ui.theme.WorldCastleBg
import com.example.ui.theme.WorldCityAccent
import com.example.ui.theme.WorldCityBg
import com.example.ui.theme.WorldForestAccent
import com.example.ui.theme.WorldForestBg
import com.example.ui.theme.WorldIslandAccent
import com.example.ui.theme.WorldIslandBg
import com.example.ui.theme.WorldSpeakingAccent
import com.example.ui.theme.WorldSpeakingBg

data class WorldMeta(
    val key: String,
    val nameAr: String,
    val subtitleAr: String,
    val accent: Color,
    val bg: Color,
    val bannerRes: Int
)

object WordJourneyCatalog {
    const val ADMIN_EMAIL = "tn6096618@gmail.com"
    const val PASS_THRESHOLD_PERCENT = 70
    const val WORDS_PER_STAGE = 6

    val worlds: List<WorldMeta> = listOf(
        WorldMeta("FOREST", "غابة المفردات", "اكتشف المعاني الأولى وسط الأضواء الذهبية", WorldForestAccent, WorldForestBg, R.drawable.img_world_forest),
        WorldMeta("ISLAND", "جزيرة الاستماع", "أنصت لنبض اللغة وميّز الكلمات بثقة", WorldIslandAccent, WorldIslandBg, R.drawable.img_world_citadel),
        WorldMeta("CITY", "مدينة القراءة", "اقرأ الجمل والنصوص وافهم السياق الحقيقي", WorldCityAccent, WorldCityBg, R.drawable.img_world_citadel),
        WorldMeta("CASTLE", "قلعة الكتابة", "ابنِ الجمل الصحيحة وأتقن الإملاء", WorldCastleAccent, WorldCastleBg, R.drawable.img_world_forest),
        WorldMeta("SPEAKING", "عالم التحدث", "تكلّم بطلاقة وحاور معلمك الذكي", WorldSpeakingAccent, WorldSpeakingBg, R.drawable.img_world_citadel)
    )

    fun worldFor(key: String): WorldMeta = worlds.firstOrNull { it.key == key } ?: worlds.first()

    fun worldKeyForStage(stageNumber: Int): String = worlds[(stageNumber - 1).coerceAtLeast(0) % worlds.size].key

    val mandatoryLessons: List<LessonSpec> = listOf(
        LessonSpec(0, "تعلّم المفردات", "المفردات والنطق", "بطاقات الكلمات مع النطق الأمريكي/البريطاني والأمثلة", 30, 15, "book"),
        LessonSpec(1, "تحدي الاستماع", "الاستماع", "استمع إلى النطق واختر الكلمة أو المعنى الصحيح", 30, 15, "headphones"),
        LessonSpec(2, "مغامرة القراءة", "القراءة والفهم", "اقرأ جملاً وقصة قصيرة وأجب عن أسئلة الفهم", 35, 18, "article"),
        LessonSpec(3, "التحدث والنطق", "التحدث", "انطق الكلمات وسجّل صوتك للتحقق من مطابقة الكلمة", 35, 18, "mic"),
        LessonSpec(4, "إتقان الكتابة", "الكتابة والإملاء", "اكتب الكلمات وجملة كاملة يقيّمها معلمك الذكي", 40, 20, "edit"),
        LessonSpec(5, "مطابقة المعاني", "التطابق", "طابق العمود الإنجليزي بما يقابله بالعربية", 30, 15, "compare"),
        LessonSpec(6, "بناء الجمل", "التركيب", "رتّب البطاقات لتكوين جملة إنجليزية صحيحة", 35, 18, "sort"),
        LessonSpec(7, "اكتشف الخطأ", "التصحيح", "ابحث عن الخطأ في الجملة واختر التصحيح الأدق", 35, 18, "search"),
        LessonSpec(8, "تحدي الذاكرة", "الاستدعاء", "استرجع كلماتك السابقة وتغلّب على النسيان", 35, 18, "psychology"),
        LessonSpec(9, "تمارين تفاعلية", "تنوّع", "أكمل الفراغ، الحروف الناقصة، وصح أم خطأ", 35, 18, "extension"),
        LessonSpec(10, "حوار المعلم الذكي", "المحادثة", "استخدم كلمات المرحلة في محادثة قصيرة مع المعلم", 45, 22, "forum"),
        LessonSpec(11, "الاختبار النهائي", "تقييم المرحلة", "اجتز بنسبة 70% فأكثر لفتح المرحلة التالية تلقائياً", 100, 60, "trophy", assessmentGate = true)
    )

    val cosmetics: List<CosmeticItem> = listOf(
        // Hair
        CosmeticItem("hair_default", "hair", "مغامر كلاسيكي", 0, 0xFF3E2D24),
        CosmeticItem("hair_amber", "hair", "تاج العنبر", 80, 0xFFC68A2E),
        CosmeticItem("hair_silver", "hair", "شعر القمر الفضي", 150, 0xFFB8C4D4),
        CosmeticItem("hair_royal", "hair", "تسريحة الملك", 220, 0xFFF5C542),
        // Outfits
        CosmeticItem("outfit_explorer", "outfit", "معطف المستكشف", 0, 0xFF1F4E46),
        CosmeticItem("outfit_scholar", "outfit", "رداء العلماء", 90, 0xFF283C6E),
        CosmeticItem("outfit_knight", "outfit", "درع الفرسان", 180, 0xFF6B2834),
        CosmeticItem("outfit_gold", "outfit", "عباءة الذهب", 280, 0xFFD49A1A),
        // Accessories
        CosmeticItem("acc_none", "accessory", "بدون إكسسوار", 0, 0xFF555562),
        CosmeticItem("acc_glasses", "accessory", "نظارة الحكيم", 70, 0xFF44C7E8),
        CosmeticItem("acc_crown", "accessory", "تاج التفوّق", 200, 0xFFF5C542),
        CosmeticItem("acc_compass", "accessory", "وسام البوصلة", 130, 0xFF3DD6A3),
        // Auras
        CosmeticItem("aura_none", "aura", "هالة هادئة", 0, 0xFF2A2A35),
        CosmeticItem("aura_gold", "aura", "هالة النور الذهبي", 140, 0xFFF5C542),
        CosmeticItem("aura_emerald", "aura", "هالة الغابة", 140, 0xFF3DD6A3),
        CosmeticItem("aura_star", "aura", "هالة النجوم", 260, 0xFFD08BFF)
    )

    val chests: List<TreasureChestSpec> = listOf(
        TreasureChestSpec("chest_first_xp", "صندوق البداية", "اجمع 100 نقطة خبرة", 50, 40) { p, _, _ -> p.xp >= 100 },
        TreasureChestSpec("chest_streak_3", "صندوق المثابرة", "سلسلة تعلم 3 أيام", 80, 60) { p, _, _ -> p.streak >= 3 },
        TreasureChestSpec("chest_words_10", "صندوق الحصاد", "أتقن 5 كلمات على الأقل", 100, 80) { _, mastered, _ -> mastered >= 5 },
        TreasureChestSpec("chest_stage_1", "صندوق البطل", "أكمل المرحلة الأولى", 150, 120) { _, _, completedStages -> completedStages >= 1 },
        TreasureChestSpec("chest_streak_7", "صندوق الأسبوع", "سلسلة تعلم 7 أيام", 180, 150) { p, _, _ -> p.streak >= 7 }
    )

    // Clearly labeled OPTIONAL starter sample pack (never silently added without user tap!)
    val optionalStarterPack: List<DraftWord> = listOf(
        DraftWord("s1", "Adventure", "مغامرة", "تجربة شيّقة", "Every new word starts a great adventure.", "أد-فِن-تشر"),
        DraftWord("s2", "Journey", "رحلة", "مسار طويل", "Our English journey becomes easier every day.", "جير-ني"),
        DraftWord("s3", "Courage", "شجاعة", "جرأة وثبات", "She spoke English with courage in class.", "كا-ريدج"),
        DraftWord("s4", "Knowledge", "معرفة", "علم وإدراك", "Reading daily builds deep knowledge.", "نو-ليدج"),
        DraftWord("s5", "Discover", "يكتشف", "يتعرف على شيء جديد", "Explorers discover hidden valleys.", "ديس-كا-فر"),
        DraftWord("s6", "Horizon", "أفق", "مدى الرؤية", "The golden sun appeared over the horizon.", "هو-راي-زن"),
        DraftWord("s7", "Whisper", "همسة", "صوت خافت", "I heard a soft whisper in the forest.", "وي-سبر"),
        DraftWord("s8", "Treasure", "كنز", "ثروة قيمة", "Good habits are a true treasure.", "تري-جر"),
        DraftWord("s9", "Compass", "بوصلة", "أداة تحديد الاتجاه", "A compass always points north.", "كم-باس"),
        DraftWord("s10", "Wisdom", "حكمة", "رأي صائب", "Wisdom comes from listening carefully.", "ويز-دم"),
        DraftWord("s11", "Triumph", "انتصار", "فوز عظيم", "Hard work leads to triumph.", "تراي-أمف"),
        DraftWord("s12", "Mystery", "لغز", "أمر غامض", "The detective solved the old mystery.", "ميس-تري")
    )

    fun levelFromXp(xp: Long): Long = (xp / 250L) + 1L

    fun xpIntoCurrentLevel(xp: Long): Long = xp % 250L

    fun xpRequiredForNextLevel(): Long = 250L

    fun todayDateKey(): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        return sdf.format(java.util.Date())
    }
}
