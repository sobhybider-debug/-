package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.LocalAppPreferences
import com.example.data.local.LocalMatchEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.QuestionEntity
import com.example.data.remote.IqFirestoreRepository
import com.example.data.remote.unwrapFirestoreException
import com.example.domain.GameEngine
import com.example.model.Announcement
import com.example.model.CloudQuestion
import com.example.model.DailyChallengeState
import com.example.model.FriendRequest
import com.example.model.LeaderboardEntry
import com.example.model.MatchRecord
import com.example.model.MatchResultSummary
import com.example.model.QuizQuestion
import com.example.model.Report
import com.example.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class MainViewModel(
    private val db: AppDatabase,
    private val prefsStore: PreferencesStore,
    private val firestoreRepo: IqFirestoreRepository,
    val currentUserId: String?
) : ViewModel() {

    val preferences: StateFlow<LocalAppPreferences> = prefsStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalAppPreferences())

    val allQuestions: StateFlow<List<QuizQuestion>> = db.questionDao().observeAllQuestions()
        .map { entities -> entities.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val localMatches: StateFlow<List<LocalMatchEntity>> = db.localMatchDao().observeRecentMatches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _cloudProfile = MutableStateFlow<UserProfile?>(null)
    val cloudProfile: StateFlow<UserProfile?> = _cloudProfile.asStateFlow()

    private val _cloudMatches = MutableStateFlow<List<MatchRecord>>(emptyList())
    val cloudMatches: StateFlow<List<MatchRecord>> = _cloudMatches.asStateFlow()

    private val _leaderboardState = MutableStateFlow<UiState<List<LeaderboardEntry>>>(UiState.Loading)
    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = _leaderboardState.asStateFlow()

    private val _friendRequests = MutableStateFlow<List<FriendRequest>>(emptyList())
    val friendRequests: StateFlow<List<FriendRequest>> = _friendRequests.asStateFlow()

    private val _announcements = MutableStateFlow<List<Announcement>>(emptyList())
    val announcements: StateFlow<List<Announcement>> = _announcements.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _dailyLoginPopupStreak = MutableStateFlow<Int?>(null)
    val dailyLoginPopupStreak: StateFlow<Int?> = _dailyLoginPopupStreak.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Admin states
    private val _adminQuestions = MutableStateFlow<List<CloudQuestion>>(emptyList())
    val adminQuestions: StateFlow<List<CloudQuestion>> = _adminQuestions.asStateFlow()

    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private val _adminReports = MutableStateFlow<List<Report>>(emptyList())
    val adminReports: StateFlow<List<Report>> = _adminReports.asStateFlow()

    private val _adminLoading = MutableStateFlow(false)
    val adminLoading: StateFlow<Boolean> = _adminLoading.asStateFlow()

    val dailyChallenges: StateFlow<List<DailyChallengeState>> = preferences
        .map { GameEngine.buildDailyChallenges(it, GameEngine.todayKey()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeDisplayProfile: StateFlow<UserProfile> = combine(preferences, cloudProfile) { prefs, cloud ->
        if (cloud != null && currentUserId != null) {
            cloud
        } else {
            val lvl = GameEngine.levelFromXp(prefs.localXp).toLong()
            UserProfile(
                userId = "guest_local",
                username = prefs.guestUsername,
                avatarId = prefs.guestAvatarId,
                country = prefs.guestCountry,
                xp = prefs.localXp,
                level = lvl,
                totalPoints = prefs.localTotalPoints,
                weeklyPoints = prefs.localTotalPoints,
                monthlyPoints = prefs.localTotalPoints,
                wins = prefs.localWins,
                losses = prefs.localLosses,
                matchesPlayed = prefs.localMatchesPlayed,
                correctAnswers = prefs.localCorrectAnswers,
                totalAnswers = prefs.localTotalAnswers,
                bestStreak = prefs.localBestStreak,
                dailyStreak = prefs.dailyStreak.toLong(),
                lastLoginDay = prefs.lastLoginDay,
                unlockedBadges = prefs.unlockedBadges.toList()
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserProfile())

    private var cloudJobs: MutableList<Job> = mutableListOf()

    init {
        viewModelScope.launch {
            db.ensureSeeded()
            val prefs = prefsStore.preferencesFlow.first()
            val today = GameEngine.todayKey()
            val yesterday = GameEngine.yesterdayKey()
            if (prefs.lastLoginDay != today) {
                val streak = prefsStore.updateDailyLogin(today, yesterday)
                _dailyLoginPopupStreak.value = streak
            }
        }

        if (!currentUserId.isNullOrBlank()) {
            startCloudStreams(currentUserId)
        } else {
            _leaderboardState.value = UiState.Error("سجّل الدخول بحساب Google لعرض لوحة الترتيب العالمية")
        }
    }

    private fun startCloudStreams(uid: String) {
        cloudJobs.forEach { it.cancel() }
        cloudJobs.clear()

        cloudJobs += viewModelScope.launch {
            val prefs = prefsStore.preferencesFlow.first()
            firestoreRepo.ensureUserProfileExists(
                defaultUsername = prefs.guestUsername,
                avatarId = prefs.guestAvatarId,
                country = prefs.guestCountry,
                initialXp = prefs.localXp,
                initialPoints = prefs.localTotalPoints
            )
            _isAdmin.value = firestoreRepo.checkAdminAccess()
            syncOfflineMatchesToCloud()
        }

        cloudJobs += viewModelScope.launch {
            firestoreRepo.observeUserProfile(uid)
                .catch { error ->
                    val root = error.unwrapFirestoreException()
                    Log.w("MainVM", "Profile stream error: ${root.message}")
                }
                .collect { _cloudProfile.value = it }
        }

        cloudJobs += viewModelScope.launch {
            firestoreRepo.observeMatchHistory(uid)
                .catch { error -> error.unwrapFirestoreException() }
                .collect { _cloudMatches.value = it }
        }

        cloudJobs += viewModelScope.launch {
            firestoreRepo.observeLeaderboard()
                .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
                .catch { error ->
                    val root = error.unwrapFirestoreException()
                    emit(UiState.Error(root.localizedMessage ?: "تعذر تحميل الترتيب"))
                }
                .collect { _leaderboardState.value = it }
        }

        cloudJobs += viewModelScope.launch {
            firestoreRepo.observeFriendRequests(uid)
                .catch { error -> error.unwrapFirestoreException() }
                .collect { _friendRequests.value = it }
        }

        cloudJobs += viewModelScope.launch {
            firestoreRepo.observeApprovedCloudQuestions()
                .catch { error -> error.unwrapFirestoreException() }
                .collect { cloudQs ->
                    if (cloudQs.isNotEmpty()) {
                        db.questionDao().insertAll(cloudQs.map { QuestionEntity.fromDomain(it.toQuizQuestion()) })
                    }
                }
        }

        cloudJobs += viewModelScope.launch {
            firestoreRepo.observeActiveAnnouncements()
                .catch { error -> error.unwrapFirestoreException() }
                .collect { _announcements.value = it }
        }
    }

    private suspend fun syncOfflineMatchesToCloud() {
        if (currentUserId.isNullOrBlank()) return
        val unsynced = db.localMatchDao().getUnsyncedMatches()
        if (unsynced.isEmpty()) return
        val syncedIds = mutableListOf<Long>()
        for (match in unsynced) {
            val res = firestoreRepo.recordMatchToCloud(
                mode = match.modeId,
                score = match.score,
                correctCount = match.correctCount,
                totalQuestions = match.totalQuestions,
                maxStreak = match.maxStreak,
                won = match.won,
                xpEarned = match.xpEarned,
                newBadges = emptyList()
            )
            if (res.isSuccess) syncedIds.add(match.localId)
        }
        if (syncedIds.isNotEmpty()) {
            db.localMatchDao().markSynced(syncedIds)
            _statusBanner.value = "تمت مزامنة ${syncedIds.size} مباراة محفوظة محلياً مع السحابة"
        }
    }

    fun dismissDailyPopup() {
        _dailyLoginPopupStreak.value = null
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setDarkTheme(enabled) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setSoundEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setVibrationEnabled(enabled) }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { prefsStore.setLanguage(code) }
    }

    fun saveProfile(username: String, avatarId: String, country: String) {
        viewModelScope.launch {
            val trimmed = username.trim()
            if (trimmed.length < 2) {
                _statusBanner.value = "الرجاء إدخال اسم لا يقل عن حرفين"
                return@launch
            }
            prefsStore.updateGuestProfile(trimmed, avatarId, country)
            if (!currentUserId.isNullOrBlank()) {
                val res = firestoreRepo.updateProfileIdentity(trimmed, avatarId, country)
                _statusBanner.value = if (res.isSuccess) "تم تحديث الملف الشخصي" else "تم التحديث محلياً فقط"
            } else {
                _statusBanner.value = "تم تحديث الملف الشخصي"
            }
        }
    }

    fun persistFinishedMatch(
        summary: MatchResultSummary,
        scienceCorrect: Int,
        logicCorrect: Int
    ) {
        viewModelScope.launch {
            val today = GameEngine.todayKey()
            val badgeIds = summary.newlyUnlockedBadges.map { it.id }.toSet()
            prefsStore.recordMatchResult(
                today = today,
                score = summary.score,
                correctCount = summary.correctCount,
                totalQuestions = summary.totalQuestions,
                maxStreak = summary.maxStreak,
                won = summary.won,
                xpEarned = summary.xpEarned,
                scienceCorrect = scienceCorrect,
                logicCorrect = logicCorrect,
                newBadges = badgeIds
            )
            if (summary.mode == com.example.model.GameMode.QUESTION_OF_DAY) {
                prefsStore.markQuestionOfTheDayCompleted(today)
            }
            val cloudSuccess = if (!currentUserId.isNullOrBlank()) {
                firestoreRepo.recordMatchToCloud(
                    mode = summary.mode.id,
                    score = summary.score,
                    correctCount = summary.correctCount,
                    totalQuestions = summary.totalQuestions,
                    maxStreak = summary.maxStreak,
                    won = summary.won,
                    xpEarned = summary.xpEarned,
                    newBadges = badgeIds.toList()
                ).isSuccess
            } else false

            db.localMatchDao().insertMatch(
                LocalMatchEntity(
                    modeId = summary.mode.id,
                    score = summary.score,
                    correctCount = summary.correctCount,
                    totalQuestions = summary.totalQuestions,
                    maxStreak = summary.maxStreak,
                    won = summary.won,
                    xpEarned = summary.xpEarned,
                    syncedToCloud = cloudSuccess
                )
            )
        }
    }

    fun claimDailyChallenge(challenge: DailyChallengeState) {
        if (challenge.claimed || challenge.progress < challenge.target) return
        viewModelScope.launch {
            prefsStore.claimChallenge(challenge.id, challenge.rewardXp)
            if (!currentUserId.isNullOrBlank()) {
                firestoreRepo.recordMatchToCloud(
                    mode = "challenge_reward",
                    score = 0,
                    correctCount = 1,
                    totalQuestions = 1,
                    maxStreak = 1,
                    won = true,
                    xpEarned = challenge.rewardXp,
                    newBadges = emptyList()
                )
            }
            _statusBanner.value = "حصلت على +${challenge.rewardXp} نقطة خبرة!"
        }
    }

    fun sendFriendRequest(target: LeaderboardEntry) {
        viewModelScope.launch {
            val profile = activeDisplayProfile.value
            val res = firestoreRepo.sendFriendRequest(profile, target)
            _statusBanner.value = if (res.isSuccess) "تم إرسال طلب الصداقة إلى ${target.username}"
            else res.exceptionOrNull()?.localizedMessage ?: "تعذر إرسال الطلب"
        }
    }

    fun respondFriendRequest(requestId: String, accept: Boolean) {
        viewModelScope.launch {
            val res = firestoreRepo.respondToFriendRequest(requestId, accept)
            _statusBanner.value = if (res.isSuccess) {
                if (accept) "تم قبول الصداقة" else "تم رفض الطلب"
            } else "تعذر تحديث طلب الصداقة"
        }
    }

    fun reportPlayer(reportedUid: String, reason: String) {
        viewModelScope.launch {
            val res = firestoreRepo.submitReport(reportedUid, reason)
            _statusBanner.value = if (res.isSuccess) "تم إرسال البلاغ للمراجعة" else "تعذر إرسال البلاغ"
        }
    }

    fun blockPlayer(targetUid: String) {
        viewModelScope.launch {
            val res = firestoreRepo.blockUser(targetUid)
            _statusBanner.value = if (res.isSuccess) "تم حظر المستخدم" else "تعذر الحظر"
        }
    }

    // --- ADMIN ACTIONS ---

    fun loadAdminDashboard() {
        viewModelScope.launch {
            _adminLoading.value = true
            firestoreRepo.adminFetchAllQuestions().onSuccess { _adminQuestions.value = it }
            firestoreRepo.adminFetchAllUsers().onSuccess { _adminUsers.value = it }
            firestoreRepo.adminFetchReports().onSuccess { _adminReports.value = it }
            _adminLoading.value = false
        }
    }

    fun adminSaveQuestion(q: CloudQuestion) {
        viewModelScope.launch {
            val res = firestoreRepo.adminSaveQuestion(q)
            if (res.isSuccess) {
                _statusBanner.value = "تم حفظ السؤال السحابي بنجاح"
                loadAdminDashboard()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "فشل حفظ السؤال"
            }
        }
    }

    fun adminDeleteQuestion(questionId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.adminDeleteQuestion(questionId)
            if (res.isSuccess) {
                _statusBanner.value = "تم حذف السؤال"
                loadAdminDashboard()
            }
        }
    }

    fun adminToggleBan(userId: String, banned: Boolean) {
        viewModelScope.launch {
            val res = firestoreRepo.adminToggleUserBan(userId, banned)
            if (res.isSuccess) {
                _statusBanner.value = if (banned) "تم حظر الحساب" else "تم فك الحظر"
                loadAdminDashboard()
            }
        }
    }

    fun adminBroadcast(title: String, body: String) {
        viewModelScope.launch {
            val res = firestoreRepo.adminBroadcastAnnouncement(title, body)
            _statusBanner.value = if (res.isSuccess) "تم إرسال الإشعار لجميع اللاعبين" else "تعذر إرسال الإشعار"
        }
    }

    override fun onCleared() {
        super.onCleared()
        cloudJobs.forEach { it.cancel() }
    }
}
