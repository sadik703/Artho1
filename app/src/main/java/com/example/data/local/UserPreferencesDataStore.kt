package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AccentPalette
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
    val cloudSyncEnabled: Boolean = true,
    val dismissedUpdateVersion: String = "",
    val lastUpdateCheckMillis: Long = 0L,
    val homeHeroTab: Int = -1,
    val budgetAlertsEnabled: Boolean = true,
    val notifiedBudgetAlertKeys: Set<String> = emptySet(),
    val accentPalette: AccentPalette = AccentPalette.EMERALD,
    val hideAmounts: Boolean = false,
    val appLockEnabled: Boolean = false,
    val dailyReminderEnabled: Boolean = true,
    val dailyReminderHour: Int = 21,
    val dailyReminderMinute: Int = 0,
    val notificationPermissionPrompted: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val CURRENCY_MODE = stringPreferencesKey("currency_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
        val CLOUD_SYNC_ENABLED = booleanPreferencesKey("cloud_sync_enabled")
        val DISMISSED_UPDATE_VERSION = stringPreferencesKey("dismissed_update_version")
        val LAST_UPDATE_CHECK_MILLIS = longPreferencesKey("last_update_check_millis")
        val HOME_HERO_TAB = intPreferencesKey("home_hero_tab")
        val BUDGET_ALERTS_ENABLED = booleanPreferencesKey("budget_alerts_enabled")
        val NOTIFIED_BUDGET_ALERT_KEYS = stringSetPreferencesKey("notified_budget_alert_keys")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val HIDE_AMOUNTS = booleanPreferencesKey("hide_amounts")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
        val NOTIFICATION_PERMISSION_PROMPTED = booleanPreferencesKey("notification_permission_prompted")
    }

    val preferencesFlow: Flow<UserPreferences> = context.arthoDataStore.data.map { prefs ->
        UserPreferences(
            language = ArthoLanguage.fromCode(prefs[Keys.LANGUAGE]),
            currencyDisplayMode = CurrencyDisplayMode.fromCode(prefs[Keys.CURRENCY_MODE]),
            themePreference = ThemePreference.fromCode(prefs[Keys.THEME_MODE]),
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            lastSyncMillis = prefs[Keys.LAST_SYNC_MILLIS] ?: 0L,
            cloudSyncEnabled = prefs[Keys.CLOUD_SYNC_ENABLED] ?: true,
            dismissedUpdateVersion = prefs[Keys.DISMISSED_UPDATE_VERSION].orEmpty(),
            lastUpdateCheckMillis = prefs[Keys.LAST_UPDATE_CHECK_MILLIS] ?: 0L,
            homeHeroTab = prefs[Keys.HOME_HERO_TAB] ?: -1,
            budgetAlertsEnabled = prefs[Keys.BUDGET_ALERTS_ENABLED] ?: true,
            notifiedBudgetAlertKeys = prefs[Keys.NOTIFIED_BUDGET_ALERT_KEYS].orEmpty(),
            accentPalette = AccentPalette.fromCode(prefs[Keys.ACCENT_PALETTE]),
            hideAmounts = prefs[Keys.HIDE_AMOUNTS] ?: false,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: true,
            dailyReminderHour = (prefs[Keys.DAILY_REMINDER_HOUR] ?: 21).coerceIn(0, 23),
            dailyReminderMinute = (prefs[Keys.DAILY_REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            notificationPermissionPrompted = prefs[Keys.NOTIFICATION_PERMISSION_PROMPTED] ?: false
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

    suspend fun setDismissedUpdateVersion(versionTag: String) {
        context.arthoDataStore.edit { it[Keys.DISMISSED_UPDATE_VERSION] = versionTag }
    }

    suspend fun setLastUpdateCheckMillis(millis: Long) {
        context.arthoDataStore.edit { it[Keys.LAST_UPDATE_CHECK_MILLIS] = millis }
    }

    suspend fun setHomeHeroTab(tab: Int) {
        context.arthoDataStore.edit { it[Keys.HOME_HERO_TAB] = tab.coerceIn(0, 1) }
    }

    suspend fun setBudgetAlertsEnabled(enabled: Boolean) {
        context.arthoDataStore.edit { it[Keys.BUDGET_ALERTS_ENABLED] = enabled }
    }

    suspend fun setNotifiedBudgetAlertKeys(keys: Set<String>) {
        context.arthoDataStore.edit { it[Keys.NOTIFIED_BUDGET_ALERT_KEYS] = keys }
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        context.arthoDataStore.edit { it[Keys.ACCENT_PALETTE] = palette.code }
    }

    suspend fun setHideAmounts(hidden: Boolean) {
        context.arthoDataStore.edit { it[Keys.HIDE_AMOUNTS] = hidden }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.arthoDataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setDailyReminderEnabled(enabled: Boolean) {
        context.arthoDataStore.edit { it[Keys.DAILY_REMINDER_ENABLED] = enabled }
    }

    suspend fun setDailyReminderTime(hour: Int, minute: Int) {
        context.arthoDataStore.edit {
            it[Keys.DAILY_REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.DAILY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setNotificationPermissionPrompted(prompted: Boolean) {
        context.arthoDataStore.edit { it[Keys.NOTIFICATION_PERMISSION_PROMPTED] = prompted }
    }
}
