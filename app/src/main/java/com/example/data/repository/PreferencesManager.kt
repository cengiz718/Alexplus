package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AnimationSpeed
import com.example.ui.theme.AppFontChoice
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.CardCornerStyle
import com.example.ui.theme.ClickSoundStyle
import com.example.ui.theme.EffectLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.alexPlusDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "alex_plus_preferences"
)

data class AppSettings(
    val operatorName: String = "Operatör 1",
    val clinicTitle: String = "ALEX PLUS LASER Merkezi",
    val themePreset: AppThemePreset = AppThemePreset.OBSIDIAN_GOLD,
    val fontChoice: AppFontChoice = AppFontChoice.PLUS_JAKARTA,
    val fontScale: Float = 1.0f,
    val boldEmphasis: Boolean = false,
    val cornerStyle: CardCornerStyle = CardCornerStyle.MODERN,
    val effectLevel: EffectLevel = EffectLevel.PREMIUM,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val particlesEnabled: Boolean = true,
    val shimmerEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val soundStyle: ClickSoundStyle = ClickSoundStyle.CRYSTAL,
    val hapticEnabled: Boolean = true,
    val showLiveClock: Boolean = true,
    val showSafetyBanner: Boolean = true,
    val showModuleBadges: Boolean = true,
    val autoReduceEffects: Boolean = true,
    val appLockEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val defaultCameraBack: Boolean = true,
    val defaultFlashEnabled: Boolean = false,
    val defaultZoomRatio: Float = 1.0f,
    val defaultMacroDistanceMm: Int = 45,
    val voiceFeedbackEnabled: Boolean = true,
    val gridOverlayEnabled: Boolean = false,
    val lastBackupAt: Long = 0L,
    val seededInitialNotices: Boolean = false
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val OPERATOR_NAME = stringPreferencesKey("operator_name")
        val CLINIC_TITLE = stringPreferencesKey("clinic_title")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val BOLD_EMPHASIS = booleanPreferencesKey("bold_emphasis")
        val CORNER_STYLE = stringPreferencesKey("corner_style")
        val EFFECT_LEVEL = stringPreferencesKey("effect_level")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val PARTICLES_ENABLED = booleanPreferencesKey("particles_enabled")
        val SHIMMER_ENABLED = booleanPreferencesKey("shimmer_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_STYLE = stringPreferencesKey("sound_style")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val SHOW_LIVE_CLOCK = booleanPreferencesKey("show_live_clock")
        val SHOW_SAFETY_BANNER = booleanPreferencesKey("show_safety_banner")
        val SHOW_MODULE_BADGES = booleanPreferencesKey("show_module_badges")
        val AUTO_REDUCE_EFFECTS = booleanPreferencesKey("auto_reduce_effects")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val DEFAULT_CAMERA_BACK = booleanPreferencesKey("default_camera_back")
        val DEFAULT_FLASH_ENABLED = booleanPreferencesKey("default_flash_enabled")
        val DEFAULT_ZOOM_RATIO = floatPreferencesKey("default_zoom_ratio")
        val DEFAULT_MACRO_DISTANCE_MM = intPreferencesKey("default_macro_distance_mm")
        val VOICE_FEEDBACK_ENABLED = booleanPreferencesKey("voice_feedback_enabled")
        val GRID_OVERLAY_ENABLED = booleanPreferencesKey("grid_overlay_enabled")
        val LAST_BACKUP_AT = stringPreferencesKey("last_backup_at")
        val SEEDED_NOTICES = booleanPreferencesKey("seeded_notices")
    }

    val settingsFlow: Flow<AppSettings> = context.alexPlusDataStore.data.map { prefs ->
        AppSettings(
            operatorName = prefs[Keys.OPERATOR_NAME] ?: "Operatör 1",
            clinicTitle = prefs[Keys.CLINIC_TITLE] ?: "ALEX PLUS LASER Merkezi",
            themePreset = enumOrDefault(prefs[Keys.THEME_PRESET], AppThemePreset.OBSIDIAN_GOLD),
            fontChoice = enumOrDefault(prefs[Keys.FONT_CHOICE], AppFontChoice.PLUS_JAKARTA),
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.75f, 1.60f),
            boldEmphasis = prefs[Keys.BOLD_EMPHASIS] ?: false,
            cornerStyle = enumOrDefault(prefs[Keys.CORNER_STYLE], CardCornerStyle.MODERN),
            effectLevel = enumOrDefault(prefs[Keys.EFFECT_LEVEL], EffectLevel.PREMIUM),
            animationSpeed = enumOrDefault(prefs[Keys.ANIMATION_SPEED], AnimationSpeed.NORMAL),
            particlesEnabled = prefs[Keys.PARTICLES_ENABLED] ?: true,
            shimmerEnabled = prefs[Keys.SHIMMER_ENABLED] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            soundStyle = enumOrDefault(prefs[Keys.SOUND_STYLE], ClickSoundStyle.CRYSTAL),
            hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            showLiveClock = prefs[Keys.SHOW_LIVE_CLOCK] ?: true,
            showSafetyBanner = prefs[Keys.SHOW_SAFETY_BANNER] ?: true,
            showModuleBadges = prefs[Keys.SHOW_MODULE_BADGES] ?: true,
            autoReduceEffects = prefs[Keys.AUTO_REDUCE_EFFECTS] ?: true,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            defaultCameraBack = prefs[Keys.DEFAULT_CAMERA_BACK] ?: true,
            defaultFlashEnabled = prefs[Keys.DEFAULT_FLASH_ENABLED] ?: false,
            defaultZoomRatio = prefs[Keys.DEFAULT_ZOOM_RATIO] ?: 1.0f,
            defaultMacroDistanceMm = prefs[Keys.DEFAULT_MACRO_DISTANCE_MM] ?: 45,
            voiceFeedbackEnabled = prefs[Keys.VOICE_FEEDBACK_ENABLED] ?: true,
            gridOverlayEnabled = prefs[Keys.GRID_OVERLAY_ENABLED] ?: false,
            lastBackupAt = prefs[Keys.LAST_BACKUP_AT]?.toLongOrNull() ?: 0L,
            seededInitialNotices = prefs[Keys.SEEDED_NOTICES] ?: false
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T {
        if (name.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }

    suspend fun updateOperatorName(name: String) {
        context.alexPlusDataStore.edit { it[Keys.OPERATOR_NAME] = name.trim().ifEmpty { "Operatör 1" } }
    }

    suspend fun updateClinicTitle(title: String) {
        context.alexPlusDataStore.edit { it[Keys.CLINIC_TITLE] = title.trim().ifEmpty { "ALEX PLUS LASER Merkezi" } }
    }

    suspend fun updateThemePreset(preset: AppThemePreset) {
        context.alexPlusDataStore.edit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun updateFontChoice(choice: AppFontChoice) {
        context.alexPlusDataStore.edit { it[Keys.FONT_CHOICE] = choice.name }
    }

    suspend fun updateFontScale(scale: Float) {
        context.alexPlusDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.75f, 1.60f) }
    }

    suspend fun updateBoldEmphasis(enabled: Boolean) {
        context.alexPlusDataStore.edit { it[Keys.BOLD_EMPHASIS] = enabled }
    }

    suspend fun updateCornerStyle(style: CardCornerStyle) {
        context.alexPlusDataStore.edit { it[Keys.CORNER_STYLE] = style.name }
    }

    suspend fun updateEffectLevel(level: EffectLevel) {
        context.alexPlusDataStore.edit { it[Keys.EFFECT_LEVEL] = level.name }
    }

    suspend fun updateAnimationSpeed(speed: AnimationSpeed) {
        context.alexPlusDataStore.edit { it[Keys.ANIMATION_SPEED] = speed.name }
    }

    suspend fun updateParticlesEnabled(enabled: Boolean) {
        context.alexPlusDataStore.edit { it[Keys.PARTICLES_ENABLED] = enabled }
    }

    suspend fun updateShimmerEnabled(enabled: Boolean) {
        context.alexPlusDataStore.edit { it[Keys.SHIMMER_ENABLED] = enabled }
    }

    suspend fun updateSoundEnabled(enabled: Boolean) {
        context.alexPlusDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun updateSoundStyle(style: ClickSoundStyle) {
        context.alexPlusDataStore.edit { it[Keys.SOUND_STYLE] = style.name }
    }

    suspend fun updateHapticEnabled(enabled: Boolean) {
        context.alexPlusDataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }
    }

    suspend fun updateDisplayToggles(clock: Boolean? = null, safety: Boolean? = null, badges: Boolean? = null) {
        context.alexPlusDataStore.edit { prefs ->
            clock?.let { prefs[Keys.SHOW_LIVE_CLOCK] = it }
            safety?.let { prefs[Keys.SHOW_SAFETY_BANNER] = it }
            badges?.let { prefs[Keys.SHOW_MODULE_BADGES] = it }
        }
    }

    suspend fun updateAutoReduceEffects(enabled: Boolean) {
        context.alexPlusDataStore.edit { it[Keys.AUTO_REDUCE_EFFECTS] = enabled }
    }

    suspend fun setPinAndLock(enabled: Boolean, pinHash: String, pinSalt: String) {
        context.alexPlusDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = enabled
            it[Keys.PIN_HASH] = pinHash
            it[Keys.PIN_SALT] = pinSalt
        }
    }

    suspend fun disableAppLock() {
        context.alexPlusDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = false
            it[Keys.PIN_HASH] = ""
            it[Keys.PIN_SALT] = ""
        }
    }

    suspend fun updateCameraDefaults(back: Boolean, flash: Boolean, zoom: Float, grid: Boolean, distanceMm: Int) {
        context.alexPlusDataStore.edit {
            it[Keys.DEFAULT_CAMERA_BACK] = back
            it[Keys.DEFAULT_FLASH_ENABLED] = flash
            it[Keys.DEFAULT_ZOOM_RATIO] = zoom.coerceIn(1f, 5f)
            it[Keys.GRID_OVERLAY_ENABLED] = grid
            it[Keys.DEFAULT_MACRO_DISTANCE_MM] = distanceMm.coerceIn(10, 300)
        }
    }

    suspend fun updateVoiceFeedback(enabled: Boolean) {
        context.alexPlusDataStore.edit { it[Keys.VOICE_FEEDBACK_ENABLED] = enabled }
    }

    suspend fun markLastBackup(timestamp: Long) {
        context.alexPlusDataStore.edit { it[Keys.LAST_BACKUP_AT] = timestamp.toString() }
    }

    suspend fun markSeededNotices() {
        context.alexPlusDataStore.edit { it[Keys.SEEDED_NOTICES] = true }
    }
}
