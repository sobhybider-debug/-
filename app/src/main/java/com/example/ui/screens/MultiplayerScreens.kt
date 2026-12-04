package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.DifficultyLevel
import com.example.model.QuestionCategory
import com.example.model.QuizRoom
import com.example.model.UserProfile
import com.example.ui.components.AnimatedTimerRing
import com.example.ui.components.AvatarBadge
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.GoogleSignInGateCard
import com.example.ui.components.StatPill
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralWrong
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldCorrect
import com.example.ui.theme.RoyalViolet
import com.example.ui.viewmodel.MultiplayerUiState
import kotlin.math.roundToInt

enum class OnlineSubScreen { HUB, CREATE_ROOM, JOIN_ROOM }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiplayerHubScreen(
    isSignedIn: Boolean,
    profile: UserProfile,
    state: MultiplayerUiState,
    initialSubScreen: OnlineSubScreen = OnlineSubScreen.HUB,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onStartMatchmaking: (Boolean) -> Unit,
    onCancelMatchmaking: () -> Unit,
    onCreateRoom: (
        mode: String,
        isPublic: Boolean,
        maxPlayers: Int,
        questionCount: Int,
        categories: List<QuestionCategory>,
        difficulties: List<DifficultyLevel>,
        timeLimitSec: Int,
        isSpeedPoints: Boolean
    ) -> Unit,
    onJoinByCode: (String, Boolean) -> Unit,
    onJoinById: (String, Boolean) -> Unit,
    onToggleReady: (Boolean) -> Unit,
    onHostStartMatch: () -> Unit,
    onHostNextQuestion: () -> Unit,
    onHostToggleAllowJoin: (Boolean) -> Unit,
    onHostKickPlayer: (String) -> Unit,
    onSubmitAnswer: (Int) -> Unit,
    onSendChat: (String, String?) -> Unit,
    onRematch: () -> Unit,
    onLeaveRoom: () -> Unit,
    onClearError: () -> Unit,
    onBack: () -> Unit
) {
    var subScreen by remember(initialSubScreen) { mutableStateOf(initialSubScreen) }

    if (!isSignedIn) {
        BackHandler(onBack = onBack)
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("اللعب الجماعي أونلاين") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                GoogleSignInGateCard(
                    onAuthSuccess = onAuthSuccess,
                    onAuthError = onAuthError,
                    modifier = Modifier.widthIn(max = 520.dp)
                )
            }
        }
        return
    }

    // If inside an active room, show Room Lobby / Playing / Result
    val activeRoom = state.activeRoom
    if (activeRoom != null) {
        RoomSessionScreen(
            room = activeRoom,
            profile = profile,
            state = state,
            onToggleReady = onToggleReady,
            onHostStartMatch = onHostStartMatch,
            onHostNextQuestion = onHostNextQuestion,
            onHostToggleAllowJoin = onHostToggleAllowJoin,
            onHostKickPlayer = onHostKickPlayer,
            onSubmitAnswer = onSubmitAnswer,
            onSendChat = onSendChat,
            onRematch = onRematch,
            onLeaveRoom = onLeaveRoom
        )
        return
    }

    if (state.isMatchmaking) {
        BackHandler { onCancelMatchmaking() }
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (state.matchmakingQuickDuel) "المواجهة السريعة" else "البحث عن منافس") },
                    navigationIcon = {
                        IconButton(onClick = onCancelMatchmaking) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "إلغاء")
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(64.dp), strokeWidth = 5.dp)
                    Text("جاري البحث عن منافس متاح بمستواك...", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "المستوى ${profile.level} • ${profile.totalPoints} نقطة",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = onCancelMatchmaking) {
                        Text("إلغاء البحث")
                    }
                }
            }
        }
        return
    }

    when (subScreen) {
        OnlineSubScreen.CREATE_ROOM -> {
            CreateRoomScreen(
                onBack = { subScreen = OnlineSubScreen.HUB },
                onCreate = onCreateRoom
            )
        }
        OnlineSubScreen.JOIN_ROOM -> {
            JoinRoomScreen(
                publicRooms = state.publicRooms,
                errorMessage = state.errorMessage,
                onClearError = onClearError,
                onJoinByCode = onJoinByCode,
                onJoinById = onJoinById,
                onBack = { subScreen = OnlineSubScreen.HUB }
            )
        }
        OnlineSubScreen.HUB -> {
            BackHandler(onBack = onBack)
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("الساحة الجماعية أونلاين") },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                            }
                        }
                    )
                }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!state.errorMessage.isNullOrBlank()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CoralWrong.copy(alpha = 0.16f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(state.errorMessage, color = CoralWrong, modifier = Modifier.weight(1f))
                                        TextButton(onClick = onClearError) { Text("إغلاق") }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onStartMatchmaking(false) }
                                    .testTag("online_random_1v1_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(36.dp))
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("تحدي 1 ضد 1 عشوائي", style = MaterialTheme.typography.titleLarge)
                                        Text("مطابقة تلقائية حسب المستوى والنقاط (10 أسئلة)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onStartMatchmaking(true) }
                                    .testTag("online_quick_duel_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(36.dp))
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("المواجهة السريعة (5 أسئلة)", style = MaterialTheme.typography.titleLarge)
                                        Text("مباراة خاطفة من 5 أسئلة بين لاعبين", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { subScreen = OnlineSubScreen.CREATE_ROOM },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("hub_create_room_button")
                                ) {
                                    Icon(Icons.Rounded.AddCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("إنشاء غرفة")
                                }
                                OutlinedButton(
                                    onClick = { subScreen = OnlineSubScreen.JOIN_ROOM },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("hub_join_room_button")
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("انضمام / مشاهدة")
                                }
                            }
                        }

                        item {
                            Text("الغرف العامة النشطة (${state.publicRooms.size})", style = MaterialTheme.typography.titleMedium)
                        }

                        if (state.publicRooms.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "لا توجد غرف عامة مفتوحة حالياً. أنشئ غرفة جديدة وادعُ أصدقاءك!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                            }
                        } else {
                            items(state.publicRooms, key = { it.id }) { room ->
                                PublicRoomCard(
                                    room = room,
                                    onJoin = { onJoinById(room.id, false) },
                                    onSpectate = { onJoinById(room.id, true) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicRoomCard(
    room: QuizRoom,
    onJoin: () -> Unit,
    onSpectate: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("غرفة ${room.roomCode} • ${room.questionCount} أسئلة", style = MaterialTheme.typography.titleMedium)
                Text(
                    "اللاعبون: ${room.memberUids.size}/${room.maxPlayers} • الحالة: ${if (room.status == "waiting") "في الانتظار" else "جارية"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (room.status == "waiting" && room.allowJoin) {
                    Button(onClick = onJoin) { Text("دخول") }
                }
                IconButton(onClick = onSpectate) {
                    Icon(Icons.Rounded.Visibility, contentDescription = "مشاهدة المباراة")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreateRoomScreen(
    onBack: () -> Unit,
    onCreate: (
        mode: String,
        isPublic: Boolean,
        maxPlayers: Int,
        questionCount: Int,
        categories: List<QuestionCategory>,
        difficulties: List<DifficultyLevel>,
        timeLimitSec: Int,
        isSpeedPoints: Boolean
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    var isPublic by remember { mutableStateOf(false) }
    var maxPlayers by remember { mutableIntStateOf(4) }
    var questionCount by remember { mutableIntStateOf(10) }
    var timeLimitSec by remember { mutableIntStateOf(20) }
    var isSpeedPoints by remember { mutableStateOf(true) }
    var selectedCategories by remember { mutableStateOf(QuestionCategory.entries.take(6).toSet()) }
    var selectedDifficulties by remember { mutableStateOf(setOf(DifficultyLevel.EASY, DifficultyLevel.MEDIUM)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إنشاء غرفة جديدة") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("غرفة عامة (تظهر للجميع)", style = MaterialTheme.typography.titleMedium)
                                Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                            }
                            Text("الحد الأقصى للاعبين: $maxPlayers (من 2 إلى 8)", style = MaterialTheme.typography.titleMedium)
                            Slider(
                                value = maxPlayers.toFloat(),
                                onValueChange = { maxPlayers = it.roundToInt() },
                                valueRange = 2f..8f,
                                steps = 5
                            )
                            Text("عدد الأسئلة: $questionCount", style = MaterialTheme.typography.titleMedium)
                            Slider(
                                value = questionCount.toFloat(),
                                onValueChange = { questionCount = it.roundToInt() },
                                valueRange = 5f..50f,
                                steps = 8
                            )
                            Text("وقت كل سؤال", style = MaterialTheme.typography.titleMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(10, 15, 20, 30, 45, 60).forEach { sec ->
                                    FilterChip(
                                        selected = timeLimitSec == sec,
                                        onClick = { timeLimitSec = sec },
                                        label = { Text("$sec ث") }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("نقاط إضافية للسرعة", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = isSpeedPoints, onCheckedChange = { isSpeedPoints = it })
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("الأقسام المختارة (${selectedCategories.size})", style = MaterialTheme.typography.titleMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                QuestionCategory.entries.forEach { cat ->
                                    val sel = cat in selectedCategories
                                    FilterChip(
                                        selected = sel,
                                        onClick = {
                                            selectedCategories = if (sel && selectedCategories.size > 1) selectedCategories - cat else selectedCategories + cat
                                        },
                                        label = { Text(cat.titleAr) }
                                    )
                                }
                            }
                            Text("الصعوبة", style = MaterialTheme.typography.titleMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DifficultyLevel.entries.forEach { diff ->
                                    val sel = diff in selectedDifficulties
                                    FilterChip(
                                        selected = sel,
                                        onClick = {
                                            selectedDifficulties = if (sel && selectedDifficulties.size > 1) selectedDifficulties - diff else selectedDifficulties + diff
                                        },
                                        label = { Text(diff.titleAr) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            onCreate(
                                if (maxPlayers == 2 && !isPublic) "private" else "group",
                                isPublic,
                                maxPlayers,
                                questionCount,
                                selectedCategories.toList(),
                                selectedDifficulties.toList(),
                                timeLimitSec,
                                isSpeedPoints
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("confirm_create_room_button")
                    ) {
                        Text("إنشاء الغرفة وفتح الردهة", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JoinRoomScreen(
    publicRooms: List<QuizRoom>,
    errorMessage: String?,
    onClearError: () -> Unit,
    onJoinByCode: (String, Boolean) -> Unit,
    onJoinById: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var codeOrId by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الانضمام إلى غرفة") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("أدخل كود الغرفة أو معرف الدعوة", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = codeOrId,
                                onValueChange = { codeOrId = it; onClearError() },
                                label = { Text("مثال: IQ4821 أو معرف الغرفة") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("room_code_input")
                            )
                            if (!errorMessage.isNullOrBlank()) {
                                Text(errorMessage, color = CoralWrong, style = MaterialTheme.typography.bodyMedium)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        val clean = codeOrId.trim()
                                        if (clean.length > 8) onJoinById(clean, false) else onJoinByCode(clean, false)
                                    },
                                    enabled = codeOrId.trim().length >= 4,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("join_room_submit_button")
                                ) {
                                    Text("دخول كلاعب")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val clean = codeOrId.trim()
                                        if (clean.length > 8) onJoinById(clean, true) else onJoinByCode(clean, true)
                                    },
                                    enabled = codeOrId.trim().length >= 4,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text("مشاهدة فقط")
                                }
                            }
                        }
                    }
                }

                item {
                    Text("أو اختر من الغرف العامة:", style = MaterialTheme.typography.titleMedium)
                }

                items(publicRooms, key = { it.id }) { room ->
                    PublicRoomCard(
                        room = room,
                        onJoin = { onJoinById(room.id, false) },
                        onSpectate = { onJoinById(room.id, true) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoomSessionScreen(
    room: QuizRoom,
    profile: UserProfile,
    state: MultiplayerUiState,
    onToggleReady: (Boolean) -> Unit,
    onHostStartMatch: () -> Unit,
    onHostNextQuestion: () -> Unit,
    onHostToggleAllowJoin: (Boolean) -> Unit,
    onHostKickPlayer: (String) -> Unit,
    onSubmitAnswer: (Int) -> Unit,
    onSendChat: (String, String?) -> Unit,
    onRematch: () -> Unit,
    onLeaveRoom: () -> Unit
) {
    BackHandler(onBack = onLeaveRoom)
    val context = LocalContext.current
    val isHost = room.hostUid == profile.userId
    var chatInput by remember { mutableStateOf("") }

    if (room.status == "finished" && state.summary != null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (state.summary.won) ConfettiCelebrationOverlay()
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .padding(20.dp)
                    .widthIn(max = 540.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(56.dp))
                    Text(
                        text = if (state.summary.won) "فزت بالمركز الأول! 🏆" else "ترتيب الغرفة النهائي",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    state.roomPlayers.sortedByDescending { it.score }.forEachIndexed { idx, p ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (p.userId == profile.userId) ElectricCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("#${idx + 1}", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    AvatarBadge(p.avatarId, size = 34.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(p.username, style = MaterialTheme.typography.titleMedium)
                                }
                                Text("${p.score} نقطة", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                            }
                        }
                    }
                    Button(onClick = onRematch, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                        Icon(Icons.Rounded.Replay, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إعادة المباراة")
                    }
                    OutlinedButton(onClick = onLeaveRoom, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("مغادرة الغرفة")
                    }
                }
            }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("غرفة ${room.roomCode}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (state.isSpectator) "وضع المشاهدة المباشرة" else "${state.roomPlayers.size}/${room.maxPlayers} لاعبين",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onLeaveRoom) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "مغادرة")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "انضم معي في لعبة IQ Challenge – اختبر ذكاءك! كود الغرفة: ${room.roomCode} (معرف الغرفة: ${room.id})"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "دعوة صديق"))
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "مشاركة كود الغرفة")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (room.status == "waiting") {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("كود الغرفة: ${room.roomCode}", style = MaterialTheme.typography.headlineSmall, color = ElectricCyan)
                                Text("معرف الدعوة المباشر: ${room.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${room.questionCount} أسئلة • ${room.timeLimitSec} ثانية لكل سؤال", style = MaterialTheme.typography.bodyMedium)
                                if (isHost) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("السماح بدخول لاعبين جدد", style = MaterialTheme.typography.bodyMedium)
                                        Switch(checked = room.allowJoin, onCheckedChange = onHostToggleAllowJoin)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("اللاعبون في الغرفة", style = MaterialTheme.typography.titleMedium)
                    }

                    items(state.roomPlayers, key = { it.userId }) { player ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AvatarBadge(player.avatarId, size = 40.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = player.username + if (player.userId == room.hostUid) " (المضيف)" else "",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = if (player.ready) "جاهز ✓" else "غير جاهز",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (player.ready) EmeraldCorrect else ChampionGold
                                        )
                                    }
                                }
                                if (isHost && player.userId != profile.userId) {
                                    TextButton(onClick = { onHostKickPlayer(player.userId) }) {
                                        Text("طرد", color = CoralWrong)
                                    }
                                }
                            }
                        }
                    }

                    if (!state.isSpectator) {
                        val me = state.roomPlayers.firstOrNull { it.userId == profile.userId }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (!isHost) {
                                    Button(
                                        onClick = { onToggleReady(!(me?.ready ?: false)) },
                                        modifier = Modifier.weight(1f).height(50.dp)
                                    ) {
                                        Text(if (me?.ready == true) "إلغاء الجاهزية" else "أنا جاهز!")
                                    }
                                } else {
                                    Button(
                                        onClick = onHostStartMatch,
                                        enabled = state.roomPlayers.isNotEmpty(),
                                        modifier = Modifier.weight(1f).height(52.dp).testTag("host_start_room_button")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("بدء المباراة الآن")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // PLAYING SYNCHRONIZED MATCH
                    val qIdx = room.currentQuestionIndex.toInt()
                    val question = state.roomQuestions.getOrNull(qIdx)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatPill("السؤال", "${qIdx + 1}/${state.roomQuestions.size.coerceAtLeast(1)}", ElectricCyan)
                            AnimatedTimerRing(state.remainingSec, room.timeLimitSec.toInt())
                            StatPill("نقاطك", "${state.myScore}", ChampionGold)
                        }
                    }

                    // Live scoreboard strip
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.roomPlayers.take(4).forEach { p ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (p.userId == profile.userId) ElectricCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(p.username, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        Text("${p.score}", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                                    }
                                }
                            }
                        }
                    }

                    if (question != null) {
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = question.promptAr,
                                    style = MaterialTheme.typography.headlineSmall,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }

                        if (!state.isSpectator) {
                            items(question.optionsAr.size) { optIdx ->
                                val selected = state.selectedOptionIndex == optIdx
                                val revealed = state.hasAnsweredCurrent
                                val isCorrect = optIdx == question.correctIndex
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = when {
                                        !revealed -> MaterialTheme.colorScheme.surfaceVariant
                                        isCorrect -> EmeraldCorrect.copy(alpha = 0.24f)
                                        selected -> CoralWrong.copy(alpha = 0.24f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    },
                                    border = BorderStroke(
                                        1.5.dp,
                                        when {
                                            !revealed -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                            isCorrect -> EmeraldCorrect
                                            selected -> CoralWrong
                                            else -> Color.Transparent
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(enabled = !revealed) { onSubmitAnswer(optIdx) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(15.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(question.optionsAr[optIdx], style = MaterialTheme.typography.titleMedium)
                                        if (revealed && isCorrect) Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldCorrect)
                                        else if (revealed && selected) Icon(Icons.Rounded.Close, null, tint = CoralWrong)
                                    }
                                }
                            }
                        }

                        if (isHost) {
                            item {
                                Button(
                                    onClick = onHostNextQuestion,
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text(
                                        if (qIdx + 1 >= state.roomQuestions.size) "إنهاء المباراة وعرض الترتيب" else "الانتقال للسؤال التالي للجميع"
                                    )
                                }
                            }
                        }
                    }
                }

                // In-room Chat & Emoji Reactions
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("الدردشة والتفاعلات السريعة", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("🔥", "👏", "⚡", "🧠", "😄").forEach { emoji ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.clickable { onSendChat(emoji, emoji) }
                                    ) {
                                        Text(emoji, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                    }
                                }
                            }
                            state.roomMessages.takeLast(6).forEach { msg ->
                                Text(
                                    text = "${msg.senderName}: ${msg.text}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = chatInput,
                                    onValueChange = { chatInput = it },
                                    placeholder = { Text("اكتب رسالة...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (chatInput.isNotBlank()) {
                                            onSendChat(chatInput, null)
                                            chatInput = ""
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
