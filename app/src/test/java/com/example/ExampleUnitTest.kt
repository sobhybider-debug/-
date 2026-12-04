package com.example

import com.example.data.local.QuestionBankSeedPart1
import com.example.data.local.QuestionBankSeedPart2
import com.example.domain.GameEngine
import com.example.model.AiDifficulty
import com.example.model.DifficultyLevel
import com.example.model.GameMode
import com.example.model.QuestionCategory
import com.example.model.QuestionType
import com.example.model.QuizQuestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun seededQuestionBankCoversAllCategoriesAndValidOptions() {
        val all = QuestionBankSeedPart1.questions + QuestionBankSeedPart2.questions
        assertTrue("Expected at least 150 seeded questions", all.size >= 150)

        val uniqueIds = all.map { it.id }.toSet()
        assertEquals("Question IDs must be unique", all.size, uniqueIds.size)

        val coveredCategories = all.map { it.category }.toSet()
        for (cat in QuestionCategory.entries) {
            assertTrue("Missing questions for category ${cat.id}", cat in coveredCategories)
        }

        val coveredDifficulties = all.map { it.difficulty }.toSet()
        for (diff in DifficultyLevel.entries) {
            assertTrue("Missing questions for difficulty ${diff.id}", diff in coveredDifficulties)
        }

        for (q in all) {
            assertTrue("Prompt must not be blank for ${q.id}", q.promptAr.isNotBlank())
            assertTrue("Question ${q.id} must have at least 2 options", q.optionsAr.size >= 2)
            assertTrue(
                "correctIndex out of bounds for ${q.id}",
                q.correctIndex in q.optionsAr.indices
            )
        }
    }

    @Test
    fun scoringAppliesDifficultySpeedAndStreakMultipliers() {
        val baseEasy = GameEngine.calculateQuestionPoints(
            difficulty = DifficultyLevel.EASY,
            remainingSec = 0,
            totalSec = 20,
            streak = 1,
            doublePointsActive = false,
            isSpeedPoints = false
        )
        assertEquals(100, baseEasy)

        val hardFastStreak = GameEngine.calculateQuestionPoints(
            difficulty = DifficultyLevel.HARD,
            remainingSec = 20,
            totalSec = 20,
            streak = 5,
            doublePointsActive = true,
            isSpeedPoints = true
        )
        // (200 + 60) * 2.0 * 1.4 = 728; doubled = 1456
        assertEquals(1456, hardFastStreak)
    }

    @Test
    fun arabicNormalizationMatchesEquivalentAnswers() {
        val sampleQuestion = QuizQuestion(
            id = "test_g1",
            category = QuestionCategory.LOGIC,
            difficulty = DifficultyLevel.VERY_HARD,
            type = QuestionType.GENIUS,
            promptAr = "ما هي عاصمة مصر؟",
            optionsAr = listOf("القاهرة"),
            correctIndex = 0,
            acceptedTextAnswers = listOf("القاهرة", "القاهره")
        )
        assertTrue(GameEngine.isGeniusAnswerMatch("القاهره", sampleQuestion))
        assertTrue(GameEngine.isGeniusAnswerMatch("  ألقاهرة ", sampleQuestion))
        assertFalse(GameEngine.isGeniusAnswerMatch("الإسكندرية", sampleQuestion))
    }

    @Test
    fun levelProgressionAndAiSimulationStayWithinBounds() {
        assertEquals(1, GameEngine.levelFromXp(0L))
        assertEquals(2, GameEngine.levelFromXp(250L))
        assertEquals(5, GameEngine.levelFromXp(1000L))

        val decision = GameEngine.simulateAiTurn(
            aiDifficulty = AiDifficulty.PRO,
            questionDifficulty = DifficultyLevel.MEDIUM,
            timeLimitSec = 20,
            aiStreak = 2
        )
        assertTrue(decision.responseDelaySec in 1..19)
        if (decision.answeredCorrectly) {
            assertTrue(decision.pointsEarned > 0)
        } else {
            assertEquals(0, decision.pointsEarned)
        }
    }

    @Test
    fun badgeEvaluationAwardsExpectedMilestones() {
        val earned = GameEngine.evaluateNewBadges(
            existingBadges = emptySet(),
            won = true,
            maxStreak = 6,
            totalPointsAfter = 1200L,
            mode = GameMode.GENIUS,
            scienceCorrectTotal = 10
        ).map { it.id }.toSet()

        assertTrue("first_win" in earned)
        assertTrue("streak_5" in earned)
        assertTrue("score_1000" in earned)
        assertTrue("genius_solver" in earned)
        assertTrue("science_star" in earned)
    }
}
