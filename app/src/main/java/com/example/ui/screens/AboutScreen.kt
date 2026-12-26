package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.MainViewModel
import com.example.ui.components.AppLogoBadge
import com.example.ui.components.CosmicPillActionButton
import com.example.ui.components.CosmicScreenHeader
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalCosmicPalette

@Composable
fun AboutScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCosmicPalette.current
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxSize()) {
        CosmicScreenHeader(
            title = stringResource(R.string.title_about_app),
            onBack = onBack,
        )

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 28.dp, horizontal = 20.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppLogoBadge(size = 86.dp)
                        Spacer(modifier = Modifier.height(16.dp))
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
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.version_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.copyright_notice),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.accent,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(palette.primary.copy(alpha = 0.28f), palette.accent.copy(alpha = 0.28f))
                                    )
                                )
                                .border(1.dp, palette.accent.copy(alpha = 0.5f), CircleShape)
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = "Clean  •  Convert  •  Share",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary,
                            )
                        }
                    }
                }

                // Core Guarantees
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Built for Speed, Accuracy & Privacy",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        AboutFeatureRow(
                            icon = Icons.Filled.OfflinePin,
                            title = "100% Offline Processing",
                            subtitle = "All URL parsing, redirect extraction, and Room history stay strictly on your device.",
                        )
                        AboutFeatureRow(
                            icon = Icons.Filled.Security,
                            title = "Safe Domain Validation",
                            subtitle = "Rejects unsafe schemes and non-Facebook external redirect targets automatically.",
                        )
                        AboutFeatureRow(
                            icon = Icons.Filled.Bolt,
                            title = "Bulk-Ready Engine",
                            subtitle = "Processes thousands of links in background batches with pause, resume, and CSV export.",
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CosmicPillActionButton(
                        text = "Share App Info",
                        icon = Icons.Filled.Share,
                        onClick = {
                            viewModel.shareText(
                                context,
                                "Facebook URL Cleaner — Smart Redirect to Direct Link Converter (v1.0.0) by Bikash Ahammed",
                                title = "Share App Info",
                            )
                        },
                        accentColor = palette.accent,
                        modifier = Modifier.weight(1f),
                    )
                    CosmicPillActionButton(
                        text = "Copy Credit",
                        icon = Icons.Filled.ContentCopy,
                        onClick = { viewModel.copyToClipboard("Bikash Ahammed — Facebook URL Cleaner v1.0.0") },
                        accentColor = palette.primary,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun AboutFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    val palette = LocalCosmicPalette.current
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.accent.copy(alpha = 0.16f)),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
    }
}
