package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.models.AnalysisType
import com.example.navigation.AppRoutes
import com.example.security.configureAppCheck
import com.example.ui.MainViewModel
import com.example.ui.assistant.VoiceAssistantScreen
import com.example.ui.bodyrecognition.BodyRecognitionScreen
import com.example.ui.camera.CameraCenterScreen
import com.example.ui.comparison.ComparisonScreen
import com.example.ui.components.AppLockScreen
import com.example.ui.components.SplashScreen
import com.example.ui.customers.CustomerDetailScreen
import com.example.ui.customers.CustomerFormScreen
import com.example.ui.customers.CustomersListScreen
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.dashboard.NotificationsScreen
import com.example.ui.dashboard.StatisticsScreen
import com.example.ui.hairanalysis.HairAnalysisScreen
import com.example.ui.reports.ReportsScreen
import com.example.ui.sessions.NewSessionScreen
import com.example.ui.sessions.SessionsScreen
import com.example.ui.settings.CameraSettingsScreen
import com.example.ui.settings.DataSecurityScreen
import com.example.ui.settings.SystemInfoScreen
import com.example.ui.settings.UserSettingsScreen
import com.example.ui.skinanalysis.SkinAnalysisScreen
import com.example.ui.theme.AlexPlusLaserTheme
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EffectConfig
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.ObsidianBlack
import com.example.voice.VoiceCommandAction

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run before setContent, ViewModels, or any Firebase operation.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val appContainer = (application as AlexPlusApplication).container

        setContent {
            val viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(appContainer))
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()

            LaunchedEffect(settings.themePreset.palette.isDark) {
                if (settings.themePreset.palette.isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    )
                }
            }

            var showSplash by remember { mutableStateOf(true) }

            val effectConfig = remember(settings) {
                EffectConfig(
                    level = settings.effectLevel,
                    speed = settings.animationSpeed,
                    particlesEnabled = settings.particlesEnabled,
                    shimmerEnabled = settings.shimmerEnabled,
                    cornerStyle = settings.cornerStyle,
                    showLiveClock = settings.showLiveClock,
                    showSafetyBanner = settings.showSafetyBanner,
                    showModuleBadges = settings.showModuleBadges
                )
            }

            AlexPlusLaserTheme(
                themePreset = settings.themePreset,
                fontChoice = settings.fontChoice,
                fontScale = settings.fontScale,
                boldEmphasis = settings.boldEmphasis,
                effectConfig = effectConfig,
                feedbackManager = viewModel.feedbackManager
            ) {
                when {
                    showSplash -> SplashScreen(onFinished = { showSplash = false })
                    settings.appLockEnabled && !isUnlocked -> AppLockScreen(
                        onVerifyPin = { viewModel.verifyPin(it) },
                        onUnlocked = { viewModel.markUnlocked() }
                    )
                    else -> AlexPlusNavRoot(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun AlexPlusNavRoot(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val systemStatus by viewModel.systemStatus.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val analyses by viewModel.analyses.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val bodyZoneLogs by viewModel.bodyZoneLogs.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val lastCapturedPath by viewModel.lastCapturedImagePath.collectAsStateWithLifecycle()
    val customerSearchPrefill by viewModel.customerSearchPrefill.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val skinAiState by viewModel.skinAiState.collectAsStateWithLifecycle()
    val hairAiState by viewModel.hairAiState.collectAsStateWithLifecycle()
    val comparisonAiState by viewModel.comparisonAiState.collectAsStateWithLifecycle()
    val assistantAiState by viewModel.assistantAiState.collectAsStateWithLifecycle()

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    Scaffold(
        containerColor = settings.themePreset.palette.bgTop,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = settings.themePreset.palette.surfaceElevated,
                    contentColor = settings.themePreset.palette.primaryBright
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (innerPadding.calculateBottomPadding().value > 0f) innerPadding.calculateBottomPadding() * 0f else innerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = AppRoutes.DASHBOARD,
                enterTransition = {
                    slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(220)) + fadeIn(tween(180))
                },
                exitTransition = { fadeOut(tween(150)) },
                popEnterTransition = { fadeIn(tween(180)) },
                popExitTransition = {
                    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(220)) + fadeOut(tween(150))
                }
            ) {
                composable(AppRoutes.DASHBOARD) {
                    DashboardScreen(
                        stats = stats,
                        systemStatus = systemStatus,
                        operatorName = settings.operatorName,
                        clinicTitle = settings.clinicTitle,
                        fontScale = settings.fontScale,
                        boldEmphasis = settings.boldEmphasis,
                        onFontScaleChange = { viewModel.updateFontScale(it) },
                        onBoldEmphasisChange = { viewModel.updateBoldEmphasis(it) },
                        onNavigate = { route ->
                            if (route == AppRoutes.SYSTEM_INFO || route == AppRoutes.DASHBOARD) {
                                viewModel.refreshSystemStatus()
                            }
                            navController.navigate(route)
                        }
                    )
                }

                composable(AppRoutes.SKIN_ANALYSIS) {
                    SkinAnalysisScreen(
                        customers = customers,
                        recentAnalyses = analyses,
                        initialImagePath = lastCapturedPath,
                        aiState = skinAiState,
                        onBack = { navController.popBackStack() },
                        onOpenCamera = { navController.navigate(AppRoutes.CAMERA_CENTER) },
                        onOpenComparison = { navController.navigate(AppRoutes.COMPARISON) },
                        onRunAiAnalysis = { path, zone, note ->
                            viewModel.runSkinAiAnalysis(path, zone, note)
                        },
                        onClearAiState = { viewModel.clearSkinAiState() },
                        onAnalyzeAndSave = { custId, zone, path, roi, markersJson, note, modelLabel, cb ->
                            viewModel.analyzeAndSaveImage(
                                customerId = custId,
                                analysisType = AnalysisType.SKIN.name,
                                bodyZone = zone,
                                imagePath = path,
                                calibrationConfirmed = true,
                                distanceMm = null,
                                roiDescription = roi,
                                markersJson = markersJson,
                                operatorNote = note,
                                aiModelLabel = modelLabel,
                                onResult = cb
                            )
                        }
                    )
                }

                composable(AppRoutes.HAIR_ANALYSIS) {
                    HairAnalysisScreen(
                        recentAnalyses = analyses,
                        initialImagePath = lastCapturedPath,
                        defaultDistanceMm = settings.defaultMacroDistanceMm,
                        aiState = hairAiState,
                        onBack = { navController.popBackStack() },
                        onOpenCamera = { navController.navigate(AppRoutes.CAMERA_CENTER) },
                        onRunAiAnalysis = { path, zone, dist, calOk, note ->
                            viewModel.runHairAiAnalysis(path, zone, dist, calOk, note)
                        },
                        onClearAiState = { viewModel.clearHairAiState() },
                        onAnalyzeAndSave = { zone, path, calOk, dist, roi, note, modelLabel, cb ->
                            viewModel.analyzeAndSaveImage(
                                customerId = null,
                                analysisType = AnalysisType.HAIR_DENSITY.name,
                                bodyZone = zone,
                                imagePath = path,
                                calibrationConfirmed = calOk,
                                distanceMm = dist,
                                roiDescription = roi,
                                markersJson = "[]",
                                operatorNote = note,
                                aiModelLabel = modelLabel,
                                onResult = cb
                            )
                        }
                    )
                }

                composable(AppRoutes.BODY_RECOGNITION) {
                    BodyRecognitionScreen(
                        customers = customers,
                        zoneLogs = bodyZoneLogs,
                        onBack = { navController.popBackStack() },
                        onSaveZoneSelection = { custId, key, label, note ->
                            viewModel.logBodyZoneSelection(custId, key, label, note)
                        }
                    )
                }

                composable(AppRoutes.CAMERA_CENTER) {
                    CameraCenterScreen(
                        settings = settings,
                        onBack = { navController.popBackStack() },
                        onOpenSettings = { navController.navigate(AppRoutes.CAMERA_SETTINGS) },
                        onImageCaptured = { path -> viewModel.setLastCapturedImage(path) },
                        onNavigateSkinAnalysis = { navController.navigate(AppRoutes.SKIN_ANALYSIS) },
                        onShowMessage = { viewModel.showToast(it) }
                    )
                }

                composable(AppRoutes.CUSTOMERS) {
                    CustomersListScreen(
                        customers = customers,
                        sessions = sessions,
                        initialQuery = customerSearchPrefill,
                        onBack = {
                            viewModel.setCustomerSearchPrefill("")
                            navController.popBackStack()
                        },
                        onAddCustomer = { navController.navigate(AppRoutes.customerForm(-1L)) },
                        onOpenDetail = { id -> navController.navigate(AppRoutes.customerDetail(id)) }
                    )
                }

                composable(
                    route = AppRoutes.CUSTOMER_FORM,
                    arguments = listOf(navArgument("customerId") { type = NavType.LongType; defaultValue = -1L })
                ) { entry ->
                    val cid = entry.arguments?.getLong("customerId") ?: -1L
                    val existing = customers.firstOrNull { it.id == cid }
                    CustomerFormScreen(
                        existing = existing,
                        onBack = { navController.popBackStack() },
                        onSave = { name, phone, zones, notes, kvkk ->
                            viewModel.saveCustomer(cid, name, phone, zones, notes, kvkk) {
                                navController.popBackStack()
                            }
                        }
                    )
                }

                composable(
                    route = AppRoutes.CUSTOMER_DETAIL,
                    arguments = listOf(navArgument("customerId") { type = NavType.LongType })
                ) { entry ->
                    val cid = entry.arguments?.getLong("customerId") ?: -1L
                    val customer = customers.firstOrNull { it.id == cid }
                    CustomerDetailScreen(
                        customer = customer,
                        sessions = sessions.filter { it.customerId == cid },
                        analyses = analyses.filter { it.customerId == cid },
                        reports = reports.filter { it.customerId == cid },
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(AppRoutes.customerForm(cid)) },
                        onNewSession = { navController.navigate(AppRoutes.newSession(cid)) },
                        onOpenSessions = { navController.navigate(AppRoutes.sessions(cid)) },
                        onOpenReports = { navController.navigate(AppRoutes.REPORTS) },
                        onDeleteCustomer = {
                            viewModel.deleteCustomer(cid) { navController.popBackStack() }
                        }
                    )
                }

                composable(
                    route = AppRoutes.SESSIONS,
                    arguments = listOf(navArgument("customerId") { type = NavType.LongType; defaultValue = -1L })
                ) { entry ->
                    val cid = entry.arguments?.getLong("customerId") ?: -1L
                    SessionsScreen(
                        sessions = sessions,
                        customers = customers,
                        filterCustomerId = cid,
                        onBack = { navController.popBackStack() },
                        onNewSession = { navController.navigate(AppRoutes.newSession(cid)) },
                        onDeleteSession = { viewModel.deleteSession(it) }
                    )
                }

                composable(
                    route = AppRoutes.NEW_SESSION,
                    arguments = listOf(navArgument("customerId") { type = NavType.LongType; defaultValue = -1L })
                ) { entry ->
                    val cid = entry.arguments?.getLong("customerId") ?: -1L
                    NewSessionScreen(
                        customers = customers,
                        preselectedCustomerId = cid,
                        defaultOperatorName = settings.operatorName,
                        onBack = { navController.popBackStack() },
                        onSaveSession = { customerId, zone, opName, before, after, aNotes, desc ->
                            viewModel.saveSession(customerId, zone, opName, before, after, aNotes, desc) {
                                navController.popBackStack()
                            }
                        }
                    )
                }

                composable(AppRoutes.COMPARISON) {
                    ComparisonScreen(
                        recentAnalyses = analyses,
                        aiState = comparisonAiState,
                        onRunAiCompare = { before, after, note ->
                            viewModel.runComparisonAi(before, after, note)
                        },
                        onClearAiState = { viewModel.clearComparisonAiState() },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AppRoutes.REPORTS) {
                    ReportsScreen(
                        reports = reports,
                        customers = customers,
                        onBack = { navController.popBackStack() },
                        onGenerateReport = { title, cust, zone, note, before, after, cb ->
                            viewModel.generatePdfReport(title, cust, zone, note, before, after, cb)
                        },
                        onDeleteReport = { viewModel.deleteReport(it) },
                        onShowMessage = { viewModel.showToast(it) }
                    )
                }

                composable(AppRoutes.ASSISTANT) {
                    VoiceAssistantScreen(
                        voiceState = voiceState,
                        voiceAssistant = viewModel.voiceAssistant,
                        voiceFeedbackEnabled = settings.voiceFeedbackEnabled,
                        aiState = assistantAiState,
                        onAskAi = { q -> viewModel.askAssistantAi(q, settings.voiceFeedbackEnabled) },
                        onClearAi = { viewModel.clearAssistantAiState() },
                        onBack = { navController.popBackStack() },
                        onExecuteCommand = { cmd ->
                            when (cmd.action) {
                                VoiceCommandAction.SEARCH_CUSTOMER -> {
                                    viewModel.setCustomerSearchPrefill(cmd.parameter)
                                    navController.navigate(AppRoutes.CUSTOMERS)
                                }
                                VoiceCommandAction.ADD_CUSTOMER -> navController.navigate(AppRoutes.customerForm(-1L))
                                VoiceCommandAction.SHOW_TODAY -> navController.navigate(AppRoutes.STATISTICS)
                                VoiceCommandAction.OPEN_LATEST_REPORT -> navController.navigate(AppRoutes.REPORTS)
                                VoiceCommandAction.OPEN_CAMERA -> navController.navigate(AppRoutes.CAMERA_CENTER)
                                VoiceCommandAction.SHOW_SESSIONS -> navController.navigate(AppRoutes.sessions())
                                VoiceCommandAction.OPEN_ANALYSIS -> navController.navigate(AppRoutes.SKIN_ANALYSIS)
                                VoiceCommandAction.OPEN_HAIR_ANALYSIS -> navController.navigate(AppRoutes.HAIR_ANALYSIS)
                                else -> Unit
                            }
                        }
                    )
                }

                composable(AppRoutes.STATISTICS) {
                    StatisticsScreen(
                        stats = stats,
                        sessions = sessions,
                        analyses = analyses,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AppRoutes.NOTIFICATIONS) {
                    NotificationsScreen(
                        notifications = notifications,
                        onBack = { navController.popBackStack() },
                        onMarkAllRead = { viewModel.markAllNotificationsRead() },
                        onClearAll = { viewModel.clearNotifications() }
                    )
                }

                composable(AppRoutes.SETTINGS) {
                    UserSettingsScreen(
                        settings = settings,
                        onBack = { navController.popBackStack() },
                        onSaveOperator = { viewModel.updateOperatorName(it) },
                        onSaveClinic = { viewModel.updateClinicTitle(it) },
                        onThemeChange = { viewModel.updateThemePreset(it) },
                        onFontChange = { viewModel.updateFontChoice(it) },
                        onFontScaleChange = { viewModel.updateFontScale(it) },
                        onBoldEmphasisChange = { viewModel.updateBoldEmphasis(it) },
                        onCornerStyleChange = { viewModel.updateCornerStyle(it) },
                        onEffectLevelChange = { viewModel.updateEffectLevel(it) },
                        onAnimationSpeedChange = { viewModel.updateAnimationSpeed(it) },
                        onParticlesChange = { viewModel.updateParticlesEnabled(it) },
                        onShimmerChange = { viewModel.updateShimmerEnabled(it) },
                        onSoundEnabledChange = { viewModel.updateSoundEnabled(it) },
                        onSoundStyleChange = { viewModel.updateSoundStyle(it) },
                        onHapticChange = { viewModel.updateHapticEnabled(it) },
                        onDisplayToggle = { clock, safety, badges ->
                            viewModel.updateDisplayToggles(clock, safety, badges)
                        },
                        onAutoReduceChange = { viewModel.updateAutoReduceEffects(it) },
                        onVoiceFeedbackChange = { viewModel.updateVoiceFeedback(it) },
                        onOpenCameraSettings = { navController.navigate(AppRoutes.CAMERA_SETTINGS) },
                        onOpenDataSecurity = { navController.navigate(AppRoutes.DATA_SECURITY) },
                        onOpenSystemInfo = {
                            viewModel.refreshSystemStatus()
                            navController.navigate(AppRoutes.SYSTEM_INFO)
                        }
                    )
                }

                composable(AppRoutes.CAMERA_SETTINGS) {
                    CameraSettingsScreen(
                        settings = settings,
                        onBack = { navController.popBackStack() },
                        onSave = { back, flash, zoom, grid, dist ->
                            viewModel.updateCameraDefaults(back, flash, zoom, grid, dist)
                            navController.popBackStack()
                        }
                    )
                }

                composable(AppRoutes.DATA_SECURITY) {
                    DataSecurityScreen(
                        settings = settings,
                        auditLogs = auditLogs,
                        onBack = { navController.popBackStack() },
                        onEnablePin = { viewModel.enablePinLock(it) },
                        onDisablePin = { viewModel.disablePinLock() },
                        onExportBackup = { pass -> viewModel.repo.exportEncryptedBackup(pass) },
                        onImportBackup = { blob, pass -> viewModel.repo.importEncryptedBackup(blob, pass) },
                        onWipeAllData = { viewModel.wipeAllData() },
                        onShowMessage = { viewModel.showToast(it) }
                    )
                }

                composable(AppRoutes.SYSTEM_INFO) {
                    SystemInfoScreen(
                        status = systemStatus,
                        onRefresh = { viewModel.refreshSystemStatus() },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
