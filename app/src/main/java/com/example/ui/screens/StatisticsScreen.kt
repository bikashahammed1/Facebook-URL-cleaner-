package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DailyActivityPoint
import com.example.domain.FileExportUtils
import com.example.ui.StatsSnapshot
import com.example.ui.components.CosmicScreenHeader
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalCosmicPalette
import java.util.Locale

@Composable
fun StatisticsScreen(
    stats: StatsSnapshot,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCosmicPalette.current
    val animatedRate by animateFloatAsState(
        targetValue = (stats.successRatePercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (palette.animationsEnabled) 900 else 0),
        label = "success_rate_sweep",
    )

    Column(modifier = modifier.fillMaxSize()) {
        CosmicScreenHeader(
            title = stringResource(R.string.title_statistics),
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
                        imageVector = Icons.Filled.BarChart,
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
                // 4 Compact KPI Tiles Row (matches screenshot!)
                item(key = "stats_kpis") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StatsMiniKpi("Total", stats.totalProcessed, Icons.Filled.Link, palette.primary, Modifier.weight(1f))
                        StatsMiniKpi("Success", stats.totalSuccess, Icons.Filled.CheckCircle, palette.success, Modifier.weight(1f))
                        StatsMiniKpi("Failed", stats.totalFailed, Icons.Filled.Error, palette.failed, Modifier.weight(1f))
                        StatsMiniKpi("Duplicate", stats.totalDuplicate, Icons.Filled.Layers, palette.duplicate, Modifier.weight(1f))
                    }
                }

                // Glowing Success Rate Circular Ring Gauge
                item(key = "stats_gauge") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = listOf(palette.success.copy(alpha = 0.45f), palette.accent.copy(alpha = 0.35f)),
                        contentPadding = PaddingValues(vertical = 24.dp, horizontal = 16.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(210.dp),
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 18.dp.toPx()
                                    val inset = strokeWidth / 2f + 6.dp.toPx()
                                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                                    val topLeft = Offset(inset, inset)

                                    // Background track
                                    drawArc(
                                        color = Color(0xFF1D234A),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                    )

                                    if (animatedRate > 0f) {
                                        // Subtle outer glow ring
                                        drawArc(
                                            brush = Brush.sweepGradient(
                                                listOf(palette.success, palette.accent, palette.secondary, palette.success)
                                            ),
                                            startAngle = -90f,
                                            sweepAngle = animatedRate * 360f,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = String.format(Locale.US, "%.1f%%", stats.successRatePercent),
                                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Success Rate",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Last 7 Days Activity Bar Chart
                item(key = "stats_daily_chart") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Last 7 Days Activity",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${stats.weeklyTotal} URLs",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                )
                            }

                            DailyBarChart(
                                points = stats.dailyActivity,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp),
                            )
                        }
                    }
                }

                // Weekly Processing Breakdown Card
                item(key = "stats_weekly_summary") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.TrendingUp,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                                Text(
                                    text = "Activity Summary",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                            }

                            val todayPoint = stats.dailyActivity.lastOrNull()
                            SummaryStatRow("Today Processed", "${todayPoint?.totalProcessed ?: 0} URLs", palette.accent)
                            SummaryStatRow("Last 7 Days Total", "${stats.weeklyTotal} URLs", palette.primary)
                            SummaryStatRow("Saved Sessions", "${stats.sessionCount}", palette.secondary)
                            SummaryStatRow(
                                "Clean Link Yield",
                                "${stats.totalSuccess} / ${stats.totalProcessed}",
                                palette.success,
                            )
                        }
                    }
                }

                if (stats.totalProcessed == 0) {
                    item(key = "stats_empty_hint") {
                        Text(
                            text = "Convert Facebook URLs on the Home or Bulk Converter screen to populate live charts and statistics.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                }

                item(key = "stats_bottom_spacer") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun StatsMiniKpi(
    label: String,
    value: Int,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCosmicPalette.current
    GlassCard(
        modifier = modifier,
        borderColors = listOf(accent.copy(alpha = 0.5f), accent.copy(alpha = 0.16f)),
        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = 0.18f)),
            ) {
                Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(17.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = FileExportUtils.formatCompactCount(value),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DailyBarChart(
    points: List<DailyActivityPoint>,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCosmicPalette.current
    val maxVal = (points.maxOfOrNull { it.totalProcessed } ?: 0).coerceAtLeast(1)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val count = points.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.52f).coerceAtMost(32.dp.toPx())
            val maxBarHeight = size.height - 8.dp.toPx()

            points.forEachIndexed { index, point ->
                val centerX = slotWidth * index + slotWidth / 2f
                val left = centerX - barWidth / 2f

                // Track background bar
                drawRoundRect(
                    color = Color(0xFF182046).copy(alpha = 0.65f),
                    topLeft = Offset(left, 4.dp.toPx()),
                    size = Size(barWidth, maxBarHeight),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )

                val ratio = (point.totalProcessed.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val barHeight = if (point.totalProcessed > 0) (ratio * maxBarHeight).coerceAtLeast(10.dp.toPx()) else 0f
                if (barHeight > 0f) {
                    val top = 4.dp.toPx() + (maxBarHeight - barHeight)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(palette.accent, palette.primary, palette.secondary),
                            startY = top,
                            endY = top + barHeight,
                        ),
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth(),
        ) {
            points.forEach { point ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = point.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                    )
                    if (point.totalProcessed > 0) {
                        Text(
                            text = FileExportUtils.formatCompactCount(point.totalProcessed),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatRow(label: String, value: String, valueColor: Color) {
    val palette = LocalCosmicPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.inputBg.copy(alpha = 0.6f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
        )
    }
}
