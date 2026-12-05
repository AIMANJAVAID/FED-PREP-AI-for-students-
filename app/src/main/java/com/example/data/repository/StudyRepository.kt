package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.room.withTransaction
import com.example.data.ai.AiPersonalizedFeedback
import com.example.data.ai.GeminiStudyService
import com.example.data.ai.StructuredResearchPayload
import com.example.data.curriculum.AcademicStream
import com.example.data.curriculum.FbiseCurriculum
import com.example.data.local.AcademicPreferencesStore
import com.example.data.local.ActiveAcademicContext
import com.example.data.local.AppDatabase
import com.example.data.local.McqQuestionEntity
import com.example.data.local.QuestionResponseEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.QuizEntity
import com.example.data.local.ResearchSessionEntity
import com.example.data.local.StudentProfileEntity
import com.example.data.remote.FirestoreSyncRepository
import com.example.domain.CurriculumResolver
import com.example.domain.CurriculumTrack
import com.example.domain.PerformanceAnalyticsEngine
import com.example.domain.PerformanceAnalyticsReport
import com.example.domain.QuizScoringEngine
import com.example.ui.theme.ThemePreference
import com.google.firebase.auth.FirebaseAuth
import com.squareup.moshi.Types
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "StudyRepository"

data class ProfileSaveOutcome(
    val profile: StudentProfileEntity,
    val syncedToCloud: Boolean,
    val syncWarning: String? = null
)

class StudyRepository(
    private val db: AppDatabase,
    private val prefs: AcademicPreferencesStore,
    val aiService: GeminiStudyService,
    private val syncRepository: FirestoreSyncRepository? = null,
    private val auth: FirebaseAuth? = null,
    private val credentialManager: CredentialManager? = null
) {
    private val profileDao = db.studentProfileDao()
    private val researchDao = db.researchSessionDao()
    private val quizDao = db.quizDao()
    private val attemptDao = db.quizAttemptDao()

    private val stringListType = Types.newParameterizedType(List::class.java, String::class.java)
    private val stringListAdapter = aiService.moshi.adapter<List<String>>(stringListType)

    val studentProfile: Flow<StudentProfileEntity?> = profileDao.observeProfile()
    val themePreference: Flow<ThemePreference> = prefs.themePreference
    val activeContext: Flow<ActiveAcademicContext> = prefs.activeContext
    val onboardingCompleted: Flow<Boolean> = prefs.onboardingCompleted
    val allResearchSessions: Flow<List<ResearchSessionEntity>> = researchDao.observeAllSessions()
    val allQuizzes: Flow<List<QuizEntity>> = quizDao.observeAllQuizzes()
    val latestInProgressAttempt: Flow<QuizAttemptEntity?> = attemptDao.observeLatestInProgress()
    val completedAttempts: Flow<List<QuizAttemptEntity>> = attemptDao.observeCompletedAttempts()

    val analyticsReport: Flow<PerformanceAnalyticsReport> = combine(
        attemptDao.observeCompletedAttempts(),
        attemptDao.observeAllCompletedResponses(),
        attemptDao.observeAllAttemptedQuestions()
    ) { attempts, responses, questions ->
        PerformanceAnalyticsEngine.buildReport(attempts, responses, questions)
    }

    private fun currentUid(): String = auth?.currentUser?.uid.orEmpty()

    suspend fun setThemePreference(theme: ThemePreference) = prefs.setThemePreference(theme)

    suspend fun saveStudentProfile(
        name: String,
        classLevel: Int,
        stream: AcademicStream,
        academicSession: String,
        preferredLanguage: String,
        board: String = FbiseCurriculum.BOARD_ID,
        curriculumTrack: CurriculumTrack = CurriculumTrack.REGULAR_NEW_SCHEME,
        selectedSubjectIds: List<String> = emptyList()
    ): ProfileSaveOutcome {
        val trimmedName = name.trim()
        require(trimmedName.length >= 2) { "Student name must be at least 2 characters." }
        require(classLevel in 9..12) { "Please select a valid class (9–12)." }
        require(academicSession.isNotBlank()) { "Academic session is required." }
        require(board == FbiseCurriculum.BOARD_ID) { "Only FBISE board is supported." }

        val validSubjects = FbiseCurriculum.subjectsFor(classLevel, stream)
        val validIds = validSubjects.map { it.id }.toSet()
        val cleanedSubjects = selectedSubjectIds.filter { it in validIds }
            .ifEmpty { validSubjects.map { it.id } }

        val firebaseUser = auth?.currentUser
        val uid = firebaseUser?.uid.orEmpty()
        var existing = profileDao.getProfileOnce()
        if (existing != null && existing.firebaseUid.isNotBlank() && uid.isNotBlank() && existing.firebaseUid != uid) {
            clearLocalTables()
            existing = null
        }

        val now = System.currentTimeMillis()
        val email = firebaseUser?.email?.trim().orEmpty().ifBlank { existing?.email.orEmpty() }
        val photoUrl = firebaseUser?.photoUrl?.toString()?.trim().orEmpty().ifBlank { existing?.photoUrl.orEmpty() }
        val profile = StudentProfileEntity(
            studentId = existing?.studentId ?: "stu_${UUID.randomUUID().toString().take(8)}",
            name = trimmedName,
            classLevel = classLevel,
            educationLevel = FbiseCurriculum.levelForClass(classLevel).label,
            stream = stream.name,
            board = board,
            academicSession = academicSession.trim(),
            preferredLanguage = preferredLanguage.ifBlank { FbiseCurriculum.supportedLanguages.first() },
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            firebaseUid = uid.ifBlank { existing?.firebaseUid.orEmpty() },
            email = email,
            photoUrl = photoUrl,
            curriculumTrack = curriculumTrack.name,
            selectedSubjectIdsCsv = cleanedSubjects.joinToString(","),
            onboardingCompleted = true
        )

        profileDao.upsertProfile(profile)
        prefs.setOnboardingStatus(uid, completed = true)

        val firstSubject = validSubjects.firstOrNull { it.id in cleanedSubjects } ?: validSubjects.firstOrNull()
        val firstChapter = firstSubject?.chapters?.firstOrNull()
        val firstTopic = firstChapter?.topics?.firstOrNull()
        if (firstSubject != null && firstChapter != null && firstTopic != null) {
            prefs.setActiveAcademicContext(
                subjectId = firstSubject.id,
                chapterId = firstChapter.id,
                topicId = firstTopic.id,
                topicName = firstTopic.title
            )
        }

        var synced = false
        var syncWarning: String? = null
        if (uid.isNotBlank() && syncRepository != null) {
            val res = syncRepository.syncProfile(uid, profile)
            if (res.isSuccess) {
                synced = true
            } else {
                syncWarning = res.exceptionOrNull()?.localizedMessage
                    ?: "Saved locally; cloud sync will retry when online."
                Log.w(TAG, "Profile cloud sync warning: $syncWarning")
            }
        }

        val verified = profileDao.getProfileOnce()
            ?: throw IllegalStateException("Profile could not be verified after saving.")
        return ProfileSaveOutcome(
            profile = verified,
            syncedToCloud = synced,
            syncWarning = syncWarning
        )
    }

    suspend fun restoreFromCloudAfterLogin(uid: String): Result<Boolean> {
        if (uid.isBlank()) return Result.success(false)
        val existingLocal = profileDao.getProfileOnce()
        if (existingLocal != null && existingLocal.firebaseUid.isNotBlank() && existingLocal.firebaseUid != uid) {
            clearLocalTables()
        }

        val sync = syncRepository ?: return Result.success(existingLocal != null)
        val bundleResult = sync.fetchAllUserData(uid)
        val bundle = bundleResult.getOrElse { err ->
            Log.w(TAG, "Cloud recovery fetch failed: ${err.localizedMessage}")
            return Result.failure(err)
        }

        if (bundle.profile != null) {
            val firebaseUser = auth?.currentUser
            val authEmail = firebaseUser?.email?.trim().orEmpty()
            val authPhoto = firebaseUser?.photoUrl?.toString()?.trim().orEmpty()
            val mergedProfile = bundle.profile.copy(
                email = authEmail.ifBlank { bundle.profile.email },
                photoUrl = authPhoto.ifBlank { bundle.profile.photoUrl }
            )

            db.withTransaction {
                profileDao.upsertProfile(mergedProfile)
                if (bundle.researchSessions.isNotEmpty()) {
                    researchDao.upsertSessions(bundle.researchSessions)
                }
                if (bundle.quizzes.isNotEmpty()) {
                    quizDao.insertQuizzes(bundle.quizzes)
                }
                if (bundle.questions.isNotEmpty()) {
                    quizDao.insertQuestions(bundle.questions)
                }
                if (bundle.attempts.isNotEmpty()) {
                    attemptDao.upsertAttempts(bundle.attempts)
                }
                if (bundle.responses.isNotEmpty()) {
                    attemptDao.upsertResponses(bundle.responses)
                }
            }
            prefs.setOnboardingStatus(uid, mergedProfile.onboardingCompleted)

            if (mergedProfile.email != bundle.profile.email || mergedProfile.photoUrl != bundle.profile.photoUrl) {
                sync.syncProfile(uid, mergedProfile)
                    .onFailure { Log.w(TAG, "Profile identity refresh sync failed: ${it.localizedMessage}") }
            }

            val stream = runCatching { AcademicStream.valueOf(mergedProfile.stream) }
                .getOrDefault(FbiseCurriculum.streamsForClass(mergedProfile.classLevel).first())
            val firstSubj = FbiseCurriculum.subjectsFor(mergedProfile.classLevel, stream).firstOrNull()
            val firstCh = firstSubj?.chapters?.firstOrNull()
            val firstTop = firstCh?.topics?.firstOrNull()
            if (firstSubj != null && firstCh != null && firstTop != null) {
                prefs.setActiveAcademicContext(
                    subjectId = firstSubj.id,
                    chapterId = firstCh.id,
                    topicId = firstTop.id,
                    topicName = firstTop.title
                )
            }
            return Result.success(true)
        }

        // Backfill legacy pre-auth local profile to Firestore if present
        val localAfterCheck = profileDao.getProfileOnce()
        if (localAfterCheck != null && localAfterCheck.firebaseUid.isBlank()) {
            val firebaseUser = auth?.currentUser
            val migrated = localAfterCheck.copy(
                firebaseUid = uid,
                email = firebaseUser?.email?.trim().orEmpty().ifBlank { localAfterCheck.email },
                photoUrl = firebaseUser?.photoUrl?.toString()?.trim().orEmpty().ifBlank { localAfterCheck.photoUrl },
                onboardingCompleted = true
            )
            profileDao.upsertProfile(migrated)
            prefs.setOnboardingStatus(uid, true)
            sync.syncProfile(uid, migrated)
            return Result.success(true)
        }

        return Result.success(false)
    }

    suspend fun signOutCleanup() {
        withContext(NonCancellable) {
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear Credential Manager state: ${e.message}")
            }
            clearLocalTables()
            prefs.clearSessionStateOnSignOut()
            auth?.signOut()
        }
    }

    private suspend fun clearLocalTables() {
        db.withTransaction {
            attemptDao.clearAllResponses()
            attemptDao.clearAllAttempts()
            quizDao.clearAllQuestions()
            quizDao.clearAllQuizzes()
            researchDao.clearAll()
            profileDao.clearAll()
        }
    }

    suspend fun getStudentProfileOnce(): StudentProfileEntity? = profileDao.getProfileOnce()

    suspend fun updateActiveContext(
        subjectId: String,
        chapterId: String,
        topicId: String,
        topicName: String
    ) {
        prefs.setActiveAcademicContext(subjectId, chapterId, topicId, topicName)
    }

    suspend fun findExistingResearch(
        classLevel: Int,
        subjectId: String,
        chapterId: String,
        topicName: String
    ): ResearchSessionEntity? {
        return researchDao.findExistingForTopic(classLevel, subjectId, chapterId, topicName)
    }

    fun observeResearchSession(sessionId: String): Flow<ResearchSessionEntity?> =
        researchDao.observeById(sessionId)

    suspend fun getResearchSession(sessionId: String): ResearchSessionEntity? =
        researchDao.getById(sessionId)

    suspend fun performWebResearchAndSave(
        subjectId: String,
        subjectName: String,
        chapterId: String,
        chapterName: String,
        topicId: String,
        topicName: String,
        forceRefresh: Boolean = false
    ): ResearchSessionEntity {
        val profile = profileDao.getProfileOnce()
            ?: throw IllegalStateException("Please complete your student profile first.")

        val stream = runCatching { AcademicStream.valueOf(profile.stream) }
            .getOrDefault(FbiseCurriculum.streamsForClass(profile.classLevel).first())
        val track = CurriculumResolver.parseTrack(profile.curriculumTrack)
        val applicability = CurriculumResolver.resolve(
            academicSession = profile.academicSession,
            classLevel = profile.classLevel,
            stream = stream,
            subjectId = subjectId,
            subjectName = subjectName,
            curriculumTrack = track
        )

        if (!forceRefresh) {
            val existing = researchDao.findExistingForTopic(
                classLevel = profile.classLevel,
                subjectId = subjectId,
                chapterId = chapterId,
                topicName = topicName
            )
            if (existing != null &&
                CurriculumResolver.isCachedResearchApplicable(
                    cachedSession = existing.academicSession,
                    cachedCurriculumVersion = existing.curriculumVersion,
                    cachedStatus = existing.verificationStatus,
                    requestedApplicability = applicability
                )
            ) {
                return existing
            }
        }

        val result = aiService.researchTopicWithGrounding(
            applicability = applicability,
            chapterName = chapterName,
            topicName = topicName,
            preferredLanguage = profile.preferredLanguage
        )

        val now = System.currentTimeMillis()
        val existingForTopic = researchDao.findExistingForTopic(
            profile.classLevel, subjectId, chapterId, topicName
        )
        val sessionId = if (
            existingForTopic != null &&
            existingForTopic.academicSession == profile.academicSession &&
            existingForTopic.curriculumVersion == applicability.curriculumVersion
        ) {
            existingForTopic.researchSessionId
        } else {
            "res_${UUID.randomUUID().toString().take(10)}"
        }

        val entity = mapPayloadToEntity(
            sessionId = sessionId,
            profile = profile,
            subjectId = subjectId,
            subjectName = subjectName,
            chapterId = chapterId,
            chapterName = chapterName,
            topicId = topicId,
            topicName = topicName,
            payload = result.payload,
            searchQueries = result.searchQueries,
            searchEntryPointHtml = result.searchEntryPointHtml,
            isFromUpload = false,
            now = now
        )
        researchDao.upsertSession(entity)
        prefs.setActiveAcademicContext(subjectId, chapterId, topicId, topicName)
        syncResearchBestEffort(entity)
        return entity
    }

    suspend fun performUploadResearchAndSave(
        subjectId: String,
        subjectName: String,
        chapterId: String,
        chapterName: String,
        topicId: String,
        topicName: String,
        images: List<Bitmap>,
        textExcerpt: String?
    ): ResearchSessionEntity {
        val profile = profileDao.getProfileOnce()
            ?: throw IllegalStateException("Please complete your student profile first.")

        val stream = runCatching { AcademicStream.valueOf(profile.stream) }
            .getOrDefault(FbiseCurriculum.streamsForClass(profile.classLevel).first())
        val track = CurriculumResolver.parseTrack(profile.curriculumTrack)
        val applicability = CurriculumResolver.resolve(
            academicSession = profile.academicSession,
            classLevel = profile.classLevel,
            stream = stream,
            subjectId = subjectId,
            subjectName = subjectName,
            curriculumTrack = track
        )

        val payload = aiService.researchFromUploadedMaterial(
            applicability = applicability,
            chapterName = chapterName,
            topicName = topicName,
            preferredLanguage = profile.preferredLanguage,
            attachedImages = images,
            attachedTextExcerpt = textExcerpt
        )

        val now = System.currentTimeMillis()
        val sessionId = "res_${UUID.randomUUID().toString().take(10)}"

        val entity = mapPayloadToEntity(
            sessionId = sessionId,
            profile = profile,
            subjectId = subjectId,
            subjectName = subjectName,
            chapterId = chapterId,
            chapterName = chapterName,
            topicId = topicId,
            topicName = topicName,
            payload = payload,
            searchQueries = emptyList(),
            searchEntryPointHtml = "",
            isFromUpload = true,
            now = now
        )
        researchDao.upsertSession(entity)
        prefs.setActiveAcademicContext(subjectId, chapterId, topicId, topicName)
        syncResearchBestEffort(entity)
        return entity
    }

    suspend fun toggleBookmark(sessionId: String, sectionKey: String) {
        val session = researchDao.getById(sessionId) ?: return
        val current = session.bookmarkedSectionsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        if (!current.add(sectionKey)) {
            current.remove(sectionKey)
        }
        val now = System.currentTimeMillis()
        val csv = current.joinToString(",")
        researchDao.updateBookmarks(sessionId, csv, now)
        syncResearchBestEffort(session.copy(bookmarkedSectionsCsv = csv, updatedAt = now))
    }

    suspend fun generateQuickQuizWithAutoResearch(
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
        onStepProgress: (String) -> Unit
    ): QuizAttemptEntity {
        val safeCount = questionCount.coerceIn(1, 50)
        onStepProgress("1/2 Verifying & researching FBISE 2026–2027 topic...")
        val research = performWebResearchAndSave(
            subjectId = subjectId,
            subjectName = subjectName,
            chapterId = chapterId,
            chapterName = chapterName,
            topicId = topicId,
            topicName = topicName,
            forceRefresh = false
        )
        onStepProgress("2/2 Generating $safeCount syllabus-aligned MCQs...")
        val quiz = generateQuizFromResearch(
            researchSessionId = research.researchSessionId,
            difficulty = difficulty,
            questionCount = safeCount,
            quizMode = quizMode,
            practiceScope = "TOPIC",
            timeLimitMinutes = timeLimitMinutes
        )
        return startOrResumeAttempt(quiz.quizId, forceNewRetake = false)
    }

    suspend fun generateQuizFromResearch(
        researchSessionId: String,
        difficulty: String,
        questionCount: Int,
        quizMode: String,
        practiceScope: String,
        timeLimitMinutes: Int,
        weakConcepts: List<String> = emptyList()
    ): QuizEntity {
        val safeCount = questionCount.coerceIn(1, 50)
        val profile = profileDao.getProfileOnce()
            ?: throw IllegalStateException("Please complete onboarding first.")
        val research = researchDao.getById(researchSessionId)
            ?: throw IllegalStateException("Research session not found.")

        if (research.verificationStatus !in listOf("VERIFIED", "PARTIAL")) {
            throw IllegalStateException("This research session failed syllabus validation and cannot be used to generate MCQs.")
        }

        val generatedItems = aiService.generateMcqsFromResearch(
            research = research,
            difficulty = difficulty,
            questionCount = safeCount,
            practiceScope = practiceScope,
            weakConcepts = weakConcepts
        )

        val now = System.currentTimeMillis()
        val quizId = "quiz_${UUID.randomUUID().toString().take(10)}"
        val questionEntities = generatedItems.mapIndexed { idx, item ->
            McqQuestionEntity(
                questionId = "q_${quizId}_${idx + 1}",
                quizId = quizId,
                researchSessionId = research.researchSessionId,
                orderIndex = idx,
                subjectName = research.subjectName,
                chapterName = research.chapterName,
                topicName = research.topicName,
                questionType = item.questionType,
                statement = item.statement,
                optionA = item.options.getOrElse(0) { "" },
                optionB = item.options.getOrElse(1) { "" },
                optionC = item.options.getOrElse(2) { "" },
                optionD = item.options.getOrElse(3) { "" },
                correctOptionIndex = item.correctOptionIndex,
                explanation = item.explanation,
                difficulty = item.difficulty,
                cognitiveSkill = item.cognitiveSkill,
                sourceClassification = item.sourceClassification,
                sourceReference = item.sourceReference,
                conceptTag = item.conceptTag
            )
        }

        val quiz = QuizEntity(
            quizId = quizId,
            studentId = profile.studentId,
            researchSessionId = research.researchSessionId,
            classLevel = research.classLevel,
            board = research.board,
            academicSession = research.academicSession,
            subjectId = research.subjectId,
            subjectName = research.subjectName,
            chapterId = research.chapterId,
            chapterName = research.chapterName,
            topicId = research.topicId,
            topicName = research.topicName,
            title = "${research.topicName} • $quizMode",
            difficulty = difficulty,
            quizMode = quizMode,
            practiceScope = practiceScope,
            questionCount = questionEntities.size,
            timeLimitMinutes = timeLimitMinutes,
            completionStatus = "NOT_STARTED",
            attemptCount = 0,
            createdAt = now,
            updatedAt = now,
            curriculumVersion = research.curriculumVersion
        )
        quizDao.saveQuizWithQuestions(quiz, questionEntities)

        val uid = currentUid()
        if (uid.isNotBlank() && syncRepository != null) {
            syncRepository.syncQuizWithQuestions(uid, quiz, questionEntities)
                .onFailure { Log.w(TAG, "Quiz cloud sync failed: ${it.localizedMessage}") }
        }
        return quiz
    }

    suspend fun startOrResumeAttempt(quizId: String, forceNewRetake: Boolean = false): QuizAttemptEntity {
        val quiz = quizDao.getQuizById(quizId)
            ?: throw IllegalStateException("Quiz not found.")
        val profile = profileDao.getProfileOnce()
            ?: throw IllegalStateException("Student profile missing.")

        if (!forceNewRetake) {
            val inProgress = attemptDao.getInProgressForQuiz(quizId)
            if (inProgress != null) return inProgress
        }

        val now = System.currentTimeMillis()
        val hasTiming = quiz.timeLimitMinutes > 0
        val totalSeconds = if (hasTiming) quiz.timeLimitMinutes * 60L else 0L
        val attempt = QuizAttemptEntity(
            attemptId = "att_${UUID.randomUUID().toString().take(10)}",
            quizId = quiz.quizId,
            studentId = profile.studentId,
            researchSessionId = quiz.researchSessionId,
            subjectId = quiz.subjectId,
            subjectName = quiz.subjectName,
            chapterId = quiz.chapterId,
            chapterName = quiz.chapterName,
            topicId = quiz.topicId,
            topicName = quiz.topicName,
            quizMode = quiz.quizMode,
            difficulty = quiz.difficulty,
            status = "IN_PROGRESS",
            currentQuestionIndex = 0,
            totalQuestions = quiz.questionCount,
            correctCount = 0,
            incorrectCount = 0,
            skippedCount = quiz.questionCount,
            accuracyPercent = 0.0,
            durationSeconds = 0L,
            remainingSeconds = totalSeconds,
            hasRecordedTiming = hasTiming,
            startedAt = now,
            submittedAt = null,
            aiFeedbackJson = null,
            aiFeedbackStatus = "NONE",
            aiFeedbackError = null,
            classLevel = quiz.classLevel,
            academicSession = quiz.academicSession,
            curriculumVersion = quiz.curriculumVersion
        )
        attemptDao.upsertAttempt(attempt)
        if (quiz.completionStatus == "NOT_STARTED") {
            quizDao.updateQuizProgress(quiz.quizId, "IN_PROGRESS", 0, now)
            quizDao.getQuizById(quiz.quizId)?.let { syncQuizProgressBestEffort(it) }
        }
        syncAttemptBestEffort(attempt)
        return attempt
    }

    suspend fun getQuiz(quizId: String): QuizEntity? = quizDao.getQuizById(quizId)
    suspend fun getQuestionsForQuiz(quizId: String): List<McqQuestionEntity> = quizDao.getQuestionsForQuiz(quizId)
    suspend fun getAttempt(attemptId: String): QuizAttemptEntity? = attemptDao.getAttemptById(attemptId)
    fun observeAttempt(attemptId: String): Flow<QuizAttemptEntity?> = attemptDao.observeAttemptById(attemptId)
    fun observeResponses(attemptId: String): Flow<List<QuestionResponseEntity>> = attemptDao.observeResponsesForAttempt(attemptId)
    suspend fun getResponses(attemptId: String): List<QuestionResponseEntity> = attemptDao.getResponsesForAttempt(attemptId)

    suspend fun saveAnswerSelection(
        attemptId: String,
        questionId: String,
        selectedOptionIndex: Int?,
        isMarkedForReview: Boolean,
        timeSpentDeltaSeconds: Long
    ) {
        val existing = attemptDao.getResponsesForAttempt(attemptId).find { it.questionId == questionId }
        val entity = QuestionResponseEntity(
            responseId = existing?.responseId ?: "${attemptId}_${questionId}",
            attemptId = attemptId,
            questionId = questionId,
            selectedOptionIndex = selectedOptionIndex,
            isMarkedForReview = isMarkedForReview,
            timeSpentSeconds = (existing?.timeSpentSeconds ?: 0L) + timeSpentDeltaSeconds.coerceAtLeast(0L),
            isCorrectSnapshot = null
        )
        attemptDao.upsertResponse(entity)
    }

    suspend fun updateAttemptProgress(
        attemptId: String,
        currentIndex: Int,
        remainingSeconds: Long,
        durationSeconds: Long
    ) {
        attemptDao.updateAttemptCursor(attemptId, currentIndex, remainingSeconds, durationSeconds)
    }

    suspend fun submitAttempt(
        attemptId: String,
        totalDurationSeconds: Long,
        remainingSeconds: Long
    ): QuizAttemptEntity {
        val attempt = attemptDao.getAttemptById(attemptId)
            ?: throw IllegalStateException("Attempt not found.")
        if (attempt.status == "COMPLETED") return attempt

        val questions = quizDao.getQuestionsForQuiz(attempt.quizId)
        val responses = attemptDao.getResponsesForAttempt(attemptId)
        val now = System.currentTimeMillis()

        val graded = QuizScoringEngine.gradeAttempt(
            attempt = attempt,
            questions = questions,
            responses = responses,
            submittedAtMillis = now,
            totalDurationSeconds = totalDurationSeconds,
            remainingSeconds = remainingSeconds
        )

        val completedToSave = graded.completedAttempt.copy(aiFeedbackStatus = "LOADING")
        attemptDao.upsertAttempt(completedToSave)
        attemptDao.upsertResponses(graded.gradedResponses)
        quizDao.updateQuizProgress(attempt.quizId, "COMPLETED", 1, now)

        val uid = currentUid()
        if (uid.isNotBlank() && syncRepository != null) {
            syncRepository.syncAttempt(uid, completedToSave)
                .onFailure { Log.w(TAG, "Attempt sync failed: ${it.localizedMessage}") }
            syncRepository.syncResponses(uid, attemptId, graded.gradedResponses)
                .onFailure { Log.w(TAG, "Responses sync failed: ${it.localizedMessage}") }
            quizDao.getQuizById(attempt.quizId)?.let { syncQuizProgressBestEffort(it) }
        }

        return graded.completedAttempt
    }

    suspend fun fetchAndSaveAiFeedback(attemptId: String) {
        val attempt = attemptDao.getAttemptById(attemptId) ?: return
        if (attempt.status != "COMPLETED") return
        val questions = quizDao.getQuestionsForQuiz(attempt.quizId)
        val responses = attemptDao.getResponsesForAttempt(attemptId)
        val map = responses.associate { it.questionId to it.selectedOptionIndex }

        attemptDao.updateAiFeedback(attemptId, null, "LOADING", null)
        try {
            val feedback = aiService.generateAttemptFeedback(attempt, questions, map)
            val json = aiService.moshi.adapter(AiPersonalizedFeedback::class.java).toJson(feedback)
            attemptDao.updateAiFeedback(attemptId, json, "SUCCESS", null)
            attemptDao.getAttemptById(attemptId)?.let { syncAttemptBestEffort(it) }
        } catch (e: Exception) {
            attemptDao.updateAiFeedback(
                attemptId,
                null,
                "ERROR",
                e.localizedMessage ?: "AI analysis unavailable."
            )
            attemptDao.getAttemptById(attemptId)?.let { syncAttemptBestEffort(it) }
        }
    }

    suspend fun getQuizzesPaged(limit: Int, offset: Int): List<QuizEntity> =
        quizDao.getQuizzesPaged(limit, offset)

    suspend fun getCompletedAttemptsPaged(limit: Int, offset: Int): List<QuizAttemptEntity> =
        attemptDao.getCompletedAttemptsPaged(limit, offset)

    suspend fun getAllValidatedResearch(): List<ResearchSessionEntity> =
        researchDao.getAllValidatedOnce()

    fun parseFeedback(json: String?): AiPersonalizedFeedback? {
        if (json.isNullOrBlank()) return null
        return runCatching {
            aiService.moshi.adapter(AiPersonalizedFeedback::class.java).fromJson(json)
        }.getOrNull()
    }

    private suspend fun syncResearchBestEffort(session: ResearchSessionEntity) {
        val uid = currentUid()
        if (uid.isNotBlank() && syncRepository != null) {
            syncRepository.syncResearchSession(uid, session)
                .onFailure { Log.w(TAG, "Research cloud sync failed: ${it.localizedMessage}") }
        }
    }

    private suspend fun syncQuizProgressBestEffort(quiz: QuizEntity) {
        val uid = currentUid()
        if (uid.isNotBlank() && syncRepository != null) {
            syncRepository.syncQuizProgress(uid, quiz)
                .onFailure { Log.w(TAG, "Quiz progress sync failed: ${it.localizedMessage}") }
        }
    }

    private suspend fun syncAttemptBestEffort(attempt: QuizAttemptEntity) {
        val uid = currentUid()
        if (uid.isNotBlank() && syncRepository != null) {
            syncRepository.syncAttempt(uid, attempt)
                .onFailure { Log.w(TAG, "Attempt cloud sync failed: ${it.localizedMessage}") }
        }
    }

    private fun mapPayloadToEntity(
        sessionId: String,
        profile: StudentProfileEntity,
        subjectId: String,
        subjectName: String,
        chapterId: String,
        chapterName: String,
        topicId: String,
        topicName: String,
        payload: StructuredResearchPayload,
        searchQueries: List<String>,
        searchEntryPointHtml: String,
        isFromUpload: Boolean,
        now: Long
    ): ResearchSessionEntity {
        val moshi = aiService.moshi
        val defAdapter = moshi.adapter<List<com.example.data.ai.DefinitionItem>>(
            Types.newParameterizedType(List::class.java, com.example.data.ai.DefinitionItem::class.java)
        )
        val conceptAdapter = moshi.adapter<List<com.example.data.ai.ConceptItem>>(
            Types.newParameterizedType(List::class.java, com.example.data.ai.ConceptItem::class.java)
        )
        val formulaAdapter = moshi.adapter<List<com.example.data.ai.FormulaItem>>(
            Types.newParameterizedType(List::class.java, com.example.data.ai.FormulaItem::class.java)
        )
        val diagramAdapter = moshi.adapter<List<com.example.data.ai.DiagramVisualItem>>(
            Types.newParameterizedType(List::class.java, com.example.data.ai.DiagramVisualItem::class.java)
        )
        val compAdapter = moshi.adapter<List<com.example.data.ai.ComparisonItem>>(
            Types.newParameterizedType(List::class.java, com.example.data.ai.ComparisonItem::class.java)
        )
        val srcAdapter = moshi.adapter<List<com.example.data.ai.SourceReferenceItem>>(
            Types.newParameterizedType(List::class.java, com.example.data.ai.SourceReferenceItem::class.java)
        )

        return ResearchSessionEntity(
            researchSessionId = sessionId,
            studentId = profile.studentId,
            classLevel = profile.classLevel,
            board = profile.board,
            academicSession = profile.academicSession,
            subjectId = subjectId,
            subjectName = subjectName,
            chapterId = chapterId,
            chapterName = chapterName,
            topicId = topicId,
            topicName = topicName,
            topicOverview = payload.topicOverview,
            importantDefinitionsJson = defAdapter.toJson(payload.importantDefinitions),
            keyConceptsJson = conceptAdapter.toJson(payload.keyConcepts),
            importantPointsJson = stringListAdapter.toJson(payload.importantPoints),
            formulasAndEquationsJson = formulaAdapter.toJson(payload.formulasAndEquations),
            diagramsAndVisualsJson = diagramAdapter.toJson(payload.diagramsAndVisuals),
            processesAndMechanismsJson = conceptAdapter.toJson(payload.processesAndMechanisms),
            differencesAndComparisonsJson = compAdapter.toJson(payload.differencesAndComparisons),
            importantFactsJson = stringListAdapter.toJson(payload.importantFacts),
            commonMisconceptionsJson = stringListAdapter.toJson(payload.commonMisconceptions),
            examRelevantPointsJson = stringListAdapter.toJson(payload.examRelevantPoints),
            learningOutcomesJson = stringListAdapter.toJson(payload.learningOutcomes),
            sourceReferencesJson = srcAdapter.toJson(payload.sourceReferences),
            searchQueriesJson = stringListAdapter.toJson(searchQueries),
            searchEntryPointHtml = searchEntryPointHtml,
            verificationStatus = payload.verificationStatus,
            verificationSummary = payload.verificationSummary,
            bookmarkedSectionsCsv = "",
            isFromUpload = isFromUpload,
            createdAt = now,
            updatedAt = now,
            curriculumName = payload.curriculumName,
            curriculumVersion = payload.curriculumVersion,
            officialSourceUrl = payload.officialSourceUrl,
            sourcePublicationDate = payload.sourcePublicationDate,
            applicableExamYear = payload.applicableExamYear,
            verificationDate = payload.verificationDate
        )
    }
}
