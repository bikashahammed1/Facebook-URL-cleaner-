package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ProcessingSessionEntity
import com.example.domain.AppSettings
import com.example.domain.HistoryRangeFilter
import com.example.ui.MainViewModel
import com.example.ui.SessionDetailState
import com.example.ui.components.CosmicConfirmDialog
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.CosmicPillActionButton
import com.example.ui.components.CosmicScreenHeader
import com.example.ui.components.GlassCard
import com.example.ui.components.UrlResultCard
import com.example.ui.theme.LocalCosmicPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    sessions: List<ProcessingSessionEntity>,
    activeFilter: HistoryRangeFilter,
    selectedDetail: SessionDetailState?,
    settings: AppSettings,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onRestoredToHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCosmicPalette.current
    val context = LocalContext.current
    var showClearConfirm by remember { mutableStateOf(false) }
    var sessionToExportId by remember { mutableStateOf<Long?>(null) }

    val exportSessionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val id = sessionToExportId
        if (uri != null && id != null) {
            viewModel.exportSessionCsvToUri(uri, id)
        }
        sessionToExportId = null
    }

    if (showClearConfirm) {
        CosmicConfirmDialog(
            title = "Clear All History?",
            message = "This will permanently delete all saved processing sessions from this device.",
            confirmText = "Clear All",
            isDestructive = true,
            onConfirm = {
                showClearConfirm = false
                viewModel.clearAllHistory()
            },
            onDismiss = { showClearConfirm = false },
        )
    }

    if (selectedDetail != null) {
        SessionDetailDialog(
            detail = selectedDetail,
            settings = settings,
            onDismiss = viewModel::dismissSessionDetail,
            onRestore = {
                viewModel.restoreSessionToHome(selectedDetail)
                onRestoredToHome()
            },
            onCopyAll = { viewModel.copySessionCleanUrls(selectedDetail.items) },
            onExport = {
                sessionToExportId = selectedDetail.session.id
                exportSessionLauncher.launch("fb_session_${selectedDetail.session.id}.csv")
            },
            onDelete = { viewModel.deleteHistorySession(selectedDetail.session.id) },
            onCopyItem = { viewModel.copyToClipboard(it) },
            onOpenItem = { viewModel.openExternalUrl(context, it) },
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        CosmicScreenHeader(
            title = stringResource(R.string.title_history),
            onBack = onBack,
            trailing = {
                if (sessions.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.failed.copy(alpha = 0.16f))
                            .testTag("history_clear_icon_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.action_clear_history),
                            tint = palette.failed,
                        )
                    }
                }
            },
        )

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 14.dp),
            ) {
                // Range Filter Pills (All | Today | This Week | This Month)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                ) {
                    HistoryRangeFilter.entries.forEach { filter ->
                        val selected = activeFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setHistoryFilter(filter) },
                            label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = palette.cardBg,
                                labelColor = palette.textSecondary,
                                selectedContainerColor = palette.secondary.copy(alpha = 0.45f),
                                selectedLabelColor = Color.White,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = palette.borderStart.copy(alpha = 0.35f),
                                selectedBorderColor = palette.accent,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (sessions.isEmpty()) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 36.dp, horizontal = 20.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = palette.accent.copy(alpha = 0.7f),
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.msg_no_history),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Convert Facebook URLs from Home or Bulk Converter and sessions are automatically saved locally.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 12.dp),
                    ) {
                        items(
                            items = sessions,
                            key = { it.id },
                        ) { session ->
                            HistorySessionCard(
                                session = session,
                                onClick = { viewModel.openSessionDetail(session) },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    CosmicGradientButton(
                        text = stringResource(R.string.action_clear_history),
                        icon = Icons.Filled.Delete,
                        showTrailingArrow = false,
                        onClick = { showClearConfirm = true },
                        testTag = "clear_all_history_button",
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HistorySessionCard(
    session: ProcessingSessionEntity,
    onClick: () -> Unit,
) {
    val palette = LocalCosmicPalette.current
    val dateText = remember(session.timestampMs) {
        SimpleDateFormat("MMM dd, yyyy  •  hh:mm a", Locale.getDefault()).format(Date(session.timestampMs))
    }

    GlassCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.primary.copy(alpha = 0.22f))
                    .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = palette.textSecondary)) {
                            append("Total: ${session.totalCount}  |  ")
                        }
                        withStyle(SpanStyle(color = palette.success, fontWeight = FontWeight.SemiBold)) {
                            append("Success: ${session.successCount}")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = palette.failed, fontWeight = FontWeight.SemiBold)) {
                            append("Failed: ${session.failedCount}")
                        }
                        withStyle(SpanStyle(color = palette.textMuted)) {
                            append("  |  ")
                        }
                        withStyle(SpanStyle(color = palette.duplicate, fontWeight = FontWeight.SemiBold)) {
                            append("Duplicate: ${session.duplicateCount}")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = "View session details",
                tint = palette.accent,
            )
        }
    }
}

@Composable
private fun SessionDetailDialog(
    detail: SessionDetailState,
    settings: AppSettings,
    onDismiss: () -> Unit,
    onRestore: () -> Unit,
    onCopyAll: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onCopyItem: (String) -> Unit,
    onOpenItem: (String) -> Unit,
) {
    val palette = LocalCosmicPalette.current
    val dateText = remember(detail.session.timestampMs) {
        SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(Date(detail.session.timestampMs))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = Color(0xF5080B22),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.86f)
                .border(1.2.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Session Details",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "$dateText • ${detail.items.size} URLs",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = palette.textPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    CosmicPillActionButton(
                        text = stringResource(R.string.action_restore_session),
                        icon = Icons.Filled.Restore,
                        onClick = onRestore,
                        accentColor = palette.accent,
                    )
                    CosmicPillActionButton(
                        text = stringResource(R.string.action_copy_all),
                        icon = Icons.Filled.ContentCopy,
                        onClick = onCopyAll,
                        accentColor = palette.success,
                    )
                    CosmicPillActionButton(
                        text = "CSV",
                        icon = Icons.Filled.Download,
                        onClick = onExport,
                        accentColor = palette.primary,
                    )
                    CosmicPillActionButton(
                        text = "Delete",
                        icon = Icons.Filled.Delete,
                        onClick = onDelete,
                        accentColor = palette.failed,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(detail.items, key = { it.id }) { item ->
                        UrlResultCard(
                            item = item,
                            settings = settings,
                            onCopy = onCopyItem,
                            onOpen = onOpenItem,
                        )
                    }
                }
            }
        }
    }
}
