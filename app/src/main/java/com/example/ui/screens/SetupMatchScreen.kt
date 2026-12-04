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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AiDifficulty
import com.example.model.DifficultyLevel
import com.example.model.GameMode
import com.example.model.MatchConfig
import com.example.model.QuestionCategory
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SetupMatchScreen(
    mode: GameMode,
    onBack: () -> Unit,
    onStartMatch: (MatchConfig) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedCategories by remember { mutableStateOf(QuestionCategory.entries.toSet()) }
    var selectedDifficulties by remember { mutableStateOf(DifficultyLevel.entries.toSet()) }
    var questionCount by remember { mutableIntStateOf(if (mode == GameMode.QUICK_DUEL) 5 else 10) }
    var timeLimitSec by remember { mutableIntStateOf(20) }
    var aiDifficulty by remember { mutableStateOf(AiDifficulty.MEDIUM) }
    var speedBonusEnabled by remember { mutableStateOf(true) }

    val timeOptions = listOf(10, 15, 20, 30, 45, 60, 0)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إعداد ${mode.titleAr}") },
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (mode == GameMode.VS_AI) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("مستوى ذكاء الكمبيوتر", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AiDifficulty.entries.forEach { level ->
                                        FilterChip(
                                            selected = aiDifficulty == level,
                                            onClick = { aiDifficulty = level },
                                            label = { Text(level.titleAr) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Question count 5..100
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("عدد الأسئلة", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "$questionCount سؤال",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = questionCount.toFloat(),
                                onValueChange = { questionCount = it.roundToInt() },
                                valueRange = 5f..100f,
                                steps = 18
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(5, 10, 20, 50, 100).forEach { preset ->
                                    FilterChip(
                                        selected = questionCount == preset,
                                        onClick = { questionCount = preset },
                                        label = { Text("$preset") }
                                    )
                                }
                            }
                        }
                    }
                }

                // Timer options
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("وقت كل سؤال", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                timeOptions.forEach { sec ->
                                    FilterChip(
                                        selected = timeLimitSec == sec,
                                        onClick = { timeLimitSec = sec },
                                        label = { Text(if (sec == 0) "غير محدود" else "$sec ث") }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("مكافأة النقاط للإجابة السريعة", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = speedBonusEnabled,
                                    onCheckedChange = { speedBonusEnabled = it }
                                )
                            }
                        }
                    }
                }

                // Difficulty levels
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("مستويات الصعوبة", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = { selectedDifficulties = DifficultyLevel.entries.toSet() }) {
                                    Text("دمج الكل")
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DifficultyLevel.entries.forEach { diff ->
                                    val selected = diff in selectedDifficulties
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            selectedDifficulties = if (selected && selectedDifficulties.size > 1) {
                                                selectedDifficulties - diff
                                            } else {
                                                selectedDifficulties + diff
                                            }
                                        },
                                        label = { Text(diff.titleAr) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 18 Categories selector
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("أقسام الأسئلة (${selectedCategories.size}/18)", style = MaterialTheme.typography.titleMedium)
                                Row {
                                    TextButton(onClick = { selectedCategories = QuestionCategory.entries.toSet() }) {
                                        Text("الكل عشوائياً")
                                    }
                                    TextButton(onClick = { selectedCategories = setOf(QuestionCategory.SCIENCE) }) {
                                        Text("قسم واحد")
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuestionCategory.entries.forEach { cat ->
                                    val isSel = cat in selectedCategories
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSel) cat.accentColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isSel) cat.accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                        ),
                                        modifier = Modifier.clickable {
                                            selectedCategories = if (isSel && selectedCategories.size > 1) {
                                                selectedCategories - cat
                                            } else {
                                                selectedCategories + cat
                                            }
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = cat.icon,
                                                contentDescription = null,
                                                tint = cat.accentColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(cat.titleAr, style = MaterialTheme.typography.bodyMedium)
                                            if (isSel) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = cat.accentColor,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            onStartMatch(
                                MatchConfig(
                                    mode = mode,
                                    categories = selectedCategories,
                                    difficulties = selectedDifficulties,
                                    questionCount = questionCount,
                                    timeLimitSec = timeLimitSec,
                                    aiDifficulty = aiDifficulty,
                                    isSpeedPoints = speedBonusEnabled
                                )
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("launch_match_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ابدأ التحدي الآن", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
