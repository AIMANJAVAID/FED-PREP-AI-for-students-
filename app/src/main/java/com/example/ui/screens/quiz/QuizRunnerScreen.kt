package com.example.ui.screens.quiz

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDuration
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoyalBlueBright
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SubtlePurple

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizRunnerScreen(
    uiState: QuizRunnerUiState,
    viewModel: QuizRunnerViewModel,
    onExitToPractice: () -> Unit,
    onNavigateHome: () -> Unit,
    onSubmitted: (String) -> Unit
) {
    var showNavigator by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var exitToHomeTarget by remember { mutableStateOf(false) }

    BackHandler {
        if (!uiState.isTimeExpired && !uiState.isSubmitting) {
            exitToHomeTarget = false
            showExitConfirm = true
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        when {
            uiState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            uiState.errorMessage != null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(uiState.errorMessage, color = CoralError)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onNavigateHome, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Home")
                            }
                            Button(onClick = onExitToPractice, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Back to Practice")
                            }
                        }
                    }
                }
            }
            uiState.questions.isNotEmpty() -> {
                val question = uiState.questions[uiState.currentIndex]
                val response = uiState.responsesByQuestionId[question.questionId]
                val selectedOption = response?.selectedOptionIndex
                val isMarked = response?.isMarkedForReview ?: false
                val total = uiState.questions.size
                val answeredCount = uiState.responsesByQuestionId.values.count { it.selectedOptionIndex != null }
                val markedCount = uiState.responsesByQuestionId.values.count { it.isMarkedForReview }
                val unansweredCount = (total - answeredCount).coerceAtLeast(0)
                val inputsLocked = uiState.isTimeExpired || uiState.isSubmitting

                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                    ) {
                        // Top Quiz Bar with Back, Title, Timer, Navigator, and Home
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    exitToHomeTarget = false
                                    showExitConfirm = true
                                },
                                modifier = Modifier.testTag("quiz_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit quiz")
                            }
                            IconButton(
                                onClick = {
                                    exitToHomeTarget = true
                                    showExitConfirm = true
                                },
                                modifier = Modifier.testTag("quiz_home_button")
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = "Go to Home")
                            }
                            Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                                Text(
                                    text = uiState.attempt?.topicName ?: "Quiz",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Question ${uiState.currentIndex + 1} of $total • ${uiState.attempt?.quizMode ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SkyBlue
                                )
                            }
                            if (uiState.isTimed) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(end = 6.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Timer,
                                        contentDescription = "Remaining time",
                                        tint = if (uiState.remainingSeconds < 60) CoralError else AmberWarning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = formatDuration(uiState.remainingSeconds),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                        color = if (uiState.remainingSeconds < 60) CoralError else AmberWarning
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showNavigator = true },
                                modifier = Modifier.testTag("quiz_navigator_button")
                            ) {
                                Icon(Icons.Filled.GridView, contentDescription = "Question navigator")
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (uiState.currentIndex + 1).toFloat() / total.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(4.dp),
                            color = SkyBlue
                        )

                        // Question Content
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .imePadding()
                                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill(question.questionType, SkyBlue, SkyBlue)
                                StatusPill(question.cognitiveSkill, SubtlePurple, SubtlePurple)
                                StatusPill(question.difficulty, AmberWarning, AmberWarning)
                                StatusPill(question.sourceClassification, RoyalBlueBright, RoyalBlueBright)
                            }

                            Text(
                                text = question.statement,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )

                            val options = listOf(question.optionA, question.optionB, question.optionC, question.optionD)
                            val optionLabels = listOf("A", "B", "C", "D")

                            options.forEachIndexed { idx, optText ->
                                val isSelected = selectedOption == idx
                                val showImmediateKey = uiState.isLearningMode && selectedOption != null
                                val isRightOption = idx == question.correctOptionIndex

                                val borderColor = when {
                                    showImmediateKey && isRightOption -> EmeraldSuccess
                                    showImmediateKey && isSelected && !isRightOption -> CoralError
                                    isSelected -> SkyBlue
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                                val bgColor = when {
                                    showImmediateKey && isRightOption -> EmeraldSuccess.copy(alpha = 0.14f)
                                    showImmediateKey && isSelected && !isRightOption -> CoralError.copy(alpha = 0.14f)
                                    isSelected -> SkyBlue.copy(alpha = 0.16f)
                                    else -> MaterialTheme.colorScheme.surfaceContainer
                                }

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .clickable(enabled = !inputsLocked) { viewModel.selectOption(idx) }
                                        .testTag("quiz_option_$idx"),
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = bgColor),
                                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) SkyBlue else MaterialTheme.colorScheme.surfaceContainerHigh
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = optionLabels[idx],
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = optText,
                                            style = MaterialTheme.typography.bodyLarge,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            if (uiState.isLearningMode && selectedOption != null) {
                                val wasRight = selectedOption == question.correctOptionIndex
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(
                                        containerColor = (if (wasRight) EmeraldSuccess else AmberWarning).copy(alpha = 0.12f)
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        (if (wasRight) EmeraldSuccess else AmberWarning).copy(alpha = 0.45f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (wasRight) "Correct!" else "Explanation (Correct: ${optionLabels[question.correctOptionIndex]})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (wasRight) EmeraldSuccess else AmberWarning
                                        )
                                        Text(question.explanation, style = MaterialTheme.typography.bodyMedium)
                                        if (question.sourceReference.isNotBlank()) {
                                            Text(
                                                text = "Source: ${question.sourceReference}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = viewModel::toggleMarkForReview,
                                    enabled = !inputsLocked,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("quiz_mark_review_button")
                                ) {
                                    Icon(
                                        imageVector = if (isMarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = null,
                                        tint = if (isMarked) AmberWarning else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isMarked) "Marked" else "Mark Review")
                                }
                                OutlinedButton(
                                    onClick = viewModel::clearAnswer,
                                    enabled = selectedOption != null && !inputsLocked,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("quiz_clear_answer_button")
                                ) {
                                    Icon(Icons.Filled.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Clear Answer")
                                }
                            }
                        }

                        // Bottom Quiz Controls
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            tonalElevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.goToQuestion(uiState.currentIndex - 1) },
                                    enabled = uiState.currentIndex > 0 && !uiState.isSubmitting,
                                    modifier = Modifier.height(48.dp).testTag("quiz_prev_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Prev")
                                }

                                if (uiState.currentIndex < total - 1) {
                                    Button(
                                        onClick = { viewModel.goToQuestion(uiState.currentIndex + 1) },
                                        enabled = !uiState.isSubmitting,
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("quiz_next_button")
                                    ) {
                                        Text("Next Question")
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next")
                                    }
                                } else {
                                    Button(
                                        onClick = { showSubmitConfirm = true },
                                        enabled = !uiState.isSubmitting,
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("quiz_submit_button")
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (uiState.isSubmitting) "Submitting..." else "Submit Test")
                                    }
                                }
                            }
                        }
                    }
                }

                // Question Navigator Dialog (scrollable for up to 50 questions)
                if (showNavigator) {
                    AlertDialog(
                        onDismissRequest = { showNavigator = false },
                        title = { Text("Question Navigator") },
                        text = {
                            Column(
                                modifier = Modifier
                                    .heightIn(max = 380.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Answered: $answeredCount • Marked: $markedCount • Unanswered: $unansweredCount",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    uiState.questions.forEachIndexed { idx, q ->
                                        val r = uiState.responsesByQuestionId[q.questionId]
                                        val isCurrent = idx == uiState.currentIndex
                                        val color = when {
                                            r?.isMarkedForReview == true -> AmberWarning
                                            r?.selectedOptionIndex != null -> EmeraldSuccess
                                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clickable {
                                                    viewModel.goToQuestion(idx)
                                                    showNavigator = false
                                                },
                                            shape = RoundedCornerShape(10.dp),
                                            color = color.copy(alpha = if (r?.selectedOptionIndex != null || r?.isMarkedForReview == true) 0.28f else 1f),
                                            border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) SkyBlue else MaterialTheme.colorScheme.outline)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("${idx + 1}", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        showNavigator = false
                                        showSubmitConfirm = true
                                    },
                                    enabled = !uiState.isSubmitting,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("Review & Submit Test")
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showNavigator = false }) { Text("Close") }
                        }
                    )
                }

                // Pre-Submit Confirmation Modal
                if (showSubmitConfirm) {
                    AlertDialog(
                        onDismissRequest = { showSubmitConfirm = false },
                        title = { Text("Submit Assessment?") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Answered: $answeredCount / $total")
                                Text("Unanswered: $unansweredCount")
                                Text("Marked for Review: $markedCount")
                                if (uiState.isTimed) {
                                    Text("Remaining Time: ${formatDuration(uiState.remainingSeconds)}")
                                }
                                Text(
                                    text = "Once submitted, your answers will be graded and saved to your permanent Analyzer history.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showSubmitConfirm = false
                                    viewModel.submitTest(onSubmitted)
                                },
                                enabled = !uiState.isSubmitting,
                                modifier = Modifier.testTag("quiz_confirm_submit_button")
                            ) {
                                Text("Confirm Submit")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showSubmitConfirm = false }) { Text("Continue Quiz") }
                        }
                    )
                }

                // Time's Up! Modal — locks answers and prompts user to open Result & Progress Report
                if (uiState.isTimeExpired) {
                    AlertDialog(
                        onDismissRequest = { /* Non-dismissible: user must proceed to Result Report */ },
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Timer, contentDescription = null, tint = CoralError)
                                Text("Time's Up!")
                            }
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Your quiz timer has reached 00:00 and answer selection is now locked.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text("Answered: $answeredCount / $total", style = MaterialTheme.typography.labelLarge, color = SkyBlue)
                                Text("Unanswered: $unansweredCount", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "Tap below to grade your answers and open your Result & Progress Report.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = { viewModel.submitTest(onSubmitted) },
                                enabled = !uiState.isSubmitting,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("quiz_timeout_go_result_button")
                            ) {
                                if (uiState.isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Generating Report...")
                                } else {
                                    Text("Go to Result & Progress Report")
                                }
                            }
                        }
                    )
                }

                // Exit Confirmation Modal (Preserves In-Progress without polluting Analyzer)
                if (showExitConfirm && !uiState.isTimeExpired) {
                    AlertDialog(
                        onDismissRequest = { showExitConfirm = false },
                        title = { Text("Pause & Exit Quiz?") },
                        text = {
                            Text("Your answers are auto-saved as In Progress. Unsubmitted quizzes will not affect your official Analyzer statistics.")
                        },
                        confirmButton = {
                            Button(onClick = {
                                showExitConfirm = false
                                viewModel.saveExitProgress()
                                if (exitToHomeTarget) onNavigateHome() else onExitToPractice()
                            }) {
                                Text(if (exitToHomeTarget) "Save & Go Home" else "Save & Exit")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showExitConfirm = false }) { Text("Stay") }
                        }
                    )
                }
            }
        }
    }
}
