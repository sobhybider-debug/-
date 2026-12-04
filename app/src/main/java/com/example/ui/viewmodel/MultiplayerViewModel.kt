package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.remote.IqFirestoreRepository
import com.example.data.remote.unwrapFirestoreException
import com.example.domain.GameEngine
import com.example.domain.SoundEffectsManager
import com.example.model.DifficultyLevel
import com.example.model.GameMode
import com.example.model.MatchResultSummary
import com.example.model.QuestionCategory
import com.example.model.QuizQuestion
import com.example.model.QuizRoom
import com.example.model.RoomMessage
import com.example.model.RoomPlayer
import com.example.model.UserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MultiplayerUiState(
    val isMatchmaking: Boolean = false,
    val matchmakingQuickDuel: Boolean = false,
    val publicRooms: List<QuizRoom> = emptyList(),
    val activeRoom: QuizRoom? = null,
    val roomPlayers: List<RoomPlayer> = emptyList(),
    val roomMessages: List<RoomMessage> = emptyList(),
    val roomQuestions: List<QuizQuestion> = emptyList(),
    val isSpectator: Boolean = false,
    val remainingSec: Int = 20,
    val selectedOptionIndex: Int? = null,
    val hasAnsweredCurrent: Boolean = false,
    val myStreak: Int = 0,
    val myMaxStreak: Int = 0,
    val myCorrectCount: Int = 0,
    val myScore: Int = 0,
    val resultRecordedForRoomId: String? = null,
    val summary: MatchResultSummary? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class MultiplayerViewModel(
    private val db: AppDatabase,
    private val firestoreRepo: IqFirestoreRepository,
    private val soundManager: SoundEffectsManager,
    private val currentUserId: String
) : ViewModel() {

    private val _state = MutableStateFlow(MultiplayerUiState())
    val state: StateFlow<MultiplayerUiState> = _state.asStateFlow()

    private var roomJob: Job? = null
    private var playersJob: Job? = null
    private var messagesJob: Job? = null
    private var matchmakingJob: Job? = null
    private var timerJob: Job? = null
    private var lastObservedQuestionIndex: Int = -1
    private var soundEnabled: Boolean = true
    private var onMatchFinishedCallback: ((MatchResultSummary) -> Unit)? = null

    init {
        viewModelScope.launch {
            firestoreRepo.observePublicRooms()
                .catch { error -> error.unwrapFirestoreException() }
                .collect { rooms -> _state.update { it.copy(publicRooms = rooms) } }
        }
    }

    fun configureCallbacks(
        soundEnabled: Boolean,
        onMatchFinished: (MatchResultSummary) -> Unit
    ) {
        this.soundEnabled = soundEnabled
        this.onMatchFinishedCallback = onMatchFinished
    }

    fun clearMessages() {
        _state.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    fun startMatchmaking(profile: UserProfile, isQuickDuel: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(isMatchmaking = true, matchmakingQuickDuel = isQuickDuel, errorMessage = null) }
            val all = db.questionDao().getAllQuestions().map { it.toDomain() }.shuffled()
            val qIds = all.take(if (isQuickDuel) 5 else 10).map { it.id }
            val res = firestoreRepo.findOrEnterMatchmaking(profile, isQuickDuel, qIds)
            if (res.isFailure) {
                _state.update {
                    it.copy(
                        isMatchmaking = false,
                        errorMessage = res.exceptionOrNull()?.localizedMessage ?: "تعذر بدء البحث عن منافس"
                    )
                }
                return@launch
            }
            val matchedRoomId = res.getOrDefault("")
            if (matchedRoomId.isNotBlank()) {
                _state.update { it.copy(isMatchmaking = false) }
                observeRoomSession(matchedRoomId, asSpectator = false)
            } else {
                matchmakingJob?.cancel()
                matchmakingJob = viewModelScope.launch {
                    firestoreRepo.observeMyMatchmaking(currentUserId)
                        .catch { error -> error.unwrapFirestoreException() }
                        .collect { entry ->
                            if (entry != null && entry.status == "matched" && !entry.roomId.isNullOrBlank()) {
                                _state.update { it.copy(isMatchmaking = false) }
                                firestoreRepo.cancelMatchmaking()
                                joinRoomById(entry.roomId, profile, asSpectator = false)
                                matchmakingJob?.cancel()
                            }
                        }
                }
            }
        }
    }

    fun cancelMatchmaking() {
        matchmakingJob?.cancel()
        viewModelScope.launch {
            firestoreRepo.cancelMatchmaking()
            _state.update { it.copy(isMatchmaking = false) }
        }
    }

    fun createRoom(
        profile: UserProfile,
        mode: String,
        isPublic: Boolean,
        maxPlayers: Int,
        questionCount: Int,
        categories: List<QuestionCategory>,
        difficulties: List<DifficultyLevel>,
        timeLimitSec: Int,
        isSpeedPoints: Boolean
    ) {
        viewModelScope.launch {
            val catIds = categories.map { it.id }.ifEmpty { QuestionCategory.entries.map { it.id } }
            val diffIds = difficulties.map { it.id }.ifEmpty { DifficultyLevel.entries.map { it.id } }
            val filtered = db.questionDao().getFilteredQuestions(catIds, diffIds).map { it.toDomain() }
                .ifEmpty { db.questionDao().getAllQuestions().map { it.toDomain() } }
            val pickedIds = filtered.shuffled().take(questionCount).map { it.id }

            val res = firestoreRepo.createRoom(
                hostProfile = profile,
                mode = mode,
                isPublic = isPublic,
                maxPlayers = maxPlayers,
                questionCount = pickedIds.size.coerceAtLeast(1),
                categories = catIds,
                difficulties = diffIds,
                timeLimitSec = timeLimitSec,
                isSpeedPoints = isSpeedPoints,
                questionIds = pickedIds
            )
            if (res.isSuccess) {
                val room = res.getOrThrow()
                observeRoomSession(room.id, asSpectator = false)
            } else {
                _state.update {
                    it.copy(errorMessage = res.exceptionOrNull()?.localizedMessage ?: "فشل إنشاء الغرفة")
                }
            }
        }
    }

    fun joinRoomByCode(code: String, profile: UserProfile, asSpectator: Boolean = false) {
        viewModelScope.launch {
            val res = firestoreRepo.joinRoomByCode(code, profile, asSpectator)
            if (res.isSuccess) {
                observeRoomSession(res.getOrThrow().id, asSpectator)
            } else {
                _state.update {
                    it.copy(errorMessage = res.exceptionOrNull()?.localizedMessage ?: "تعذر الانضمام للغرفة")
                }
            }
        }
    }

    fun joinRoomById(roomId: String, profile: UserProfile, asSpectator: Boolean = false) {
        viewModelScope.launch {
            val res = firestoreRepo.joinRoomById(roomId, profile, asSpectator)
            if (res.isSuccess) {
                observeRoomSession(roomId, asSpectator)
            } else {
                _state.update {
                    it.copy(errorMessage = res.exceptionOrNull()?.localizedMessage ?: "تعذر الانضمام للغرفة")
                }
            }
        }
    }

    private fun observeRoomSession(roomId: String, asSpectator: Boolean) {
        roomJob?.cancel()
        playersJob?.cancel()
        messagesJob?.cancel()
        timerJob?.cancel()
        lastObservedQuestionIndex = -1

        _state.update {
            it.copy(
                isSpectator = asSpectator,
                myScore = 0,
                myStreak = 0,
                myMaxStreak = 0,
                myCorrectCount = 0,
                selectedOptionIndex = null,
                hasAnsweredCurrent = false,
                summary = null,
                resultRecordedForRoomId = null
            )
        }

        roomJob = viewModelScope.launch {
            firestoreRepo.observeRoom(roomId)
                .catch { error ->
                    val root = error.unwrapFirestoreException()
                    _state.update { it.copy(errorMessage = root.localizedMessage ?: "انقطع الاتصال بالغرفة") }
                }
                .collect { room ->
                    if (room == null) return@collect
                    if (_state.value.roomQuestions.isEmpty() && room.questionIds.isNotEmpty()) {
                        val loaded = db.questionDao().getQuestionsByIds(room.questionIds).map { it.toDomain() }
                        val ordered = room.questionIds.mapNotNull { id -> loaded.firstOrNull { it.id == id } }
                        _state.update { it.copy(roomQuestions = ordered) }
                    }
                    _state.update { it.copy(activeRoom = room) }

                    if (room.status == "playing") {
                        val qIdx = room.currentQuestionIndex.toInt()
                        if (qIdx != lastObservedQuestionIndex) {
                            lastObservedQuestionIndex = qIdx
                            onNewSynchronizedQuestion(room)
                        }
                    } else if (room.status == "finished") {
                        finalizeMultiplayerMatch(room)
                    }
                }
        }

        playersJob = viewModelScope.launch {
            firestoreRepo.observeRoomPlayers(roomId)
                .catch { error -> error.unwrapFirestoreException() }
                .collect { players ->
                    val me = players.firstOrNull { it.userId == currentUserId }
                    if (me?.kicked == true) {
                        leaveActiveRoom()
                        _state.update { it.copy(errorMessage = "تمت إزالتك من الغرفة بواسطة المضيف") }
                        return@collect
                    }
                    _state.update { it.copy(roomPlayers = players) }
                }
        }

        messagesJob = viewModelScope.launch {
            firestoreRepo.observeRoomMessages(roomId)
                .catch { error -> error.unwrapFirestoreException() }
                .collect { msgs -> _state.update { it.copy(roomMessages = msgs) } }
        }
    }

    private fun onNewSynchronizedQuestion(room: QuizRoom) {
        timerJob?.cancel()
        val limit = room.timeLimitSec.toInt()
        _state.update {
            it.copy(
                remainingSec = limit,
                selectedOptionIndex = null,
                hasAnsweredCurrent = false
            )
        }
        if (limit > 0) {
            timerJob = viewModelScope.launch {
                var sec = limit
                while (sec > 0 && _state.value.activeRoom?.status == "playing") {
                    delay(1000L)
                    sec -= 1
                    _state.update { it.copy(remainingSec = sec) }
                    if (sec in 1..5 && !_state.value.hasAnsweredCurrent) {
                        soundManager.playTickWarning(soundEnabled)
                    }
                }
                if (sec <= 0 && !_state.value.hasAnsweredCurrent && !_state.value.isSpectator) {
                    submitAnswer(-1)
                }
            }
        }
    }

    fun toggleReady(ready: Boolean) {
        val roomId = _state.value.activeRoom?.id ?: return
        viewModelScope.launch {
            firestoreRepo.setPlayerReady(roomId, ready)
        }
    }

    fun hostStartMatch() {
        val room = _state.value.activeRoom ?: return
        if (room.hostUid != currentUserId) return
        viewModelScope.launch {
            val qIds = if (room.questionIds.isNotEmpty()) room.questionIds else {
                db.questionDao().getAllQuestions().shuffled().take(room.questionCount.toInt()).map { it.id }
            }
            firestoreRepo.startRoomMatch(room.id, qIds)
        }
    }

    fun hostNextQuestionOrFinish() {
        val room = _state.value.activeRoom ?: return
        if (room.hostUid != currentUserId) return
        viewModelScope.launch {
            val nextIdx = room.currentQuestionIndex.toInt() + 1
            if (nextIdx >= room.questionIds.size) {
                val winner = _state.value.roomPlayers.maxByOrNull { it.score }?.userId
                firestoreRepo.finishRoomMatch(room.id, winner)
            } else {
                firestoreRepo.advanceRoomQuestion(room.id, nextIdx)
            }
        }
    }

    fun hostToggleAllowJoin(allow: Boolean) {
        val room = _state.value.activeRoom ?: return
        if (room.hostUid != currentUserId) return
        viewModelScope.launch {
            firestoreRepo.updateRoomHostSettings(
                roomId = room.id,
                allowJoin = allow,
                isPublic = room.isPublic,
                questionCount = room.questionCount.toInt(),
                timeLimitSec = room.timeLimitSec.toInt()
            )
        }
    }

    fun hostKickPlayer(targetUid: String) {
        val room = _state.value.activeRoom ?: return
        if (room.hostUid != currentUserId || targetUid == currentUserId) return
        viewModelScope.launch {
            firestoreRepo.kickPlayerFromRoom(room.id, targetUid)
        }
    }

    fun submitAnswer(optionIndex: Int) {
        val st = _state.value
        val room = st.activeRoom ?: return
        if (st.hasAnsweredCurrent || st.isSpectator) return
        val qIdx = room.currentQuestionIndex.toInt()
        val question = st.roomQuestions.getOrNull(qIdx) ?: return

        val isCorrect = optionIndex == question.correctIndex
        val newStreak = if (isCorrect) st.myStreak + 1 else 0
        val newMaxStreak = maxOf(st.myMaxStreak, newStreak)
        val earned = if (isCorrect) {
            GameEngine.calculateQuestionPoints(
                difficulty = question.difficulty,
                remainingSec = st.remainingSec,
                totalSec = room.timeLimitSec.toInt(),
                streak = newStreak,
                doublePointsActive = false,
                isSpeedPoints = room.pointsMode == "speed"
            )
        } else 0

        if (isCorrect) soundManager.playCorrect(soundEnabled) else soundManager.playWrong(soundEnabled)

        val updatedScore = st.myScore + earned
        val updatedCorrect = st.myCorrectCount + if (isCorrect) 1 else 0
        _state.update {
            it.copy(
                selectedOptionIndex = optionIndex,
                hasAnsweredCurrent = true,
                myScore = updatedScore,
                myStreak = newStreak,
                myMaxStreak = newMaxStreak,
                myCorrectCount = updatedCorrect
            )
        }

        viewModelScope.launch {
            firestoreRepo.submitRoomAnswer(
                roomId = room.id,
                questionIndex = qIdx,
                chosenIndex = optionIndex,
                newScore = updatedScore,
                newStreak = newStreak,
                newCorrectCount = updatedCorrect
            )
        }
    }

    fun sendChat(profile: UserProfile, text: String, reaction: String? = null) {
        val roomId = _state.value.activeRoom?.id ?: return
        viewModelScope.launch {
            firestoreRepo.sendRoomMessage(roomId, profile, text, reaction)
        }
    }

    fun rematch(profile: UserProfile) {
        val oldRoom = _state.value.activeRoom ?: return
        leaveActiveRoom()
        createRoom(
            profile = profile,
            mode = oldRoom.mode,
            isPublic = oldRoom.isPublic,
            maxPlayers = oldRoom.maxPlayers.toInt(),
            questionCount = oldRoom.questionCount.toInt(),
            categories = oldRoom.categories.map { QuestionCategory.fromId(it) },
            difficulties = oldRoom.difficulties.map { DifficultyLevel.fromId(it) },
            timeLimitSec = oldRoom.timeLimitSec.toInt(),
            isSpeedPoints = oldRoom.pointsMode == "speed"
        )
    }

    private fun finalizeMultiplayerMatch(room: QuizRoom) {
        timerJob?.cancel()
        val st = _state.value
        if (st.resultRecordedForRoomId == room.id || st.isSpectator) return

        val sorted = st.roomPlayers.sortedByDescending { it.score }
        val topPlayer = sorted.firstOrNull()
        val won = topPlayer?.userId == currentUserId
        if (won) soundManager.playVictory(soundEnabled)

        val mode = GameMode.fromId(room.mode)
        val totalQ = room.questionIds.size.coerceAtLeast(1)
        val xp = GameEngine.calculateXpEarned(st.myCorrectCount, totalQ, won, mode)
        val summary = MatchResultSummary(
            mode = mode,
            score = st.myScore,
            opponentScore = sorted.firstOrNull { it.userId != currentUserId }?.score?.toInt(),
            opponentName = sorted.firstOrNull { it.userId != currentUserId }?.username,
            correctCount = st.myCorrectCount,
            totalQuestions = totalQ,
            maxStreak = st.myMaxStreak,
            xpEarned = xp,
            won = won
        )
        _state.update {
            it.copy(
                resultRecordedForRoomId = room.id,
                summary = summary
            )
        }
        onMatchFinishedCallback?.invoke(summary)
    }

    fun leaveActiveRoom() {
        val roomId = _state.value.activeRoom?.id
        roomJob?.cancel()
        playersJob?.cancel()
        messagesJob?.cancel()
        timerJob?.cancel()
        if (roomId != null) {
            viewModelScope.launch { firestoreRepo.leaveRoom(roomId) }
        }
        _state.update {
            it.copy(
                activeRoom = null,
                roomPlayers = emptyList(),
                roomMessages = emptyList(),
                roomQuestions = emptyList(),
                summary = null,
                isSpectator = false
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        roomJob?.cancel()
        playersJob?.cancel()
        messagesJob?.cancel()
        matchmakingJob?.cancel()
        timerJob?.cancel()
    }
}
