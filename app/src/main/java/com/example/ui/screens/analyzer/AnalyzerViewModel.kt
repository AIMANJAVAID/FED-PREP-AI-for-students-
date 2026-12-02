package com.example.ui.screens.analyzer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiPersonalizedFeedback
import com.example.data.local.McqQuestionEntity
import com.example.data.local.QuestionResponseEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.repository.StudyRepository
import com.example.domain.PerformanceAnalyticsReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AnalyzerUiState(
    val report: PerformanceAnalyticsReport? = null,
    val pagedAttempts: List<QuizAttemptEntity> = emptyList(),
    val allCompletedAttempts: List<QuizAttemptEntity> = emptyList(),
    val hasMoreAttempts: Boolean = false,
    val latestFeedback: AiPersonalizedFeedback? = null,
    val latestAttemptWithFeedback: QuizAttemptEntity? = null,
    val compareAttemptAId: String? = null,
    val compareAttemptBId: String? = null
)

data class ResultDetailUiState(
    val isLoading: Boolean = true,
    val attempt: QuizAttemptEntity? = null,
    val questions: List<McqQuestionEntity> = emptyList(),
    val responsesByQuestionId: Map<String, QuestionResponseEntity> = emptyMap(),
    val aiFeedback: AiPersonalizedFeedback? = null
)

class AnalyzerViewModel(
    private val repository: StudyRepository
) : ViewModel() {

    private val pageLimit = MutableStateFlow(10)
    private val compareA = MutableStateFlow<String?>(null)
    private val compareB = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AnalyzerUiState> = combine(
        repository.analyticsReport,
        repository.completedAttempts,
        pageLimit,
        compareA,
        compareB
    ) { report, completed, limit, cA, cB ->
        val latestWithFeedback = completed.firstOrNull { !it.aiFeedbackJson.isNullOrBlank() }
        val feedback = repository.parseFeedback(latestWithFeedback?.aiFeedbackJson)
        val defaultA = cA?.takeIf { id -> completed.any { it.attemptId == id } }
            ?: completed.getOrNull(1)?.attemptId
        val defaultB = cB?.takeIf { id -> completed.any { it.attemptId == id } }
            ?: completed.firstOrNull()?.attemptId

        AnalyzerUiState(
            report = report,
            pagedAttempts = completed.take(limit),
            allCompletedAttempts = completed,
            hasMoreAttempts = completed.size > limit,
            latestFeedback = feedback,
            latestAttemptWithFeedback = latestWithFeedback,
            compareAttemptAId = defaultA,
            compareAttemptBId = defaultB
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AnalyzerUiState()
    )

    fun loadMoreAttempts() {
        pageLimit.value += 10
    }

    fun selectCompareAttempts(attemptAId: String, attemptBId: String) {
        compareA.value = attemptAId
        compareB.value = attemptBId
    }

    fun retryFeedbackForAttempt(attemptId: String) {
        viewModelScope.launch {
            repository.fetchAndSaveAiFeedback(attemptId)
        }
    }
}

class ResultDetailViewModel(
    private val attemptId: String,
    private val repository: StudyRepository
) : ViewModel() {

    private val questionsFlow = MutableStateFlow<List<McqQuestionEntity>>(emptyList())

    val uiState: StateFlow<ResultDetailUiState> = combine(
        repository.observeAttempt(attemptId),
        repository.observeResponses(attemptId),
        questionsFlow
    ) { attempt, responses, questions ->
        ResultDetailUiState(
            isLoading = attempt == null,
            attempt = attempt,
            questions = questions,
            responsesByQuestionId = responses.associateBy { it.questionId },
            aiFeedback = repository.parseFeedback(attempt?.aiFeedbackJson)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ResultDetailUiState()
    )

    init {
        viewModelScope.launch {
            val att = repository.getAttempt(attemptId) ?: return@launch
            questionsFlow.value = repository.getQuestionsForQuiz(att.quizId)
        }
    }

    fun retryAiFeedback() {
        viewModelScope.launch {
            repository.fetchAndSaveAiFeedback(attemptId)
        }
    }
}
