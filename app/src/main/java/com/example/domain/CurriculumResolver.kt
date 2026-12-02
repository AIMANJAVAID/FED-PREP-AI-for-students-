package com.example.domain

import com.example.data.curriculum.AcademicStream
import com.example.data.curriculum.EducationLevel
import com.example.data.curriculum.FbiseCurriculum

enum class CurriculumTrack(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    REGULAR_NEW_SCHEME(
        label = "Regular / New Session (Inclusive Scheme 2024 & Revisions)",
        shortLabel = "Regular (2026–2027 Scheme)",
        description = "Applies FBISE Inclusive Scheme of Studies 2024 and all official 2025–2026 / Nov 2026 curriculum updates applicable to your class and subject."
    ),
    REAPPEARANCE_EARLIER_SCHEME(
        label = "Reappearance / Compartment / Improvement (Earlier Scheme)",
        shortLabel = "Earlier Scheme (Reappear/Improve)",
        description = "Preserves eligibility under an earlier FBISE curriculum scheme for compartment, reappearance, or improvement candidates."
    )
}

data class CurriculumApplicability(
    val academicSession: String,
    val board: String,
    val classLevel: Int,
    val educationLevel: EducationLevel,
    val stream: AcademicStream,
    val subjectId: String,
    val subjectName: String,
    val curriculumTrack: CurriculumTrack,
    val curriculumName: String,
    val curriculumVersion: String,
    val applicableExamYear: String,
    val officialPrimaryUrls: List<String>,
    val implementationNotes: String
)

object CurriculumResolver {

    val officialPrimaryUrls: List<String> = listOf(
        FbiseCurriculum.OFFICIAL_SYLLABUS_URL,
        FbiseCurriculum.OFFICIAL_ALLPAPER_URL,
        FbiseCurriculum.OFFICIAL_CURRICULUM_MODEL_PAPER_URL,
        FbiseCurriculum.OFFICIAL_HOME_URL
    )

    fun resolve(
        academicSession: String,
        classLevel: Int,
        stream: AcademicStream,
        subjectId: String,
        subjectName: String,
        curriculumTrack: CurriculumTrack = CurriculumTrack.REGULAR_NEW_SCHEME
    ): CurriculumApplicability {
        val normalizedSession = academicSession.trim().ifBlank { FbiseCurriculum.DEFAULT_ACADEMIC_SESSION }
        val level = FbiseCurriculum.levelForClass(classLevel)
        val examYear = resolveExamYear(normalizedSession)

        val isSsc = classLevel == 9 || classLevel == 10
        val isRevised2026SscSubject = isSsc && subjectId.substringBefore("_") in setOf(
            "phy", "chem", "bio", "math", "cs", "eng", "urdu", "isl", "pst", "quran"
        )

        return if (curriculumTrack == CurriculumTrack.REAPPEARANCE_EARLIER_SCHEME) {
            val earlierVersion = if (isSsc) {
                "SSC-${if (classLevel == 9) "I" else "II"} Earlier Scheme Continuation ($normalizedSession)"
            } else {
                "HSSC-${if (classLevel == 11) "I" else "II"} Earlier Scheme Continuation ($normalizedSession)"
            }
            CurriculumApplicability(
                academicSession = normalizedSession,
                board = FbiseCurriculum.BOARD_ID,
                classLevel = classLevel,
                educationLevel = level,
                stream = stream,
                subjectId = subjectId,
                subjectName = subjectName,
                curriculumTrack = curriculumTrack,
                curriculumName = "FBISE Earlier Curriculum Scheme (Reappearance / Compartment / Improvement Eligibility)",
                curriculumVersion = earlierVersion,
                applicableExamYear = examYear,
                officialPrimaryUrls = officialPrimaryUrls,
                implementationNotes = "Candidate is eligible under FBISE Reappearance / Compartment / Improvement rules for an earlier scheme. Verify against official FBISE compartment/improvement notifications on fbise.edu.pk without forcing incompatible new-scheme textbook changes."
            )
        } else {
            val (cName, cVersion, notes) = when {
                classLevel == 9 && normalizedSession >= "2026-2027" -> Triple(
                    "FBISE Inclusive Scheme of Studies 2024 & Revised SSC Framework",
                    if (isRevised2026SscSubject) {
                        "SSC-I Inclusive Scheme 2024 + Nov 2026 Revision ($normalizedSession)"
                    } else {
                        "SSC-I Inclusive Scheme 2024 ($normalizedSession)"
                    },
                    "Apply FBISE Inclusive Scheme of Studies 2024 for SSC-I (Class 9) including any official SSC updates/notifications (such as 16 Nov 2026 revisions) specifically applicable to $subjectName for $examYear. Reject pre-2024 outdated syllabi."
                )
                classLevel == 10 && normalizedSession >= "2026-2027" -> Triple(
                    "FBISE Inclusive Scheme of Studies 2024 & SSC-II Revised Syllabus",
                    if (isRevised2026SscSubject) {
                        "SSC-II Inclusive Scheme 2024 + 2026–2027 SSC Update"
                    } else {
                        "SSC-II Inclusive Scheme 2024 ($normalizedSession)"
                    },
                    "Apply FBISE Inclusive Scheme of Studies 2024 rollout for SSC-II (Class 10) and verify whether 16 Nov 2026 or 2026–2027 notifications affect $subjectName for $examYear. Do not fall back to pre-2024 SSC-II syllabus."
                )
                classLevel == 11 -> Triple(
                    "FBISE National Curriculum of Pakistan (HSSC-I Revised 2024–2027)",
                    "HSSC-I Revised Curriculum ($normalizedSession)",
                    "Apply HSSC-I (Class 11) FBISE curriculum & SLO assessment framework for ${stream.label} ($subjectName) in $examYear. Do not misapply SSC-only (Classes 9–10) notifications such as 16 Nov 2026 SSC updates to HSSC-I unless an official HSSC notification exists."
                )
                else -> Triple(
                    "FBISE HSSC-II Curriculum & Assessment Framework ($normalizedSession)",
                    "HSSC-II Curriculum ($normalizedSession)",
                    "Apply official HSSC-II (Class 12) FBISE curriculum, model papers, and SLO assessment framework for ${stream.label} ($subjectName) in $examYear. Respect HSSC rollout timelines and do not misapply SSC-only updates to Class 12."
                )
            }

            CurriculumApplicability(
                academicSession = normalizedSession,
                board = FbiseCurriculum.BOARD_ID,
                classLevel = classLevel,
                educationLevel = level,
                stream = stream,
                subjectId = subjectId,
                subjectName = subjectName,
                curriculumTrack = curriculumTrack,
                curriculumName = cName,
                curriculumVersion = cVersion,
                applicableExamYear = examYear,
                officialPrimaryUrls = officialPrimaryUrls,
                implementationNotes = notes
            )
        }
    }

    fun resolveExamYear(academicSession: String): String {
        val parts = academicSession.trim().split("-", "–").mapNotNull { it.trim().toIntOrNull() }
        val endYear = parts.lastOrNull()
        return if (endYear != null) "$endYear Annual" else "2027 Annual"
    }

    fun isOfficialFbiseUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.contains("fbise.edu.pk") || lower.contains("ncc.gov.pk")
    }

    fun isCachedResearchApplicable(
        cachedSession: String,
        cachedCurriculumVersion: String,
        cachedStatus: String,
        requestedApplicability: CurriculumApplicability
    ): Boolean {
        return cachedStatus == "VERIFIED" &&
            cachedSession.equals(requestedApplicability.academicSession, ignoreCase = true) &&
            cachedCurriculumVersion.equals(requestedApplicability.curriculumVersion, ignoreCase = true)
    }

    fun parseTrack(raw: String?): CurriculumTrack {
        return raw?.let { runCatching { CurriculumTrack.valueOf(it) }.getOrNull() }
            ?: CurriculumTrack.REGULAR_NEW_SCHEME
    }
}
