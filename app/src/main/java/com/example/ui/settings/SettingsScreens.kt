package com.example.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.models.AuditLogEntity
import com.example.data.repository.AppSettings
import com.example.ui.SystemStatusState
import com.example.ui.components.Glass3DCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LuxuryTopBar
import com.example.ui.components.ObsidianBackdrop
import com.example.ui.components.SafetyArchitectureBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AnimationSpeed
import com.example.ui.theme.AppFontChoice
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.CardCornerStyle
import com.example.ui.theme.ClickSoundStyle
import com.example.ui.theme.EffectLevel
import com.example.ui.theme.LocalThemePalette
import com.example.ui.theme.OpticalSapphire
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusReady
import com.example.ui.theme.StatusWarning
import com.example.utils.FormatUtils
import com.example.utils.LocalFeedbackController
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserSettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onSaveOperator: (String) -> Unit,
    onSaveClinic: (String) -> Unit,
    onThemeChange: (AppThemePreset) -> Unit,
    onFontChange: (AppFontChoice) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onBoldEmphasisChange: (Boolean) -> Unit,
    onCornerStyleChange: (CardCornerStyle) -> Unit,
    onEffectLevelChange: (EffectLevel) -> Unit,
    onAnimationSpeedChange: (AnimationSpeed) -> Unit,
    onParticlesChange: (Boolean) -> Unit,
    onShimmerChange: (Boolean) -> Unit,
    onSoundEnabledChange: (Boolean) -> Unit,
    onSoundStyleChange: (ClickSoundStyle) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onDisplayToggle: (clock: Boolean?, safety: Boolean?, badges: Boolean?) -> Unit,
    onAutoReduceChange: (Boolean) -> Unit,
    onVoiceFeedbackChange: (Boolean) -> Unit,
    onOpenCameraSettings: () -> Unit,
    onOpenDataSecurity: () -> Unit,
    onOpenSystemInfo: () -> Unit
) {
    val palette = LocalThemePalette.current
    val feedback = LocalFeedbackController.current
    var opName by remember(settings.operatorName) { mutableStateOf(settings.operatorName) }
    var clinicTitle by remember(settings.clinicTitle) { mutableStateOf(settings.clinicTitle) }

    ObsidianBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            LuxuryTopBar(
                title = "Sistem Ayarları",
                subtitle = "Tema, efekt, tıklama sesleri, yazı & görünüm",
                onBack = onBack
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 0. QUICK FONT SIZE CONTROL (visible immediately at top of Settings)
                SectionHeader(title = "Yazı Boyutu", trailing = "%${(settings.fontScale * 100).toInt()}")
                Glass3DCard(goldAccent = true, modifier = Modifier.fillMaxWidth()) {
                    FontSizeControlPanel(
                        fontScale = settings.fontScale,
                        boldEmphasis = settings.boldEmphasis,
                        onFontScaleChange = onFontScaleChange,
                        onBoldEmphasisChange = onBoldEmphasisChange
                    )
                }

                // 1. RICH THEMES (8 PRESETS)
                SectionHeader(title = "Temalar", trailing = "${AppThemePreset.entries.size} Premium Tema")
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(AppThemePreset.entries) { preset ->
                        val p = preset.palette
                        val selected = settings.themePreset == preset
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = p.surface,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) p.primaryBright else p.borderSubtle
                            ),
                            modifier = Modifier
                                .width(152.dp)
                                .clickable {
                                    feedback?.playTap()
                                    onThemeChange(preset)
                                }
                                .testTag("theme_card_${preset.name}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(p.bgTop, p.surfaceElevated, p.primary.copy(alpha = 0.7f))
                                            )
                                        )
                                        .border(1.dp, p.borderAccent, RoundedCornerShape(11.dp))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .padding(horizontal = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(Modifier.size(14.dp).clip(CircleShape).background(p.primaryBright))
                                        Box(Modifier.size(14.dp).clip(CircleShape).background(p.tertiary))
                                        Box(Modifier.size(14.dp).clip(CircleShape).background(p.secondary))
                                    }
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(p.primaryBright),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Palette, null, tint = p.primary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = p.nameTr,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = p.onBackground,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = p.subtitleTr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.onSurfaceMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // 2. DYNAMIC EFFECTS & ANIMATIONS
                SectionHeader(title = "Dinamik Efektler & Animasyon")
                Glass3DCard(goldAccent = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = palette.primaryBright, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Efekt Seviyesi", style = MaterialTheme.typography.titleSmall, color = palette.onBackground)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EffectLevel.entries.forEach { level ->
                            ChoiceChipPill(
                                label = level.labelTr,
                                selected = settings.effectLevel == level,
                                onClick = { feedback?.playTap(); onEffectLevelChange(level) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Animasyon Hızı", style = MaterialTheme.typography.titleSmall, color = palette.onBackground)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnimationSpeed.entries.forEach { speed ->
                            ChoiceChipPill(
                                label = speed.labelTr,
                                selected = settings.animationSpeed == speed,
                                onClick = { feedback?.playTap(); onAnimationSpeedChange(speed) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Kart Köşe Tasarımı", style = MaterialTheme.typography.titleSmall, color = palette.onBackground)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardCornerStyle.entries.forEach { corner ->
                            ChoiceChipPill(
                                label = corner.labelTr,
                                selected = settings.cornerStyle == corner,
                                onClick = { feedback?.playTap(); onCornerStyleChange(corner) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ToggleRow("Dinamik arka plan parçacıkları", settings.particlesEnabled, onParticlesChange)
                    ToggleRow("Kart üstü ışık yansıması (Shimmer)", settings.shimmerEnabled, onShimmerChange)
                    ToggleRow("Düşük donanımda efekti otomatik azalt", settings.autoReduceEffects, onAutoReduceChange)
                }

                // 3. CLICK SOUNDS & HAPTICS
                SectionHeader(title = "Tıklama Sesleri & Titreşim")
                Glass3DCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = palette.tertiary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Etkileşim Geri Bildirimi", style = MaterialTheme.typography.titleSmall, color = palette.onBackground)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    ToggleRow("Menü ve kart tıklama sesleri", settings.soundEnabled, onSoundEnabledChange)
                    ToggleRow("Dokunsal titreşim (Haptic)", settings.hapticEnabled, onHapticChange)
                    ToggleRow("Sesli asistan TTS geri bildirimi", settings.voiceFeedbackEnabled, onVoiceFeedbackChange)
                    Spacer(modifier = Modifier.height(8.dp))
                    ClickSoundStyle.entries.forEach { style ->
                        val active = settings.soundStyle == style
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) palette.primary.copy(alpha = 0.16f) else palette.surfaceElevated,
                            border = BorderStroke(1.dp, if (active) palette.primaryBright else palette.borderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { onSoundStyleChange(style) }
                                .testTag("sound_style_${style.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.labelTr,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (active) palette.primaryBright else palette.onBackground
                                    )
                                    Text(
                                        text = style.descTr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.onSurfaceMuted
                                    )
                                }
                                IconButton(
                                    onClick = { feedback?.previewSound(style) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, "Sesi Dene", tint = palette.primaryBright)
                                }
                            }
                        }
                    }
                }

                // 4. TYPOGRAPHY & TEXT SETTINGS
                SectionHeader(title = "Yazı Tipi & Metin Ayarları")
                Glass3DCard(goldAccent = true, modifier = Modifier.fillMaxWidth()) {
                    // Live preview box
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.bgMid,
                        border = BorderStroke(1.dp, palette.borderAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.TextFields, null, tint = palette.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("CANLI YAZI ÖNİZLEME", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "ALEX PLUS LASER",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.onBackground
                            )
                            Text(
                                text = "Cilt, kıl yoğunluğu ve seans kayıtları — Ğğ Şş İı Öö Üü Çç",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.onSurfaceMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Yazı Tipi Ailesi", style = MaterialTheme.typography.titleSmall, color = palette.onBackground)
                    Spacer(modifier = Modifier.height(6.dp))
                    AppFontChoice.entries.forEach { font ->
                        val active = settings.fontChoice == font
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) palette.primary.copy(alpha = 0.16f) else palette.surfaceElevated,
                            border = BorderStroke(1.dp, if (active) palette.primaryBright else palette.borderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .height(48.dp)
                                .clickable {
                                    feedback?.playTap()
                                    onFontChange(font)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = font.labelTr,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (active) palette.primaryBright else palette.onBackground
                                    )
                                    Text(
                                        text = font.descTr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.onSurfaceMuted
                                    )
                                }
                                if (active) Icon(Icons.Rounded.Check, null, tint = palette.primaryBright, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FontSizeControlPanel(
                        fontScale = settings.fontScale,
                        boldEmphasis = settings.boldEmphasis,
                        onFontScaleChange = onFontScaleChange,
                        onBoldEmphasisChange = onBoldEmphasisChange,
                        showPreview = false
                    )
                }

                // 5. DISPLAY VISIBILITY OPTIONS
                SectionHeader(title = "Ana Ekran Görünüm Seçenekleri")
                Glass3DCard(modifier = Modifier.fillMaxWidth()) {
                    ToggleRow("Üst barda canlı tarih ve saat göster", settings.showLiveClock) {
                        onDisplayToggle(it, null, null)
                    }
                    ToggleRow("Bağımsız güvenlik bilgi bandını göster", settings.showSafetyBanner) {
                        onDisplayToggle(null, it, null)
                    }
                    ToggleRow("Modül kartlarında durum rozetlerini göster", settings.showModuleBadges) {
                        onDisplayToggle(null, null, it)
                    }
                }

                // 6. PROFILE & CLINIC
                SectionHeader(title = "Profil & Merkez Bilgisi")
                Glass3DCard(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = opName,
                        onValueChange = { opName = it },
                        label = { Text("Operatör Adı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = clinicTitle,
                        onValueChange = { clinicTitle = it },
                        label = { Text("Merkez / Klinik Başlığı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    GoldPrimaryButton(
                        text = "Profil Bilgilerini Kaydet",
                        onClick = {
                            onSaveOperator(opName)
                            onSaveClinic(clinicTitle)
                        }
                    )
                }

                SectionHeader(title = "Gelişmiş Yönetim")
                SettingsNavCard("Kamera Ayarları", "Varsayılan lens, ışık, ızgara ve makro mesafe", Icons.Rounded.CameraAlt, onOpenCameraSettings)
                SettingsNavCard("Veri Güvenliği & KVKK", "PIN kilidi, AES-256 yedekleme, silme & kayıtlar", Icons.Rounded.Security, onOpenDataSecurity)
                SettingsNavCard("Sistem Bilgileri & Güvenlik", "Cihaz belleği, AI modeli ve lazer emniyet beyanı", Icons.Rounded.Info, onOpenSystemInfo)
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ChoiceChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalThemePalette.current
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) palette.primary.copy(alpha = 0.22f) else palette.surfaceElevated,
        border = BorderStroke(1.dp, if (selected) palette.primaryBright else palette.borderSubtle),
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) palette.primaryBright else palette.onBackground
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FontSizeControlPanel(
    fontScale: Float,
    boldEmphasis: Boolean,
    onFontScaleChange: (Float) -> Unit,
    onBoldEmphasisChange: (Boolean) -> Unit,
    showPreview: Boolean = true
) {
    val palette = LocalThemePalette.current
    val feedback = LocalFeedbackController.current
    val clamped = fontScale.coerceIn(0.75f, 1.60f)
    val presets = remember {
        listOf(
            "Küçük" to 0.85f,
            "Normal" to 1.00f,
            "Büyük" to 1.20f,
            "Çok Büyük" to 1.40f,
            "Dev" to 1.60f
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (showPreview) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.bgMid,
                border = BorderStroke(1.dp, palette.borderAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("CANLI BOYUT ÖNİZLEME", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ALEX PLUS LASER — Örnek Metin",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.onBackground
                    )
                    Text(
                        text = "Tüm ekranlardaki yazılar anında bu boyuta ayarlanır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier
                    .size(48.dp)
                    .clickable {
                        feedback?.playTap()
                        onFontScaleChange((clamped - 0.05f).coerceIn(0.75f, 1.60f))
                    }
                    .testTag("font_size_decrease_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("A-", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.onBackground)
                }
            }

            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "%${(clamped * 100).toInt()}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryBright
                )
                Slider(
                    value = clamped,
                    onValueChange = { onFontScaleChange(it.coerceIn(0.75f, 1.60f)) },
                    valueRange = 0.75f..1.60f,
                    modifier = Modifier.testTag("font_size_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = palette.primaryBright,
                        activeTrackColor = palette.primary
                    )
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.borderAccent),
                modifier = Modifier
                    .size(48.dp)
                    .clickable {
                        feedback?.playTap()
                        onFontScaleChange((clamped + 0.05f).coerceIn(0.75f, 1.60f))
                    }
                    .testTag("font_size_increase_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("A+", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.primaryBright)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { (label, value) ->
                val selected = kotlin.math.abs(clamped - value) < 0.03f
                ChoiceChipPill(
                    label = label,
                    selected = selected,
                    onClick = {
                        feedback?.playTap()
                        onFontScaleChange(value)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        ToggleRow("Okunaklı kalın yazı vurgusu", boldEmphasis, onBoldEmphasisChange)
    }
}

@Composable
fun CameraSettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onSave: (back: Boolean, flash: Boolean, zoom: Float, grid: Boolean, distanceMm: Int) -> Unit
) {
    val palette = LocalThemePalette.current
    var back by remember(settings.defaultCameraBack) { mutableStateOf(settings.defaultCameraBack) }
    var flash by remember(settings.defaultFlashEnabled) { mutableStateOf(settings.defaultFlashEnabled) }
    var grid by remember(settings.gridOverlayEnabled) { mutableStateOf(settings.gridOverlayEnabled) }
    var zoom by remember(settings.defaultZoomRatio) { mutableFloatStateOf(settings.defaultZoomRatio) }
    var dist by remember(settings.defaultMacroDistanceMm) { mutableFloatStateOf(settings.defaultMacroDistanceMm.toFloat()) }

    ObsidianBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            LuxuryTopBar(title = "Kamera Ayarları", subtitle = "CameraX ve makro kalibrasyon", onBack = onBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Glass3DCard(modifier = Modifier.fillMaxWidth()) {
                    ToggleRow("Varsayılan olarak arka kamera aç", back) { back = it }
                    ToggleRow("Varsayılan ışık (torch) açık", flash) { flash = it }
                    ToggleRow("Kılavuz ızgarasını göster", grid) { grid = it }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Varsayılan Büyütme: ${String.format("%.1fx", zoom)}", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 1f..4f,
                        colors = SliderDefaults.colors(thumbColor = palette.primaryBright, activeTrackColor = palette.primary)
                    )
                    Text("Makro Kalibrasyon Mesafesi: ${dist.toInt()} mm", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                    Slider(
                        value = dist,
                        onValueChange = { dist = it },
                        valueRange = 10f..150f,
                        colors = SliderDefaults.colors(thumbColor = OpticalSapphire, activeTrackColor = OpticalSapphire)
                    )
                }
                GoldPrimaryButton(
                    text = "Kamera Ayarlarını Kaydet",
                    onClick = { onSave(back, flash, zoom, grid, dist.toInt()) }
                )
            }
        }
    }
}

@Composable
fun DataSecurityScreen(
    settings: AppSettings,
    auditLogs: List<AuditLogEntity>,
    onBack: () -> Unit,
    onEnablePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onExportBackup: suspend (String) -> ByteArray,
    onImportBackup: suspend (ByteArray, String) -> Int,
    onWipeAllData: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val palette = LocalThemePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pinInput by remember { mutableStateOf("") }
    var backupPassphrase by remember { mutableStateOf("") }
    var showWipeDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null && backupPassphrase.length >= 6) {
            scope.launch {
                runCatching {
                    val bytes = onExportBackup(backupPassphrase)
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    onShowMessage("AES-256 şifreli yedek kaydedildi.")
                }.onFailure {
                    onShowMessage("Yedekleme hatası: ${it.localizedMessage ?: "Bilinmeyen"}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && backupPassphrase.length >= 6) {
            scope.launch {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Dosya okunamadı")
                    val count = onImportBackup(bytes, backupPassphrase)
                    onShowMessage("$count yeni müşteri kaydı geri yüklendi.")
                }.onFailure {
                    onShowMessage("Geri yükleme hatası: Parola veya dosya geçersiz.")
                }
            }
        }
    }

    ObsidianBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            LuxuryTopBar(title = "Veri Güvenliği & KVKK", subtitle = "Şifreli yerel depolama ve yedekleme", onBack = onBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Glass3DCard(goldAccent = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, null, tint = palette.primaryBright)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Uygulama PIN Kilidi", style = MaterialTheme.typography.titleMedium, color = palette.onBackground)
                        }
                        StatusPill(
                            text = if (settings.appLockEnabled) "AKTİF" else "KAPALI",
                            color = if (settings.appLockEnabled) StatusReady else StatusWarning
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (!settings.appLockEnabled) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it },
                            label = { Text("Yeni 4 haneli PIN") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = fieldColors()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        GoldPrimaryButton(
                            text = "PIN Kilidini Etkinleştir",
                            enabled = pinInput.length == 4,
                            onClick = { onEnablePin(pinInput); pinInput = "" }
                        )
                    } else {
                        OutlinedButton(onClick = onDisablePin, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text("PIN Kilidini Kapat", color = StatusWarning)
                        }
                    }
                }

                SectionHeader(title = "Şifreli Yedekleme & Geri Yükleme")
                Glass3DCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Son Yedekleme: ${FormatUtils.formatDateTime(settings.lastBackupAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = backupPassphrase,
                        onValueChange = { backupPassphrase = it },
                        label = { Text("Yedek Parolası (min. 6 karakter)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = backupPassphrase.length >= 6,
                            onClick = { exportLauncher.launch("ALEX_PLUS_YEDEK_${System.currentTimeMillis()}.apl") },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Dışa Aktar", color = palette.onBackground)
                        }
                        OutlinedButton(
                            enabled = backupPassphrase.length >= 6,
                            onClick = { importLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Geri Yükle", color = palette.tertiary)
                        }
                    }
                }

                Glass3DCard(modifier = Modifier.fillMaxWidth()) {
                    Text("KVKK Veri Politikası", style = MaterialTheme.typography.titleMedium, color = palette.primaryBright)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• Tüm müşteri kayıtları, telefon numaraları (AES-256-GCM) ve seans geçmişi yalnızca bu cihazda tutulur.\n• Android bulut oto-yedekleme (allowBackup=false) kapalıdır.\n• Görseller yalnızca operatör yapay zekâ analiz butonuna bastığında App Check korumalı Gemini AI servisine gönderilir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showWipeDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Tüm Yerel Verileri Kalıcı Sil", color = StatusError)
                    }
                }

                SectionHeader(title = "Denetim ve Hata Kayıtları", trailing = "${auditLogs.size}")
                auditLogs.take(10).forEach { log ->
                    Glass3DCard(contentPadding = 10.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.action, style = MaterialTheme.typography.labelLarge, color = palette.onBackground)
                            Text(FormatUtils.formatTime(log.createdAt), style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceMuted)
                        }
                        Text(log.detail, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("Tüm Verileri Sil") },
            text = { Text("Tüm müşteri kayıtları, seanslar, görüntüler, analizler ve PDF raporları kalıcı olarak silinecek. Bu işlem geri alınamaz.") },
            confirmButton = {
                TextButton(onClick = { showWipeDialog = false; onWipeAllData() }) {
                    Text("Evet, Tamamını Sil", color = StatusError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) { Text("İptal") }
            }
        )
    }
}

@Composable
fun SystemInfoScreen(
    status: SystemStatusState,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalThemePalette.current
    ObsidianBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            LuxuryTopBar(title = "Sistem Bilgileri", subtitle = "ALEX PLUS LASER v1.0.0", onBack = onBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SafetyArchitectureBanner()

                Glass3DCard(goldAccent = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, null, tint = StatusReady)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bağımsız Lazer Güvenlik İlkesi", style = MaterialTheme.typography.titleMedium, color = palette.primaryBright)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "ALEX PLUS LASER bir lazer kontrol sistemi değildir. Lazer atışı başlatamaz/durduramaz, enerji veya pulse ayarlarını değiştiremez, soğutmayı yönetemez ve acil durdurma/emniyet kilitlerine müdahale edemez.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onBackground
                    )
                }

                Glass3DCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Donanım ve Performans", style = MaterialTheme.typography.titleMedium, color = palette.primaryBright)
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoLine("İşletim Sistemi", status.health.androidVersionLabel)
                    InfoLine("Uygulama Belleği", "${status.health.usedMemoryMb} MB / ${status.health.maxMemoryMb} MB")
                    InfoLine("Kullanılabilir RAM", "${status.health.availableSystemMb} MB")
                    InfoLine("Önerilen Efekt Seviyesi", status.health.recommendedEffectTier)
                    InfoLine("Harici USB Kamera", status.externalCamera.deviceName)
                }

                Glass3DCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Yapay Zekâ Model Durumları", style = MaterialTheme.typography.titleMedium, color = palette.primaryBright)
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoLine("Birincil AI Model", "Gemini 4 Hydrogen (LOW)")
                    InfoLine("Otomatik Yedek Model", "Gemini 3.5 Flash-Lite (MINIMAL)")
                    InfoLine("Güvenlik Doğrulama", "Firebase App Check")
                    InfoLine("API Anahtarı", "Gerekmez (Anahtarsız)")
                    InfoLine("Yerel Cilt Modeli (.tflite)", status.skinModelState.badgeTr)
                    InfoLine("Yerel Kıl Modeli (.tflite)", status.hairModelState.badgeTr)
                }

                GoldPrimaryButton(text = "Durumu Yenile", onClick = onRefresh)
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun SettingsNavCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val palette = LocalThemePalette.current
    Glass3DCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = palette.primaryBright)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = palette.onBackground)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val palette = LocalThemePalette.current
    val feedback = LocalFeedbackController.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.onBackground, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = {
                feedback?.playTap()
                onChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.primaryBright,
                checkedTrackColor = palette.primary.copy(alpha = 0.45f)
            )
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    val palette = LocalThemePalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
        Text(value, style = MaterialTheme.typography.bodySmall, color = palette.onBackground)
    }
}

@Composable
private fun fieldColors(): androidx.compose.material3.TextFieldColors {
    val palette = LocalThemePalette.current
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.primary,
        unfocusedBorderColor = palette.borderSubtle,
        focusedTextColor = palette.onBackground,
        unfocusedTextColor = palette.onBackground
    )
}
