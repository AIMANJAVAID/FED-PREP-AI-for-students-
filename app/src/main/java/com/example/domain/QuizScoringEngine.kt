package com.example.domain

import com.example.data.local.McqQuestionEntity
import com.example.data.local.QuestionResponseEntity
import com.example.data.local.QuizAttemptEntity

data class GradedAttemptResult(
    val completedAttempt: QuizAttemptEntity,
    val gradedResponses: List<QuestionResponseEntity>
)

object QuizScoringEngine {

    fun gradeAttempt(
        attempt: QuizAttemptEntity,
        questions: List<McqQuestionEntity>,
        responses: List<QuestionResponseEntity>,
        submittedAtMillis: Long,
        totalDurationSeconds: Long,
        remainingSeconds: Long
    ): GradedAttemptResult {
        require(attempt.status != "COMPLETED") {
            "This attempt has already been submitted."
        }

        val responseMap = responses.associateBy { it.questionId }
        var correct = 0
        var incorrect = 0
        var skipped = 0

        val gradedResponses = questions.map { question ->
            val existing = responseMap[question.questionId]
            val selected = existing?.selectedOptionIndex
            val isCorrect: Boolean? = when (selected) {
                null -> {
                    skipped++
                    null
                }
                question.correctOptionIndex -> {
                    correct++
                    true
                }
                else -> {
                    incorrect++
                    false
                }
            }
            QuestionResponseEntity(
                responseId = existing?.responseId ?: "${attempt.attemptId}_${question.questionId}",
                attemptId = attempt.attemptId,
                questionId = question.questionId,
                selectedOptionIndex = selected,
                isMarkedForReview = existing?.isMarkedForReview ?: false,
                timeSpentSeconds = existing?.timeSpentSeconds ?: 0L,
                isCorrectSnapshot = isCorrect
            )
        }

        val total = questions.size
        val accuracy = if (total > 0) (correct.toDouble() / total.toDouble()) * 100.0 else 0.0

        val completedAttempt = attempt.copy(
            status = "COMPLETED",
            totalQuestions = total,
            correctCount = correct,
            incorrectCount = incorrect,
            skippedCount = skipped,
            accuracyPercent = accuracy,
            durationSeconds = totalDurationSeconds.coerceAtLeast(0L),
            remainingSeconds = remainingSeconds.coerceAtLeast(0L),
            submittedAt = submittedAtMillis
        )

        return GradedAttemptResult(
            completedAttempt = completedAttempt,
            gradedResponses = gradedResponses
        )
    }
}
