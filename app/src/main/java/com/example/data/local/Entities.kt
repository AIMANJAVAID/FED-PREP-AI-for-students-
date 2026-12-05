package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "student_profile")
data class StudentProfileEntity(
    @PrimaryKey val studentId: String,
    val name: String,
    val classLevel: Int,
    val educationLevel: String,
    val stream: String,
    val board: String = "FBISE",
    val academicSession: String,
    val preferredLanguage: String,
    val createdAt: Long,
    val updatedAt: Long,
    val firebaseUid: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val curriculumTrack: String = "REGULAR_NEW_SCHEME",
    val selectedSubjectIdsCsv: String = "",
    val onboardingCompleted: Boolean = true
)

@Entity(
    tableName = "research_sessions",
    indices = [
        Index(value = ["classLevel", "subjectId", "chapterId", "topicName"]),
        Index(value = ["updatedAt"])
    ]
)
data class ResearchSessionEntity(
    @PrimaryKey val researchSessionId: String,
    val studentId: String,
    val classLevel: Int,
    val board: String,
    val academicSession: String,
    val subjectId: String,
    val subjectName: String,
    val chapterId: String,
    val chapterName: String,
    val topicId: String,
    val topicName: String,
    val topicOverview: String,
    val importantDefinitionsJson: String,
    val keyConceptsJson: String,
    val importantPointsJson: String,
    val formulasAndEquationsJson: String,
    val diagramsAndVisualsJson: String,
    val processesAndMechanismsJson: String,
    val differencesAndComparisonsJson: String,
    val importantFactsJson: String,
    val commonMisconceptionsJson: String,
    val examRelevantPointsJson: String,
    val learningOutcomesJson: String,
    val sourceReferencesJson: String,
    val searchQueriesJson: String,
    val searchEntryPointHtml: String,
    val verificationStatus: String, // VERIFIED, PARTIAL, OUTSIDE_SYLLABUS, UNVERIFIED, FAILED
    val verificationSummary: String,
    val bookmarkedSectionsCsv: String,
    val isFromUpload: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val curriculumName: String = "",
    val curriculumVersion: String = "",
    val officialSourceUrl: String = "",
    val sourcePublicationDate: String = "",
    val applicableExamYear: String = "",
    val verificationDate: String = ""
)

@Entity(
    tableName = "quizzes",
    indices = [
        Index(value = ["researchSessionId"]),
        Index(value = ["createdAt"])
    ]
)
data class QuizEntity(
    @PrimaryKey val quizId: String,
    val studentId: String,
    val researchSessionId: String,
    val classLevel: Int,
    val board: String,
    val academicSession: String,
    val subjectId: String,
    val subjectName: String,
    val chapterId: String,
    val chapterName: String,
    val topicId: String,
    val topicName: String,
    val title: String,
    val difficulty: String,
    val quizMode: String,
    val practiceScope: String, // FROM_RESEARCH, TOPIC, CHAPTER, SUBJECT, WEAK_TOPIC, MOCK_TEST, ADAPTIVE
    val questionCount: Int,
    val timeLimitMinutes: Int,
    val completionStatus: String, // NOT_STARTED, IN_PROGRESS, COMPLETED
    val attemptCount: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val curriculumVersion: String = ""
)

@Entity(
    tableName = "mcq_questions",
    indices = [Index(value = ["quizId"])]
)
data class McqQuestionEntity(
    @PrimaryKey val questionId: String,
    val quizId: String,
    val researchSessionId: String,
    val orderIndex: Int,
    val subjectName: String,
    val chapterName: String,
    val topicName: String,
    val questionType: String,
    val statement: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctOptionIndex: Int,
    val explanation: String,
    val difficulty: String,
    val cognitiveSkill: String, // Remembering, Understanding, Applying, Analyzing
    val sourceClassification: String, // Official-source-based, Textbook-adapted, AI syllabus-aligned, Exam-pattern-inspired
    val sourceReference: String,
    val conceptTag: String
)

@Entity(
    tableName = "quiz_attempts",
    indices = [
        Index(value = ["quizId"]),
        Index(value = ["status"]),
        Index(value = ["submittedAt"])
    ]
)
data class QuizAttemptEntity(
    @PrimaryKey val attemptId: String,
    val quizId: String,
    val studentId: String,
    val researchSessionId: String,
    val subjectId: String,
    val subjectName: String,
    val chapterId: String,
    val chapterName: String,
    val topicId: String,
    val topicName: String,
    val quizMode: String,
    val difficulty: String,
    val status: String, // IN_PROGRESS, COMPLETED
    val currentQuestionIndex: Int,
    val totalQuestions: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val skippedCount: Int,
    val accuracyPercent: Double,
    val durationSeconds: Long,
    val remainingSeconds: Long,
    val hasRecordedTiming: Boolean,
    val startedAt: Long,
    val submittedAt: Long?,
    val aiFeedbackJson: String?,
    val aiFeedbackStatus: String, // NONE, LOADING, SUCCESS, ERROR
    val aiFeedbackError: String?,
    val classLevel: Int = 9,
    val academicSession: String = "2026-2027",
    val curriculumVersion: String = ""
)

@Entity(
    tableName = "question_responses",
    indices = [
        Index(value = ["attemptId"]),
        Index(value = ["questionId"])
    ]
)
data class QuestionResponseEntity(
    @PrimaryKey val responseId: String,
    val attemptId: String,
    val questionId: String,
    val selectedOptionIndex: Int?, // null = unanswered/skipped
    val isMarkedForReview: Boolean,
    val timeSpentSeconds: Long,
    val isCorrectSnapshot: Boolean?
)
