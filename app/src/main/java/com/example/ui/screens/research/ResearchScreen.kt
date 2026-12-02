package com.example.ui.screens.research

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.SkeletonShimmerCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SkyBlue
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ResearchScreen(
    uiState: ResearchUiState,
    viewModel: ResearchViewModel,
    initialTab: Int = 0,
    onGenerateMcqsFromResearch: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    var customTopicDraft by rememberSaveable { mutableStateOf("") }
    var savedBookmarkFeedback by remember { mutableStateOf(false) }

    val studyListState = rememberLazyListState()
    val historyListState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.researchFromImageUri(context, uri)
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.researchFromDocumentUri(context, uri)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Topic Research") },
                    icon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    modifier = Modifier.testTag("research_tab_study")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Research History (${uiState.historySessions.size})") },
                    icon = { Icon(Icons.Filled.History, contentDescription = null) },
                    modifier = Modifier.testTag("research_tab_history")
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    state = studyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Context Picker Card
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "FBISE Class ${uiState.profile?.classLevel ?: 9} Syllabus Selector",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    StatusPill(
                                        text = uiState.profile?.academicSession ?: "2026-2027",
                                        containerColor = SkyBlue,
                                        contentColor = SkyBlue
                                    )
                                }

                                Text("Select Subject", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(uiState.subjects, key = { it.id }) { subject ->
                                        FilterChip(
                                            selected = uiState.selectedSubject?.id == subject.id,
                                            onClick = { viewModel.selectSubject(subject) },
                                            label = { Text(subject.name) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }

                                val chapters = uiState.selectedSubject?.chapters.orEmpty()
                                Text("Select Chapter", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(chapters, key = { it.id }) { ch ->
                                        FilterChip(
                                            selected = uiState.selectedChapter?.id == ch.id,
                                            onClick = { viewModel.selectChapter(ch) },
                                            label = { Text("Ch ${ch.number}: ${ch.title}") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }

                                val topics = uiState.selectedChapter?.topics.orEmpty()
                                Text("Select Topic", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    topics.forEach { topic ->
                                        FilterChip(
                                            selected = uiState.selectedTopicName.equals(topic.title, ignoreCase = true),
                                            onClick = {
                                                customTopicDraft = ""
                                                viewModel.selectTopic(topic.id, topic.title)
                                            },
                                            label = { Text(topic.title) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = customTopicDraft,
                                    onValueChange = {
                                        customTopicDraft = it
                                        viewModel.setCustomTopic(it)
                                    },
                                    label = { Text("Or enter custom FBISE topic") },
                                    placeholder = { Text("e.g., Bohr's Atomic Model Postulates") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("research_custom_topic_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            viewModel.startGroundedResearch(forceRefresh = uiState.activeSession != null)
                                        },
                                        enabled = uiState.operationState !is ResearchOperationState.Loading,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag("research_start_button")
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.activeSession == null) Icons.Filled.AutoAwesome else Icons.Filled.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (uiState.activeSession == null) "Start Research" else "Regenerate Research")
                                    }
                                    OutlinedButton(
                                        onClick = { selectedTab = 1 },
                                        modifier = Modifier.height(50.dp).testTag("research_open_history_button")
                                    ) {
                                        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("History")
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            imagePicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = uiState.operationState !is ResearchOperationState.Loading,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("research_upload_image_button")
                                    ) {
                                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Textbook Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            documentPicker.launch(arrayOf("application/pdf", "text/plain"))
                                        },
                                        enabled = uiState.operationState !is ResearchOperationState.Loading,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("research_upload_pdf_button")
                                    ) {
                                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Upload PDF/Notes", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    // Loading Skeleton (keeps scrolling smooth)
                    if (uiState.operationState is ResearchOperationState.Loading) {
                        item {
                            SkeletonShimmerCard(lines = 5)
                            Spacer(modifier = Modifier.height(8.dp))
                            SkeletonShimmerCard(lines = 4)
                        }
                    }

                    // Honest Error Banner with Upload Fallback
                    if (uiState.operationState is ResearchOperationState.Error) {
                        val err = uiState.operationState
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = CoralError.copy(alpha = 0.14f)),
                                border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.Warning, contentDescription = null, tint = CoralError)
                                        Text("Verification Failed — Syllabus Not Confirmed", style = MaterialTheme.typography.titleSmall, color = CoralError)
                                    }
                                    Text(err.message, style = MaterialTheme.typography.bodyMedium)
                                    if (err.showUploadFallback) {
                                        Text(
                                            text = "No fake citations were generated. Use 'Textbook Photo' or 'Upload PDF/Notes' above to analyze your own FBISE material.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Active Research Actions + Generate MCQs Gate
                    val active = uiState.activeSession
                    val isValidated = active != null && active.verificationStatus in listOf("VERIFIED", "PARTIAL")

                    if (active == null && uiState.operationState !is ResearchOperationState.Loading) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Generate MCQs is locked until you research & validate this topic.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = {},
                                        enabled = false,
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("generate_mcqs_disabled_button")
                                    ) {
                                        Icon(Icons.Filled.Quiz, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Generate MCQs From This Research")
                                    }
                                }
                            }
                        }
                    }

                    if (active != null && uiState.operationState !is ResearchOperationState.Loading) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onGenerateMcqsFromResearch(active.researchSessionId) },
                                    enabled = isValidated,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("generate_mcqs_from_research_button")
                                ) {
                                    Icon(Icons.Filled.Quiz, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (isValidated) "Generate MCQs From This Research"
                                        else "Outside Syllabus — MCQ Generation Locked"
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.toggleBookmark("overview")
                                            savedBookmarkFeedback = true
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("research_save_button")
                                    ) {
                                        Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (savedBookmarkFeedback) "Saved!" else "Save Notes")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                // Scroll smoothly down to Source References card
                                                studyListState.animateScrollToItem(3)
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("research_view_sources_button")
                                    ) {
                                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("View Sources")
                                    }
                                }
                            }
                        }

                        item {
                            ResearchStudyContent(
                                session = active,
                                parsed = uiState.parsedSections,
                                onToggleBookmark = viewModel::toggleBookmark
                            )
                        }
                    }
                }
            } else {
                // Research History Tab (Single Smooth LazyColumn)
                LazyColumn(
                    state = historyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::updateHistorySearch,
                            label = { Text("Search saved topics or chapters") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("research_history_search")
                        )
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ALL" to "All Classes", "9" to "Class 9", "10" to "Class 10", "11" to "Class 11", "12" to "Class 12")
                                .forEach { (key, label) ->
                                    item(key = "cls_$key") {
                                        FilterChip(
                                            selected = uiState.historyClassFilter == key,
                                            onClick = { viewModel.updateHistoryClassFilter(key) },
                                            label = { Text(label) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = uiState.filterSubjectId == "ALL",
                                    onClick = { viewModel.updateHistorySubjectFilter("ALL") },
                                    label = { Text("All Subjects") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                            items(uiState.subjects, key = { it.id }) { s ->
                                FilterChip(
                                    selected = uiState.filterSubjectId == s.id,
                                    onClick = { viewModel.updateHistorySubjectFilter(s.id) },
                                    label = { Text(s.name) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    if (uiState.historySessions.isEmpty()) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Text(
                                    text = "No saved research sessions match your filter yet. Research a topic to build your FBISE revision library.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(uiState.historySessions, key = { it.researchSessionId }) { session ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.openSessionById(session.researchSessionId)
                                        selectedTab = 0
                                    },
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = session.topicName,
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusPill(
                                            text = session.verificationStatus,
                                            containerColor = if (session.verificationStatus == "VERIFIED") EmeraldSuccess else AmberWarning,
                                            contentColor = if (session.verificationStatus == "VERIFIED") EmeraldSuccess else AmberWarning
                                        )
                                    }
                                    Text(
                                        text = "Class ${session.classLevel} • ${session.academicSession} • ${session.subjectName} • ${session.chapterName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (session.curriculumVersion.isNotBlank()) {
                                        Text(
                                            text = session.curriculumVersion,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SkyBlue
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = formatTimestamp(session.updatedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (session.verificationStatus in listOf("VERIFIED", "PARTIAL")) {
                                            OutlinedButton(
                                                onClick = { onGenerateMcqsFromResearch(session.researchSessionId) },
                                                modifier = Modifier.heightIn(min = 44.dp)
                                            ) {
                                                Text("Generate MCQs")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
