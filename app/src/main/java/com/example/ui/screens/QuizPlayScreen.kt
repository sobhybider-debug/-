package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExposurePlus2
import androidx.compose.material.icons.rounded.Filter2
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.GameMode
import com.example.model.LifelineType
import com.example.model.QuestionType
import com.example.ui.components.AnimatedTimerRing
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.StatPill
import com.example.ui.components.StreakChip
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralWrong
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldCorrect
import com.example.ui.theme.RoyalViolet
import com.example.ui.viewmodel.ActiveGameUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizPlayScreen(
    state: ActiveGameUiState,
    onSelectOption: (Int) -> Unit,
    onUpdateGeniusText: (String) -> Unit,
    onSubmitGeniusText: () -> Unit,
    onUseLifeline: (LifelineType) -> Unit,
    onNextQuestion: () -> Unit,
    onPlayAgain: () -> Unit,
    onNextTournamentRound: (Int) -> Unit,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    if (state.isFinished && state.summary != null) {
        MatchResultScreen(
            state = state,
            onPlayAgain = onPlayAgain,
            onNextTournamentRound = onNextTournamentRound,
            onExit = onExit
        )
        return
    }

    val question = state.currentQuestion
    val totalQ = state.questions.size.coerceAtLeast(1)
    val progress = ((state.currentIndex + 1).toFloat() / totalQ.toFloat()).coerceIn(0f, 1f)
    val hasAi = state.config.mode == GameMode.VS_AI || state.config.mode == GameMode.TOURNAMENT

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (state.tournamentActive) "${state.tournamentOpponentName} (الجولة ${state.tournamentRound})" else state.config.mode.titleAr,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "السؤال ${state.currentIndex + 1} من $totalQ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "خروج")
                    }
                },
                actions = {
                    StreakChip(streak = state.streak)
                    Spacer(modifier = Modifier.width(8.dp))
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
            if (question == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("جاري تحميل الأسئلة...", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }

                    // Score & Timer Header
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatPill(
                                label = "نقاطك",
                                value = "${state.playerScore}",
                                tint = ElectricCyan
                            )
                            AnimatedTimerRing(
                                remainingSec = state.remainingSec,
                                totalSec = state.totalSecForQuestion
                            )
                            if (hasAi) {
                                StatPill(
                                    label = "الكمبيوتر",
                                    value = "${state.aiScore}",
                                    tint = RoyalViolet
                                )
                            } else {
                                StatPill(
                                    label = "الصحيحة",
                                    value = "${state.correctCount}/${state.currentIndex + if (state.isAnswerRevealed) 1 else 0}",
                                    tint = EmeraldCorrect
                                )
                            }
                        }
                    }

                    if (hasAi && state.aiAnsweredThisRound) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RoyalViolet.copy(alpha = 0.16f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = RoyalViolet, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (state.aiCorrectThisRound == true) "أجاب الكمبيوتر بشكل صحيح!" else "أخطأ الكمبيوتر في هذا السؤال!",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }

                    // Question Prompt Card
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = question.category.accentColor.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = question.category.titleAr,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = question.category.accentColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = question.difficulty.badgeColor.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = question.difficulty.titleAr,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = question.difficulty.badgeColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                if (!question.imageUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = question.imageUrl,
                                        contentDescription = "صورة السؤال",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(170.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                Text(
                                    text = question.promptAr,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Lifelines bar (when not Genius open text or when applicable)
                    if (!state.isAnswerRevealed && state.config.mode != GameMode.QUESTION_OF_DAY) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LifelineChip(
                                    label = "50:50",
                                    icon = Icons.Rounded.Filter2,
                                    used = LifelineType.FIFTY_FIFTY in state.usedLifelines || question.optionsAr.size < 4 || question.type == QuestionType.GENIUS,
                                    active = false,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onUseLifeline(LifelineType.FIFTY_FIFTY) }
                                )
                                LifelineChip(
                                    label = "2x",
                                    icon = Icons.Rounded.ExposurePlus2,
                                    used = LifelineType.DOUBLE_POINTS in state.usedLifelines,
                                    active = state.doublePointsActive,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onUseLifeline(LifelineType.DOUBLE_POINTS) }
                                )
                                LifelineChip(
                                    label = "+15ث",
                                    icon = Icons.Rounded.AddAlarm,
                                    used = LifelineType.EXTEND_TIME in state.usedLifelines || state.totalSecForQuestion <= 0,
                                    active = false,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onUseLifeline(LifelineType.EXTEND_TIME) }
                                )
                                LifelineChip(
                                    label = "تخطي",
                                    icon = Icons.Rounded.SkipNext,
                                    used = LifelineType.SKIP in state.usedLifelines || state.questions.size <= 1,
                                    active = false,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onUseLifeline(LifelineType.SKIP) }
                                )
                            }
                        }
                    }

                    // Answer Input: Genius direct text OR Choice Cards
                    if (question.type == QuestionType.GENIUS && state.config.mode == GameMode.GENIUS) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = state.geniusTextAnswer,
                                    onValueChange = onUpdateGeniusText,
                                    enabled = !state.isAnswerRevealed,
                                    label = { Text("اكتب إجابتك الذكية هنا (وضع العبقري)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("genius_answer_input")
                                )
                                if (!state.isAnswerRevealed) {
                                    Button(
                                        onClick = onSubmitGeniusText,
                                        enabled = state.geniusTextAnswer.isNotBlank(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("genius_submit_button")
                                    ) {
                                        Text("تأكيد الإجابة")
                                    }
                                }
                            }
                        }
                    } else {
                        items(question.optionsAr.size) { index ->
                            if (index !in state.hiddenOptions) {
                                val optionText = question.optionsAr[index]
                                val isSelected = state.selectedOptionIndex == index
                                val isCorrectOpt = index == question.correctIndex
                                val bgColor by animateColorAsState(
                                    targetValue = when {
                                        !state.isAnswerRevealed -> MaterialTheme.colorScheme.surfaceVariant
                                        isCorrectOpt -> EmeraldCorrect.copy(alpha = 0.24f)
                                        isSelected && !isCorrectOpt -> CoralWrong.copy(alpha = 0.24f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    label = "option_bg"
                                )
                                val borderColor = when {
                                    !state.isAnswerRevealed -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    isCorrectOpt -> EmeraldCorrect
                                    isSelected && !isCorrectOpt -> CoralWrong
                                    else -> Color.Transparent
                                }
                                val scale by animateFloatAsState(
                                    targetValue = if (state.isAnswerRevealed && isCorrectOpt) 1.02f else 1f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "option_scale"
                                )

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = bgColor,
                                    border = BorderStroke(1.5.dp, borderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .scale(scale)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(enabled = !state.isAnswerRevealed) { onSelectOption(index) }
                                        .testTag("quiz_option_$index")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 15.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = optionText,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (state.isAnswerRevealed && isCorrectOpt) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "إجابة صحيحة", tint = EmeraldCorrect)
                                        } else if (state.isAnswerRevealed && isSelected) {
                                            Icon(Icons.Rounded.Close, contentDescription = "إجابة خاطئة", tint = CoralWrong)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Explanation & Next Button
                    item {
                        AnimatedVisibility(visible = state.isAnswerRevealed) {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (state.wasLastAnswerCorrect == true)
                                        EmeraldCorrect.copy(alpha = 0.14f)
                                    else
                                        CoralWrong.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = when (state.wasLastAnswerCorrect) {
                                            true -> "إجابة صحيحة! أحسنت 👏"
                                            false -> "إجابة غير صحيحة • الصحيح: ${question.optionsAr.getOrNull(question.correctIndex).orEmpty()}"
                                            null -> ""
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (state.wasLastAnswerCorrect == true) EmeraldCorrect else CoralWrong,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (question.explanationAr.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = question.explanationAr,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = onNextQuestion,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("next_question_button")
                                    ) {
                                        Text(
                                            text = if (state.currentIndex + 1 >= totalQ) "عرض النتيجة النهائية" else "السؤال التالي",
                                            style = MaterialTheme.typography.titleMedium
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
}

@Composable
private fun LifelineChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    used: Boolean,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            active -> ChampionGold.copy(alpha = 0.28f)
            used -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            else -> MaterialTheme.colorScheme.primaryContainer
        },
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !used, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (used) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f) else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (used) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun MatchResultScreen(
    state: ActiveGameUiState,
    onPlayAgain: () -> Unit,
    onNextTournamentRound: (Int) -> Unit,
    onExit: () -> Unit
) {
    val summary = state.summary ?: return
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (summary.won) {
            ConfettiCelebrationOverlay()
        }
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier
                .padding(20.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = if (summary.won) ChampionGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = when {
                        state.tournamentChampion -> "أنت بطل البطولة! 👑"
                        state.tournamentEliminated -> "انتهت رحلتك في البطولة"
                        summary.won -> "أداء رائع! فزت بالتحدي 🎉"
                        else -> "انتهت المباراة! حاول مجدداً"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatPill("النقاط", "${summary.score}", ElectricCyan, Modifier.weight(1f))
                    StatPill("الإجابات الصحيحة", "${summary.correctCount}/${summary.totalQuestions}", EmeraldCorrect, Modifier.weight(1f))
                    StatPill("XP المكتسبة", "+${summary.xpEarned}", ChampionGold, Modifier.weight(1f))
                }

                if (summary.opponentScore != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RoyalViolet.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${summary.opponentName ?: "المنافس"}: ${summary.opponentScore} نقطة",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (summary.newlyUnlockedBadges.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("شارات جديدة مفتوحة:", style = MaterialTheme.typography.labelLarge, color = ChampionGold)
                    Spacer(modifier = Modifier.height(6.dp))
                    summary.newlyUnlockedBadges.forEach { badge ->
                        Text("${badge.emoji} ${badge.titleAr}", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (state.tournamentActive && summary.won && !state.tournamentChampion) {
                    Button(
                        onClick = { onNextTournamentRound(state.tournamentRound + 1) },
                        colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("الانتقال للجولة ${state.tournamentRound + 1}")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                } else {
                    Button(
                        onClick = onPlayAgain,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("play_again_button")
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("العب مجدداً")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                OutlinedButton(
                    onClick = onExit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("exit_result_button")
                ) {
                    Text("العودة للرئيسية")
                }
            }
        }
    }
}
