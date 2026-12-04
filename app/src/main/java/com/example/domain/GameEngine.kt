package com.example.domain

import com.example.data.local.LocalAppPreferences
import com.example.model.AiDifficulty
import com.example.model.BadgeDefinition
import com.example.model.DailyChallengeState
import com.example.model.DifficultyLevel
import com.example.model.GameBadges
import com.example.model.GameMode
import com.example.model.QuizQuestion
import com.example.model.RankTier
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

object GameEngine {

    fun calculateQuestionPoints(
        difficulty: DifficultyLevel,
        remainingSec: Int,
        totalSec: Int,
        streak: Int,
        doublePointsActive: Boolean,
        isSpeedPoints: Boolean = true
    ): Int {
        val base = difficulty.basePoints
        val speedBonus = if (isSpeedPoints && totalSec > 0 && remainingSec > 0) {
            ((remainingSec.toDouble() / totalSec.toDouble()) * 60.0).roundToInt()
        } else 0
        val streakMultiplier = when {
            streak >= 8 -> 1.6
            streak >= 5 -> 1.4
            streak >= 3 -> 1.2
            else -> 1.0
        }
        val raw = ((base + speedBonus) * difficulty.multiplier * streakMultiplier).roundToInt()
        return if (doublePointsActive) raw * 2 else raw
    }

    fun calculateXpEarned(
        correctCount: Int,
        totalQuestions: Int,
        won: Boolean,
        mode: GameMode
    ): Int {
        val accuracyBonus = if (totalQuestions > 0 && correctCount == totalQuestions) 60 else 0
        val modeBonus = when (mode) {
            GameMode.GENIUS -> 50
            GameMode.TOURNAMENT -> 70
            GameMode.ONLINE_RANDOM, GameMode.GROUP_ROOM, GameMode.QUICK_DUEL -> 40
            else -> 15
        }
        val winBonus = if (won) 35 else 10
        return (correctCount * 15) + accuracyBonus + modeBonus + winBonus
    }

    fun levelFromXp(xp: Long): Int {
        if (xp <= 0L) return 1
        return ((xp / 250L) + 1L).toInt().coerceIn(1, 200)
    }

    fun xpProgressInCurrentLevel(xp: Long): Float {
        val remainder = (xp % 250L).toFloat()
        return (remainder / 250f).coerceIn(0f, 1f)
    }

    fun rankForLevel(level: Int): RankTier = RankTier.forLevel(level)

    data class AiTurnDecision(
        val answeredCorrectly: Boolean,
        val responseDelaySec: Int,
        val pointsEarned: Int
    )

    fun simulateAiTurn(
        aiDifficulty: AiDifficulty,
        questionDifficulty: DifficultyLevel,
        timeLimitSec: Int,
        aiStreak: Int
    ): AiTurnDecision {
        val diffPenalty = when (questionDifficulty) {
            DifficultyLevel.EASY -> 0.08
            DifficultyLevel.MEDIUM -> 0.0
            DifficultyLevel.HARD -> -0.08
            DifficultyLevel.VERY_HARD -> -0.15
        }
        val effectiveAccuracy = (aiDifficulty.accuracy + diffPenalty).coerceIn(0.20, 0.96)
        val correct = Random.nextDouble() <= effectiveAccuracy
        val maxDelay = if (timeLimitSec > 0) minOf(aiDifficulty.maxResponseSec, timeLimitSec - 1).coerceAtLeast(1) else aiDifficulty.maxResponseSec
        val minDelay = aiDifficulty.minResponseSec.coerceAtMost(maxDelay)
        val delay = if (minDelay >= maxDelay) maxDelay else Random.nextInt(minDelay, maxDelay + 1)
        val remaining = if (timeLimitSec > 0) (timeLimitSec - delay).coerceAtLeast(1) else 15
        val points = if (correct) {
            calculateQuestionPoints(
                difficulty = questionDifficulty,
                remainingSec = remaining,
                totalSec = if (timeLimitSec > 0) timeLimitSec else 20,
                streak = aiStreak + 1,
                doublePointsActive = false,
                isSpeedPoints = true
            )
        } else 0
        return AiTurnDecision(correct, delay, points)
    }

    fun normalizeArabicAnswer(raw: String): String {
        return raw.trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("[\\u064B-\\u065F\\u0670]"), "") // remove diacritics
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace(Regex("\\s+"), " ")
    }

    fun isGeniusAnswerMatch(input: String, question: QuizQuestion): Boolean {
        val normInput = normalizeArabicAnswer(input)
        if (normInput.isBlank()) return false
        val validCandidates = (question.acceptedTextAnswers + question.optionsAr.getOrNull(question.correctIndex).orEmpty())
            .map { normalizeArabicAnswer(it) }
            .filter { it.isNotBlank() }
        return validCandidates.any { it == normInput || (normInput.length >= 3 && it.contains(normInput)) }
    }

    fun pickQuestionOfTheDay(allQuestions: List<QuizQuestion>, dayKey: String): QuizQuestion? {
        if (allQuestions.isEmpty()) return null
        val index = (dayKey.hashCode() and 0x7FFFFFFF) % allQuestions.size
        return allQuestions[index]
    }

    fun evaluateNewBadges(
        existingBadges: Set<String>,
        won: Boolean,
        maxStreak: Int,
        totalPointsAfter: Long,
        mode: GameMode,
        scienceCorrectTotal: Int
    ): List<BadgeDefinition> {
        val earned = mutableListOf<String>()
        if (won && "first_win" !in existingBadges) earned.add("first_win")
        if (maxStreak >= 5 && "streak_5" !in existingBadges) earned.add("streak_5")
        if (maxStreak >= 10 && "streak_10" !in existingBadges) earned.add("streak_10")
        if (scienceCorrectTotal >= 10 && "science_star" !in existingBadges) earned.add("science_star")
        if (mode == GameMode.GENIUS && won && "genius_solver" !in existingBadges) earned.add("genius_solver")
        if (totalPointsAfter >= 1000L && "score_1000" !in existingBadges) earned.add("score_1000")
        if ((mode == GameMode.ONLINE_RANDOM || mode == GameMode.PRIVATE_FRIEND || mode == GameMode.GROUP_ROOM || mode == GameMode.QUICK_DUEL) &&
            "social_player" !in existingBadges
        ) earned.add("social_player")

        return earned.mapNotNull { GameBadges.byId(it) }
    }

    fun buildDailyChallenges(prefs: LocalAppPreferences, today: String): List<DailyChallengeState> {
        val sameDay = prefs.challengeDay == today
        val streakProg = if (sameDay) prefs.dailyBestStreak else 0
        val pointsProg = if (sameDay) prefs.dailyPointsEarned else 0
        val matchesProg = if (sameDay) prefs.dailyMatchesPlayed else 0
        val scienceProg = if (sameDay) prefs.dailyScienceAnswered else 0
        val logicProg = if (sameDay) prefs.dailyLogicSolved else 0
        val claimed = if (sameDay) prefs.claimedChallenges else emptySet()

        return listOf(
            DailyChallengeState("ch_streak_10", "أجب عن 10 أسئلة متتالية دون خطأ", 10, streakProg.coerceAtMost(10), 150, "ch_streak_10" in claimed),
            DailyChallengeState("ch_points_500", "اجمع 500 نقطة في مباريات اليوم", 500, pointsProg.coerceAtMost(500), 120, "ch_points_500" in claimed),
            DailyChallengeState("ch_matches_3", "أكمل 3 مباريات في أي وضع", 3, matchesProg.coerceAtMost(3), 100, "ch_matches_3" in claimed),
            DailyChallengeState("ch_science_5", "أجب عن 5 أسئلة في قسم العلوم", 5, scienceProg.coerceAtMost(5), 90, "ch_science_5" in claimed),
            DailyChallengeState("ch_logic_5", "حل 5 ألغاز ذكاء ومنطق", 5, logicProg.coerceAtMost(5), 110, "ch_logic_5" in claimed),
            DailyChallengeState("ch_weekly_2000", "تحدي الأسبوع: حقق 2000 نقطة إجمالية", 2000, prefs.localTotalPoints.toInt().coerceAtMost(2000), 300, "ch_weekly_2000" in claimed, isWeekly = true)
        )
    }

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }
}
