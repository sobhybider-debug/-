package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.local.LocalAppPreferences
import com.example.data.local.LocalMatchEntity
import com.example.data.remote.signOutFromFirebase
import com.example.domain.GameEngine
import com.example.model.AvatarCatalog
import com.example.model.FriendRequest
import com.example.model.GameMode
import com.example.model.LeaderboardEntry
import com.example.model.MatchRecord
import com.example.model.UserProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.GoogleSignInGateCard
import com.example.ui.components.StatPill
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralWrong
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldCorrect
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    isSignedIn: Boolean,
    profile: UserProfile,
    localMatches: List<LocalMatchEntity>,
    cloudMatches: List<MatchRecord>,
    friendRequests: List<FriendRequest>,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onSaveProfile: (String, String, String) -> Unit,
    onSendFriendRequest: (LeaderboardEntry) -> Unit,
    onRespondFriendRequest: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var tabIndex by remember { mutableIntStateOf(0) }
    var editUsername by remember(profile.username) { mutableStateOf(profile.username) }
    var editAvatar by remember(profile.avatarId) { mutableStateOf(profile.avatarId) }
    var editCountry by remember(profile.country) { mutableStateOf(profile.country) }
    var friendSearch by remember { mutableStateOf("") }

    val rank = GameEngine.rankForLevel(profile.level.toInt())
    val xpProgress = GameEngine.xpProgressInCurrentLevel(profile.xp)
    val winRate = if (profile.matchesPlayed > 0) (profile.wins * 100 / profile.matchesPlayed).toInt() else 0
    val accuracy = if (profile.totalAnswers > 0) (profile.correctAnswers * 100 / profile.totalAnswers).toInt() else 0

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الملف الشخصي") },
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
            TabRow(selectedTabIndex = tabIndex, modifier = Modifier.widthIn(max = 640.dp)) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("بياناتي") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("السجل") })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("الأصدقاء") })
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (tabIndex) {
                    0 -> {
                        if (!isSignedIn) {
                            item {
                                GoogleSignInGateCard(
                                    title = "اربط حسابك بحساب Google",
                                    subtitle = "احفظ نقاطك ومستواك وإنجازاتك في السحابة والعب مع أصدقائك أونلاين.",
                                    onAuthSuccess = onAuthSuccess,
                                    onAuthError = onAuthError
                                )
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AvatarBadge(profile.avatarId, size = 72.dp, borderColor = rank.color)
                                    Text(profile.username, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "المستوى ${profile.level} • ${rank.titleAr} (${profile.xp} XP)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = rank.color
                                    )
                                    LinearProgressIndicator(
                                        progress = { xpProgress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StatPill("النقاط", "${profile.totalPoints}", ElectricCyan, Modifier.weight(1f))
                                        StatPill("الانتصارات", "${profile.wins}", EmeraldCorrect, Modifier.weight(1f))
                                        StatPill("نسبة الفوز", "$winRate%", ChampionGold, Modifier.weight(1f))
                                        StatPill("الدقة", "$accuracy%", rank.color, Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("تخصيص الملف الشخصي", style = MaterialTheme.typography.titleMedium)
                                    OutlinedTextField(
                                        value = editUsername,
                                        onValueChange = { editUsername = it },
                                        label = { Text("اسم المستخدم") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("profile_username_input")
                                    )
                                    Text("اختر الصورة الرمزية:", style = MaterialTheme.typography.bodyMedium)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AvatarCatalog.avatars.forEach { (id, emoji) ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (editAvatar == id) ElectricCyan.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, if (editAvatar == id) ElectricCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                                modifier = Modifier.clickable { editAvatar = id }
                                            ) {
                                                Text(emoji, fontSize = 24.sp, modifier = Modifier.padding(10.dp))
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("EG" to "مصر 🇪🇬", "SA" to "السعودية 🇸🇦", "AE" to "الإمارات 🇦🇪", "GLOBAL" to "عالمي 🌍").forEach { (code, label) ->
                                            FilterChip(
                                                selected = editCountry == code,
                                                onClick = { editCountry = code },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { onSaveProfile(editUsername, editAvatar, editCountry) },
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_button")
                                    ) {
                                        Text("حفظ التعديلات")
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (isSignedIn && cloudMatches.isNotEmpty()) {
                            items(cloudMatches, key = { it.id }) { m ->
                                MatchHistoryRow(
                                    modeTitle = GameMode.fromId(m.mode).titleAr,
                                    score = m.score.toInt(),
                                    correct = m.correctCount.toInt(),
                                    total = m.totalQuestions.toInt(),
                                    won = m.won,
                                    xp = m.xpEarned.toInt()
                                )
                            }
                        } else if (localMatches.isNotEmpty()) {
                            items(localMatches, key = { it.localId }) { m ->
                                MatchHistoryRow(
                                    modeTitle = GameMode.fromId(m.modeId).titleAr,
                                    score = m.score,
                                    correct = m.correctCount,
                                    total = m.totalQuestions,
                                    won = m.won,
                                    xp = m.xpEarned
                                )
                            }
                        } else {
                            item {
                                Text("لا توجد مباريات مسجلة بعد. ابدأ أول تحدٍ الآن!", style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }

                    2 -> {
                        if (!isSignedIn) {
                            item {
                                GoogleSignInGateCard(
                                    title = "سجّل الدخول لإدارة الأصدقاء",
                                    onAuthSuccess = onAuthSuccess,
                                    onAuthError = onAuthError
                                )
                            }
                        } else {
                            val pendingIncoming = friendRequests.filter { it.status == "pending" && it.toUid == profile.userId }
                            val accepted = friendRequests.filter { it.status == "accepted" }

                            if (pendingIncoming.isNotEmpty()) {
                                item { Text("طلبات الصداقة الواردة", style = MaterialTheme.typography.titleMedium) }
                                items(pendingIncoming, key = { it.id }) { req ->
                                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                AvatarBadge(req.fromAvatarId, size = 38.dp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(req.fromUsername, style = MaterialTheme.typography.titleMedium)
                                            }
                                            Row {
                                                IconButton(onClick = { onRespondFriendRequest(req.id, true) }) {
                                                    Icon(Icons.Rounded.Check, contentDescription = "قبول", tint = EmeraldCorrect)
                                                }
                                                IconButton(onClick = { onRespondFriendRequest(req.id, false) }) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "رفض", tint = CoralWrong)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Text("الأصدقاء (${accepted.size})", style = MaterialTheme.typography.titleMedium)
                            }
                            if (accepted.isEmpty()) {
                                item { Text("لم تضف أصدقاء بعد. ابحث باسم المستخدم أدناه!", style = MaterialTheme.typography.bodyMedium) }
                            } else {
                                items(accepted, key = { it.id }) { fr ->
                                    val friendName = if (fr.fromUid == profile.userId) fr.toUsername else fr.fromUsername
                                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(friendName, style = MaterialTheme.typography.titleMedium)
                                            Text("صديق ✓", color = EmeraldCorrect, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }

                            item {
                                OutlinedTextField(
                                    value = friendSearch,
                                    onValueChange = { friendSearch = it },
                                    label = { Text("ابحث عن لاعب لإضافته بالاسم") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (leaderboardState is UiState.Success && friendSearch.isNotBlank()) {
                                val matches = leaderboardState.data.filter {
                                    it.userId != profile.userId && it.username.contains(friendSearch, ignoreCase = true)
                                }.take(8)
                                items(matches, key = { it.userId }) { entry ->
                                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                AvatarBadge(entry.avatarId, size = 36.dp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column {
                                                    Text(entry.username, style = MaterialTheme.typography.titleMedium)
                                                    Text(if (entry.online) "متصل الآن" else "غير متصل", style = MaterialTheme.typography.labelSmall, color = if (entry.online) EmeraldCorrect else MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            IconButton(onClick = { onSendFriendRequest(entry) }) {
                                                Icon(Icons.Rounded.PersonAdd, contentDescription = "إضافة", tint = ElectricCyan)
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

@Composable
private fun MatchHistoryRow(modeTitle: String, score: Int, correct: Int, total: Int, won: Boolean, xp: Int) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(modeTitle, style = MaterialTheme.typography.titleMedium)
                Text("الإجابات: $correct/$total • +$xp XP", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("$score نقطة", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                Text(if (won) "فوز" else "خسارة", style = MaterialTheme.typography.labelLarge, color = if (won) EmeraldCorrect else CoralWrong)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: LocalAppPreferences,
    isSignedIn: Boolean,
    isAdmin: Boolean,
    onDarkThemeChanged: (Boolean) -> Unit,
    onSoundChanged: (Boolean) -> Unit,
    onVibrationChanged: (Boolean) -> Unit,
    onLanguageChanged: (String) -> Unit,
    onOpenAdmin: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onSignedOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الإعدادات") },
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
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SettingToggleRow("الوضع الداكن (Dark Mode)", prefs.isDarkTheme, onDarkThemeChanged)
                            SettingToggleRow("المؤثرات الصوتية", prefs.soundEnabled, onSoundChanged)
                            SettingToggleRow("الاهتزاز التفاعلي", prefs.vibrationEnabled, onVibrationChanged)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("لغة الواجهة (RTL / LTR)", style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = prefs.languageCode == "ar",
                                        onClick = { onLanguageChanged("ar") },
                                        label = { Text("العربية") }
                                    )
                                    FilterChip(
                                        selected = prefs.languageCode == "en",
                                        onClick = { onLanguageChanged("en") },
                                        label = { Text("English") }
                                    )
                                }
                            }
                        }
                    }
                }

                if (isAdmin) {
                    item {
                        Button(
                            onClick = onOpenAdmin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("open_admin_panel_button")
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("لوحة تحكم الإدارة (Admin)")
                        }
                    }
                }

                if (!isSignedIn) {
                    item {
                        GoogleSignInGateCard(
                            title = "تسجيل الدخول بحساب Google",
                            subtitle = "اربط حسابك لمزامنة النتائج والوصول للغرف الجماعية ولوحة الترتيب.",
                            onAuthSuccess = onAuthSuccess,
                            onAuthError = onAuthError
                        )
                    }
                } else {
                    item {
                        OutlinedButton(
                            onClick = {
                                signOutFromFirebase(credentialManager, scope) {
                                    onSignedOut()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CoralWrong)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تسجيل الخروج", color = CoralWrong)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
