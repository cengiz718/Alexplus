package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class ClickSoundStyle(val labelTr: String, val descTr: String) {
    CRYSTAL("Kristal Optik", "İnce ve parlak cam tınısı"),
    TECH_TICK("Teknoloji Tik", "Kısa hassas dijital dokunuş"),
    SOFT_CHIME("Yumuşak Tını", "Zarif klinik zil sesi"),
    MECHANICAL("Mekanik Tık", "Tok premium şalter hissi")
}

enum class AnimationSpeed(val labelTr: String, val durationMultiplier: Float) {
    SLOW("Yavaş & Sakin", 1.45f),
    NORMAL("Normal", 1.0f),
    FAST("Hızlı & Dinamik", 0.65f)
}

enum class CardCornerStyle(val labelTr: String, val baseDp: Float) {
    SHARP("Keskin Teknik", 10f),
    MODERN("Modern Yuvarlak", 18f),
    SOFT("Ekstra Yumuşak", 26f)
}

enum class AppFontChoice(val labelTr: String, val descTr: String) {
    PLUS_JAKARTA("Modern Geometrik", "Plus Jakarta Sans — temiz ve dengeli"),
    MONTSERRAT("Lüks Başlık", "Montserrat — güçlü ve keskin"),
    OUTFIT("Teknolojik", "Outfit — fütüristik cihaz görünümü"),
    PLAYFAIR("Klasik Serif", "Playfair Display — zarif editoryal"),
    JETBRAINS("Teknik Mono", "JetBrains Mono — laboratuvar tipi")
}

data class ThemePalette(
    val id: String,
    val nameTr: String,
    val subtitleTr: String,
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHighlight: Color,
    val primary: Color,
    val primaryBright: Color,
    val primaryDeep: Color,
    val secondary: Color,
    val onBackground: Color,
    val onSurfaceMuted: Color,
    val borderSubtle: Color,
    val borderAccent: Color,
    val tertiary: Color
) {
    fun toColorScheme(): ColorScheme {
        return if (isDark) {
            darkColorScheme(
                primary = primary,
                onPrimary = Color(0xFF06080C),
                primaryContainer = primaryDeep.copy(alpha = 0.28f),
                onPrimaryContainer = primaryBright,
                secondary = secondary,
                onSecondary = Color(0xFF06080C),
                secondaryContainer = surfaceHighlight,
                onSecondaryContainer = onBackground,
                tertiary = tertiary,
                onTertiary = Color(0xFF06080C),
                tertiaryContainer = tertiary.copy(alpha = 0.22f),
                onTertiaryContainer = onBackground,
                background = bgTop,
                onBackground = onBackground,
                surface = bgMid,
                onSurface = onBackground,
                surfaceVariant = surface,
                onSurfaceVariant = onSurfaceMuted,
                surfaceContainerLowest = bgTop,
                surfaceContainerLow = bgMid,
                surfaceContainer = surface,
                surfaceContainerHigh = surfaceElevated,
                surfaceContainerHighest = surfaceHighlight,
                outline = borderSubtle,
                outlineVariant = borderAccent,
                error = StatusError,
                onError = Color.Black,
                errorContainer = StatusErrorContainer,
                onErrorContainer = Color.White
            )
        } else {
            lightColorScheme(
                primary = primaryDeep,
                onPrimary = Color.White,
                primaryContainer = primary.copy(alpha = 0.22f),
                onPrimaryContainer = Color(0xFF1A1508),
                secondary = secondary,
                onSecondary = Color.White,
                secondaryContainer = surfaceHighlight,
                onSecondaryContainer = onBackground,
                tertiary = tertiary,
                onTertiary = Color.White,
                tertiaryContainer = tertiary.copy(alpha = 0.16f),
                onTertiaryContainer = onBackground,
                background = bgTop,
                onBackground = onBackground,
                surface = bgMid,
                onSurface = onBackground,
                surfaceVariant = surface,
                onSurfaceVariant = onSurfaceMuted,
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = bgMid,
                surfaceContainer = surface,
                surfaceContainerHigh = surfaceElevated,
                surfaceContainerHighest = surfaceHighlight,
                outline = borderSubtle,
                outlineVariant = borderAccent,
                error = Color(0xFFB3261E),
                onError = Color.White,
                errorContainer = Color(0xFFF9DEDC),
                onErrorContainer = Color(0xFF410E0B)
            )
        }
    }
}

enum class AppThemePreset(val palette: ThemePalette) {
    OBSIDIAN_GOLD(
        ThemePalette(
            id = "OBSIDIAN_GOLD",
            nameTr = "Obsidyen & Altın",
            subtitleTr = "İmza siyah ve şampanya altın",
            isDark = true,
            bgTop = Color(0xFF05070B),
            bgMid = Color(0xFF0A101B),
            bgBottom = Color(0xFF06090F),
            surface = Color(0xFF101827),
            surfaceElevated = Color(0xFF152033),
            surfaceHighlight = Color(0xFF1C2940),
            primary = Color(0xFFD4AF6A),
            primaryBright = Color(0xFFE8CA8C),
            primaryDeep = Color(0xFF9E7F47),
            secondary = Color(0xFFC8D1DC),
            onBackground = Color(0xFFEAF0F6),
            onSurfaceMuted = Color(0xFF8B99AC),
            borderSubtle = Color(0x33C8D1DC),
            borderAccent = Color(0x66D4AF6A),
            tertiary = Color(0xFF42A5D5)
        )
    ),
    ROYAL_SAPPHIRE(
        ThemePalette(
            id = "ROYAL_SAPPHIRE",
            nameTr = "Kraliyet Safir",
            subtitleTr = "Derin gece mavisi ve buz gümüş",
            isDark = true,
            bgTop = Color(0xFF030816),
            bgMid = Color(0xFF07142B),
            bgBottom = Color(0xFF040B1C),
            surface = Color(0xFF0C1D3B),
            surfaceElevated = Color(0xFF13294F),
            surfaceHighlight = Color(0xFF1A3666),
            primary = Color(0xFF56B4F5),
            primaryBright = Color(0xFF91D1FF),
            primaryDeep = Color(0xFF2B7AB8),
            secondary = Color(0xFFD3DFEE),
            onBackground = Color(0xFFECF4FF),
            onSurfaceMuted = Color(0xFF8CA6C8),
            borderSubtle = Color(0x337DB9F0),
            borderAccent = Color(0x6656B4F5),
            tertiary = Color(0xFFD4AF6A)
        )
    ),
    EMERALD_PLATINUM(
        ThemePalette(
            id = "EMERALD_PLATINUM",
            nameTr = "Zümrüt & Platin",
            subtitleTr = "Koyu yeşil klinik ve platin",
            isDark = true,
            bgTop = Color(0xFF040D0B),
            bgMid = Color(0xFF081A16),
            bgBottom = Color(0xFF05110E),
            surface = Color(0xFF0E2520),
            surfaceElevated = Color(0xFF15342D),
            surfaceHighlight = Color(0xFF1E443B),
            primary = Color(0xFF3CD4A0),
            primaryBright = Color(0xFF7BEAC4),
            primaryDeep = Color(0xFF209970),
            secondary = Color(0xFFD1DDD9),
            onBackground = Color(0xFFEBFAF5),
            onSurfaceMuted = Color(0xFF87AFA1),
            borderSubtle = Color(0x3370C9AB),
            borderAccent = Color(0x663CD4A0),
            tertiary = Color(0xFFD4AF6A)
        )
    ),
    AMETHYST_LUX(
        ThemePalette(
            id = "AMETHYST_LUX",
            nameTr = "Ametist & Gül Altın",
            subtitleTr = "Mor gece ve sıcak şampanya",
            isDark = true,
            bgTop = Color(0xFF0A0614),
            bgMid = Color(0xFF140C26),
            bgBottom = Color(0xFF0D0819),
            surface = Color(0xFF1D1336),
            surfaceElevated = Color(0xFF281B4A),
            surfaceHighlight = Color(0xFF34245F),
            primary = Color(0xFFC59BFF),
            primaryBright = Color(0xFFE0C8FF),
            primaryDeep = Color(0xFF8F62CC),
            secondary = Color(0xFFE8C1A8),
            onBackground = Color(0xFFF4ECFF),
            onSurfaceMuted = Color(0xFFA796C4),
            borderSubtle = Color(0x33C59BFF),
            borderAccent = Color(0x66E8C1A8),
            tertiary = Color(0xFFE8A4B8)
        )
    ),
    CRIMSON_CARBON(
        ThemePalette(
            id = "CRIMSON_CARBON",
            nameTr = "Karbon & Yakut",
            subtitleTr = "Anodize siyah ve yakut parlama",
            isDark = true,
            bgTop = Color(0xFF090608),
            bgMid = Color(0xFF150B0E),
            bgBottom = Color(0xFF0D0709),
            surface = Color(0xFF1F1115),
            surfaceElevated = Color(0xFF2B171D),
            surfaceHighlight = Color(0xFF381E26),
            primary = Color(0xFFE86A7D),
            primaryBright = Color(0xFFFFA0AE),
            primaryDeep = Color(0xFFB33E50),
            secondary = Color(0xFFD9C7B8),
            onBackground = Color(0xFFFCEEEF),
            onSurfaceMuted = Color(0xFFAE9095),
            borderSubtle = Color(0x33E86A7D),
            borderAccent = Color(0x66E86A7D),
            tertiary = Color(0xFFD4AF6A)
        )
    ),
    TITANIUM_ICE(
        ThemePalette(
            id = "TITANIUM_ICE",
            nameTr = "Titanyum Buzul",
            subtitleTr = "Metalik arduvaz ve turkuaz ışık",
            isDark = true,
            bgTop = Color(0xFF070B0E),
            bgMid = Color(0xFF11181F),
            bgBottom = Color(0xFF0A1015),
            surface = Color(0xFF18222B),
            surfaceElevated = Color(0xFF212E3A),
            surfaceHighlight = Color(0xFF2B3B4A),
            primary = Color(0xFF4CD6E8),
            primaryBright = Color(0xFF8BEBF7),
            primaryDeep = Color(0xFF239CAC),
            secondary = Color(0xFFDCE4EC),
            onBackground = Color(0xFFF0F6FA),
            onSurfaceMuted = Color(0xFF93A6B8),
            borderSubtle = Color(0x3393B8CC),
            borderAccent = Color(0x664CD6E8),
            tertiary = Color(0xFFC8D1DC)
        )
    ),
    ROSE_VELVET(
        ThemePalette(
            id = "ROSE_VELVET",
            nameTr = "Kadife Bronz",
            subtitleTr = "Koyu espresso ve pembe altın",
            isDark = true,
            bgTop = Color(0xFF0C0706),
            bgMid = Color(0xFF180F0C),
            bgBottom = Color(0xFF100A08),
            surface = Color(0xFF231713),
            surfaceElevated = Color(0xFF30201A),
            surfaceHighlight = Color(0xFF3E2A22),
            primary = Color(0xFFE0A089),
            primaryBright = Color(0xFFF4C5B3),
            primaryDeep = Color(0xFFA86B56),
            secondary = Color(0xFFE2D3C5),
            onBackground = Color(0xFFFCF3EE),
            onSurfaceMuted = Color(0xFFB39B8F),
            borderSubtle = Color(0x33E0A089),
            borderAccent = Color(0x66E0A089),
            tertiary = Color(0xFFD4AF6A)
        )
    ),
    PEARL_LIGHT(
        ThemePalette(
            id = "PEARL_LIGHT",
            nameTr = "İnci Klinik (Açık)",
            subtitleTr = "Ferah fildişi ve bronz altın",
            isDark = false,
            bgTop = Color(0xFFF7F5F0),
            bgMid = Color(0xFFEEEAE0),
            bgBottom = Color(0xFFE5E0D5),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFCFAF6),
            surfaceHighlight = Color(0xFFEAE4D7),
            primary = Color(0xFFB08A42),
            primaryBright = Color(0xFFD4AF6A),
            primaryDeep = Color(0xFF8C6B2D),
            secondary = Color(0xFF425266),
            onBackground = Color(0xFF171D26),
            onSurfaceMuted = Color(0xFF5D6A7B),
            borderSubtle = Color(0x26171D26),
            borderAccent = Color(0x66B08A42),
            tertiary = Color(0xFF2A7EA8)
        )
    )
}
