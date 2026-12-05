package com.example.ui.screens.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.curriculum.AcademicStream
import com.example.data.curriculum.FbiseCurriculum
import com.example.data.local.StudentProfileEntity
import com.example.data.repository.StudyRepository
import com.example.domain.CurriculumTrack
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface OnboardingSubmissionState {
    data object Idle : OnboardingSubmissionState
    data object Saving : OnboardingSubmissionState
    data class Success(val studentId: String) : OnboardingSubmissionState
    data class Error(val message: String) : OnboardingSubmissionState
}

data class MainAppState(
    val isLoading: Boolean = true,
    val isRestoringFromCloud: Boolean = false,
    val cloudRestoreWarning: String? = null,
    val profile: StudentProfileEntity? = null,
    val themePreference: ThemePreference = ThemePreference.DARK,
    val onboardingState: OnboardingSubmissionState = OnboardingSubmissionState.Idle,
    val holdOnboardingForSuccessConfirmation: Boolean = false
) {
    val shouldShowOnboarding: Boolean
        get() = !isLoading && !isRestoringFromCloud &&
            ((profile == null || !profile.onboardingCompleted) || holdOnboardingForSuccessConfirmation)
}

class MainViewModel(
    private val uid: String,
    private val repository: StudyRepository
) : ViewModel() {

    private val onboardingState = MutableStateFlow<OnboardingSubmissionState>(OnboardingSubmissionState.Idle)
    private val holdOnboarding = MutableStateFlow(false)
    private val restoringFromCloud = MutableStateFlow(false)
    private val cloudRestoreWarning = MutableStateFlow<String?>(null)

    init {
        if (uid.isNotBlank()) {
            runCloudRestore()
        }
    }

    fun retryCloudRestore() {
        if (uid.isBlank() || restoringFromCloud.value) return
        runCloudRestore(forceBlocking = true)
    }

    fun dismissCloudRestoreWarning() {
        cloudRestoreWarning.value = null
    }

    private fun runCloudRestore(forceBlocking: Boolean = false) {
        viewModelScope.launch {
            cloudRestoreWarning.value = null
            val localProfile = repository.getStudentProfileOnce()
            val needsBlockingRestore = forceBlocking || localProfile == null ||
                (localProfile.firebaseUid.isNotBlank() && localProfile.firebaseUid != uid)
            if (needsBlockingRestore) {
                restoringFromCloud.value = true
            }
            val result = repository.restoreFromCloudAfterLogin(uid)
            result.onFailure { err ->
                cloudRestoreWarning.value = err.localizedMessage
                    ?: "Could not sync your cloud profile right now. Check your connection and retry."
            }
            restoringFromCloud.value = false
        }
    }

    val appState: StateFlow<MainAppState> = combine(
        repository.studentProfile,
        repository.themePreference,
        onboardingState,
        holdOnboarding,
        restoringFromCloud,
        cloudRestoreWarning
    ) { values ->
        val profile = values[0] as StudentProfileEntity?
        val theme = values[1] as ThemePreference
        val submission = values[2] as OnboardingSubmissionState
        val hold = values[3] as Boolean
        val restoring = values[4] as Boolean
        val warning = values[5] as String?

        MainAppState(
            isLoading = false,
            isRestoringFromCloud = restoring,
            cloudRestoreWarning = warning,
            profile = profile,
            themePreference = theme,
            onboardingState = submission,
            holdOnboardingForSuccessConfirmation = hold
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainAppState(isLoading = true)
    )

    fun completeOnboarding(
        name: String,
        classLevel: Int,
        stream: AcademicStream,
        academicSession: String,
        preferredLanguage: String,
        board: String = FbiseCurriculum.BOARD_ID,
        curriculumTrack: CurriculumTrack = CurriculumTrack.REGULAR_NEW_SCHEME,
        selectedSubjectIds: List<String> = emptyList()
    ) {
        if (onboardingState.value is OnboardingSubmissionState.Saving) return

        holdOnboarding.value = true
        onboardingState.value = OnboardingSubmissionState.Saving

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
                onboardingState.value = OnboardingSubmissionState.Success(outcome.profile.studentId)
                delay(450L)
                holdOnboarding.value = false
                onboardingState.value = OnboardingSubmissionState.Idle
            } catch (e: Exception) {
                holdOnboarding.value = false
                onboardingState.value = OnboardingSubmissionState.Error(
                    e.localizedMessage ?: "Unable to Save. Please Try Again."
                )
            }
        }
    }

    fun clearOnboardingError() {
        if (onboardingState.value is OnboardingSubmissionState.Error) {
            onboardingState.value = OnboardingSubmissionState.Idle
        }
    }

    fun signOut(onSignedOut: () -> Unit = {}) {
        viewModelScope.launch {
            repository.signOutCleanup()
            onSignedOut()
        }
    }
}
