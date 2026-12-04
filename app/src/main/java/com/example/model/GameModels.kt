package com.example.model

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class QuestionCategory(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val icon: ImageVector,
    val accentColor: Color
) {
    SCIENCE("science", "العلوم", "Science", Icons.Rounded.Science, Color(0xFF00D2FF)),
    GEOGRAPHY("geography", "الجغرافيا", "Geography", Icons.Rounded.Public, Color(0xFF10B981)),
    HISTORY("history", "التاريخ", "History", Icons.Rounded.AccountBalance, Color(0xFFF59E0B)),
    SPORTS("sports", "الرياضة وكرة القدم", "Sports & Football", Icons.Rounded.SportsSoccer, Color(0xFF22C55E)),
    TECH("tech", "التكنولوجيا والاختراعات", "Technology", Icons.Rounded.Memory, Color(0xFF6366F1)),
    MATH("math", "الرياضيات والحساب", "Mathematics", Icons.Rounded.Calculate, Color(0xFFEC4899)),
    LOGIC("logic", "الألغاز والذكاء والمنطق", "Puzzles & Logic", Icons.Rounded.Psychology, Color(0xFFA855F7)),
    GENERAL("general", "الثقافة العامة", "General Culture", Icons.Rounded.Lightbulb, Color(0xFF3B82F6)),
    NATURE("nature", "الحيوانات والطبيعة", "Animals & Nature", Icons.Rounded.Pets, Color(0xFF84CC16)),
    SPACE("space", "الفضاء والفلك", "Space & Astronomy", Icons.Rounded.RocketLaunch, Color(0xFF8B5CF6)),
    HUMAN_BODY("human_body", "جسم الإنسان", "Human Body", Icons.Rounded.Favorite, Color(0xFFEF4444)),
    LITERATURE("literature", "الأدب واللغة", "Literature & Language", Icons.AutoMirrored.Rounded.MenuBook, Color(0xFFF97316)),
    CAPITALS("capitals", "الدول والعواصم", "Countries & Capitals", Icons.Rounded.Flag, Color(0xFF14B8A6)),
    CINEMA("cinema", "السينما والمسلسلات", "Cinema & Series", Icons.Rounded.Movie, Color(0xFFE11D48)),
    CARS("cars", "السيارات والمحركات", "Cars & Engines", Icons.Rounded.DirectionsCar, Color(0xFF0EA5E9)),
    RELIGION_CULTURE("religion_culture", "الدين والثقافات", "Religion & Cultures", Icons.Rounded.TravelExplore, Color(0xFFD97706)),
    WEIRD_FACTS("weird_facts", "المعلومات الغريبة والمفاجآت", "Weird Facts", Icons.Rounded.AutoAwesome, Color(0xFF06B6D4)),
    MISC("misc", "أسئلة متنوعة", "Miscellaneous", Icons.Rounded.Shuffle, Color(0xFF64748B));

    companion object {
        fun fromId(id: String): QuestionCategory =
            entries.firstOrNull { it.id == id } ?: MISC
    }
}

enum class DifficultyLevel(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val multiplier: Double,
    val basePoints: Int,
    val badgeColor: Color
) {
    EASY("easy", "سهل", "Easy", 1.0, 100, Color(0xFF10B981)),
    MEDIUM("medium", "متوسط", "Medium", 1.5, 150, Color(0xFF3B82F6)),
    HARD("hard", "صعب", "Hard", 2.0, 200, Color(0xFFF59E0B)),
    VERY_HARD("very_hard", "صعب جداً", "Very Hard", 3.0, 300, Color(0xFFEF4444));

    companion object {
        fun fromId(id: String): DifficultyLevel =
            entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class QuestionType(val id: String, val titleAr: String) {
    MCQ("mcq", "اختيار من متعدد"),
    TRUE_FALSE("true_false", "صح أو خطأ"),
    GENIUS("genius", "وضع العبقري (إجابة مباشرة)");

    companion object {
        fun fromId(id: String): QuestionType =
            entries.firstOrNull { it.id == id } ?: MCQ
    }
}

enum class GameMode(val id: String, val titleAr: String, val titleEn: String) {
    SOLO("solo", "اللعب الفردي", "Solo Mode"),
    VS_AI("vs_ai", "ضد الكمبيوتر", "VS Computer"),
    ONLINE_RANDOM("random", "تحدي أونلاين عشوائي", "Online Random"),
    QUICK_DUEL("duel", "المواجهة السريعة (5 أسئلة)", "Quick Duel"),
    PRIVATE_FRIEND("private", "اللعب مع صديق", "Play With Friend"),
    GROUP_ROOM("group", "غرفة جماعية", "Group Room"),
    GENIUS("genius", "وضع العبقري", "Genius Mode"),
    QUESTION_OF_DAY("qotd", "سؤال اليوم", "Question of the Day"),
    TOURNAMENT("tournament", "بطولة خروج المغلوب", "Knockout Tournament");

    companion object {
        fun fromId(id: String): GameMode =
            entries.firstOrNull { it.id == id } ?: SOLO
    }
}

enum class AiDifficulty(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val accuracy: Double,
    val minResponseSec: Int,
    val maxResponseSec: Int
) {
    EASY("easy", "سهل", "Easy", 0.50, 6, 12),
    MEDIUM("medium", "متوسط", "Medium", 0.68, 4, 9),
    HARD("hard", "صعب", "Hard", 0.82, 3, 7),
    PRO("pro", "محترف", "Pro", 0.93, 2, 5);
}

enum class LifelineType(val id: String, val titleAr: String, val shortAr: String) {
    FIFTY_FIFTY("fifty_fifty", "حذف إجابتين", "50:50"),
    DOUBLE_POINTS("double_points", "مضاعفة النقاط", "2x"),
    EXTEND_TIME("extend_time", "تمديد الوقت +15ث", "+15ث"),
    SKIP("skip", "تخطي السؤال", "تخطي")
}

data class QuizQuestion(
    val id: String,
    val category: QuestionCategory,
    val difficulty: DifficultyLevel,
    val type: QuestionType,
    val promptAr: String,
    val promptEn: String = "",
    val optionsAr: List<String>,
    val correctIndex: Int,
    val acceptedTextAnswers: List<String> = emptyList(),
    val explanationAr: String = "",
    val imageUrl: String? = null
)

data class MatchConfig(
    val mode: GameMode = GameMode.SOLO,
    val categories: Set<QuestionCategory> = QuestionCategory.entries.toSet(),
    val difficulties: Set<DifficultyLevel> = DifficultyLevel.entries.toSet(),
    val questionCount: Int = 10,
    val timeLimitSec: Int = 20, // 0 = unlimited
    val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val isSpeedPoints: Boolean = true,
    val roomId: String? = null
)

data class MatchResultSummary(
    val mode: GameMode,
    val score: Int,
    val opponentScore: Int? = null,
    val opponentName: String? = null,
    val correctCount: Int,
    val totalQuestions: Int,
    val maxStreak: Int,
    val xpEarned: Int,
    val won: Boolean,
    val newlyUnlockedBadges: List<BadgeDefinition> = emptyList()
)

enum class RankTier(val minLevel: Int, val titleAr: String, val titleEn: String, val color: Color) {
    BEGINNER(1, "مبتدئ", "Beginner", Color(0xFF94A3B8)),
    EXPLORER(3, "باحث", "Explorer", Color(0xFF22C55E)),
    THINKER(6, "مفكر", "Thinker", Color(0xFF3B82F6)),
    SMART(10, "ذكي", "Smart", Color(0xFF06B6D4)),
    PRO(15, "محترف", "Pro", Color(0xFFA855F7)),
    EXPERT(22, "خبير", "Expert", Color(0xFFF59E0B)),
    GENIUS(30, "عبقري", "Genius", Color(0xFFEC4899)),
    LEGEND(45, "أسطورة", "Legend", Color(0xFFFFD700));

    companion object {
        fun forLevel(level: Int): RankTier =
            entries.lastOrNull { level >= it.minLevel } ?: BEGINNER
    }
}

data class BadgeDefinition(
    val id: String,
    val titleAr: String,
    val descriptionAr: String,
    val emoji: String
)

object GameBadges {
    val all: List<BadgeDefinition> = listOf(
        BadgeDefinition("first_win", "الفوز الأول", "حقق أول فوز لك في أي مباراة", "🏆"),
        BadgeDefinition("streak_5", "سلسلة نارية", "أجب عن 5 أسئلة متتالية بشكل صحيح", "🔥"),
        BadgeDefinition("streak_10", "سلسلة أسطورية", "أجب عن 10 أسئلة متتالية دون خطأ", "⚡"),
        BadgeDefinition("science_star", "عالم المستقبل", "أجب عن 10 أسئلة علوم بنجاح", "🔬"),
        BadgeDefinition("genius_solver", "عقل عبقري", "تجاوز تحدي وضع العبقري بنجاح", "🧠"),
        BadgeDefinition("score_1000", "قناص النقاط", "اجمع 1000 نقطة إجمالاً", "💎"),
        BadgeDefinition("daily_3", "المثابر", "سجل دخولك 3 أيام متتالية", "📅"),
        BadgeDefinition("social_player", "روح الجماعة", "العب مباراة أونلاين أو مع صديق", "🤝")
    )

    fun byId(id: String): BadgeDefinition? = all.firstOrNull { it.id == id }
}

data class DailyChallengeState(
    val id: String,
    val titleAr: String,
    val target: Int,
    val progress: Int,
    val rewardXp: Int,
    val claimed: Boolean,
    val isWeekly: Boolean = false
)

object AvatarCatalog {
    val avatars = listOf(
        "avatar_brain" to "🧠",
        "avatar_rocket" to "🚀",
        "avatar_crown" to "👑",
        "avatar_lightning" to "⚡",
        "avatar_owl" to "🦉",
        "avatar_lion" to "🦁",
        "avatar_star" to "🌟",
        "avatar_robot" to "🤖"
    )

    fun emojiFor(avatarId: String): String =
        avatars.firstOrNull { it.first == avatarId }?.second ?: "🧠"
}

// --- FIRESTORE DATA MODELS ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "لاعب",
    val avatarId: String = "avatar_brain",
    val country: String = "EG",
    val xp: Long = 0L,
    val level: Long = 1L,
    val totalPoints: Long = 0L,
    val weeklyPoints: Long = 0L,
    val monthlyPoints: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val matchesPlayed: Long = 0L,
    val correctAnswers: Long = 0L,
    val totalAnswers: Long = 0L,
    val bestStreak: Long = 0L,
    val dailyStreak: Long = 1L,
    val lastLoginDay: String = "",
    val banned: Boolean = false,
    val blockedUids: List<String> = emptyList(),
    val unlockedBadges: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val mode: String = "solo",
    val score: Long = 0L,
    val correctCount: Long = 0L,
    val totalQuestions: Long = 10L,
    val maxStreak: Long = 0L,
    val won: Boolean = false,
    val xpEarned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "لاعب",
    val avatarId: String = "avatar_brain",
    val country: String = "EG",
    val xp: Long = 0L,
    val level: Long = 1L,
    val totalPoints: Long = 0L,
    val weeklyPoints: Long = 0L,
    val monthlyPoints: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val matchesPlayed: Long = 0L,
    val correctAnswers: Long = 0L,
    val totalAnswers: Long = 0L,
    val bestStreak: Long = 0L,
    val online: Boolean = true,
    val banned: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromUsername: String = "",
    val fromAvatarId: String = "avatar_brain",
    val toUid: String = "",
    val toUsername: String = "",
    val status: String = "pending",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val roomCode: String = "",
    val mode: String = "group",
    val isPublic: Boolean = true,
    val allowJoin: Boolean = true,
    val status: String = "waiting",
    val maxPlayers: Long = 8L,
    val questionCount: Long = 10L,
    val categories: List<String> = listOf("general"),
    val difficulties: List<String> = listOf("easy", "medium"),
    val timeLimitSec: Long = 20L,
    val pointsMode: String = "speed",
    val currentQuestionIndex: Long = 0L,
    val questionIds: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val spectatorUids: List<String> = emptyList(),
    val winnerUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomPlayer(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val username: String = "",
    val avatarId: String = "avatar_brain",
    val ready: Boolean = false,
    val score: Long = 0L,
    val currentAnswerIndex: Long = -1L,
    val lastQuestionAnswered: Long = -1L,
    val streak: Long = 0L,
    val correctCount: Long = 0L,
    val kicked: Boolean = false,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderAvatar: String = "avatar_brain",
    val text: String = "",
    val reaction: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchmakingEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val avatarId: String = "avatar_brain",
    val level: Long = 1L,
    val totalPoints: Long = 0L,
    val status: String = "waiting",
    val roomId: String? = null,
    val opponentUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudQuestion(
    @DocumentId val id: String = "",
    val categoryId: String = "general",
    val difficulty: String = "medium",
    val type: String = "mcq",
    val promptAr: String = "",
    val optionsAr: List<String> = emptyList(),
    val correctIndex: Long = 0L,
    val acceptedTextAnswers: List<String>? = null,
    val explanationAr: String? = null,
    val imageUrl: String? = null,
    val approved: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toQuizQuestion(): QuizQuestion = QuizQuestion(
        id = id,
        category = QuestionCategory.fromId(categoryId),
        difficulty = DifficultyLevel.fromId(difficulty),
        type = QuestionType.fromId(type),
        promptAr = promptAr,
        optionsAr = optionsAr,
        correctIndex = correctIndex.toInt().coerceIn(0, 3),
        acceptedTextAnswers = acceptedTextAnswers ?: emptyList(),
        explanationAr = explanationAr ?: "",
        imageUrl = imageUrl
    )

    fun toCreateMap(creatorUid: String): Map<String, Any> = buildMap {
        put("categoryId", categoryId)
        put("difficulty", difficulty)
        put("type", type)
        put("promptAr", promptAr)
        put("optionsAr", optionsAr)
        put("correctIndex", correctIndex)
        if (!acceptedTextAnswers.isNullOrEmpty()) put("acceptedTextAnswers", acceptedTextAnswers)
        if (!explanationAr.isNullOrBlank()) put("explanationAr", explanationAr)
        if (!imageUrl.isNullOrBlank()) put("imageUrl", imageUrl)
        put("approved", approved)
        put("createdBy", creatorUid)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val createdBy: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Report(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reportedUid: String = "",
    val reason: String = "",
    val roomId: String? = null,
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null
)
