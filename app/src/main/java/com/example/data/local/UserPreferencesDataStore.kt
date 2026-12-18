package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.CurrencyDisplayMode
import com.example.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.arthoDataStore: DataStore<Preferences> by preferencesDataStore(name = "artho_prefs")

data class UserPreferences(
    val language: ArthoLanguage = ArthoLanguage.EN,
    val currencyDisplayMode: CurrencyDisplayMode = CurrencyDisplayMode.SYMBOL,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val onboardingCompleted: Boolean = false,
    val lastSyncMillis: Long = 0L,
    val cloudSyncEnabled: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val CURRENCY_MODE = stringPreferencesKey("currency_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
        val CLOUD_SYNC_ENABLED = booleanPreferencesKey("cloud_sync_enabled")
    }

    val preferencesFlow: Flow<UserPreferences> = context.arthoDataStore.data.map { prefs ->
        UserPreferences(
            language = ArthoLanguage.fromCode(prefs[Keys.LANGUAGE]),
            currencyDisplayMode = CurrencyDisplayMode.fromCode(prefs[Keys.CURRENCY_MODE]),
            themePreference = ThemePreference.fromCode(prefs[Keys.THEME_MODE]),
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            lastSyncMillis = prefs[Keys.LAST_SYNC_MILLIS] ?: 0L,
            cloudSyncEnabled = prefs[Keys.CLOUD_SYNC_ENABLED] ?: true
        )
    }

    suspend fun setLanguage(language: ArthoLanguage) {
        context.arthoDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setCurrencyDisplayMode(mode: CurrencyDisplayMode) {
        context.arthoDataStore.edit { it[Keys.CURRENCY_MODE] = mode.code }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.arthoDataStore.edit { it[Keys.THEME_MODE] = theme.code }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.arthoDataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
    }

    suspend fun setLastSyncMillis(millis: Long) {
        context.arthoDataStore.edit { it[Keys.LAST_SYNC_MILLIS] = millis }
    }

    suspend fun setCloudSyncEnabled(enabled: Boolean) {
        context.arthoDataStore.edit { it[Keys.CLOUD_SYNC_ENABLED] = enabled }
    }
}
