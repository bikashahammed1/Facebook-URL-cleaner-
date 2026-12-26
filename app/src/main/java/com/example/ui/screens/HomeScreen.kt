package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppSettings
import com.example.domain.FileExportUtils
import com.example.domain.FilterMode
import com.example.domain.SortMode
import com.example.domain.UrlResultItem
import com.example.ui.HomeUiState
import com.example.ui.MainViewModel
import com.example.ui.StatsSnapshot
import com.example.ui.components.AppLogoBadge
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.CosmicPillActionButton
import com.example.ui.components.CosmicStatTile
import com.example.ui.components.GlassCard
import com.example.ui.components.UrlResultCard
import com.example.ui.theme.LocalCosmicPalette
import com.example.ui.theme.MonoUrlStyle

@Composable
fun HomeScreen(
    homeState: HomeUiState,
    filteredResults: List<UrlResultItem>,
    stats: StatsSnapshot,
    settings: AppSettings,
    viewModel: MainViewModel,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCosmicPalette.current
    val context = LocalContext.current

    var showImportMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    val importTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importFromUri(uri, isCsv = false, targetBulk = false)
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importFromUri(uri, isCsv = true, targetBulk = false)
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsvToUri(uri, homeState.results, includeSuccess = true, includeFailed = true)
        }
    }

    val displayTotal = if (homeState.results.isNotEmpty() && stats.totalProcessed == 0) {
        homeState.sessionSummary.total
    } else {
        stats.totalProcessed
    }
    val displaySuccess = if (homeState.results.isNotEmpty() && stats.totalProcessed == 0) {
        homeState.sessionSummary.success
    } else {
        stats.totalSuccess
    }
    val displayFailed = if (homeState.results.isNotEmpty() && stats.totalProcessed == 0) {
        homeState.sessionSummary.failed
    } else {
        stats.totalFailed
    }
    val displayDuplicate = if (homeState.results.isNotEmpty() && stats.totalProcessed == 0) {
        homeState.sessionSummary.duplicate
    } else {
        stats.totalDuplicate
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Header with Quick Actions + Brand Emblem
            item(key = "header") {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.align(Alignment.TopEnd),
                    ) {
                        IconButton(
                            onClick = onOpenHistory,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.cardBg)
                                .border(1.dp, palette.accent.copy(alpha = 0.35f), CircleShape)
                                .testTag("home_history_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = stringResource(R.string.cd_open_history),
                                tint = palette.textPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.cardBg)
                                .border(1.dp, palette.accent.copy(alpha = 0.35f), CircleShape)
                                .testTag("home_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.cd_open_settings),
                                tint = palette.textPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                    ) {
                        AppLogoBadge(size = 64.dp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = palette.textPrimary)) {
                                    append("Facebook ")
                                }
                                withStyle(
                                    SpanStyle(
                                        brush = Brush.horizontalGradient(
                                            listOf(palette.primary, palette.accent)
                                        )
                                    )
                                ) {
                                    append("URL Cleaner")
                                }
                            },
                            style = MaterialTheme.typography.headlineLarge,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // 2x2 Statistics Cards
            item(key = "stats_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        CosmicStatTile(
                            label = stringResource(R.string.stat_total_processed),
                            value = FileExportUtils.formatCompactCount(displayTotal),
                            icon = Icons.Filled.Link,
                            accentColor = palette.primary,
                            modifier = Modifier.weight(1f),
                        )
                        CosmicStatTile(
                            label = stringResource(R.string.stat_successful),
                            value = FileExportUtils.formatCompactCount(displaySuccess),
                            icon = Icons.Filled.CheckCircle,
                            accentColor = palette.success,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        CosmicStatTile(
                            label = stringResource(R.string.stat_failed),
                            value = FileExportUtils.formatCompactCount(displayFailed),
                            icon = Icons.Filled.Warning,
                            accentColor = palette.failed,
                            modifier = Modifier.weight(1f),
                        )
                        CosmicStatTile(
                            label = stringResource(R.string.stat_duplicates),
                            value = FileExportUtils.formatCompactCount(displayDuplicate),
                            icon = Icons.Filled.Layers,
                            accentColor = palette.duplicate,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Main Processing Input Panel
            item(key = "input_panel") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = palette.duplicate,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.input_panel_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { viewModel.loadExampleUrlsIntoHome() },
                                modifier = Modifier.testTag("load_examples_button"),
                            ) {
                                Text(
                                    text = "Examples",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = homeState.inputText,
                            onValueChange = viewModel::onHomeInputChanged,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.input_placeholder),
                                    style = MonoUrlStyle,
                                    color = palette.textMuted,
                                )
                            },
                            textStyle = MonoUrlStyle.copy(color = palette.textPrimary),
                            minLines = 3,
                            maxLines = 6,
                            isError = homeState.inputError != null,
                            trailingIcon = {
                                if (homeState.inputText.isNotEmpty()) {
                                    IconButton(
                                        onClick = viewModel::clearHomeInput,
                                        modifier = Modifier.testTag("clear_input_x_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Clear,
                                            contentDescription = stringResource(R.string.cd_clear_input),
                                            tint = palette.textSecondary,
                                        )
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = palette.inputBg,
                                unfocusedContainerColor = palette.inputBg,
                                errorContainerColor = palette.inputBg,
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.borderStart.copy(alpha = 0.45f),
                                errorBorderColor = palette.failed,
                                cursorColor = palette.accent,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_url_input"),
                        )

                        AnimatedVisibility(visible = homeState.inputError != null) {
                            Text(
                                text = homeState.inputError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.failed,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }

                        // Action Row 1: Paste | Clear | Import (TXT / CSV dropdown)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CosmicPillActionButton(
                                text = stringResource(R.string.action_paste),
                                icon = Icons.Filled.ContentPaste,
                                onClick = viewModel::pasteIntoHome,
                                accentColor = palette.primary,
                                testTag = "home_paste_button",
                                modifier = Modifier.weight(1f),
                            )
                            CosmicPillActionButton(
                                text = stringResource(R.string.action_clear),
                                icon = Icons.Filled.Delete,
                                onClick = viewModel::clearHomeInput,
                                accentColor = palette.failed,
                                testTag = "home_clear_button",
                                modifier = Modifier.weight(1f),
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                CosmicPillActionButton(
                                    text = stringResource(R.string.action_import),
                                    icon = Icons.Filled.FileOpen,
                                    onClick = { showImportMenu = true },
                                    accentColor = palette.secondary,
                                    testTag = "home_import_button",
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                DropdownMenu(
                                    expanded = showImportMenu,
                                    onDismissRequest = { showImportMenu = false },
                                    containerColor = Color(0xFF0E1335),
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_import_txt), color = palette.textPrimary) },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Description, contentDescription = null, tint = palette.accent)
                                        },
                                        onClick = {
                                            showImportMenu = false
                                            importTxtLauncher.launch(arrayOf("text/plain", "text/*"))
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_import_csv), color = palette.textPrimary) },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Download, contentDescription = null, tint = palette.success)
                                        },
                                        onClick = {
                                            showImportMenu = false
                                            importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/*"))
                                        },
                                    )
                                }
                            }
                        }

                        // Action Row 2: Export CSV | Auto Detect
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CosmicPillActionButton(
                                text = stringResource(R.string.action_export_csv),
                                icon = Icons.Filled.Description,
                                onClick = {
                                    if (homeState.results.isEmpty()) {
                                        viewModel.emitMessage("Convert URLs first to export CSV")
                                    } else {
                                        exportCsvLauncher.launch("facebook_clean_urls.csv")
                                    }
                                },
                                accentColor = palette.success,
                                testTag = "home_export_csv_button",
                                modifier = Modifier.weight(1f),
                            )
                            CosmicPillActionButton(
                                text = stringResource(R.string.action_auto_detect),
                                icon = Icons.Filled.GpsFixed,
                                onClick = viewModel::autoDetectInHomeInput,
                                accentColor = palette.accent,
                                testTag = "home_auto_detect_button",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Prominent Convert URLs CTA
            item(key = "convert_cta") {
                if (homeState.isProcessing) {
                    GlassCard(
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Cleaning Facebook URLs…",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                        }
                    }
                } else {
                    CosmicGradientButton(
                        text = stringResource(R.string.action_convert_urls),
                        icon = Icons.Filled.Sync,
                        onClick = viewModel::convertHomeUrls,
                        testTag = "convert_urls_button",
                    )
                }
            }

            // Results Panel Header + Smart Tools (Search, Filter, Sort, Undo, Copy All, Remove Dupes)
            item(key = "results_header") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = palette.success,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.results_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.primary.copy(alpha = 0.22f))
                                    .border(1.dp, palette.accent.copy(alpha = 0.5f), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "${filteredResults.size} URL${if (filteredResults.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                )
                            }
                        }

                        // Quick Result Actions
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        ) {
                            Surface(
                                onClick = viewModel::copyAllCleanHomeUrls,
                                shape = RoundedCornerShape(10.dp),
                                color = palette.success.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, palette.success.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("copy_all_home_button"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = palette.success, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_copy_all), style = MaterialTheme.typography.labelMedium, color = palette.success)
                                }
                            }

                            if (homeState.canUndo) {
                                Surface(
                                    onClick = viewModel::undoLastAction,
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.primary.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("undo_button"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_undo), style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                                    }
                                }
                            }

                            if (homeState.results.any { it.status == com.example.domain.ConversionStatus.DUPLICATE }) {
                                Surface(
                                    onClick = viewModel::removeDuplicatesFromHome,
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.duplicate.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, palette.duplicate.copy(alpha = 0.45f)),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                    ) {
                                        Icon(Icons.Filled.Layers, contentDescription = null, tint = palette.duplicate, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Drop Dupes", style = MaterialTheme.typography.labelMedium, color = palette.duplicate)
                                    }
                                }
                            }

                            if (homeState.results.isNotEmpty()) {
                                Surface(
                                    onClick = viewModel::clearHomeResults,
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.failed.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, palette.failed.copy(alpha = 0.45f)),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = null, tint = palette.failed, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Clear All", style = MaterialTheme.typography.labelMedium, color = palette.failed)
                                    }
                                }
                            }
                        }

                        // Search + Sort
                        if (homeState.results.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedTextField(
                                    value = homeState.searchQuery,
                                    onValueChange = viewModel::updateSearchQuery,
                                    placeholder = {
                                        Text(
                                            stringResource(R.string.search_results_hint),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Search, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
                                    },
                                    trailingIcon = {
                                        if (homeState.searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                                Icon(Icons.Filled.Clear, contentDescription = "Clear search", tint = palette.textMuted, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = palette.inputBg,
                                        unfocusedContainerColor = palette.inputBg,
                                        focusedBorderColor = palette.accent,
                                        unfocusedBorderColor = palette.borderStart.copy(alpha = 0.3f),
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                Box {
                                    IconButton(
                                        onClick = { showSortMenu = true },
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.inputBg)
                                            .border(1.dp, palette.borderStart.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Sort,
                                            contentDescription = "Sort results",
                                            tint = palette.accent,
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false },
                                        containerColor = Color(0xFF0E1335),
                                    ) {
                                        SortMode.entries.forEach { mode ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = mode.label,
                                                        color = if (homeState.sortMode == mode) palette.accent else palette.textPrimary,
                                                        fontWeight = if (homeState.sortMode == mode) FontWeight.Bold else FontWeight.Normal,
                                                    )
                                                },
                                                onClick = {
                                                    showSortMenu = false
                                                    viewModel.updateSortMode(mode)
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            // Filter Chips
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                            ) {
                                FilterMode.entries.forEach { mode ->
                                    val selected = homeState.filterMode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.updateFilterMode(mode) },
                                        label = {
                                            Text(mode.label, style = MaterialTheme.typography.labelMedium)
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = palette.inputBg,
                                            labelColor = palette.textSecondary,
                                            selectedContainerColor = palette.primary.copy(alpha = 0.35f),
                                            selectedLabelColor = palette.textPrimary,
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
                        }
                    }
                }
            }

            if (filteredResults.isEmpty()) {
                item(key = "empty_results") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 28.dp, horizontal = 20.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Link,
                                contentDescription = null,
                                tint = palette.accent.copy(alpha = 0.7f),
                                modifier = Modifier.size(36.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (homeState.results.isEmpty()) {
                                    stringResource(R.string.msg_no_results)
                                } else {
                                    "No results match your current filter."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                            if (homeState.results.isEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tap \"Examples\" above to load sample Facebook login redirects.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            } else {
                items(
                    items = filteredResults,
                    key = { it.id },
                ) { item ->
                    UrlResultCard(
                        item = item,
                        settings = settings,
                        onCopy = { viewModel.copyToClipboard(it) },
                        onOpen = { viewModel.openExternalUrl(context, it) },
                        onRemove = { viewModel.removeHomeResult(item.id) },
                    )
                }
            }

            item(key = "home_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
