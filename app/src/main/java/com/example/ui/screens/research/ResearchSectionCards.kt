package com.example.ui.screens.research

import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.ResearchSessionEntity
import com.example.ui.components.StatusPill
import com.example.ui.components.sourceClassificationColor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SubtlePurple

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResearchStudyContent(
    session: ResearchSessionEntity,
    parsed: ParsedResearchSections,
    onToggleBookmark: (String) -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Syllabus Version Verification Banner
        val statusColor = when (session.verificationStatus) {
            "VERIFIED" -> EmeraldSuccess
            "PARTIAL" -> AmberWarning
            else -> CoralError
        }
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.12f)),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (session.verificationStatus in listOf("OUTSIDE_SYLLABUS", "UNVERIFIED", "FAILED")) {
                            Icons.Filled.Warning
                        } else {
                            Icons.Filled.Verified
                        },
                        contentDescription = null,
                        tint = statusColor
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Syllabus Version Verification • ${session.verificationStatus.replace("_", " ")}",
                            style = MaterialTheme.typography.labelLarge,
                            color = statusColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = session.verificationSummary.ifBlank {
                                "Aligned with ${session.board} Class ${session.classLevel} ${session.subjectName} (${session.academicSession})."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                HorizontalDivider(color = statusColor.copy(alpha = 0.25f))

                Text(
                    text = "${session.board} • Class ${session.classLevel} • ${session.subjectName} • Session ${session.academicSession}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SkyBlue
                )
                if (session.curriculumName.isNotBlank() || session.curriculumVersion.isNotBlank()) {
                    Text(
                        text = buildString {
                            if (session.curriculumName.isNotBlank()) append("Curriculum: ${session.curriculumName}")
                            if (session.curriculumVersion.isNotBlank()) {
                                if (isNotEmpty()) append("\n")
                                append("Version: ${session.curriculumVersion}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = listOfNotNull(
                        session.applicableExamYear.takeIf { it.isNotBlank() }?.let { "Exam Year: $it" },
                        session.sourcePublicationDate.takeIf { it.isNotBlank() }?.let { "Source Date: $it" },
                        session.verificationDate.takeIf { it.isNotBlank() }?.let { "Verified: $it" }
                    ).joinToString(" • ").ifBlank { "Session ID: ${session.researchSessionId}" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (session.officialSourceUrl.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(session.officialSourceUrl)))
                                }
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open official FBISE source",
                            tint = SkyBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Official Source: ${session.officialSourceUrl}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyBlue
                        )
                    }
                }
            }
        }

        // 1. Topic Overview
        CollapsibleResearchCard(
            sectionKey = "overview",
            title = "1. Topic Overview",
            isBookmarked = "overview" in parsed.bookmarkedKeys,
            initiallyExpanded = true,
            onToggleBookmark = onToggleBookmark
        ) {
            Text(
                text = session.topicOverview,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // 2. Important Definitions
        if (parsed.definitions.isNotEmpty()) {
            CollapsibleResearchCard(
                sectionKey = "definitions",
                title = "2. Important Definitions (${parsed.definitions.size})",
                isBookmarked = "definitions" in parsed.bookmarkedKeys,
                initiallyExpanded = true,
                onToggleBookmark = onToggleBookmark
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    parsed.definitions.forEach { def ->
                        Column {
                            Text(
                                text = def.term,
                                style = MaterialTheme.typography.titleSmall,
                                color = SkyBlue
                            )
                            Text(
                                text = def.definition,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 3. Key Concepts
        if (parsed.keyConcepts.isNotEmpty()) {
            CollapsibleResearchCard(
                sectionKey = "concepts",
                title = "3. Key Concepts (${parsed.keyConcepts.size})",
                isBookmarked = "concepts" in parsed.bookmarkedKeys,
                initiallyExpanded = true,
                onToggleBookmark = onToggleBookmark
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    parsed.keyConcepts.forEach { c ->
                        Column {
                            Text(c.title, style = MaterialTheme.typography.titleSmall, color = SkyBlue)
                            Text(c.explanation, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // 4. Important Points
        if (parsed.importantPoints.isNotEmpty()) {
            CollapsibleBulletCard(
                sectionKey = "important_points",
                title = "4. Important Points",
                items = parsed.importantPoints,
                isBookmarked = "important_points" in parsed.bookmarkedKeys,
                onToggleBookmark = onToggleBookmark
            )
        }

        // 5. Formulas and Equations
        if (parsed.formulas.isNotEmpty()) {
            CollapsibleResearchCard(
                sectionKey = "formulas",
                title = "5. Formulas & Equations",
                isBookmarked = "formulas" in parsed.bookmarkedKeys,
                onToggleBookmark = onToggleBookmark
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    parsed.formulas.forEach { f ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerLowest,
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Text(f.name, style = MaterialTheme.typography.labelLarge, color = SkyBlue)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = f.expression,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (f.variablesAndUnits.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = f.variablesAndUnits,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Diagrams & Visual Explanations
        if (parsed.diagrams.isNotEmpty()) {
            CollapsibleResearchCard(
                sectionKey = "diagrams",
                title = "6. Diagrams & Visual Explanations",
                isBookmarked = "diagrams" in parsed.bookmarkedKeys,
                onToggleBookmark = onToggleBookmark
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    parsed.diagrams.forEach { d ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerLowest,
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(d.title, style = MaterialTheme.typography.titleSmall, color = SubtlePurple)
                            if (d.visualRepresentation.isNotBlank()) {
                                Text(
                                    text = d.visualRepresentation,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = SkyBlue
                                )
                            }
                            Text(d.explanation, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // 7. Processes & Mechanisms
        if (parsed.processes.isNotEmpty()) {
            CollapsibleResearchCard(
                sectionKey = "processes",
                title = "7. Processes & Mechanisms",
                isBookmarked = "processes" in parsed.bookmarkedKeys,
                onToggleBookmark = onToggleBookmark
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    parsed.processes.forEachIndexed { idx, p ->
                        Column {
                            Text("${idx + 1}. ${p.title}", style = MaterialTheme.typography.titleSmall, color = SkyBlue)
                            Text(p.explanation, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // 8. Differences & Comparisons
        if (parsed.comparisons.isNotEmpty()) {
            CollapsibleResearchCard(
                sectionKey = "comparisons",
                title = "8. Differences & Comparisons",
                isBookmarked = "comparisons" in parsed.bookmarkedKeys,
                onToggleBookmark = onToggleBookmark
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    parsed.comparisons.forEach { comp ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerLowest,
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(comp.aspect, style = MaterialTheme.typography.labelLarge, color = SkyBlue)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(comp.leftLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(comp.leftValue, style = MaterialTheme.typography.bodySmall)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(comp.rightLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(comp.rightValue, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 9. Important Facts
        if (parsed.importantFacts.isNotEmpty()) {
            CollapsibleBulletCard(
                sectionKey = "facts",
                title = "9. Important Facts",
                items = parsed.importantFacts,
                isBookmarked = "facts" in parsed.bookmarkedKeys,
                onToggleBookmark = onToggleBookmark
            )
        }

        // 10. Common Student Misconceptions
        if (parsed.misconceptions.isNotEmpty()) {
            CollapsibleBulletCard(
                sectionKey = "misconceptions",
                title = "10. Common Student Misconceptions",
                items = parsed.misconceptions,
                isBookmarked = "misconceptions" in parsed.bookmarkedKeys,
                onToggleBookmark = onToggleBookmark
            )
        }

        // 11. Exam-Relevant Points
        if (parsed.examRelevantPoints.isNotEmpty()) {
            CollapsibleBulletCard(
                sectionKey = "exam_points",
                title = "11. FBISE Exam-Relevant Points",
                items = parsed.examRelevantPoints,
                isBookmarked = "exam_points" in parsed.bookmarkedKeys,
                onToggleBookmark = onToggleBookmark
            )
        }

        // 12. Learning Outcomes
        if (parsed.learningOutcomes.isNotEmpty()) {
            CollapsibleBulletCard(
                sectionKey = "learning_outcomes",
                title = "12. FBISE Learning Outcomes (SLOs)",
                items = parsed.learningOutcomes,
                isBookmarked = "learning_outcomes" in parsed.bookmarkedKeys,
                onToggleBookmark = onToggleBookmark
            )
        }

        // 13. Source References & Grounding Attribution
        CollapsibleResearchCard(
            sectionKey = "sources",
            title = "13. Source References & Grounding",
            isBookmarked = "sources" in parsed.bookmarkedKeys,
            initiallyExpanded = true,
            onToggleBookmark = onToggleBookmark
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (parsed.searchQueries.isNotEmpty()) {
                    Text("Search Queries Used", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        parsed.searchQueries.forEach { q ->
                            StatusPill(text = q, containerColor = SkyBlue, contentColor = SkyBlue)
                        }
                    }
                }

                if (parsed.sources.isEmpty()) {
                    Text(
                        text = if (session.isFromUpload) {
                            "Generated directly from student-uploaded textbook/notes material."
                        } else {
                            "No external web URLs were returned in search grounding metadata."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    parsed.sources.forEach { src ->
                        val color = sourceClassificationColor(src.classification)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src.url)))
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                StatusPill(text = src.classification, containerColor = color, contentColor = color)
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open source link",
                                    tint = SkyBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(src.title, style = MaterialTheme.typography.titleSmall, color = SkyBlue)
                            if (src.relevanceNote.isNotBlank()) {
                                Text(src.relevanceNote, style = MaterialTheme.typography.bodySmall)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }

                if (session.searchEntryPointHtml.isNotBlank()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = false
                                    isVerticalScrollBarEnabled = false
                                    isHorizontalScrollBarEnabled = false
                                    isNestedScrollingEnabled = false
                                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                }
                            },
                            update = { wv ->
                                wv.loadDataWithBaseURL(
                                    null,
                                    session.searchEntryPointHtml,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsibleBulletCard(
    sectionKey: String,
    title: String,
    items: List<String>,
    isBookmarked: Boolean,
    onToggleBookmark: (String) -> Unit
) {
    CollapsibleResearchCard(
        sectionKey = sectionKey,
        title = title,
        isBookmarked = isBookmarked,
        onToggleBookmark = onToggleBookmark
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEach { item ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("•", color = SkyBlue, fontWeight = FontWeight.Bold)
                    Text(item, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun CollapsibleResearchCard(
    sectionKey: String,
    title: String,
    isBookmarked: Boolean,
    initiallyExpanded: Boolean = false,
    onToggleBookmark: (String) -> Unit,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onToggleBookmark(sectionKey) }) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark section",
                        tint = if (isBookmarked) SkyBlue else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                    content()
                }
            }
        }
    }
}
