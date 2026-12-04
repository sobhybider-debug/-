package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.FriendRequest
import com.example.model.LeaderboardEntry
import com.example.ui.components.AvatarBadge
import com.example.ui.components.GoogleSignInGateCard
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralWrong
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldCorrect
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(
    isSignedIn: Boolean,
    currentUserId: String?,
    blockedUids: List<String>,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    friendRequests: List<FriendRequest>,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAddFriend: (LeaderboardEntry) -> Unit,
    onReportPlayer: (String, String) -> Unit,
    onBlockPlayer: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableIntStateOf(0) }
    var sortBy by remember { mutableIntStateOf(0) } // 0: Points, 1: Accuracy, 2: Streak, 3: Matches
    var reportTarget by remember { mutableStateOf<LeaderboardEntry?>(null) }
    var reportReason by remember { mutableStateOf("") }

    val tabs = listOf("العالمي", "مصر 🇪🇬", "الأصدقاء", "الأسبوع", "الشهر")

    val acceptedFriendUids = remember(friendRequests, currentUserId) {
        friendRequests
            .filter { it.status == "accepted" }
            .flatMap { it.memberUids }
            .filter { it != currentUserId }
            .toSet()
    }

    if (reportTarget != null) {
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            title = { Text("الإبلاغ عن ${reportTarget?.username}") },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    label = { Text("سبب البلاغ") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    reportTarget?.let { onReportPlayer(it.userId, reportReason) }
                    reportTarget = null
                    reportReason = ""
                }) { Text("إرسال") }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }) { Text("إلغاء") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ترتيب اللاعبين") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!isSignedIn) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    GoogleSignInGateCard(
                        title = "سجّل الدخول لعرض ترتيب اللاعبين",
                        onAuthSuccess = onAuthSuccess,
                        onAuthError = onAuthError,
                        modifier = Modifier.widthIn(max = 520.dp)
                    )
                }
                return@Column
            }

            ScrollableTabRow(selectedTabIndex = selectedTab, modifier = Modifier.widthIn(max = 640.dp)) {
                tabs.forEachIndexed { idx, title ->
                    Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title) })
                }
            }

            Row(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("النقاط", "الدقة%", "السلسلة", "المباريات").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = sortBy == idx,
                        onClick = { sortBy = idx },
                        label = { Text(label) }
                    )
                }
            }

            when (leaderboardState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        Text(leaderboardState.message, color = CoralWrong)
                    }
                }
                is UiState.Success -> {
                    val filtered = leaderboardState.data
                        .filter { it.userId !in blockedUids }
                        .filter {
                            when (selectedTab) {
                                1 -> it.country.equals("EG", ignoreCase = true)
                                2 -> it.userId == currentUserId || it.userId in acceptedFriendUids
                                else -> true
                            }
                        }
                        .sortedByDescending { entry ->
                            when (selectedTab) {
                                3 -> entry.weeklyPoints
                                4 -> entry.monthlyPoints
                                else -> when (sortBy) {
                                    1 -> if (entry.totalAnswers > 0) (entry.correctAnswers * 100L / entry.totalAnswers) else 0L
                                    2 -> entry.bestStreak
                                    3 -> entry.matchesPlayed
                                    else -> entry.totalPoints
                                }
                            }
                        }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(filtered, key = { _, item -> item.userId }) { index, entry ->
                            val acc = if (entry.totalAnswers > 0) (entry.correctAnswers * 100 / entry.totalAnswers).toInt() else 0
                            val pts = when (selectedTab) {
                                3 -> entry.weeklyPoints
                                4 -> entry.monthlyPoints
                                else -> entry.totalPoints
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (entry.userId == currentUserId)
                                        ElectricCyan.copy(alpha = 0.16f)
                                    else
                                        MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "#${index + 1}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (index < 3) ChampionGold else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        AvatarBadge(entry.avatarId, size = 42.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(entry.username, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "المستوى ${entry.level} • دقة $acc% • سلسلة ${entry.bestStreak}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "$pts",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = EmeraldCorrect,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (entry.userId != currentUserId) {
                                            if (entry.userId !in acceptedFriendUids) {
                                                IconButton(onClick = { onAddFriend(entry) }) {
                                                    Icon(Icons.Rounded.PersonAdd, contentDescription = "إضافة صديق", tint = ElectricCyan)
                                                }
                                            }
                                            IconButton(onClick = { reportTarget = entry }) {
                                                Icon(Icons.Rounded.Flag, contentDescription = "إبلاغ", tint = ChampionGold)
                                            }
                                            IconButton(onClick = { onBlockPlayer(entry.userId) }) {
                                                Icon(Icons.Rounded.Block, contentDescription = "حظر", tint = CoralWrong)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
