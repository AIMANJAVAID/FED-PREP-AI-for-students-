package com.example.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.CurriculumSubject
import com.example.ui.components.MetricStatCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SubtlePurple
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onSelectSubject: (CurriculumSubject) -> Unit,
    onNavigateToResearch: (String?) -> Unit,
    onNavigateToPractice: (Int) -> Unit,
    onNavigateToAnalyzer: (Int) -> Unit,
    onResumeQuiz: (String) -> Unit,
    onOpenResultDetail: (String) -> Unit,
    onQuickQuizReady: (String) -> Unit,
    viewModel: HomeViewModel
) {
    val profile = uiState.profile
    val analytics = uiState.analytics
    val completedCount = analytics?.totalAssessments ?: 0
    val accuracyText = if (completedCount > 0) "${analytics?.overallAccuracyPercent?.toInt() ?: 0}%" else "—"
    val listState = rememberLazyListState()

    // Quick Subject -> Topic -> Count (1..50) -> Timing Quiz Builder state
    val subjects = uiState.subjects
    var builderSubjectId by rememberSaveable { mutableStateOf("") }
    var builderChapterId by rememberSaveable { mutableStateOf("") }
    var builderTopicId by rememberSaveable { mutableStateOf("") }
    var builderTopicName by rememberSaveable { mutableStateOf("") }
    var customTopicInput by rememberSaveable { mutableStateOf("") }
    var questionCount by rememberSaveable { mutableIntStateOf(10) }
    var countSlider by remember { mutableFloatStateOf(10f) }
    var selectedTimingPreset by rememberSaveable { mutableIntStateOf(10) } // 0 = Untimed, -1 = Custom
    var customTimingText by rememberSaveable { mutableStateOf("15") }
    var selectedDifficulty by rememberSaveable { mutableStateOf("Medium") }
    var selectedMode by rememberSaveable { mutableStateOf("Practice Mode") }

    LaunchedEffect(subjects, uiState.activeContext) {
        if ((builderSubjectId.isBlank() || subjects.none { it.id == builderSubjectId }) && subjects.isNotEmpty()) {
            val sub = subjects.find { it.id == uiState.activeContext.subjectId } ?: subjects.first()
            val ch = sub.chapters.find { it.id == uiState.activeContext.chapterId } ?: sub.chapters.firstOrNull()
            val top = ch?.topics?.find { it.id == uiState.activeContext.topicId } ?: ch?.topics?.firstOrNull()
            builderSubjectId = sub.id
            builderChapterId = ch?.id.orEmpty()
            builderTopicId = top?.id.orEmpty()
            builderTopicName = top?.title.orEmpty()
        }
    }

    val activeSubj = subjects.find { it.id == builderSubjectId } ?: subjects.firstOrNull()
    val activeCh = activeSubj?.chapters?.find { it.id == builderChapterId } ?: activeSubj?.chapters?.firstOrNull()
    val effectiveTopic = customTopicInput.ifBlank { builderTopicName }
    val resolvedTimerMinutes = if (selectedTimingPreset == -1) {
        customTimingText.toIntOrNull()?.coerceIn(1, 120) ?: 10
    } else {
        selectedTimingPreset
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Welcome & Academic Context Header
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        RoyalBlue.copy(alpha = 0.22f),
                                        SubtlePurple.copy(alpha = 0.14f)
                                    )
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Assalam-o-Alaikum, ${profile?.name ?: "Student"}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Class ${profile?.classLevel ?: 9} • ${profile?.educationLevel ?: "Matric"} • ${profile?.academicSession ?: ""}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = profile?.board ?: "FBISE",
                                containerColor = SkyBlue,
                                contentColor = SkyBlue
                            )
                        }
                        if (subjects.isNotEmpty()) {
                            Text(
                                text = "Saved Subjects: ${subjects.joinToString(", ") { it.name }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SkyBlue,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Real Progress Metrics
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatCard(
                        label = "Assessments",
                        value = "$completedCount",
                        icon = Icons.Filled.CheckCircle,
                        accentColor = EmeraldSuccess,
                        subtitle = if (completedCount == 0) "No tests yet" else "Submitted",
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Accuracy",
                        value = accuracyText,
                        icon = Icons.Filled.Analytics,
                        accentColor = SkyBlue,
                        subtitle = if (completedCount == 0) "Unlocks after quiz" else "${analytics?.totalCorrect ?: 0}/${analytics?.totalQuestionsAttempted ?: 0} correct",
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Researched",
                        value = "${uiState.recentResearch.size}",
                        icon = Icons.Filled.MenuBook,
                        accentColor = SubtlePurple,
                        subtitle = "Saved topics",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Streamlined Quick Quiz Builder (Subject -> Topic -> 1..50 -> Timing -> Quiz)
            if (subjects.isNotEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Quick Quiz Builder (Subject → Topic)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                StatusPill("1–50 MCQs", SkyBlue, SkyBlue)
                            }

                            Text("1. Subject", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(subjects, key = { it.id }) { sub ->
                                    FilterChip(
                                        selected = activeSubj?.id == sub.id,
                                        onClick = {
                                            builderSubjectId = sub.id
                                            val ch = sub.chapters.firstOrNull()
                                            val top = ch?.topics?.firstOrNull()
                                            builderChapterId = ch?.id.orEmpty()
                                            builderTopicId = top?.id.orEmpty()
                                            builderTopicName = top?.title.orEmpty()
                                            customTopicInput = ""
                                            onSelectSubject(sub)
                                        },
                                        label = { Text(sub.name) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            Text("2. Chapter & Topic", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(activeSubj?.chapters.orEmpty(), key = { it.id }) { ch ->
                                    FilterChip(
                                        selected = activeCh?.id == ch.id,
                                        onClick = {
                                            builderChapterId = ch.id
                                            val top = ch.topics.firstOrNull()
                                            builderTopicId = top?.id.orEmpty()
                                            builderTopicName = top?.title.orEmpty()
                                            customTopicInput = ""
                                        },
                                        label = { Text("Ch ${ch.number}: ${ch.title}") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                activeCh?.topics.orEmpty().forEach { top ->
                                    FilterChip(
                                        selected = customTopicInput.isBlank() && builderTopicName == top.title,
                                        onClick = {
                                            builderTopicId = top.id
                                            builderTopicName = top.title
                                            customTopicInput = ""
                                        },
                                        label = { Text(top.title) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = customTopicInput,
                                onValueChange = { customTopicInput = it },
                                label = { Text("Or type custom FBISE topic") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("home_quick_topic_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("3. Number of Questions (1–50)", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = "$questionCount MCQs",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                    color = SkyBlue
                                )
                            }
                            Slider(
                                value = countSlider,
                                onValueChange = {
                                    countSlider = it
                                    questionCount = it.roundToInt().coerceIn(1, 50)
                                },
                                valueRange = 1f..50f,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(5, 10, 15, 20, 30, 50).forEach { preset ->
                                    FilterChip(
                                        selected = questionCount == preset,
                                        onClick = {
                                            questionCount = preset
                                            countSlider = preset.toFloat()
                                        },
                                        label = { Text("$preset") },
                                        modifier = Modifier.heightIn(min = 44.dp)
                                    )
                                }
                            }

                            Text("4. Quiz Timing", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0 to "Untimed", 5 to "5 min", 10 to "10 min", 15 to "15 min", 30 to "30 min", -1 to "Custom")
                                    .forEach { (mins, label) ->
                                        FilterChip(
                                            selected = selectedTimingPreset == mins,
                                            onClick = { selectedTimingPreset = mins },
                                            leadingIcon = { Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text(label) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                            }
                            if (selectedTimingPreset == -1) {
                                OutlinedTextField(
                                    value = customTimingText,
                                    onValueChange = { customTimingText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Custom minutes (1–120)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Easy", "Medium", "Hard", "Adaptive").forEach { diff ->
                                    FilterChip(
                                        selected = selectedDifficulty == diff,
                                        onClick = { selectedDifficulty = diff },
                                        label = { Text(diff) },
                                        modifier = Modifier.heightIn(min = 44.dp)
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Practice Mode", "Learning Mode", "Exam Mode").forEach { mode ->
                                    FilterChip(
                                        selected = selectedMode == mode,
                                        onClick = { selectedMode = mode },
                                        label = { Text(mode) },
                                        modifier = Modifier.heightIn(min = 44.dp)
                                    )
                                }
                            }

                            if (uiState.quickQuizError != null) {
                                Text(
                                    text = uiState.quickQuizError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoralError
                                )
                            }

                            Button(
                                onClick = {
                                    if (activeSubj != null && activeCh != null) {
                                        viewModel.generateQuickQuiz(
                                            subjectId = activeSubj.id,
                                            subjectName = activeSubj.name,
                                            chapterId = activeCh.id,
                                            chapterName = activeCh.title,
                                            topicId = builderTopicId.ifBlank { "custom_${effectiveTopic.hashCode()}" },
                                            topicName = effectiveTopic,
                                            difficulty = selectedDifficulty,
                                            questionCount = questionCount,
                                            quizMode = selectedMode,
                                            timeLimitMinutes = resolvedTimerMinutes,
                                            onAttemptReady = onQuickQuizReady
                                        )
                                    }
                                },
                                enabled = uiState.quickQuizStep == null && activeSubj != null && activeCh != null && effectiveTopic.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("home_generate_quick_quiz_button")
                            ) {
                                if (uiState.quickQuizStep != null) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(uiState.quickQuizStep)
                                } else {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Generate $questionCount MCQs & Go to Quiz")
                                }
                            }
                        }
                    }
                }
            }

            // Recommended Next Activity / Continue Learning
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(20.dp))
                            Text(
                                text = if (uiState.inProgressAttempt != null) "Continue Learning" else "Recommended Next Activity",
                                style = MaterialTheme.typography.labelLarge,
                                color = SkyBlue
                            )
                        }
                        Text(uiState.recommendedActionTitle, style = MaterialTheme.typography.titleMedium)
                        Text(uiState.recommendedActionSubtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val inProg = uiState.inProgressAttempt
                        Button(
                            onClick = {
                                when {
                                    inProg != null -> onResumeQuiz(inProg.attemptId)
                                    uiState.recentResearch.isEmpty() -> onNavigateToResearch(null)
                                    else -> onNavigateToPractice(0)
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("home_recommended_cta")
                        ) {
                            Icon(
                                imageVector = if (inProg != null) Icons.Filled.PlayArrow else Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when {
                                    inProg != null -> "Continue Quiz"
                                    uiState.recentResearch.isEmpty() -> "Start New Research"
                                    else -> "Continue Learning"
                                }
                            )
                        }
                    }
                }
            }

            // Full Quick Actions Matrix (All 8 Required Navigation Actions)
            item {
                Text("Quick Actions", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickActionButton("Start Research", Icons.Filled.Search, Modifier.weight(1f).testTag("quick_research_button")) {
                            onNavigateToResearch(null)
                        }
                        QuickActionButton("Generate MCQs", Icons.Filled.Quiz, Modifier.weight(1f).testTag("quick_generate_mcqs_button")) {
                            onNavigateToPractice(0)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickActionButton("Quiz History", Icons.Filled.History, Modifier.weight(1f).testTag("quick_quiz_history_button")) {
                            onNavigateToPractice(1)
                        }
                        QuickActionButton("Previous Results", Icons.Filled.CheckCircle, Modifier.weight(1f).testTag("quick_results_button")) {
                            onNavigateToAnalyzer(3)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickActionButton("Open Analyzer", Icons.Filled.Analytics, Modifier.weight(1f).testTag("quick_analyzer_button")) {
                            onNavigateToAnalyzer(0)
                        }
                        QuickActionButton("Weak Topics", Icons.Filled.WarningAmber, Modifier.weight(1f).testTag("quick_weak_topics_button")) {
                            onNavigateToAnalyzer(2)
                        }
                    }
                }
            }

            // Subjects Carousel
            item {
                Text("Class ${profile?.classLevel ?: 9} FBISE Subjects", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(subjects, key = { it.id }) { subject ->
                        val isSelected = subject.id == uiState.activeContext.subjectId
                        Card(
                            modifier = Modifier
                                .width(172.dp)
                                .clickable {
                                    onSelectSubject(subject)
                                    onNavigateToResearch(null)
                                }
                                .testTag("subject_card_${subject.id}"),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
                            ),
                            border = BorderStroke(1.dp, if (isSelected) SkyBlue else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    text = subject.category,
                                    containerColor = if (subject.category == "Compulsory") SubtlePurple else SkyBlue,
                                    contentColor = if (subject.category == "Compulsory") SubtlePurple else SkyBlue
                                )
                                Text(subject.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("${subject.chapters.size} Chapters", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Weak Topics Spotlight
            val weakTopics = analytics?.weakTopics.orEmpty()
            if (weakTopics.isNotEmpty()) {
                item {
                    Text("Weak Topics Needing Revision", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        weakTopics.take(3).forEach { wt ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToResearch(wt.researchSessionId) },
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, CoralError.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AmberWarning)
                                        Column {
                                            Text(wt.topicName, style = MaterialTheme.typography.titleSmall)
                                            Text("${wt.subjectName} • ${wt.chapterName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    StatusPill("${wt.accuracyPercent.toInt()}%", CoralError, CoralError)
                                }
                            }
                        }
                    }
                }
            }

            // Recent Research / Quizzes / Results
            if (uiState.recentResearch.isNotEmpty()) {
                item {
                    Text("Recent Research", style = MaterialTheme.typography.titleMedium)
                }
                items(uiState.recentResearch, key = { it.researchSessionId }) { session ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToResearch(session.researchSessionId) },
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.topicName, style = MaterialTheme.typography.titleSmall)
                                Text("Class ${session.classLevel} • ${session.subjectName} • ${formatTimestamp(session.updatedAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                text = session.verificationStatus,
                                containerColor = if (session.verificationStatus == "VERIFIED") EmeraldSuccess else AmberWarning,
                                contentColor = if (session.verificationStatus == "VERIFIED") EmeraldSuccess else AmberWarning
                            )
                        }
                    }
                }
            }

            if (uiState.latestResults.isNotEmpty()) {
                item {
                    Text("Latest Results", style = MaterialTheme.typography.titleMedium)
                }
                items(uiState.latestResults, key = { it.attemptId }) { attempt ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenResultDetail(attempt.attemptId) },
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(attempt.topicName, style = MaterialTheme.typography.titleSmall)
                                Text("Class ${attempt.classLevel} • ${attempt.subjectName} • ${attempt.correctCount}/${attempt.totalQuestions} correct", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                text = "${attempt.accuracyPercent.toInt()}%",
                                containerColor = if (attempt.accuracyPercent >= 70.0) EmeraldSuccess else AmberWarning,
                                contentColor = if (attempt.accuracyPercent >= 70.0) EmeraldSuccess else AmberWarning
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(14.dp)
    ) {
        Icon(imageVector = icon, contentDescription = title, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
    }
}
