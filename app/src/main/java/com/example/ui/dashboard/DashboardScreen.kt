package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.navigation.AppRoutes
import com.example.ui.DashboardStats
import com.example.ui.SystemStatusState
import com.example.ui.components.Glass3DCard
import com.example.ui.components.ObsidianBackdrop
import com.example.ui.components.SafetyArchitectureBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.LocalEffectConfig
import com.example.ui.theme.LocalThemePalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlatinumBright
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusReady
import com.example.ui.theme.StatusWarning
import com.example.ui.settings.FontSizeControlPanel
import com.example.utils.FormatUtils
import com.example.utils.LocalFeedbackController
import kotlinx.coroutines.delay

private data class ModuleItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val role: Int, // 0=primary, 1=tertiary, 2=emerald, 3=secondary, 4=amber
    val route: String,
    val badge: String? = null
)

@Composable
fun DashboardScreen(
    stats: DashboardStats,
    systemStatus: SystemStatusState,
    operatorName: String,
    clinicTitle: String,
    fontScale: Float = 1.0f,
    boldEmphasis: Boolean = false,
    onFontScaleChange: (Float) -> Unit = {},
    onBoldEmphasisChange: (Boolean) -> Unit = {},
    onNavigate: (String) -> Unit
) {
    val palette = LocalThemePalette.current
    val effect = LocalEffectConfig.current
    val feedback = LocalFeedbackController.current
    var showFontDialog by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            nowMillis = System.currentTimeMillis()
        }
    }

    val modules = remember {
        listOf(
            ModuleItem("skin", "Cilt Analizi", "Kalite, odak & Gemini AI", Icons.Rounded.FaceRetouchingNatural, 0, AppRoutes.SKIN_ANALYSIS, "GEMINI 4"),
            ModuleItem("hair", "Kıl Yoğunluğu", "Makro çekim & Gemini AI", Icons.Rounded.DocumentScanner, 1, AppRoutes.HAIR_ANALYSIS, "MAKRO AI"),
            ModuleItem("body", "Vücut Bölgesi", "11 bölge seçimi & geçmiş", Icons.Rounded.AccessibilityNew, 2, AppRoutes.BODY_RECOGNITION),
            ModuleItem("camera", "Kamera Merkezi", "Tüm lensler & USB/UVC", Icons.Rounded.CameraAlt, 3, AppRoutes.CAMERA_CENTER, "TÜM KAMERA"),
            ModuleItem("customers", "Müşteri Yönetimi", "Şifreli yerel kayıtlar", Icons.Rounded.Groups, 0, AppRoutes.CUSTOMERS),
            ModuleItem("sessions", "Seans Takibi", "İşlem & görsel geçmişi", Icons.Rounded.EventNote, 1, AppRoutes.sessions()),
            ModuleItem("reports", "Rapor Merkezi", "Markalı PDF üretim", Icons.Rounded.PictureAsPdf, 4, AppRoutes.REPORTS),
            ModuleItem("compare", "Karşılaştırma", "Önce / Sonra Gemini AI", Icons.Rounded.Compare, 2, AppRoutes.COMPARISON),
            ModuleItem("voice", "Sesli Asistan", "Türkçe komut & Gemini AI", Icons.Rounded.Mic, 0, AppRoutes.ASSISTANT),
            ModuleItem("stats", "İstatistikler", "Gerçek kayıt grafikleri", Icons.Rounded.BarChart, 1, AppRoutes.STATISTICS),
            ModuleItem("data", "Veri Yönetimi", "KVKK, PIN & şifreli yedek", Icons.Rounded.Security, 3, AppRoutes.DATA_SECURITY),
            ModuleItem("settings", "Sistem Ayarları", "Tema, efekt, ses & yazı", Icons.Rounded.Settings, 0, AppRoutes.SETTINGS, "TEMA & SES")
        )
    }

    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_optics) else null
    val logoPreview = if (LocalInspectionMode.current) painterResource(R.drawable.alex_plus_icon_fg) else null

    fun accentForRole(role: Int): Color = when (role) {
        0 -> palette.primary
        1 -> palette.tertiary
        2 -> AccentEmerald
        3 -> palette.secondary
        else -> AccentAmber
    }

    ObsidianBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 158.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp)
                    .navigationBarsPadding()
            ) {
                // Header Bar
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = R.drawable.alex_plus_icon_fg,
                            contentDescription = "ALEX PLUS LASER Amblem",
                            placeholder = logoPreview,
                            error = logoPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, palette.borderAccent, RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ALEX PLUS LASER",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    letterSpacing = 1.4.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (effect.showLiveClock) {
                                    "${FormatUtils.formatDate(nowMillis)} • ${FormatUtils.formatTime(nowMillis)}  |  $operatorName"
                                } else {
                                    operatorName
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurfaceMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                feedback?.playTap()
                                showFontDialog = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceElevated)
                                .border(1.dp, palette.borderSubtle, CircleShape)
                                .testTag("dashboard_font_size_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TextFields,
                                contentDescription = "Yazı Boyutu",
                                tint = palette.primaryBright,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                feedback?.playTap()
                                onNavigate(AppRoutes.NOTIFICATIONS)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceElevated)
                                .border(1.dp, palette.borderSubtle, CircleShape)
                                .testTag("dashboard_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (stats.unreadNotifications > 0) {
                                        Badge(containerColor = palette.primary, contentColor = Color.Black) {
                                            Text(stats.unreadNotifications.coerceAtMost(99).toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Bildirimler",
                                    tint = palette.onBackground,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                feedback?.playTap()
                                onNavigate(AppRoutes.SETTINGS)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceElevated)
                                .border(1.dp, palette.borderAccent, CircleShape)
                                .testTag("dashboard_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Ayarlar",
                                tint = palette.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                // Luxury Hero Optics Console Card
                item(span = { GridItemSpan(maxLineSpan) }) {
                    val heroCorner = RoundedCornerShape((effect.cornerStyle.baseDp * 1.15f).dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7.2f)
                            .clip(heroCorner)
                            .border(1.dp, palette.borderAccent, heroCorner)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_hero_optics,
                            contentDescription = "Hassas Optik Analiz Sistemi",
                            placeholder = heroPreview,
                            error = heroPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            ObsidianBlack.copy(alpha = 0.94f),
                                            ObsidianBlack.copy(alpha = 0.72f),
                                            ObsidianBlack.copy(alpha = 0.22f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = clinicTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                    color = palette.primaryBright
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Bağımsız Optik\nKontrol Paneli",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = PlatinumBright
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                StatusPill(text = "SİSTEM HAZIR", color = StatusReady)
                                StatusPill(
                                    text = if (systemStatus.externalCamera.connected) "USB KAMERA" else "DAHİLİ KAMERA",
                                    color = if (systemStatus.externalCamera.connected) StatusReady else StatusInfo
                                )
                                StatusPill(
                                    text = if (systemStatus.isOnline) "ÇEVRİMİÇİ" else "ÇEVRİMDIŞI",
                                    color = if (systemStatus.isOnline) StatusInfo else palette.primaryBright,
                                    icon = if (systemStatus.isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff
                                )
                            }
                        }
                    }
                }

                // Safety Banner (togglable from settings)
                if (effect.showSafetyBanner) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SafetyArchitectureBanner()
                    }
                }

                // AI Engine Status Strip
                item(span = { GridItemSpan(maxLineSpan) }) {
                    val aiColor = if (systemStatus.isOnline) StatusReady else StatusWarning
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = aiColor.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, aiColor.copy(alpha = 0.30f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Yapay Zekâ Motoru: Gemini 4 Hydrogen",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.onBackground
                                )
                                Text(
                                    text = "Otomatik yedek: Gemini 3.5 Flash-Lite • App Check aktif",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onSurfaceMuted
                                )
                            }
                            StatusPill(
                                text = if (systemStatus.isOnline) "AI AKTİF" else "ÇEVRİMDIŞI",
                                color = aiColor
                            )
                        }
                    }
                }

                // KPI Statistics Section
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = "Canlı Sistem İstatistikleri", trailing = "Yerel Room Veritabanı")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatTile("Toplam Müşteri", stats.totalCustomers.toString(), palette.primary, Modifier.weight(1f))
                            StatTile("Günlük Müşteri", stats.todayCustomers.toString(), AccentEmerald, Modifier.weight(1f))
                            StatTile("Toplam Seans", stats.totalSessions.toString(), palette.tertiary, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatTile("Günlük Seans", stats.todaySessions.toString(), AccentEmerald, Modifier.weight(1f))
                            StatTile("Analiz Sayısı", stats.totalAnalyses.toString(), palette.primary, Modifier.weight(1f))
                            StatTile("Hazır Rapor", stats.totalReports.toString(), AccentAmber, Modifier.weight(1f))
                        }
                    }
                }

                // Modules Header
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(
                        title = "Ana Modüller",
                        trailing = "12 Modül",
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                // 12 3D Module Cards
                items(modules, key = { it.id }) { mod ->
                    ModuleCard3D(
                        module = mod,
                        accent = accentForRole(mod.role),
                        showBadge = effect.showModuleBadges,
                        onClick = { onNavigate(mod.route) }
                    )
                }
            }
        }
    }

    if (showFontDialog) {
        AlertDialog(
            onDismissRequest = { showFontDialog = false },
            containerColor = palette.surfaceElevated,
            titleContentColor = palette.primaryBright,
            title = { Text("Yazı Boyutu Ayarı") },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    FontSizeControlPanel(
                        fontScale = fontScale,
                        boldEmphasis = boldEmphasis,
                        onFontScaleChange = onFontScaleChange,
                        onBoldEmphasisChange = onBoldEmphasisChange,
                        showPreview = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showFontDialog = false }) {
                    Text("Tamam", color = palette.primaryBright)
                }
            }
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalThemePalette.current
    Glass3DCard(
        modifier = modifier,
        contentPadding = 12.dp
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ModuleCard3D(
    module: ModuleItem,
    accent: Color,
    showBadge: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalThemePalette.current
    Glass3DCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("module_card_${module.id}"),
        goldAccent = module.role == 0,
        onClick = onClick,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = module.icon,
                    contentDescription = module.title,
                    tint = accent,
                    modifier = Modifier.size(23.dp)
                )
            }
            if (showBadge && module.badge != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(0.5.dp, accent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = module.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        color = accent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = module.title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = module.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
