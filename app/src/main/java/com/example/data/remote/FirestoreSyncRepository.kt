package com.example.data.remote

import com.example.data.local.McqQuestionEntity
import com.example.data.local.QuestionResponseEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.QuizEntity
import com.example.data.local.ResearchSessionEntity
import com.example.data.local.StudentProfileEntity
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class RestoredUserBundle(
    val profile: StudentProfileEntity?,
    val researchSessions: List<ResearchSessionEntity>,
    val quizzes: List<QuizEntity>,
    val questions: List<McqQuestionEntity>,
    val attempts: List<QuizAttemptEntity>,
    val responses: List<QuestionResponseEntity>
)

class FirestoreSyncRepository(
    private val firestore: FirebaseFirestore
) {
    private fun userDoc(uid: String) = firestore.collection("users").document(uid)

    suspend fun syncProfile(uid: String, profile: StudentProfileEntity): Result<Unit> = runCatchingSuspend {
        val docRef = userDoc(uid)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            docRef.set(profile.toFirestoreMap(uid = uid, includeCreatedAt = true)).await()
        } else {
            val updateFields = profile.toFirestoreMap(uid = uid, includeCreatedAt = false).toMutableMap()
            updateFields.remove("userId")
            docRef.update(updateFields).await()
        }
    }

    suspend fun syncResearchSession(uid: String, session: ResearchSessionEntity): Result<Unit> = runCatchingSuspend {
        val docRef = userDoc(uid).collection("research_sessions").document(session.researchSessionId)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            docRef.set(session.toFirestoreMap(uid = uid, includeCreatedAt = true)).await()
        } else {
            docRef.update(session.toFirestoreMap(uid = uid, includeCreatedAt = false)).await()
        }
    }

    suspend fun syncQuizWithQuestions(
        uid: String,
        quiz: QuizEntity,
        questions: List<McqQuestionEntity>
    ): Result<Unit> = runCatchingSuspend {
        val quizRef = userDoc(uid).collection("quizzes").document(quiz.quizId)
        val batch = firestore.batch()
        batch.set(quizRef, quiz.toFirestoreCreateMap(uid))
        questions.forEach { q ->
            val qRef = quizRef.collection("questions").document(q.questionId)
            batch.set(qRef, q.toFirestoreMap(uid))
        }
        batch.commit().await()
    }

    suspend fun syncQuizProgress(uid: String, quiz: QuizEntity): Result<Unit> = runCatchingSuspend {
        val quizRef = userDoc(uid).collection("quizzes").document(quiz.quizId)
        val snap = quizRef.get().await()
        if (!snap.exists()) {
            quizRef.set(quiz.toFirestoreCreateMap(uid)).await()
        } else {
            quizRef.update(
                mapOf(
                    "completionStatus" to quiz.completionStatus,
                    "attemptCount" to quiz.attemptCount,
                    "clientUpdatedAt" to quiz.updatedAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun syncAttempt(uid: String, attempt: QuizAttemptEntity): Result<Unit> = runCatchingSuspend {
        val attemptRef = userDoc(uid).collection("attempts").document(attempt.attemptId)
        val snap = attemptRef.get().await()
        if (!snap.exists()) {
            attemptRef.set(attempt.toFirestoreMap(uid = uid, includeCreatedAt = true)).await()
        } else {
            attemptRef.update(attempt.toFirestoreMap(uid = uid, includeCreatedAt = false)).await()
        }
    }

    suspend fun syncResponses(
        uid: String,
        attemptId: String,
        responses: List<QuestionResponseEntity>
    ): Result<Unit> = runCatchingSuspend {
        if (responses.isEmpty()) return@runCatchingSuspend
        val responsesCol = userDoc(uid).collection("attempts").document(attemptId).collection("responses")
        responses.forEach { resp ->
            val docRef = responsesCol.document(resp.responseId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(resp.toFirestoreMap(uid = uid, includeCreatedAt = true)).await()
            } else {
                docRef.update(resp.toFirestoreMap(uid = uid, includeCreatedAt = false)).await()
            }
        }
    }

    suspend fun fetchAllUserData(uid: String): Result<RestoredUserBundle> = runCatchingSuspend {
        val uRef = userDoc(uid)
        val profileSnap = uRef.get().await()
        val profile = if (profileSnap.exists()) {
            profileSnap.toObject(FirestoreUserProfile::class.java)?.toRoomEntity(uid)
        } else null

        val researchSnaps = uRef.collection("research_sessions").get().await()
        val research = researchSnaps.documents.mapNotNull { doc ->
            doc.toObject(FirestoreResearchSession::class.java)?.toRoomEntity()
        }

        val quizSnaps = uRef.collection("quizzes").get().await()
        val quizzes = mutableListOf<QuizEntity>()
        val questions = mutableListOf<McqQuestionEntity>()
        for (qDoc in quizSnaps.documents) {
            qDoc.toObject(FirestoreQuiz::class.java)?.toRoomEntity()?.let { quiz ->
                quizzes.add(quiz)
                val qItems = qDoc.reference.collection("questions").get().await()
                qItems.documents.mapNotNullTo(questions) { item ->
                    item.toObject(FirestoreMcqQuestion::class.java)?.toRoomEntity()
                }
            }
        }

        val attemptSnaps = uRef.collection("attempts").get().await()
        val attempts = mutableListOf<QuizAttemptEntity>()
        val responses = mutableListOf<QuestionResponseEntity>()
        for (aDoc in attemptSnaps.documents) {
            aDoc.toObject(FirestoreQuizAttempt::class.java)?.toRoomEntity()?.let { att ->
                attempts.add(att)
                val rItems = aDoc.reference.collection("responses").get().await()
                rItems.documents.mapNotNullTo(responses) { item ->
                    item.toObject(FirestoreQuestionResponse::class.java)?.toRoomEntity()
                }
            }
        }

        RestoredUserBundle(
            profile = profile,
            researchSessions = research,
            quizzes = quizzes,
            questions = questions,
            attempts = attempts,
            responses = responses
        )
    }

    private inline fun <T> runCatchingSuspend(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e), e))
        }
    }
}
