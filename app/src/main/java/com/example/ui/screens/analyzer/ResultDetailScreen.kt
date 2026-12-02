package com.example.ui.screens.analyzer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.MetricStatCard
import com.example.ui.components.SkeletonShimmerCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDuration
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SubtlePurple
import kotlinx.coroutines.launch

@Composable
fun ResultDetailScreen(
    uiState: ResultDetailUiState,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onRetryAiFeedback: () -> Unit,
    onOpenResearch: (String) -> Unit,
    onRetakeSameQuiz: (String) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (uiState.isLoading || uiState.attempt == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Surface
        }

        val attempt = uiState.attempt
        val optionLabels = listOf("A", "B", "C", "D")
        val hasDurationRow = attempt.hasRecordedTiming || attempt.durationSeconds > 0
        val reviewHeaderIndex = if (hasDurationRow) 4 else 3

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("result_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    IconButton(onClick = onHome, modifier = Modifier.testTag("result_home_button")) {
                        Icon(Icons.Filled.Home, contentDescription = "Home")
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(attempt.topicName, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        Text(
                            text = "Class ${attempt.classLevel} (${attempt.academicSession}) • ${attempt.subjectName} • ${attempt.quizMode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    StatusPill(
                        text = "${attempt.accuracyPercent.toInt()}%",
                        containerColor = if (attempt.accuracyPercent >= 70.0) EmeraldSuccess else AmberWarning,
                        contentColor = if (attempt.accuracyPercent >= 70.0) EmeraldSuccess else AmberWarning
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricStatCard("Score", "${attempt.correctCount}/${attempt.totalQuestions}", Icons.Filled.CheckCircle, EmeraldSuccess, Modifier.weight(1f))
                            MetricStatCard("Wrong", "${attempt.incorrectCount}", Icons.Filled.CheckCircle, CoralError, Modifier.weight(1f))
                            MetricStatCard("Skipped", "${attempt.skippedCount}", Icons.Filled.CheckCircle, AmberWarning, Modifier.weight(1f))
                        }
                    }

                    if (hasDurationRow) {
                        item {
                            Text(
                                text = "Time Taken: ${formatDuration(attempt.durationSeconds)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = SkyBlue
                            )
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onRetakeSameQuiz(attempt.quizId) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("result_retake_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retake Same MCQs")
                                }
                                OutlinedButton(
                                    onClick = { onOpenResearch(attempt.researchSessionId) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Research")
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            listState.animateScrollToItem(reviewHeaderIndex)
                                        }
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("result_review_answers_button")
                                ) {
                                    Icon(Icons.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Review Answers")
                                }
                                OutlinedButton(
                                    onClick = onOpenAnalyzer,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("result_open_analyzer_button")
                                ) {
                                    Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Progress Analyzer")
                                }
                            }
                        }
                    }

                    // AI Personalized Feedback Card
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, SubtlePurple.copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SubtlePurple)
                                    Text("AI Personalized Analysis", style = MaterialTheme.typography.titleMedium)
                                }
                                when (attempt.aiFeedbackStatus) {
                                    "LOADING" -> SkeletonShimmerCard(lines = 3)
                                    "ERROR" -> {
                                        Text(
                                            text = attempt.aiFeedbackError ?: "AI feedback failed, but your score is safely stored.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = CoralError
                                        )
                                        OutlinedButton(onClick = onRetryAiFeedback, modifier = Modifier.heightIn(min = 48.dp)) {
                                            Text("Retry AI Analysis")
                                        }
                                    }
                                    "SUCCESS" -> {
                                        val fb = uiState.aiFeedback
                                        if (fb != null) {
                                            Text(fb.performanceSummary, style = MaterialTheme.typography.bodyMedium)
                                            if (fb.conceptsToRevise.isNotEmpty()) {
                                                Text("Revise: ${fb.conceptsToRevise.joinToString(", ")}", style = MaterialTheme.typography.labelLarge, color = SkyBlue)
                                            }
                                            fb.improvementPlan.forEach { step ->
                                                Text("• $step", style = MaterialTheme.typography.bodySmall)
                                            }
                                            Text("Next Step: ${fb.recommendedNextQuiz}", style = MaterialTheme.typography.labelMedium, color = SubtlePurple)
                                        }
                                    }
                                    else -> {
                                        OutlinedButton(onClick = onRetryAiFeedback, modifier = Modifier.heightIn(min = 48.dp)) {
                                            Text("Generate AI Analysis")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Question-by-Question Review", style = MaterialTheme.typography.titleMedium)
                    }

                    itemsIndexed(uiState.questions, key = { _, q -> q.questionId }) { idx, q ->
                        val resp = uiState.responsesByQuestionId[q.questionId]
                        val chosen = resp?.selectedOptionIndex
                        val options = listOf(q.optionA, q.optionB, q.optionC, q.optionD)
                        val isCorrect = chosen == q.correctOptionIndex
                        val statusColor = when {
                            chosen == null -> AmberWarning
                            isCorrect -> EmeraldSuccess
                            else -> CoralError
                        }
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Q${idx + 1} • ${q.questionType} (${q.cognitiveSkill})", style = MaterialTheme.typography.labelLarge, color = SkyBlue)
                                    StatusPill(
                                        text = when {
                                            chosen == null -> "Skipped"
                                            isCorrect -> "Correct"
                                            else -> "Incorrect"
                                        },
                                        containerColor = statusColor,
                                        contentColor = statusColor
                                    )
                                }
                                Text(q.statement, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "Your Answer: ${if (chosen == null) "None" else "${optionLabels[chosen]}. ${options[chosen]}"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = statusColor
                                )
                                Text(
                                    text = "Correct Answer: ${optionLabels[q.correctOptionIndex]}. ${options[q.correctOptionIndex]}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldSuccess
                                )
                                Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
