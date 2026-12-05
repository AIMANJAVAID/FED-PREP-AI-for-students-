package com.example.core

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.R
import com.example.data.ai.GeminiStudyService
import com.example.data.local.AcademicPreferencesStore
import com.example.data.local.AppDatabase
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.repository.StudyRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val preferencesStore: AcademicPreferencesStore by lazy { AcademicPreferencesStore(appContext) }
    val aiService: GeminiStudyService by lazy { GeminiStudyService() }
    val firebaseAuth: FirebaseAuth by lazy { Firebase.auth }
    val credentialManager: CredentialManager by lazy { CredentialManager.create(appContext) }
    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    }
    val syncRepository: FirestoreSyncRepository by lazy {
        FirestoreSyncRepository(firestore)
    }
    val repository: StudyRepository by lazy {
        StudyRepository(
            db = database,
            prefs = preferencesStore,
            aiService = aiService,
            syncRepository = syncRepository,
            auth = firebaseAuth,
            credentialManager = credentialManager
        )
    }
}

class RepositoryViewModelFactory<T : ViewModel>(
    private val creator: () -> T
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <VM : ViewModel> create(modelClass: Class<VM>): VM {
        return creator() as VM
    }
}
