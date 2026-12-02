package com.example.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.curriculum.AcademicStream
import com.example.data.curriculum.CurriculumSubject
import com.example.data.curriculum.FbiseCurriculum
import com.example.data.local.ActiveAcademicContext
import com.example.data.local.QuizAttemptEntity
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

data class HomeUiState(
    val profile: StudentProfileEntity? = null,
    val activeContext: ActiveAcademicContext = ActiveAcademicContext(),
    val subjects: List<CurriculumSubject> = emptyList(),
    val recentResearch: List<ResearchSessionEntity> = emptyList(),
    val recentQuizzes: List<QuizEntity> = emptyList(),
    val latestResults: List<QuizAttemptEntity> = emptyList(),
    val inProgressAttempt: QuizAttemptEntity? = null,
    val analytics: PerformanceAnalyticsReport? = null,
    val recommendedActionTitle: String = "Start by researching your first FBISE topic",
    val recommendedActionSubtitle: String = "Pick a subject and chapter to generate grounded syllabus notes.",
    val quickQuizStep: String? = null,
    val quickQuizError: String? = null
)

class HomeViewModel(
    private val repository: StudyRepository
) : ViewModel() {

    private val quickQuizStep = MutableStateFlow<String?>(null)
    private val quickQuizError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.studentProfile,
        repository.activeContext,
        repository.allResearchSessions,
        repository.allQuizzes,
        repository.completedAttempts,
        repository.latestInProgressAttempt,
        repository.analyticsReport,
        quickQuizStep,
        quickQuizError
    ) { values ->
        val profile = values[0] as StudentProfileEntity?
        val context = values[1] as ActiveAcademicContext
        val research = (values[2] as List<*>).filterIsInstance<ResearchSessionEntity>()
        val quizzes = (values[3] as List<*>).filterIsInstance<QuizEntity>()
        val completed = (values[4] as List<*>).filterIsInstance<QuizAttemptEntity>()
        val inProgress = values[5] as QuizAttemptEntity?
        val analytics = values[6] as PerformanceAnalyticsReport
        val qStep = values[7] as String?
        val qErr = values[8] as String?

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

        val weakTop = analytics.weakTopics.firstOrNull()
        val unstartedQuiz = quizzes.firstOrNull { it.completionStatus == "NOT_STARTED" }
        val latestRes = research.firstOrNull()

        val (recTitle, recSub) = when {
            inProgress != null ->
                "Resume ${inProgress.topicName}" to "You have an unfinished ${inProgress.quizMode} assessment (${inProgress.totalQuestions} MCQs)."
            weakTop != null ->
                "Revise Weak Topic: ${weakTop.topicName}" to "${weakTop.subjectName} accuracy is ${weakTop.accuracyPercent.toInt()}%. Review notes and practice similar MCQs."
            unstartedQuiz != null ->
                "Start Quiz: ${unstartedQuiz.topicName}" to "${unstartedQuiz.questionCount} ${unstartedQuiz.difficulty} MCQs are ready."
            latestRes != null && quizzes.none { it.researchSessionId == latestRes.researchSessionId } ->
                "Generate MCQs for ${latestRes.topicName}" to "Your research session is verified. Test your understanding now."
            research.isEmpty() ->
                "Research Your First FBISE Topic" to "Select a subject below or use Quick Quiz Setup to start."
            else ->
                "Explore a New Chapter" to "Keep building mastery across your Class ${profile?.classLevel ?: 9} subjects."
        }

        HomeUiState(
            profile = profile,
            activeContext = context,
            subjects = subjects,
            recentResearch = research.take(4),
            recentQuizzes = quizzes.take(4),
            latestResults = completed.take(4),
            inProgressAttempt = inProgress,
            analytics = analytics,
            recommendedActionTitle = recTitle,
            recommendedActionSubtitle = recSub,
            quickQuizStep = qStep,
            quickQuizError = qErr
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun selectSubjectContext(subject: CurriculumSubject) {
        viewModelScope.launch {
            val chapter = subject.chapters.firstOrNull()
            val topic = chapter?.topics?.firstOrNull()
            repository.updateActiveContext(
                subjectId = subject.id,
                chapterId = chapter?.id.orEmpty(),
                topicId = topic?.id.orEmpty(),
                topicName = topic?.title.orEmpty()
            )
        }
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
        if (quickQuizStep.value != null) return
        if (topicName.isBlank()) {
            quickQuizError.value = "Please pick or enter a topic before generating a quiz."
            return
        }
        viewModelScope.launch {
            quickQuizError.value = null
            quickQuizStep.value = "Starting..."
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
                    onStepProgress = { step -> quickQuizStep.value = step }
                )
                quickQuizStep.value = null
                onAttemptReady(attempt.attemptId)
            } catch (e: Exception) {
                quickQuizStep.value = null
                quickQuizError.value = e.localizedMessage ?: "Unable to generate quick quiz."
            }
        }
    }

    fun dismissQuickQuizError() {
        quickQuizError.value = null
    }
}
