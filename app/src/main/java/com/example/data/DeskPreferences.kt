package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.deskDataStore: DataStore<Preferences> by preferencesDataStore(name = "desk_prefs")

class DeskPreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val seededKey = booleanPreferencesKey("sample_data_seeded_v1")
    private val repoOwnerKey = stringPreferencesKey("github_repo_owner")
    private val repoNameKey = stringPreferencesKey("github_repo_name")

    val themeMode: Flow<ThemeMode> = context.deskDataStore.data.map { prefs ->
        runCatching { ThemeMode.valueOf(prefs[themeKey] ?: ThemeMode.DARK.name) }
            .getOrDefault(ThemeMode.DARK)
    }

    val githubOwner: Flow<String> = context.deskDataStore.data.map { prefs ->
        prefs[repoOwnerKey] ?: DEFAULT_REPO_OWNER
    }

    val githubRepo: Flow<String> = context.deskDataStore.data.map { prefs ->
        prefs[repoNameKey] ?: DEFAULT_REPO_NAME
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.deskDataStore.edit { prefs -> prefs[themeKey] = mode.name }
    }

    suspend fun setGitHubRepo(owner: String, repo: String) {
        context.deskDataStore.edit { prefs ->
            prefs[repoOwnerKey] = owner.trim()
            prefs[repoNameKey] = repo.trim()
        }
    }

    suspend fun isSampleSeeded(): Boolean =
        context.deskDataStore.data.first()[seededKey] ?: false

    suspend fun markSampleSeeded() {
        context.deskDataStore.edit { prefs -> prefs[seededKey] = true }
    }

    companion object {
        const val DEFAULT_REPO_OWNER = "mmj-core"
        const val DEFAULT_REPO_NAME = "mmj-core-desk-27"
    }
}
