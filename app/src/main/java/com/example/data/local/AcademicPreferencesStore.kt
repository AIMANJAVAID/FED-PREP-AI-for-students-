package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fedprep_prefs")

data class ActiveAcademicContext(
    val subjectId: String = "",
    val chapterId: String = "",
    val topicId: String = "",
    val topicName: String = ""
)

class AcademicPreferencesStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACTIVE_SUBJECT_ID = stringPreferencesKey("active_subject_id")
        val ACTIVE_CHAPTER_ID = stringPreferencesKey("active_chapter_id")
        val ACTIVE_TOPIC_ID = stringPreferencesKey("active_topic_id")
        val ACTIVE_TOPIC_NAME = stringPreferencesKey("active_topic_name")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LAST_SIGNED_IN_UID = stringPreferencesKey("last_signed_in_uid")
    }

    val themePreference: Flow<ThemePreference> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemePreference.DARK.name
        runCatching { ThemePreference.valueOf(raw) }.getOrDefault(ThemePreference.DARK)
    }

    val activeContext: Flow<ActiveAcademicContext> = context.dataStore.data.map { prefs ->
        ActiveAcademicContext(
            subjectId = prefs[Keys.ACTIVE_SUBJECT_ID].orEmpty(),
            chapterId = prefs[Keys.ACTIVE_CHAPTER_ID].orEmpty(),
            topicId = prefs[Keys.ACTIVE_TOPIC_ID].orEmpty(),
            topicName = prefs[Keys.ACTIVE_TOPIC_NAME].orEmpty()
        )
    }

    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETED] ?: false
    }

    val lastSignedInUid: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_SIGNED_IN_UID].orEmpty()
    }

    suspend fun getLastSignedInUidOnce(): String =
        context.dataStore.data.first()[Keys.LAST_SIGNED_IN_UID].orEmpty()

    suspend fun setThemePreference(theme: ThemePreference) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = theme.name
        }
    }

    suspend fun setActiveAcademicContext(
        subjectId: String,
        chapterId: String,
        topicId: String,
        topicName: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SUBJECT_ID] = subjectId
            prefs[Keys.ACTIVE_CHAPTER_ID] = chapterId
            prefs[Keys.ACTIVE_TOPIC_ID] = topicId
            prefs[Keys.ACTIVE_TOPIC_NAME] = topicName
        }
    }

    suspend fun setOnboardingStatus(uid: String, completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SIGNED_IN_UID] = uid
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun clearSessionStateOnSignOut() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_SUBJECT_ID)
            prefs.remove(Keys.ACTIVE_CHAPTER_ID)
            prefs.remove(Keys.ACTIVE_TOPIC_ID)
            prefs.remove(Keys.ACTIVE_TOPIC_NAME)
            prefs[Keys.ONBOARDING_COMPLETED] = false
            prefs.remove(Keys.LAST_SIGNED_IN_UID)
        }
    }
}
