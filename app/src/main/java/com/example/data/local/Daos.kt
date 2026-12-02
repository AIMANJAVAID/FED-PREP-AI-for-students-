package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentProfileDao {
    @Query("SELECT * FROM student_profile LIMIT 1")
    fun observeProfile(): Flow<StudentProfileEntity?>

    @Query("SELECT * FROM student_profile LIMIT 1")
    suspend fun getProfileOnce(): StudentProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: StudentProfileEntity)

    @Query("DELETE FROM student_profile")
    suspend fun clearAll()
}

@Dao
interface ResearchSessionDao {
    @Query("SELECT * FROM research_sessions ORDER BY updatedAt DESC")
    fun observeAllSessions(): Flow<List<ResearchSessionEntity>>

    @Query("SELECT * FROM research_sessions WHERE classLevel = :classLevel ORDER BY updatedAt DESC")
    fun observeSessionsForClass(classLevel: Int): Flow<List<ResearchSessionEntity>>

    @Query("SELECT * FROM research_sessions WHERE researchSessionId = :sessionId LIMIT 1")
    suspend fun getById(sessionId: String): ResearchSessionEntity?

    @Query("SELECT * FROM research_sessions WHERE researchSessionId = :sessionId LIMIT 1")
    fun observeById(sessionId: String): Flow<ResearchSessionEntity?>

    @Query(
        """
        SELECT * FROM research_sessions 
        WHERE classLevel = :classLevel AND subjectId = :subjectId 
        AND chapterId = :chapterId AND LOWER(TRIM(topicName)) = LOWER(TRIM(:topicName))
        LIMIT 1
        """
    )
    suspend fun findExistingForTopic(
        classLevel: Int,
        subjectId: String,
        chapterId: String,
        topicName: String
    ): ResearchSessionEntity?

    @Query(
        """
        SELECT * FROM research_sessions 
        WHERE verificationStatus IN ('VERIFIED', 'PARTIAL')
        ORDER BY updatedAt DESC
        """
    )
    suspend fun getAllValidatedOnce(): List<ResearchSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: ResearchSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSessions(sessions: List<ResearchSessionEntity>)

    @Query("UPDATE research_sessions SET bookmarkedSectionsCsv = :csv, updatedAt = :updatedAt WHERE researchSessionId = :sessionId")
    suspend fun updateBookmarks(sessionId: String, csv: String, updatedAt: Long)

    @Query("DELETE FROM research_sessions WHERE researchSessionId = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("DELETE FROM research_sessions")
    suspend fun clearAll()
}

@Dao
interface QuizDao {
    @Query("SELECT * FROM quizzes ORDER BY updatedAt DESC")
    fun observeAllQuizzes(): Flow<List<QuizEntity>>

    @Query("SELECT * FROM quizzes ORDER BY updatedAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getQuizzesPaged(limit: Int, offset: Int): List<QuizEntity>

    @Query("SELECT * FROM quizzes WHERE quizId = :quizId LIMIT 1")
    suspend fun getQuizById(quizId: String): QuizEntity?

    @Query("SELECT * FROM mcq_questions WHERE quizId = :quizId ORDER BY orderIndex ASC")
    suspend fun getQuestionsForQuiz(quizId: String): List<McqQuestionEntity>

    @Query("SELECT * FROM mcq_questions WHERE questionId IN (:questionIds)")
    suspend fun getQuestionsByIds(questionIds: List<String>): List<McqQuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuiz(quiz: QuizEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizzes(quizzes: List<QuizEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<McqQuestionEntity>)

    @Update
    suspend fun updateQuiz(quiz: QuizEntity)

    @Transaction
    suspend fun saveQuizWithQuestions(quiz: QuizEntity, questions: List<McqQuestionEntity>) {
        insertQuiz(quiz)
        insertQuestions(questions)
    }

    @Query("UPDATE quizzes SET completionStatus = :status, attemptCount = attemptCount + :deltaAttempt, updatedAt = :updatedAt WHERE quizId = :quizId")
    suspend fun updateQuizProgress(quizId: String, status: String, deltaAttempt: Int, updatedAt: Long)

    @Query("DELETE FROM mcq_questions")
    suspend fun clearAllQuestions()

    @Query("DELETE FROM quizzes")
    suspend fun clearAllQuizzes()
}

@Dao
interface QuizAttemptDao {
    @Query("SELECT * FROM quiz_attempts ORDER BY startedAt DESC")
    fun observeAllAttempts(): Flow<List<QuizAttemptEntity>>

    @Query("SELECT * FROM quiz_attempts WHERE status = 'COMPLETED' ORDER BY submittedAt DESC")
    fun observeCompletedAttempts(): Flow<List<QuizAttemptEntity>>

    @Query("SELECT * FROM quiz_attempts WHERE status = 'IN_PROGRESS' ORDER BY startedAt DESC LIMIT 1")
    fun observeLatestInProgress(): Flow<QuizAttemptEntity?>

    @Query("SELECT * FROM quiz_attempts WHERE status = 'COMPLETED' ORDER BY submittedAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getCompletedAttemptsPaged(limit: Int, offset: Int): List<QuizAttemptEntity>

    @Query("SELECT * FROM quiz_attempts WHERE attemptId = :attemptId LIMIT 1")
    suspend fun getAttemptById(attemptId: String): QuizAttemptEntity?

    @Query("SELECT * FROM quiz_attempts WHERE attemptId = :attemptId LIMIT 1")
    fun observeAttemptById(attemptId: String): Flow<QuizAttemptEntity?>

    @Query("SELECT * FROM quiz_attempts WHERE quizId = :quizId AND status = 'IN_PROGRESS' ORDER BY startedAt DESC LIMIT 1")
    suspend fun getInProgressForQuiz(quizId: String): QuizAttemptEntity?

    @Query("SELECT * FROM question_responses WHERE attemptId = :attemptId")
    suspend fun getResponsesForAttempt(attemptId: String): List<QuestionResponseEntity>

    @Query("SELECT * FROM question_responses WHERE attemptId = :attemptId")
    fun observeResponsesForAttempt(attemptId: String): Flow<List<QuestionResponseEntity>>

    @Query("SELECT * FROM question_responses WHERE attemptId IN (SELECT attemptId FROM quiz_attempts WHERE status = 'COMPLETED')")
    fun observeAllCompletedResponses(): Flow<List<QuestionResponseEntity>>

    @Query("SELECT * FROM mcq_questions WHERE quizId IN (SELECT quizId FROM quiz_attempts WHERE status = 'COMPLETED')")
    fun observeAllAttemptedQuestions(): Flow<List<McqQuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttempt(attempt: QuizAttemptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttempts(attempts: List<QuizAttemptEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResponse(response: QuestionResponseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResponses(responses: List<QuestionResponseEntity>)

    @Query("UPDATE quiz_attempts SET currentQuestionIndex = :index, remainingSeconds = :remainingSeconds, durationSeconds = :durationSeconds WHERE attemptId = :attemptId")
    suspend fun updateAttemptCursor(attemptId: String, index: Int, remainingSeconds: Long, durationSeconds: Long)

    @Query("UPDATE quiz_attempts SET aiFeedbackJson = :json, aiFeedbackStatus = :status, aiFeedbackError = :error WHERE attemptId = :attemptId")
    suspend fun updateAiFeedback(attemptId: String, json: String?, status: String, error: String?)

    @Query("DELETE FROM question_responses")
    suspend fun clearAllResponses()

    @Query("DELETE FROM quiz_attempts")
    suspend fun clearAllAttempts()
}
