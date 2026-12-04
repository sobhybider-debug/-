package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.domain.GameEngine
import com.example.domain.SoundEffectsManager
import com.example.model.AiDifficulty
import com.example.model.GameMode
import com.example.model.LifelineType
import com.example.model.MatchConfig
import com.example.model.MatchResultSummary
import com.example.model.QuestionType
import com.example.model.QuizQuestion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class ActiveGameUiState(
    val isPlaying: Boolean = false,
    val isFinished: Boolean = false,
    val config: MatchConfig = MatchConfig(),
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val remainingSec: Int = 20,
    val totalSecForQuestion: Int = 20,
    val playerScore: Int = 0,
    val aiScore: Int = 0,
    val aiAnsweredThisRound: Boolean = false,
    val aiCorrectThisRound: Boolean? = null,
    val streak: Int = 0,
    val maxStreak: Int = 0,
    val correctCount: Int = 0,
    val scienceCorrectCount: Int = 0,
    val logicCorrectCount: Int = 0,
    val selectedOptionIndex: Int? = null,
    val geniusTextAnswer: String = "",
    val isAnswerRevealed: Boolean = false,
    val wasLastAnswerCorrect: Boolean? = null,
    val hiddenOptions: Set<Int> = emptySet(),
    val doublePointsActive: Boolean = false,
    val usedLifelines: Set<LifelineType> = emptySet(),
    val summary: MatchResultSummary? = null,
    // Tournament state
    val tournamentRound: Int = 1,
    val tournamentTotalRounds: Int = 3,
    val tournamentActive: Boolean = false,
    val tournamentEliminated: Boolean = false,
    val tournamentChampion: Boolean = false,
    val tournamentOpponentName: String = ""
) {
    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentIndex)
}

class GameViewModel(
    private val db: AppDatabase,
    private val soundManager: SoundEffectsManager
) : ViewModel() {

    private val _state = MutableStateFlow(ActiveGameUiState())
    val state: StateFlow<ActiveGameUiState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var aiJob: Job? = null
    private var soundEnabled: Boolean = true
    private var existingBadges: Set<String> = emptySet()
    private var currentTotalPoints: Long = 0L
    private var onMatchFinishedCallback: ((MatchResultSummary, Int, Int) -> Unit)? = null

    fun configureEnvironment(
        soundEnabled: Boolean,
        existingBadges: Set<String>,
        totalPoints: Long,
        onMatchFinished: (MatchResultSummary, Int, Int) -> Unit
    ) {
        this.soundEnabled = soundEnabled
        this.existingBadges = existingBadges
        this.currentTotalPoints = totalPoints
        this.onMatchFinishedCallback = onMatchFinished
    }

    fun startOfflineMatch(config: MatchConfig, overrideQuestions: List<QuizQuestion>? = null) {
        timerJob?.cancel()
        aiJob?.cancel()
        viewModelScope.launch {
            val pool = overrideQuestions ?: run {
                val catIds = config.categories.map { it.id }
                val diffIds = config.difficulties.map { it.id }
                val filtered = db.questionDao().getFilteredQuestions(catIds, diffIds).map { it.toDomain() }
                val basePool = when (config.mode) {
                    GameMode.GENIUS -> {
                        val all = db.questionDao().getAllQuestions().map { it.toDomain() }
                        val geniusFirst = all.filter { it.type == QuestionType.GENIUS || it.difficulty.id == "very_hard" }
                        geniusFirst.ifEmpty { all }
                    }
                    else -> filtered.ifEmpty { db.questionDao().getAllQuestions().map { it.toDomain() } }
                }
                basePool.shuffled().distinctBy { it.id }.take(config.questionCount)
            }

            if (pool.isEmpty()) return@launch

            val tournamentOpponents = listOf("الخصم الأول: فارس", "نصف النهائي: سلمى", "النهائي: العبقري طارق")
            val isTourney = config.mode == GameMode.TOURNAMENT
            val initialTime = config.timeLimitSec

            _state.value = ActiveGameUiState(
                isPlaying = true,
                isFinished = false,
                config = config,
                questions = pool,
                currentIndex = 0,
                remainingSec = initialTime,
                totalSecForQuestion = initialTime,
                tournamentActive = isTourney,
                tournamentRound = if (isTourney) _state.value.tournamentRound.coerceAtLeast(1) else 1,
                tournamentOpponentName = if (isTourney) tournamentOpponents.getOrElse((_state.value.tournamentRound - 1).coerceIn(0, 2)) { "النهائي" } else ""
            )
            startQuestionTimers()
        }
    }

    fun startTournament() {
        _state.update {
            it.copy(
                tournamentRound = 1,
                tournamentActive = true,
                tournamentEliminated = false,
                tournamentChampion = false
            )
        }
        startTournamentRound(1)
    }

    fun startTournamentRound(round: Int) {
        val aiDiff = when (round) {
            1 -> AiDifficulty.EASY
            2 -> AiDifficulty.MEDIUM
            else -> AiDifficulty.HARD
        }
        val config = MatchConfig(
            mode = GameMode.TOURNAMENT,
            questionCount = 5,
            timeLimitSec = 15,
            aiDifficulty = aiDiff,
            isSpeedPoints = true
        )
        _state.update { it.copy(tournamentRound = round) }
        startOfflineMatch(config)
    }

    fun startQuestionOfTheDay() {
        viewModelScope.launch {
            val all = db.questionDao().getAllQuestions().map { it.toDomain() }
            val qotd = GameEngine.pickQuestionOfTheDay(all, GameEngine.todayKey()) ?: return@launch
            startOfflineMatch(
                config = MatchConfig(
                    mode = GameMode.QUESTION_OF_DAY,
                    questionCount = 1,
                    timeLimitSec = 30
                ),
                overrideQuestions = listOf(qotd)
            )
        }
    }

    private fun startQuestionTimers() {
        timerJob?.cancel()
        aiJob?.cancel()

        val snap = _state.value
        val question = snap.currentQuestion ?: return
        val limit = snap.totalSecForQuestion

        if (limit > 0) {
            timerJob = viewModelScope.launch {
                var sec = _state.value.remainingSec
                while (sec > 0 && !_state.value.isAnswerRevealed) {
                    delay(1000L)
                    sec -= 1
                    _state.update { it.copy(remainingSec = sec) }
                    if (sec in 1..5 && !_state.value.isAnswerRevealed) {
                        soundManager.playTickWarning(soundEnabled)
                    }
                }
                if (sec <= 0 && !_state.value.isAnswerRevealed) {
                    onTimeExpired()
                }
            }
        }

        if (snap.config.mode == GameMode.VS_AI || snap.config.mode == GameMode.TOURNAMENT) {
            val aiStreak = 0
            val decision = GameEngine.simulateAiTurn(
                aiDifficulty = snap.config.aiDifficulty,
                questionDifficulty = question.difficulty,
                timeLimitSec = limit,
                aiStreak = aiStreak
            )
            aiJob = viewModelScope.launch {
                delay(decision.responseDelaySec * 1000L)
                _state.update { st ->
                    if (!st.isAnswerRevealed) {
                        st.copy(
                            aiScore = st.aiScore + decision.pointsEarned,
                            aiAnsweredThisRound = true,
                            aiCorrectThisRound = decision.answeredCorrectly
                        )
                    } else st
                }
            }
        }
    }

    fun selectOption(optionIndex: Int) {
        val current = _state.value
        val question = current.currentQuestion ?: return
        if (current.isAnswerRevealed) return

        timerJob?.cancel()
        val isCorrect = optionIndex == question.correctIndex
        finalizeQuestionAnswer(isCorrect = isCorrect, selectedIndex = optionIndex)
    }

    fun updateGeniusText(text: String) {
        _state.update { it.copy(geniusTextAnswer = text) }
    }

    fun submitGeniusTextAnswer() {
        val current = _state.value
        val question = current.currentQuestion ?: return
        if (current.isAnswerRevealed || current.geniusTextAnswer.isBlank()) return
        timerJob?.cancel()
        val isCorrect = GameEngine.isGeniusAnswerMatch(current.geniusTextAnswer, question)
        finalizeQuestionAnswer(isCorrect = isCorrect, selectedIndex = if (isCorrect) question.correctIndex else -1)
    }

    private fun onTimeExpired() {
        finalizeQuestionAnswer(isCorrect = false, selectedIndex = -1)
    }

    private fun finalizeQuestionAnswer(isCorrect: Boolean, selectedIndex: Int) {
        val current = _state.value
        val question = current.currentQuestion ?: return

        // If AI hasn't answered yet and mode has AI, let AI resolve quickly if it was due
        var extraAiScore = 0
        var aiCorrect = current.aiCorrectThisRound
        if ((current.config.mode == GameMode.VS_AI || current.config.mode == GameMode.TOURNAMENT) && !current.aiAnsweredThisRound) {
            val dec = GameEngine.simulateAiTurn(current.config.aiDifficulty, question.difficulty, current.totalSecForQuestion, 0)
            extraAiScore = dec.pointsEarned
            aiCorrect = dec.answeredCorrectly
            aiJob?.cancel()
        }

        val newStreak = if (isCorrect) current.streak + 1 else 0
        val newMaxStreak = maxOf(current.maxStreak, newStreak)
        val earnedPoints = if (isCorrect) {
            GameEngine.calculateQuestionPoints(
                difficulty = question.difficulty,
                remainingSec = current.remainingSec,
                totalSec = current.totalSecForQuestion,
                streak = newStreak,
                doublePointsActive = current.doublePointsActive,
                isSpeedPoints = current.config.isSpeedPoints
            )
        } else 0

        if (isCorrect) soundManager.playCorrect(soundEnabled) else soundManager.playWrong(soundEnabled)

        val sciInc = if (isCorrect && question.category.id == "science") 1 else 0
        val logInc = if (isCorrect && question.category.id == "logic") 1 else 0

        _state.update {
            it.copy(
                playerScore = it.playerScore + earnedPoints,
                aiScore = it.aiScore + extraAiScore,
                aiAnsweredThisRound = true,
                aiCorrectThisRound = aiCorrect,
                streak = newStreak,
                maxStreak = newMaxStreak,
                correctCount = it.correctCount + if (isCorrect) 1 else 0,
                scienceCorrectCount = it.scienceCorrectCount + sciInc,
                logicCorrectCount = it.logicCorrectCount + logInc,
                selectedOptionIndex = selectedIndex,
                isAnswerRevealed = true,
                wasLastAnswerCorrect = isCorrect,
                doublePointsActive = false
            )
        }
    }

    fun useLifeline(lifeline: LifelineType) {
        val current = _state.value
        val question = current.currentQuestion ?: return
        if (current.isAnswerRevealed || lifeline in current.usedLifelines) return

        when (lifeline) {
            LifelineType.FIFTY_FIFTY -> {
                if (question.optionsAr.size < 4 || question.type == QuestionType.GENIUS) return
                val wrongIndices = (0 until question.optionsAr.size)
                    .filter { it != question.correctIndex }
                    .shuffled(Random)
                    .take(2)
                    .toSet()
                _state.update {
                    it.copy(
                        hiddenOptions = wrongIndices,
                        usedLifelines = it.usedLifelines + lifeline
                    )
                }
            }
            LifelineType.DOUBLE_POINTS -> {
                _state.update {
                    it.copy(
                        doublePointsActive = true,
                        usedLifelines = it.usedLifelines + lifeline
                    )
                }
            }
            LifelineType.EXTEND_TIME -> {
                if (current.totalSecForQuestion <= 0) return
                _state.update {
                    it.copy(
                        remainingSec = it.remainingSec + 15,
                        totalSecForQuestion = it.totalSecForQuestion + 15,
                        usedLifelines = it.usedLifelines + lifeline
                    )
                }
            }
            LifelineType.SKIP -> {
                timerJob?.cancel()
                aiJob?.cancel()
                _state.update { it.copy(usedLifelines = it.usedLifelines + lifeline) }
                advanceToNextQuestion(fromSkip = true)
            }
        }
    }

    fun advanceToNextQuestion(fromSkip: Boolean = false) {
        val current = _state.value
        val nextIndex = current.currentIndex + 1
        if (nextIndex >= current.questions.size) {
            finishMatch()
        } else {
            val nextLimit = current.config.timeLimitSec
            _state.update {
                it.copy(
                    currentIndex = nextIndex,
                    remainingSec = nextLimit,
                    totalSecForQuestion = nextLimit,
                    selectedOptionIndex = null,
                    geniusTextAnswer = "",
                    isAnswerRevealed = false,
                    wasLastAnswerCorrect = null,
                    hiddenOptions = emptySet(),
                    doublePointsActive = false,
                    aiAnsweredThisRound = false,
                    aiCorrectThisRound = null
                )
            }
            startQuestionTimers()
        }
    }

    private fun finishMatch() {
        timerJob?.cancel()
        aiJob?.cancel()
        val current = _state.value
        val hasAi = current.config.mode == GameMode.VS_AI || current.config.mode == GameMode.TOURNAMENT
        val won = if (hasAi) {
            current.playerScore >= current.aiScore
        } else {
            current.correctCount >= (current.questions.size / 2.0).toInt().coerceAtLeast(1)
        }

        if (won) soundManager.playVictory(soundEnabled)

        val xpEarned = GameEngine.calculateXpEarned(
            correctCount = current.correctCount,
            totalQuestions = current.questions.size,
            won = won,
            mode = current.config.mode
        )
        val badges = GameEngine.evaluateNewBadges(
            existingBadges = existingBadges,
            won = won,
            maxStreak = current.maxStreak,
            totalPointsAfter = currentTotalPoints + current.playerScore,
            mode = current.config.mode,
            scienceCorrectTotal = current.scienceCorrectCount
        )

        val summary = MatchResultSummary(
            mode = current.config.mode,
            score = current.playerScore,
            opponentScore = if (hasAi) current.aiScore else null,
            opponentName = if (hasAi) (current.tournamentOpponentName.ifBlank { "الكمبيوتر (${current.config.aiDifficulty.titleAr})" }) else null,
            correctCount = current.correctCount,
            totalQuestions = current.questions.size,
            maxStreak = current.maxStreak,
            xpEarned = xpEarned,
            won = won,
            newlyUnlockedBadges = badges
        )

        val tourneyEliminated = current.tournamentActive && !won
        val tourneyChamp = current.tournamentActive && won && current.tournamentRound >= current.tournamentTotalRounds

        _state.update {
            it.copy(
                isPlaying = false,
                isFinished = true,
                summary = summary,
                tournamentEliminated = tourneyEliminated,
                tournamentChampion = tourneyChamp
            )
        }
        onMatchFinishedCallback?.invoke(summary, current.scienceCorrectCount, current.logicCorrectCount)
    }

    fun exitMatch() {
        timerJob?.cancel()
        aiJob?.cancel()
        _state.value = ActiveGameUiState()
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        aiJob?.cancel()
    }
}
