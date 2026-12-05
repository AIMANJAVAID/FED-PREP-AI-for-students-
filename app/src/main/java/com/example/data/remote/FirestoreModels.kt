package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.local.McqQuestionEntity
import com.example.data.local.QuestionResponseEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.QuizEntity
import com.example.data.local.ResearchSessionEntity
import com.example.data.local.StudentProfileEntity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    val userId: String = "",
    val studentId: String = "",
    val name: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val classLevel: Int = 9,
    val educationLevel: String = "",
    val stream: String = "",
    val board: String = "FBISE",
    val academicSession: String = "2026-2027",
    val curriculumTrack: String = "REGULAR_NEW_SCHEME",
    val selectedSubjectIds: List<String> = emptyList(),
    val preferredLanguage: String = "English",
    val onboardingCompleted: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toRoomEntity(uid: String): StudentProfileEntity {
        val now = System.currentTimeMillis()
        return StudentProfileEntity(
            studentId = studentId.ifBlank { "stu_${uid.take(8)}" },
            name = name,
            classLevel = classLevel.coerceIn(9, 12),
            educationLevel = educationLevel,
            stream = stream,
            board = board.ifBlank { "FBISE" },
            academicSession = academicSession.ifBlank { "2026-2027" },
            preferredLanguage = preferredLanguage.ifBlank { "English" },
            createdAt = createdAt?.toDate()?.time ?: now,
            updatedAt = updatedAt?.toDate()?.time ?: now,
            firebaseUid = uid,
            email = email,
            photoUrl = photoUrl,
            curriculumTrack = curriculumTrack.ifBlank { "REGULAR_NEW_SCHEME" },
            selectedSubjectIdsCsv = selectedSubjectIds.joinToString(","),
            onboardingCompleted = onboardingCompleted
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreResearchSession(
    val userId: String = "",
    val researchSessionId: String = "",
    val studentId: String = "",
    val classLevel: Int = 9,
    val board: String = "FBISE",
    val academicSession: String = "2026-2027",
    val curriculumName: String = "",
    val curriculumVersion: String = "",
    val officialSourceUrl: String = "",
    val sourcePublicationDate: String = "",
    val applicableExamYear: String = "",
    val verificationDate: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val chapterId: String = "",
    val chapterName: String = "",
    val topicId: String = "",
    val topicName: String = "",
    val topicOverview: String = "",
    val importantDefinitionsJson: String = "[]",
    val keyConceptsJson: String = "[]",
    val importantPointsJson: String = "[]",
    val formulasAndEquationsJson: String = "[]",
    val diagramsAndVisualsJson: String = "[]",
    val processesAndMechanismsJson: String = "[]",
    val differencesAndComparisonsJson: String = "[]",
    val importantFactsJson: String = "[]",
    val commonMisconceptionsJson: String = "[]",
    val examRelevantPointsJson: String = "[]",
    val learningOutcomesJson: String = "[]",
    val sourceReferencesJson: String = "[]",
    val searchQueriesJson: String = "[]",
    val searchEntryPointHtml: String = "",
    val verificationStatus: String = "VERIFIED",
    val verificationSummary: String = "",
    val bookmarkedSectionsCsv: String = "",
    val fromUpload: Boolean = false,
    val clientCreatedAt: Long = 0L,
    val clientUpdatedAt: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toRoomEntity(): ResearchSessionEntity = ResearchSessionEntity(
        researchSessionId = researchSessionId,
        studentId = studentId,
        classLevel = classLevel,
        board = board,
        academicSession = academicSession,
        subjectId = subjectId,
        subjectName = subjectName,
        chapterId = chapterId,
        chapterName = chapterName,
        topicId = topicId,
        topicName = topicName,
        topicOverview = topicOverview,
        importantDefinitionsJson = importantDefinitionsJson,
        keyConceptsJson = keyConceptsJson,
        importantPointsJson = importantPointsJson,
        formulasAndEquationsJson = formulasAndEquationsJson,
        diagramsAndVisualsJson = diagramsAndVisualsJson,
        processesAndMechanismsJson = processesAndMechanismsJson,
        differencesAndComparisonsJson = differencesAndComparisonsJson,
        importantFactsJson = importantFactsJson,
        commonMisconceptionsJson = commonMisconceptionsJson,
        examRelevantPointsJson = examRelevantPointsJson,
        learningOutcomesJson = learningOutcomesJson,
        sourceReferencesJson = sourceReferencesJson,
        searchQueriesJson = searchQueriesJson,
        searchEntryPointHtml = searchEntryPointHtml,
        verificationStatus = verificationStatus,
        verificationSummary = verificationSummary,
        bookmarkedSectionsCsv = bookmarkedSectionsCsv,
        isFromUpload = fromUpload,
        createdAt = clientCreatedAt.takeIf { it > 0 } ?: (createdAt?.toDate()?.time ?: System.currentTimeMillis()),
        updatedAt = clientUpdatedAt.takeIf { it > 0 } ?: (updatedAt?.toDate()?.time ?: System.currentTimeMillis()),
        curriculumName = curriculumName,
        curriculumVersion = curriculumVersion,
        officialSourceUrl = officialSourceUrl,
        sourcePublicationDate = sourcePublicationDate,
        applicableExamYear = applicableExamYear,
        verificationDate = verificationDate
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreQuiz(
    val userId: String = "",
    val quizId: String = "",
    val studentId: String = "",
    val researchSessionId: String = "",
    val classLevel: Int = 9,
    val board: String = "FBISE",
    val academicSession: String = "2026-2027",
    val curriculumVersion: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val chapterId: String = "",
    val chapterName: String = "",
    val topicId: String = "",
    val topicName: String = "",
    val title: String = "",
    val difficulty: String = "Medium",
    val quizMode: String = "Practice Mode",
    val practiceScope: String = "TOPIC",
    val questionCount: Int = 10,
    val timeLimitMinutes: Int = 0,
    val completionStatus: String = "NOT_STARTED",
    val attemptCount: Int = 0,
    val clientCreatedAt: Long = 0L,
    val clientUpdatedAt: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toRoomEntity(): QuizEntity = QuizEntity(
        quizId = quizId,
        studentId = studentId,
        researchSessionId = researchSessionId,
        classLevel = classLevel,
        board = board,
        academicSession = academicSession,
        subjectId = subjectId,
        subjectName = subjectName,
        chapterId = chapterId,
        chapterName = chapterName,
        topicId = topicId,
        topicName = topicName,
        title = title,
        difficulty = difficulty,
        quizMode = quizMode,
        practiceScope = practiceScope,
        questionCount = questionCount,
        timeLimitMinutes = timeLimitMinutes,
        completionStatus = completionStatus,
        attemptCount = attemptCount,
        createdAt = clientCreatedAt.takeIf { it > 0 } ?: (createdAt?.toDate()?.time ?: System.currentTimeMillis()),
        updatedAt = clientUpdatedAt.takeIf { it > 0 } ?: (updatedAt?.toDate()?.time ?: System.currentTimeMillis()),
        curriculumVersion = curriculumVersion
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreMcqQuestion(
    val userId: String = "",
    val questionId: String = "",
    val quizId: String = "",
    val researchSessionId: String = "",
    val orderIndex: Int = 0,
    val subjectName: String = "",
    val chapterName: String = "",
    val topicName: String = "",
    val questionType: String = "",
    val statement: String = "",
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correctOptionIndex: Int = 0,
    val explanation: String = "",
    val difficulty: String = "",
    val cognitiveSkill: String = "",
    val sourceClassification: String = "",
    val sourceReference: String = "",
    val conceptTag: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toRoomEntity(): McqQuestionEntity = McqQuestionEntity(
        questionId = questionId,
        quizId = quizId,
        researchSessionId = researchSessionId,
        orderIndex = orderIndex,
        subjectName = subjectName,
        chapterName = chapterName,
        topicName = topicName,
        questionType = questionType,
        statement = statement,
        optionA = optionA,
        optionB = optionB,
        optionC = optionC,
        optionD = optionD,
        correctOptionIndex = correctOptionIndex,
        explanation = explanation,
        difficulty = difficulty,
        cognitiveSkill = cognitiveSkill,
        sourceClassification = sourceClassification,
        sourceReference = sourceReference,
        conceptTag = conceptTag
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreQuizAttempt(
    val userId: String = "",
    val attemptId: String = "",
    val quizId: String = "",
    val studentId: String = "",
    val researchSessionId: String = "",
    val classLevel: Int = 9,
    val academicSession: String = "2026-2027",
    val curriculumVersion: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val chapterId: String = "",
    val chapterName: String = "",
    val topicId: String = "",
    val topicName: String = "",
    val quizMode: String = "",
    val difficulty: String = "",
    val status: String = "IN_PROGRESS",
    val currentQuestionIndex: Int = 0,
    val totalQuestions: Int = 0,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    val skippedCount: Int = 0,
    val accuracyPercent: Double = 0.0,
    val durationSeconds: Long = 0L,
    val remainingSeconds: Long = 0L,
    val hasRecordedTiming: Boolean = false,
    val startedAtMillis: Long = 0L,
    val submittedAtMillis: Long? = null,
    val aiFeedbackJson: String? = null,
    val aiFeedbackStatus: String = "NONE",
    val aiFeedbackError: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toRoomEntity(): QuizAttemptEntity = QuizAttemptEntity(
        attemptId = attemptId,
        quizId = quizId,
        studentId = studentId,
        researchSessionId = researchSessionId,
        subjectId = subjectId,
        subjectName = subjectName,
        chapterId = chapterId,
        chapterName = chapterName,
        topicId = topicId,
        topicName = topicName,
        quizMode = quizMode,
        difficulty = difficulty,
        status = status,
        currentQuestionIndex = currentQuestionIndex,
        totalQuestions = totalQuestions,
        correctCount = correctCount,
        incorrectCount = incorrectCount,
        skippedCount = skippedCount,
        accuracyPercent = accuracyPercent,
        durationSeconds = durationSeconds,
        remainingSeconds = remainingSeconds,
        hasRecordedTiming = hasRecordedTiming,
        startedAt = startedAtMillis,
        submittedAt = submittedAtMillis,
        aiFeedbackJson = aiFeedbackJson,
        aiFeedbackStatus = aiFeedbackStatus,
        aiFeedbackError = aiFeedbackError,
        classLevel = classLevel,
        academicSession = academicSession,
        curriculumVersion = curriculumVersion
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreQuestionResponse(
    val userId: String = "",
    val responseId: String = "",
    val attemptId: String = "",
    val questionId: String = "",
    val selectedOptionIndex: Int? = null,
    val markedForReview: Boolean = false,
    val timeSpentSeconds: Long = 0L,
    val correctSnapshot: Boolean? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toRoomEntity(): QuestionResponseEntity = QuestionResponseEntity(
        responseId = responseId,
        attemptId = attemptId,
        questionId = questionId,
        selectedOptionIndex = selectedOptionIndex,
        isMarkedForReview = markedForReview,
        timeSpentSeconds = timeSpentSeconds,
        isCorrectSnapshot = correctSnapshot
    )
}

fun StudentProfileEntity.toFirestoreMap(uid: String, includeCreatedAt: Boolean): Map<String, Any?> {
    val subjectIds = selectedSubjectIdsCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val base = mutableMapOf<String, Any?>(
        "userId" to uid,
        "studentId" to studentId,
        "name" to name,
        "email" to email.take(254),
        "photoUrl" to photoUrl.take(1000),
        "classLevel" to classLevel,
        "educationLevel" to educationLevel,
        "stream" to stream,
        "board" to board,
        "academicSession" to academicSession,
        "curriculumTrack" to curriculumTrack.ifBlank { "REGULAR_NEW_SCHEME" },
        "selectedSubjectIds" to subjectIds,
        "preferredLanguage" to preferredLanguage,
        "onboardingCompleted" to onboardingCompleted,
        "updatedAt" to FieldValue.serverTimestamp()
    )
    if (includeCreatedAt) {
        base["createdAt"] = FieldValue.serverTimestamp()
    }
    return base
}

fun ResearchSessionEntity.toFirestoreMap(uid: String, includeCreatedAt: Boolean): Map<String, Any?> {
    val base = mutableMapOf<String, Any?>(
        "userId" to uid,
        "researchSessionId" to researchSessionId,
        "studentId" to studentId,
        "classLevel" to classLevel,
        "board" to board,
        "academicSession" to academicSession,
        "curriculumName" to curriculumName.ifBlank { "FBISE Curriculum ($academicSession)" },
        "curriculumVersion" to curriculumVersion.ifBlank { "FBISE $academicSession" },
        "officialSourceUrl" to officialSourceUrl,
        "sourcePublicationDate" to sourcePublicationDate,
        "applicableExamYear" to applicableExamYear,
        "verificationDate" to verificationDate,
        "subjectId" to subjectId,
        "subjectName" to subjectName,
        "chapterId" to chapterId,
        "chapterName" to chapterName,
        "topicId" to topicId,
        "topicName" to topicName,
        "topicOverview" to topicOverview.take(11500),
        "importantDefinitionsJson" to importantDefinitionsJson.take(34000),
        "keyConceptsJson" to keyConceptsJson.take(34000),
        "importantPointsJson" to importantPointsJson.take(24000),
        "formulasAndEquationsJson" to formulasAndEquationsJson.take(24000),
        "diagramsAndVisualsJson" to diagramsAndVisualsJson.take(24000),
        "processesAndMechanismsJson" to processesAndMechanismsJson.take(24000),
        "differencesAndComparisonsJson" to differencesAndComparisonsJson.take(24000),
        "importantFactsJson" to importantFactsJson.take(24000),
        "commonMisconceptionsJson" to commonMisconceptionsJson.take(24000),
        "examRelevantPointsJson" to examRelevantPointsJson.take(24000),
        "learningOutcomesJson" to learningOutcomesJson.take(24000),
        "sourceReferencesJson" to sourceReferencesJson.take(24000),
        "searchQueriesJson" to searchQueriesJson.take(9500),
        "searchEntryPointHtml" to searchEntryPointHtml.take(34000),
        "verificationStatus" to verificationStatus,
        "verificationSummary" to verificationSummary.take(1950),
        "bookmarkedSectionsCsv" to bookmarkedSectionsCsv.take(490),
        "fromUpload" to isFromUpload,
        "clientCreatedAt" to createdAt,
        "clientUpdatedAt" to updatedAt,
        "updatedAt" to FieldValue.serverTimestamp()
    )
    if (includeCreatedAt) {
        base["createdAt"] = FieldValue.serverTimestamp()
    }
    return base
}

fun QuizEntity.toFirestoreCreateMap(uid: String): Map<String, Any?> = mapOf(
    "userId" to uid,
    "quizId" to quizId,
    "studentId" to studentId,
    "researchSessionId" to researchSessionId,
    "classLevel" to classLevel,
    "board" to board,
    "academicSession" to academicSession,
    "curriculumVersion" to curriculumVersion,
    "subjectId" to subjectId,
    "subjectName" to subjectName,
    "chapterId" to chapterId,
    "chapterName" to chapterName,
    "topicId" to topicId,
    "topicName" to topicName,
    "title" to title.take(275),
    "difficulty" to difficulty,
    "quizMode" to quizMode,
    "practiceScope" to practiceScope,
    "questionCount" to questionCount,
    "timeLimitMinutes" to timeLimitMinutes,
    "completionStatus" to completionStatus,
    "attemptCount" to attemptCount,
    "clientCreatedAt" to createdAt,
    "clientUpdatedAt" to updatedAt,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
)

fun McqQuestionEntity.toFirestoreMap(uid: String): Map<String, Any?> = mapOf(
    "userId" to uid,
    "questionId" to questionId,
    "quizId" to quizId,
    "researchSessionId" to researchSessionId,
    "orderIndex" to orderIndex,
    "subjectName" to subjectName,
    "chapterName" to chapterName,
    "topicName" to topicName,
    "questionType" to questionType,
    "statement" to statement.take(3950),
    "optionA" to optionA.take(980),
    "optionB" to optionB.take(980),
    "optionC" to optionC.take(980),
    "optionD" to optionD.take(980),
    "correctOptionIndex" to correctOptionIndex.coerceIn(0, 3),
    "explanation" to explanation.take(3950),
    "difficulty" to difficulty,
    "cognitiveSkill" to cognitiveSkill,
    "sourceClassification" to sourceClassification,
    "sourceReference" to sourceReference.take(490),
    "conceptTag" to conceptTag.take(150),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
)

fun QuizAttemptEntity.toFirestoreMap(uid: String, includeCreatedAt: Boolean): Map<String, Any?> {
    val base = mutableMapOf<String, Any?>(
        "userId" to uid,
        "attemptId" to attemptId,
        "quizId" to quizId,
        "studentId" to studentId,
        "researchSessionId" to researchSessionId,
        "classLevel" to classLevel,
        "academicSession" to academicSession,
        "curriculumVersion" to curriculumVersion,
        "subjectId" to subjectId,
        "subjectName" to subjectName,
        "chapterId" to chapterId,
        "chapterName" to chapterName,
        "topicId" to topicId,
        "topicName" to topicName,
        "quizMode" to quizMode,
        "difficulty" to difficulty,
        "status" to status,
        "currentQuestionIndex" to currentQuestionIndex,
        "totalQuestions" to totalQuestions,
        "correctCount" to correctCount,
        "incorrectCount" to incorrectCount,
        "skippedCount" to skippedCount,
        "accuracyPercent" to accuracyPercent.coerceIn(0.0, 100.0),
        "durationSeconds" to durationSeconds.coerceAtLeast(0L),
        "remainingSeconds" to remainingSeconds.coerceAtLeast(0L),
        "hasRecordedTiming" to hasRecordedTiming,
        "startedAtMillis" to startedAt,
        "submittedAtMillis" to submittedAt,
        "aiFeedbackJson" to aiFeedbackJson?.take(34000),
        "aiFeedbackStatus" to aiFeedbackStatus,
        "aiFeedbackError" to aiFeedbackError?.take(1950),
        "updatedAt" to FieldValue.serverTimestamp()
    )
    if (includeCreatedAt) {
        base["createdAt"] = FieldValue.serverTimestamp()
    }
    return base
}

fun QuestionResponseEntity.toFirestoreMap(uid: String, includeCreatedAt: Boolean): Map<String, Any?> {
    val base = mutableMapOf<String, Any?>(
        "userId" to uid,
        "responseId" to responseId,
        "attemptId" to attemptId,
        "questionId" to questionId,
        "selectedOptionIndex" to selectedOptionIndex,
        "markedForReview" to isMarkedForReview,
        "timeSpentSeconds" to timeSpentSeconds.coerceAtLeast(0L),
        "correctSnapshot" to isCorrectSnapshot,
        "updatedAt" to FieldValue.serverTimestamp()
    )
    if (includeCreatedAt) {
        base["createdAt"] = FieldValue.serverTimestamp()
    }
    return base
}
