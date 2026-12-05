package com.example.ui.screens.profile

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.AcademicStream
import com.example.data.curriculum.EducationLevel
import com.example.data.curriculum.FbiseCurriculum
import com.example.domain.CurriculumResolver
import com.example.domain.CurriculumTrack
import com.example.ui.components.MetricStatCard
import com.example.ui.components.StatusPill
import com.example.ui.screens.onboarding.OnboardingValidator
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SubtlePurple
import com.example.ui.theme.ThemePreference

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    userEmail: String?,
    onEnterEditMode: () -> Unit,
    onCancelEditMode: () -> Unit,
    onUpdateTheme: (ThemePreference) -> Unit,
    onSaveProfile: (
        name: String,
        classLevel: Int,
        stream: AcademicStream,
        academicSession: String,
        preferredLanguage: String,
        board: String,
        curriculumTrack: CurriculumTrack,
        selectedSubjectIds: List<String>
    ) -> Unit,
    onSignOut: () -> Unit,
    onDismissSavedMessage: () -> Unit,
    onClearError: () -> Unit
) {
    val profile = uiState.profile
    val savedStream = profile?.stream?.let { runCatching { AcademicStream.valueOf(it) }.getOrNull() }
        ?: AcademicStream.MATRIC_BIO
    val savedTrack = CurriculumResolver.parseTrack(profile?.curriculumTrack)
    val savedSubjectIds = remember(profile?.selectedSubjectIdsCsv, profile?.classLevel, profile?.stream) {
        val parsed = profile?.selectedSubjectIdsCsv
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()
        if (parsed.isNotEmpty()) parsed
        else FbiseCurriculum.subjectsFor(profile?.classLevel ?: 9, savedStream).map { it.id }
    }

    var name by remember(profile, uiState.isEditing) { mutableStateOf(profile?.name.orEmpty()) }
    var level by remember(profile, uiState.isEditing) {
        mutableStateOf(FbiseCurriculum.levelForClass(profile?.classLevel ?: 9))
    }
    var classLevel by remember(profile, uiState.isEditing) { mutableIntStateOf(profile?.classLevel ?: 9) }
    var stream by remember(profile, uiState.isEditing) { mutableStateOf(savedStream) }
    var board by remember(profile, uiState.isEditing) { mutableStateOf(profile?.board ?: FbiseCurriculum.BOARD_ID) }
    var session by remember(profile, uiState.isEditing) {
        mutableStateOf(profile?.academicSession ?: FbiseCurriculum.DEFAULT_ACADEMIC_SESSION)
    }
    var language by remember(profile, uiState.isEditing) {
        mutableStateOf(profile?.preferredLanguage ?: FbiseCurriculum.supportedLanguages.first())
    }
    var curriculumTrack by remember(profile, uiState.isEditing) { mutableStateOf(savedTrack) }
    var selectedSubjectIds by remember(profile, uiState.isEditing) { mutableStateOf(savedSubjectIds) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var classError by remember { mutableStateOf<String?>(null) }
    var sessionError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.savedMessage) {
        if (uiState.savedMessage != null) {
            kotlinx.coroutines.delay(4500)
            onDismissSavedMessage()
        }
    }

    val listState = rememberLazyListState()
    val streamSubjects = remember(classLevel, stream) { FbiseCurriculum.subjectsFor(classLevel, stream) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                val resolvedEmail = profile?.email?.takeIf { it.isNotBlank() } ?: userEmail
                val initials = (profile?.name?.trim()?.takeIf { it.isNotBlank() } ?: resolvedEmail ?: "S")
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        androidx.compose.material3.Surface(
                            modifier = Modifier.size(48.dp),
                            shape = androidx.compose.foundation.shape.CircleShape,
                            color = SkyBlue.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.6f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SkyBlue
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Profile Settings",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "Student ID: ${profile?.studentId ?: "Pending"}" +
                                    (if (!resolvedEmail.isNullOrBlank()) " • $resolvedEmail" else ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    StatusPill(
                        text = profile?.board ?: "FBISE",
                        containerColor = SkyBlue,
                        contentColor = SkyBlue
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatCard(
                        label = "Research",
                        value = "${uiState.researchCount}",
                        icon = Icons.Filled.MenuBook,
                        accentColor = SkyBlue,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Quizzes",
                        value = "${uiState.quizCount}",
                        icon = Icons.Filled.Quiz,
                        accentColor = SubtlePurple,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Completed",
                        value = "${uiState.completedAttemptCount}",
                        icon = Icons.Filled.Analytics,
                        accentColor = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (uiState.savedMessage != null) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = EmeraldSuccess.copy(alpha = 0.14f)),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSuccess)
                            Column {
                                Text(uiState.savedMessage, style = MaterialTheme.typography.bodyMedium, color = EmeraldSuccess)
                                if (!uiState.syncWarning.isNullOrBlank()) {
                                    Text(uiState.syncWarning, style = MaterialTheme.typography.bodySmall, color = AmberWarning)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = SkyBlue)
                                Text(
                                    text = if (uiState.isEditing) "Edit Academic Profile" else "Personal & Academic Details",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            if (!uiState.isEditing) {
                                OutlinedButton(
                                    onClick = onEnterEditMode,
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("profile_edit_button")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Edit Profile")
                                }
                            }
                        }

                        if (!uiState.isEditing) {
                            val currentStream = profile?.stream?.let { runCatching { AcademicStream.valueOf(it) }.getOrNull() }
                            val currentTrack = CurriculumResolver.parseTrack(profile?.curriculumTrack)
                            val enrolledNames = FbiseCurriculum.subjectsFor(
                                profile?.classLevel ?: 9,
                                currentStream ?: AcademicStream.MATRIC_BIO
                            ).filter { it.id in savedSubjectIds }
                                .joinToString(", ") { it.name }

                            ProfileDetailRow("Student Name", profile?.name ?: "—")
                            ProfileDetailRow("Education Level", profile?.educationLevel ?: "—")
                            ProfileDetailRow("Class", "Class ${profile?.classLevel ?: 9}")
                            ProfileDetailRow("Board", profile?.board ?: FbiseCurriculum.BOARD_ID)
                            ProfileDetailRow("Academic Session", profile?.academicSession ?: FbiseCurriculum.DEFAULT_ACADEMIC_SESSION)
                            ProfileDetailRow("Stream / Group", currentStream?.label ?: "—")
                            ProfileDetailRow("Curriculum Track", currentTrack.shortLabel)
                            ProfileDetailRow("Preferred Language", profile?.preferredLanguage ?: "English")
                            ProfileDetailRow("Preferred Subjects", enrolledNames.ifBlank { "All Stream Subjects" })

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.History, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Historical Protection: Changing your class or session preserves all past Class 9–12 research, quizzes, and results.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            OutlinedTextField(
                                value = name,
                                onValueChange = {
                                    name = it
                                    if (it.trim().length >= 2) nameError = null
                                    onClearError()
                                },
                                label = { Text("Student Name *") },
                                isError = nameError != null,
                                supportingText = nameError?.let { err -> { Text(err, color = CoralError) } },
                                singleLine = true,
                                enabled = !uiState.isSaving,
                                modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                            )

                            Text("Education Level *", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EducationLevel.entries.forEach { lvl ->
                                    FilterChip(
                                        selected = level == lvl,
                                        enabled = !uiState.isSaving,
                                        onClick = {
                                            level = lvl
                                            val validClasses = FbiseCurriculum.classesForLevel(lvl)
                                            if (classLevel !in validClasses) {
                                                classLevel = validClasses.first()
                                            }
                                            classError = null
                                            if (stream.level != lvl) {
                                                stream = FbiseCurriculum.streamsForClass(classLevel).first()
                                            }
                                            selectedSubjectIds = FbiseCurriculum.subjectsFor(classLevel, stream).map { it.id }
                                            onClearError()
                                        },
                                        label = { Text(lvl.label) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Class *", style = MaterialTheme.typography.titleSmall)
                                classError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = CoralError) }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FbiseCurriculum.classesForLevel(level).forEach { cls ->
                                    FilterChip(
                                        selected = classLevel == cls,
                                        enabled = !uiState.isSaving,
                                        onClick = {
                                            classLevel = cls
                                            classError = null
                                            selectedSubjectIds = FbiseCurriculum.subjectsFor(cls, stream).map { it.id }
                                            onClearError()
                                        },
                                        label = { Text("Class $cls") },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("profile_class_$cls")
                                    )
                                }
                            }

                            Text("Board *", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = board == FbiseCurriculum.BOARD_ID,
                                    enabled = !uiState.isSaving,
                                    onClick = { board = FbiseCurriculum.BOARD_ID },
                                    label = { Text(FbiseCurriculum.BOARD_NAME) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }

                            Text("Subject Group / Stream", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FbiseCurriculum.streamsForClass(classLevel).forEach { st ->
                                    FilterChip(
                                        selected = stream == st,
                                        enabled = !uiState.isSaving,
                                        onClick = {
                                            stream = st
                                            selectedSubjectIds = FbiseCurriculum.subjectsFor(classLevel, st).map { it.id }
                                        },
                                        label = { Text(st.label) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Academic Session *", style = MaterialTheme.typography.titleSmall)
                                sessionError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = CoralError) }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FbiseCurriculum.academicSessions.forEach { sess ->
                                    FilterChip(
                                        selected = session == sess,
                                        enabled = !uiState.isSaving,
                                        onClick = {
                                            session = sess
                                            sessionError = null
                                        },
                                        label = { Text(sess) },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("profile_session_$sess")
                                    )
                                }
                            }

                            Text("Curriculum Applicability Track", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CurriculumTrack.entries.forEach { tr ->
                                    FilterChip(
                                        selected = curriculumTrack == tr,
                                        enabled = !uiState.isSaving,
                                        onClick = { curriculumTrack = tr },
                                        label = { Text(tr.shortLabel) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            Text("Preferred Subjects (${selectedSubjectIds.size}/${streamSubjects.size})", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                streamSubjects.forEach { subj ->
                                    val isSelected = subj.id in selectedSubjectIds
                                    FilterChip(
                                        selected = isSelected,
                                        enabled = !uiState.isSaving,
                                        onClick = {
                                            val updated = selectedSubjectIds.toMutableList()
                                            if (isSelected && updated.size > 1) {
                                                updated.remove(subj.id)
                                            } else if (!isSelected) {
                                                updated.add(subj.id)
                                            }
                                            selectedSubjectIds = updated
                                        },
                                        label = { Text(subj.name) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            Text("Preferred Language", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FbiseCurriculum.supportedLanguages.forEach { lang ->
                                    FilterChip(
                                        selected = language == lang,
                                        enabled = !uiState.isSaving,
                                        onClick = { language = lang },
                                        label = { Text(lang) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            if (uiState.errorMessage != null) {
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = CoralError.copy(alpha = 0.14f)),
                                    border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = CoralError)
                                        Text(uiState.errorMessage, style = MaterialTheme.typography.bodySmall, color = CoralError)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onCancelEditMode,
                                    enabled = !uiState.isSaving,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("profile_cancel_button")
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cancel")
                                }
                                Button(
                                    onClick = {
                                        val validation = OnboardingValidator.validate(
                                            name = name,
                                            level = level,
                                            classLevel = classLevel,
                                            board = board,
                                            academicSession = session
                                        )
                                        nameError = validation.nameError
                                        classError = validation.classError
                                        sessionError = validation.sessionError
                                        if (validation.isValid) {
                                            onSaveProfile(
                                                name.trim(),
                                                classLevel,
                                                stream,
                                                session,
                                                language,
                                                board,
                                                curriculumTrack,
                                                selectedSubjectIds
                                            )
                                        }
                                    },
                                    enabled = !uiState.isSaving,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("profile_save_button")
                                ) {
                                    if (uiState.isSaving) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Saving...")
                                    } else {
                                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Save Changes")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = SkyBlue)
                            Text("Appearance Theme", style = MaterialTheme.typography.titleMedium)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemePreference.entries.forEach { pref ->
                                FilterChip(
                                    selected = uiState.themePreference == pref,
                                    onClick = { onUpdateTheme(pref) },
                                    label = { Text(pref.label) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("theme_chip_${pref.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.CloudDone, contentDescription = null, tint = EmeraldSuccess)
                            Text("Google Account & Recovery", style = MaterialTheme.typography.titleMedium)
                        }
                        val accountEmail = profile?.email?.takeIf { it.isNotBlank() } ?: userEmail
                        Text(
                            text = if (!accountEmail.isNullOrBlank()) {
                                "Signed in as $accountEmail. Your academic profile, research notes, quizzes, and results stay backed up to your account."
                            } else {
                                "Cloud account active."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Logging out clears local cache; signing back in with the same Google account restores your data.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_logout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CoralError)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Log Out", color = CoralError, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.58f)
        )
    }
}
