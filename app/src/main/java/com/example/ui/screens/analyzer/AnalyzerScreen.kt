package com.example.ui.screens.analyzer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AccuracyBarRow
import com.example.ui.components.AccuracyTrendChart
import com.example.ui.components.MetricStatCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SubtlePurple

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AnalyzerScreen(
    uiState: AnalyzerUiState,
    viewModel: AnalyzerViewModel,
    initialTab: Int = 0,
    tabRequestKey: Int = 0,
    onOpenPractice: () -> Unit,
    onPracticeWeakTopics: () -> Unit,
    onOpenResearch: (String) -> Unit,
    onOpenResultDetail: (String) -> Unit
) {
    val report = uiState.report
    if (report == null || report.totalAssessments == 0) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.widthIn(max = 520.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_analyzer_empty),
                        contentDescription = "Analytics illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                    Text(
                        text = "No performance data yet. Complete your first MCQ assessment to unlock your personalized analysis.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Button(
                        onClick = onOpenPractice,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("analyzer_empty_practice_button")
                    ) {
                        Icon(Icons.Filled.Quiz, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Go to MCQ Practice")
                    }
                }
            }
        }
        return
    }

    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    LaunchedEffect(initialTab, tabRequestKey) {
        selectedTab = initialTab
    }

    val tab0State = rememberLazyListState()
    val tab1State = rememberLazyListState()
    val tab2State = rememberLazyListState()
    val tab3State = rememberLazyListState()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            PrimaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Overview & Trends") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Subjects & Topics") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Weaknesses & AI") })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("History & Compare") })
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        state = tab0State,
                        modifier = Modifier.fillMaxSize().imePadding(),
                        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricStatCard(
                                    label = "Overall Accuracy",
                                    value = "${report.overallAccuracyPercent.toInt()}%",
                                    icon = Icons.Filled.Analytics,
                                    accentColor = SkyBlue,
                                    subtitle = "Avg score ${report.averageScorePercent.toInt()}%",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricStatCard(
                                    label = "Completed",
                                    value = "${report.totalAssessments}",
                                    icon = Icons.Filled.CheckCircle,
                                    accentColor = EmeraldSuccess,
                                    subtitle = "${report.totalQuestionsAttempted} MCQs",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricStatCard("Correct", "${report.totalCorrect}", Icons.Filled.CheckCircle, EmeraldSuccess, Modifier.weight(1f))
                                MetricStatCard("Incorrect", "${report.totalIncorrect}", Icons.Filled.WarningAmber, CoralError, Modifier.weight(1f))
                                MetricStatCard("Skipped", "${report.totalSkipped}", Icons.Filled.Quiz, AmberWarning, Modifier.weight(1f))
                            }
                        }

                        // Trend Chart
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Performance Trend", style = MaterialTheme.typography.titleMedium)
                                        val delta = report.trendDeltaPercent
                                        if (delta != null) {
                                            val improving = delta >= 0
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(
                                                    imageVector = if (improving) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                                    contentDescription = null,
                                                    tint = if (improving) EmeraldSuccess else CoralError,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "${if (improving) "+" else ""}${delta.toInt()}%",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (improving) EmeraldSuccess else CoralError
                                                )
                                            }
                                        }
                                    }
                                    AccuracyTrendChart(attempts = report.chronologicalTrend)
                                }
                            }
                        }

                        // Difficulty & Cognitive Skills
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Difficulty Performance", style = MaterialTheme.typography.titleMedium)
                                    report.difficultyStats.forEach { d ->
                                        AccuracyBarRow(d.label, d.correctCount, d.totalQuestions, d.accuracyPercent)
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Text("Cognitive Skill Breakdown", style = MaterialTheme.typography.titleMedium)
                                    report.cognitiveSkillStats.forEach { c ->
                                        AccuracyBarRow(c.label, c.correctCount, c.totalQuestions, c.accuracyPercent)
                                    }
                                }
                            }
                        }

                        // Time Management (Strictly only when timing was recorded)
                        val timeSummary = report.timeSummary
                        if (timeSummary != null) {
                            item {
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.4f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Filled.Timer, contentDescription = null, tint = SkyBlue)
                                            Text("Time Management (${timeSummary.timedAttemptCount} Timed Tests)", style = MaterialTheme.typography.titleMedium)
                                        }
                                        Text(
                                            text = "Avg Speed: ${timeSummary.averageSecondsPerQuestion.toInt()}s/question • Total Timed: ${formatDuration(timeSummary.totalTimedSeconds)}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                            color = SkyBlue
                                        )
                                        if (timeSummary.averageHardQuestionSeconds != null) {
                                            Text(
                                                text = "Avg Hard Question Time: ${timeSummary.averageHardQuestionSeconds.toInt()}s",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Text(timeSummary.fastVsAccurateNote, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }

                        item {
                            Button(
                                onClick = onOpenPractice,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("analyzer_go_practice_button")
                            ) {
                                Icon(Icons.Filled.Quiz, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Start New MCQ Practice")
                            }
                        }
                    }
                }

                1 -> {
                    // Subjects & Topics Breakdown
                    LazyColumn(
                        state = tab1State,
                        modifier = Modifier.fillMaxSize().imePadding(),
                        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Subject-Wise Mastery", style = MaterialTheme.typography.titleMedium)
                                OutlinedButton(
                                    onClick = onPracticeWeakTopics,
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("analyzer_subjects_practice_weak_button")
                                ) {
                                    Text("Practice Weak Topics")
                                }
                            }
                        }
                        items(report.subjectStats, key = { it.subjectName }) { subj ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AccuracyBarRow(subj.subjectName, subj.correctCount, subj.totalQuestions, subj.accuracyPercent)
                                    Text(
                                        text = "Attempts: ${subj.totalAttempts}" +
                                            (subj.trendDeltaPercent?.let { " • Trend: ${if (it >= 0) "+" else ""}${it.toInt()}%" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (subj.strongChapters.isNotEmpty()) {
                                        Text("Strong Chapters: ${subj.strongChapters.joinToString()}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                                    }
                                    if (subj.weakChapters.isNotEmpty()) {
                                        Text("Revision Needed: ${subj.weakChapters.joinToString()}", style = MaterialTheme.typography.bodySmall, color = CoralError)
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Chapter & Topic Mastery", style = MaterialTheme.typography.titleMedium)
                        }
                        items(report.topicStats, key = { "${it.subjectName}_${it.topicName}" }) { topic ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AccuracyBarRow("${topic.topicName} (${topic.subjectName})", topic.correctCount, topic.totalQuestions, topic.accuracyPercent)
                                    Text(
                                        text = "${topic.chapterName} • Incorrect: ${topic.incorrectCount} • Skipped: ${topic.skippedCount} • Attempts: ${topic.attemptCount}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = { onOpenResearch(topic.researchSessionId) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Open Original Research")
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Conceptual Weakness Detection + AI Personalized Feedback
                    LazyColumn(
                        state = tab2State,
                        modifier = Modifier.fillMaxSize().imePadding(),
                        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Evidence-Based Misconception Detection",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (report.weaknessFindings.isEmpty()) {
                            item {
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                                ) {
                                    Text(
                                        text = "No repeated error patterns detected across your completed answers yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(report.weaknessFindings, key = { "${it.conceptTag}_${it.topicName}" }) { finding ->
                                val isConfirmed = finding.confidenceLevel == "Confirmed Pattern"
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(1.dp, (if (isConfirmed) CoralError else AmberWarning).copy(alpha = 0.45f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(finding.conceptTag, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            StatusPill(
                                                text = finding.confidenceLevel,
                                                containerColor = if (isConfirmed) CoralError else AmberWarning,
                                                contentColor = if (isConfirmed) CoralError else AmberWarning
                                            )
                                        }
                                        Text("${finding.subjectName} • ${finding.topicName}", style = MaterialTheme.typography.bodySmall, color = SkyBlue)
                                        Text(finding.diagnosis, style = MaterialTheme.typography.bodyMedium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { onOpenResearch(finding.researchSessionId) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Revise Research Notes")
                                            }
                                            Button(
                                                onClick = onPracticeWeakTopics,
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Practice Weak")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SubtlePurple)
                                Text("Latest AI Study Plan & Insights", style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        val ai = uiState.latestFeedback
                        if (ai == null) {
                            val latest = uiState.allCompletedAttempts.firstOrNull()
                            item {
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = latest?.aiFeedbackError ?: "AI feedback is generating or unavailable for the latest test.",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (latest != null) {
                                            OutlinedButton(
                                                onClick = { viewModel.retryFeedbackForAttempt(latest.attemptId) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Generate / Retry AI Feedback")
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            item {
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(1.dp, SubtlePurple.copy(alpha = 0.45f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(ai.performanceSummary, style = MaterialTheme.typography.bodyLarge)
                                        FeedbackSectionList("Main Strengths", ai.mainStrengths, EmeraldSuccess)
                                        FeedbackSectionList("Main Weaknesses", ai.mainWeaknesses, CoralError)
                                        FeedbackSectionList("Repeated Error Patterns", ai.repeatedErrorPatterns, AmberWarning)
                                        FeedbackSectionList("Concepts to Revise", ai.conceptsToRevise, SkyBlue)
                                        FeedbackSectionList("Study Priorities & Improvement Plan", ai.studyPriorities + ai.improvementPlan, SubtlePurple)
                                        Text("Recommended Next Quiz: ${ai.recommendedNextQuiz}", style = MaterialTheme.typography.labelLarge, color = SkyBlue)
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // History & Side-by-Side Attempt Comparison
                    LazyColumn(
                        state = tab3State,
                        modifier = Modifier.fillMaxSize().imePadding(),
                        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (uiState.allCompletedAttempts.size >= 2) {
                            item {
                                val attA = uiState.allCompletedAttempts.find { it.attemptId == uiState.compareAttemptAId }
                                val attB = uiState.allCompletedAttempts.find { it.attemptId == uiState.compareAttemptBId }
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.45f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Filled.Psychology, contentDescription = null, tint = SkyBlue)
                                            Text("Compare Attempts", style = MaterialTheme.typography.titleMedium)
                                        }
                                        Text("Select Attempt A vs Attempt B:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(uiState.allCompletedAttempts.take(8), key = { "a_${it.attemptId}" }) { att ->
                                                FilterChip(
                                                    selected = att.attemptId == uiState.compareAttemptAId,
                                                    onClick = {
                                                        viewModel.selectCompareAttempts(att.attemptId, uiState.compareAttemptBId ?: att.attemptId)
                                                    },
                                                    label = { Text("A: ${att.topicName.take(14)} (${att.accuracyPercent.toInt()}%)") },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                )
                                            }
                                        }
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(uiState.allCompletedAttempts.take(8), key = { "b_${it.attemptId}" }) { att ->
                                                FilterChip(
                                                    selected = att.attemptId == uiState.compareAttemptBId,
                                                    onClick = {
                                                        viewModel.selectCompareAttempts(uiState.compareAttemptAId ?: att.attemptId, att.attemptId)
                                                    },
                                                    label = { Text("B: ${att.topicName.take(14)} (${att.accuracyPercent.toInt()}%)") },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                )
                                            }
                                        }
                                        if (attA != null && attB != null) {
                                            val diff = attB.accuracyPercent - attA.accuracyPercent
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Attempt A", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text("${attA.correctCount}/${attA.totalQuestions} (${attA.accuracyPercent.toInt()}%)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                    Text(formatDuration(attA.durationSeconds), style = MaterialTheme.typography.bodySmall)
                                                }
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text("Delta", style = MaterialTheme.typography.labelMedium)
                                                    Text(
                                                        text = "${if (diff >= 0) "+" else ""}${diff.toInt()}%",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = if (diff >= 0) EmeraldSuccess else CoralError,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                                    Text("Attempt B", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text("${attB.correctCount}/${attB.totalQuestions} (${attB.accuracyPercent.toInt()}%)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                    Text(formatDuration(attB.durationSeconds), style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text("Permanent Result History", style = MaterialTheme.typography.titleMedium)
                        }
                        items(uiState.pagedAttempts, key = { it.attemptId }) { attempt ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenResultDetail(attempt.attemptId) }
                                    .testTag("history_attempt_${attempt.attemptId}"),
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
                                        Text(
                                            text = "Class ${attempt.classLevel} (${attempt.academicSession}) • ${attempt.subjectName} • ${attempt.correctCount}/${attempt.totalQuestions} • ${attempt.quizMode}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = formatTimestamp(attempt.submittedAt ?: attempt.startedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        text = "${attempt.accuracyPercent.toInt()}%",
                                        containerColor = if (attempt.accuracyPercent >= 70) EmeraldSuccess else AmberWarning,
                                        contentColor = if (attempt.accuracyPercent >= 70) EmeraldSuccess else AmberWarning
                                    )
                                }
                            }
                        }

                        if (uiState.hasMoreAttempts) {
                            item {
                                OutlinedButton(
                                    onClick = viewModel::loadMoreAttempts,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("Load More Results")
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
private fun FeedbackSectionList(
    title: String,
    items: List<String>,
    accent: androidx.compose.ui.graphics.Color
) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = accent)
        items.forEach { item ->
            Text("• $item", style = MaterialTheme.typography.bodyMedium)
        }
    }
}
