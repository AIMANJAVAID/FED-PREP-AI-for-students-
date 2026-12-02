package com.example.data.ai

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class DefinitionItem(
    val term: String,
    val definition: String
)

@JsonClass(generateAdapter = true)
data class ConceptItem(
    val title: String,
    val explanation: String
)

@JsonClass(generateAdapter = true)
data class FormulaItem(
    val name: String,
    val expression: String,
    val variablesAndUnits: String
)

@JsonClass(generateAdapter = true)
data class DiagramVisualItem(
    val title: String,
    val visualRepresentation: String,
    val explanation: String
)

@JsonClass(generateAdapter = true)
data class ComparisonItem(
    val aspect: String,
    val leftLabel: String,
    val leftValue: String,
    val rightLabel: String,
    val rightValue: String
)

@JsonClass(generateAdapter = true)
data class SourceReferenceItem(
    val title: String,
    val url: String,
    val classification: String, // Official FBISE Source, Prescribed Textbook, Verified Educational Source, Supplementary Source, Outside Syllabus
    val relevanceNote: String
)

@JsonClass(generateAdapter = true)
data class StructuredResearchPayload(
    val topicOverview: String,
    val importantDefinitions: List<DefinitionItem>,
    val keyConcepts: List<ConceptItem>,
    val importantPoints: List<String>,
    val formulasAndEquations: List<FormulaItem>,
    val diagramsAndVisuals: List<DiagramVisualItem>,
    val processesAndMechanisms: List<ConceptItem>,
    val differencesAndComparisons: List<ComparisonItem>,
    val importantFacts: List<String>,
    val commonMisconceptions: List<String>,
    val examRelevantPoints: List<String>,
    val learningOutcomes: List<String>,
    val sourceReferences: List<SourceReferenceItem>,
    val verificationStatus: String, // VERIFIED, PARTIAL, OUTSIDE_SYLLABUS, UNVERIFIED
    val verificationSummary: String,
    val curriculumName: String = "",
    val curriculumVersion: String = "",
    val officialSourceUrl: String = "",
    val sourcePublicationDate: String = "",
    val applicableExamYear: String = "",
    val verificationDate: String = ""
)

@JsonClass(generateAdapter = true)
data class GeneratedMcqItem(
    val questionType: String,
    val statement: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val explanation: String,
    val difficulty: String,
    val cognitiveSkill: String, // Remembering, Understanding, Applying, Analyzing
    val sourceClassification: String, // Official-source-based, Textbook-adapted, AI syllabus-aligned, Exam-pattern-inspired
    val sourceReference: String,
    val conceptTag: String
)

@JsonClass(generateAdapter = true)
data class GeneratedQuizPayload(
    val questions: List<GeneratedMcqItem>
)

@JsonClass(generateAdapter = true)
data class AiPersonalizedFeedback(
    val performanceSummary: String,
    val mainStrengths: List<String>,
    val mainWeaknesses: List<String>,
    val repeatedErrorPatterns: List<String>,
    val conceptsToRevise: List<String>,
    val studyPriorities: List<String>,
    val improvementPlan: List<String>,
    val recommendedNextQuiz: String
)
