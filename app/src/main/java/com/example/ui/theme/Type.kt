package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val MontserratFamily = FontFamily(
    Font(R.font.montserrat, FontWeight.Normal),
    Font(R.font.montserrat, FontWeight.Medium),
    Font(R.font.montserrat, FontWeight.SemiBold),
    Font(R.font.montserrat, FontWeight.Bold)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val OutfitFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

val PlayfairDisplayFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.Medium),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

fun AppFontChoice.toDisplayFamily(): FontFamily = when (this) {
    AppFontChoice.PLUS_JAKARTA -> MontserratFamily
    AppFontChoice.MONTSERRAT -> MontserratFamily
    AppFontChoice.OUTFIT -> OutfitFamily
    AppFontChoice.PLAYFAIR -> PlayfairDisplayFamily
    AppFontChoice.JETBRAINS -> JetBrainsMonoFamily
}

fun AppFontChoice.toBodyFamily(): FontFamily = when (this) {
    AppFontChoice.PLUS_JAKARTA -> PlusJakartaSansFamily
    AppFontChoice.MONTSERRAT -> MontserratFamily
    AppFontChoice.OUTFIT -> OutfitFamily
    AppFontChoice.PLAYFAIR -> PlusJakartaSansFamily
    AppFontChoice.JETBRAINS -> JetBrainsMonoFamily
}

fun buildAlexPlusTypography(
    fontChoice: AppFontChoice = AppFontChoice.PLUS_JAKARTA,
    fontScale: Float = 1.0f,
    boldEmphasis: Boolean = false
): Typography {
    val display = fontChoice.toDisplayFamily()
    val body = fontChoice.toBodyFamily()
    // Global scaling is applied via LocalDensity in AlexPlusLaserTheme so all text (including custom sp sizes) scales once cleanly.
    val s = 1.0f
    val bodyW = if (boldEmphasis) FontWeight.Medium else FontWeight.Normal
    val medW = if (boldEmphasis) FontWeight.Bold else FontWeight.SemiBold

    return Typography(
        displayLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = (36f * s).sp,
            lineHeight = (42f * s).sp,
            letterSpacing = 1.8.sp
        ),
        displayMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (28f * s).sp,
            lineHeight = (34f * s).sp,
            letterSpacing = 1.1.sp
        ),
        headlineLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (24f * s).sp,
            lineHeight = (30f * s).sp,
            letterSpacing = 0.4.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (20f * s).sp,
            lineHeight = (26f * s).sp,
            letterSpacing = 0.3.sp
        ),
        titleLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18f * s).sp,
            lineHeight = (24f * s).sp,
            letterSpacing = 0.2.sp
        ),
        titleMedium = TextStyle(
            fontFamily = body,
            fontWeight = medW,
            fontSize = (15f * s).sp,
            lineHeight = (21f * s).sp,
            letterSpacing = 0.15.sp
        ),
        titleSmall = TextStyle(
            fontFamily = body,
            fontWeight = if (boldEmphasis) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = (13f * s).sp,
            lineHeight = (18f * s).sp,
            letterSpacing = 0.15.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = bodyW,
            fontSize = (15f * s).sp,
            lineHeight = (22f * s).sp,
            letterSpacing = 0.15.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = bodyW,
            fontSize = (13f * s).sp,
            lineHeight = (19f * s).sp,
            letterSpacing = 0.15.sp
        ),
        bodySmall = TextStyle(
            fontFamily = body,
            fontWeight = bodyW,
            fontSize = (11f * s).sp,
            lineHeight = (16f * s).sp,
            letterSpacing = 0.2.sp
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = medW,
            fontSize = (13f * s).sp,
            lineHeight = (18f * s).sp,
            letterSpacing = 0.4.sp
        ),
        labelMedium = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11f * s).sp,
            lineHeight = (15f * s).sp,
            letterSpacing = 0.5.sp
        ),
        labelSmall = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (10f * s).sp,
            lineHeight = (13f * s).sp,
            letterSpacing = 0.4.sp
        )
    )
}

val AlexPlusTypography = buildAlexPlusTypography()
