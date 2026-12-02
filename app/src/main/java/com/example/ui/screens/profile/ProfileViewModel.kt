package com.example.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.curriculum.AcademicStream
import com.example.data.curriculum.FbiseCurriculum
import com.example.data.local.StudentProfileEntity
import com.example.data.repository.StudyRepository
import com.example.domain.CurriculumTrack
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val profile: StudentProfileEntity? = null,
    val themePreference: ThemePreference = ThemePreference.DARK,
    val researchCount: Int = 0,
    val quizCount: Int = 0,
    val completedAttemptCount: Int = 0,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val savedMessage: String? = null,
    val errorMessage: String? = null,
    val syncWarning: String? = null
)

class ProfileViewModel(
    private val repository: StudyRepository
) : ViewModel() {

    private val isEditing = MutableStateFlow(false)
    private val isSaving = MutableStateFlow(false)
    private val savedMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val syncWarning = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ProfileUiState> = combine(
        repository.studentProfile,
        repository.themePreference,
        repository.allResearchSessions,
        repository.allQuizzes,
        repository.completedAttempts,
        isEditing,
        isSaving,
        savedMessage,
        errorMessage,
        syncWarning
    ) { values ->
        ProfileUiState(
            profile = values[0] as StudentProfileEntity?,
            themePreference = values[1] as ThemePreference,
            researchCount = (values[2] as List<*>).size,
            quizCount = (values[3] as List<*>).size,
            completedAttemptCount = (values[4] as List<*>).size,
            isEditing = values[5] as Boolean,
            isSaving = values[6] as Boolean,
            savedMessage = values[7] as String?,
            errorMessage = values[8] as String?,
            syncWarning = values[9] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProfileUiState()
    )

    fun enterEditMode() {
        errorMessage.value = null
        savedMessage.value = null
        isEditing.value = true
    }

    fun cancelEditMode() {
        errorMessage.value = null
        isEditing.value = false
    }

    fun updateTheme(theme: ThemePreference) {
        viewModelScope.launch {
            repository.setThemePreference(theme)
        }
    }

    fun updateProfile(
        name: String,
        classLevel: Int,
        stream: AcademicStream,
        academicSession: String,
        preferredLanguage: String,
        board: String = FbiseCurriculum.BOARD_ID,
        curriculumTrack: CurriculumTrack = CurriculumTrack.REGULAR_NEW_SCHEME,
        selectedSubjectIds: List<String> = emptyList()
    ) {
        if (isSaving.value) return
        errorMessage.value = null
        savedMessage.value = null
        syncWarning.value = null
        isSaving.value = true

        viewModelScope.launch {
            try {
                val outcome = repository.saveStudentProfile(
                    name = name,
                    classLevel = classLevel,
                    stream = stream,
                    academicSession = academicSession,
                    preferredLanguage = preferredLanguage,
                    board = board,
                    curriculumTrack = curriculumTrack,
                    selectedSubjectIds = selectedSubjectIds
                )
                isSaving.value = false
                isEditing.value = false
                syncWarning.value = outcome.syncWarning
                savedMessage.value = if (outcome.syncedToCloud) {
                    "Profile settings saved & synced for Class $classLevel ($academicSession)."
                } else {
                    "Profile settings saved on device for Class $classLevel ($academicSession)."
                }
            } catch (e: Exception) {
                isSaving.value = false
                errorMessage.value = e.localizedMessage ?: "Unable to update profile settings."
            }
        }
    }

    fun clearSavedMessage() {
        savedMessage.value = null
        syncWarning.value = null
    }

    fun clearErrorMessage() {
        errorMessage.value = null
    }
}
