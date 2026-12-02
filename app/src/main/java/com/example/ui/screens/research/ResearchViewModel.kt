package com.example.ui.screens.research

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.ComparisonItem
import com.example.data.ai.ConceptItem
import com.example.data.ai.DefinitionItem
import com.example.data.ai.DiagramVisualItem
import com.example.data.ai.FormulaItem
import com.example.data.ai.SourceReferenceItem
import com.example.data.curriculum.AcademicStream
import com.example.data.curriculum.CurriculumChapter
import com.example.data.curriculum.CurriculumSubject
import com.example.data.curriculum.FbiseCurriculum
import com.example.data.local.ActiveAcademicContext
import com.example.data.local.ResearchSessionEntity
import com.example.data.local.StudentProfileEntity
import com.example.data.repository.StudyRepository
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ResearchOperationState {
    data object Idle : ResearchOperationState
    data object Loading : ResearchOperationState
    data class Error(val message: String, val showUploadFallback: Boolean = true) : ResearchOperationState
}

data class ParsedResearchSections(
    val definitions: List<DefinitionItem> = emptyList(),
    val keyConcepts: List<ConceptItem> = emptyList(),
    val importantPoints: List<String> = emptyList(),
    val formulas: List<FormulaItem> = emptyList(),
    val diagrams: List<DiagramVisualItem> = emptyList(),
    val processes: List<ConceptItem> = emptyList(),
    val comparisons: List<ComparisonItem> = emptyList(),
    val importantFacts: List<String> = emptyList(),
    val misconceptions: List<String> = emptyList(),
    val examRelevantPoints: List<String> = emptyList(),
    val learningOutcomes: List<String> = emptyList(),
    val sources: List<SourceReferenceItem> = emptyList(),
    val searchQueries: List<String> = emptyList(),
    val bookmarkedKeys: Set<String> = emptySet()
)

data class ResearchUiState(
    val profile: StudentProfileEntity? = null,
    val subjects: List<CurriculumSubject> = emptyList(),
    val selectedSubject: CurriculumSubject? = null,
    val selectedChapter: CurriculumChapter? = null,
    val selectedTopicId: String = "",
    val selectedTopicName: String = "",
    val activeSession: ResearchSessionEntity? = null,
    val parsedSections: ParsedResearchSections = ParsedResearchSections(),
    val historySessions: List<ResearchSessionEntity> = emptyList(),
    val operationState: ResearchOperationState = ResearchOperationState.Idle,
    val searchQuery: String = "",
    val filterSubjectId: String = "ALL",
    val historyClassFilter: String = "ALL"
)

class ResearchViewModel(
    private val repository: StudyRepository
) : ViewModel() {

    private val operationState = MutableStateFlow<ResearchOperationState>(ResearchOperationState.Idle)
    private val currentSessionId = MutableStateFlow<String?>(null)
    private val customTopicOverride = MutableStateFlow<String?>(null)
    private val historySearch = MutableStateFlow("")
    private val historySubjectFilter = MutableStateFlow("ALL")
    private val historyClassFilter = MutableStateFlow("ALL")

    private val moshi = repository.aiService.moshi
    private val stringListAdapter = moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
    )
    private val defAdapter = moshi.adapter<List<DefinitionItem>>(
        Types.newParameterizedType(List::class.java, DefinitionItem::class.java)
    )
    private val conceptAdapter = moshi.adapter<List<ConceptItem>>(
        Types.newParameterizedType(List::class.java, ConceptItem::class.java)
    )
    private val formulaAdapter = moshi.adapter<List<FormulaItem>>(
        Types.newParameterizedType(List::class.java, FormulaItem::class.java)
    )
    private val diagramAdapter = moshi.adapter<List<DiagramVisualItem>>(
        Types.newParameterizedType(List::class.java, DiagramVisualItem::class.java)
    )
    private val compAdapter = moshi.adapter<List<ComparisonItem>>(
        Types.newParameterizedType(List::class.java, ComparisonItem::class.java)
    )
    private val sourceAdapter = moshi.adapter<List<SourceReferenceItem>>(
        Types.newParameterizedType(List::class.java, SourceReferenceItem::class.java)
    )

    val uiState: StateFlow<ResearchUiState> = combine(
        repository.studentProfile,
        repository.activeContext,
        repository.allResearchSessions,
        operationState,
        currentSessionId,
        customTopicOverride,
        historySearch,
        historySubjectFilter,
        historyClassFilter
    ) { values ->
        val profile = values[0] as StudentProfileEntity?
        val ctx = values[1] as ActiveAcademicContext
        val allSessions = (values[2] as List<*>).filterIsInstance<ResearchSessionEntity>()
        val opState = values[3] as ResearchOperationState
        val explicitSessionId = values[4] as String?
        val topicOverride = values[5] as String?
        val query = values[6] as String
        val subjFilter = values[7] as String
        val classFilter = values[8] as String

        val subjects = if (profile != null) {
            val stream = runCatching { AcademicStream.valueOf(profile.stream) }
                .getOrDefault(FbiseCurriculum.streamsForClass(profile.classLevel).first())
            val allStreamSubjects = FbiseCurriculum.subjectsFor(profile.classLevel, stream)
            val preferredIds = profile.selectedSubjectIdsCsv.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
            if (preferredIds.isNotEmpty()) {
                allStreamSubjects.filter { it.id in preferredIds }.ifEmpty { allStreamSubjects }
            } else {
                allStreamSubjects
            }
        } else emptyList()

        val selectedSubj = subjects.find { it.id == ctx.subjectId } ?: subjects.firstOrNull()
        val selectedCh = selectedSubj?.chapters?.find { it.id == ctx.chapterId }
            ?: selectedSubj?.chapters?.firstOrNull()
        val topicName = topicOverride?.takeIf { it.isNotBlank() }
            ?: ctx.topicName.takeIf { it.isNotBlank() }
            ?: selectedCh?.topics?.firstOrNull()?.title.orEmpty()
        val topicId = ctx.topicId.ifBlank { selectedCh?.topics?.firstOrNull()?.id.orEmpty() }

        val currentAcademicSession = profile?.academicSession ?: FbiseCurriculum.DEFAULT_ACADEMIC_SESSION
        val activeSession = when {
            explicitSessionId != null -> allSessions.find { it.researchSessionId == explicitSessionId }
            selectedSubj != null && selectedCh != null && topicName.isNotBlank() ->
                allSessions.find {
                    it.classLevel == (profile?.classLevel ?: 9) &&
                        it.academicSession.equals(currentAcademicSession, ignoreCase = true) &&
                        it.subjectId == selectedSubj.id &&
                        it.chapterId == selectedCh.id &&
                        it.topicName.equals(topicName.trim(), ignoreCase = true)
                }
            else -> null
        }

        val parsed = activeSession?.let { parseSections(it) } ?: ParsedResearchSections()

        val filteredHistory = allSessions.filter { s ->
            val matchesClass = classFilter == "ALL" || s.classLevel.toString() == classFilter
            val matchesSubj = subjFilter == "ALL" || s.subjectId == subjFilter
            val matchesQuery = query.isBlank() ||
                s.topicName.contains(query, ignoreCase = true) ||
                s.chapterName.contains(query, ignoreCase = true) ||
                s.subjectName.contains(query, ignoreCase = true) ||
                s.academicSession.contains(query, ignoreCase = true)
            matchesClass && matchesSubj && matchesQuery
        }

        ResearchUiState(
            profile = profile,
            subjects = subjects,
            selectedSubject = selectedSubj,
            selectedChapter = selectedCh,
            selectedTopicId = topicId,
            selectedTopicName = topicName,
            activeSession = activeSession,
            parsedSections = parsed,
            historySessions = filteredHistory,
            operationState = opState,
            searchQuery = query,
            filterSubjectId = subjFilter,
            historyClassFilter = classFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ResearchUiState()
    )

    fun selectSubject(subject: CurriculumSubject) {
        val ch = subject.chapters.firstOrNull()
        val top = ch?.topics?.firstOrNull()
        customTopicOverride.value = null
        currentSessionId.value = null
        operationState.value = ResearchOperationState.Idle
        viewModelScope.launch {
            repository.updateActiveContext(
                subjectId = subject.id,
                chapterId = ch?.id.orEmpty(),
                topicId = top?.id.orEmpty(),
                topicName = top?.title.orEmpty()
            )
        }
    }

    fun selectChapter(chapter: CurriculumChapter) {
        val subj = uiState.value.selectedSubject ?: return
        val top = chapter.topics.firstOrNull()
        customTopicOverride.value = null
        currentSessionId.value = null
        operationState.value = ResearchOperationState.Idle
        viewModelScope.launch {
            repository.updateActiveContext(
                subjectId = subj.id,
                chapterId = chapter.id,
                topicId = top?.id.orEmpty(),
                topicName = top?.title.orEmpty()
            )
        }
    }

    fun selectTopic(topicId: String, topicName: String) {
        val subj = uiState.value.selectedSubject ?: return
        val ch = uiState.value.selectedChapter ?: return
        customTopicOverride.value = null
        currentSessionId.value = null
        operationState.value = ResearchOperationState.Idle
        viewModelScope.launch {
            repository.updateActiveContext(
                subjectId = subj.id,
                chapterId = ch.id,
                topicId = topicId,
                topicName = topicName
            )
        }
    }

    fun setCustomTopic(topicName: String) {
        customTopicOverride.value = topicName
        currentSessionId.value = null
    }

    fun openSessionById(sessionId: String) {
        viewModelScope.launch {
            val session = repository.getResearchSession(sessionId) ?: return@launch
            currentSessionId.value = session.researchSessionId
            customTopicOverride.value = session.topicName
            operationState.value = ResearchOperationState.Idle
            repository.updateActiveContext(
                subjectId = session.subjectId,
                chapterId = session.chapterId,
                topicId = session.topicId,
                topicName = session.topicName
            )
        }
    }

    fun startGroundedResearch(forceRefresh: Boolean = false) {
        if (operationState.value is ResearchOperationState.Loading) return
        val state = uiState.value
        val subj = state.selectedSubject ?: return
        val ch = state.selectedChapter ?: return
        val topic = state.selectedTopicName.trim()
        if (topic.isBlank()) {
            operationState.value = ResearchOperationState.Error("Please select or enter a topic.", false)
            return
        }

        viewModelScope.launch {
            operationState.value = ResearchOperationState.Loading
            try {
                val saved = repository.performWebResearchAndSave(
                    subjectId = subj.id,
                    subjectName = subj.name,
                    chapterId = ch.id,
                    chapterName = ch.title,
                    topicId = state.selectedTopicId.ifBlank { "custom_${topic.hashCode()}" },
                    topicName = topic,
                    forceRefresh = forceRefresh
                )
                currentSessionId.value = saved.researchSessionId
                operationState.value = ResearchOperationState.Idle
            } catch (e: Exception) {
                operationState.value = ResearchOperationState.Error(
                    message = e.localizedMessage ?: "Web research failed.",
                    showUploadFallback = true
                )
            }
        }
    }

    fun researchFromImageUri(context: Context, uri: Uri) {
        if (operationState.value is ResearchOperationState.Loading) return
        val state = uiState.value
        val subj = state.selectedSubject ?: return
        val ch = state.selectedChapter ?: return
        val topic = state.selectedTopicName.ifBlank { ch.title }

        viewModelScope.launch {
            operationState.value = ResearchOperationState.Loading
            try {
                val bitmap = withContext(Dispatchers.IO) { decodeScaledBitmap(context, uri) }
                    ?: throw IllegalStateException("Could not read selected image.")
                val saved = repository.performUploadResearchAndSave(
                    subjectId = subj.id,
                    subjectName = subj.name,
                    chapterId = ch.id,
                    chapterName = ch.title,
                    topicId = state.selectedTopicId.ifBlank { "upload_${topic.hashCode()}" },
                    topicName = topic,
                    images = listOf(bitmap),
                    textExcerpt = null
                )
                currentSessionId.value = saved.researchSessionId
                operationState.value = ResearchOperationState.Idle
            } catch (e: Exception) {
                operationState.value = ResearchOperationState.Error(
                    e.localizedMessage ?: "Failed to analyze uploaded textbook page.",
                    showUploadFallback = true
                )
            }
        }
    }

    fun researchFromDocumentUri(context: Context, uri: Uri) {
        if (operationState.value is ResearchOperationState.Loading) return
        val state = uiState.value
        val subj = state.selectedSubject ?: return
        val ch = state.selectedChapter ?: return
        val topic = state.selectedTopicName.ifBlank { ch.title }

        viewModelScope.launch {
            operationState.value = ResearchOperationState.Loading
            try {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val (bitmaps, textExcerpt) = withContext(Dispatchers.IO) {
                    if (mime.contains("pdf", ignoreCase = true)) {
                        renderPdfPages(context, uri) to null
                    } else {
                        val txt = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        emptyList<Bitmap>() to txt
                    }
                }
                if (bitmaps.isEmpty() && textExcerpt.isNullOrBlank()) {
                    throw IllegalStateException("Selected document contained no readable pages or text.")
                }
                val saved = repository.performUploadResearchAndSave(
                    subjectId = subj.id,
                    subjectName = subj.name,
                    chapterId = ch.id,
                    chapterName = ch.title,
                    topicId = state.selectedTopicId.ifBlank { "doc_${topic.hashCode()}" },
                    topicName = topic,
                    images = bitmaps,
                    textExcerpt = textExcerpt
                )
                currentSessionId.value = saved.researchSessionId
                operationState.value = ResearchOperationState.Idle
            } catch (e: Exception) {
                operationState.value = ResearchOperationState.Error(
                    e.localizedMessage ?: "Failed to analyze uploaded document.",
                    showUploadFallback = true
                )
            }
        }
    }

    fun toggleBookmark(sectionKey: String) {
        val sessionId = uiState.value.activeSession?.researchSessionId ?: return
        viewModelScope.launch {
            repository.toggleBookmark(sessionId, sectionKey)
        }
    }

    fun updateHistorySearch(q: String) {
        historySearch.value = q
    }

    fun updateHistorySubjectFilter(subjectId: String) {
        historySubjectFilter.value = subjectId
    }

    fun updateHistoryClassFilter(classFilter: String) {
        historyClassFilter.value = classFilter
    }

    fun dismissError() {
        operationState.value = ResearchOperationState.Idle
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxDim / sample > 1400) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }

    private fun renderPdfPages(context: Context, uri: Uri): List<Bitmap> {
        val fd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: return emptyList()
        val result = mutableListOf<Bitmap>()
        fd.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = renderer.pageCount.coerceAtMost(3)
                for (i in 0 until count) {
                    renderer.openPage(i).use { page ->
                        val bmp = Bitmap.createBitmap(
                            page.width.coerceAtMost(1200),
                            page.height.coerceAtMost(1600),
                            Bitmap.Config.ARGB_8888
                        )
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        result.add(bmp)
                    }
                }
            }
        }
        return result
    }

    private fun parseSections(entity: ResearchSessionEntity): ParsedResearchSections {
        return ParsedResearchSections(
            definitions = runCatching { defAdapter.fromJson(entity.importantDefinitionsJson) }.getOrNull().orEmpty(),
            keyConcepts = runCatching { conceptAdapter.fromJson(entity.keyConceptsJson) }.getOrNull().orEmpty(),
            importantPoints = runCatching { stringListAdapter.fromJson(entity.importantPointsJson) }.getOrNull().orEmpty(),
            formulas = runCatching { formulaAdapter.fromJson(entity.formulasAndEquationsJson) }.getOrNull().orEmpty(),
            diagrams = runCatching { diagramAdapter.fromJson(entity.diagramsAndVisualsJson) }.getOrNull().orEmpty(),
            processes = runCatching { conceptAdapter.fromJson(entity.processesAndMechanismsJson) }.getOrNull().orEmpty(),
            comparisons = runCatching { compAdapter.fromJson(entity.differencesAndComparisonsJson) }.getOrNull().orEmpty(),
            importantFacts = runCatching { stringListAdapter.fromJson(entity.importantFactsJson) }.getOrNull().orEmpty(),
            misconceptions = runCatching { stringListAdapter.fromJson(entity.commonMisconceptionsJson) }.getOrNull().orEmpty(),
            examRelevantPoints = runCatching { stringListAdapter.fromJson(entity.examRelevantPointsJson) }.getOrNull().orEmpty(),
            learningOutcomes = runCatching { stringListAdapter.fromJson(entity.learningOutcomesJson) }.getOrNull().orEmpty(),
            sources = runCatching { sourceAdapter.fromJson(entity.sourceReferencesJson) }.getOrNull().orEmpty(),
            searchQueries = runCatching { stringListAdapter.fromJson(entity.searchQueriesJson) }.getOrNull().orEmpty(),
            bookmarkedKeys = entity.bookmarkedSectionsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        )
    }
}
