package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bihreDataStore by preferencesDataStore(name = "bihre_prefs")

data class AppPrefs(
    val language: AppLanguage = AppLanguage.EN,
    val darkTheme: Boolean = false,
    val isSignedIn: Boolean = false,
    val activeUserId: String = "student_local_1",
    val activeRole: UserRole = UserRole.STUDENT,
    val supabaseAccessToken: String = ""
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val IS_SIGNED_IN = booleanPreferencesKey("is_signed_in")
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val ACTIVE_ROLE = stringPreferencesKey("active_role")
        val SUPABASE_TOKEN = stringPreferencesKey("supabase_token")
    }

    val prefsFlow: Flow<AppPrefs> = context.bihreDataStore.data.map { prefs ->
        AppPrefs(
            language = if (prefs[Keys.LANGUAGE] == AppLanguage.AM.code) AppLanguage.AM else AppLanguage.EN,
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            isSignedIn = prefs[Keys.IS_SIGNED_IN] ?: false,
            activeUserId = prefs[Keys.ACTIVE_USER_ID] ?: "student_local_1",
            activeRole = UserRole.fromDb(prefs[Keys.ACTIVE_ROLE] ?: "student"),
            supabaseAccessToken = prefs[Keys.SUPABASE_TOKEN] ?: ""
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.bihreDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.bihreDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setSession(userId: String, role: UserRole, accessToken: String = "") {
        context.bihreDataStore.edit {
            it[Keys.IS_SIGNED_IN] = true
            it[Keys.ACTIVE_USER_ID] = userId
            it[Keys.ACTIVE_ROLE] = role.dbValue
            if (accessToken.isNotBlank()) it[Keys.SUPABASE_TOKEN] = accessToken
        }
    }

    suspend fun switchRole(role: UserRole) {
        context.bihreDataStore.edit { it[Keys.ACTIVE_ROLE] = role.dbValue }
    }

    suspend fun signOut() {
        context.bihreDataStore.edit {
            it[Keys.IS_SIGNED_IN] = false
            it[Keys.SUPABASE_TOKEN] = ""
        }
    }
}
