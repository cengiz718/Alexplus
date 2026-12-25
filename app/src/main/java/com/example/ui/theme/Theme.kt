package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.utils.FeedbackManager
import com.example.utils.LocalFeedbackController

enum class EffectLevel(val labelTr: String) {
    PREMIUM("Yüksek (3D & Parıltı)"),
    BALANCED("Dengeli"),
    LOW("Performans (Hafif)")
}

data class EffectConfig(
    val level: EffectLevel = EffectLevel.PREMIUM,
    val speed: AnimationSpeed = AnimationSpeed.NORMAL,
    val particlesEnabled: Boolean = true,
    val shimmerEnabled: Boolean = true,
    val cornerStyle: CardCornerStyle = CardCornerStyle.MODERN,
    val showLiveClock: Boolean = true,
    val showSafetyBanner: Boolean = true,
    val showModuleBadges: Boolean = true
)

val LocalEffectLevel = staticCompositionLocalOf { EffectLevel.PREMIUM }
val LocalEffectConfig = staticCompositionLocalOf { EffectConfig() }
val LocalThemePalette = staticCompositionLocalOf { AppThemePreset.OBSIDIAN_GOLD.palette }

@Composable
fun AlexPlusLaserTheme(
    themePreset: AppThemePreset = AppThemePreset.OBSIDIAN_GOLD,
    fontChoice: AppFontChoice = AppFontChoice.PLUS_JAKARTA,
    fontScale: Float = 1.0f,
    boldEmphasis: Boolean = false,
    effectConfig: EffectConfig = EffectConfig(),
    feedbackManager: FeedbackManager? = null,
    content: @Composable () -> Unit
) {
    val palette = themePreset.palette
    val colorScheme = remember(themePreset) { palette.toColorScheme() }
    val clampedScale = fontScale.coerceIn(0.75f, 1.60f)
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, clampedScale) {
        Density(
            density = baseDensity.density,
            fontScale = (baseDensity.fontScale * clampedScale).coerceIn(0.7f, 2.1f)
        )
    }
    val typography = remember(fontChoice, boldEmphasis) {
        buildAlexPlusTypography(fontChoice, 1.0f, boldEmphasis)
    }
    val shapes = remember(effectConfig.cornerStyle) {
        val b = effectConfig.cornerStyle.baseDp
        Shapes(
            extraSmall = RoundedCornerShape((b * 0.45f).dp),
            small = RoundedCornerShape((b * 0.7f).dp),
            medium = RoundedCornerShape(b.dp),
            large = RoundedCornerShape((b * 1.3f).dp),
            extraLarge = RoundedCornerShape((b * 1.6f).dp)
        )
    }

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalEffectLevel provides effectConfig.level,
        LocalEffectConfig provides effectConfig,
        LocalThemePalette provides palette,
        LocalFeedbackController provides feedbackManager
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
