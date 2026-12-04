package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.GoogleSignInButton
import com.example.model.AvatarCatalog
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralWrong
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldCorrect
import com.example.ui.theme.RoyalViolet
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun AvatarBadge(
    avatarId: String,
    size: Dp = 44.dp,
    borderColor: Color = MaterialTheme.colorScheme.primary
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        borderColor.copy(alpha = 0.28f),
                        RoyalViolet.copy(alpha = 0.24f)
                    )
                )
            )
            .border(1.5.dp, borderColor.copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = AvatarCatalog.emojiFor(avatarId),
            fontSize = (size.value * 0.48f).sp
        )
    }
}

@Composable
fun AnimatedTimerRing(
    remainingSec: Int,
    totalSec: Int,
    modifier: Modifier = Modifier
) {
    val unlimited = totalSec <= 0
    val progressTarget = if (unlimited) 1f else (remainingSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 350, easing = LinearEasing),
        label = "timer_progress"
    )
    val isUrgent = !unlimited && remainingSec in 1..5
    val ringColor by animateColorAsState(
        targetValue = when {
            unlimited -> EmeraldCorrect
            isUrgent -> CoralWrong
            progressTarget < 0.45f -> ChampionGold
            else -> ElectricCyan
        },
        label = "timer_color"
    )

    Box(modifier = modifier.size(64.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 6.dp.toPx()
            drawArc(
                color = ringColor.copy(alpha = 0.18f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = if (unlimited) "∞" else "$remainingSec",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = ringColor
        )
    }
}

@Composable
fun ConfettiCelebrationOverlay(
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    val particles = remember {
        val colors = listOf(ElectricCyan, ChampionGold, EmeraldCorrect, RoyalViolet, Color(0xFFEC4899))
        List(48) {
            Triple(
                Random.nextFloat(),
                Random.nextFloat() * 0.6f + 0.4f,
                colors[it % colors.size]
            )
        }
    }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(durationMillis = 2200, easing = LinearEasing))
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        particles.forEachIndexed { idx, (xFrac, speed, color) ->
            val angle = idx * 0.45f + p * 6f
            val x = size.width * xFrac + sin(angle) * 26f
            val y = (size.height * p * speed * 1.15f) % size.height
            drawCircle(
                color = color.copy(alpha = (1f - p * 0.7f).coerceAtLeast(0.1f)),
                radius = 7f + (idx % 5) * 2f,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun StatPill(
    label: String,
    value: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = tint
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun GoogleSignInGateCard(
    title: String = "سجّل الدخول بحساب Google للعب أونلاين",
    subtitle: String = "اللعب الفردي وضد الكمبيوتر متاحان دائماً دون تسجيل، بينما يتطلب اللعب أونلاين والغرف والترتيب العالمي تسجيل الدخول.",
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            GoogleSignInButton(
                onAuthSuccess = onAuthSuccess,
                onAuthError = onAuthError,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun StreakChip(streak: Int) {
    Surface(
        shape = RoundedCornerShape(50),
        color = ChampionGold.copy(alpha = 0.18f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = "سلسلة الإجابات",
                tint = ChampionGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "سلسلة $streak",
                style = MaterialTheme.typography.labelLarge,
                color = ChampionGold
            )
        }
    }
}

@Composable
fun XpMiniHeader(level: Int, rankTitle: String, score: Long) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = ChampionGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "المستوى $level • $rankTitle",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ChampionGold.copy(alpha = 0.16f)
        ) {
            Text(
                text = "$score نقطة",
                style = MaterialTheme.typography.labelLarge,
                color = ChampionGold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}
