package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesStore
import com.example.data.remote.IqFirestoreRepository
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.authStateFlow
import com.example.domain.GameEngine
import com.example.domain.SoundEffectsManager
import com.example.model.DifficultyLevel
import com.example.model.GameMode
import com.example.model.MatchConfig
import com.example.model.QuestionCategory
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.DailyChallengesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MultiplayerHubScreen
import com.example.ui.screens.OnlineSubScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuizPlayScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SetupMatchScreen
import com.example.ui.screens.TournamentScreen
import com.example.ui.theme.IqChallengeTheme
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MultiplayerUiState
import com.example.ui.viewmodel.MultiplayerViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private sealed interface AppRoute {
    data object Home : AppRoute
    data class SetupMatch(val mode: GameMode) : AppRoute
    data object QuizPlay : AppRoute
    data object Tournament : AppRoute
    data class Online(val initialSubScreen: OnlineSubScreen = OnlineSubScreen.HUB) : AppRoute
    data object Leaderboard : AppRoute
    data object DailyChallenges : AppRoute
    data object Achievements : AppRoute
    data object Profile : AppRoute
    data object Settings : AppRoute
    data object Admin : AppRoute
}

private data class BottomNavTab(
    val route: AppRoute,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IqChallengeAppRoot()
        }
    }
}

@Composable
private fun IqChallengeAppRoot() {
    val context = LocalContext.current.applicationContext
    val db = remember(context) { AppDatabase.getInstance(context) }
    val prefsStore = remember(context) { PreferencesStore(context) }
    val firestoreRepo = remember(context) { IqFirestoreRepository(context) }
    val soundManager = remember { SoundEffectsManager() }

    DisposableEffect(Unit) {
        onDispose { soundManager.release() }
    }

    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    val authUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val currentUid = authUser?.uid
    val isSignedIn = currentUid != null

    val mainViewModel: MainViewModel = viewModel(
        key = "main_${currentUid ?: "guest"}",
        factory = viewModelFactory {
            initializer { MainViewModel(db, prefsStore, firestoreRepo, currentUid) }
        }
    )

    val gameViewModel: GameViewModel = viewModel(
        key = "game_session",
        factory = viewModelFactory {
            initializer { GameViewModel(db, soundManager) }
        }
    )

    val multiplayerViewModel: MultiplayerViewModel? = if (currentUid != null) {
        viewModel(
            key = "mp_$currentUid",
            factory = viewModelFactory {
                initializer { MultiplayerViewModel(db, firestoreRepo, soundManager, currentUid) }
            }
        )
    } else null

    val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
    val profile by mainViewModel.activeDisplayProfile.collectAsStateWithLifecycle()
    val localMatches by mainViewModel.localMatches.collectAsStateWithLifecycle()
    val cloudMatches by mainViewModel.cloudMatches.collectAsStateWithLifecycle()
    val leaderboardState by mainViewModel.leaderboardState.collectAsStateWithLifecycle()
    val friendRequests by mainViewModel.friendRequests.collectAsStateWithLifecycle()
    val announcements by mainViewModel.announcements.collectAsStateWithLifecycle()
    val dailyChallenges by mainViewModel.dailyChallenges.collectAsStateWithLifecycle()
    val dailyPopupStreak by mainViewModel.dailyLoginPopupStreak.collectAsStateWithLifecycle()
    val isAdmin by mainViewModel.isAdmin.collectAsStateWithLifecycle()
    val statusBanner by mainViewModel.statusBanner.collectAsStateWithLifecycle()

    val adminQuestions by mainViewModel.adminQuestions.collectAsStateWithLifecycle()
    val adminUsers by mainViewModel.adminUsers.collectAsStateWithLifecycle()
    val adminReports by mainViewModel.adminReports.collectAsStateWithLifecycle()
    val adminLoading by mainViewModel.adminLoading.collectAsStateWithLifecycle()

    val gameState by gameViewModel.state.collectAsStateWithLifecycle()
    val mpState = multiplayerViewModel?.state?.collectAsStateWithLifecycle()?.value ?: MultiplayerUiState()

    LaunchedEffect(prefs.soundEnabled, prefs.unlockedBadges, profile.totalPoints, currentUid) {
        gameViewModel.configureEnvironment(
            soundEnabled = prefs.soundEnabled,
            existingBadges = prefs.unlockedBadges,
            totalPoints = profile.totalPoints,
            onMatchFinished = { summary, sciCount, logicCount ->
                mainViewModel.persistFinishedMatch(summary, sciCount, logicCount)
            }
        )
    }

    LaunchedEffect(multiplayerViewModel, prefs.soundEnabled, currentUid) {
        multiplayerViewModel?.configureCallbacks(
            soundEnabled = prefs.soundEnabled,
            onMatchFinished = { summary ->
                mainViewModel.persistFinishedMatch(summary, scienceCorrect = 0, logicCorrect = 0)
            }
        )
    }

    var currentRoute by remember { mutableStateOf<AppRoute>(AppRoute.Home) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearBanner()
        }
    }

    LaunchedEffect(mpState.errorMessage, mpState.statusMessage) {
        val msg = mpState.errorMessage ?: mpState.statusMessage
        if (!msg.isNullOrBlank() && currentRoute !is AppRoute.Online) {
            snackbarHostState.showSnackbar(msg)
            multiplayerViewModel?.clearMessages()
        }
    }

    val layoutDir = if (prefs.languageCode == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    val todayKey = remember { GameEngine.todayKey() }
    val qotdCompletedToday = prefs.lastQotdDay == todayKey

    val navTabs = remember {
        listOf(
            BottomNavTab(AppRoute.Home, "الرئيسية", Icons.Rounded.Home, "nav_home"),
            BottomNavTab(AppRoute.DailyChallenges, "التحديات", Icons.Rounded.Bolt, "nav_challenges"),
            BottomNavTab(AppRoute.Online(OnlineSubScreen.HUB), "أونلاين", Icons.Rounded.Groups, "nav_online"),
            BottomNavTab(AppRoute.Leaderboard, "الترتيب", Icons.Rounded.Leaderboard, "nav_leaderboard"),
            BottomNavTab(AppRoute.Profile, "حسابي", Icons.Rounded.Person, "nav_profile")
        )
    }

    val showChromeNav = when (currentRoute) {
        AppRoute.Home,
        AppRoute.DailyChallenges,
        AppRoute.Leaderboard,
        AppRoute.Profile -> true
        is AppRoute.Online -> mpState.activeRoom == null && !mpState.isMatchmaking
        else -> false
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        IqChallengeTheme(darkTheme = prefs.isDarkTheme) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 840.dp

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (showChromeNav && !useRail) {
                            NavigationBar {
                                navTabs.forEach { tab ->
                                    val selected = isTabSelected(tab.route, currentRoute)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentRoute = tab.route },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (showChromeNav && useRail) {
                            NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                navTabs.forEach { tab ->
                                    val selected = isTabSelected(tab.route, currentRoute)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentRoute = tab.route },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (val route = currentRoute) {
                                AppRoute.Home -> {
                                    HomeScreen(
                                        profile = profile,
                                        isSignedIn = isSignedIn,
                                        announcements = announcements,
                                        qotdCompletedToday = qotdCompletedToday,
                                        dailyPopupStreak = dailyPopupStreak,
                                        onDismissDailyPopup = { mainViewModel.dismissDailyPopup() },
                                        onQuickStart = {
                                            gameViewModel.startOfflineMatch(
                                                MatchConfig(
                                                    mode = GameMode.SOLO,
                                                    categories = QuestionCategory.entries.toSet(),
                                                    difficulties = DifficultyLevel.entries.toSet(),
                                                    questionCount = 10,
                                                    timeLimitSec = 20
                                                )
                                            )
                                            currentRoute = AppRoute.QuizPlay
                                        },
                                        onSoloSetup = { currentRoute = AppRoute.SetupMatch(GameMode.SOLO) },
                                        onVsAiSetup = { currentRoute = AppRoute.SetupMatch(GameMode.VS_AI) },
                                        onOnlineRandom = { currentRoute = AppRoute.Online(OnlineSubScreen.HUB) },
                                        onCreateRoom = { currentRoute = AppRoute.Online(OnlineSubScreen.CREATE_ROOM) },
                                        onJoinRoom = { currentRoute = AppRoute.Online(OnlineSubScreen.JOIN_ROOM) },
                                        onDailyChallenges = { currentRoute = AppRoute.DailyChallenges },
                                        onQuestionOfDay = {
                                            gameViewModel.startQuestionOfTheDay()
                                            currentRoute = AppRoute.QuizPlay
                                        },
                                        onGeniusMode = { currentRoute = AppRoute.SetupMatch(GameMode.GENIUS) },
                                        onTournament = { currentRoute = AppRoute.Tournament },
                                        onLeaderboard = { currentRoute = AppRoute.Leaderboard },
                                        onProfile = { currentRoute = AppRoute.Profile },
                                        onAchievements = { currentRoute = AppRoute.Achievements },
                                        onSettings = { currentRoute = AppRoute.Settings }
                                    )
                                }

                                is AppRoute.SetupMatch -> {
                                    SetupMatchScreen(
                                        mode = route.mode,
                                        onBack = { currentRoute = AppRoute.Home },
                                        onStartMatch = { config ->
                                            gameViewModel.startOfflineMatch(config)
                                            currentRoute = AppRoute.QuizPlay
                                        }
                                    )
                                }

                                AppRoute.QuizPlay -> {
                                    QuizPlayScreen(
                                        state = gameState,
                                        onSelectOption = { gameViewModel.selectOption(it) },
                                        onUpdateGeniusText = { gameViewModel.updateGeniusText(it) },
                                        onSubmitGeniusText = { gameViewModel.submitGeniusTextAnswer() },
                                        onUseLifeline = { gameViewModel.useLifeline(it) },
                                        onNextQuestion = { gameViewModel.advanceToNextQuestion() },
                                        onPlayAgain = {
                                            if (gameState.tournamentActive) {
                                                gameViewModel.startTournament()
                                            } else {
                                                gameViewModel.startOfflineMatch(gameState.config)
                                            }
                                        },
                                        onNextTournamentRound = { nextRound ->
                                            gameViewModel.startTournamentRound(nextRound)
                                        },
                                        onExit = {
                                            gameViewModel.exitMatch()
                                            currentRoute = AppRoute.Home
                                        }
                                    )
                                }

                                AppRoute.Tournament -> {
                                    TournamentScreen(
                                        onStartTournament = {
                                            gameViewModel.startTournament()
                                            currentRoute = AppRoute.QuizPlay
                                        },
                                        onBack = { currentRoute = AppRoute.Home }
                                    )
                                }

                                is AppRoute.Online -> {
                                    MultiplayerHubScreen(
                                        isSignedIn = isSignedIn,
                                        profile = profile,
                                        state = mpState,
                                        initialSubScreen = route.initialSubScreen,
                                        onAuthSuccess = {},
                                        onAuthError = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        onStartMatchmaking = { quickDuel ->
                                            multiplayerViewModel?.startMatchmaking(profile, quickDuel)
                                        },
                                        onCancelMatchmaking = {
                                            multiplayerViewModel?.cancelMatchmaking()
                                        },
                                        onCreateRoom = { mode, isPublic, maxPlayers, qCount, cats, diffs, timeSec, speedPts ->
                                            multiplayerViewModel?.createRoom(
                                                profile = profile,
                                                mode = mode,
                                                isPublic = isPublic,
                                                maxPlayers = maxPlayers,
                                                questionCount = qCount,
                                                categories = cats,
                                                difficulties = diffs,
                                                timeLimitSec = timeSec,
                                                isSpeedPoints = speedPts
                                            )
                                        },
                                        onJoinByCode = { code, spectator ->
                                            multiplayerViewModel?.joinRoomByCode(code, profile, spectator)
                                        },
                                        onJoinById = { roomId, spectator ->
                                            multiplayerViewModel?.joinRoomById(roomId, profile, spectator)
                                        },
                                        onToggleReady = { ready ->
                                            multiplayerViewModel?.toggleReady(ready)
                                        },
                                        onHostStartMatch = {
                                            multiplayerViewModel?.hostStartMatch()
                                        },
                                        onHostNextQuestion = {
                                            multiplayerViewModel?.hostNextQuestionOrFinish()
                                        },
                                        onHostToggleAllowJoin = { allow ->
                                            multiplayerViewModel?.hostToggleAllowJoin(allow)
                                        },
                                        onHostKickPlayer = { targetUid ->
                                            multiplayerViewModel?.hostKickPlayer(targetUid)
                                        },
                                        onSubmitAnswer = { idx ->
                                            multiplayerViewModel?.submitAnswer(idx)
                                        },
                                        onSendChat = { text, reaction ->
                                            multiplayerViewModel?.sendChat(profile, text, reaction)
                                        },
                                        onRematch = {
                                            multiplayerViewModel?.rematch(profile)
                                        },
                                        onLeaveRoom = {
                                            multiplayerViewModel?.leaveActiveRoom()
                                        },
                                        onClearError = {
                                            multiplayerViewModel?.clearMessages()
                                        },
                                        onBack = { currentRoute = AppRoute.Home }
                                    )
                                }

                                AppRoute.Leaderboard -> {
                                    LeaderboardScreen(
                                        isSignedIn = isSignedIn,
                                        currentUserId = currentUid,
                                        blockedUids = profile.blockedUids,
                                        leaderboardState = leaderboardState,
                                        friendRequests = friendRequests,
                                        onAuthSuccess = {},
                                        onAuthError = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        onAddFriend = { target -> mainViewModel.sendFriendRequest(target) },
                                        onReportPlayer = { uid, reason -> mainViewModel.reportPlayer(uid, reason) },
                                        onBlockPlayer = { uid -> mainViewModel.blockPlayer(uid) },
                                        onBack = { currentRoute = AppRoute.Home }
                                    )
                                }

                                AppRoute.DailyChallenges -> {
                                    DailyChallengesScreen(
                                        challenges = dailyChallenges,
                                        qotdCompletedToday = qotdCompletedToday,
                                        onPlayQotd = {
                                            gameViewModel.startQuestionOfTheDay()
                                            currentRoute = AppRoute.QuizPlay
                                        },
                                        onClaimChallenge = { mainViewModel.claimDailyChallenge(it) },
                                        onBack = { currentRoute = AppRoute.Home }
                                    )
                                }

                                AppRoute.Achievements -> {
                                    AchievementsScreen(
                                        unlockedBadgeIds = profile.unlockedBadges.toSet(),
                                        dailyStreak = profile.dailyStreak.toInt(),
                                        onBack = { currentRoute = AppRoute.Home }
                                    )
                                }

                                AppRoute.Profile -> {
                                    ProfileScreen(
                                        isSignedIn = isSignedIn,
                                        profile = profile,
                                        localMatches = localMatches,
                                        cloudMatches = cloudMatches,
                                        friendRequests = friendRequests,
                                        leaderboardState = leaderboardState,
                                        onAuthSuccess = {},
                                        onAuthError = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        onSaveProfile = { name, avatar, country ->
                                            mainViewModel.saveProfile(name, avatar, country)
                                        },
                                        onSendFriendRequest = { target ->
                                            mainViewModel.sendFriendRequest(target)
                                        },
                                        onRespondFriendRequest = { reqId, accept ->
                                            mainViewModel.respondFriendRequest(reqId, accept)
                                        },
                                        onBack = { currentRoute = AppRoute.Home }
                                    )
                                }

                                AppRoute.Settings -> {
                                    SettingsScreen(
                                        prefs = prefs,
                                        isSignedIn = isSignedIn,
                                        isAdmin = isAdmin,
                                        onDarkThemeChanged = { mainViewModel.setDarkTheme(it) },
                                        onSoundChanged = { mainViewModel.setSoundEnabled(it) },
                                        onVibrationChanged = { mainViewModel.setVibrationEnabled(it) },
                                        onLanguageChanged = { mainViewModel.setLanguage(it) },
                                        onOpenAdmin = { currentRoute = AppRoute.Admin },
                                        onAuthSuccess = {},
                                        onAuthError = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        onSignedOut = {
                                            multiplayerViewModel?.leaveActiveRoom()
                                            currentRoute = AppRoute.Home
                                        },
                                        onBack = { currentRoute = AppRoute.Home }
                                    )
                                }

                                AppRoute.Admin -> {
                                    AdminDashboardScreen(
                                        questions = adminQuestions,
                                        users = adminUsers,
                                        reports = adminReports,
                                        publicRooms = mpState.publicRooms,
                                        isLoading = adminLoading,
                                        onRefresh = { mainViewModel.loadAdminDashboard() },
                                        onSaveQuestion = { mainViewModel.adminSaveQuestion(it) },
                                        onDeleteQuestion = { mainViewModel.adminDeleteQuestion(it) },
                                        onToggleBan = { uid, banned -> mainViewModel.adminToggleBan(uid, banned) },
                                        onBroadcastAnnouncement = { title, body -> mainViewModel.adminBroadcast(title, body) },
                                        onBack = { currentRoute = AppRoute.Settings }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun isTabSelected(tabRoute: AppRoute, currentRoute: AppRoute): Boolean {
    return when {
        tabRoute is AppRoute.Online && currentRoute is AppRoute.Online -> true
        else -> tabRoute == currentRoute
    }
}
