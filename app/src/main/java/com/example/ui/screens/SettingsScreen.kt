package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.domain.AppSettings
import com.example.domain.AppThemePreset
import com.example.domain.WallpaperChoice
import com.example.ui.MainViewModel
import com.example.ui.components.CosmicConfirmDialog
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.CosmicPillActionButton
import com.example.ui.components.CosmicScreenHeader
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalCosmicPalette
import com.example.ui.theme.paletteFor
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCosmicPalette.current
    val context = LocalContext.current

    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val exportHistoryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportHistoryCsvToUri(uri)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.updateSettings { it.copy(notificationsEnabled = granted) }
        if (!granted) {
            viewModel.emitMessage("Notification permission denied")
        }
    }

    if (showClearHistoryDialog) {
        CosmicConfirmDialog(
            title = "Clear Processing History?",
            message = "All saved conversion sessions will be removed from this device.",
            confirmText = "Clear History",
            isDestructive = true,
            onConfirm = {
                showClearHistoryDialog = false
                viewModel.clearAllHistory()
            },
            onDismiss = { showClearHistoryDialog = false },
        )
    }

    if (showResetDialog) {
        CosmicConfirmDialog(
            title = "Reset Settings?",
            message = "Restore all appearance, processing, and display settings to their defaults.",
            confirmText = "Reset",
            onConfirm = {
                showResetDialog = false
                viewModel.resetAllSettings()
            },
            onDismiss = { showResetDialog = false },
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        CosmicScreenHeader(
            title = stringResource(R.string.title_settings),
            onBack = onBack,
            trailing = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = 0.2f)),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
        )

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Appearance Section
                item(key = "appearance_card") {
                    GlassCard(contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(icon = Icons.Filled.Palette, title = "Appearance")

                            AppThemePreset.entries.forEach { preset ->
                                val preview = paletteFor(preset)
                                val selected = settings.themePreset == preset
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) palette.primary.copy(alpha = 0.22f) else palette.inputBg.copy(alpha = 0.5f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) palette.accent else Color.Transparent,
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .clickable {
                                            viewModel.updateSettings { it.copy(themePreset = preset) }
                                        }
                                        .testTag("theme_option_${preset.key}")
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(preview.background, preview.gradientStart, preview.accent)
                                                )
                                            )
                                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = preset.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    RadioButton(
                                        selected = selected,
                                        onClick = { viewModel.updateSettings { it.copy(themePreset = preset) } },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = palette.accent,
                                            unselectedColor = palette.textMuted,
                                        ),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Wallpaper Selection",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textSecondary,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                            ) {
                                WallpaperChoice.entries.forEach { choice ->
                                    val selected = settings.wallpaperChoice == choice
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            viewModel.updateSettings { it.copy(wallpaperChoice = choice) }
                                        },
                                        label = { Text(choice.displayName, style = MaterialTheme.typography.labelMedium) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = palette.inputBg,
                                            labelColor = palette.textSecondary,
                                            selectedContainerColor = palette.primary.copy(alpha = 0.4f),
                                            selectedLabelColor = Color.White,
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = palette.borderStart.copy(alpha = 0.3f),
                                            selectedBorderColor = palette.accent,
                                        ),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            SliderSettingRow(
                                label = "Wallpaper Opacity",
                                value = settings.wallpaperOpacity,
                                valueText = "${(settings.wallpaperOpacity * 100).roundToInt()}%",
                                onValueChange = { v ->
                                    viewModel.updateSettings { it.copy(wallpaperOpacity = v) }
                                },
                            )

                            SliderSettingRow(
                                label = "Neon Glow Intensity",
                                value = settings.neonGlowIntensity,
                                valueText = "${(settings.neonGlowIntensity * 100).roundToInt()}%",
                                onValueChange = { v ->
                                    viewModel.updateSettings { it.copy(neonGlowIntensity = v) }
                                },
                            )

                            ToggleSettingRow(
                                title = "Cosmic Animations",
                                checked = settings.animationsEnabled,
                                onCheckedChange = { checked ->
                                    viewModel.updateSettings { it.copy(animationsEnabled = checked) }
                                },
                            )
                        }
                    }
                }

                // Processing Settings Section
                item(key = "processing_card") {
                    GlassCard(contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SectionHeader(icon = Icons.Filled.Tune, title = "Processing Settings")

                            ToggleSettingRow(
                                title = "Auto Remove Trailing Slash",
                                checked = settings.autoRemoveTrailingSlash,
                                onCheckedChange = { v ->
                                    viewModel.updateSettings { it.copy(autoRemoveTrailingSlash = v) }
                                },
                                testTag = "toggle_trailing_slash",
                            )
                            ToggleSettingRow(
                                title = "Remove Tracking Parameters",
                                checked = settings.autoRemoveTrackingParams,
                                onCheckedChange = { v ->
                                    viewModel.updateSettings { it.copy(autoRemoveTrackingParams = v) }
                                },
                                testTag = "toggle_tracking_params",
                            )
                            ToggleSettingRow(
                                title = "Auto Remove Duplicates",
                                checked = settings.autoRemoveDuplicates,
                                onCheckedChange = { v ->
                                    viewModel.updateSettings { it.copy(autoRemoveDuplicates = v) }
                                },
                                testTag = "toggle_remove_duplicates",
                            )
                            ToggleSettingRow(
                                title = "Auto-Detect Pasted URLs",
                                checked = settings.autoDetectPastedUrls,
                                onCheckedChange = { v ->
                                    viewModel.updateSettings { it.copy(autoDetectPastedUrls = v) }
                                },
                            )
                            ToggleSettingRow(
                                title = "Auto Copy Converted Results",
                                checked = settings.autoCopyResults,
                                onCheckedChange = { v ->
                                    viewModel.updateSettings { it.copy(autoCopyResults = v) }
                                },
                            )
                            ToggleSettingRow(
                                title = "Enable Conversion Notifications",
                                checked = settings.notificationsEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS,
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            viewModel.updateSettings { it.copy(notificationsEnabled = true) }
                                        } else {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    } else {
                                        viewModel.updateSettings { it.copy(notificationsEnabled = enabled) }
                                    }
                                },
                            )
                        }
                    }
                }

                // Results Column Visibility Section
                item(key = "results_visibility_card") {
                    GlassCard(contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SectionHeader(icon = Icons.Filled.Visibility, title = "Results Display")

                            ToggleSettingRow(
                                title = "Show Original URL",
                                checked = settings.showOriginalUrl,
                                onCheckedChange = { v ->
                                    viewModel.updateSettings { it.copy(showOriginalUrl = v) }
                                },
                            )
                            ToggleSettingRow(
                                title = "Show Converted URL",
                                checked = settings.showConvertedUrl,
                                onCheckedChange = { v ->
                                    viewModel.updateSettings { it.copy(showConvertedUrl = v) }
                                },
                            )
                            ToggleSettingRow(
                                title = "Show Status Badge",
                                checked = settings.showStatus,
                                onCheckedChange = { v ->
                                    viewModel.updateSettings { it.copy(showStatus = v) }
                                },
                            )
                            ToggleSettingRow(
                                title = "Show Timestamps",
                                checked = settings.showTimestamps,
                                onCheckedChange = { v ->
                                    viewModel.updateSettings { it.copy(showTimestamps = v) }
                                },
                            )
                            ToggleSettingRow(
                                title = "Show Individual Copy Buttons",
                                checked = settings.showCopyButtons,
                                onCheckedChange = { v ->
                                    viewModel.updateSettings { it.copy(showCopyButtons = v) }
                                },
                            )
                            ToggleSettingRow(
                                title = "Show Open Facebook Buttons",
                                checked = settings.showOpenButtons,
                                onCheckedChange = { v ->
                                    viewModel.updateSettings { it.copy(showOpenButtons = v) }
                                },
                            )
                        }
                    }
                }

                // Data Management Section
                item(key = "data_management_card") {
                    GlassCard(contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(icon = Icons.Filled.CleaningServices, title = "Data Management")

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                CosmicPillActionButton(
                                    text = "Export History",
                                    icon = Icons.Filled.Download,
                                    onClick = { exportHistoryLauncher.launch("fb_url_cleaner_history.csv") },
                                    accentColor = palette.success,
                                    modifier = Modifier.weight(1f),
                                )
                                CosmicPillActionButton(
                                    text = "Clear Cache",
                                    icon = Icons.Filled.CleaningServices,
                                    onClick = viewModel::clearAppCache,
                                    accentColor = palette.accent,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            CosmicPillActionButton(
                                text = "Clear Processing History",
                                icon = Icons.Filled.Delete,
                                onClick = { showClearHistoryDialog = true },
                                accentColor = palette.failed,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                // Reset Settings Gradient Button
                item(key = "reset_settings_cta") {
                    CosmicGradientButton(
                        text = stringResource(R.string.action_reset_settings),
                        icon = Icons.Filled.Refresh,
                        showTrailingArrow = false,
                        onClick = { showResetDialog = true },
                        testTag = "reset_settings_button",
                    )
                }

                item(key = "settings_bottom_spacer") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
) {
    val palette = LocalCosmicPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
        )
    }
}

@Composable
private fun SliderSettingRow(
    label: String,
    value: Float,
    valueText: String,
    onValueChange: (Float) -> Unit,
) {
    val palette = LocalCosmicPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.accent,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = palette.secondary,
                inactiveTrackColor = Color(0xFF1F264C),
            ),
        )
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null,
) {
    val palette = LocalCosmicPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.primary,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = Color(0xFF1F264C),
                uncheckedBorderColor = palette.borderStart.copy(alpha = 0.35f),
            ),
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
        )
    }
}
