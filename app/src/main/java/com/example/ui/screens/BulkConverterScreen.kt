package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppSettings
import com.example.domain.FileExportUtils
import com.example.domain.UrlResultItem
import com.example.ui.BulkProgressState
import com.example.ui.MainViewModel
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.CosmicPillActionButton
import com.example.ui.components.CosmicScreenHeader
import com.example.ui.components.GlassCard
import com.example.ui.components.UrlResultCard
import com.example.ui.theme.LocalCosmicPalette
import com.example.ui.theme.MonoUrlStyle

@Composable
fun BulkConverterScreen(
    bulkInput: String,
    bulkResults: List<UrlResultItem>,
    progress: BulkProgressState,
    settings: AppSettings,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCosmicPalette.current
    val context = LocalContext.current
    var showExportMenu by remember { mutableStateOf(false) }

    val importTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importFromUri(uri, isCsv = false, targetBulk = true)
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importFromUri(uri, isCsv = true, targetBulk = true)
    }

    val exportAllLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportCsvToUri(uri, bulkResults, includeSuccess = true, includeFailed = true)
    }

    val exportSuccessLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportCsvToUri(uri, bulkResults, includeSuccess = true, includeFailed = false)
    }

    val exportFailedLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportCsvToUri(uri, bulkResults, includeSuccess = false, includeFailed = true)
    }

    Column(modifier = modifier.fillMaxSize()) {
        CosmicScreenHeader(
            title = stringResource(R.string.title_bulk_converter),
            onBack = onBack,
            trailing = {
                Box {
                    IconButton(
                        onClick = { showExportMenu = true },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.cardBg)
                            .testTag("bulk_export_menu_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Export CSV options",
                            tint = palette.accent,
                        )
                    }
                    DropdownMenu(
                        expanded = showExportMenu,
                        onDismissRequest = { showExportMenu = false },
                        containerColor = Color(0xFF0E1335),
                    ) {
                        DropdownMenuItem(
                            text = { Text("Export All CSV", color = palette.textPrimary) },
                            onClick = {
                                showExportMenu = false
                                exportAllLauncher.launch("fb_bulk_all.csv")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_export_success), color = palette.success) },
                            onClick = {
                                showExportMenu = false
                                exportSuccessLauncher.launch("fb_bulk_success.csv")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_export_failed), color = palette.failed) },
                            onClick = {
                                showExportMenu = false
                                exportFailedLauncher.launch("fb_bulk_failed.csv")
                            },
                        )
                    }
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
                // Progress Card (matches screenshot closely!)
                item(key = "progress_card") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = listOf(palette.secondary.copy(alpha = 0.6f), palette.accent.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(palette.secondary.copy(alpha = 0.25f)),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = when {
                                        progress.isRunning && progress.isPaused -> "Paused...  ${progress.percentInt}%"
                                        progress.isRunning -> "Processing...  ${progress.percentInt}%"
                                        progress.total > 0 -> "Completed  ${progress.percentInt}%"
                                        else -> "Ready for Bulk Processing"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.textPrimary,
                                )
                            }

                            // Glowing Gradient Progress Bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1A2044)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress.progressFraction)
                                        .height(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(palette.gradientStart, palette.gradientMid, palette.gradientEnd)
                                            )
                                        ),
                                )
                            }

                            Text(
                                text = "Processed: ${FileExportUtils.formatCompactCount(progress.processed)} / ${FileExportUtils.formatCompactCount(progress.total)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                // 3 Counter Cards (Success | Failed | Duplicate)
                item(key = "bulk_counters") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        BulkMiniStatCard(
                            label = "Success",
                            count = progress.success,
                            color = palette.success,
                            icon = Icons.Filled.CheckCircle,
                            modifier = Modifier.weight(1f),
                        )
                        BulkMiniStatCard(
                            label = "Failed",
                            count = progress.failed,
                            color = palette.failed,
                            icon = Icons.Filled.Error,
                            modifier = Modifier.weight(1f),
                        )
                        BulkMiniStatCard(
                            label = "Duplicate",
                            count = progress.duplicate,
                            color = palette.duplicate,
                            icon = Icons.Filled.Layers,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Status Banner + Pause / Cancel controls
                if (progress.statusMessage.isNotBlank() || progress.isRunning) {
                    item(key = "bulk_status_controls") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassCard(
                                borderColors = listOf(palette.primary.copy(alpha = 0.6f), palette.accent.copy(alpha = 0.45f)),
                                backgroundColor = palette.primary.copy(alpha = 0.14f),
                                contentPadding = PaddingValues(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Text(
                                        text = progress.statusMessage.ifBlank { "Ready to convert large URL lists." },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary,
                                    )
                                }
                            }

                            if (progress.isRunning) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    CosmicPillActionButton(
                                        text = if (progress.isPaused) stringResource(R.string.action_resume) else stringResource(R.string.action_pause),
                                        icon = if (progress.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                        onClick = viewModel::togglePauseBulk,
                                        accentColor = palette.primary,
                                        testTag = "bulk_pause_button",
                                        modifier = Modifier.weight(1f),
                                    )
                                    CosmicPillActionButton(
                                        text = stringResource(R.string.action_cancel),
                                        icon = Icons.Filled.Close,
                                        onClick = viewModel::cancelBulk,
                                        accentColor = palette.failed,
                                        testTag = "bulk_cancel_button",
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                // Bulk Input Box
                item(key = "bulk_input_card") {
                    GlassCard(contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Bulk URL List (supports 1,000s of links)",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                            OutlinedTextField(
                                value = bulkInput,
                                onValueChange = viewModel::onBulkInputChanged,
                                placeholder = {
                                    Text(
                                        text = "Paste hundreds or thousands of Facebook URLs here, or import a TXT / CSV file…",
                                        style = MonoUrlStyle,
                                        color = palette.textMuted,
                                    )
                                },
                                textStyle = MonoUrlStyle.copy(color = palette.textPrimary),
                                minLines = 4,
                                maxLines = 8,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = palette.inputBg,
                                    unfocusedContainerColor = palette.inputBg,
                                    focusedBorderColor = palette.accent,
                                    unfocusedBorderColor = palette.borderStart.copy(alpha = 0.4f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bulk_url_input"),
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                CosmicPillActionButton(
                                    text = stringResource(R.string.action_paste),
                                    icon = Icons.Filled.ContentPaste,
                                    onClick = viewModel::pasteIntoBulk,
                                    accentColor = palette.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                CosmicPillActionButton(
                                    text = "TXT",
                                    icon = Icons.Filled.UploadFile,
                                    onClick = { importTxtLauncher.launch(arrayOf("text/plain", "text/*")) },
                                    accentColor = palette.secondary,
                                    testTag = "bulk_import_txt_button",
                                    modifier = Modifier.weight(1f),
                                )
                                CosmicPillActionButton(
                                    text = "CSV",
                                    icon = Icons.Filled.Description,
                                    onClick = { importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/*")) },
                                    accentColor = palette.success,
                                    testTag = "bulk_import_csv_button",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            CosmicGradientButton(
                                text = "Start Bulk Conversion",
                                icon = Icons.Filled.Bolt,
                                onClick = { viewModel.startBulkConversion() },
                                enabled = !progress.isRunning,
                                testTag = "start_bulk_button",
                            )
                        }
                    }
                }

                // Bulk Result Toolbar
                if (bulkResults.isNotEmpty()) {
                    item(key = "bulk_actions") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        ) {
                            Surface(
                                onClick = viewModel::toggleBulkSelectAll,
                                shape = RoundedCornerShape(10.dp),
                                color = palette.cardBg,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    Icon(Icons.Filled.SelectAll, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_select_all), style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                                }
                            }
                            Surface(
                                onClick = viewModel::copyAllBulkClean,
                                shape = RoundedCornerShape(10.dp),
                                color = palette.success.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, palette.success.copy(alpha = 0.45f)),
                                modifier = Modifier.height(48.dp),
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
                            Surface(
                                onClick = viewModel::removeBulkDuplicates,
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
                                    Text(stringResource(R.string.action_remove_duplicates), style = MaterialTheme.typography.labelMedium, color = palette.duplicate)
                                }
                            }
                            Surface(
                                onClick = { exportSuccessLauncher.launch("fb_bulk_success.csv") },
                                shape = RoundedCornerShape(10.dp),
                                color = palette.primary.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_export_success), style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                                }
                            }
                            Surface(
                                onClick = { exportFailedLauncher.launch("fb_bulk_failed.csv") },
                                shape = RoundedCornerShape(10.dp),
                                color = palette.failed.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, palette.failed.copy(alpha = 0.45f)),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, tint = palette.failed, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_export_failed), style = MaterialTheme.typography.labelMedium, color = palette.failed)
                                }
                            }
                        }
                    }

                    items(
                        items = bulkResults,
                        key = { it.id },
                    ) { item ->
                        UrlResultCard(
                            item = item,
                            settings = settings,
                            onCopy = { viewModel.copyToClipboard(it) },
                            onOpen = { viewModel.openExternalUrl(context, it) },
                            showCheckbox = true,
                            onToggleSelect = { viewModel.toggleBulkItemSelection(item.id) },
                        )
                    }
                }

                item(key = "bulk_bottom_spacer") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun BulkMiniStatCard(
    label: String,
    count: Int,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCosmicPalette.current
    GlassCard(
        modifier = modifier,
        borderColors = listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0.2f)),
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.2f)),
            ) {
                Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(19.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = FileExportUtils.formatCompactCount(count),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
            )
        }
    }
}
