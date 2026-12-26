package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.AppThemePreset
import com.example.domain.WallpaperChoice
import com.example.ui.theme.LocalCosmicPalette
import kotlin.math.sin

data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
fun CosmicBackground(
    wallpaperChoice: WallpaperChoice,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalCosmicPalette.current
    val wallpaperRes = remember(palette.preset, wallpaperChoice) {
        when (wallpaperChoice) {
            WallpaperChoice.THEME_DEFAULT -> when (palette.preset) {
                AppThemePreset.DARK_COSMIC -> R.drawable.img_cosmic_wallpaper
                AppThemePreset.PURPLE_GALAXY -> R.drawable.img_purple_galaxy
                AppThemePreset.BLUE_NEBULA -> R.drawable.img_blue_nebula
                AppThemePreset.CYAN_NEON -> R.drawable.img_cyan_neon
                AppThemePreset.AMOLED_BLACK -> null
            }
            WallpaperChoice.COSMIC_GALAXY -> R.drawable.img_cosmic_wallpaper
            WallpaperChoice.PURPLE_NEBULA -> R.drawable.img_purple_galaxy
            WallpaperChoice.BLUE_NEBULA -> R.drawable.img_blue_nebula
            WallpaperChoice.CYAN_AURORA -> R.drawable.img_cyan_neon
            WallpaperChoice.NONE -> null
        }
    }

    val previewPainter = if (LocalInspectionMode.current && wallpaperRes != null) {
        painterResource(wallpaperRes)
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        if (wallpaperRes != null && palette.wallpaperOpacity > 0.01f) {
            AsyncImage(
                model = wallpaperRes,
                contentDescription = stringResource(R.string.cd_cosmic_wallpaper),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(palette.wallpaperOpacity),
            )
            // Subtle readability vignette
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to palette.background.copy(alpha = 0.25f),
                                0.4f to palette.background.copy(alpha = 0.48f),
                                0.85f to palette.background.copy(alpha = 0.62f),
                                1.0f to palette.background.copy(alpha = 0.82f),
                            )
                        )
                    )
            )
        }

        if (palette.animationsEnabled && palette.preset != AppThemePreset.AMOLED_BLACK) {
            StarfieldOverlay(glowIntensity = palette.glowIntensity)
        }

        content()
    }
}

@Composable
private fun StarfieldOverlay(glowIntensity: Float) {
    val transition = rememberInfiniteTransition(label = "starfield")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "twinkle",
    )

    val stars = remember {
        listOf(
            Triple(0.12f, 0.08f, 2.2f),
            Triple(0.84f, 0.11f, 1.8f),
            Triple(0.28f, 0.18f, 1.5f),
            Triple(0.71f, 0.22f, 2.0f),
            Triple(0.08f, 0.36f, 1.6f),
            Triple(0.92f, 0.31f, 2.4f),
            Triple(0.19f, 0.54f, 1.4f),
            Triple(0.88f, 0.58f, 1.9f),
            Triple(0.09f, 0.76f, 2.1f),
            Triple(0.78f, 0.82f, 1.6f),
            Triple(0.45f, 0.06f, 1.4f),
            Triple(0.56f, 0.42f, 1.2f),
        )
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val alphaFactor = 0.22f + (glowIntensity * 0.45f)
        stars.forEachIndexed { idx, (fx, fy, radius) ->
            val twinkle = 0.45f + 0.55f * ((sin(phase + idx * 1.15f) + 1f) * 0.5f)
            drawCircle(
                color = Color.White.copy(alpha = (twinkle * alphaFactor).coerceIn(0f, 0.75f)),
                radius = radius * density,
                center = Offset(size.width * fx, size.height * fy),
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    borderColors: List<Color>? = null,
    backgroundColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalCosmicPalette.current
    val glow = palette.glowIntensity
    val colors = borderColors ?: listOf(
        palette.borderStart.copy(alpha = 0.35f + 0.4f * glow),
        palette.borderEnd.copy(alpha = 0.25f + 0.35f * glow),
    )
    val fill = backgroundColor ?: palette.cardBg
    val borderBrush = Brush.linearGradient(colors)

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(
                if (glow > 0.2f) {
                    Modifier.shadow(
                        elevation = (glow * 10).dp,
                        shape = shape,
                        ambientColor = colors.first().copy(alpha = 0.35f),
                        spotColor = colors.last().copy(alpha = 0.3f),
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(fill)
            .border(BorderStroke(1.2.dp, borderBrush), shape)
            .then(clickMod)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun AppLogoBadge(
    size: Dp = 64.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCosmicPalette.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_launcher_art)
    } else {
        null
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size + 8.dp)
            .shadow(
                elevation = (12 * palette.glowIntensity + 4).dp,
                shape = CircleShape,
                ambientColor = palette.secondary,
                spotColor = palette.accent,
            )
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(palette.secondary.copy(alpha = 0.8f), palette.accent.copy(alpha = 0.8f))
                )
            )
            .padding(2.dp)
            .clip(CircleShape)
            .background(Color(0xFF02082A)),
    ) {
        AsyncImage(
            model = R.drawable.ic_launcher_art,
            contentDescription = stringResource(R.string.cd_app_logo),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
        )
    }
}

@Composable
fun CosmicStatTile(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCosmicPalette.current
    GlassCard(
        modifier = modifier,
        borderColors = listOf(
            accentColor.copy(alpha = 0.45f + 0.35f * palette.glowIntensity),
            accentColor.copy(alpha = 0.16f + 0.2f * palette.glowIntensity),
        ),
        backgroundColor = palette.cardBg,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.18f))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun CosmicGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    showTrailingArrow: Boolean = true,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    val palette = LocalCosmicPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && palette.animationsEnabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "btn_scale",
    )
    val shape = RoundedCornerShape(28.dp)

    val brush = if (enabled) {
        Brush.horizontalGradient(
            listOf(palette.gradientStart, palette.gradientMid, palette.gradientEnd)
        )
    } else {
        Brush.horizontalGradient(
            listOf(Color(0xFF282E4A), Color(0xFF282E4A))
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .fillMaxWidth()
            .height(54.dp)
            .then(
                if (enabled && palette.glowIntensity > 0.1f) {
                    Modifier.shadow(
                        elevation = (14 * palette.glowIntensity).dp,
                        shape = shape,
                        ambientColor = palette.gradientStart,
                        spotColor = palette.gradientEnd,
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(brush)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (enabled) 0.28f else 0.08f),
                shape = shape,
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White.copy(alpha = 0.35f)),
                onClick = onClick,
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 20.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = if (enabled) 1f else 0.5f),
                    modifier = Modifier.size(21.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = if (enabled) 1f else 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showTrailingArrow) {
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = if (enabled) 0.95f else 0.45f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun CosmicPillActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    testTag: String? = null,
) {
    val palette = LocalCosmicPalette.current
    val tint = accentColor ?: palette.accent
    val shape = RoundedCornerShape(12.dp)

    Surface(
        onClick = onClick,
        shape = shape,
        color = palette.cardElevated.copy(alpha = 0.85f),
        border = BorderStroke(
            width = 1.dp,
            color = tint.copy(alpha = 0.35f + 0.25f * palette.glowIntensity),
        ),
        modifier = modifier
            .height(48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun CosmicScreenHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val palette = LocalCosmicPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("header_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = palette.textPrimary,
                )
            }
        } else {
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
        )
        if (trailing != null) {
            trailing()
        } else {
            Spacer(modifier = Modifier.width(12.dp))
        }
    }
}

@Composable
fun CosmicBottomBar(
    items: List<NavTabItem>,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCosmicPalette.current
    Surface(
        color = palette.navBarBg,
        border = BorderStroke(
            width = 1.dp,
            color = Brush.horizontalGradient(
                listOf(
                    palette.borderStart.copy(alpha = 0.25f),
                    palette.accent.copy(alpha = 0.5f),
                    palette.borderEnd.copy(alpha = 0.25f),
                )
            ).let { Color.Transparent },
        ),
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                palette.borderStart.copy(alpha = 0.25f),
                                palette.accent.copy(alpha = 0.55f),
                                palette.borderEnd.copy(alpha = 0.25f),
                            )
                        )
                    )
            )
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                items.forEach { item ->
                    val selected = currentRoute == item.route
                    val tint = if (selected) palette.accent else palette.textMuted
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) palette.accent.copy(alpha = 0.14f) else Color.Transparent
                            )
                            .clickable { onNavigate(item.route) }
                            .testTag(item.testTag)
                            .padding(vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = tint,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CosmicConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false,
) {
    val palette = LocalCosmicPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0E1335),
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (isDestructive) palette.failed else palette.accent
                ),
            ) {
                Text(confirmText, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = palette.textSecondary),
            ) {
                Text("Cancel")
            }
        },
    )
}
