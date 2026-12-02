package com.example.domain

import com.example.data.local.McqQuestionEntity
import com.example.data.local.QuestionResponseEntity
import com.example.data.local.QuizAttemptEntity

data class TopicMasteryStat(
    val topicName: String,
    val chapterName: String,
    val subjectName: String,
    val researchSessionId: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val skippedCount: Int,
    val accuracyPercent: Double,
    val attemptCount: Int
)

data class SubjectMasteryStat(
    val subjectName: String,
    val totalAttempts: Int,
    val totalQuestions: Int,
    val correctCount: Int,
    val accuracyPercent: Double,
    val trendDeltaPercent: Double?, // latest minus earliest if >=2 attempts
    val strongChapters: List<String>,
    val weakChapters: List<String>
)

data class BreakdownStat(
    val label: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val accuracyPercent: Double
)

data class ConceptualWeaknessFinding(
    val conceptTag: String,
    val subjectName: String,
    val topicName: String,
    val researchSessionId: String,
    val errorCount: Int,
    val totalSeen: Int,
    val primaryQuestionTypes: List<String>,
    val confidenceLevel: String, // "Confirmed Pattern" (>=2 errors) or "Possible Gap" (1 error)
    val diagnosis: String
)

data class TimeManagementSummary(
    val timedAttemptCount: Int,
    val totalTimedSeconds: Long,
    val averageSecondsPerQuestion: Double,
    val averageHardQuestionSeconds: Double?,
    val fastVsAccurateNote: String
)

data class PerformanceAnalyticsReport(
    val totalAssessments: Int,
    val totalQuestionsAttempted: Int,
    val totalCorrect: Int,
    val totalIncorrect: Int,
    val totalSkipped: Int,
    val overallAccuracyPercent: Double,
    val averageScorePercent: Double,
    val trendDeltaPercent: Double?,
    val chronologicalTrend: List<QuizAttemptEntity>,
    val subjectStats: List<SubjectMasteryStat>,
    val topicStats: List<TopicMasteryStat>,
    val weakTopics: List<TopicMasteryStat>,
    val difficultyStats: List<BreakdownStat>,
    val cognitiveSkillStats: List<BreakdownStat>,
    val weaknessFindings: List<ConceptualWeaknessFinding>,
    val timeSummary: TimeManagementSummary?
)

object PerformanceAnalyticsEngine {

    fun buildReport(
        completedAttempts: List<QuizAttemptEntity>,
        allResponses: List<QuestionResponseEntity>,
        allQuestions: List<McqQuestionEntity>
    ): PerformanceAnalyticsReport {
        if (completedAttempts.isEmpty()) {
            return PerformanceAnalyticsReport(
                totalAssessments = 0,
                totalQuestionsAttempted = 0,
                totalCorrect = 0,
                totalIncorrect = 0,
                totalSkipped = 0,
                overallAccuracyPercent = 0.0,
                averageScorePercent = 0.0,
                trendDeltaPercent = null,
                chronologicalTrend = emptyList(),
                subjectStats = emptyList(),
                topicStats = emptyList(),
                weakTopics = emptyList(),
                difficultyStats = emptyList(),
                cognitiveSkillStats = emptyList(),
                weaknessFindings = emptyList(),
                timeSummary = null
            )
        }

        val sortedChronological = completedAttempts.sortedBy { it.submittedAt ?: it.startedAt }
        val totalQ = completedAttempts.sumOf { it.totalQuestions }
        val totalCorrect = completedAttempts.sumOf { it.correctCount }
        val totalIncorrect = completedAttempts.sumOf { it.incorrectCount }
        val totalSkipped = completedAttempts.sumOf { it.skippedCount }
        val overallAcc = if (totalQ > 0) (totalCorrect * 100.0) / totalQ else 0.0
        val avgScore = completedAttempts.map { it.accuracyPercent }.average()
        val trendDelta = if (sortedChronological.size >= 2) {
            sortedChronological.last().accuracyPercent - sortedChronological.first().accuracyPercent
        } else null

        val completedIds = completedAttempts.map { it.attemptId }.toSet()
        val completedResponses = allResponses.filter { it.attemptId in completedIds }
        val questionById = allQuestions.associateBy { it.questionId }
        val attemptById = completedAttempts.associateBy { it.attemptId }

        // Subject-wise analysis
        val subjectStats = completedAttempts.groupBy { it.subjectName }.map { (subj, attempts) ->
            val ordered = attempts.sortedBy { it.submittedAt ?: it.startedAt }
            val sTotalQ = attempts.sumOf { it.totalQuestions }
            val sCorrect = attempts.sumOf { it.correctCount }
            val sAcc = if (sTotalQ > 0) (sCorrect * 100.0) / sTotalQ else 0.0
            val delta = if (ordered.size >= 2) {
                ordered.last().accuracyPercent - ordered.first().accuracyPercent
            } else null

            val chapterGroups = attempts.groupBy { it.chapterName }.mapValues { (_, chAttempts) ->
                val cq = chAttempts.sumOf { it.totalQuestions }
                val cc = chAttempts.sumOf { it.correctCount }
                if (cq > 0) (cc * 100.0) / cq else 0.0
            }
            val strongCh = chapterGroups.filterValues { it >= 70.0 }.keys.toList()
            val weakCh = chapterGroups.filterValues { it < 65.0 }.keys.toList()

            SubjectMasteryStat(
                subjectName = subj,
                totalAttempts = attempts.size,
                totalQuestions = sTotalQ,
                correctCount = sCorrect,
                accuracyPercent = sAcc,
                trendDeltaPercent = delta,
                strongChapters = strongCh,
                weakChapters = weakCh
            )
        }.sortedByDescending { it.totalAttempts }

        // Topic-wise analysis
        val topicStats = completedAttempts.groupBy {
            Triple(it.subjectName, it.chapterName, it.topicName)
        }.map { (key, attempts) ->
            val tq = attempts.sumOf { it.totalQuestions }
            val tc = attempts.sumOf { it.correctCount }
            val ti = attempts.sumOf { it.incorrectCount }
            val ts = attempts.sumOf { it.skippedCount }
            val acc = if (tq > 0) (tc * 100.0) / tq else 0.0
            TopicMasteryStat(
                topicName = key.third,
                chapterName = key.second,
                subjectName = key.first,
                researchSessionId = attempts.first().researchSessionId,
                totalQuestions = tq,
                correctCount = tc,
                incorrectCount = ti,
                skippedCount = ts,
                accuracyPercent = acc,
                attemptCount = attempts.size
            )
        }.sortedBy { it.accuracyPercent }

        val weakTopics = topicStats.filter { it.accuracyPercent < 70.0 }

        // Difficulty & Cognitive Skill Breakdown
        val difficultyStats = buildBreakdown(completedResponses, questionById) { it.difficulty }
        val cognitiveSkillStats = buildBreakdown(completedResponses, questionById) { it.cognitiveSkill }

        // Evidence-based Conceptual Weakness Detection
        val conceptGroups = completedResponses.mapNotNull { resp ->
            val q = questionById[resp.questionId] ?: return@mapNotNull null
            val att = attemptById[resp.attemptId] ?: return@mapNotNull null
            Triple(q, resp, att)
        }.groupBy { (q, _, att) ->
            Triple(q.conceptTag.ifBlank { q.topicName }, att.subjectName, att.topicName)
        }

        val weaknessFindings = conceptGroups.mapNotNull { (key, items) ->
            val errors = items.filter { (_, resp, _) -> resp.isCorrectSnapshot == false }
            if (errors.isEmpty()) return@mapNotNull null

            val errorCount = errors.size
            val totalSeen = items.size
            val types = errors.map { (q, _, _) -> q.questionType }.distinct()
            val confidence = if (errorCount >= 2) "Confirmed Pattern" else "Possible Gap"
            val sampleType = types.firstOrNull() ?: "Conceptual"
            val diagnosis = when {
                errorCount >= 2 && types.any { it.contains("Formula", true) || it.contains("Numerical", true) } ->
                    "Repeated errors ($errorCount of $totalSeen) on formula/numerical applications of ${key.first}."
                errorCount >= 2 && types.any { it.contains("Definition", true) || it.contains("Comparison", true) } ->
                    "Confirmed confusion ($errorCount of $totalSeen) distinguishing definitions or comparisons in ${key.first}."
                errorCount >= 2 ->
                    "Repeated incorrect answers ($errorCount of $totalSeen) indicate a conceptual gap in ${key.first}."
                else ->
                    "1 incorrect $sampleType question observed on ${key.first}; monitor with follow-up practice."
            }

            ConceptualWeaknessFinding(
                conceptTag = key.first,
                subjectName = key.second,
                topicName = key.third,
                researchSessionId = items.first().third.researchSessionId,
                errorCount = errorCount,
                totalSeen = totalSeen,
                primaryQuestionTypes = types,
                confidenceLevel = confidence,
                diagnosis = diagnosis
            )
        }.sortedWith(compareByDescending<ConceptualWeaknessFinding> { it.errorCount }.thenBy { it.conceptTag })

        // Time Management (strictly only if recorded timing exists)
        val timedAttempts = completedAttempts.filter { it.hasRecordedTiming && it.durationSeconds > 0 }
        val timeSummary = if (timedAttempts.isNotEmpty()) {
            val totalTimedSec = timedAttempts.sumOf { it.durationSeconds }
            val timedQCount = timedAttempts.sumOf { it.totalQuestions }.coerceAtLeast(1)
            val avgPerQ = totalTimedSec.toDouble() / timedQCount.toDouble()

            val timedIds = timedAttempts.map { it.attemptId }.toSet()
            val hardTimes = completedResponses
                .filter { it.attemptId in timedIds && it.timeSpentSeconds > 0 }
                .mapNotNull { resp ->
                    val q = questionById[resp.questionId]
                    if (q?.difficulty.equals("Hard", ignoreCase = true)) resp.timeSpentSeconds else null
                }
            val avgHard = if (hardTimes.isNotEmpty()) hardTimes.average() else null
            val timedAcc = timedAttempts.map { it.accuracyPercent }.average()
            val note = when {
                avgPerQ < 25.0 && timedAcc < 65.0 ->
                    "Answering quickly (~${avgPerQ.toInt()}s/Q) with ${timedAcc.toInt()}% accuracy — slow down slightly to verify distractors."
                avgPerQ > 60.0 ->
                    "Averaging ${avgPerQ.toInt()}s per question — practice timed sprints to match FBISE MCQ pacing."
                else ->
                    "Balanced pacing at ~${avgPerQ.toInt()}s per question with ${timedAcc.toInt()}% timed accuracy."
            }
            TimeManagementSummary(
                timedAttemptCount = timedAttempts.size,
                totalTimedSeconds = totalTimedSec,
                averageSecondsPerQuestion = avgPerQ,
                averageHardQuestionSeconds = avgHard,
                fastVsAccurateNote = note
            )
        } else null

        return PerformanceAnalyticsReport(
            totalAssessments = completedAttempts.size,
            totalQuestionsAttempted = totalQ,
            totalCorrect = totalCorrect,
            totalIncorrect = totalIncorrect,
            totalSkipped = totalSkipped,
            overallAccuracyPercent = overallAcc,
            averageScorePercent = avgScore,
            trendDeltaPercent = trendDelta,
            chronologicalTrend = sortedChronological,
            subjectStats = subjectStats,
            topicStats = topicStats,
            weakTopics = weakTopics,
            difficultyStats = difficultyStats,
            cognitiveSkillStats = cognitiveSkillStats,
            weaknessFindings = weaknessFindings,
            timeSummary = timeSummary
        )
    }

    private fun buildBreakdown(
        responses: List<QuestionResponseEntity>,
        questionById: Map<String, McqQuestionEntity>,
        selector: (McqQuestionEntity) -> String
    ): List<BreakdownStat> {
        return responses.mapNotNull { resp ->
            val q = questionById[resp.questionId] ?: return@mapNotNull null
            selector(q) to resp
        }.groupBy({ it.first }, { it.second })
            .map { (label, list) ->
                val correct = list.count { it.isCorrectSnapshot == true }
                val total = list.size
                BreakdownStat(
                    label = label,
                    totalQuestions = total,
                    correctCount = correct,
                    accuracyPercent = if (total > 0) (correct * 100.0) / total else 0.0
                )
            }
            .sortedByDescending { it.totalQuestions }
    }
}
