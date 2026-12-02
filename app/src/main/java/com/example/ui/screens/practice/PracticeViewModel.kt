package com.example.ui.screens.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.curriculum.AcademicStream
import com.example.data.curriculum.CurriculumSubject
import com.example.data.curriculum.FbiseCurriculum
import com.example.data.local.ActiveAcademicContext
import com.example.data.local.QuizEntity
import com.example.data.local.ResearchSessionEntity
import com.example.data.local.StudentProfileEntity
import com.example.data.repository.StudyRepository
import com.example.domain.PerformanceAnalyticsReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PracticeActionState {
    data object Idle : PracticeActionState
    data class Generating(val stepLabel: String = "Generating MCQs...") : PracticeActionState
    data class Error(val message: String) : PracticeActionState
}

data class PracticeUiState(
    val profile: StudentProfileEntity? = null,
    val subjects: List<CurriculumSubject> = emptyList(),
    val activeContext: ActiveAcademicContext = ActiveAcademicContext(),
    val validatedSessions: List<ResearchSessionEntity> = emptyList(),
    val selectedResearchId: String? = null,
    val quizHistory: List<QuizEntity> = emptyList(),
    val totalHistoryCount: Int = 0,
    val hasMoreHistory: Boolean = false,
    val weakTopics: List<String> = emptyList(),
    val searchQuery: String = "",
    val statusFilter: String = "ALL",
    val actionState: PracticeActionState = PracticeActionState.Idle
)

class PracticeViewModel(
    private val repository: StudyRepository
) : ViewModel() {

    private val selectedResearchId = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")
    private val statusFilter = MutableStateFlow("ALL")
    private val pageLimit = MutableStateFlow(12)
    private val actionState = MutableStateFlow<PracticeActionState>(PracticeActionState.Idle)
    private var navigationInFlight = false

    val uiState: StateFlow<PracticeUiState> = combine(
        repository.studentProfile,
        repository.activeContext,
        repository.allResearchSessions,
        repository.allQuizzes,
        repository.analyticsReport,
        selectedResearchId,
        searchQuery,
        statusFilter,
        pageLimit,
        actionState
    ) { values ->
        val profile = values[0] as StudentProfileEntity?
        val activeCtx = values[1] as ActiveAcademicContext
        val allRes = (values[2] as List<*>).filterIsInstance<ResearchSessionEntity>()
        val validated = allRes.filter { it.verificationStatus in listOf("VERIFIED", "PARTIAL") }
        val allQuizzes = (values[3] as List<*>).filterIsInstance<QuizEntity>()
        val report = values[4] as PerformanceAnalyticsReport
        val selId = values[5] as String?
        val query = values[6] as String
        val status = values[7] as String
        val limit = values[8] as Int
        val actState = values[9] as PracticeActionState

        val subjects = if (profile != null) {
            val stream = runCatching { AcademicStream.valueOf(profile.stream) }
                .getOrDefault(FbiseCurriculum.streamsForClass(profile.classLevel).first())
            val allStreamSubjects = FbiseCurriculum.subjectsFor(profile.classLevel, stream)
            val preferredIds = profile.selectedSubjectIdsCsv.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
            if (preferredIds.isNotEmpty()) {
                allStreamSubjects.filter { it.id in preferredIds }.ifEmpty { allStreamSubjects }
            } else {
                allStreamSubjects
            }
        } else emptyList()

        val filtered = allQuizzes.filter { q ->
            val matchStatus = status == "ALL" || q.completionStatus == status
            val matchQuery = query.isBlank() ||
                q.topicName.contains(query, ignoreCase = true) ||
                q.subjectName.contains(query, ignoreCase = true) ||
                q.chapterName.contains(query, ignoreCase = true)
            matchStatus && matchQuery
        }

        val activeSelected = selId?.takeIf { id -> validated.any { it.researchSessionId == id } }
            ?: validated.firstOrNull()?.researchSessionId

        PracticeUiState(
            profile = profile,
            subjects = subjects,
            activeContext = activeCtx,
            validatedSessions = validated,
            selectedResearchId = activeSelected,
            quizHistory = filtered.take(limit),
            totalHistoryCount = filtered.size,
            hasMoreHistory = filtered.size > limit,
            weakTopics = report.weakTopics.map { it.topicName },
            searchQuery = query,
            statusFilter = status,
            actionState = actState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PracticeUiState()
    )

    fun preselectResearchSession(researchSessionId: String) {
        selectedResearchId.value = researchSessionId
    }

    fun updateSearch(q: String) {
        searchQuery.value = q
    }

    fun updateStatusFilter(status: String) {
        statusFilter.value = status
    }

    fun loadMoreHistory() {
        pageLimit.value += 12
    }

    fun dismissError() {
        actionState.value = PracticeActionState.Idle
    }

    fun generateQuickQuiz(
        subjectId: String,
        subjectName: String,
        chapterId: String,
        chapterName: String,
        topicId: String,
        topicName: String,
        difficulty: String,
        questionCount: Int,
        quizMode: String,
        timeLimitMinutes: Int,
        onAttemptReady: (String) -> Unit
    ) {
        if (actionState.value is PracticeActionState.Generating) return
        if (topicName.isBlank()) {
            actionState.value = PracticeActionState.Error("Please select or enter a topic.")
            return
        }
        viewModelScope.launch {
            actionState.value = PracticeActionState.Generating("1/2 Researching FBISE syllabus...")
            try {
                val attempt = repository.generateQuickQuizWithAutoResearch(
                    subjectId = subjectId,
                    subjectName = subjectName,
                    chapterId = chapterId,
                    chapterName = chapterName,
                    topicId = topicId,
                    topicName = topicName,
                    difficulty = difficulty,
                    questionCount = questionCount.coerceIn(1, 50),
                    quizMode = quizMode,
                    timeLimitMinutes = timeLimitMinutes,
                    onStepProgress = { label -> actionState.value = PracticeActionState.Generating(label) }
                )
                actionState.value = PracticeActionState.Idle
                onAttemptReady(attempt.attemptId)
            } catch (e: Exception) {
                actionState.value = PracticeActionState.Error(
                    e.localizedMessage ?: "Failed to generate MCQs."
                )
            }
        }
    }

    fun generateAndStartQuiz(
        researchSessionId: String,
        difficulty: String,
        questionCount: Int,
        quizMode: String,
        practiceScope: String,
        timeLimitMinutes: Int,
        weakConcepts: List<String> = emptyList(),
        onAttemptReady: (String) -> Unit
    ) {
        if (actionState.value is PracticeActionState.Generating) return
        val safeCount = questionCount.coerceIn(1, 50)
        viewModelScope.launch {
            actionState.value = PracticeActionState.Generating("Generating $safeCount FBISE MCQs...")
            try {
                val quiz = repository.generateQuizFromResearch(
                    researchSessionId = researchSessionId,
                    difficulty = difficulty,
                    questionCount = safeCount,
                    quizMode = quizMode,
                    practiceScope = practiceScope,
                    timeLimitMinutes = timeLimitMinutes,
                    weakConcepts = weakConcepts
                )
                val attempt = repository.startOrResumeAttempt(quiz.quizId, forceNewRetake = false)
                actionState.value = PracticeActionState.Idle
                onAttemptReady(attempt.attemptId)
            } catch (e: Exception) {
                actionState.value = PracticeActionState.Error(
                    e.localizedMessage ?: "Failed to generate MCQs."
                )
            }
        }
    }

    fun retakeSameMcqs(quizId: String, onAttemptReady: (String) -> Unit) {
        if (navigationInFlight || actionState.value is PracticeActionState.Generating) return
        navigationInFlight = true
        viewModelScope.launch {
            try {
                val attempt = repository.startOrResumeAttempt(quizId, forceNewRetake = true)
                onAttemptReady(attempt.attemptId)
            } catch (e: Exception) {
                actionState.value = PracticeActionState.Error(
                    e.localizedMessage ?: "Unable to start retake."
                )
            } finally {
                navigationInFlight = false
            }
        }
    }

    fun resumeOrStartQuiz(quizId: String, onAttemptReady: (String) -> Unit) {
        if (navigationInFlight || actionState.value is PracticeActionState.Generating) return
        navigationInFlight = true
        viewModelScope.launch {
            try {
                val attempt = repository.startOrResumeAttempt(quizId, forceNewRetake = false)
                onAttemptReady(attempt.attemptId)
            } catch (e: Exception) {
                actionState.value = PracticeActionState.Error(
                    e.localizedMessage ?: "Unable to open quiz."
                )
            } finally {
                navigationInFlight = false
            }
        }
    }

    fun practiceSimilarMcqs(quiz: QuizEntity, onAttemptReady: (String) -> Unit) {
        val weakConcepts = uiState.value.weakTopics.take(3)
        generateAndStartQuiz(
            researchSessionId = quiz.researchSessionId,
            difficulty = quiz.difficulty,
            questionCount = quiz.questionCount,
            quizMode = quiz.quizMode,
            practiceScope = "SIMILAR_PRACTICE",
            timeLimitMinutes = quiz.timeLimitMinutes,
            weakConcepts = weakConcepts,
            onAttemptReady = onAttemptReady
        )
    }
}
