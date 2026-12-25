package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EffectLevel
import com.example.ui.theme.LocalEffectConfig
import com.example.ui.theme.LocalThemePalette
import com.example.ui.theme.StatusReady
import com.example.ui.theme.StatusWarning
import com.example.utils.LocalFeedbackController
import kotlin.math.cos
import kotlin.math.sin

private data class AmbientParticle(val xFrac: Float, val yFrac: Float, val radiusDp: Float, val phase: Float, val speed: Float)

/**
 * Dynamic ambient luxury backdrop synced with the active ThemePalette and EffectConfig.
 * Renders floating optical bokeh particles & drifting light halos when enabled.
 */
@Composable
fun ObsidianBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalThemePalette.current
    val effect = LocalEffectConfig.current

    val particles = remember {
        listOf(
            AmbientParticle(0.14f, 0.16f, 2.5f, 0.2f, 1.0f),
            AmbientParticle(0.82f, 0.12f, 3.0f, 1.3f, 0.8f),
            AmbientParticle(0.28f, 0.42f, 2.0f, 2.4f, 1.2f),
            AmbientParticle(0.72f, 0.56f, 2.8f, 0.8f, 0.9f),
            AmbientParticle(0.50f, 0.28f, 1.8f, 3.7f, 1.4f),
            AmbientParticle(0.18f, 0.78f, 2.6f, 4.9f, 1.1f),
            AmbientParticle(0.88f, 0.72f, 2.2f, 5.5f, 0.7f),
            AmbientParticle(0.60f, 0.86f, 3.2f, 1.9f, 1.0f)
        )
    }

    val animateBg = effect.level != EffectLevel.LOW && effect.particlesEnabled
    val duration = (8500f * effect.speed.durationMultiplier).toInt().coerceAtLeast(3000)

    val driftProgress = if (animateBg) {
        val transition = rememberInfiniteTransition(label = "backdrop_drift")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "drift_angle"
        )
        value
    } else 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.bgTop, palette.bgMid, palette.bgBottom)
                )
            )
            .drawBehind {
                if (effect.level != EffectLevel.LOW) {
                    val primaryX = size.width * (0.82f + 0.06f * sin(driftProgress))
                    val primaryY = size.height * (0.09f + 0.04f * cos(driftProgress))
                    val glowAlpha = if (palette.isDark) {
                        if (effect.level == EffectLevel.PREMIUM) 0.16f else 0.09f
                    } else 0.12f

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.primary.copy(alpha = glowAlpha), Color.Transparent),
                            center = Offset(primaryX, primaryY),
                            radius = size.width * 0.85f
                        ),
                        radius = size.width * 0.85f,
                        center = Offset(primaryX, primaryY)
                    )

                    val secX = size.width * (0.14f + 0.07f * cos(driftProgress * 0.8f))
                    val secY = size.height * (0.48f + 0.06f * sin(driftProgress * 0.8f))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.tertiary.copy(alpha = glowAlpha * 0.72f), Color.Transparent),
                            center = Offset(secX, secY),
                            radius = size.width * 0.9f
                        ),
                        radius = size.width * 0.9f,
                        center = Offset(secX, secY)
                    )

                    if (effect.particlesEnabled) {
                        particles.forEachIndexed { idx, p ->
                            val angle = driftProgress * p.speed + p.phase
                            val px = size.width * p.xFrac + sin(angle) * 18.dp.toPx()
                            val py = size.height * p.yFrac + cos(angle) * 24.dp.toPx()
                            val pColor = if (idx % 2 == 0) palette.primaryBright else palette.tertiary
                            val pAlpha = (0.18f + 0.18f * (0.5f + 0.5f * sin(angle))).coerceIn(0.08f, 0.40f)
                            drawCircle(
                                color = pColor.copy(alpha = pAlpha),
                                radius = p.radiusDp.dp.toPx(),
                                center = Offset(px, py)
                            )
                        }
                    }
                }
            }
    ) {
        content()
    }
}

/**
 * Dynamic 3D metallic glass card with theme-synced bevel, optional shimmer sweep,
 * spring touch tilt, click sound, and haptic pulse.
 */
@Composable
fun Glass3DCard(
    modifier: Modifier = Modifier,
    goldAccent: Boolean = false,
    cornerRadius: Dp? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalThemePalette.current
    val effect = LocalEffectConfig.current
    val feedback = LocalFeedbackController.current

    val effectiveRadius = cornerRadius ?: effect.cornerStyle.baseDp.dp
    val shape = RoundedCornerShape(effectiveRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val stiffnessVal = 480f / effect.speed.durationMultiplier
    val scale by animateFloatAsState(
        targetValue = if (pressed && effect.level != EffectLevel.LOW) 0.968f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = stiffnessVal),
        label = "card_press_scale"
    )
    val rotationX by animateFloatAsState(
        targetValue = if (pressed && effect.level == EffectLevel.PREMIUM) 3.0f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = stiffnessVal),
        label = "card_press_tilt"
    )

    val shimmerFrac = if (goldAccent && effect.shimmerEnabled && effect.level == EffectLevel.PREMIUM) {
        val transition = rememberInfiniteTransition(label = "card_shimmer")
        val v by transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (3800f * effect.speed.durationMultiplier).toInt().coerceAtLeast(1800),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_x"
        )
        v
    } else -1f

    val borderBrush = if (goldAccent) {
        Brush.linearGradient(
            listOf(
                palette.primaryBright.copy(alpha = 0.78f),
                palette.primaryDeep.copy(alpha = 0.30f),
                palette.secondary.copy(alpha = 0.22f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                palette.borderSubtle,
                palette.primary.copy(alpha = 0.16f),
                palette.borderSubtle
            )
        )
    }

    val surfaceBrush = Brush.verticalGradient(
        colors = listOf(
            palette.surfaceElevated.copy(alpha = if (effect.level == EffectLevel.LOW || !palette.isDark) 0.98f else 0.92f),
            palette.surface.copy(alpha = if (effect.level == EffectLevel.LOW || !palette.isDark) 0.98f else 0.88f)
        )
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.rotationX = rotationX
                cameraDistance = 12f * density
            }
            .then(
                if (effect.level == EffectLevel.PREMIUM) {
                    Modifier.shadow(
                        elevation = if (palette.isDark) 10.dp else 4.dp,
                        shape = shape,
                        ambientColor = Color.Black,
                        spotColor = if (goldAccent) palette.primary.copy(alpha = 0.32f) else palette.tertiary.copy(alpha = 0.18f)
                    )
                } else Modifier
            )
            .clip(shape)
            .background(surfaceBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(color = palette.primary.copy(alpha = 0.28f)),
                        onClick = {
                            feedback?.playTap()
                            onClick()
                        }
                    )
                } else Modifier
            )
    ) {
        if (effect.level != EffectLevel.LOW) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.TopCenter)
            ) {
                if (shimmerFrac in 0f..1f) {
                    val cx = size.width * shimmerFrac
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                palette.primaryBright.copy(alpha = 0.85f),
                                Color.Transparent
                            ),
                            startX = (cx - size.width * 0.28f),
                            endX = (cx + size.width * 0.28f)
                        ),
                        start = Offset(0f, 1.2f),
                        end = Offset(size.width, 1.2f),
                        strokeWidth = 3f
                    )
                } else {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                (if (goldAccent) palette.primaryBright else palette.secondary).copy(alpha = 0.42f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(0f, 1.2f),
                        end = Offset(size.width, 1.2f),
                        strokeWidth = 2f
                    )
                }
            }
        }
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun LuxuryTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actions: @Composable (() -> Unit)? = null
) {
    val palette = LocalThemePalette.current
    val feedback = LocalFeedbackController.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = {
                feedback?.playTap()
                onBack()
            },
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.surfaceElevated.copy(alpha = 0.88f))
                .border(1.dp, palette.borderSubtle, CircleShape)
                .testTag("top_bar_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Geri",
                tint = palette.primaryBright,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actions != null) {
            Spacer(modifier = Modifier.width(8.dp))
            actions()
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(13.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SafetyArchitectureBanner(modifier: Modifier = Modifier) {
    val palette = LocalThemePalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = StatusReady.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, StatusReady.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = "Güvenlik",
                tint = StatusReady,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Bağımsız Yardımcı Yazılım • Lazer atışı, enerji veya emniyet kontrolü yoktur.",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = palette.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ModelPendingNotice(
    moduleTitle: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalThemePalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = StatusWarning.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.40f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(text = "MODEL BEKLENİYOR", color = StatusWarning)
                Text(
                    text = moduleTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primaryBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Yerel yapay zekâ çıkarım modeli yüklü değildir. Sahte analiz veya tıbbi tanı üretilmez; gerçek piksel kalitesi (netlik, ışık, kontrast) ve kalibrasyon kontrolleri aktiftir.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted
            )
        }
    }
}

@Composable
fun GeminiActiveNotice(
    moduleTitle: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalThemePalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = palette.primary.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, palette.borderAccent)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(text = "GEMINI 4 HYDROGEN", color = StatusReady)
                Text(
                    text = moduleTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primaryBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "En iyi yapay zekâ modeli aktif (Otomatik yedek: Gemini 3.5 Flash-Lite). Görsel analiz yalnızca butona bastığınızda çalışır; tıbbi tanı vermez.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted
            )
        }
    }
}

@Composable
fun GoldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val palette = LocalThemePalette.current
    val effect = LocalEffectConfig.current
    val feedback = LocalFeedbackController.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && effect.level != EffectLevel.LOW) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 500f / effect.speed.durationMultiplier),
        label = "btn_scale"
    )

    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(palette.primaryDeep, palette.primaryBright, palette.primary))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF3A3A3A), Color(0xFF4A4A4A)))
    }
    val shape = RoundedCornerShape((effect.cornerStyle.baseDp * 0.78f).dp)
    val contentColor = if (enabled) {
        if (palette.isDark) Color(0xFF06080C) else Color.White
    } else palette.onSurfaceMuted

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(brush)
            .border(
                width = 1.dp,
                color = if (enabled) palette.primaryBright.copy(alpha = 0.75f) else palette.borderSubtle,
                shape = shape
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White.copy(alpha = 0.35f)),
                onClick = {
                    feedback?.playConfirm()
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalThemePalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.primary)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    letterSpacing = 1.1.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.primary
            )
        }
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                color = palette.onSurfaceMuted
            )
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalThemePalette.current
    Glass3DCard(modifier = modifier.fillMaxWidth(), contentPadding = 24.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = 0.14f))
                    .border(1.dp, palette.borderAccent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = palette.onBackground)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                GoldPrimaryButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}
