package com.example.ui.screens.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.McqQuestionEntity
import com.example.data.local.QuestionResponseEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.repository.StudyRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class QuizRunnerUiState(
    val isLoading: Boolean = true,
    val attempt: QuizAttemptEntity? = null,
    val questions: List<McqQuestionEntity> = emptyList(),
    val responsesByQuestionId: Map<String, QuestionResponseEntity> = emptyMap(),
    val currentIndex: Int = 0,
    val elapsedSeconds: Long = 0L,
    val remainingSeconds: Long = 0L,
    val isTimed: Boolean = false,
    val isTimeExpired: Boolean = false,
    val isLearningMode: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

class QuizRunnerViewModel(
    private val attemptId: String,
    private val repository: StudyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizRunnerUiState())
    val uiState: StateFlow<QuizRunnerUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var questionEnteredAtMillis: Long = System.currentTimeMillis()

    init {
        loadAttempt()
    }

    private fun loadAttempt() {
        viewModelScope.launch {
            try {
                val attempt = repository.getAttempt(attemptId)
                    ?: throw IllegalStateException("Quiz attempt not found.")
                val questions = repository.getQuestionsForQuiz(attempt.quizId)
                val responses = repository.getResponses(attemptId).associateBy { it.questionId }
                val isTimed = attempt.hasRecordedTiming
                val expired = isTimed && attempt.remainingSeconds <= 0L && attempt.status != "COMPLETED"
                val isLearning = attempt.quizMode.equals("Learning Mode", ignoreCase = true)

                _uiState.value = QuizRunnerUiState(
                    isLoading = false,
                    attempt = attempt,
                    questions = questions,
                    responsesByQuestionId = responses,
                    currentIndex = attempt.currentQuestionIndex.coerceIn(0, (questions.size - 1).coerceAtLeast(0)),
                    elapsedSeconds = attempt.durationSeconds,
                    remainingSeconds = attempt.remainingSeconds,
                    isTimed = isTimed,
                    isTimeExpired = expired,
                    isLearningMode = isLearning
                )
                questionEnteredAtMillis = System.currentTimeMillis()
                startTimerIfActive(attempt.status != "COMPLETED" && !expired)
            } catch (e: Exception) {
                _uiState.value = QuizRunnerUiState(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Failed to load quiz."
                )
            }
        }
    }

    private fun startTimerIfActive(active: Boolean) {
        if (!active) return
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val cur = _uiState.value
                if (cur.isSubmitting || cur.isTimeExpired || cur.attempt?.status == "COMPLETED") break
                val newElapsed = cur.elapsedSeconds + 1L
                val newRemaining = if (cur.isTimed) (cur.remainingSeconds - 1L).coerceAtLeast(0L) else 0L
                val expiredNow = cur.isTimed && newRemaining == 0L
                _uiState.value = cur.copy(
                    elapsedSeconds = newElapsed,
                    remainingSeconds = newRemaining,
                    isTimeExpired = expiredNow
                )
                if (newElapsed % 5L == 0L || expiredNow) {
                    repository.updateAttemptProgress(attemptId, cur.currentIndex, newRemaining, newElapsed)
                }
                if (expiredNow) {
                    break
                }
            }
        }
    }

    fun selectOption(optionIndex: Int) {
        val cur = _uiState.value
        if (cur.isTimeExpired || cur.isSubmitting) return
        val q = cur.questions.getOrNull(cur.currentIndex) ?: return
        val existing = cur.responsesByQuestionId[q.questionId]
        val deltaSec = ((System.currentTimeMillis() - questionEnteredAtMillis) / 1000L).coerceAtLeast(0L)
        questionEnteredAtMillis = System.currentTimeMillis()

        val updated = QuestionResponseEntity(
            responseId = existing?.responseId ?: "${attemptId}_${q.questionId}",
            attemptId = attemptId,
            questionId = q.questionId,
            selectedOptionIndex = optionIndex,
            isMarkedForReview = existing?.isMarkedForReview ?: false,
            timeSpentSeconds = (existing?.timeSpentSeconds ?: 0L) + deltaSec,
            isCorrectSnapshot = null
        )
        _uiState.value = cur.copy(
            responsesByQuestionId = cur.responsesByQuestionId + (q.questionId to updated)
        )
        viewModelScope.launch {
            repository.saveAnswerSelection(
                attemptId = attemptId,
                questionId = q.questionId,
                selectedOptionIndex = optionIndex,
                isMarkedForReview = updated.isMarkedForReview,
                timeSpentDeltaSeconds = deltaSec
            )
        }
    }

    fun clearAnswer() {
        val cur = _uiState.value
        if (cur.isTimeExpired || cur.isSubmitting) return
        val q = cur.questions.getOrNull(cur.currentIndex) ?: return
        val existing = cur.responsesByQuestionId[q.questionId]
        val updated = QuestionResponseEntity(
            responseId = existing?.responseId ?: "${attemptId}_${q.questionId}",
            attemptId = attemptId,
            questionId = q.questionId,
            selectedOptionIndex = null,
            isMarkedForReview = existing?.isMarkedForReview ?: false,
            timeSpentSeconds = existing?.timeSpentSeconds ?: 0L,
            isCorrectSnapshot = null
        )
        _uiState.value = cur.copy(
            responsesByQuestionId = cur.responsesByQuestionId + (q.questionId to updated)
        )
        viewModelScope.launch {
            repository.saveAnswerSelection(
                attemptId = attemptId,
                questionId = q.questionId,
                selectedOptionIndex = null,
                isMarkedForReview = updated.isMarkedForReview,
                timeSpentDeltaSeconds = 0L
            )
        }
    }

    fun toggleMarkForReview() {
        val cur = _uiState.value
        if (cur.isTimeExpired || cur.isSubmitting) return
        val q = cur.questions.getOrNull(cur.currentIndex) ?: return
        val existing = cur.responsesByQuestionId[q.questionId]
        val newMark = !(existing?.isMarkedForReview ?: false)
        val updated = QuestionResponseEntity(
            responseId = existing?.responseId ?: "${attemptId}_${q.questionId}",
            attemptId = attemptId,
            questionId = q.questionId,
            selectedOptionIndex = existing?.selectedOptionIndex,
            isMarkedForReview = newMark,
            timeSpentSeconds = existing?.timeSpentSeconds ?: 0L,
            isCorrectSnapshot = null
        )
        _uiState.value = cur.copy(
            responsesByQuestionId = cur.responsesByQuestionId + (q.questionId to updated)
        )
        viewModelScope.launch {
            repository.saveAnswerSelection(
                attemptId = attemptId,
                questionId = q.questionId,
                selectedOptionIndex = updated.selectedOptionIndex,
                isMarkedForReview = newMark,
                timeSpentDeltaSeconds = 0L
            )
        }
    }

    fun goToQuestion(index: Int) {
        val cur = _uiState.value
        if (cur.isSubmitting || index !in cur.questions.indices) return
        questionEnteredAtMillis = System.currentTimeMillis()
        _uiState.value = cur.copy(currentIndex = index)
        viewModelScope.launch {
            repository.updateAttemptProgress(attemptId, index, cur.remainingSeconds, cur.elapsedSeconds)
        }
    }

    fun saveExitProgress() {
        val cur = _uiState.value
        viewModelScope.launch {
            repository.updateAttemptProgress(attemptId, cur.currentIndex, cur.remainingSeconds, cur.elapsedSeconds)
        }
    }

    fun submitTest(onSubmitted: (String) -> Unit) {
        val cur = _uiState.value
        if (cur.isSubmitting) return
        timerJob?.cancel()
        _uiState.value = cur.copy(isSubmitting = true)
        viewModelScope.launch {
            try {
                val completed = repository.submitAttempt(
                    attemptId = attemptId,
                    totalDurationSeconds = cur.elapsedSeconds,
                    remainingSeconds = cur.remainingSeconds
                )
                launch { repository.fetchAndSaveAiFeedback(completed.attemptId) }
                onSubmitted(completed.attemptId)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    errorMessage = e.localizedMessage ?: "Submission failed."
                )
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
