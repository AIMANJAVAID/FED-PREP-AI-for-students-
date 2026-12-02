package com.example.ui.screens.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.curriculum.AcademicStream
import com.example.data.curriculum.EducationLevel
import com.example.data.curriculum.FbiseCurriculum
import com.example.domain.CurriculumTrack
import com.example.ui.components.StatusPill
import com.example.ui.screens.main.OnboardingSubmissionState
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SkyBlue
import kotlinx.coroutines.launch

data class OnboardingValidationResult(
    val nameError: String? = null,
    val levelError: String? = null,
    val classError: String? = null,
    val boardError: String? = null,
    val sessionError: String? = null
) {
    val isValid: Boolean
        get() = nameError == null && levelError == null && classError == null &&
            boardError == null && sessionError == null
}

object OnboardingValidator {
    fun validate(
        name: String,
        level: EducationLevel?,
        classLevel: Int?,
        board: String,
        academicSession: String
    ): OnboardingValidationResult {
        val trimmedName = name.trim()
        val nErr = when {
            trimmedName.isEmpty() -> "Student name is required."
            trimmedName.length < 2 -> "Please enter at least 2 characters."
            else -> null
        }
        val lErr = if (level == null) "Please select an education level." else null
        val validClasses = level?.let { FbiseCurriculum.classesForLevel(it) }.orEmpty()
        val cErr = if (level == null || classLevel == null || classLevel !in validClasses) {
            val hint = if (validClasses.isNotEmpty()) validClasses.joinToString(" or ") else "9–12"
            "Please select a valid class ($hint)."
        } else null
        val bErr = if (board.isBlank() || board != FbiseCurriculum.BOARD_ID) {
            "Please select your board (FBISE)."
        } else null
        val sErr = if (academicSession.isBlank()) {
            "Please select an academic session."
        } else null

        return OnboardingValidationResult(
            nameError = nErr,
            levelError = lErr,
            classError = cErr,
            boardError = bErr,
            sessionError = sErr
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialName: String = "",
    submissionState: OnboardingSubmissionState = OnboardingSubmissionState.Idle,
    onClearError: () -> Unit = {},
    onComplete: (
        name: String,
        classLevel: Int,
        stream: AcademicStream,
        academicSession: String,
        preferredLanguage: String,
        board: String,
        curriculumTrack: CurriculumTrack,
        selectedSubjectIds: List<String>
    ) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var selectedLevelName by rememberSaveable { mutableStateOf(EducationLevel.MATRIC.name) }
    var selectedClass by rememberSaveable { mutableIntStateOf(9) }
    var selectedStreamName by rememberSaveable { mutableStateOf(AcademicStream.MATRIC_BIO.name) }
    var selectedBoard by rememberSaveable { mutableStateOf(FbiseCurriculum.BOARD_ID) }
    var selectedSession by rememberSaveable { mutableStateOf(FbiseCurriculum.DEFAULT_ACADEMIC_SESSION) }
    var selectedLanguage by rememberSaveable { mutableStateOf(FbiseCurriculum.supportedLanguages.first()) }
    var selectedTrackName by rememberSaveable { mutableStateOf(CurriculumTrack.REGULAR_NEW_SCHEME.name) }

    val selectedLevel = runCatching { EducationLevel.valueOf(selectedLevelName) }.getOrNull()
    val selectedStream = runCatching { AcademicStream.valueOf(selectedStreamName) }.getOrDefault(AcademicStream.MATRIC_BIO)
    val selectedTrack = runCatching { CurriculumTrack.valueOf(selectedTrackName) }.getOrDefault(CurriculumTrack.REGULAR_NEW_SCHEME)
    val availableClasses = selectedLevel?.let { FbiseCurriculum.classesForLevel(it) } ?: listOf(9, 10)
    val availableStreams = FbiseCurriculum.streamsForClass(selectedClass)
    val streamSubjects = remember(selectedClass, selectedStream) {
        FbiseCurriculum.subjectsFor(selectedClass, selectedStream)
    }
    var selectedSubjectIds by rememberSaveable { mutableStateOf(streamSubjects.map { it.id }) }

    LaunchedEffect(selectedClass, selectedStream) {
        val validIds = streamSubjects.map { it.id }
        if (selectedSubjectIds.none { it in validIds }) {
            selectedSubjectIds = validIds
        }
    }

    var nameError by remember { mutableStateOf<String?>(null) }
    var levelError by remember { mutableStateOf<String?>(null) }
    var classError by remember { mutableStateOf<String?>(null) }
    var boardError by remember { mutableStateOf<String?>(null) }
    var sessionError by remember { mutableStateOf<String?>(null) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val isSaving = submissionState is OnboardingSubmissionState.Saving
    val isSuccess = submissionState is OnboardingSubmissionState.Success
    val isError = submissionState is OnboardingSubmissionState.Error

    fun validateAndSubmit() {
        if (isSaving || isSuccess) return
        focusManager.clearFocus()
        onClearError()

        val validation = OnboardingValidator.validate(
            name = name,
            level = selectedLevel,
            classLevel = selectedClass,
            board = selectedBoard,
            academicSession = selectedSession
        )

        nameError = validation.nameError
        levelError = validation.levelError
        classError = validation.classError
        boardError = validation.boardError
        sessionError = validation.sessionError

        if (!validation.isValid) {
            scope.launch {
                scrollState.animateScrollTo(0)
            }
            return
        }

        val finalSubjects = selectedSubjectIds.filter { id -> streamSubjects.any { it.id == id } }
            .ifEmpty { streamSubjects.map { it.id } }

        onComplete(
            name.trim(),
            selectedClass,
            selectedStream,
            selectedSession,
            selectedLanguage,
            selectedBoard,
            selectedTrack,
            finalSubjects
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(MaterialTheme.shapes.large)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_onboarding_hero),
                        contentDescription = "FedPrep AI study illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.School,
                        contentDescription = null,
                        tint = SkyBlue,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "Student Registration",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Text(
                    text = "Set up your Federal Board (FBISE) academic profile once so research notes, MCQs, and analytics stay aligned with your 2026–2027 syllabus.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                StatusPill(
                    text = "Board: FBISE Islamabad • Session $selectedSession",
                    containerColor = SkyBlue,
                    contentColor = SkyBlue
                )

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                name = it
                                if (it.trim().length >= 2) nameError = null
                                onClearError()
                            },
                            label = { Text("Student Name *") },
                            placeholder = { Text("Enter your full name") },
                            isError = nameError != null,
                            supportingText = nameError?.let { err ->
                                { Text(err, color = CoralError) }
                            },
                            singleLine = true,
                            enabled = !isSaving && !isSuccess,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_name_input")
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Education Level *", style = MaterialTheme.typography.titleSmall)
                                levelError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = CoralError) }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EducationLevel.entries.forEach { level ->
                                    FilterChip(
                                        selected = selectedLevel == level,
                                        enabled = !isSaving && !isSuccess,
                                        onClick = {
                                            selectedLevelName = level.name
                                            levelError = null
                                            val firstClass = FbiseCurriculum.classesForLevel(level).first()
                                            selectedClass = firstClass
                                            classError = null
                                            val nextStream = FbiseCurriculum.streamsForClass(firstClass).first()
                                            selectedStreamName = nextStream.name
                                            selectedSubjectIds = FbiseCurriculum.subjectsFor(firstClass, nextStream).map { it.id }
                                            onClearError()
                                        },
                                        label = { Text(level.label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("onboarding_level_${level.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Class *", style = MaterialTheme.typography.titleSmall)
                                classError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = CoralError) }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                availableClasses.forEach { cls ->
                                    FilterChip(
                                        selected = selectedClass == cls,
                                        enabled = !isSaving && !isSuccess,
                                        onClick = {
                                            selectedClass = cls
                                            classError = null
                                            val nextStream = if (selectedStream.level != FbiseCurriculum.levelForClass(cls)) {
                                                FbiseCurriculum.streamsForClass(cls).first()
                                            } else selectedStream
                                            selectedStreamName = nextStream.name
                                            selectedSubjectIds = FbiseCurriculum.subjectsFor(cls, nextStream).map { it.id }
                                            onClearError()
                                        },
                                        label = { Text("Class $cls") },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("onboarding_class_$cls")
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Board *", style = MaterialTheme.typography.titleSmall)
                                boardError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = CoralError) }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = selectedBoard == FbiseCurriculum.BOARD_ID,
                                    enabled = !isSaving && !isSuccess,
                                    onClick = {
                                        selectedBoard = FbiseCurriculum.BOARD_ID
                                        boardError = null
                                        onClearError()
                                    },
                                    label = { Text(FbiseCurriculum.BOARD_NAME) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("onboarding_board_fbise")
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Subject Group / Stream", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableStreams.forEach { stream ->
                                    FilterChip(
                                        selected = selectedStream == stream,
                                        enabled = !isSaving && !isSuccess,
                                        onClick = {
                                            selectedStreamName = stream.name
                                            selectedSubjectIds = FbiseCurriculum.subjectsFor(selectedClass, stream).map { it.id }
                                            onClearError()
                                        },
                                        label = { Text(stream.label) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Academic Session *", style = MaterialTheme.typography.titleSmall)
                                sessionError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = CoralError) }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FbiseCurriculum.academicSessions.forEach { session ->
                                    FilterChip(
                                        selected = selectedSession == session,
                                        enabled = !isSaving && !isSuccess,
                                        onClick = {
                                            selectedSession = session
                                            sessionError = null
                                            onClearError()
                                        },
                                        label = { Text(session) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("onboarding_session_$session")
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Curriculum Applicability Track", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CurriculumTrack.entries.forEach { track ->
                                    FilterChip(
                                        selected = selectedTrack == track,
                                        enabled = !isSaving && !isSuccess,
                                        onClick = { selectedTrackName = track.name },
                                        label = { Text(track.shortLabel) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            Text(
                                text = selectedTrack.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Preferred Study Language", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FbiseCurriculum.supportedLanguages.forEach { lang ->
                                    FilterChip(
                                        selected = selectedLanguage == lang,
                                        enabled = !isSaving && !isSuccess,
                                        onClick = { selectedLanguage = lang },
                                        label = { Text(lang) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (isError) {
                    val errorMsg = (submissionState as OnboardingSubmissionState.Error).message
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = CoralError.copy(alpha = 0.14f)),
                        border = BorderStroke(1.dp, CoralError.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = CoralError)
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CoralError
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = SkyBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Saved locally on your device and synced to your Google account for cross-device recovery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val buttonLabel = when (submissionState) {
                    OnboardingSubmissionState.Idle -> "Complete Registration & Continue"
                    OnboardingSubmissionState.Saving -> "Saving Your Information..."
                    is OnboardingSubmissionState.Success -> "Registration Completed"
                    is OnboardingSubmissionState.Error -> "Unable to Save. Please Try Again"
                }

                val buttonColors = when (submissionState) {
                    is OnboardingSubmissionState.Success -> ButtonDefaults.buttonColors(
                        containerColor = EmeraldSuccess,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                    is OnboardingSubmissionState.Error -> ButtonDefaults.buttonColors(
                        containerColor = CoralError,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                    else -> ButtonDefaults.buttonColors()
                }

                Button(
                    onClick = { validateAndSubmit() },
                    enabled = !isSaving && !isSuccess,
                    colors = buttonColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("onboarding_continue_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    when (submissionState) {
                        OnboardingSubmissionState.Saving -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = buttonLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        is OnboardingSubmissionState.Success -> {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = buttonLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        else -> {
                            Text(
                                text = buttonLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
