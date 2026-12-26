package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppSettings
import com.example.domain.ConversionStatus
import com.example.domain.UrlResultItem
import com.example.ui.theme.LocalCosmicPalette
import com.example.ui.theme.MonoUrlStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UrlResultCard(
    item: UrlResultItem,
    settings: AppSettings,
    onCopy: (String) -> Unit,
    onOpen: (String) -> Unit,
    onRemove: (() -> Unit)? = null,
    showCheckbox: Boolean = false,
    onToggleSelect: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCosmicPalette.current
    val statusColor = when (item.status) {
        ConversionStatus.SUCCESS -> palette.success
        ConversionStatus.FAILED -> palette.failed
        ConversionStatus.DUPLICATE -> palette.duplicate
    }
    val statusIcon = when (item.status) {
        ConversionStatus.SUCCESS -> Icons.Filled.CheckCircle
        ConversionStatus.FAILED -> Icons.Filled.Error
        ConversionStatus.DUPLICATE -> Icons.Filled.Layers
    }
    val timestampText = remember(item.timestampMs) {
        SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(item.timestampMs))
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColors = listOf(
            statusColor.copy(alpha = 0.4f),
            palette.borderEnd.copy(alpha = 0.2f),
        ),
        contentPadding = PaddingValues(12.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top row: checkbox (optional) + source tag + status badge + remove
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (showCheckbox && onToggleSelect != null) {
                    Checkbox(
                        checked = item.selected,
                        onCheckedChange = { onToggleSelect() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = palette.accent,
                            uncheckedColor = palette.textMuted,
                            checkmarkColor = Color(0xFF031018),
                        ),
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.cardElevated)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = item.sourceType.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                    )
                }
                if (settings.showTimestamps) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = timestampText,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (settings.showStatus) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.16f))
                            .border(1.dp, statusColor.copy(alpha = 0.5f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = item.status.label,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = item.status.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusColor,
                        )
                    }
                }
            }

            // Original URL
            if (settings.showOriginalUrl) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.col_original_url),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                )
                Text(
                    text = item.originalUrl.ifBlank { "(empty)" },
                    style = MonoUrlStyle,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Clean Facebook URL or Error Reason
            if (settings.showConvertedUrl) {
                Spacer(modifier = Modifier.height(6.dp))
                if (item.cleanUrl.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.col_clean_url),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                    )
                    Text(
                        text = item.cleanUrl,
                        style = MonoUrlStyle.copy(fontWeight = FontWeight.Medium),
                        color = if (item.status == ConversionStatus.DUPLICATE) palette.duplicate else palette.success,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (item.reason.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.status == ConversionStatus.FAILED) palette.failed else palette.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Action Buttons row (respecting Settings visibility and 48.dp touch targets)
            val hasCleanUrl = item.cleanUrl.isNotBlank()
            if ((hasCleanUrl && (settings.showCopyButtons || settings.showOpenButtons)) || onRemove != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (hasCleanUrl && settings.showCopyButtons) {
                        Surface(
                            onClick = { onCopy(item.cleanUrl) },
                            shape = RoundedCornerShape(10.dp),
                            color = palette.primary.copy(alpha = 0.22f),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .border(1.dp, palette.primary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .testTag("result_copy_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_url),
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_copy),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (hasCleanUrl && settings.showOpenButtons) {
                        Surface(
                            onClick = { onOpen(item.cleanUrl) },
                            shape = RoundedCornerShape(10.dp),
                            color = palette.accent.copy(alpha = 0.16f),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .border(1.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .testTag("result_open_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = stringResource(R.string.cd_open_facebook),
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_open),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (onRemove != null) {
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.failed.copy(alpha = 0.16f))
                                .testTag("result_remove_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.cd_remove_result),
                                tint = palette.failed,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
