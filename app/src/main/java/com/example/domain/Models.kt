package com.example.domain

enum class ConversionStatus(val label: String) {
    SUCCESS("Success"),
    FAILED("Failed"),
    DUPLICATE("Duplicate"),
}

enum class UrlSourceType(val label: String) {
    LOGIN_REDIRECT("Login Redirect"),
    LINK_SHIM("Redirect Shim"),
    MOBILE_LINK("Mobile URL"),
    TRACKING_LINK("Tracking URL"),
    PROFILE_OR_PAGE("Direct Page"),
    NUMERIC_ID_PROFILE("Profile ID"),
    ENCODED_LINK("Encoded URL"),
    UNKNOWN("Invalid"),
}

data class UrlResultItem(
    val id: Long,
    val originalUrl: String,
    val cleanUrl: String,
    val status: ConversionStatus,
    val sourceType: UrlSourceType = UrlSourceType.UNKNOWN,
    val reason: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
    val selected: Boolean = false,
)

enum class FilterMode(val label: String) {
    ALL("All"),
    SUCCESS("Success"),
    FAILED("Failed"),
    DUPLICATE("Duplicate"),
}

enum class SortMode(val label: String) {
    DEFAULT("Original Order"),
    STATUS("By Status"),
    CLEAN_AZ("Clean URL A–Z"),
    CLEAN_ZA("Clean URL Z–A"),
    NEWEST("Newest First"),
}

enum class HistoryRangeFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
}

enum class AppThemePreset(val displayName: String, val key: String) {
    DARK_COSMIC("Cosmic Theme", "dark_cosmic"),
    PURPLE_GALAXY("Purple Galaxy", "purple_galaxy"),
    BLUE_NEBULA("Blue Nebula", "blue_nebula"),
    CYAN_NEON("Cyan Neon", "cyan_neon"),
    AMOLED_BLACK("AMOLED Black", "amoled_black");

    companion object {
        fun fromKey(key: String?): AppThemePreset =
            entries.firstOrNull { it.key == key } ?: DARK_COSMIC
    }
}

enum class WallpaperChoice(val displayName: String, val key: String) {
    THEME_DEFAULT("Match Theme", "theme_default"),
    COSMIC_GALAXY("Cosmic Galaxy", "cosmic_galaxy"),
    PURPLE_NEBULA("Purple Nebula", "purple_nebula"),
    BLUE_NEBULA("Blue Nebula", "blue_nebula"),
    CYAN_AURORA("Cyan Aurora", "cyan_aurora"),
    NONE("Pure Dark", "none");

    companion object {
        fun fromKey(key: String?): WallpaperChoice =
            entries.firstOrNull { it.key == key } ?: THEME_DEFAULT
    }
}

data class AppSettings(
    // Appearance
    val themePreset: AppThemePreset = AppThemePreset.DARK_COSMIC,
    val wallpaperChoice: WallpaperChoice = WallpaperChoice.THEME_DEFAULT,
    val wallpaperOpacity: Float = 0.80f,
    val neonGlowIntensity: Float = 0.75f,
    val animationsEnabled: Boolean = true,
    // Processing
    val autoRemoveTrailingSlash: Boolean = true,
    val autoRemoveTrackingParams: Boolean = true,
    val autoRemoveDuplicates: Boolean = true,
    val autoDetectPastedUrls: Boolean = true,
    val autoCopyResults: Boolean = false,
    val notificationsEnabled: Boolean = false,
    // Results column visibility
    val showOriginalUrl: Boolean = true,
    val showConvertedUrl: Boolean = true,
    val showStatus: Boolean = true,
    val showTimestamps: Boolean = false,
    val showCopyButtons: Boolean = true,
    val showOpenButtons: Boolean = true,
)

data class ConversionOptions(
    val removeTrailingSlash: Boolean = true,
    val removeTrackingParams: Boolean = true,
    val removeDuplicates: Boolean = false,
)

data class ConversionSummary(
    val total: Int = 0,
    val success: Int = 0,
    val failed: Int = 0,
    val duplicate: Int = 0,
) {
    val successRatePercent: Float
        get() = if (total == 0) 0f else (success.toFloat() / total.toFloat()) * 100f
}

data class DailyActivityPoint(
    val dayLabel: String,
    val dayStartMs: Long,
    val totalProcessed: Int,
    val successCount: Int,
    val failedCount: Int,
)
