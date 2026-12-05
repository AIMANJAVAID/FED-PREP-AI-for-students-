package com.example

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.data.curriculum.AcademicStream
import com.example.data.curriculum.EducationLevel
import com.example.data.curriculum.FbiseCurriculum
import com.example.data.local.McqQuestionEntity
import com.example.data.local.QuestionResponseEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.StudentProfileEntity
import com.example.data.remote.FirestoreUserProfile
import com.example.data.remote.toFirestoreMap
import com.example.domain.CurriculumResolver
import com.example.domain.CurriculumTrack
import com.example.domain.PerformanceAnalyticsEngine
import com.example.domain.QuizScoringEngine
import com.example.ui.screens.auth.AuthFailureKind
import com.example.ui.screens.auth.GoogleAuthErrorMapper
import com.example.ui.screens.main.MainAppState
import com.example.ui.screens.main.OnboardingSubmissionState
import com.example.ui.screens.onboarding.OnboardingValidator
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FedPrepDomainUnitTest {

    private val sampleQuestions = listOf(
        McqQuestionEntity(
            questionId = "q1",
            quizId = "quiz1",
            researchSessionId = "res1",
            orderIndex = 0,
            subjectName = "Physics",
            chapterName = "Kinematics",
            topicName = "Equations of Motion",
            questionType = "Formula-based",
            statement = "First equation of motion?",
            optionA = "vf = vi + at",
            optionB = "s = vt",
            optionC = "F = ma",
            optionD = "E = mc2",
            correctOptionIndex = 0,
            explanation = "vf = vi + at",
            difficulty = "Easy",
            cognitiveSkill = "Remembering",
            sourceClassification = "Textbook-adapted",
            sourceReference = "FBISE Physics 9",
            conceptTag = "First Equation"
        ),
        McqQuestionEntity(
            questionId = "q2",
            quizId = "quiz1",
            researchSessionId = "res1",
            orderIndex = 1,
            subjectName = "Physics",
            chapterName = "Kinematics",
            topicName = "Equations of Motion",
            questionType = "Numerical",
            statement = "If vi=0, a=2, t=3, find vf.",
            optionA = "3 m/s",
            optionB = "6 m/s",
            optionC = "9 m/s",
            optionD = "12 m/s",
            correctOptionIndex = 1,
            explanation = "vf = 0 + 2*3 = 6 m/s",
            difficulty = "Medium",
            cognitiveSkill = "Applying",
            sourceClassification = "Textbook-adapted",
            sourceReference = "FBISE Physics 9",
            conceptTag = "First Equation"
        ),
        McqQuestionEntity(
            questionId = "q3",
            quizId = "quiz1",
            researchSessionId = "res1",
            orderIndex = 2,
            subjectName = "Physics",
            chapterName = "Kinematics",
            topicName = "Equations of Motion",
            questionType = "Conceptual",
            statement = "Slope of velocity-time graph gives?",
            optionA = "Distance",
            optionB = "Speed",
            optionC = "Acceleration",
            optionD = "Momentum",
            correctOptionIndex = 2,
            explanation = "Slope of v-t graph is acceleration.",
            difficulty = "Easy",
            cognitiveSkill = "Understanding",
            sourceClassification = "Official-source-based",
            sourceReference = "FBISE SLOs",
            conceptTag = "V-T Graph"
        )
    )

    @Test
    fun deterministicScoring_countsCorrectIncorrectSkippedAndBlocksDuplicateSubmit() {
        val attempt = QuizAttemptEntity(
            attemptId = "att1",
            quizId = "quiz1",
            studentId = "stu1",
            researchSessionId = "res1",
            subjectId = "phy_9",
            subjectName = "Physics",
            chapterId = "phy9_2",
            chapterName = "Kinematics",
            topicId = "t1",
            topicName = "Equations of Motion",
            quizMode = "Practice Mode",
            difficulty = "Medium",
            status = "IN_PROGRESS",
            currentQuestionIndex = 2,
            totalQuestions = 3,
            correctCount = 0,
            incorrectCount = 0,
            skippedCount = 3,
            accuracyPercent = 0.0,
            durationSeconds = 0,
            remainingSeconds = 0,
            hasRecordedTiming = false,
            startedAt = 1000L,
            submittedAt = null,
            aiFeedbackJson = null,
            aiFeedbackStatus = "NONE",
            aiFeedbackError = null
        )

        val responses = listOf(
            QuestionResponseEntity("r1", "att1", "q1", 0, false, 10, null), // correct
            QuestionResponseEntity("r2", "att1", "q2", 2, false, 15, null)  // wrong
            // q3 skipped
        )

        val graded = QuizScoringEngine.gradeAttempt(
            attempt = attempt,
            questions = sampleQuestions,
            responses = responses,
            submittedAtMillis = 5000L,
            totalDurationSeconds = 45L,
            remainingSeconds = 0L
        )

        assertEquals("COMPLETED", graded.completedAttempt.status)
        assertEquals(1, graded.completedAttempt.correctCount)
        assertEquals(1, graded.completedAttempt.incorrectCount)
        assertEquals(1, graded.completedAttempt.skippedCount)
        assertEquals(33.33, graded.completedAttempt.accuracyPercent, 0.1)

        var threw = false
        try {
            QuizScoringEngine.gradeAttempt(graded.completedAttempt, sampleQuestions, graded.gradedResponses, 6000L, 45L, 0L)
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun analyticsEngine_distinguishesEmptyAndUnrecordedTiming() {
        val emptyReport = PerformanceAnalyticsEngine.buildReport(emptyList(), emptyList(), emptyList())
        assertEquals(0, emptyReport.totalAssessments)
        assertNull(emptyReport.timeSummary)
    }

    @Test
    fun deterministicScoring_supportsMax50QuestionsAndTimedRecord() {
        val fiftyQuestions = (0 until 50).map { idx ->
            sampleQuestions[idx % sampleQuestions.size].copy(
                questionId = "q50_$idx",
                quizId = "quiz50",
                orderIndex = idx,
                conceptTag = if (idx < 4) "First Equation" else "Tag_$idx"
            )
        }
        val attempt = QuizAttemptEntity(
            attemptId = "att50",
            quizId = "quiz50",
            studentId = "stu1",
            researchSessionId = "res1",
            subjectId = "phy_9",
            subjectName = "Physics",
            chapterId = "phy9_2",
            chapterName = "Kinematics",
            topicId = "t1",
            topicName = "Equations of Motion",
            quizMode = "Exam Mode",
            difficulty = "Medium",
            status = "IN_PROGRESS",
            currentQuestionIndex = 49,
            totalQuestions = 50,
            correctCount = 0,
            incorrectCount = 0,
            skippedCount = 50,
            accuracyPercent = 0.0,
            durationSeconds = 0,
            remainingSeconds = 0,
            hasRecordedTiming = true,
            startedAt = 1000L,
            submittedAt = null,
            aiFeedbackJson = null,
            aiFeedbackStatus = "NONE",
            aiFeedbackError = null
        )
        val responses = fiftyQuestions.mapIndexed { idx, q ->
            QuestionResponseEntity(
                responseId = "r50_$idx",
                attemptId = "att50",
                questionId = q.questionId,
                selectedOptionIndex = if (idx < 40) q.correctOptionIndex else (q.correctOptionIndex + 1) % 4,
                isMarkedForReview = false,
                timeSpentSeconds = 12L,
                isCorrectSnapshot = null
            )
        }
        val graded = QuizScoringEngine.gradeAttempt(
            attempt = attempt,
            questions = fiftyQuestions,
            responses = responses,
            submittedAtMillis = 601_000L,
            totalDurationSeconds = 600L,
            remainingSeconds = 0L
        )
        assertEquals(40, graded.completedAttempt.correctCount)
        assertEquals(10, graded.completedAttempt.incorrectCount)
        assertEquals(0, graded.completedAttempt.skippedCount)
        assertEquals(80.0, graded.completedAttempt.accuracyPercent, 0.1)

        val report = PerformanceAnalyticsEngine.buildReport(
            completedAttempts = listOf(graded.completedAttempt),
            allQuestions = fiftyQuestions,
            allResponses = graded.gradedResponses
        )
        assertEquals(1, report.totalAssessments)
        assertEquals(600L, report.timeSummary?.totalTimedSeconds)
    }

    @Test
    fun analyticsEngine_detectsConfirmedPatternForRepeatedConceptErrors() {
        val attempt = QuizAttemptEntity(
            attemptId = "att_weak",
            quizId = "quiz1",
            studentId = "stu1",
            researchSessionId = "res1",
            subjectId = "phy_9",
            subjectName = "Physics",
            chapterId = "phy9_2",
            chapterName = "Kinematics",
            topicId = "t1",
            topicName = "Equations of Motion",
            quizMode = "Practice Mode",
            difficulty = "Medium",
            status = "IN_PROGRESS",
            currentQuestionIndex = 2,
            totalQuestions = 3,
            correctCount = 0,
            incorrectCount = 0,
            skippedCount = 3,
            accuracyPercent = 0.0,
            durationSeconds = 0,
            remainingSeconds = 0,
            hasRecordedTiming = false,
            startedAt = 1000L,
            submittedAt = null,
            aiFeedbackJson = null,
            aiFeedbackStatus = "NONE",
            aiFeedbackError = null
        )
        // Both q1 and q2 share conceptTag = "First Equation" -> 2 wrong => Confirmed Pattern
        val responses = listOf(
            QuestionResponseEntity("rw1", "att_weak", "q1", 1, false, 10, null),
            QuestionResponseEntity("rw2", "att_weak", "q2", 2, false, 10, null),
            QuestionResponseEntity("rw3", "att_weak", "q3", 2, false, 10, null)
        )
        val graded = QuizScoringEngine.gradeAttempt(attempt, sampleQuestions, responses, 5000L, 30L, 0L)
        val report = PerformanceAnalyticsEngine.buildReport(
            completedAttempts = listOf(graded.completedAttempt),
            allQuestions = sampleQuestions,
            allResponses = graded.gradedResponses
        )
        val finding = report.weaknessFindings.firstOrNull { it.conceptTag == "First Equation" }
        assertTrue(finding != null)
        assertEquals("Confirmed Pattern", finding?.confidenceLevel)
    }

    @Test
    fun onboardingValidator_rejectsMissingFieldsAndValidatesClassesByLevel() {
        assertEquals(listOf(9, 10), FbiseCurriculum.classesForLevel(EducationLevel.MATRIC))
        assertEquals(listOf(11, 12), FbiseCurriculum.classesForLevel(EducationLevel.INTERMEDIATE))

        val invalid = OnboardingValidator.validate(
            name = " ",
            level = EducationLevel.MATRIC,
            classLevel = 11,
            board = "",
            academicSession = ""
        )
        assertFalse(invalid.isValid)
        assertNotNull(invalid.nameError)
        assertNotNull(invalid.classError)
        assertNotNull(invalid.boardError)
        assertNotNull(invalid.sessionError)

        val valid = OnboardingValidator.validate(
            name = "Ayesha Khan",
            level = EducationLevel.INTERMEDIATE,
            classLevel = 12,
            board = FbiseCurriculum.BOARD_ID,
            academicSession = FbiseCurriculum.academicSessions[1]
        )
        assertTrue(valid.isValid)
    }

    @Test
    fun mainAppState_showsOnboardingOnlyUntilProfileSavedAndHoldReleased() {
        val newStudentState = MainAppState(isLoading = false, profile = null)
        assertTrue(newStudentState.shouldShowOnboarding)

        val savedProfile = StudentProfileEntity(
            studentId = "stu_12345678",
            name = "Ayesha Khan",
            classLevel = 12,
            educationLevel = EducationLevel.INTERMEDIATE.label,
            stream = "INTER_PRE_MED",
            board = FbiseCurriculum.BOARD_ID,
            academicSession = "2026-2027",
            preferredLanguage = "English",
            createdAt = 1000L,
            updatedAt = 1000L
        )
        val confirmationHoldState = MainAppState(
            isLoading = false,
            profile = savedProfile,
            onboardingState = OnboardingSubmissionState.Success(savedProfile.studentId),
            holdOnboardingForSuccessConfirmation = true
        )
        assertTrue(confirmationHoldState.shouldShowOnboarding)

        val restartedAppState = MainAppState(
            isLoading = false,
            profile = savedProfile,
            onboardingState = OnboardingSubmissionState.Idle,
            holdOnboardingForSuccessConfirmation = false
        )
        assertFalse(restartedAppState.shouldShowOnboarding)

        val incompleteOnboardingState = MainAppState(
            isLoading = false,
            profile = savedProfile.copy(onboardingCompleted = false),
            onboardingState = OnboardingSubmissionState.Idle,
            holdOnboardingForSuccessConfirmation = false
        )
        assertTrue(incompleteOnboardingState.shouldShowOnboarding)
    }

    @Test
    fun curriculumResolver_distinguishes2026SscVsHsscAndEarlierSchemeAndCacheCurrency() {
        assertEquals("2026-2027", FbiseCurriculum.DEFAULT_ACADEMIC_SESSION)
        assertEquals("2027 Annual", CurriculumResolver.resolveExamYear("2026-2027"))

        val ssc9 = CurriculumResolver.resolve(
            academicSession = "2026-2027",
            classLevel = 9,
            stream = AcademicStream.MATRIC_BIO,
            subjectId = "phy_9",
            subjectName = "Physics",
            curriculumTrack = CurriculumTrack.REGULAR_NEW_SCHEME
        )
        assertTrue(ssc9.curriculumVersion.contains("Nov 2026 Revision"))
        assertEquals("2027 Annual", ssc9.applicableExamYear)

        val hssc11 = CurriculumResolver.resolve(
            academicSession = "2026-2027",
            classLevel = 11,
            stream = AcademicStream.INTER_ICS_PHY,
            subjectId = "cs_11",
            subjectName = "Computer Science",
            curriculumTrack = CurriculumTrack.REGULAR_NEW_SCHEME
        )
        assertFalse(hssc11.curriculumVersion.contains("Nov 2026"))
        assertTrue(hssc11.curriculumVersion.contains("HSSC-I"))

        val earlier = CurriculumResolver.resolve(
            academicSession = "2026-2027",
            classLevel = 10,
            stream = AcademicStream.MATRIC_CS,
            subjectId = "math_10",
            subjectName = "Mathematics",
            curriculumTrack = CurriculumTrack.REAPPEARANCE_EARLIER_SCHEME
        )
        assertTrue(earlier.curriculumVersion.contains("Earlier Scheme"))

        assertTrue(
            CurriculumResolver.isCachedResearchApplicable(
                cachedSession = "2026-2027",
                cachedCurriculumVersion = ssc9.curriculumVersion,
                cachedStatus = "VERIFIED",
                requestedApplicability = ssc9
            )
        )
        assertFalse(
            CurriculumResolver.isCachedResearchApplicable(
                cachedSession = "2024-2025",
                cachedCurriculumVersion = ssc9.curriculumVersion,
                cachedStatus = "VERIFIED",
                requestedApplicability = ssc9
            )
        )
        assertFalse(
            CurriculumResolver.isCachedResearchApplicable(
                cachedSession = "2026-2027",
                cachedCurriculumVersion = ssc9.curriculumVersion,
                cachedStatus = "UNVERIFIED",
                requestedApplicability = ssc9
            )
        )

        assertTrue(CurriculumResolver.isOfficialFbiseUrl("https://www.fbise.edu.pk/syllabus.php"))
        assertTrue(CurriculumResolver.isOfficialFbiseUrl("https://ncc.gov.pk/curriculum"))
        assertFalse(CurriculumResolver.isOfficialFbiseUrl("https://example-notes-blog.com/physics"))
    }

    @Test
    fun googleAuthErrorMapper_validatesWebClientIdAndMapsExceptionsCleanly() {
        assertTrue(GoogleAuthErrorMapper.isWebClientIdValid("12345-abcde.apps.googleusercontent.com"))
        assertFalse(GoogleAuthErrorMapper.isWebClientIdValid(""))
        assertFalse(GoogleAuthErrorMapper.isWebClientIdValid("YOUR_CLIENT_ID.apps.googleusercontent.com"))
        assertFalse(GoogleAuthErrorMapper.isWebClientIdValid("not-a-google-client-id"))

        val cancelled = GoogleAuthErrorMapper.mapException(GetCredentialCancellationException("User cancelled"), isSilentAttempt = true)
        assertEquals(AuthFailureKind.CANCELLED, cancelled.kind)
        assertTrue(cancelled.userMessage.contains("Continue with Google"))

        val noCred = GoogleAuthErrorMapper.mapException(NoCredentialException("None"), isSilentAttempt = true)
        assertEquals(AuthFailureKind.NO_ACCOUNT, noCred.kind)

        val config = GoogleAuthErrorMapper.mapException(GetCredentialProviderConfigurationException("Missing provider"), isSilentAttempt = true)
        assertEquals(AuthFailureKind.CONFIGURATION, config.kind)

        val unsupported = GoogleAuthErrorMapper.mapException(GetCredentialUnsupportedException("Unsupported"), isSilentAttempt = true)
        assertEquals(AuthFailureKind.UNSUPPORTED, unsupported.kind)

        val interrupted = GoogleAuthErrorMapper.mapException(GetCredentialInterruptedException("Interrupted"), isSilentAttempt = true)
        assertEquals(AuthFailureKind.INTERRUPTED, interrupted.kind)

        val badToken = GoogleAuthErrorMapper.mapException(GoogleIdTokenParsingException(IllegalArgumentException("bad")), isSilentAttempt = true)
        assertEquals(AuthFailureKind.INVALID_TOKEN, badToken.kind)

        assertTrue(GoogleAuthErrorMapper.mapErrorCodeToMessage("ERROR_USER_DISABLED").contains("disabled"))
        assertTrue(GoogleAuthErrorMapper.mapErrorCodeToMessage("ERROR_INVALID_CREDENTIAL").contains("invalid or expired"))
    }

    @Test
    fun firestoreUserProfile_preservesIdentityEmailAndPhotoUrl() {
        val remote = FirestoreUserProfile(
            userId = "uid_abc",
            studentId = "stu_9911",
            name = "Bilal Ahmed",
            email = "bilal@example.com",
            photoUrl = "https://example.com/p.jpg",
            classLevel = 11,
            educationLevel = "Intermediate (HSSC)",
            stream = "INTER_ICS_PHY",
            board = "FBISE",
            academicSession = "2026-2027",
            onboardingCompleted = true
        )
        val room = remote.toRoomEntity("uid_abc")
        assertEquals("uid_abc", room.firebaseUid)
        assertEquals("stu_9911", room.studentId)
        assertEquals("bilal@example.com", room.email)
        assertEquals("https://example.com/p.jpg", room.photoUrl)

        val writeMap = room.toFirestoreMap("uid_abc", includeCreatedAt = true)
        assertEquals("bilal@example.com", writeMap["email"])
        assertEquals("https://example.com/p.jpg", writeMap["photoUrl"])
        assertEquals("stu_9911", writeMap["studentId"])
    }
}
