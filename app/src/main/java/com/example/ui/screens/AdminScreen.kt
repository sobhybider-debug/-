package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.CloudQuestion
import com.example.model.DifficultyLevel
import com.example.model.QuestionCategory
import com.example.model.QuestionType
import com.example.model.QuizRoom
import com.example.model.Report
import com.example.model.UserProfile
import com.example.ui.components.StatPill
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralWrong
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldCorrect

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    questions: List<CloudQuestion>,
    users: List<UserProfile>,
    reports: List<Report>,
    publicRooms: List<QuizRoom>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onSaveQuestion: (CloudQuestion) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onToggleBan: (String, Boolean) -> Unit,
    onBroadcastAnnouncement: (String, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    LaunchedEffect(Unit) { onRefresh() }

    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("الأسئلة", "إضافة سؤال", "المستخدمون", "الإحصائيات والبلاغات", "الإشعارات")

    // Question form state
    var prompt by remember { mutableStateOf("") }
    var opt0 by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }
    var explanation by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(QuestionCategory.SCIENCE) }
    var selectedDifficulty by remember { mutableStateOf(DifficultyLevel.MEDIUM) }
    var selectedType by remember { mutableStateOf(QuestionType.MCQ) }
    var approved by remember { mutableStateOf(true) }

    // Announcement state
    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("لوحة تحكم الإدارة") },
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
            ScrollableTabRow(selectedTabIndex = tabIndex, modifier = Modifier.widthIn(max = 640.dp)) {
                tabs.forEachIndexed { idx, title ->
                    Tab(selected = tabIndex == idx, onClick = { tabIndex = idx }, text = { Text(title) })
                }
            }

            if (isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                return@Column
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tabIndex) {
                    0 -> {
                        if (questions.isEmpty()) {
                            item { Text("لا توجد أسئلة سحابية مضافة بعد. انتقل لتبويب 'إضافة سؤال'.") }
                        } else {
                            items(questions, key = { it.id }) { q ->
                                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(q.promptAr, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${QuestionCategory.fromId(q.categoryId).titleAr} • ${DifficultyLevel.fromId(q.difficulty).titleAr} • ${if (q.approved) "معتمد" else "قيد المراجعة"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (q.approved) EmeraldCorrect else ChampionGold
                                            )
                                        }
                                        Row {
                                            TextButton(onClick = { onSaveQuestion(q.copy(approved = !q.approved)) }) {
                                                Text(if (q.approved) "إيقاف" else "اعتماد")
                                            }
                                            IconButton(onClick = { onDeleteQuestion(q.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = CoralWrong)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("نص السؤال") }, modifier = Modifier.fillMaxWidth())
                                    Text("النوع:", style = MaterialTheme.typography.labelLarge)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        QuestionType.entries.forEach { t ->
                                            FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t.titleAr) })
                                        }
                                    }
                                    Text("الصعوبة:", style = MaterialTheme.typography.labelLarge)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DifficultyLevel.entries.forEach { d ->
                                            FilterChip(selected = selectedDifficulty == d, onClick = { selectedDifficulty = d }, label = { Text(d.titleAr) })
                                        }
                                    }
                                    Text("القسم:", style = MaterialTheme.typography.labelLarge)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        QuestionCategory.entries.forEach { c ->
                                            FilterChip(selected = selectedCategory == c, onClick = { selectedCategory = c }, label = { Text(c.titleAr) })
                                        }
                                    }
                                    if (selectedType == QuestionType.TRUE_FALSE) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChip(selected = correctIdx == 0, onClick = { correctIdx = 0 }, label = { Text("صح") })
                                            FilterChip(selected = correctIdx == 1, onClick = { correctIdx = 1 }, label = { Text("خطأ") })
                                        }
                                    } else {
                                        OutlinedTextField(value = opt0, onValueChange = { opt0 = it }, label = { Text("الاختيار 1") }, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("الاختيار 2") }, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("الاختيار 3") }, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("الاختيار 4") }, modifier = Modifier.fillMaxWidth())
                                        Text("الإجابة الصحيحة رقم:", style = MaterialTheme.typography.labelLarge)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            (0..3).forEach { idx ->
                                                FilterChip(selected = correctIdx == idx, onClick = { correctIdx = idx }, label = { Text("${idx + 1}") })
                                            }
                                        }
                                    }
                                    OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("توضيح الإجابة (اختياري)") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("رابط صورة توضيحية (اختياري)") }, modifier = Modifier.fillMaxWidth())
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("معتمد للنشر الفوري")
                                        Switch(checked = approved, onCheckedChange = { approved = it })
                                    }
                                    Button(
                                        onClick = {
                                            val opts = if (selectedType == QuestionType.TRUE_FALSE) listOf("صح", "خطأ") else listOf(opt0, opt1, opt2, opt3).filter { it.isNotBlank() }
                                            if (prompt.trim().length >= 4 && opts.size >= 2) {
                                                onSaveQuestion(
                                                    CloudQuestion(
                                                        categoryId = selectedCategory.id,
                                                        difficulty = selectedDifficulty.id,
                                                        type = selectedType.id,
                                                        promptAr = prompt.trim(),
                                                        optionsAr = opts,
                                                        correctIndex = correctIdx.coerceIn(0, opts.size - 1).toLong(),
                                                        explanationAr = explanation.trim().ifBlank { null },
                                                        imageUrl = imageUrl.trim().ifBlank { null },
                                                        approved = approved
                                                    )
                                                )
                                                prompt = ""; opt0 = ""; opt1 = ""; opt2 = ""; opt3 = ""; explanation = ""; imageUrl = ""
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().height(50.dp)
                                    ) { Text("حفظ ونشر السؤال") }
                                }
                            }
                        }
                    }

                    2 -> {
                        items(users, key = { it.userId }) { u ->
                            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(u.username, style = MaterialTheme.typography.titleMedium)
                                        Text("المستوى ${u.level} • ${u.totalPoints} نقطة • ${if (u.banned) "محظور" else "نشط"}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { onToggleBan(u.userId, !u.banned) }) {
                                        Text(if (u.banned) "فك الحظر" else "حظر", color = if (u.banned) EmeraldCorrect else CoralWrong)
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatPill("المستخدمون", "${users.size}", ElectricCyan, Modifier.weight(1f))
                                StatPill("الغرف النشطة", "${publicRooms.size}", ChampionGold, Modifier.weight(1f))
                                StatPill("الأسئلة السحابية", "${questions.size}", EmeraldCorrect, Modifier.weight(1f))
                            }
                        }
                        item { Text("البلاغات (${reports.size})", style = MaterialTheme.typography.titleMedium) }
                        items(reports, key = { it.id }) { rep ->
                            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("المُبلَّغ عنه: ${rep.reportedUid}", style = MaterialTheme.typography.labelLarge)
                                    Text(rep.reason, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    4 -> {
                        item {
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("إرسال إشعار لجميع اللاعبين", style = MaterialTheme.typography.titleMedium)
                                    OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("عنوان الإشعار") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = annBody, onValueChange = { annBody = it }, label = { Text("نص الإشعار") }, modifier = Modifier.fillMaxWidth())
                                    Button(
                                        onClick = {
                                            if (annTitle.trim().length >= 2 && annBody.trim().length >= 2) {
                                                onBroadcastAnnouncement(annTitle, annBody)
                                                annTitle = ""; annBody = ""
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().height(50.dp)
                                    ) { Text("إرسال الإشعار") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
