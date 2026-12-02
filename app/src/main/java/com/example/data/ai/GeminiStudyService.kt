package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.McqQuestionEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.ResearchSessionEntity
import com.example.domain.CurriculumApplicability
import com.example.domain.CurriculumResolver
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "GeminiStudyService"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val AI_TIMEOUT_MS = 60_000L
const val UNABLE_TO_VERIFY_SYLLABUS_MESSAGE =
    "Unable to verify the latest applicable FBISE syllabus. Please check the official source or try again."

data class GroundedResearchOutput(
    val payload: StructuredResearchPayload,
    val searchQueries: List<String>,
    val searchEntryPointHtml: String
)

class GeminiStudyService {

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val researchPayloadAdapter = moshi.adapter(StructuredResearchPayload::class.java)
    private val quizPayloadAdapter = moshi.adapter(GeneratedQuizPayload::class.java)
    private val feedbackAdapter = moshi.adapter(AiPersonalizedFeedback::class.java)

    private val researchSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "topicOverview" to Schema.string("Clear student-friendly overview aligned with FBISE syllabus"),
                "importantDefinitions" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "term" to Schema.string(),
                            "definition" to Schema.string()
                        )
                    )
                ),
                "keyConcepts" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "title" to Schema.string(),
                            "explanation" to Schema.string()
                        )
                    )
                ),
                "importantPoints" to Schema.array(Schema.string()),
                "formulasAndEquations" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "name" to Schema.string(),
                            "expression" to Schema.string(),
                            "variablesAndUnits" to Schema.string()
                        )
                    )
                ),
                "diagramsAndVisuals" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "title" to Schema.string(),
                            "visualRepresentation" to Schema.string("Clean ASCII/text schematic or structured flow steps"),
                            "explanation" to Schema.string()
                        )
                    )
                ),
                "processesAndMechanisms" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "title" to Schema.string(),
                            "explanation" to Schema.string()
                        )
                    )
                ),
                "differencesAndComparisons" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "aspect" to Schema.string(),
                            "leftLabel" to Schema.string(),
                            "leftValue" to Schema.string(),
                            "rightLabel" to Schema.string(),
                            "rightValue" to Schema.string()
                        )
                    )
                ),
                "importantFacts" to Schema.array(Schema.string()),
                "commonMisconceptions" to Schema.array(Schema.string()),
                "examRelevantPoints" to Schema.array(Schema.string()),
                "learningOutcomes" to Schema.array(Schema.string("FBISE Student Learning Outcomes (SLOs)")),
                "sourceReferences" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "title" to Schema.string(),
                            "url" to Schema.string(),
                            "classification" to Schema.enumeration(
                                listOf(
                                    "Official FBISE Source",
                                    "Prescribed Textbook",
                                    "Verified Educational Source",
                                    "Supplementary Source",
                                    "Outside Syllabus"
                                )
                            ),
                            "relevanceNote" to Schema.string()
                        )
                    )
                ),
                "verificationStatus" to Schema.enumeration(
                    listOf("VERIFIED", "OUTSIDE_SYLLABUS", "UNVERIFIED")
                ),
                "verificationSummary" to Schema.string(),
                "curriculumName" to Schema.string("Official FBISE curriculum/scheme name"),
                "curriculumVersion" to Schema.string("Exact applicable curriculum version or notification"),
                "officialSourceUrl" to Schema.string("Verbatim official source URL from Retrieved Web Sources if available, else empty"),
                "sourcePublicationDate" to Schema.string("Official document publication or revision date if stated, else 'Verified for session'"),
                "applicableExamYear" to Schema.string("Applicable annual exam year e.g. 2027 Annual")
            )
        )
    }

    private val mcqQuizSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "questionType" to Schema.enumeration(
                                listOf(
                                    "Conceptual",
                                    "Important-point",
                                    "Definition",
                                    "Application",
                                    "Analytical",
                                    "Numerical",
                                    "Diagram-based",
                                    "Formula-based",
                                    "Comparison",
                                    "Model-paper-style"
                                )
                            ),
                            "statement" to Schema.string(),
                            "options" to Schema.array(Schema.string("Exactly 4 distinct options")),
                            "correctOptionIndex" to Schema.integer("Zero-based index 0, 1, 2, or 3"),
                            "explanation" to Schema.string(),
                            "difficulty" to Schema.enumeration(listOf("Easy", "Medium", "Hard")),
                            "cognitiveSkill" to Schema.enumeration(
                                listOf("Remembering", "Understanding", "Applying", "Analyzing")
                            ),
                            "sourceClassification" to Schema.enumeration(
                                listOf(
                                    "Official-source-based",
                                    "Textbook-adapted",
                                    "AI syllabus-aligned",
                                    "Exam-pattern-inspired"
                                )
                            ),
                            "sourceReference" to Schema.string(),
                            "conceptTag" to Schema.string("Short 2-4 word concept label")
                        )
                    )
                )
            )
        )
    }

    private val feedbackSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "performanceSummary" to Schema.string(),
                "mainStrengths" to Schema.array(Schema.string()),
                "mainWeaknesses" to Schema.array(Schema.string()),
                "repeatedErrorPatterns" to Schema.array(Schema.string()),
                "conceptsToRevise" to Schema.array(Schema.string()),
                "studyPriorities" to Schema.array(Schema.string()),
                "improvementPlan" to Schema.array(Schema.string()),
                "recommendedNextQuiz" to Schema.string()
            )
        )
    }

    private val groundedSearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            tools = listOf(Tool.googleSearch())
        )
    }

    private val researchFormatterModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = researchSchema
            }
        )
    }

    private val mcqModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mcqQuizSchema
            }
        )
    }

    private val feedbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = feedbackSchema
            }
        )
    }

    suspend fun researchTopicWithGrounding(
        applicability: CurriculumApplicability,
        chapterName: String,
        topicName: String,
        preferredLanguage: String
    ): GroundedResearchOutput {
        try {
            val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val searchPrompt = """
                You are an expert Federal Board (FBISE, Pakistan) curriculum researcher.
                PRIMARY OFFICIAL SOURCES (prioritize these exact FBISE pages and notifications):
                ${applicability.officialPrimaryUrls.joinToString("\n") { "- $it" }}
                Use Google Search targeting site:fbise.edu.pk (syllabus.php, allpaper.php, curriculum_model_paper.php) and National Curriculum of Pakistan / FBISE prescribed textbooks (NBF / Cantab).

                TARGET ACADEMIC CONTEXT:
                - Board: ${applicability.board} (Islamabad, Pakistan) ONLY. Do NOT mix Punjab, Sindh, KPK, or Cambridge syllabi.
                - Class: ${applicability.classLevel} (${applicability.educationLevel.label})
                - Stream: ${applicability.stream.label}
                - Academic Session: ${applicability.academicSession}
                - Applicable Exam Year: ${applicability.applicableExamYear}
                - Curriculum Track: ${applicability.curriculumTrack.label}
                - Expected Curriculum Scheme: ${applicability.curriculumName} (${applicability.curriculumVersion})
                - Subject: ${applicability.subjectName}
                - Chapter: $chapterName
                - Topic: $topicName
                - Language preference: $preferredLanguage

                CRITICAL SYLLABUS VERSION & APPLICABILITY RULES:
                - ${applicability.implementationNotes}
                - Check official FBISE publication dates and syllabus notifications for ${applicability.academicSession} (${applicability.applicableExamYear}).
                - Respect Inclusive Scheme of Studies 2024 implementation timelines and any subsequent subject/class revisions (including SSC updates such as 16 Nov 2026 ONLY where officially applicable to that SSC class/subject — never misapply SSC notifications to unrelated subjects or HSSC Classes 11-12).
                - Do NOT silently fall back to an outdated or prior-year syllabus when ${applicability.curriculumTrack.name} is REGULAR_NEW_SCHEME.
                - If the topic is not part of the applicable Class ${applicability.classLevel} ${applicability.subjectName} syllabus for ${applicability.academicSession}, state clearly that it is OUTSIDE_SYLLABUS.
                - If official syllabus alignment for ${applicability.academicSession} cannot be confirmed from reliable FBISE sources, state clearly that it is UNVERIFIED.

                Provide thorough, student-friendly educational notes covering:
                1) Topic overview & alignment with the applicable ${applicability.academicSession} FBISE Class ${applicability.classLevel} ${applicability.subjectName} curriculum
                2) Important definitions
                3) Key concepts explained in simple steps
                4) Important bullet points
                5) Formulas & equations with variable units (or state none if non-mathematical)
                6) Textual/ASCII diagram or structural flow explanation where genuinely helpful
                7) Step-by-step processes & mechanisms
                8) Key differences & comparisons
                9) Important factual details & constants
                10) Common student misconceptions
                11) FBISE MCQ & SLO exam-relevant points
                12) Official Student Learning Outcomes (SLOs)
                13) Exact curriculum version, official document publication date (if found), and verification status.
            """.trimIndent()

            val groundedResponse = withTimeout(AI_TIMEOUT_MS) {
                groundedSearchModel.generateContent(searchPrompt)
            }

            val rawNotes = groundedResponse.text
                ?: throw IllegalStateException(UNABLE_TO_VERIFY_SYLLABUS_MESSAGE)

            val candidate = groundedResponse.candidates.firstOrNull()
            val groundingMeta = candidate?.groundingMetadata
            val queries = groundingMeta?.webSearchQueries.orEmpty()
            val entryPointHtml = groundingMeta?.searchEntryPoint?.renderedContent.orEmpty()

            val retrievedSources = groundingMeta?.groundingChunks.orEmpty().mapNotNull { chunk ->
                val web = chunk.web ?: return@mapNotNull null
                val uri = web.uri.orEmpty()
                val title = web.title.orEmpty().ifBlank { uri }
                if (uri.isBlank()) null else "$title | $uri"
            }.distinct()

            if (retrievedSources.isEmpty()) {
                throw IllegalStateException(UNABLE_TO_VERIFY_SYLLABUS_MESSAGE)
            }

            val sourcesBlock = retrievedSources.joinToString("\n") { "- $it" }

            val structurePrompt = """
                Convert the following grounded FBISE research notes into the required JSON structure.
                RULES:
                - Never fabricate URLs, publication dates, or citations. For sourceReferences and officialSourceUrl, ONLY use URLs verbatim from the Retrieved Web Sources list below.
                - Classify each URL strictly:
                  * 'Official FBISE Source' if domain is fbise.edu.pk or ncc.gov.pk
                  * 'Prescribed Textbook' if NBF / official textbook source
                  * 'Verified Educational Source' if reputable educational institution/reference aligned with FBISE Class ${applicability.classLevel} (${applicability.academicSession})
                  * 'Supplementary Source' if general educational site
                  * 'Outside Syllabus' if unrelated or outdated for Class ${applicability.classLevel} ${applicability.subjectName} (${applicability.academicSession})
                - Set verificationStatus strictly:
                  * 'VERIFIED' ONLY if the topic is confirmed current for FBISE Class ${applicability.classLevel} ${applicability.subjectName} in ${applicability.academicSession} (${applicability.curriculumVersion}) and supported by Official FBISE, Prescribed Textbook, or Verified Educational sources.
                  * 'OUTSIDE_SYLLABUS' if the topic does not belong to the applicable syllabus.
                  * 'UNVERIFIED' if currency/applicability for ${applicability.academicSession} cannot be confirmed or only outdated sources exist.
                - Populate curriculumName ('${applicability.curriculumName}'), curriculumVersion ('${applicability.curriculumVersion}'), applicableExamYear ('${applicability.applicableExamYear}'), officialSourceUrl (verbatim from Retrieved Web Sources, preferring fbise.edu.pk), and sourcePublicationDate (actual date found in source or 'Not specified in source').
                - Use clear student-friendly language ($preferredLanguage).

                Retrieved Web Sources:
                $sourcesBlock

                Grounded Research Notes:
                $rawNotes
            """.trimIndent()

            val structuredResponse = withTimeout(AI_TIMEOUT_MS) {
                researchFormatterModel.generateContent(structurePrompt)
            }
            val jsonText = structuredResponse.text
                ?: throw IllegalStateException(UNABLE_TO_VERIFY_SYLLABUS_MESSAGE)

            val parsed = researchPayloadAdapter.fromJson(jsonText)
                ?: throw IllegalStateException(UNABLE_TO_VERIFY_SYLLABUS_MESSAGE)

            val allowedUrls = retrievedSources.map { it.substringAfter(" | ").trim() }.toSet()
            val sanitizedSources = parsed.sourceReferences.filter { ref ->
                ref.url.isNotBlank() && allowedUrls.contains(ref.url.trim())
            }

            val hasTrustedCurrentSource = sanitizedSources.any { ref ->
                ref.classification in listOf(
                    "Official FBISE Source",
                    "Prescribed Textbook",
                    "Verified Educational Source"
                ) || CurriculumResolver.isOfficialFbiseUrl(ref.url)
            }

            if (parsed.verificationStatus == "UNVERIFIED" ||
                (parsed.verificationStatus == "VERIFIED" && !hasTrustedCurrentSource)
            ) {
                throw IllegalStateException(UNABLE_TO_VERIFY_SYLLABUS_MESSAGE)
            }

            val resolvedOfficialUrl = parsed.officialSourceUrl.trim()
                .takeIf { it.isNotBlank() && allowedUrls.contains(it) }
                ?: sanitizedSources.firstOrNull { CurriculumResolver.isOfficialFbiseUrl(it.url) }?.url
                ?: sanitizedSources.firstOrNull()?.url
                ?: ""

            val finalPayload = parsed.copy(
                sourceReferences = sanitizedSources,
                curriculumName = parsed.curriculumName.ifBlank { applicability.curriculumName },
                curriculumVersion = parsed.curriculumVersion.ifBlank { applicability.curriculumVersion },
                officialSourceUrl = resolvedOfficialUrl,
                sourcePublicationDate = parsed.sourcePublicationDate.ifBlank { "Verified via grounding" },
                applicableExamYear = parsed.applicableExamYear.ifBlank { applicability.applicableExamYear },
                verificationDate = todayDate
            )

            return GroundedResearchOutput(
                payload = finalPayload,
                searchQueries = queries,
                searchEntryPointHtml = entryPointHtml
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Research timed out", e)
            throw IllegalStateException(UNABLE_TO_VERIFY_SYLLABUS_MESSAGE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Grounded research failed", e)
            val msg = e.localizedMessage
            throw IllegalStateException(
                if (msg.isNullOrBlank()) UNABLE_TO_VERIFY_SYLLABUS_MESSAGE else msg
            )
        }
    }

    suspend fun researchFromUploadedMaterial(
        applicability: CurriculumApplicability,
        chapterName: String,
        topicName: String,
        preferredLanguage: String,
        attachedImages: List<Bitmap>,
        attachedTextExcerpt: String?
    ): StructuredResearchPayload {
        try {
            val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val response = withTimeout(AI_TIMEOUT_MS) {
                researchFormatterModel.generateContent(
                    content {
                        text(
                            """
                            Analyze the attached student textbook/notes material for Federal Board (FBISE) Class ${applicability.classLevel} (${applicability.academicSession}), Scheme: ${applicability.curriculumVersion}, Subject: ${applicability.subjectName}, Chapter: $chapterName, Topic: $topicName.
                            Preferred language: $preferredLanguage.
                            Extract accurate FBISE-aligned study notes into all structured sections.
                            Do NOT invent any web URLs; set sourceReferences to an empty list, officialSourceUrl to '', and set verificationStatus to 'VERIFIED' if the uploaded material explicitly confirms Class ${applicability.classLevel} ${applicability.subjectName} alignment, or 'OUTSIDE_SYLLABUS' if clearly unrelated.
                            """.trimIndent()
                        )
                        if (!attachedTextExcerpt.isNullOrBlank()) {
                            text("Extracted Document Text:\n${attachedTextExcerpt.take(12000)}")
                        }
                        attachedImages.take(4).forEach { bmp ->
                            image(bmp)
                        }
                    }
                )
            }
            val jsonText = response.text
                ?: throw IllegalStateException("Uploaded material analysis returned empty response.")
            val parsed = researchPayloadAdapter.fromJson(jsonText)
                ?: throw IllegalStateException("Failed to parse uploaded material analysis.")
            val safeStatus = if (parsed.verificationStatus == "OUTSIDE_SYLLABUS") "OUTSIDE_SYLLABUS" else "PARTIAL"
            return parsed.copy(
                sourceReferences = emptyList(),
                officialSourceUrl = "",
                verificationStatus = safeStatus,
                curriculumName = applicability.curriculumName,
                curriculumVersion = applicability.curriculumVersion,
                sourcePublicationDate = "Student Uploaded Material",
                applicableExamYear = applicability.applicableExamYear,
                verificationDate = todayDate
            )
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("Document analysis timed out after 60 seconds.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Uploaded material research failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Failed to analyze uploaded textbook material.")
        }
    }

    suspend fun generateMcqsFromResearch(
        research: ResearchSessionEntity,
        difficulty: String,
        questionCount: Int,
        practiceScope: String,
        weakConcepts: List<String> = emptyList()
    ): List<GeneratedMcqItem> {
        val targetCount = questionCount.coerceIn(1, 50)
        return if (targetCount <= 25) {
            generateMcqBatch(
                research = research,
                difficulty = difficulty,
                batchCount = targetCount,
                practiceScope = practiceScope,
                weakConcepts = weakConcepts,
                excludeStatements = emptyList()
            ).take(targetCount)
        } else {
            val firstBatchCount = targetCount / 2
            val secondBatchCount = targetCount - firstBatchCount
            val firstBatch = generateMcqBatch(
                research = research,
                difficulty = difficulty,
                batchCount = firstBatchCount,
                practiceScope = practiceScope,
                weakConcepts = weakConcepts,
                excludeStatements = emptyList()
            )
            val secondBatch = generateMcqBatch(
                research = research,
                difficulty = difficulty,
                batchCount = secondBatchCount,
                practiceScope = practiceScope,
                weakConcepts = weakConcepts,
                excludeStatements = firstBatch.map { it.statement }
            )
            (firstBatch + secondBatch).take(targetCount)
        }
    }

    private suspend fun generateMcqBatch(
        research: ResearchSessionEntity,
        difficulty: String,
        batchCount: Int,
        practiceScope: String,
        weakConcepts: List<String>,
        excludeStatements: List<String>
    ): List<GeneratedMcqItem> {
        try {
            val weakFocusBlock = if (weakConcepts.isNotEmpty()) {
                "Focus especially on reinforcing these weak concepts from the student's previous attempts: ${weakConcepts.joinToString(", ")}."
            } else ""
            val excludeBlock = if (excludeStatements.isNotEmpty()) {
                "Do NOT repeat or paraphrase any of these already-generated questions:\n" +
                    excludeStatements.take(25).joinToString("\n") { "- $it" }
            } else ""

            val prompt = """
                You are an FBISE (Federal Board, Pakistan) MCQ paper setter for Class ${research.classLevel} (${research.academicSession} | ${research.curriculumVersion}).
                Generate EXACTLY $batchCount high-quality, unambiguous MCQs strictly grounded in the validated research session below.
                Subject: ${research.subjectName}
                Chapter: ${research.chapterName}
                Topic: ${research.topicName}
                Requested Difficulty: $difficulty (if 'Adaptive', include a balanced progression from Easy to Hard)
                Practice Scope: $practiceScope
                $weakFocusBlock
                $excludeBlock

                STRICT QUALITY RULES:
                1. Every question MUST have exactly 4 distinct options and exactly ONE unambiguous correct answer (correctOptionIndex 0..3).
                2. Vary question types across Conceptual, Important-point, Definition, Application, Analytical, Numerical, Diagram-based, Formula-based, Comparison, and Model-paper-style as appropriate for ${research.subjectName}.
                3. Never claim any question is a guaranteed or leaked upcoming exam paper question.
                4. Classify each question honestly: 'Official-source-based', 'Textbook-adapted', 'AI syllabus-aligned', or 'Exam-pattern-inspired'.
                5. Include a clear, educational explanation for why the correct option is right and common traps.
                6. Stay strictly within FBISE Class ${research.classLevel} ${research.subjectName} (${research.academicSession}).

                Validated Research Content:
                Overview: ${research.topicOverview}
                Definitions: ${research.importantDefinitionsJson}
                Key Concepts: ${research.keyConceptsJson}
                Important Points: ${research.importantPointsJson}
                Formulas: ${research.formulasAndEquationsJson}
                Processes: ${research.processesAndMechanismsJson}
                Comparisons: ${research.differencesAndComparisonsJson}
                Misconceptions: ${research.commonMisconceptionsJson}
                Exam-Relevant Points: ${research.examRelevantPointsJson}
                Learning Outcomes (SLOs): ${research.learningOutcomesJson}
                Source References: ${research.sourceReferencesJson}
            """.trimIndent()

            val response = withTimeout(AI_TIMEOUT_MS) {
                mcqModel.generateContent(prompt)
            }
            val jsonText = response.text
                ?: throw IllegalStateException("MCQ generation returned empty response.")
            val payload = quizPayloadAdapter.fromJson(jsonText)
                ?: throw IllegalStateException("Failed to parse generated MCQs.")

            val validated = payload.questions.mapNotNull { q ->
                if (q.statement.isBlank() || q.options.size != 4 || q.options.any { it.isBlank() }) {
                    null
                } else {
                    val clampedIdx = q.correctOptionIndex.coerceIn(0, 3)
                    q.copy(correctOptionIndex = clampedIdx)
                }
            }
            if (validated.isEmpty()) {
                throw IllegalStateException("Generated MCQs failed quality validation.")
            }
            return validated
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("MCQ generation timed out after 60 seconds. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "MCQ generation failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Failed to generate MCQs from research.")
        }
    }

    suspend fun generateAttemptFeedback(
        attempt: QuizAttemptEntity,
        questions: List<McqQuestionEntity>,
        selectedIndicesByQuestionId: Map<String, Int?>
    ): AiPersonalizedFeedback {
        try {
            val questionBreakdown = questions.mapIndexed { idx, q ->
                val chosen = selectedIndicesByQuestionId[q.questionId]
                val status = when (chosen) {
                    null -> "SKIPPED"
                    q.correctOptionIndex -> "CORRECT"
                    else -> "INCORRECT (chose option ${chosen + 1}, correct option ${q.correctOptionIndex + 1})"
                }
                "Q${idx + 1} [${q.questionType} | ${q.difficulty} | ${q.cognitiveSkill} | Concept: ${q.conceptTag}]: $status — ${q.statement}"
            }.joinToString("\n")

            val timingLine = if (attempt.hasRecordedTiming) {
                "Duration: ${attempt.durationSeconds}s (avg ${attempt.durationSeconds / attempt.totalQuestions.coerceAtLeast(1)}s/question)"
            } else {
                "Timing: Not recorded for this mode"
            }

            val prompt = """
                You are an expert FBISE academic tutor reviewing a student's REAL completed MCQ assessment for Class ${attempt.classLevel} (${attempt.academicSession}).
                Base every insight strictly on the actual results below. Do NOT invent scores, do NOT mention unrecorded timing, and do NOT give generic fluff.

                Subject: ${attempt.subjectName}
                Chapter: ${attempt.chapterName}
                Topic: ${attempt.topicName}
                Mode: ${attempt.quizMode} | Difficulty: ${attempt.difficulty}
                Score: ${attempt.correctCount}/${attempt.totalQuestions} (${String.format(Locale.US, "%.1f", attempt.accuracyPercent)}%)
                Correct: ${attempt.correctCount} | Incorrect: ${attempt.incorrectCount} | Skipped: ${attempt.skippedCount}
                $timingLine

                Question-by-Question Evidence:
                $questionBreakdown
            """.trimIndent()

            val response = withTimeout(AI_TIMEOUT_MS) {
                feedbackModel.generateContent(prompt)
            }
            val jsonText = response.text
                ?: throw IllegalStateException("AI feedback returned empty response.")
            return feedbackAdapter.fromJson(jsonText)
                ?: throw IllegalStateException("Failed to parse AI personalized feedback.")
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("AI feedback analysis timed out. Your test score is saved—tap Retry Analysis.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI feedback generation failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Failed to generate AI analysis.")
        }
    }
}
