package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.GameEngine
import com.example.model.Announcement
import com.example.model.UserProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.XpMiniHeader
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldCorrect
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.RoyalViolet

@Composable
fun HomeScreen(
    profile: UserProfile,
    isSignedIn: Boolean,
    announcements: List<Announcement>,
    qotdCompletedToday: Boolean,
    dailyPopupStreak: Int?,
    onDismissDailyPopup: () -> Unit,
    onQuickStart: () -> Unit,
    onSoloSetup: () -> Unit,
    onVsAiSetup: () -> Unit,
    onOnlineRandom: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onDailyChallenges: () -> Unit,
    onQuestionOfDay: () -> Unit,
    onGeniusMode: () -> Unit,
    onTournament: () -> Unit,
    onLeaderboard: () -> Unit,
    onProfile: () -> Unit,
    onAchievements: () -> Unit,
    onSettings: () -> Unit
) {
    val rank = GameEngine.rankForLevel(profile.level.toInt())

    if (dailyPopupStreak != null) {
        AlertDialog(
            onDismissRequest = onDismissDailyPopup,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = ChampionGold,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = { Text("مكافأة الدخول اليومي! 🎉") },
            text = {
                Text(
                    "أهلاً بك يا ${profile.username}! سجلت الدخول لليوم رقم $dailyPopupStreak على التوالي وحصلت على +${25 * dailyPopupStreak.coerceAtMost(7)} نقطة خبرة XP."
                )
            },
            confirmButton = {
                Button(onClick = onDismissDailyPopup) {
                    Text("رائع، لنبدأ!")
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar with Profile avatar, Rank, Settings
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onProfile)
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvatarBadge(avatarId = profile.avatarId, size = 48.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = profile.username,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            XpMiniHeader(
                                level = profile.level.toInt(),
                                rankTitle = rank.titleAr,
                                score = profile.totalPoints
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = onAchievements,
                            modifier = Modifier.testTag("home_achievements_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = "الإنجازات والجوائز",
                                tint = ChampionGold
                            )
                        }
                        IconButton(
                            onClick = onSettings,
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "الإعدادات"
                            )
                        }
                    }
                }
            }

            // Admin broadcast announcement banner if any
            if (announcements.isNotEmpty()) {
                item {
                    val latest = announcements.first()
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ChampionGold.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = ChampionGold
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(latest.title, style = MaterialTheme.typography.labelLarge, color = ChampionGold)
                                Text(latest.body, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            // Hero Arena Banner + Quick Play CTA
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(206.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_arena),
                            contentDescription = "ساحة تحدي الذكاء",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x88080D1A),
                                            Color(0xEE080D1A)
                                        )
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "IQ Challenge • اختبر ذكاءك",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "18 قسماً • 4 مستويات • تحديات فردية وجماعية",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color(0xFFCBD5E1)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isSignedIn) EmeraldCorrect.copy(alpha = 0.25f) else ElectricCyan.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = if (isSignedIn) "متصل" else "وضع أوفلاين",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSignedIn) EmeraldCorrect else ElectricCyan,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = onQuickStart,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCyan,
                                        contentColor = Color(0xFF001F2A)
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("start_play_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "ابدأ اللعب الآن",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Question of the day + Daily challenges row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeActionCard(
                        title = "سؤال اليوم",
                        subtitle = if (qotdCompletedToday) "مكتمل اليوم ✓" else "تحدي يومي خاص +XP",
                        icon = Icons.Rounded.Today,
                        accent = ChampionGold,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_qotd_card"),
                        onClick = onQuestionOfDay
                    )
                    ModeActionCard(
                        title = "التحديات اليومية",
                        subtitle = "مهام متجددة ومكافآت",
                        icon = Icons.Rounded.Bolt,
                        accent = NeonViolet,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_daily_challenges_card"),
                        onClick = onDailyChallenges
                    )
                }
            }

            item {
                Text(
                    text = "أوضاع اللعب والمنافسة",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Solo & VS Computer
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeActionCard(
                        title = "اللعب الفردي",
                        subtitle = "5 إلى 100 سؤال • أوفلاين",
                        icon = Icons.Rounded.SportsEsports,
                        accent = ElectricCyan,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_solo_card"),
                        onClick = onSoloSetup
                    )
                    ModeActionCard(
                        title = "ضد الكمبيوتر",
                        subtitle = "4 مستويات ذكاء اصطناعي",
                        icon = Icons.Rounded.SmartToy,
                        accent = EmeraldCorrect,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_vs_ai_card"),
                        onClick = onVsAiSetup
                    )
                }
            }

            // Online Random & Rooms
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeActionCard(
                        title = "اللعب أونلاين",
                        subtitle = "منافس عشوائي أو مواجهة سريعة",
                        icon = Icons.Rounded.Groups,
                        accent = RoyalViolet,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_online_card"),
                        onClick = onOnlineRandom
                    )
                    ModeActionCard(
                        title = "إنشاء غرفة خاصة",
                        subtitle = "حتى 8 لاعبين مع الأصدقاء",
                        icon = Icons.Rounded.AddCircle,
                        accent = Color(0xFFEC4899),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_create_room_card"),
                        onClick = onCreateRoom
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeActionCard(
                        title = "الانضمام إلى غرفة",
                        subtitle = "أدخل الكود أو شاهد البث المباشر",
                        icon = Icons.AutoMirrored.Rounded.Login,
                        accent = Color(0xFF0EA5E9),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_join_room_card"),
                        onClick = onJoinRoom
                    )
                    ModeActionCard(
                        title = "وضع العبقري",
                        subtitle = "ألغاز منطقية صعبة بدون اختيارات",
                        icon = Icons.Rounded.Psychology,
                        accent = Color(0xFFF97316),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_genius_card"),
                        onClick = onGeniusMode
                    )
                }
            }

            // Tournament & Leaderboard & Profile
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeActionCard(
                        title = "نظام البطولة",
                        subtitle = "بطولة خروج المغلوب 3 جولات",
                        icon = Icons.Rounded.EmojiEvents,
                        accent = ChampionGold,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_tournament_card"),
                        onClick = onTournament
                    )
                    ModeActionCard(
                        title = "ترتيب اللاعبين",
                        subtitle = "عالمياً • مصر • الأصدقاء",
                        icon = Icons.Rounded.Leaderboard,
                        accent = EmeraldCorrect,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_leaderboard_card"),
                        onClick = onLeaderboard
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeActionCard(
                        title = "الملف الشخصي",
                        subtitle = "الإحصائيات، السجل، والأصدقاء",
                        icon = Icons.Rounded.Person,
                        accent = ElectricCyan,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_profile_card"),
                        onClick = onProfile
                    )
                    ModeActionCard(
                        title = "الإنجازات والجوائز",
                        subtitle = "شاراتك المفتوحة: ${profile.unlockedBadges.size}",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = NeonViolet,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_badges_card"),
                        onClick = onAchievements
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ModeActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(114.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
