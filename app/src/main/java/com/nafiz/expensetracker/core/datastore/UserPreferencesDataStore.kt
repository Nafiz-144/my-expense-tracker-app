package com.nafiz.expensetracker.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nafiz.expensetracker.core.common.Constants
import com.nafiz.expensetracker.domain.model.DateFormatPreference
import com.nafiz.expensetracker.domain.model.ThemePreference
import com.nafiz.expensetracker.domain.model.UserProfileAndPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

@Singleton
class UserPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val BUDGET_ALERT_THRESHOLD = intPreferencesKey("budget_alert_threshold")
        val TOTAL_MONTHLY_BUDGET_LIMIT = longPreferencesKey("total_monthly_budget_limit_paisa")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_SUBTITLE = stringPreferencesKey("profile_subtitle")
        val PROFILE_AVATAR_PATH = stringPreferencesKey("profile_avatar_path")
        val SAVINGS_GOAL_PAISA = longPreferencesKey("profile_savings_goal_paisa")
        val WALLPAPER_PATH = stringPreferencesKey("wallpaper_path")
        val WALLPAPER_OPACITY = floatPreferencesKey("wallpaper_opacity")
        val LAST_BACKUP_AT = stringPreferencesKey("last_backup_at")
        val IGNORED_SUGGESTIONS = stringSetPreferencesKey("ignored_suggestions")
    }

    val preferencesFlow: Flow<UserProfileAndPreferences> = context.dataStore.data.map { prefs ->
        val totalLimit = prefs[Keys.TOTAL_MONTHLY_BUDGET_LIMIT]?.takeIf { it > 0L }
        UserProfileAndPreferences(
            themePreference = ThemePreference.fromValue(prefs[Keys.THEME] ?: ThemePreference.SYSTEM.value),
            dateFormat = DateFormatPreference.fromPattern(prefs[Keys.DATE_FORMAT] ?: DateFormatPreference.DD_MMM_YYYY.pattern),
            budgetAlertThreshold = (prefs[Keys.BUDGET_ALERT_THRESHOLD] ?: Constants.DEFAULT_BUDGET_ALERT_THRESHOLD).coerceIn(50, 95),
            totalMonthlyBudgetLimitPaisa = totalLimit,
            profileName = prefs[Keys.PROFILE_NAME]?.takeIf { it.isNotBlank() } ?: "Personal Account",
            profileSubtitle = prefs[Keys.PROFILE_SUBTITLE] ?: "Offline Finance Tracker",
            profileAvatarPath = prefs[Keys.PROFILE_AVATAR_PATH]?.takeIf { it.isNotBlank() },
            savingsGoalPaisa = prefs[Keys.SAVINGS_GOAL_PAISA] ?: 0L,
            wallpaperPath = prefs[Keys.WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
            wallpaperOpacity = (prefs[Keys.WALLPAPER_OPACITY] ?: Constants.DEFAULT_WALLPAPER_OPACITY)
                .coerceIn(Constants.MIN_WALLPAPER_OPACITY, Constants.MAX_WALLPAPER_OPACITY),
            lastBackupAt = prefs[Keys.LAST_BACKUP_AT]?.takeIf { it.isNotBlank() },
            ignoredSuggestions = prefs[Keys.IGNORED_SUGGESTIONS] ?: emptySet()
        )
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.dataStore.edit { it[Keys.THEME] = theme.value }
    }

    suspend fun setDateFormat(format: DateFormatPreference) {
        context.dataStore.edit { it[Keys.DATE_FORMAT] = format.pattern }
    }

    suspend fun setBudgetAlertThreshold(threshold: Int) {
        context.dataStore.edit { it[Keys.BUDGET_ALERT_THRESHOLD] = threshold.coerceIn(50, 95) }
    }

    suspend fun setTotalMonthlyBudgetLimit(limitPaisa: Long?) {
        context.dataStore.edit {
            if (limitPaisa == null || limitPaisa <= 0L) {
                it.remove(Keys.TOTAL_MONTHLY_BUDGET_LIMIT)
            } else {
                it[Keys.TOTAL_MONTHLY_BUDGET_LIMIT] = limitPaisa
            }
        }
    }

    suspend fun saveProfileDetails(name: String, subtitle: String, savingsGoalPaisa: Long) {
        context.dataStore.edit {
            it[Keys.PROFILE_NAME] = name.trim().ifEmpty { "Personal Account" }
            it[Keys.PROFILE_SUBTITLE] = subtitle.trim()
            it[Keys.SAVINGS_GOAL_PAISA] = savingsGoalPaisa.coerceAtLeast(0L)
        }
    }

    suspend fun setProfileAvatarPath(path: String?) {
        context.dataStore.edit {
            if (path.isNullOrBlank()) it.remove(Keys.PROFILE_AVATAR_PATH)
            else it[Keys.PROFILE_AVATAR_PATH] = path
        }
    }

    suspend fun setWallpaperPath(path: String?) {
        context.dataStore.edit {
            if (path.isNullOrBlank()) it.remove(Keys.WALLPAPER_PATH)
            else it[Keys.WALLPAPER_PATH] = path
        }
    }

    suspend fun setWallpaperOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(Constants.MIN_WALLPAPER_OPACITY, Constants.MAX_WALLPAPER_OPACITY)
        context.dataStore.edit { it[Keys.WALLPAPER_OPACITY] = clamped }
    }

    suspend fun setLastBackupAt(timestamp: String) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_AT] = timestamp }
    }

    suspend fun addIgnoredSuggestion(key: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.IGNORED_SUGGESTIONS] ?: emptySet()
            prefs[Keys.IGNORED_SUGGESTIONS] = current + key.lowercase()
        }
    }

    suspend fun clearIgnoredSuggestions() {
        context.dataStore.edit { it.remove(Keys.IGNORED_SUGGESTIONS) }
    }
}
