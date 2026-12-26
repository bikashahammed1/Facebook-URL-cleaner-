package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppSettings
import com.example.domain.AppThemePreset
import com.example.domain.WallpaperChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "fb_url_cleaner_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val WALLPAPER_CHOICE = stringPreferencesKey("wallpaper_choice")
        val WALLPAPER_OPACITY = floatPreferencesKey("wallpaper_opacity")
        val NEON_GLOW_INTENSITY = floatPreferencesKey("neon_glow_intensity")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")

        val AUTO_REMOVE_TRAILING_SLASH = booleanPreferencesKey("auto_remove_trailing_slash")
        val AUTO_REMOVE_TRACKING_PARAMS = booleanPreferencesKey("auto_remove_tracking_params")
        val AUTO_REMOVE_DUPLICATES = booleanPreferencesKey("auto_remove_duplicates")
        val AUTO_DETECT_PASTED = booleanPreferencesKey("auto_detect_pasted")
        val AUTO_COPY_RESULTS = booleanPreferencesKey("auto_copy_results")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")

        val SHOW_ORIGINAL_URL = booleanPreferencesKey("show_original_url")
        val SHOW_CONVERTED_URL = booleanPreferencesKey("show_converted_url")
        val SHOW_STATUS = booleanPreferencesKey("show_status")
        val SHOW_TIMESTAMPS = booleanPreferencesKey("show_timestamps")
        val SHOW_COPY_BUTTONS = booleanPreferencesKey("show_copy_buttons")
        val SHOW_OPEN_BUTTONS = booleanPreferencesKey("show_open_buttons")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            themePreset = AppThemePreset.fromKey(prefs[Keys.THEME_PRESET]),
            wallpaperChoice = WallpaperChoice.fromKey(prefs[Keys.WALLPAPER_CHOICE]),
            wallpaperOpacity = prefs[Keys.WALLPAPER_OPACITY] ?: 0.80f,
            neonGlowIntensity = prefs[Keys.NEON_GLOW_INTENSITY] ?: 0.75f,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            autoRemoveTrailingSlash = prefs[Keys.AUTO_REMOVE_TRAILING_SLASH] ?: true,
            autoRemoveTrackingParams = prefs[Keys.AUTO_REMOVE_TRACKING_PARAMS] ?: true,
            autoRemoveDuplicates = prefs[Keys.AUTO_REMOVE_DUPLICATES] ?: true,
            autoDetectPastedUrls = prefs[Keys.AUTO_DETECT_PASTED] ?: true,
            autoCopyResults = prefs[Keys.AUTO_COPY_RESULTS] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            showOriginalUrl = prefs[Keys.SHOW_ORIGINAL_URL] ?: true,
            showConvertedUrl = prefs[Keys.SHOW_CONVERTED_URL] ?: true,
            showStatus = prefs[Keys.SHOW_STATUS] ?: true,
            showTimestamps = prefs[Keys.SHOW_TIMESTAMPS] ?: false,
            showCopyButtons = prefs[Keys.SHOW_COPY_BUTTONS] ?: true,
            showOpenButtons = prefs[Keys.SHOW_OPEN_BUTTONS] ?: true,
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = AppSettings(
                themePreset = AppThemePreset.fromKey(prefs[Keys.THEME_PRESET]),
                wallpaperChoice = WallpaperChoice.fromKey(prefs[Keys.WALLPAPER_CHOICE]),
                wallpaperOpacity = prefs[Keys.WALLPAPER_OPACITY] ?: 0.80f,
                neonGlowIntensity = prefs[Keys.NEON_GLOW_INTENSITY] ?: 0.75f,
                animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
                autoRemoveTrailingSlash = prefs[Keys.AUTO_REMOVE_TRAILING_SLASH] ?: true,
                autoRemoveTrackingParams = prefs[Keys.AUTO_REMOVE_TRACKING_PARAMS] ?: true,
                autoRemoveDuplicates = prefs[Keys.AUTO_REMOVE_DUPLICATES] ?: true,
                autoDetectPastedUrls = prefs[Keys.AUTO_DETECT_PASTED] ?: true,
                autoCopyResults = prefs[Keys.AUTO_COPY_RESULTS] ?: false,
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
                showOriginalUrl = prefs[Keys.SHOW_ORIGINAL_URL] ?: true,
                showConvertedUrl = prefs[Keys.SHOW_CONVERTED_URL] ?: true,
                showStatus = prefs[Keys.SHOW_STATUS] ?: true,
                showTimestamps = prefs[Keys.SHOW_TIMESTAMPS] ?: false,
                showCopyButtons = prefs[Keys.SHOW_COPY_BUTTONS] ?: true,
                showOpenButtons = prefs[Keys.SHOW_OPEN_BUTTONS] ?: true,
            )
            val next = transform(current)
            prefs[Keys.THEME_PRESET] = next.themePreset.key
            prefs[Keys.WALLPAPER_CHOICE] = next.wallpaperChoice.key
            prefs[Keys.WALLPAPER_OPACITY] = next.wallpaperOpacity
            prefs[Keys.NEON_GLOW_INTENSITY] = next.neonGlowIntensity
            prefs[Keys.ANIMATIONS_ENABLED] = next.animationsEnabled
            prefs[Keys.AUTO_REMOVE_TRAILING_SLASH] = next.autoRemoveTrailingSlash
            prefs[Keys.AUTO_REMOVE_TRACKING_PARAMS] = next.autoRemoveTrackingParams
            prefs[Keys.AUTO_REMOVE_DUPLICATES] = next.autoRemoveDuplicates
            prefs[Keys.AUTO_DETECT_PASTED] = next.autoDetectPastedUrls
            prefs[Keys.AUTO_COPY_RESULTS] = next.autoCopyResults
            prefs[Keys.NOTIFICATIONS_ENABLED] = next.notificationsEnabled
            prefs[Keys.SHOW_ORIGINAL_URL] = next.showOriginalUrl
            prefs[Keys.SHOW_CONVERTED_URL] = next.showConvertedUrl
            prefs[Keys.SHOW_STATUS] = next.showStatus
            prefs[Keys.SHOW_TIMESTAMPS] = next.showTimestamps
            prefs[Keys.SHOW_COPY_BUTTONS] = next.showCopyButtons
            prefs[Keys.SHOW_OPEN_BUTTONS] = next.showOpenButtons
        }
    }

    suspend fun resetAll() {
        context.settingsDataStore.edit { it.clear() }
    }
}
