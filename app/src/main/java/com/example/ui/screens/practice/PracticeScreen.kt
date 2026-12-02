package com.example.ui.screens.practice

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.SkeletonShimmerCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SubtlePurple
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    uiState: PracticeUiState,
    viewModel: PracticeViewModel,
    initialTab: Int = 0,
    tabRequestKey: Int = 0,
    onOpenResearch: (String?) -> Unit,
    onOpenAttempt: (String) -> Unit
) {
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    LaunchedEffect(initialTab, tabRequestKey) {
        selectedTab = initialTab
    }

    var sourceMode by rememberSaveable { mutableStateOf("TOPIC_QUICK") } // TOPIC_QUICK or SAVED_RESEARCH
    var difficulty by rememberSaveable { mutableStateOf("Medium") }
    var questionCount by rememberSaveable { mutableIntStateOf(10) }
    var countSlider by remember { mutableFloatStateOf(10f) }
    var customCountText by rememberSaveable { mutableStateOf("10") }
    var quizMode by rememberSaveable { mutableStateOf("Practice Mode") }
    var practiceScope by rememberSaveable { mutableStateOf("TOPIC") }
    var selectedTimingPreset by rememberSaveable { mutableIntStateOf(10) } // 0 = Untimed, -1 = Custom
    var customTimingText by rememberSaveable { mutableStateOf("15") }

    // Subject -> Chapter -> Topic selection for 1-step Quiz Builder
    val subjects = uiState.subjects
    var builderSubjectId by rememberSaveable { mutableStateOf("") }
    var builderChapterId by rememberSaveable { mutableStateOf("") }
    var builderTopicId by rememberSaveable { mutableStateOf("") }
    var customTopicInput by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(subjects, uiState.activeContext) {
        if ((builderSubjectId.isBlank() || subjects.none { it.id == builderSubjectId }) && subjects.isNotEmpty()) {
            val sub = subjects.find { it.id == uiState.activeContext.subjectId } ?: subjects.first()
            val ch = sub.chapters.find { it.id == uiState.activeContext.chapterId } ?: sub.chapters.firstOrNull()
            val top = ch?.topics?.find { it.id == uiState.activeContext.topicId } ?: ch?.topics?.firstOrNull()
            builderSubjectId = sub.id
            builderChapterId = ch?.id.orEmpty()
            builderTopicId = top?.id.orEmpty()
        }
    }

    val selectedSubject = subjects.find { it.id == builderSubjectId } ?: subjects.firstOrNull()
    val chapters = selectedSubject?.chapters.orEmpty()
    val selectedChapter = chapters.find { it.id == builderChapterId } ?: chapters.firstOrNull()
    val topics = selectedChapter?.topics.orEmpty()
    val selectedTopic = topics.find { it.id == builderTopicId } ?: topics.firstOrNull()

    val difficulties = listOf("Easy", "Medium", "Hard", "Adaptive")
    val countPresets = listOf(5, 10, 15, 20, 30, 50)
    val timingPresets = listOf(0 to "Untimed", 5 to "5 min", 10 to "10 min", 15 to "15 min", 30 to "30 min", -1 to "Custom")
    val quizModes = listOf("Learning Mode", "Practice Mode", "Exam Mode", "Weak Topic Mode", "Mock Test Mode")
    val scopes = listOf(
        "TOPIC" to "Topic-wise",
        "CHAPTER" to "Chapter-wise",
        "SUBJECT" to "Subject-wise",
        "WEAK_TOPIC" to "Weak Topics",
        "MOCK_TEST" to "Full Mock",
        "ADAPTIVE" to "Adaptive"
    )

    val resolvedTimingMinutes = when (selectedTimingPreset) {
        -1 -> (customTimingText.toIntOrNull() ?: 15).coerceIn(1, 120)
        else -> selectedTimingPreset
    }
    val resolvedCount = questionCount.coerceIn(1, 50)
    val isGenerating = uiState.actionState is PracticeActionState.Generating

    val generateListState = rememberLazyListState()
    val historyListState = rememberLazyListState()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Generate Quiz") },
                    icon = { Icon(Icons.Filled.Quiz, contentDescription = null) },
                    modifier = Modifier.testTag("practice_tab_generate")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Quiz History (${uiState.totalHistoryCount})") },
                    icon = { Icon(Icons.Filled.History, contentDescription = null) },
                    modifier = Modifier.testTag("practice_tab_history")
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    state = generateListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding(),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Source Mode Selector (Topic Direct vs Existing Research Session)
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("1. Quiz Source", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = sourceMode == "TOPIC_QUICK",
                                        onClick = { sourceMode = "TOPIC_QUICK" },
                                        label = { Text("Subject → Topic (Auto-Research)") },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("practice_source_topic")
                                    )
                                    FilterChip(
                                        selected = sourceMode == "SAVED_RESEARCH",
                                        onClick = { sourceMode = "SAVED_RESEARCH" },
                                        label = { Text("Saved Research (${uiState.validatedSessions.size})") },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("practice_source_research")
                                    )
                                }

                                if (sourceMode == "TOPIC_QUICK") {
                                    if (subjects.isEmpty()) {
                                        Text(
                                            text = "No subjects loaded for your profile yet.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text("Subject", style = MaterialTheme.typography.labelLarge, color = SkyBlue)
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(subjects, key = { it.id }) { subj ->
                                                FilterChip(
                                                    selected = subj.id == selectedSubject?.id,
                                                    onClick = {
                                                        builderSubjectId = subj.id
                                                        val firstCh = subj.chapters.firstOrNull()
                                                        builderChapterId = firstCh?.id.orEmpty()
                                                        builderTopicId = firstCh?.topics?.firstOrNull()?.id.orEmpty()
                                                        customTopicInput = ""
                                                    },
                                                    label = { Text(subj.name) },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                )
                                            }
                                        }

                                        if (chapters.isNotEmpty()) {
                                            Text("Chapter", style = MaterialTheme.typography.labelLarge, color = SkyBlue)
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                items(chapters, key = { it.id }) { ch ->
                                                    FilterChip(
                                                        selected = ch.id == selectedChapter?.id,
                                                        onClick = {
                                                            builderChapterId = ch.id
                                                            builderTopicId = ch.topics.firstOrNull()?.id.orEmpty()
                                                            customTopicInput = ""
                                                        },
                                                        label = { Text("Ch ${ch.number}: ${ch.title}") },
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    )
                                                }
                                            }
                                        }

                                        if (topics.isNotEmpty()) {
                                            Text("Topic", style = MaterialTheme.typography.labelLarge, color = SkyBlue)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                topics.forEach { tp ->
                                                    FilterChip(
                                                        selected = tp.id == selectedTopic?.id && customTopicInput.isBlank(),
                                                        onClick = {
                                                            builderTopicId = tp.id
                                                            customTopicInput = ""
                                                        },
                                                        label = { Text(tp.title) },
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    )
                                                }
                                            }
                                        }

                                        OutlinedTextField(
                                            value = customTopicInput,
                                            onValueChange = { customTopicInput = it },
                                            label = { Text("Or enter custom FBISE topic") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("practice_custom_topic_input")
                                        )
                                    }
                                } else {
                                    if (uiState.validatedSessions.isEmpty()) {
                                        Text(
                                            text = "No saved validated research sessions yet. Use Subject → Topic above or research a topic first.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedButton(
                                            onClick = { onOpenResearch(null) },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("practice_go_research_button")
                                        ) {
                                            Icon(Icons.Filled.Search, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Open Research Module")
                                        }
                                    } else {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(uiState.validatedSessions, key = { it.researchSessionId }) { res ->
                                                val isSelected = res.researchSessionId == uiState.selectedResearchId
                                                FilterChip(
                                                    selected = isSelected,
                                                    onClick = { viewModel.preselectResearchSession(res.researchSessionId) },
                                                    label = { Text("${res.topicName} (${res.subjectName})") },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // MCQ Count (1..50), Timing, Difficulty, Scope & Mode
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("2. Number of MCQs (1–50)", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "$resolvedCount MCQs",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = SkyBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Slider(
                                    value = countSlider,
                                    onValueChange = { value ->
                                        val rounded = value.roundToInt().coerceIn(1, 50)
                                        countSlider = value
                                        questionCount = rounded
                                        customCountText = rounded.toString()
                                    },
                                    valueRange = 1f..50f,
                                    modifier = Modifier.fillMaxWidth().testTag("practice_count_slider")
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    countPresets.forEach { preset ->
                                        FilterChip(
                                            selected = resolvedCount == preset,
                                            onClick = {
                                                questionCount = preset
                                                countSlider = preset.toFloat()
                                                customCountText = preset.toString()
                                            },
                                            label = { Text("$preset") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = customCountText,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }.take(2)
                                        customCountText = digits
                                        digits.toIntOrNull()?.let { parsed ->
                                            val clamped = parsed.coerceIn(1, 50)
                                            questionCount = clamped
                                            countSlider = clamped.toFloat()
                                        }
                                    },
                                    label = { Text("Exact MCQ Count (1 to 50)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("practice_exact_count_input")
                                )

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Timer, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                                    Text("3. Quiz Timing", style = MaterialTheme.typography.titleSmall)
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    timingPresets.forEach { (mins, label) ->
                                        FilterChip(
                                            selected = selectedTimingPreset == mins,
                                            onClick = { selectedTimingPreset = mins },
                                            label = { Text(label) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                if (selectedTimingPreset == -1) {
                                    OutlinedTextField(
                                        value = customTimingText,
                                        onValueChange = { raw ->
                                            customTimingText = raw.filter { it.isDigit() }.take(3)
                                        },
                                        label = { Text("Custom Timer Minutes (1–120)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("practice_custom_timer_input")
                                    )
                                }

                                Text("4. Difficulty", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    difficulties.forEach { diff ->
                                        FilterChip(
                                            selected = difficulty == diff,
                                            onClick = { difficulty = diff },
                                            label = { Text(diff) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }

                                Text("5. Quiz Mode", style = MaterialTheme.typography.titleSmall)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    quizModes.forEach { mode ->
                                        FilterChip(
                                            selected = quizMode == mode,
                                            onClick = {
                                                quizMode = mode
                                                if ((mode == "Exam Mode" || mode == "Mock Test Mode") && selectedTimingPreset == 0) {
                                                    selectedTimingPreset = resolvedCount.coerceIn(5, 60)
                                                }
                                            },
                                            label = { Text(mode) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }

                                if (sourceMode == "SAVED_RESEARCH") {
                                    Text("6. Practice Scope", style = MaterialTheme.typography.titleSmall)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        scopes.forEach { (key, label) ->
                                            FilterChip(
                                                selected = practiceScope == key,
                                                onClick = {
                                                    practiceScope = key
                                                    if (key == "MOCK_TEST") {
                                                        quizMode = "Mock Test Mode"
                                                        if (selectedTimingPreset == 0) selectedTimingPreset = resolvedCount
                                                    } else if (key == "WEAK_TOPIC") {
                                                        quizMode = "Weak Topic Mode"
                                                    } else if (key == "ADAPTIVE") {
                                                        difficulty = "Adaptive"
                                                    }
                                                },
                                                label = { Text(label) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.actionState is PracticeActionState.Generating) {
                        item {
                            SkeletonShimmerCard(lines = 4)
                        }
                    }

                    if (uiState.actionState is PracticeActionState.Error) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = CoralError.copy(alpha = 0.14f)),
                                border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, tint = CoralError)
                                    Text(uiState.actionState.message, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    item {
                        val actionStep = (uiState.actionState as? PracticeActionState.Generating)?.stepLabel
                        val canStart = if (sourceMode == "TOPIC_QUICK") {
                            selectedSubject != null && (customTopicInput.isNotBlank() || selectedTopic != null)
                        } else {
                            uiState.selectedResearchId != null
                        }
                        Button(
                            onClick = {
                                if (sourceMode == "TOPIC_QUICK") {
                                    val sub = selectedSubject ?: return@Button
                                    val ch = selectedChapter
                                    val topicTitle = customTopicInput.trim().ifBlank { selectedTopic?.title.orEmpty() }
                                    val topicId = if (customTopicInput.isNotBlank()) {
                                        "custom_${topicTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
                                    } else {
                                        selectedTopic?.id ?: "topic_general"
                                    }
                                    viewModel.generateQuickQuiz(
                                        subjectId = sub.id,
                                        subjectName = sub.name,
                                        chapterId = ch?.id ?: "${sub.id}_ch1",
                                        chapterName = ch?.title ?: "General Chapter",
                                        topicId = topicId,
                                        topicName = topicTitle,
                                        difficulty = difficulty,
                                        questionCount = resolvedCount,
                                        quizMode = quizMode,
                                        timeLimitMinutes = resolvedTimingMinutes,
                                        onAttemptReady = onOpenAttempt
                                    )
                                } else {
                                    val selectedId = uiState.selectedResearchId ?: return@Button
                                    viewModel.generateAndStartQuiz(
                                        researchSessionId = selectedId,
                                        difficulty = difficulty,
                                        questionCount = resolvedCount,
                                        quizMode = quizMode,
                                        practiceScope = practiceScope,
                                        timeLimitMinutes = resolvedTimingMinutes,
                                        weakConcepts = if (practiceScope == "WEAK_TOPIC" || quizMode == "Weak Topic Mode") uiState.weakTopics else emptyList(),
                                        onAttemptReady = onOpenAttempt
                                    )
                                }
                            },
                            enabled = canStart && !isGenerating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("practice_generate_start_button")
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(actionStep ?: "Generating...")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                val timeTag = if (resolvedTimingMinutes > 0) "${resolvedTimingMinutes}m" else "Untimed"
                                Text("Generate $resolvedCount MCQs ($timeTag) & Start")
                            }
                        }
                    }
                }
            } else {
                // Quiz History Tab — single outer LazyColumn to prevent scroll conflicts
                LazyColumn(
                    state = historyListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding(),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::updateSearch,
                            label = { Text("Search saved quizzes by topic or subject") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("practice_history_search")
                        )
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ALL" to "All", "NOT_STARTED" to "Not Started", "IN_PROGRESS" to "In Progress", "COMPLETED" to "Completed")
                                .forEach { (key, label) ->
                                    item(key = key) {
                                        FilterChip(
                                            selected = uiState.statusFilter == key,
                                            onClick = { viewModel.updateStatusFilter(key) },
                                            label = { Text(label) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                        }
                    }

                    if (isGenerating) {
                        item {
                            SkeletonShimmerCard(lines = 3)
                        }
                    }

                    if (uiState.actionState is PracticeActionState.Error) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = CoralError.copy(alpha = 0.14f)),
                                border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = uiState.actionState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    if (uiState.quizHistory.isEmpty()) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "No saved quizzes found. Generate MCQs to start practicing.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { selectedTab = 0 },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Create a Quiz")
                                    }
                                }
                            }
                        }
                    } else {
                        items(uiState.quizHistory, key = { it.quizId }) { quiz ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = quiz.topicName,
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StatusPill(
                                            text = quiz.completionStatus.replace("_", " "),
                                            containerColor = when (quiz.completionStatus) {
                                                "COMPLETED" -> EmeraldSuccess
                                                "IN_PROGRESS" -> AmberWarning
                                                else -> SkyBlue
                                            },
                                            contentColor = when (quiz.completionStatus) {
                                                "COMPLETED" -> EmeraldSuccess
                                                "IN_PROGRESS" -> AmberWarning
                                                else -> SkyBlue
                                            }
                                        )
                                    }
                                    Text(
                                        text = "Class ${quiz.classLevel} (${quiz.academicSession}) • ${quiz.subjectName} • ${quiz.chapterName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${quiz.questionCount} MCQs • ${quiz.difficulty} • ${quiz.quizMode} • Attempts: ${quiz.attemptCount} • ${formatTimestamp(quiz.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (quiz.completionStatus != "COMPLETED") {
                                            Button(
                                                onClick = { viewModel.resumeOrStartQuiz(quiz.quizId, onOpenAttempt) },
                                                enabled = !isGenerating,
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (quiz.completionStatus == "IN_PROGRESS") "Resume" else "Start")
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = { viewModel.retakeSameMcqs(quiz.quizId, onOpenAttempt) },
                                                enabled = !isGenerating,
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("retake_same_button_${quiz.quizId}")
                                            ) {
                                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Retake Same MCQs", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.practiceSimilarMcqs(quiz, onOpenAttempt) },
                                            enabled = !isGenerating,
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("practice_similar_button_${quiz.quizId}")
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = SubtlePurple)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Practice Similar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                        if (uiState.hasMoreHistory) {
                            item {
                                OutlinedButton(
                                    onClick = viewModel::loadMoreHistory,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("Load More Quizzes")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
